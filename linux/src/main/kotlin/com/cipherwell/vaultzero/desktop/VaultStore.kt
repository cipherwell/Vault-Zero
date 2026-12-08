package com.cipherwell.vaultzero.desktop

import com.example.crypto.Bip39Recovery
import com.example.crypto.KdfSpec
import com.example.crypto.VaultCrypto
import com.example.model.ApiSecretPayload
import com.example.model.CardPayload
import com.example.model.CryptoPayload
import com.example.model.IdentityPayload
import com.example.model.LoginPayload
import com.example.model.NotePayload
import com.example.model.VaultItem
import com.example.model.VaultType
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.util.Base64
import java.util.UUID
import javax.crypto.SecretKey

/** A password/recovery envelope stored in the Linux vault file. */
data class VaultEnvelope(
    val kdf: KdfSpec,
    val salt: ByteArray,
    val cipherText: String,
)

data class UnlockedVault(
    val items: List<VaultItem>,
    val passwordEnvelope: VaultEnvelope,
    val recoveryEnvelope: VaultEnvelope,
    val key: SecretKey,
)

data class CreatedVault(val recoveryPhrase: String, val unlocked: UnlockedVault)

class VaultStore(val vaultFile: Path = defaultVaultFile()) {

    companion object {
        private const val FORMAT = "vaultzero-linux"
        private const val VERSION = 1
        private const val AAD = "VaultZero-Linux/v1"
        const val MIN_PASSWORD_CHARS = 10
        const val MAX_PASSWORD_CHARS = 1024
        private const val SALT_BYTES = 16

        fun defaultVaultFile(): Path {
            val dataHome = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
                ?: (System.getProperty("user.home") + "/.local/share")
            return Path.of(dataHome, "vaultzero", "vault.vz")
        }

        private fun associatedData(): ByteArray = AAD.toByteArray(StandardCharsets.UTF_8)
    }

    val exists: Boolean get() = Files.isRegularFile(vaultFile)

    /** Creates a new encrypted vault and returns the one-time recovery phrase. */
    fun create(password: String, items: List<VaultItem> = emptyList()): CreatedVault {
        requirePassword(password)
        val phrase = Bip39Recovery.generateMnemonic(java.security.SecureRandom()).joinToString(" ")
        val plaintext = encodeItems(items)
        val salt = VaultCrypto.generateSalt()
        val kdf = KdfSpec.CURRENT
        val key = VaultCrypto.deriveKey(password, salt, kdf)
        val passwordEnvelope = VaultEnvelope(kdf, salt, VaultCrypto.encrypt(plaintext, key, associatedData()))
        val recoveryEnvelope = envelopeForPhrase(phrase, plaintext)
        write(passwordEnvelope, recoveryEnvelope)
        return CreatedVault(phrase, UnlockedVault(items, passwordEnvelope, recoveryEnvelope, key))
    }

    /** Unlocks with the master password. Throws on a wrong password or tampered file. */
    fun unlockPassword(password: String): UnlockedVault {
        requirePassword(password)
        val (passwordEnvelope, recoveryEnvelope) = readEnvelopes()
        val key = VaultCrypto.deriveKey(password, passwordEnvelope.salt, passwordEnvelope.kdf)
        val plaintext = decrypt(passwordEnvelope, key)
        return UnlockedVault(decodeItems(plaintext), passwordEnvelope, recoveryEnvelope, key)
    }

    /** Unlocks with the 12-word recovery phrase. */
    fun unlockPhrase(phrase: String): UnlockedVault {
        require(phrase.length <= 1024) { "Recovery phrase is too long" }
        val normalized = VaultCrypto.normalizeRecoveryPhrase(phrase)
        require(VaultCrypto.validateRecoveryPhrase(normalized)) { "Invalid recovery phrase" }
        val (passwordEnvelope, recoveryEnvelope) = readEnvelopes()
        val key = VaultCrypto.deriveKeyFromPhrase(normalized, recoveryEnvelope.salt, recoveryEnvelope.kdf)
        val plaintext = decrypt(recoveryEnvelope, key)
        return UnlockedVault(decodeItems(plaintext), passwordEnvelope, recoveryEnvelope, key)
    }

    /** Re-wraps the password envelope after a successful recovery, retaining the recovery phrase. */
    fun rewritePassword(unlocked: UnlockedVault, newPassword: String): UnlockedVault {
        requirePassword(newPassword)
        val plaintext = encodeItems(unlocked.items)
        val salt = VaultCrypto.generateSalt()
        val kdf = KdfSpec.CURRENT
        val key = VaultCrypto.deriveKey(newPassword, salt, kdf)
        val passwordEnvelope = VaultEnvelope(kdf, salt, VaultCrypto.encrypt(plaintext, key, associatedData()))
        write(passwordEnvelope, unlocked.recoveryEnvelope)
        return unlocked.copy(passwordEnvelope = passwordEnvelope, key = key)
    }

    fun saveItems(unlocked: UnlockedVault, items: List<VaultItem>): UnlockedVault {
        val plaintext = encodeItems(items)
        val passwordEnvelope = unlocked.passwordEnvelope.copy(
            cipherText = VaultCrypto.encrypt(plaintext, unlocked.key, associatedData()),
        )
        write(passwordEnvelope, unlocked.recoveryEnvelope)
        return unlocked.copy(items = items, passwordEnvelope = passwordEnvelope)
    }

    fun exportTo(destination: Path) {
        require(exists) { "No vault to export" }
        Files.createDirectories(destination.toAbsolutePath().parent)
        Files.copy(vaultFile, destination, StandardCopyOption.REPLACE_EXISTING)
        restrict(destination)
    }

    fun importFrom(source: Path, password: String): UnlockedVault {
        val sourceStore = VaultStore(source)
        val unlocked = sourceStore.unlockPassword(password)
        write(unlocked.passwordEnvelope, unlocked.recoveryEnvelope)
        return unlocked
    }

    /** Restores a backup with its recovery phrase and sets a new local master password. */
    fun importFromPhrase(source: Path, phrase: String, newPassword: String): UnlockedVault {
        requirePassword(newPassword)
        val sourceStore = VaultStore(source)
        val unlocked = sourceStore.unlockPhrase(phrase)
        val plaintext = encodeItems(unlocked.items)
        val salt = VaultCrypto.generateSalt()
        val key = VaultCrypto.deriveKey(newPassword, salt, KdfSpec.CURRENT)
        val passwordEnvelope = VaultEnvelope(
            KdfSpec.CURRENT,
            salt,
            VaultCrypto.encrypt(plaintext, key, associatedData()),
        )
        write(passwordEnvelope, unlocked.recoveryEnvelope)
        return unlocked.copy(passwordEnvelope = passwordEnvelope, key = key)
    }

    private fun envelopeForPhrase(phrase: String, plaintext: String): VaultEnvelope {
        val salt = VaultCrypto.generateSalt()
        val kdf = KdfSpec.CURRENT
        val key = VaultCrypto.deriveKeyFromPhrase(phrase, salt, kdf)
        return VaultEnvelope(kdf, salt, VaultCrypto.encrypt(plaintext, key, associatedData()))
    }

    private fun decrypt(envelope: VaultEnvelope, key: javax.crypto.SecretKey): String = try {
        VaultCrypto.decrypt(envelope.cipherText, key, associatedData())
    } catch (e: Exception) {
        throw VaultUnlockException("Incorrect password/phrase or corrupted vault", e)
    }

    private fun write(passwordEnvelope: VaultEnvelope, recoveryEnvelope: VaultEnvelope) {
        val directory = vaultFile.toAbsolutePath().parent
        secureDirectory(directory)
        val json = JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("password", envelopeJson(passwordEnvelope))
            put("recovery", envelopeJson(recoveryEnvelope))
        }
        val temp = Files.createTempFile(directory, "vault-", ".tmp")
        try {
            restrict(temp)
            Files.writeString(temp, json.toString(), StandardCharsets.UTF_8)
            java.nio.channels.FileChannel.open(temp, java.nio.file.StandardOpenOption.WRITE).use { it.force(true) }
            try {
                Files.move(temp, vaultFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temp, vaultFile, StandardCopyOption.REPLACE_EXISTING)
            }
            restrict(vaultFile)
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    private fun readEnvelopes(): Pair<VaultEnvelope, VaultEnvelope> {
        if (!exists) throw VaultUnlockException("Vault file does not exist")
        val json = try {
            JSONObject(Files.readString(vaultFile, StandardCharsets.UTF_8))
        } catch (e: Exception) {
            throw VaultUnlockException("Vault file is malformed", e)
        }
        if (json.optString("format") != FORMAT || json.optInt("version") != VERSION) {
            throw VaultUnlockException("Unsupported vault format or version")
        }
        return envelopeFromJson(json.getJSONObject("password")) to
            envelopeFromJson(json.getJSONObject("recovery"))
    }

    private fun envelopeJson(envelope: VaultEnvelope): JSONObject = JSONObject().apply {
        put("kdf", envelope.kdf.encode())
        put("salt", Base64.getEncoder().encodeToString(envelope.salt))
        put("cipherText", envelope.cipherText)
    }

    private fun envelopeFromJson(json: JSONObject): VaultEnvelope {
        val kdf = KdfSpec.decode(json.optString("kdf"))
            ?: throw VaultUnlockException("Missing or unsupported KDF parameters")
        // The Linux format has only ever written the current Argon2id profile. Rejecting
        // arbitrary but syntactically valid KDF parameters prevents a crafted file from
        // turning unlock into an expensive memory/CPU denial of service.
        if (kdf != KdfSpec.CURRENT) throw VaultUnlockException("Unsupported KDF parameters")
        val salt = try {
            Base64.getDecoder().decode(json.optString("salt"))
        } catch (e: Exception) {
            throw VaultUnlockException("Malformed KDF salt", e)
        }
        if (salt.size != SALT_BYTES) throw VaultUnlockException("Invalid KDF salt length")
        val cipherText = json.optString("cipherText")
        if (cipherText.isBlank()) throw VaultUnlockException("Missing encrypted vault payload")
        return VaultEnvelope(kdf, salt, cipherText)
    }

    private fun encodeItems(items: List<VaultItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("type", item.type.name)
                put("category", item.category)
                put("isFavorite", item.isFavorite)
                put("createdAt", item.createdAt)
                put("updatedAt", item.updatedAt)
                put("lastUsedAt", item.lastUsedAt)
                put("tags", JSONArray(item.tags))
                put("payload", JSONObject(item.payloadToJsonString()))
            })
        }
        return JSONObject().put("items", array).toString()
    }

    private fun decodeItems(plaintext: String): List<VaultItem> {
        val array = JSONObject(plaintext).optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until array.length()) {
                val json = array.getJSONObject(i)
                val type = runCatching { VaultType.valueOf(json.getString("type")) }.getOrNull() ?: continue
                val tags = json.optJSONArray("tags")?.let { arr ->
                    (0 until arr.length()).map { arr.optString(it) }
                } ?: emptyList()
                add(VaultItem(
                    id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = json.optString("title", "Untitled"),
                    type = type,
                    category = json.optString("category", "Personal"),
                    isFavorite = json.optBoolean("isFavorite", false),
                    createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = json.optLong("updatedAt", System.currentTimeMillis()),
                    lastUsedAt = json.optLong("lastUsedAt", 0L),
                    tags = tags,
                    payload = VaultItem.parsePayload(type, json.optJSONObject("payload")?.toString() ?: "{}"),
                ))
            }
        }
    }

    private fun requirePassword(password: String) {
        require(password.length in MIN_PASSWORD_CHARS..MAX_PASSWORD_CHARS) {
            "Master password must be between $MIN_PASSWORD_CHARS and $MAX_PASSWORD_CHARS characters"
        }
    }

    private fun secureDirectory(path: Path) {
        Files.createDirectories(path)
        runCatching {
            Files.setPosixFilePermissions(path, setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE,
            ))
        }
    }

    private fun restrict(path: Path) {
        runCatching {
            Files.setPosixFilePermissions(path, setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
            ))
        }
    }
}

class VaultUnlockException(message: String, cause: Throwable? = null) : Exception(message, cause)

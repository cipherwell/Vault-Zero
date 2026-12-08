package com.cipherwell.vaultzero.desktop

import com.example.model.LoginPayload
import com.example.model.VaultItem
import com.example.model.VaultType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertThrows
import java.nio.file.Files

class VaultStoreTest {

    private fun tempStore(): VaultStore {
        val dir = Files.createTempDirectory("vaultzero-test")
        return VaultStore(dir.resolve("vault.vz"))
    }

    private val sample = VaultItem(
        id = "login-1",
        title = "Example",
        type = VaultType.LOGIN,
        payload = LoginPayload(username = "user", password = "secret"),
    )

    @Test
    fun `create unlock and recovery round trip`() {
        val store = tempStore()
        val created = store.create("correct horse battery staple", listOf(sample))
        assertEquals(12, created.recoveryPhrase.split(" ").size)
        assertEquals(listOf(sample), created.unlocked.items)

        val unlocked = store.unlockPassword("correct horse battery staple")
        assertEquals("Example", unlocked.items.single().title)
        assertEquals("secret", (unlocked.items.single().payload as LoginPayload).password)

        val recovered = store.unlockPhrase(created.recoveryPhrase)
        assertEquals("Example", recovered.items.single().title)
    }

    @Test
    fun `wrong password is rejected`() {
        val store = tempStore()
        store.create("correct horse battery staple")
        assertThrows(VaultUnlockException::class.java) { store.unlockPassword("incorrect password") }
    }

    @Test
    fun `password rewrite retains recovery access and data`() {
        val store = tempStore()
        val created = store.create("correct horse battery staple", listOf(sample))
        val rewritten = store.rewritePassword(created.unlocked, "new correct horse battery staple")
        assertEquals("Example", rewritten.items.single().title)

        val unlocked = store.unlockPassword("new correct horse battery staple")
        assertEquals("Example", unlocked.items.single().title)
        val recovered = store.unlockPhrase(created.recoveryPhrase)
        assertEquals("Example", recovered.items.single().title)
    }

    @Test
    fun `tampered file is rejected`() {
        val store = tempStore()
        store.create("correct horse battery staple")
        val bytes = Files.readAllBytes(store.vaultFile)
        bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 0x01).toByte()
        Files.write(store.vaultFile, bytes)
        assertThrows(VaultUnlockException::class.java) { store.unlockPassword("correct horse battery staple") }
    }

    @Test
    fun `export and import preserve encrypted vault`() {
        val store = tempStore()
        val created = store.create("correct horse battery staple", listOf(sample))
        val backup = Files.createTempDirectory("vaultzero-backup").resolve("backup.vz")
        store.exportTo(backup)
        assertTrue(Files.isRegularFile(backup))
        assertNotEquals(0L, Files.size(backup))

        val restoredStore = VaultStore(Files.createTempDirectory("vaultzero-restored").resolve("vault.vz"))
        val restored = restoredStore.importFrom(backup, "correct horse battery staple")
        assertEquals("Example", restored.items.single().title)
    }
}

class VaultStoreHardeningTest {

    private fun store(): Pair<VaultStore, java.nio.file.Path> {
        val dir = Files.createTempDirectory("vaultzero-hardening")
        return VaultStore(dir.resolve("vault.vz")) to dir
    }

    @Test
    fun `crafted high-cost KDF parameters are rejected before derivation`() {
        val (store, _) = store()
        store.create("correct horse battery staple")
        val json = org.json.JSONObject(Files.readString(store.vaultFile))
        json.getJSONObject("password").put("kdf", "argon2id:131072:10:4")
        Files.writeString(store.vaultFile, json.toString())

        val started = System.nanoTime()
        assertThrows(VaultUnlockException::class.java) {
            store.unlockPassword("correct horse battery staple")
        }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue("KDF rejection took too long: ${elapsedMs}ms", elapsedMs < 2_000)
    }

    @Test
    fun `invalid salt length is rejected`() {
        val (store, _) = store()
        store.create("correct horse battery staple")
        val json = org.json.JSONObject(Files.readString(store.vaultFile))
        json.getJSONObject("password").put("salt", "AAAA")
        Files.writeString(store.vaultFile, json.toString())
        assertThrows(VaultUnlockException::class.java) {
            store.unlockPassword("correct horse battery staple")
        }
    }

    @Test
    fun `oversized passwords are rejected`() {
        val (store, _) = store()
        assertThrows(IllegalArgumentException::class.java) {
            store.create("x".repeat(VaultStore.MAX_PASSWORD_CHARS + 1))
        }
    }

    @Test
    fun `vault file and directory are owner-only`() {
        if (!System.getProperty("os.name").lowercase().contains("linux")) return
        val (store, dir) = store()
        store.create("correct horse battery staple")
        val filePerms = Files.getPosixFilePermissions(store.vaultFile)
        val dirPerms = Files.getPosixFilePermissions(dir)
        assertEquals(setOf(java.nio.file.attribute.PosixFilePermission.OWNER_READ, java.nio.file.attribute.PosixFilePermission.OWNER_WRITE), filePerms)
        assertEquals(setOf(java.nio.file.attribute.PosixFilePermission.OWNER_READ, java.nio.file.attribute.PosixFilePermission.OWNER_WRITE, java.nio.file.attribute.PosixFilePermission.OWNER_EXECUTE), dirPerms)
    }

    @Test
    fun `malformed JSON is rejected cleanly`() {
        val (store, _) = store()
        Files.createDirectories(store.vaultFile.parent)
        Files.writeString(store.vaultFile, "{not-json")
        assertThrows(VaultUnlockException::class.java) {
            store.unlockPassword("correct horse battery staple")
        }
    }
}

class VaultRecoveryValidationTest {

    @Test
    fun `invalid recovery checksum is rejected before KDF`() {
        val store = VaultStore(Files.createTempDirectory("vaultzero-recovery").resolve("vault.vz"))
        store.create("correct horse battery staple")
        val invalid = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon"
        assertThrows(IllegalArgumentException::class.java) { store.unlockPhrase(invalid) }
    }
}

class VaultRecoveryImportTest {

    @Test
    fun `backup can be restored with recovery phrase and a new local password`() {
        val sourceDir = Files.createTempDirectory("vaultzero-recovery-source")
        val source = VaultStore(sourceDir.resolve("vault.vz"))
        val created = source.create("correct horse battery staple", listOf(
            VaultItem("n1", "Recovered note", VaultType.NOTE, payload = com.example.model.NotePayload("hello")),
        ))
        val backup = Files.createTempDirectory("vaultzero-recovery-backup").resolve("backup.vz")
        source.exportTo(backup)

        val target = VaultStore(Files.createTempDirectory("vaultzero-recovery-target").resolve("vault.vz"))
        val restored = target.importFromPhrase(backup, created.recoveryPhrase, "new correct horse battery staple")
        assertEquals("Recovered note", restored.items.single().title)
        assertEquals("Recovered note", target.unlockPassword("new correct horse battery staple").items.single().title)
    }
}

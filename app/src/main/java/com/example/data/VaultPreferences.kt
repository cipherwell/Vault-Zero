package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.crypto.KdfSpec
import com.example.crypto.VaultCrypto

/**
 * Typed wrapper around the vault's SharedPreferences file.
 *
 * Vault-critical writes use [edit] with `commit = true` on purpose (crash-safe,
 * synchronous). User-interface preferences (auto-lock, clipboard timeout, theme)
 * use the default asynchronous `apply`: they are re-read on next launch and a lost
 * last change on a process crash is harmless, while a blocking disk write on every
 * chip tap is exactly the jank the settings screen showed. The default (`apply`)
 * defers the disk write to a background thread, which is wrong for key material:
 * if the process dies right after [saveEnvelopeCredentials] or a KDF re-wrap
 * reports success, the envelope (and the only copy of the wrapped VMK) must
 * already be on disk. The cost is one synchronous write per security-state
 * change, not per keystroke.
 */
class VaultPreferences(
    context: Context,
    prefsName: String = SECURE_PREFS_NAME,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    companion object {
        /** Production prefs file. */
        const val SECURE_PREFS_NAME = "vaultzero_secure_prefs"

        /** Isolated file used by instrumentation tests, never the real vault. */
        const val TEST_PREFS_NAME = "vaultzero_test_prefs"

        private const val KEY_PASSWORD_KDF = "kdf_password_spec"
        private const val KEY_RECOVERY_KDF = "kdf_recovery_spec"

        /** Pre-1.6.0 shared work factor; read-only fallback, never written again. */
        private const val KEY_LEGACY_ITERATIONS = "kdf_iterations"

        private const val KEY_LOCK_DEFAULTS_MIGRATED = "lock_defaults_off_migrated"
    }

    var isInitialized: Boolean
        get() = prefs.getBoolean("is_initialized", false)
        set(value) = prefs.edit(commit = true) { putBoolean("is_initialized", value) }

    var masterPasswordHash: String
        get() = prefs.getString("master_password_hash", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("master_password_hash", value) }

    var saltBase64: String
        get() = prefs.getString("master_salt_b64", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("master_salt_b64", value) }

    var recoverySaltBase64: String
        get() = prefs.getString("recovery_salt_b64", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("recovery_salt_b64", value) }

    /**
     * KDF of the password envelope. Vaults written before 1.6.0 have no spec key;
     * they fall back to the legacy shared `kdf_iterations` value (PBKDF2).
     */
    var passwordKdf: KdfSpec
        get() = KdfSpec.decode(prefs.getString(KEY_PASSWORD_KDF, null)) ?: legacyKdf()
        set(value) = prefs.edit(commit = true) { putString(KEY_PASSWORD_KDF, value.encode()) }

    /** KDF of the recovery-phrase envelope; see [passwordKdf]. */
    var recoveryKdf: KdfSpec
        get() = KdfSpec.decode(prefs.getString(KEY_RECOVERY_KDF, null)) ?: legacyKdf()
        set(value) = prefs.edit(commit = true) { putString(KEY_RECOVERY_KDF, value.encode()) }

    private fun legacyKdf(): KdfSpec {
        val iterations = prefs.getInt(KEY_LEGACY_ITERATIONS, VaultCrypto.DEFAULT_ITERATIONS)
            .coerceAtLeast(VaultCrypto.MIN_ACCEPTED_ITERATIONS)
        return KdfSpec.pbkdf2(iterations)
    }

    var encryptedVmkByPassword: String
        get() = prefs.getString("encrypted_vmk_by_password", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("encrypted_vmk_by_password", value) }

    var encryptedVmkByRecovery: String
        get() = prefs.getString("encrypted_vmk_by_recovery", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("encrypted_vmk_by_recovery", value) }

    var encryptedRecoveryPhrase: String
        get() = prefs.getString("encrypted_recovery_phrase", "") ?: ""
        set(value) = prefs.edit(commit = true) {
            putString("encrypted_recovery_phrase", value)
            // One-time migration away from the legacy plaintext copy.
            remove("recovery_phrase")
        }

    /**
     * Read-only access to legacy plaintext recovery_phrase for one-time encrypted migration.
     */
    val legacyPlaintextRecoveryPhrase: String
        get() = prefs.getString("recovery_phrase", "") ?: ""

    fun clearLegacyPlaintextRecoveryPhrase() {
        prefs.edit(commit = true) { remove("recovery_phrase") }
    }

    var recoveryPhraseHash: String
        get() = prefs.getString("recovery_phrase_hash", "") ?: ""
        set(value) = prefs.edit(commit = true) { putString("recovery_phrase_hash", value) }

    var keyFingerprint: String
        get() = prefs.getString("key_fingerprint", "VZ-0000-0000-0000-0000") ?: "VZ-0000-0000-0000-0000"
        set(value) = prefs.edit(commit = true) { putString("key_fingerprint", value) }

    var autoLockSeconds: Int
        get() = prefs.getInt("auto_lock_seconds", 0)
        set(value) = prefs.edit { putInt("auto_lock_seconds", value) }

    /** Lock when the app leaves the foreground/ screen off after N seconds (0 = off). */
    var backgroundLockSeconds: Int
        get() = prefs.getInt("background_lock_seconds", 0)
        set(value) = prefs.edit { putInt("background_lock_seconds", value) }

    /**
     * One-time migration for the old security defaults (60 s inactivity / 30 s background).
     * Explicit non-default choices are preserved; the two old default values are reset to Off.
     */
    fun migrateLegacyLockDefaults() {
        if (prefs.getBoolean(KEY_LOCK_DEFAULTS_MIGRATED, false)) return
        val auto = prefs.getInt("auto_lock_seconds", 0)
        val background = prefs.getInt("background_lock_seconds", 0)
        prefs.edit(commit = true) {
            if (auto == 60) putInt("auto_lock_seconds", 0)
            if (background == 30) putInt("background_lock_seconds", 0)
            putBoolean(KEY_LOCK_DEFAULTS_MIGRATED, true)
        }
    }

    var clipboardTimeoutSeconds: Int
        get() = prefs.getInt("clipboard_timeout_seconds", 30)
        set(value) = prefs.edit { putInt("clipboard_timeout_seconds", value) }

    var isBiometricEnabled: Boolean
        get() = prefs.getBoolean("is_biometric_enabled", false)
        set(value) = prefs.edit(commit = true) { putBoolean("is_biometric_enabled", value) }

    /** Vault list sort order, persisted across sessions. */
    var sortOption: String
        get() = prefs.getString("vault_sort_option", "FAVORITES_FIRST") ?: "FAVORITES_FIRST"
        set(value) = prefs.edit { putString("vault_sort_option", value) }

    /** Whether the vault list groups by item type, persisted across sessions. */
    var groupByType: Boolean
        get() = prefs.getBoolean("vault_group_by_type", false)
        set(value) = prefs.edit { putBoolean("vault_group_by_type", value) }

    /** One UI appearance: "system" (default), "light" or "dark". */
    var themeMode: String
        get() = prefs.getString("theme_mode", "system") ?: "system"
        set(value) = prefs.edit { putString("theme_mode", value) }

    var isDarkTheme: Boolean
        get() = prefs.getBoolean("is_dark_theme", true)
        set(value) = prefs.edit { putBoolean("is_dark_theme", value) }

    fun saveEnvelopeCredentials(
        passwordHash: String,
        saltBase64: String,
        recoverySaltBase64: String,
        encryptedVmkByPassword: String,
        encryptedVmkByRecovery: String,
        encryptedRecoveryPhrase: String,
        recoveryPhraseHash: String,
        keyFingerprint: String,
        passwordKdf: KdfSpec = KdfSpec.CURRENT,
        recoveryKdf: KdfSpec = KdfSpec.CURRENT,
        markSetupPending: Boolean = false,
    ) {
        prefs.edit(commit = true) {
            if (markSetupPending) putBoolean("setup_kit_pending", true)
            putString("master_password_hash", passwordHash)
            putString("master_salt_b64", saltBase64)
            putString("recovery_salt_b64", recoverySaltBase64)
            putString(KEY_PASSWORD_KDF, passwordKdf.encode())
            putString(KEY_RECOVERY_KDF, recoveryKdf.encode())
            // Both envelopes now carry an explicit KDF spec; the legacy shared
            // work factor would only be a stale, ambiguous fallback.
            remove(KEY_LEGACY_ITERATIONS)
            putString("encrypted_vmk_by_password", encryptedVmkByPassword)
            putString("encrypted_vmk_by_recovery", encryptedVmkByRecovery)
            putString("encrypted_recovery_phrase", encryptedRecoveryPhrase)
            // The recovery phrase is only ever stored encrypted under the VMK.
            remove("recovery_phrase")
            putString("recovery_phrase_hash", recoveryPhraseHash)
            putString("key_fingerprint", keyFingerprint)
            putBoolean("is_initialized", true)
        }
    }

    /**
     * Atomically replace the password-derived envelope after a master password
     * change. The recovery envelope and the encrypted recovery phrase are derived
     * from the VMK and stay untouched, so the emergency kit keeps working.
     */
    fun rotatePasswordEnvelope(
        passwordVerifier: String,
        saltBase64: String,
        encryptedVmkByPassword: String,
        kdf: KdfSpec = KdfSpec.CURRENT,
    ) {
        prefs.edit(commit = true) {
            putString("master_password_hash", passwordVerifier)
            putString("master_salt_b64", saltBase64)
            putString("encrypted_vmk_by_password", encryptedVmkByPassword)
            putString(KEY_PASSWORD_KDF, kdf.encode())
            remove(KEY_LEGACY_ITERATIONS)
        }
    }

    /**
     * Atomically replace only the recovery-kit envelope after the user rotates their kit.
     * The password envelope, settings, records and VMK are untouched; old kits stop opening
     * this vault, while old backups keep their own embedded (old) recovery envelope.
     */
    fun rotateRecoveryEnvelope(
        recoverySaltBase64: String,
        encryptedVmkByRecovery: String,
        encryptedRecoveryPhrase: String,
        recoveryPhraseHash: String,
        kdf: KdfSpec = KdfSpec.CURRENT,
    ) {
        prefs.edit(commit = true) {
            putString("recovery_salt_b64", recoverySaltBase64)
            putString("encrypted_vmk_by_recovery", encryptedVmkByRecovery)
            putString("encrypted_recovery_phrase", encryptedRecoveryPhrase)
            remove("recovery_phrase")
            putString("recovery_phrase_hash", recoveryPhraseHash)
            putString(KEY_RECOVERY_KDF, kdf.encode())
            remove(KEY_LEGACY_ITERATIONS)
        }
    }

    /** True while a freshly created vault has not had its Recovery Kit confirmed by the user. */
    /** App-wide subtle haptics; on by default. */
    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) = prefs.edit(commit = true) { putBoolean("haptics_enabled", value) }

    var setupKitPending: Boolean
        get() = prefs.getBoolean("setup_kit_pending", false)
        private set(value) = prefs.edit(commit = true) { putBoolean("setup_kit_pending", value) }

    fun markSetupKitConfirmed() {
        setupKitPending = false
    }

    fun resetAll() {
        prefs.edit(commit = true) { clear() }
    }
}

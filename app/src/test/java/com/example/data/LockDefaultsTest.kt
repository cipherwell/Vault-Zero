package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LockDefaultsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `fresh preferences default auto lock and background lock to off`() {
        val prefs = VaultPreferences(context, "lock_defaults_${UUID.randomUUID()}")
        assertEquals(0, prefs.autoLockSeconds)
        assertEquals(0, prefs.backgroundLockSeconds)
    }

    @Test
    fun `legacy default values migrate to off while explicit choices are kept`() {
        val legacyName = "lock_defaults_legacy_${UUID.randomUUID()}"
        context.getSharedPreferences(legacyName, Context.MODE_PRIVATE).edit()
            .putInt("auto_lock_seconds", 60)
            .putInt("background_lock_seconds", 30)
            .commit()
        val legacy = VaultPreferences(context, legacyName)
        legacy.migrateLegacyLockDefaults()
        assertEquals(0, legacy.autoLockSeconds)
        assertEquals(0, legacy.backgroundLockSeconds)

        val explicitName = "lock_defaults_explicit_${UUID.randomUUID()}"
        context.getSharedPreferences(explicitName, Context.MODE_PRIVATE).edit()
            .putInt("auto_lock_seconds", 300)
            .putInt("background_lock_seconds", 15)
            .commit()
        val explicit = VaultPreferences(context, explicitName)
        explicit.migrateLegacyLockDefaults()
        assertEquals(300, explicit.autoLockSeconds)
        assertEquals(15, explicit.backgroundLockSeconds)
    }
}

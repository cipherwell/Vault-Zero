package com.cipherwell.vaultzero.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DesktopSettingsTest {

    @Test
    fun `non-secret preferences round trip`() {
        val file = Files.createTempDirectory("vaultzero-settings").resolve("settings.properties")
        val settings = DesktopSettings(file)
        assertTrue(settings.darkTheme)
        assertEquals(0, settings.autoLockMinutes)
        assertEquals(30, settings.clipboardSeconds)

        settings.darkTheme = false
        settings.autoLockMinutes = 15
        settings.clipboardSeconds = 60

        val reloaded = DesktopSettings(file)
        assertFalse(reloaded.darkTheme)
        assertEquals(15, reloaded.autoLockMinutes)
        assertEquals(60, reloaded.clipboardSeconds)
    }
}

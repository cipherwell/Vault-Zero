package com.cipherwell.vaultzero.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/** Non-secret desktop preferences. Never stores passwords, keys or vault data. */
class DesktopSettings(
    private val file: Path = defaultFile(),
) {
    companion object {
        fun defaultFile(): Path {
            val configHome = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
                ?: (System.getProperty("user.home") + "/.config")
            return Path.of(configHome, "vaultzero", "settings.properties")
        }
    }

    private val properties = Properties()

    init {
        if (Files.isRegularFile(file)) {
            runCatching { Files.newInputStream(file).use(properties::load) }
        }
    }

    var darkTheme: Boolean
        get() = properties.getProperty("theme", "dark") != "light"
        set(value) {
            properties.setProperty("theme", if (value) "dark" else "light")
            save()
        }

    var autoLockMinutes: Int
        get() = properties.getProperty("autoLockMinutes", "0")?.toIntOrNull()?.coerceIn(0, 30) ?: 0
        set(value) {
            properties.setProperty("autoLockMinutes", value.coerceIn(0, 30).toString())
            save()
        }

    var clipboardSeconds: Int
        get() = properties.getProperty("clipboardSeconds", "30")?.toIntOrNull()?.coerceIn(0, 60) ?: 30
        set(value) {
            properties.setProperty("clipboardSeconds", value.coerceIn(0, 60).toString())
            save()
        }

    private fun save() {
        runCatching {
            Files.createDirectories(file.parent)
            Files.newOutputStream(file).use { properties.store(it, "VaultZero desktop preferences (no secrets)") }
            runCatching {
                Files.setPosixFilePermissions(file, setOf(
                    java.nio.file.attribute.PosixFilePermission.OWNER_READ,
                    java.nio.file.attribute.PosixFilePermission.OWNER_WRITE,
                ))
            }
        }
    }
}

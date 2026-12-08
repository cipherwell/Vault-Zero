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

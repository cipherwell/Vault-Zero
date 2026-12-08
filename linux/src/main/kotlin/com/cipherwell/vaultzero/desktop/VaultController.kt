package com.cipherwell.vaultzero.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.model.VaultItem
import com.example.model.VaultType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Path
import java.util.UUID

enum class AppRoute { VAULT, GENERATOR, SETTINGS }

class VaultController(
    private val scope: CoroutineScope,
    val store: VaultStore = VaultStore(),
) {
    var screen by mutableStateOf(if (store.exists) VaultScreen.LOCKED else VaultScreen.SETUP)
        private set
    var route by mutableStateOf(AppRoute.VAULT)
    var unlocked by mutableStateOf<UnlockedVault?>(null)
        private set
    var items by mutableStateOf<List<VaultItem>>(emptyList())
        private set
    var recoveryPhrase by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var status by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var typeFilter by mutableStateOf<VaultType?>(null)
    var selectedId by mutableStateOf<String?>(null)
    private val settings = DesktopSettings()
    var darkTheme by mutableStateOf(settings.darkTheme)
        private set
    var autoLockMinutes by mutableStateOf(settings.autoLockMinutes)
        private set
    var clipboardSeconds by mutableStateOf(settings.clipboardSeconds)
        private set

    private var clipboardJob: Job? = null
    private var operationJob: Job? = null
    private var operationToken = 0
    private var lastClipboardValue: String? = null
    private var lastInteraction = System.currentTimeMillis()

    val filteredItems: List<VaultItem>
        get() = items
            .filter { typeFilter == null || it.type == typeFilter }
            .filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }
            .sortedBy { it.title.lowercase() }

    val selectedItem: VaultItem?
        get() = items.firstOrNull { it.id == selectedId }

    fun touch() {
        lastInteraction = System.currentTimeMillis()
    }

    fun updateTheme(enabled: Boolean) {
        darkTheme = enabled
        settings.darkTheme = enabled
    }

    fun updateAutoLock(minutes: Int) {
        autoLockMinutes = minutes
        settings.autoLockMinutes = minutes
    }

    fun updateClipboard(seconds: Int) {
        clipboardSeconds = seconds
        settings.clipboardSeconds = seconds
    }

    fun checkAutoLock() {
        if (autoLockMinutes > 0 && screen == VaultScreen.UNLOCKED &&
            System.currentTimeMillis() - lastInteraction >= autoLockMinutes * 60_000L
        ) {
            lock()
            status = "Vault locked after inactivity"
        }
    }

    fun create(password: String, confirm: String) {
        if (password.length < 10) {
            error = "Master password must be at least 10 characters"
            return
        }
        if (password != confirm) {
            error = "Passwords do not match"
            return
        }
        launchWork {
            val created = store.create(password)
            unlocked = created.unlocked
            items = created.unlocked.items
            recoveryPhrase = created.recoveryPhrase
            screen = VaultScreen.UNLOCKED
            error = null
        }
    }

    fun unlock(password: String) {
        if (password.isBlank()) {
            error = "Enter the master password"
            return
        }
        launchWork {
            val opened = store.unlockPassword(password)
            unlocked = opened
            items = opened.items
            screen = VaultScreen.UNLOCKED
            error = null
            touch()
        }
    }

    fun recover(phrase: String, newPassword: String, confirm: String) {
        if (newPassword.length < 10) {
            error = "New master password must be at least 10 characters"
            return
        }
        if (newPassword != confirm) {
            error = "Passwords do not match"
            return
        }
        launchWork {
            val opened = store.unlockPhrase(phrase)
            val rewrapped = store.rewritePassword(opened, newPassword)
            unlocked = rewrapped
            items = rewrapped.items
            screen = VaultScreen.UNLOCKED
            error = null
            touch()
        }
    }

    fun acknowledgeRecovery() {
        recoveryPhrase = null
        touch()
    }

    fun lock() {
        // Invalidate any in-flight create/unlock/save/import. A blocking KDF cannot be
        // interrupted, but its result must never re-open the vault after a lock.
        operationToken++
        operationJob?.cancel()
        busy = false
        unlocked = null
        items = emptyList()
        selectedId = null
        query = ""
        typeFilter = null
        recoveryPhrase = null
        route = AppRoute.VAULT
        status = null
        screen = VaultScreen.LOCKED
        clipboardJob?.cancel()
        clearClipboard(lastClipboardValue)
    }

    fun save(item: VaultItem) {
        val current = unlocked ?: return
        val updated = if (items.any { it.id == item.id }) {
            items.map { if (it.id == item.id) item else it }
        } else {
            items + item
        }
        launchWork {
            val result = store.saveItems(current, updated)
            unlocked = result
            items = result.items
            selectedId = item.id
            status = "Saved \"${item.title}\""
        }
    }

    fun newItem(type: VaultType): VaultItem = VaultItem(
        id = UUID.randomUUID().toString(),
        title = "",
        type = type,
        payload = defaultPayload(type),
    )

    fun delete(item: VaultItem) {
        val current = unlocked ?: return
        val updated = items.filterNot { it.id == item.id }
        launchWork {
            val result = store.saveItems(current, updated)
            unlocked = result
            items = result.items
            if (selectedId == item.id) selectedId = null
            status = "Deleted \"${item.title}\""
        }
    }

    fun toggleFavorite(item: VaultItem) {
        save(item.copy(isFavorite = !item.isFavorite, updatedAt = System.currentTimeMillis()))
    }

    fun changePassword(newPassword: String, confirm: String) {
        if (newPassword.length < 10) {
            error = "New master password must be at least 10 characters"
            return
        }
        if (newPassword != confirm) {
            error = "Passwords do not match"
            return
        }
        val current = unlocked ?: return
        launchWork {
            val rewrapped = store.rewritePassword(current, newPassword)
            unlocked = rewrapped
            status = "Master password changed"
        }
    }

    fun exportBackup(destination: Path) {
        launchWork {
            store.exportTo(destination)
            status = "Encrypted backup exported"
        }
    }

    fun importBackup(source: Path, password: String) {
        launchWork {
            val imported = store.importFrom(source, password)
            unlocked = imported
            items = imported.items
            screen = VaultScreen.UNLOCKED
            status = "Backup imported"
            error = null
        }
    }

    fun importBackupPhrase(source: Path, phrase: String, newPassword: String) {
        launchWork {
            val imported = store.importFromPhrase(source, phrase, newPassword)
            unlocked = imported
            items = imported.items
            screen = VaultScreen.UNLOCKED
            status = "Backup restored with recovery phrase"
            error = null
        }
    }

    fun copy(label: String, value: String, sensitive: Boolean) {
        val selection = StringSelection(value)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, null)
        lastClipboardValue = value
        status = "$label copied"
        clipboardJob?.cancel()
        val seconds = clipboardSeconds
        if (seconds > 0) {
            clipboardJob = scope.launch {
                delay(seconds * 1000L)
                clearClipboard(value)
            }
        }
        if (!sensitive) touch()
    }

    private fun clearClipboard(expected: String? = lastClipboardValue) {
        runCatching {
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            val current = clipboard.getData(java.awt.datatransfer.DataFlavor.stringFlavor) as? String
            if (current != null && current == expected) {
                clipboard.setContents(StringSelection(""), null)
            }
        }
        lastClipboardValue = null
    }

    private fun launchWork(block: suspend () -> Unit) {
        if (busy) return
        error = null
        busy = true
        val token = ++operationToken
        operationJob = scope.launch {
            val result = runCatching { withContext(Dispatchers.Default) { block() } }
            withContext(Dispatchers.Main) {
                if (token != operationToken) {
                    // The vault was locked while this work was running. Discard the
                    // result and enforce the locked state even if the worker updated
                    // intermediate Compose state.
                    busy = false
                    unlocked = null
                    items = emptyList()
                    selectedId = null
                    recoveryPhrase = null
                    screen = VaultScreen.LOCKED
                    return@withContext
                }
                busy = false
                result.exceptionOrNull()?.let {
                    error = it.message ?: "Operation failed"
                }
            }
        }
    }

    private fun defaultPayload(type: VaultType) = when (type) {
        VaultType.LOGIN -> com.example.model.LoginPayload()
        VaultType.CARD -> com.example.model.CardPayload()
        VaultType.API_SECRET -> com.example.model.ApiSecretPayload()
        VaultType.CRYPTO_WALLET -> com.example.model.CryptoPayload()
        VaultType.NOTE -> com.example.model.NotePayload()
        VaultType.IDENTITY -> com.example.model.IdentityPayload()
    }
}

enum class VaultScreen { SETUP, LOCKED, UNLOCKED }

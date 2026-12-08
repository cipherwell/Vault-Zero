package com.cipherwell.vaultzero.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
fun App(controller: VaultController) {
    var importPath by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5_000)
            controller.checkAutoLock()
        }
    }
    LaunchedEffect(controller.status) {
        if (controller.status != null) {
            delay(2_600)
            controller.status = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                        controller.touch()
                    }
                }
            }
    ) {
        when (controller.screen) {
            VaultScreen.SETUP -> SetupScreen(controller, onImport = { importPath = chooseOpenFile() })
            VaultScreen.LOCKED -> UnlockScreen(controller, onImport = { importPath = chooseOpenFile() })
            VaultScreen.UNLOCKED -> Shell(controller, onImport = { importPath = chooseOpenFile() })
        }

        if (controller.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }

        controller.status?.let { status ->
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shadowElevation = 8.dp,
            ) {
                Text(status, modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }

        controller.error?.let { error ->
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(10.dp))
                    TextButton(onClick = { controller.error = null }) { Text("Dismiss") }
                }
            }
        }

        controller.recoveryPhrase?.let { phrase ->
            RecoveryKitOverlay(phrase, controller)
        }

        importPath?.let { path ->
            ImportBackupDialog(path, controller, onDismiss = { importPath = null })
        }
    }
}

@Composable
private fun SetupScreen(controller: VaultController, onImport: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.width(520.dp).padding(vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandMark(size = 76.dp)
            Spacer(Modifier.height(18.dp))
            Text("VaultZero", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("Offline, zero-knowledge vault for Linux", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(26.dp)) {
                    Text("Create your vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your master password derives the local AES-256-GCM key. It is never stored or transmitted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    PasswordField("Master password", password, testTag = "setup_password") { password = it }
                    Spacer(Modifier.height(10.dp))
                    PasswordField("Confirm master password", confirm, testTag = "setup_confirm") { confirm = it }
                    Spacer(Modifier.height(8.dp))
                    Text("Use at least 10 characters. A longer, unique passphrase is safer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { controller.create(password, confirm) },
                        enabled = !controller.busy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_vault"),
                        shape = RoundedCornerShape(16.dp),
                    ) { Text("Create encrypted vault", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onImport,
                        enabled = !controller.busy,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) { Text("Restore from backup") }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("AES-256-GCM · Argon2id 128 MiB · BIP-39 recovery", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UnlockScreen(controller: VaultController, onImport: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var recoveryMode by remember { mutableStateOf(false) }
    var phrase by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.width(500.dp).padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(size = 72.dp)
            Spacer(Modifier.height(16.dp))
            Text("VaultZero", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("Vault locked", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(26.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(26.dp)) {
                    if (!recoveryMode) {
                        Text("Unlock", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        PasswordField("Master password", password, testTag = "unlock_password") { password = it }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { controller.unlock(password) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("unlock_vault"),
                            enabled = !controller.busy,
                            shape = RoundedCornerShape(16.dp),
                        ) { Text("Unlock vault", fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { recoveryMode = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Use recovery phrase instead")
                        }
                    } else {
                        Text("Recover vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Enter your 12-word recovery phrase and choose a new master password.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = phrase,
                            onValueChange = { phrase = it },
                            label = { Text("Recovery phrase") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        PasswordField("New master password", newPassword) { newPassword = it }
                        Spacer(Modifier.height(10.dp))
                        PasswordField("Confirm new password", confirm) { confirm = it }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { controller.recover(phrase, newPassword, confirm) },
                            enabled = !controller.busy,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) { Text("Recover and unlock", fontWeight = FontWeight.Bold) }
                        TextButton(onClick = { recoveryMode = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Back to password") }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 14.dp))
                    TextButton(onClick = onImport, enabled = !controller.busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Restore from backup")
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("SHA-256 fingerprint appears after unlock · no network access", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Shell(controller: VaultController, onImport: () -> Unit) {
    Row(Modifier.fillMaxSize()) {
        Sidebar(controller)
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (controller.route) {
                AppRoute.VAULT -> VaultScreen(controller)
                AppRoute.GENERATOR -> GeneratorScreen(controller)
                AppRoute.SETTINGS -> SettingsScreen(controller, onImport)
            }
        }
    }
}

@Composable
private fun Sidebar(controller: VaultController) {
    Column(
        modifier = Modifier.width(220.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            BrandMark(size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("VaultZero", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Linux", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(26.dp))
        SidebarItem("Vault", Icons.Default.VpnKey, controller.route == AppRoute.VAULT) { controller.route = AppRoute.VAULT }
        SidebarItem("Generator", Icons.Default.Casino, controller.route == AppRoute.GENERATOR) { controller.route = AppRoute.GENERATOR }
        SidebarItem("Settings", Icons.Default.Settings, controller.route == AppRoute.SETTINGS) { controller.route = AppRoute.SETTINGS }
        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("AES-256-GCM · offline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { controller.lock() },
            modifier = Modifier.fillMaxWidth().testTag("lock_vault"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("Lock vault")
        }
    }
}

@Composable
private fun SidebarItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
            .testTag("nav_${label.lowercase()}")
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
internal fun PasswordField(label: String, value: String, testTag: String? = null, onChange: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Hide" else "Show") }
        },
        modifier = Modifier.fillMaxWidth().then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
    )
}

@Composable
private fun RecoveryKitOverlay(phrase: String, controller: VaultController) {
    val words = remember(phrase) { phrase.split(" ") }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
        Card(Modifier.width(600.dp).padding(24.dp), shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(24.dp)) {
                Text("Emergency recovery kit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Save these 12 words offline. This is the only way to recover the vault if you forget the master password.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                words.chunked(3).forEachIndexed { rowIndex, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { column, word ->
                            val number = rowIndex * 3 + column + 1
                            Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                                Text("$number. $word", modifier = Modifier.padding(10.dp), fontFamily = MonoFamily, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { controller.copy("Recovery phrase", phrase, true) }, modifier = Modifier.weight(1f)) { Text("Copy phrase") }
                    Button(onClick = { controller.acknowledgeRecovery() }, modifier = Modifier.weight(1f)) { Text("I saved it") }
                }
            }
        }
    }
}

@Composable
private fun ImportBackupDialog(path: File, controller: VaultController, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var recoveryMode by remember { mutableStateOf(false) }
    var phrase by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val canRestore = if (recoveryMode) {
        phrase.isNotBlank() && newPassword.length >= VaultStore.MIN_PASSWORD_CHARS && newPassword == confirm
    } else {
        password.isNotBlank()
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore encrypted backup") },
        text = {
            Column {
                Text(path.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (!recoveryMode) {
                    PasswordField("Master password for this backup", password) { password = it }
                    TextButton(onClick = { recoveryMode = true }) { Text("Use recovery phrase instead") }
                } else {
                    OutlinedTextField(
                        value = phrase,
                        onValueChange = { phrase = it },
                        label = { Text("12-word recovery phrase") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    PasswordField("New master password", newPassword) { newPassword = it }
                    Spacer(Modifier.height(8.dp))
                    PasswordField("Confirm new password", confirm) { confirm = it }
                    TextButton(onClick = { recoveryMode = false }) { Text("Use password instead") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (recoveryMode) controller.importBackupPhrase(path.toPath(), phrase, newPassword)
                    else controller.importBackup(path.toPath(), password)
                    onDismiss()
                },
                enabled = canRestore,
            ) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun chooseOpenFile(): File? {
    val chooser = JFileChooser().apply {
        dialogTitle = "Restore VaultZero backup"
        fileFilter = FileNameExtensionFilter("VaultZero vault (*.vz)", "vz")
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

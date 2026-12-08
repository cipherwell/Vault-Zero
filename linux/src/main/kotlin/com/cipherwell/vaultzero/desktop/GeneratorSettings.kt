package com.cipherwell.vaultzero.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.crypto.VaultCrypto
import com.example.model.LoginPayload
import com.example.model.VaultType
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

@Composable
fun GeneratorScreen(controller: VaultController) {
    var length by remember { mutableIntStateOf(20) }
    var upper by remember { mutableStateOf(true) }
    var lower by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var avoidAmbiguous by remember { mutableStateOf(true) }
    var generation by remember { mutableIntStateOf(0) }
    val password = remember(length, upper, lower, digits, symbols, avoidAmbiguous, generation) {
        VaultCrypto.generatePassword(length, upper, lower, digits, symbols, avoidAmbiguous)
    }
    val strength = remember(password) { VaultCrypto.calculateStrength(password) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Generator", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text("Strong, locally generated passwords and passphrases", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("GENERATED PASSWORD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    TextButton(onClick = { generation++ }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Regenerate")
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {},
                    readOnly = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFamily),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(strength.grade.label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Text("${strength.entropyBits} bits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(progress = { strength.grade.scorePercent }, modifier = Modifier.fillMaxWidth().height(6.dp), color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { controller.copy("Generated password", password, true) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val item = controller.newItem(VaultType.LOGIN).copy(
                                title = "Generated password",
                                payload = LoginPayload(password = password),
                            )
                            controller.save(item)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save to vault") }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(22.dp)) {
                Text("Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Length: $length", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = length.toFloat(), onValueChange = { length = it.toInt() }, valueRange = 8f..64f)
                OptionRow("Uppercase", upper) { upper = it }
                OptionRow("Lowercase", lower) { lower = it }
                OptionRow("Digits", digits) { digits = it }
                OptionRow("Symbols", symbols) { symbols = it }
                OptionRow("Avoid ambiguous characters", avoidAmbiguous) { avoidAmbiguous = it }
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}

@Composable
fun SettingsScreen(controller: VaultController, onImport: () -> Unit) {
    var showChangePassword by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Settings", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text("Local preferences and encrypted backup", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        SettingCard("Appearance") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dark theme")
                    Text("One UI-inspired black/grey palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = controller.darkTheme, onCheckedChange = { controller.darkTheme = it })
            }
        }
        Spacer(Modifier.height(12.dp))
        SettingCard("Security") {
            Text("Auto-lock after inactivity")
            Text("Off by default. The vault locks when the desktop session is inactive for the selected time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(0 to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min").forEach { (minutes, label) ->
                    FilterChoice(label, controller.autoLockMinutes == minutes) { controller.autoLockMinutes = minutes }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Clipboard auto-clear")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(0 to "Off", 15 to "15 s", 30 to "30 s", 60 to "60 s").forEach { (seconds, label) ->
                    FilterChoice(label, controller.clipboardSeconds == seconds) { controller.clipboardSeconds = seconds }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = { showChangePassword = true }) { Text("Change master password") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { controller.lock() }) { Text("Lock vault now") }
        }
        Spacer(Modifier.height(12.dp))
        SettingCard("Encrypted backup") {
            Text("Exports the encrypted vault file. The backup remains protected by the same master password/recovery phrase.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { chooseSaveFile()?.toPath()?.let(controller::exportBackup) }, modifier = Modifier.weight(1f)) { Text("Export backup") }
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("Restore backup") }
            }
        }
        Spacer(Modifier.height(12.dp))
        SettingCard("About") {
            Text("VaultZero for Linux", fontWeight = FontWeight.SemiBold)
            Text("AES-256-GCM · Argon2id 128 MiB · BIP-39 recovery · no network", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("Vault file: ${controller.store.vaultFile}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showChangePassword) {
        ChangePasswordDialog(onDismiss = { showChangePassword = false }, onChange = { new, confirm -> controller.changePassword(new, confirm); showChangePassword = false })
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun FilterChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.height(34.dp).padding(horizontal = 0.dp),
        onClick = onClick,
    ) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ChangePasswordDialog(onDismiss: () -> Unit, onChange: (String, String) -> Unit) {
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change master password") },
        text = {
            Column {
                Text("Re-wraps the local key. The recovery phrase is unchanged.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                PasswordField("New master password", newPassword) { newPassword = it }
                Spacer(Modifier.height(8.dp))
                PasswordField("Confirm new password", confirm) { confirm = it }
            }
        },
        confirmButton = { Button(onClick = { onChange(newPassword, confirm) }, enabled = newPassword.length >= 10) { Text("Change") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun chooseSaveFile(): File? {
    val chooser = JFileChooser().apply {
        dialogTitle = "Export encrypted VaultZero backup"
        selectedFile = File("VaultZero-backup.vz")
        fileFilter = FileNameExtensionFilter("VaultZero vault (*.vz)", "vz")
    }
    return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

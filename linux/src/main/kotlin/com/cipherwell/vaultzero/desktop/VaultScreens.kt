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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.VaultCrypto
import com.example.model.ApiSecretPayload
import com.example.model.CardPayload
import com.example.model.CryptoPayload
import com.example.model.IdentityPayload
import com.example.model.ItemPayload
import com.example.model.LoginPayload
import com.example.model.NotePayload
import com.example.model.VaultItem
import com.example.model.VaultType

@Composable
fun VaultScreen(controller: VaultController) {
    var editorItem by remember { mutableStateOf<VaultItem?>(null) }
    var chooseType by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<VaultItem?>(null) }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Vault", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text("${controller.items.size} encrypted ${if (controller.items.size == 1) "item" else "items"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { chooseType = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.testTag("add_item")) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add item")
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = controller.query,
            onValueChange = { controller.query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search titles") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FilterChip(selected = controller.typeFilter == null, onClick = { controller.typeFilter = null }, label = { Text("All") })
            VaultType.entries.forEach { type ->
                FilterChip(
                    selected = controller.typeFilter == type,
                    onClick = { controller.typeFilter = if (controller.typeFilter == type) null else type },
                    label = { Text(type.displayName) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (controller.filteredItems.isEmpty()) {
                    item { EmptyVault(controller) }
                } else {
                    items(controller.filteredItems, key = { it.id }) { item ->
                        VaultRow(item, selected = controller.selectedId == item.id, onClick = { controller.selectedId = item.id })
                    }
                }
            }
            val selected = controller.selectedItem
            if (selected != null) {
                DetailPane(
                    item = selected,
                    controller = controller,
                    onClose = { controller.selectedId = null },
                    onEdit = { editorItem = selected },
                    onDelete = { deleteTarget = selected },
                )
            }
        }
    }

    if (chooseType) {
        TypeChooser(onSelect = { type -> chooseType = false; editorItem = controller.newItem(type) }, onDismiss = { chooseType = false })
    }
    editorItem?.let { item ->
        ItemEditorOverlay(
            item = item,
            onSave = { updated -> controller.save(updated); editorItem = null },
            onDismiss = { editorItem = null },
        )
    }
    deleteTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${item.title}\"?") },
            text = { Text("This removes the encrypted record permanently from this device.") },
            confirmButton = {
                Button(
                    onClick = { controller.delete(item); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EmptyVault(controller: VaultController) {
    Column(Modifier.fillMaxWidth().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(10.dp))
        Text(if (controller.query.isBlank()) "Your vault is empty" else "No matches", fontWeight = FontWeight.SemiBold)
        Text("Use Add item to store a login, card, note or other secret.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VaultRow(item: VaultItem, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TypeIcon(item.type)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(itemSubtitle(item), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (item.isFavorite) Icon(Icons.Default.Favorite, contentDescription = "Favorite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun TypeIcon(type: VaultType) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
        Icon(typeIcon(type), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DetailPane(item: VaultItem, controller: VaultController, onClose: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var revealPassword by remember(item.id) { mutableStateOf(false) }
    Card(
        modifier = Modifier.width(420.dp).fillMaxHeight(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TypeIcon(item.type)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${item.type.displayName} · ${item.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close") }
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                detailFields(item, controller, revealPassword) { revealPassword = !revealPassword }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
                Button(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }
}

@Composable
private fun detailFields(item: VaultItem, controller: VaultController, revealPassword: Boolean, onTogglePassword: () -> Unit) {
    val p = item.payload
    when (p) {
        is LoginPayload -> {
            if (p.username.isNotEmpty()) DetailValue("Username", p.username) { controller.copy("Username", p.username, false) }
            if (p.password.isNotEmpty()) {
                DetailValue("Password", if (revealPassword) p.password else "••••••••••••", mono = true, actionLabel = if (revealPassword) "Hide" else "Show", action = onTogglePassword)
                DetailValue("Copy password", "••••••••••••", mono = true, actionLabel = "Copy") { controller.copy("Password", p.password, true) }
                StrengthBar(VaultCrypto.calculateStrength(p.password))
            }
            if (p.totpSecret.isNotEmpty()) {
                val code = VaultCrypto.generateTotp(p.totpSecret, System.currentTimeMillis())?.code
                if (code != null) DetailValue("2FA code", code, mono = true, actionLabel = "Copy") { controller.copy("2FA code", code, true) }
            }
            if (p.url.isNotEmpty()) DetailValue("Website", p.url) { controller.copy("Website", p.url, false) }
            if (p.notes.isNotEmpty()) DetailValue("Notes", p.notes)
        }
        is CardPayload -> {
            if (p.cardholderName.isNotEmpty()) DetailValue("Cardholder", p.cardholderName)
            if (p.cardNumber.isNotEmpty()) DetailValue("Card number", p.cardNumber, mono = true) { controller.copy("Card number", p.cardNumber, true) }
            DetailValue("Expiry", "${p.expMonth}/${p.expYear}")
            if (p.cvv.isNotEmpty()) DetailValue("CVV", "•••", mono = true) { controller.copy("CVV", p.cvv, true) }
            if (p.pin.isNotEmpty()) DetailValue("PIN", "••••", mono = true) { controller.copy("PIN", p.pin, true) }
            if (p.brand.isNotEmpty()) DetailValue("Brand", p.brand)
            if (p.notes.isNotEmpty()) DetailValue("Notes", p.notes)
        }
        is ApiSecretPayload -> {
            DetailValue("Service", p.serviceName)
            if (p.apiKey.isNotEmpty()) DetailValue("API key", p.apiKey, mono = true) { controller.copy("API key", p.apiKey, true) }
            if (p.secretToken.isNotEmpty()) DetailValue("Secret token", "••••••••", mono = true) { controller.copy("Secret token", p.secretToken, true) }
            DetailValue("Environment", p.environment)
            if (p.scopes.isNotEmpty()) DetailValue("Scopes", p.scopes)
            if (p.endpointUrl.isNotEmpty()) DetailValue("Endpoint", p.endpointUrl)
            if (p.notes.isNotEmpty()) DetailValue("Notes", p.notes)
        }
        is CryptoPayload -> {
            DetailValue("Wallet", p.walletName)
            DetailValue("Network", p.network)
            if (p.publicAddress.isNotEmpty()) DetailValue("Public address", p.publicAddress, mono = true) { controller.copy("Public address", p.publicAddress, false) }
            if (p.seedPhrase.isNotEmpty()) DetailValue("Seed phrase", "••••••••••••••••", mono = true) { controller.copy("Seed phrase", p.seedPhrase, true) }
            if (p.privateKey.isNotEmpty()) DetailValue("Private key", "••••••••••••••••", mono = true) { controller.copy("Private key", p.privateKey, true) }
            if (p.derivationPath.isNotEmpty()) DetailValue("Derivation path", p.derivationPath, mono = true)
            if (p.notes.isNotEmpty()) DetailValue("Notes", p.notes)
        }
        is NotePayload -> DetailValue("Note", p.content, mono = false)
        is IdentityPayload -> {
            DetailValue("Name", p.fullName)
            DetailValue("Document type", p.idType)
            if (p.idNumber.isNotEmpty()) DetailValue("Number", p.idNumber, mono = true) { controller.copy("Document number", p.idNumber, true) }
            if (p.birthDate.isNotEmpty()) DetailValue("Birth date", p.birthDate)
            if (p.expiryDate.isNotEmpty()) DetailValue("Expiry", p.expiryDate)
            if (p.notes.isNotEmpty()) DetailValue("Notes", p.notes)
        }
    }
}

@Composable
private fun DetailValue(label: String, value: String, mono: Boolean = false, actionLabel: String? = null, action: (() -> Unit)? = null) {
    Column(Modifier.padding(vertical = 7.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, modifier = Modifier.weight(1f), fontFamily = if (mono) MonoFamily else null, style = MaterialTheme.typography.bodyLarge)
            if (action != null) TextButton(onClick = action) { Text(actionLabel ?: "Copy") }
        }
    }
}

@Composable
private fun StrengthBar(strength: VaultCrypto.PasswordStrength) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(strength.grade.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Text("${strength.entropyBits} bits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.LinearProgressIndicator(progress = { strength.grade.scorePercent }, modifier = Modifier.fillMaxWidth().height(5.dp), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun TypeChooser(onSelect: (VaultType) -> Unit, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)), contentAlignment = Alignment.Center) {
        Card(Modifier.width(560.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("New item", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Text("Choose the type of record to encrypt.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                VaultType.entries.forEach { type ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).testTag("type_${type.name}").clickable { onSelect(type) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TypeIcon(type)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(type.displayName, fontWeight = FontWeight.SemiBold)
                            Text(typeDescription(type), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemEditorOverlay(item: VaultItem, onSave: (VaultItem) -> Unit, onDismiss: () -> Unit) {
    var title by remember(item.id) { mutableStateOf(item.title) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var dirty by remember(item.id) { mutableStateOf(false) }
    val p = item.payload
    var login by remember(item.id) { mutableStateOf(p as? LoginPayload ?: LoginPayload()) }
    var card by remember(item.id) { mutableStateOf(p as? CardPayload ?: CardPayload()) }
    var api by remember(item.id) { mutableStateOf(p as? ApiSecretPayload ?: ApiSecretPayload()) }
    var crypto by remember(item.id) { mutableStateOf(p as? CryptoPayload ?: CryptoPayload()) }
    var note by remember(item.id) { mutableStateOf(p as? NotePayload ?: NotePayload()) }
    var identity by remember(item.id) { mutableStateOf(p as? IdentityPayload ?: IdentityPayload()) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.68f)), contentAlignment = Alignment.Center) {
        Card(
            Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(Modifier.fillMaxSize().padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TypeIcon(item.type)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (item.title.isBlank()) "New ${item.type.displayName.dropLast(1)}" else "Edit ${item.type.displayName.dropLast(1)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Encrypted locally with AES-256-GCM", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    OutlinedTextField(title, { title = it; dirty = true }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("editor_title"), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(category, { category = it; dirty = true }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    when (item.type) {
                        VaultType.LOGIN -> {
                            EditorField("Username", login.username) { login = login.copy(username = it) }
                            EditorField("Password", login.password, sensitive = true, testTag = "editor_password") { login = login.copy(password = it) }
                            EditorField("Website URL", login.url) { login = login.copy(url = it) }
                            EditorField("2FA secret (Base32)", login.totpSecret) { login = login.copy(totpSecret = it) }
                            EditorField("Private notes", login.notes, minLines = 3) { login = login.copy(notes = it) }
                        }
                        VaultType.CARD -> {
                            EditorField("Cardholder", card.cardholderName) { card = card.copy(cardholderName = it) }
                            EditorField("Card number", card.cardNumber, sensitive = true) { card = card.copy(cardNumber = it) }
                            EditorField("Expiry month", card.expMonth) { card = card.copy(expMonth = it) }
                            EditorField("Expiry year", card.expYear) { card = card.copy(expYear = it) }
                            EditorField("CVV", card.cvv, sensitive = true) { card = card.copy(cvv = it) }
                            EditorField("PIN", card.pin, sensitive = true) { card = card.copy(pin = it) }
                            EditorField("Brand", card.brand) { card = card.copy(brand = it) }
                            EditorField("Notes", card.notes, minLines = 3) { card = card.copy(notes = it) }
                        }
                        VaultType.API_SECRET -> {
                            EditorField("Service name", api.serviceName) { api = api.copy(serviceName = it) }
                            EditorField("API key", api.apiKey, sensitive = true) { api = api.copy(apiKey = it) }
                            EditorField("Secret token", api.secretToken, sensitive = true) { api = api.copy(secretToken = it) }
                            EditorField("Environment", api.environment) { api = api.copy(environment = it) }
                            EditorField("Scopes", api.scopes) { api = api.copy(scopes = it) }
                            EditorField("Endpoint URL", api.endpointUrl) { api = api.copy(endpointUrl = it) }
                            EditorField("Notes", api.notes, minLines = 3) { api = api.copy(notes = it) }
                        }
                        VaultType.CRYPTO_WALLET -> {
                            EditorField("Wallet name", crypto.walletName) { crypto = crypto.copy(walletName = it) }
                            EditorField("Network", crypto.network) { crypto = crypto.copy(network = it) }
                            EditorField("Public address", crypto.publicAddress) { crypto = crypto.copy(publicAddress = it) }
                            EditorField("Seed phrase", crypto.seedPhrase, sensitive = true, minLines = 3) { crypto = crypto.copy(seedPhrase = it) }
                            EditorField("Private key", crypto.privateKey, sensitive = true, minLines = 3) { crypto = crypto.copy(privateKey = it) }
                            EditorField("Derivation path", crypto.derivationPath) { crypto = crypto.copy(derivationPath = it) }
                            EditorField("Notes", crypto.notes, minLines = 3) { crypto = crypto.copy(notes = it) }
                        }
                        VaultType.NOTE -> EditorField("Secure note", note.content, minLines = 8) { note = note.copy(content = it) }
                        VaultType.IDENTITY -> {
                            EditorField("Full name", identity.fullName) { identity = identity.copy(fullName = it) }
                            EditorField("Document type", identity.idType) { identity = identity.copy(idType = it) }
                            EditorField("Document number", identity.idNumber, sensitive = true) { identity = identity.copy(idNumber = it) }
                            EditorField("Birth date", identity.birthDate) { identity = identity.copy(birthDate = it) }
                            EditorField("Expiry date", identity.expiryDate) { identity = identity.copy(expiryDate = it) }
                            EditorField("Notes", identity.notes, minLines = 3) { identity = identity.copy(notes = it) }
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val finalTitle = title.ifBlank { defaultTitle(item.type) }
                            val payload = when (item.type) {
                                VaultType.LOGIN -> login
                                VaultType.CARD -> card
                                VaultType.API_SECRET -> api
                                VaultType.CRYPTO_WALLET -> crypto
                                VaultType.NOTE -> note
                                VaultType.IDENTITY -> identity
                            }
                            onSave(item.copy(title = finalTitle, category = category.ifBlank { "Personal" }, payload = payload, updatedAt = System.currentTimeMillis()))
                        },
                        modifier = Modifier.weight(1f).testTag("editor_save"),
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun EditorField(label: String, value: String, sensitive: Boolean = false, minLines: Int = 1, testTag: String? = null, onChange: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = !sensitive && minLines == 1,
        minLines = minLines,
        maxLines = if (minLines > 1) 6 else 1,
        visualTransformation = if (sensitive && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (sensitive) ({ TextButton(onClick = { visible = !visible }) { Text(if (visible) "Hide" else "Show") } }) else null,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
    )
}

private fun defaultTitle(type: VaultType) = when (type) {
    VaultType.LOGIN -> "Login"
    VaultType.CARD -> "Card"
    VaultType.API_SECRET -> "API secret"
    VaultType.CRYPTO_WALLET -> "Wallet"
    VaultType.NOTE -> "Secure note"
    VaultType.IDENTITY -> "Identity"
}

private fun itemSubtitle(item: VaultItem): String = when (val p = item.payload) {
    is LoginPayload -> p.username.ifEmpty { p.url }
    is CardPayload -> if (p.cardNumber.length >= 4) "•••• ${p.cardNumber.takeLast(4)}" else p.brand
    is ApiSecretPayload -> "${p.environment} · ${p.serviceName}"
    is CryptoPayload -> "${p.network} · ${p.walletName}"
    is NotePayload -> p.content.lineSequence().firstOrNull().orEmpty()
    is IdentityPayload -> "${p.idType} · ${p.fullName}"
}

private fun typeIcon(type: VaultType): ImageVector = when (type) {
    VaultType.LOGIN -> Icons.Default.VpnKey
    VaultType.CARD -> Icons.Default.CreditCard
    VaultType.API_SECRET -> Icons.Default.Code
    VaultType.CRYPTO_WALLET -> Icons.Default.CurrencyBitcoin
    VaultType.NOTE -> Icons.Default.Description
    VaultType.IDENTITY -> Icons.Default.Badge
}

private fun typeDescription(type: VaultType): String = when (type) {
    VaultType.LOGIN -> "Websites, apps, usernames and 2FA"
    VaultType.CARD -> "Credit and debit cards, CVV and PIN"
    VaultType.API_SECRET -> "API keys, tokens and endpoints"
    VaultType.CRYPTO_WALLET -> "Seed phrases, private keys and wallets"
    VaultType.NOTE -> "Encrypted free-form notes"
    VaultType.IDENTITY -> "Passports, IDs and legal documents"
}

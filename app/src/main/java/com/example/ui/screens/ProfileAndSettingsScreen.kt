package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalAppearancePrefs
import com.example.data.model.PrivateUserSettings
import com.example.data.model.UserProfile
import com.example.media.MediaUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.NeonBlueAccent
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.parseHexColorOrDefault
import kotlinx.coroutines.launch

@Composable
fun ProfileAndSettingsScreen(
    myProfile: UserProfile?,
    privateSettings: PrivateUserSettings?,
    appearancePrefs: LocalAppearancePrefs,
    isSaving: Boolean,
    onUpdateProfile: (displayName: String, username: String, bio: String, statusText: String, avatarBase64: String?) -> Unit,
    onUpdatePrivacy: (photo: String, status: String, lastSeen: String) -> Unit,
    onUpdateAppearance: (themePreset: String, accentColorHex: String, wallpaperId: String, textScale: Float, notificationSound: String) -> Unit,
    onUpdateSecurity: (pinEnabled: Boolean, pinCode: String, biometricEnabled: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalMensagemColors.current

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPreviewAsOthersDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            val p = myProfile ?: return@let
            scope.launch {
                MediaUtils.encodeImageUriToBase64(context, it, maxDimension = 360, maxBase64Length = 250_000)
                    .onSuccess { encoded ->
                        onUpdateProfile(p.displayName, p.username, p.bio, p.statusText, encoded.base64)
                    }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Perfil e Personalização",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // User Profile Hero Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatar(
                            name = myProfile?.displayName ?: "Mensagem",
                            avatarBase64 = myProfile?.avatarBase64,
                            size = 92.dp,
                            showOnline = myProfile?.online == true
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = "Alterar foto",
                                tint = DeepBlack,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = myProfile?.displayName ?: "Usuário Mensagem",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!myProfile?.username.isNullOrBlank()) {
                        Text(
                            text = "@${myProfile?.username}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primary
                        )
                    }
                    if (!privateSettings?.email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = privateSettings?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                    if (!myProfile?.statusText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = primary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = myProfile?.statusText.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (!myProfile?.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = myProfile?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditProfileDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Editar perfil")
                        }
                        OutlinedButton(
                            onClick = { showPreviewAsOthersDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preview_profile_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Como veem")
                        }
                    }
                }
            }
        }

        // Visual Personalization Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Aparência e Tema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val presets = listOf(
                        "dark_cyan" to "Escuro Ciano",
                        "light" to "Claro",
                        "neon_blue" to "Azul Neon",
                        "purple" to "Roxo",
                        "green" to "Verde",
                        "custom" to "Personalizado"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (key, label) ->
                            FilterChip(
                                selected = appearancePrefs.themePreset == key,
                                onClick = {
                                    val defaultHex = when (key) {
                                        "neon_blue" -> "#38BDF8"
                                        "purple" -> "#A855F7"
                                        "green" -> "#10B981"
                                        "custom" -> appearancePrefs.accentColorHex
                                        else -> "#16B8F4"
                                    }
                                    onUpdateAppearance(
                                        key,
                                        defaultHex,
                                        appearancePrefs.wallpaperId,
                                        appearancePrefs.textScale,
                                        appearancePrefs.notificationSound
                                    )
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primary,
                                    selectedLabelColor = DeepBlack
                                ),
                                modifier = Modifier.testTag("theme_preset_$key")
                            )
                        }
                    }

                    if (appearancePrefs.themePreset == "custom") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Cor de destaque", style = MaterialTheme.typography.labelMedium, color = extra.mutedText)
                        Spacer(modifier = Modifier.height(6.dp))
                        val customColors = listOf("#16B8F4", "#55F0FF", "#38BDF8", "#A855F7", "#10B981", "#F59E0B", "#EC4899")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            customColors.forEach { hex ->
                                val selected = appearancePrefs.accentColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorOrDefault(hex, CyanPrimary))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onUpdateAppearance(
                                                "custom",
                                                hex,
                                                appearancePrefs.wallpaperId,
                                                appearancePrefs.textScale,
                                                appearancePrefs.notificationSound
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Papel de parede das conversas", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val wallpapers = listOf(
                        "network_glow" to "Rede Ciano",
                        "midnight" to "Meia-Noite",
                        "ocean" to "Oceano",
                        "grid" to "Grade Tech"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        wallpapers.forEach { (id, label) ->
                            FilterChip(
                                selected = appearancePrefs.wallpaperId == id,
                                onClick = {
                                    onUpdateAppearance(
                                        appearancePrefs.themePreset,
                                        appearancePrefs.accentColorHex,
                                        id,
                                        appearancePrefs.textScale,
                                        appearancePrefs.notificationSound
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    var sliderValue by remember(appearancePrefs.textScale) {
                        mutableFloatStateOf(appearancePrefs.textScale.coerceIn(0.85f, 1.25f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tamanho do texto", style = MaterialTheme.typography.labelLarge)
                        Text("${(sliderValue * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = primary)
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            onUpdateAppearance(
                                appearancePrefs.themePreset,
                                appearancePrefs.accentColorHex,
                                appearancePrefs.wallpaperId,
                                sliderValue,
                                appearancePrefs.notificationSound
                            )
                        },
                        valueRange = 0.85f..1.25f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Som de notificação", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val sounds = listOf("Ciano Cristal", "Pulso Elétrico", "Eco Suave", "Brisa Digital", "Silencioso")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sounds.forEach { sound ->
                            FilterChip(
                                selected = appearancePrefs.notificationSound == sound,
                                onClick = {
                                    onUpdateAppearance(
                                        appearancePrefs.themePreset,
                                        appearancePrefs.accentColorHex,
                                        appearancePrefs.wallpaperId,
                                        appearancePrefs.textScale,
                                        sound
                                    )
                                },
                                label = { Text(sound) }
                            )
                        }
                    }
                }
            }
        }

        // Privacy Controls
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val photo = myProfile?.privacyPhoto ?: "everyone"
                    val status = myProfile?.privacyStatus ?: "everyone"
                    val lastSeen = myProfile?.privacyLastSeen ?: "everyone"

                    PrivacySelectorRow(
                        title = "Foto de perfil",
                        currentValue = photo,
                        onSelect = { onUpdatePrivacy(it, status, lastSeen) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PrivacySelectorRow(
                        title = "Status e recado",
                        currentValue = status,
                        onSelect = { onUpdatePrivacy(photo, it, lastSeen) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PrivacySelectorRow(
                        title = "Visto por último e online",
                        currentValue = lastSeen,
                        onSelect = { onUpdatePrivacy(photo, status, it) }
                    )
                }
            }
        }

        // Security, PIN Lock, Biometric & Devices
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Segurança e Acesso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bloqueio por PIN", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (appearancePrefs.pinLockEnabled) "Ativo (solicitado ao abrir)" else "Desativado",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                        }
                        Switch(
                            checked = appearancePrefs.pinLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    showPinDialog = true
                                } else {
                                    onUpdateSecurity(false, "", privateSettings?.biometricEnabled ?: false)
                                }
                            },
                            modifier = Modifier.testTag("pin_lock_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = LuminousCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Preferência biométrica", style = MaterialTheme.typography.titleSmall)
                                Text("Reforçar proteção da conta", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                            }
                        }
                        Switch(
                            checked = privateSettings?.biometricEnabled == true,
                            onCheckedChange = { bio ->
                                onUpdateSecurity(appearancePrefs.pinLockEnabled, appearancePrefs.pinCode, bio)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dispositivos conectados", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val devices = privateSettings?.connectedDevices.orEmpty()
                    Text(
                        text = if (devices.isEmpty()) "Este aparelho Android" else devices.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sessões protegidas via Google Identity, App Check e regras de acesso privado no servidor.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousCyan.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Sign Out
        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DangerRed.copy(alpha = 0.16f),
                    contentColor = DangerRed
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sair da conta", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditProfileDialog && myProfile != null) {
        EditProfileDialog(
            profile = myProfile,
            isSaving = isSaving,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, username, bio, status ->
                onUpdateProfile(name, username, bio, status, null)
                showEditProfileDialog = false
            }
        )
    }

    if (showPreviewAsOthersDialog && myProfile != null) {
        PreviewAsOthersDialog(
            profile = myProfile,
            onDismiss = { showPreviewAsOthersDialog = false }
        )
    }

    if (showPinDialog) {
        PinSetupDialog(
            onDismiss = { showPinDialog = false },
            onConfirm = { pin ->
                showPinDialog = false
                onUpdateSecurity(true, pin, privateSettings?.biometricEnabled ?: false)
            }
        )
    }
}

@Composable
private fun PrivacySelectorRow(
    title: String,
    currentValue: String,
    onSelect: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("everyone" to "Todos", "contacts" to "Contatos", "nobody" to "Ninguém").forEach { (key, label) ->
                FilterChip(
                    selected = currentValue == key,
                    onClick = { onSelect(key) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, statusText: String) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var statusText by remember { mutableStateOf(profile.statusText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome completo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.lowercase() },
                    label = { Text("@usuário") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = statusText,
                    onValueChange = { statusText = it },
                    label = { Text("Status rápido") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio / Recado") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, username, bio, statusText) },
                enabled = !isSaving && name.trim().length >= 2 && username.trim().length >= 3
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PreviewAsOthersDialog(
    profile: UserProfile,
    onDismiss: () -> Unit
) {
    val showPhoto = profile.privacyPhoto != "nobody"
    val showStatus = profile.privacyStatus != "nobody"
    val showLastSeen = profile.privacyLastSeen != "nobody"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Visualização para outros") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                UserAvatar(
                    name = profile.displayName,
                    avatarBase64 = if (showPhoto) profile.avatarBase64 else null,
                    size = 76.dp,
                    showOnline = showLastSeen && profile.online
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("@${profile.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (showLastSeen) profile.lastSeenText else "Visto por último oculto",
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalMensagemColors.current.mutedText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (showStatus) profile.statusText.ifBlank { profile.bio } else "Recado oculto pelas suas preferências de privacidade.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun PinSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar PIN de acesso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Escolha um PIN numérico de 4 a 6 dígitos para proteger suas conversas ao abrir o app.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                            pin = it
                            err = null
                        }
                    },
                    label = { Text("PIN (4-6 dígitos)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length < 4) err = "Digite ao menos 4 dígitos."
                    else onConfirm(pin)
                }
            ) {
                Text("Ativar PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

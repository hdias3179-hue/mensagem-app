package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ContactEntry
import com.example.data.model.DirectoryUser
import com.example.data.model.StatusPost
import com.example.data.model.UserProfile
import com.example.media.MediaUtils
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.parseHexColorOrDefault
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    myProfile: UserProfile?,
    contacts: List<ContactEntry>,
    directoryUsers: List<DirectoryUser>,
    onAddContact: (DirectoryUser) -> Unit,
    onToggleFavorite: (ContactEntry) -> Unit,
    onToggleBlock: (ContactEntry) -> Unit,
    onRemoveContact: (String) -> Unit,
    onStartChat: (uid: String, name: String, avatar: String?) -> Unit,
    onStartCall: (uid: String, name: String, isVideo: Boolean) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalMensagemColors.current
    val savedIds = remember(contacts) { contacts.map { it.contactUid }.toSet() }
    val directoryMap = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Contatos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(
                onClick = {
                    val username = myProfile?.username ?: "mensagem"
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Converse comigo no Mensagem! Meu usuário é @$username."
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Convidar para o Mensagem"))
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Convidar")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Buscar por nome ou @usuário...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = primary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contacts_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))
        val q = query.trim().lowercase().removePrefix("@")

        val filteredContacts = remember(contacts, q) {
            if (q.isEmpty()) contacts
            else contacts.filter {
                it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
            }
        }
        val discoverableMatches = remember(directoryUsers, savedIds, q) {
            directoryUsers.filter { d ->
                d.userId !in savedIds && (q.isEmpty() ||
                    d.displayName.lowercase().contains(q) ||
                    d.usernameLower.contains(q))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = "Meus Contatos (${filteredContacts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = primary
                )
            }

            if (filteredContacts.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhum contato salvo correspondente. Adicione pessoas da rede Mensagem abaixo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filteredContacts, key = { it.contactUid }) { contact ->
                    val dir = directoryMap[contact.contactUid]
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                name = contact.displayName,
                                avatarBase64 = dir?.avatarBase64 ?: contact.avatarBase64,
                                size = 48.dp,
                                showOnline = dir?.online == true && !contact.blocked
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = contact.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (contact.blocked) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Bloqueado", style = MaterialTheme.typography.labelSmall, color = DangerRed)
                                    }
                                }
                                if (contact.username.isNotBlank()) {
                                    Text("@${contact.username}", style = MaterialTheme.typography.bodySmall, color = primary)
                                }
                            }
                            IconButton(onClick = { onToggleFavorite(contact) }) {
                                Icon(
                                    imageVector = if (contact.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favoritar",
                                    tint = if (contact.favorite) LuminousCyan else extra.mutedText
                                )
                            }
                            if (!contact.blocked) {
                                IconButton(onClick = {
                                    onStartChat(contact.contactUid, contact.displayName, dir?.avatarBase64 ?: contact.avatarBase64)
                                }) {
                                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Conversar", tint = primary)
                                }
                                IconButton(onClick = { onStartCall(contact.contactUid, contact.displayName, false) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Ligar", tint = primary)
                                }
                                IconButton(onClick = { onStartCall(contact.contactUid, contact.displayName, true) }) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = "Vídeo", tint = primary)
                                }
                            }
                            IconButton(onClick = { onToggleBlock(contact) }) {
                                Icon(
                                    Icons.Rounded.Block,
                                    contentDescription = "Bloquear/Desbloquear",
                                    tint = if (contact.blocked) DangerRed else extra.mutedText
                                )
                            }
                            IconButton(onClick = { onRemoveContact(contact.contactUid) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover", tint = extra.mutedText)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Descobrir no Mensagem (${discoverableMatches.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = LuminousCyan
                )
            }

            if (discoverableMatches.isEmpty()) {
                item {
                    Text(
                        text = "Todos os usuários visíveis já estão nos seus contatos ou nenhum outro perfil foi encontrado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText
                    )
                }
            } else {
                items(discoverableMatches, key = { it.userId }) { user ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                name = user.displayName,
                                avatarBase64 = user.avatarBase64,
                                size = 46.dp,
                                showOnline = user.online
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = primary)
                            }
                            Button(
                                onClick = { onAddContact(user) },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = DeepBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Adicionar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusScreen(
    currentUserId: String,
    myProfile: UserProfile?,
    statuses: List<StatusPost>,
    onPublishStatus: (contentType: String, text: String, emoji: String, bgColorHex: String, mediaBase64: String?) -> Unit,
    onViewAndReact: (StatusPost, String?) -> Unit,
    onDeleteStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusPost?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalMensagemColors.current
    val myStatuses = remember(statuses, currentUserId) { statuses.filter { it.userId == currentUserId } }
    val contactStatuses = remember(statuses, currentUserId) { statuses.filter { it.userId != currentUserId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Status (24h)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = DeepBlack),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("create_status_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publicar", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (myStatuses.isNotEmpty()) viewingStatus = myStatuses.first()
                            else showCreateDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            name = myProfile?.displayName ?: "Você",
                            avatarBase64 = myProfile?.avatarBase64,
                            size = 54.dp,
                            hasUnreadStatusRing = myStatuses.isNotEmpty()
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Meu Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (myStatuses.isEmpty()) "Toque para publicar foto ou texto por 24 horas"
                                else "${myStatuses.size} publicação(ões) ativa(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.mutedText
                            )
                        }
                    }
                }
            }

            if (myStatuses.isNotEmpty()) {
                item {
                    Text("Minhas publicações", style = MaterialTheme.typography.labelLarge, color = primary)
                }
                items(myStatuses, key = { it.id }) { st ->
                    StatusListRow(
                        status = st,
                        isMine = true,
                        isUnread = false,
                        onClick = { viewingStatus = st },
                        onDelete = { onDeleteStatus(st.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Atualizações recentes", style = MaterialTheme.typography.labelLarge, color = LuminousCyan)
            }

            if (contactStatuses.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhum status de contatos no momento. Publicações desaparecem automaticamente após 24 horas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(contactStatuses, key = { it.id }) { st ->
                    StatusListRow(
                        status = st,
                        isMine = false,
                        isUnread = currentUserId !in st.viewerUids,
                        onClick = {
                            onViewAndReact(st, null)
                            viewingStatus = st
                        },
                        onDelete = {}
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var text by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("✨") }
        var bgHex by remember { mutableStateOf("#0A2540") }
        var mediaBase64 by remember { mutableStateOf<String?>(null) }
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            uri?.let {
                scope.launch {
                    MediaUtils.encodeImageUriToBase64(context, it).onSuccess { encoded ->
                        mediaBase64 = encoded.base64
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Publicar Status (24h)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(parseHexColorOrDefault(bgHex, Color(0xFF0A2540))),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = remember(mediaBase64) { MediaUtils.decodeBase64ToBitmap(mediaBase64) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(
                            text = "$emoji ${text.ifBlank { "Seu status aqui..." }}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#0A2540", "#16B8F4", "#5B21B6", "#065F46", "#9F1239").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorOrDefault(hex))
                                    .clickable { bgHex = hex }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("✨", "🔥", "💙", "🚀", "🎧", "☕").forEach { e ->
                            Text(
                                text = e,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.clickable { emoji = e }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Legenda ou pensamento") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (mediaBase64 == null) "Anexar foto" else "Foto anexada ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateDialog = false
                        onPublishStatus(
                            if (mediaBase64 != null) "image" else "text",
                            text,
                            emoji,
                            bgHex,
                            mediaBase64
                        )
                    },
                    enabled = text.isNotBlank() || mediaBase64 != null
                ) { Text("Publicar") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }

    viewingStatus?.let { status ->
        StatusFullscreenViewerDialog(
            status = status,
            onDismiss = { viewingStatus = null },
            onReact = { emoji -> onViewAndReact(status, emoji) }
        )
    }
}

@Composable
private fun StatusListRow(
    status: StatusPost,
    isMine: Boolean,
    isUnread: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = status.authorName,
                avatarBase64 = status.authorAvatarBase64,
                size = 50.dp,
                hasUnreadStatusRing = isUnread
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(status.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "${status.emoji} ${status.text.ifBlank { "Foto" }} • ${formatTimestampShort(status.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalMensagemColors.current.mutedText,
                    maxLines = 1
                )
            }
            if (isMine) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${status.viewerUids.size}", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Apagar status", tint = DangerRed)
                }
            }
        }
    }
}

@Composable
private fun StatusFullscreenViewerDialog(
    status: StatusPost,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit
) {
    var progress by remember { mutableStateOf(0f) }
    LaunchedEffect(status.id) {
        while (progress < 1f) {
            delay(50L)
            progress += 0.01f
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(parseHexColorOrDefault(status.bgColorHex, DeepBlack))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val bmp = remember(status.mediaBase64) { MediaUtils.decodeBase64ToBitmap(status.mediaBase64) }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = status.text,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = LuminousCyan,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = status.authorName, avatarBase64 = status.authorAvatarBase64, size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(status.authorName, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(formatTimestampShort(status.createdAt), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
                    }
                }
            }

            if (status.text.isNotBlank() || status.emoji.isNotBlank()) {
                Text(
                    text = "${status.emoji}\n${status.text}",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    listOf("❤️", "🔥", "👏", "😂", "💙").forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.clickable { onReact(emoji) }
                        )
                    }
                }
            }
        }
    }
}

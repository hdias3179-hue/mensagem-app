package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChatMessage
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.media.MediaUtils
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.LuminousCyan

@Composable
fun ImageCaptionPreviewDialog(
    bitmap: Bitmap?,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pré-visualizar foto") },
        text = {
            Column {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Prévia da foto selecionada",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Adicionar legenda (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSend(caption) }) { Text("Enviar foto") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun FullscreenImageViewerDialog(
    bitmap: Bitmap,
    caption: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clickable(onClick = onDismiss)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Imagem em tela cheia",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentScale = ContentScale.Fit
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = Color.White)
            }
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Poll, contentDescription = null, tint = CyanPrimary) },
        title = { Text("Nova Enquete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Pergunta") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { opt1 = it },
                    label = { Text("Opção 1") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { opt2 = it },
                    label = { Text("Opção 2") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt3,
                    onValueChange = { opt3 = it },
                    label = { Text("Opção 3 (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val options = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onCreatePoll(question.trim(), options) },
                enabled = question.isNotBlank() && options.size >= 2
            ) {
                Text("Enviar enquete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ForwardMessageDialog(
    conversations: List<Conversation>,
    onDismiss: () -> Unit,
    onSelectTarget: (Conversation) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encaminhar para") },
        text = {
            LazyColumn(modifier = Modifier.height(260.dp)) {
                items(conversations, key = { it.id }) { conv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTarget(conv) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(name = conv.title, avatarBase64 = conv.avatarBase64, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(conv.title, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun MediaGalleryDialog(
    messages: List<ChatMessage>,
    onDismiss: () -> Unit,
    onOpenImage: (Bitmap, String) -> Unit
) {
    val images = remember(messages) {
        messages.filter { it.messageType == "image" && !it.mediaBase64.isNullOrBlank() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Galeria de mídias (${images.size})") },
        text = {
            if (images.isEmpty()) {
                Text("Nenhuma foto enviada nesta conversa ainda.")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(280.dp)
                ) {
                    items(images, key = { it.id }) { msg ->
                        val bmp = remember(msg.mediaBase64) { MediaUtils.decodeBase64ToBitmap(msg.mediaBase64) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = msg.text,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenImage(bmp, msg.text) },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
fun GroupInfoDialog(
    conversation: Conversation,
    currentUserId: String,
    contacts: List<ContactEntry>,
    onDismiss: () -> Unit,
    onSaveSettings: (
        title: String,
        description: String,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        adminUids: List<String>
    ) -> Unit
) {
    val isAdmin = currentUserId in conversation.adminUids || conversation.createdBy == currentUserId
    var title by remember { mutableStateOf(conversation.title) }
    var description by remember { mutableStateOf(conversation.description) }
    var allowMsg by remember { mutableStateOf(conversation.allowMemberMessages) }
    var allowInv by remember { mutableStateOf(conversation.allowMemberInvites) }
    val participants = remember { mutableStateListOf(*conversation.participantUids.toTypedArray()) }
    val namesMap = remember { conversation.participantNames.toMutableMap() }
    val admins = remember { mutableStateListOf(*conversation.adminUids.toTypedArray()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Shield, contentDescription = null, tint = LuminousCyan) },
        title = { Text("Informações da Conversa") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (isAdmin) title = it },
                        readOnly = !isAdmin,
                        label = { Text("Nome") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (isAdmin) description = it },
                        readOnly = !isAdmin,
                        label = { Text("Descrição") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (conversation.type != "direct") {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Membros enviam mensagens", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = allowMsg, onCheckedChange = { if (isAdmin) allowMsg = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Membros convidam", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = allowInv, onCheckedChange = { if (isAdmin) allowInv = it })
                        }
                    }
                }
                item {
                    Text(
                        text = "Participantes (${participants.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(participants) { uid ->
                    val name = namesMap[uid] ?: uid.take(10)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                            if (uid in admins) {
                                Text("Administrador", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                            }
                        }
                        if (isAdmin && uid != currentUserId && conversation.type != "direct") {
                            IconButton(onClick = {
                                participants.remove(uid)
                                admins.remove(uid)
                            }) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Remover", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                if ((isAdmin || allowInv) && conversation.type != "direct") {
                    val addable = contacts.filter { it.contactUid !in participants && !it.blocked }
                    if (addable.isNotEmpty()) {
                        item {
                            Text("Adicionar contatos:", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                        }
                        items(addable) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        participants.add(c.contactUid)
                                        namesMap[c.contactUid] = c.displayName
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("+ ${c.displayName}", color = LuminousCyan)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isAdmin && conversation.type != "direct") {
                Button(onClick = {
                    onSaveSettings(title, description, allowMsg, allowInv, participants.toList(), namesMap.toMap(), admins.toList())
                    onDismiss()
                }) { Text("Salvar") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
fun AiAssistantModalDialog(
    text: String,
    isBusy: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan) },
        title = { Text("Mensagem AI") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isBusy) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Gerando resposta em tempo real...",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
fun ContactPickerDialog(
    contacts: List<ContactEntry>,
    onDismiss: () -> Unit,
    onPick: (ContactEntry) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compartilhar contato") },
        text = {
            if (contacts.isEmpty()) {
                Text("Adicione contatos primeiro na aba Contatos.")
            } else {
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(contacts, key = { it.contactUid }) { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(c) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(name = c.displayName, avatarBase64 = c.avatarBase64, size = 36.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(c.displayName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } }
    )
}

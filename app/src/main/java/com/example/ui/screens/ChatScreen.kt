package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.data.model.DirectoryUser
import com.example.data.model.UiState
import com.example.media.MediaUtils
import com.example.ui.components.AudioMessageBubbleContent
import com.example.ui.components.MensagemBackdrop
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatDateSeparator
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan
import com.example.ui.viewmodel.ChatViewModel

@Composable
fun ChatScreen(
    currentUserId: String,
    wallpaperId: String,
    viewModel: ChatViewModel,
    allConversations: List<Conversation>,
    contacts: List<ContactEntry>,
    directoryUsers: List<DirectoryUser>,
    onBack: () -> Unit,
    onStartVoiceCall: (peerUid: String, peerName: String, participants: List<String>) -> Unit,
    onStartVideoCall: (peerUid: String, peerName: String, participants: List<String>) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val conversation by viewModel.conversation.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()
    val editingMessage by viewModel.editingMessage.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMessageIds.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val aiSuggestions by viewModel.aiSuggestions.collectAsStateWithLifecycle()
    val aiDialogText by viewModel.aiAssistantDialogText.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val chatNotice by viewModel.chatNotice.collectAsStateWithLifecycle()
    val transcribingIds by viewModel.transcribingIds.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showGalleryDialog by remember { mutableStateOf(false) }
    var showGroupInfoDialog by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var pendingImagePreview by remember { mutableStateOf<Pair<Uri, Bitmap?>?>(null) }
    var fullscreenImage by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(editingMessage) {
        editingMessage?.let { inputText = it.text }
    }

    BackHandler {
        when {
            selectedIds.isNotEmpty() -> viewModel.clearSelection()
            showSearchBar -> { showSearchBar = false; viewModel.updateSearchQuery("") }
            else -> onBack()
        }
    }

    // Launchers (Play Policy compliant zero-permission Photo Picker & SAF OpenDocument)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            val bmp = try {
                context.contentResolver.openInputStream(it)?.use { stream -> BitmapFactory.decodeStream(stream) }
            } catch (_: Exception) { null }
            pendingImagePreview = it to bmp
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.sendDocumentFromUri(context, it, "document") }
    }

    val recordAudioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            MediaUtils.triggerLightHaptic(context)
            viewModel.startAudioRecording()
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val label = if (granted) {
            "Localização atual compartilhada (-23.5505, -46.6333)"
        } else {
            "Localização aproximada compartilhada"
        }
        viewModel.sendLocationMessage(label)
    }

    val conv = conversation
    val peerUid = conv?.participantUids?.firstOrNull { it != currentUserId } ?: ""
    val peerDir = remember(directoryUsers, peerUid) { directoryUsers.firstOrNull { it.userId == peerUid } }
    val chatTitle = when {
        conv == null -> "Conversa"
        conv.type == "direct" -> conv.participantNames[peerUid] ?: peerDir?.displayName ?: conv.title
        else -> conv.title
    }
    val statusSubtitle = when {
        conv == null -> "Conectando..."
        conv.type == "direct" -> if (peerDir?.online == true) "Online agora" else "Visto recentemente"
        else -> "${conv.participantUids.size} participantes"
    }

    val extra = LocalMensagemColors.current
    val primary = MaterialTheme.colorScheme.primary

    MensagemBackdrop(wallpaperId = wallpaperId) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Chat Header
            Surface(
                color = extra.glassFill,
                tonalElevation = 4.dp
            ) {
                if (selectedIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar seleção")
                        }
                        Text(
                            text = "${selectedIds.size} selecionada(s)",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val msgs = (messagesState as? UiState.Success)?.data.orEmpty()
                            val combined = msgs.filter { it.id in selectedIds }.joinToString("\n") { it.text }
                            clipboard.setText(AnnotatedString(combined))
                            viewModel.clearSelection()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar selecionadas")
                        }
                        IconButton(onClick = { viewModel.deleteSelectedMessages() }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir selecionadas", tint = DangerRed)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showGroupInfoDialog = true }
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                name = chatTitle,
                                avatarBase64 = peerDir?.avatarBase64 ?: conv?.avatarBase64,
                                size = 42.dp,
                                showOnline = conv?.type == "direct" && peerDir?.online == true
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = chatTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (peerDir?.online == true) extra.onlineBadge else extra.mutedText
                                )
                            }
                        }

                        if (conv != null) {
                            IconButton(
                                onClick = {
                                    onStartVoiceCall(
                                        peerUid.ifBlank { currentUserId },
                                        chatTitle,
                                        conv.participantUids
                                    )
                                },
                                modifier = Modifier.testTag("chat_voice_call_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Chamada de voz", tint = primary)
                            }
                            IconButton(
                                onClick = {
                                    onStartVideoCall(
                                        peerUid.ifBlank { currentUserId },
                                        chatTitle,
                                        conv.participantUids
                                    )
                                },
                                modifier = Modifier.testTag("chat_video_call_button")
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "Chamada de vídeo", tint = primary)
                            }
                        }

                        Box {
                            IconButton(onClick = { showOptionsMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Opções da conversa")
                            }
                            DropdownMenu(expanded = showOptionsMenu, onDismissRequest = { showOptionsMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Pesquisar na conversa") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    onClick = { showOptionsMenu = false; showSearchBar = !showSearchBar }
                                )
                                DropdownMenuItem(
                                    text = { Text("Galeria de mídias") },
                                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                                    onClick = { showOptionsMenu = false; showGalleryDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Resumir conversa (AI)") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan) },
                                    onClick = { showOptionsMenu = false; viewModel.summarizeConversationWithAi() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sugerir respostas (AI)") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                    onClick = { showOptionsMenu = false; viewModel.generateSmartReplySuggestions() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Informações / Grupo") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    onClick = { showOptionsMenu = false; showGroupInfoDialog = true }
                                )
                            }
                        }
                    }
                }
            }

            // In-chat Search Bar
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("Pesquisar mensagens...") },
                    trailingIcon = {
                        IconButton(onClick = { showSearchBar = false; viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar busca")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Pinned Message Banner
            if (!conv?.pinnedMessageText.isNullOrBlank()) {
                Surface(
                    color = primary.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Fixada: ${conv?.pinnedMessageText}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Messages Stream
            Box(modifier = Modifier.weight(1f)) {
                when (val state = messagesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = primary)
                    }
                    is UiState.Error -> {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center).padding(20.dp)
                        )
                    }
                    is UiState.Success -> {
                        val q = searchQuery.trim().lowercase()
                        val filtered = remember(state.data, q) {
                            if (q.isEmpty()) state.data
                            else state.data.filter { it.text.lowercase().contains(q) || it.senderName.lowercase().contains(q) }
                        }

                        LaunchedEffect(filtered.size) {
                            if (filtered.isNotEmpty() && q.isEmpty()) {
                                listState.animateScrollToItem(filtered.lastIndex)
                            }
                        }

                        if (filtered.isEmpty()) {
                            Text(
                                text = "Envie a primeira mensagem nesta conversa.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.mutedText,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(filtered, key = { _, m -> m.id }) { idx, msg ->
                                    val prevDate = if (idx > 0) formatDateSeparator(filtered[idx - 1].createdAt) else null
                                    val currDate = formatDateSeparator(msg.createdAt)
                                    if (currDate != prevDate) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = extra.glassFill
                                            ) {
                                                Text(
                                                    text = currDate,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extra.mutedText,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    MessageBubbleItem(
                                        message = msg,
                                        isMine = msg.senderId == currentUserId,
                                        isGroup = conv?.type != "direct",
                                        isSelected = msg.id in selectedIds,
                                        hasSelectionMode = selectedIds.isNotEmpty(),
                                        playbackState = playbackState,
                                        isTranscribing = msg.id in transcribingIds,
                                        currentUserId = currentUserId,
                                        onSelectToggle = { viewModel.toggleMessageSelection(msg.id) },
                                        onReply = { viewModel.setReplyingTo(msg) },
                                        onEdit = { viewModel.setEditingMessage(msg) },
                                        onDelete = { viewModel.deleteMessage(msg) },
                                        onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                                        onForward = { forwardingMessage = msg },
                                        onPin = { viewModel.togglePinMessage(msg) },
                                        onReact = { emoji -> viewModel.toggleReaction(msg, emoji) },
                                        onTranslateAi = { viewModel.analyzeMessageWithAi(msg, "translate") },
                                        onExplainAi = { viewModel.analyzeMessageWithAi(msg, "explain") },
                                        onShareExternal = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg.text)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Compartilhar mensagem"))
                                        },
                                        onToggleAudioPlay = { viewModel.toggleAudioPlayback(msg) },
                                        onCycleAudioSpeed = { viewModel.cycleAudioSpeed() },
                                        onTranscribeAudio = { viewModel.transcribeVoiceMessage(msg) },
                                        onVotePoll = { optIdx -> viewModel.voteInPoll(msg, optIdx) },
                                        onOpenImage = { bmp -> fullscreenImage = bmp to msg.text }
                                    )
                                }
                            }
                        }
                    }
                }

                chatNotice?.let { notice ->
                    Snackbar(
                        action = {
                            TextButton(onClick = { viewModel.clearNotice() }) {
                                Text("OK", color = LuminousCyan)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    ) {
                        Text(notice)
                    }
                }
            }

            // AI Smart Suggestions Row
            AnimatedVisibility(visible = aiSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    aiSuggestions.forEach { suggestion ->
                        AssistChip(
                            onClick = { inputText = suggestion },
                            label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            // AI Writing Helper Chips when typing
            AnimatedVisibility(visible = inputText.length >= 6 && !isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("correct" to "Corrigir AI", "formal" to "Tom Formal", "casual" to "Descontraído")
                        .forEach { (mode, label) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = primary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isAiBusy) {
                                        viewModel.rewriteDraftWithAi(inputText, mode) { rewritten ->
                                            inputText = rewritten
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                                }
                            }
                        }
                }
            }

            // Reply / Edit Strip
            AnimatedVisibility(visible = replyingTo != null || editingMessage != null) {
                Surface(
                    color = extra.glassFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(30.dp)
                                .background(CyanPrimary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingMessage != null) "Editando mensagem" else "Respondendo a ${replyingTo?.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CyanPrimary
                            )
                            Text(
                                text = editingMessage?.text ?: replyingTo?.text.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            viewModel.setReplyingTo(null)
                            viewModel.setEditingMessage(null)
                            if (editingMessage != null) inputText = ""
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar")
                        }
                    }
                }
            }

            // Emoji Quick Tray
            AnimatedVisibility(visible = showEmojiTray) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extra.glassFill)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("😀", "😂", "❤️", "👍", "🔥", "🎉", "👏", "🤔", "😎", "🙏", "💙", "🚀")
                        .forEach { emoji ->
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { inputText += emoji }
                                    .padding(4.dp)
                            )
                        }
                }
            }

            // Bottom Message Composer
            val canSendMessages = conv == null || conv.allowMemberMessages || currentUserId in conv.adminUids
            if (!canSendMessages) {
                Surface(color = extra.glassFill, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Somente administradores podem enviar mensagens aqui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else if (isRecording) {
                Surface(
                    color = extra.glassFill,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.cancelAudioRecording() }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Cancelar gravação", tint = DangerRed)
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(DangerRed)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gravando áudio • ${formatDurationMs(recordingDurationMs)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                MediaUtils.triggerLightHaptic(context)
                                viewModel.stopAndSendAudioRecording()
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(CyanPrimary)
                                .testTag("send_audio_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Enviar áudio", tint = DeepBlack)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = extra.glassFill,
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, extra.glassStroke, RoundedCornerShape(26.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            IconButton(onClick = { showEmojiTray = !showEmojiTray }) {
                                Icon(
                                    Icons.Rounded.EmojiEmotions,
                                    contentDescription = "Emojis",
                                    tint = if (showEmojiTray) primary else extra.mutedText
                                )
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = { Text("Mensagem...", color = extra.mutedText) },
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                            Box {
                                IconButton(
                                    onClick = { showAttachMenu = true },
                                    modifier = Modifier.testTag("chat_attach_button")
                                ) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = "Anexar arquivo", tint = primary)
                                }
                                DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Foto (Galeria)") },
                                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            imagePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Documento / PDF / Áudio") },
                                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            documentPicker.launch(arrayOf("*/*"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Localização") },
                                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                viewModel.sendLocationMessage("Localização atual compartilhada (-23.5505, -46.6333)")
                                            } else {
                                                locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Contato") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        onClick = { showAttachMenu = false; showContactPicker = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Enquete") },
                                        leadingIcon = { Icon(Icons.Rounded.Poll, contentDescription = null) },
                                        onClick = { showAttachMenu = false; showPollDialog = true }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val hasText = inputText.isNotBlank()
                    val btnScale by animateFloatAsState(
                        targetValue = if (hasText) 1.05f else 1f,
                        animationSpec = spring(),
                        label = "send_btn_scale"
                    )
                    IconButton(
                        onClick = {
                            if (hasText) {
                                MediaUtils.triggerLightHaptic(context)
                                viewModel.sendTextMessage(inputText)
                                inputText = ""
                                showEmojiTray = false
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    MediaUtils.triggerLightHaptic(context)
                                    viewModel.startAudioRecording()
                                } else {
                                    recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .scale(btnScale)
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(extra.outgoingBubbleStart, extra.outgoingBubbleEnd)
                                )
                            )
                            .testTag(if (hasText) "chat_send_button" else "chat_mic_button")
                    ) {
                        Icon(
                            imageVector = if (hasText) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                            contentDescription = if (hasText) "Enviar mensagem" else "Gravar mensagem de voz",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    // Overlays & Dialogs
    pendingImagePreview?.let { (uri, bmp) ->
        ImageCaptionPreviewDialog(
            bitmap = bmp,
            onDismiss = { pendingImagePreview = null },
            onSend = { caption ->
                viewModel.sendImageFromUri(context, uri, caption)
                pendingImagePreview = null
            }
        )
    }

    fullscreenImage?.let { (bmp, caption) ->
        FullscreenImageViewerDialog(
            bitmap = bmp,
            caption = caption,
            onDismiss = { fullscreenImage = null }
        )
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreatePoll = { q, opts ->
                showPollDialog = false
                viewModel.sendPollMessage(q, opts)
            }
        )
    }

    forwardingMessage?.let { msg ->
        ForwardMessageDialog(
            conversations = allConversations.filter { it.id != conv?.id },
            onDismiss = { forwardingMessage = null },
            onSelectTarget = { target ->
                forwardingMessage = null
                viewModel.forwardMessageToConversation(target, msg)
            }
        )
    }

    if (showGalleryDialog) {
        val msgs = (messagesState as? UiState.Success)?.data.orEmpty()
        MediaGalleryDialog(
            messages = msgs,
            onDismiss = { showGalleryDialog = false },
            onOpenImage = { bmp, cap ->
                showGalleryDialog = false
                fullscreenImage = bmp to cap
            }
        )
    }

    if (showGroupInfoDialog && conv != null) {
        GroupInfoDialog(
            conversation = conv,
            currentUserId = currentUserId,
            contacts = contacts,
            onDismiss = { showGroupInfoDialog = false },
            onSaveSettings = { t, d, m, inv, pUids, pNames, aUids ->
                viewModel.updateGroupSettings(t, d, m, inv, pUids, pNames, aUids)
            }
        )
    }

    if (showContactPicker) {
        ContactPickerDialog(
            contacts = contacts,
            onDismiss = { showContactPicker = false },
            onPick = { c ->
                showContactPicker = false
                viewModel.sendContactShareMessage(c.displayName, c.username)
            }
        )
    }

    aiDialogText?.let { text ->
        AiAssistantModalDialog(
            text = text,
            isBusy = isAiBusy,
            onDismiss = { viewModel.clearAiDialog() }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: ChatMessage,
    isMine: Boolean,
    isGroup: Boolean,
    isSelected: Boolean,
    hasSelectionMode: Boolean,
    playbackState: com.example.media.AudioPlaybackState,
    isTranscribing: Boolean,
    currentUserId: String,
    onSelectToggle: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onPin: () -> Unit,
    onReact: (String) -> Unit,
    onTranslateAi: () -> Unit,
    onExplainAi: () -> Unit,
    onShareExternal: () -> Unit,
    onToggleAudioPlay: () -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onTranscribeAudio: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenImage: (Bitmap) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val extra = LocalMensagemColors.current
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) CyanPrimary.copy(alpha = 0.16f) else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box {
            val bubbleModifier = Modifier
                .widthIn(max = 300.dp)
                .clip(bubbleShape)
                .then(
                    if (isMine) {
                        Modifier.background(
                            Brush.linearGradient(listOf(extra.outgoingBubbleStart, extra.outgoingBubbleEnd))
                        )
                    } else {
                        Modifier.background(extra.incomingBubble)
                    }
                )
                .combinedClickable(
                    onClick = {
                        if (hasSelectionMode) onSelectToggle()
                    },
                    onLongClick = {
                        menuExpanded = true
                    }
                )
                .padding(horizontal = 12.dp, vertical = 9.dp)

            Column(modifier = bubbleModifier) {
                if (isGroup && !isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = LuminousCyan
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                if (!message.forwardedFrom.isNullOrBlank()) {
                    Text(
                        text = "Encaminhada de ${message.forwardedFrom}",
                        style = MaterialTheme.typography.labelSmall,
                        fontStyle = FontStyle.Italic,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                if (!message.replyToText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = message.replyToSenderName ?: "Resposta",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LuminousCyan
                            )
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val textColor = if (!isMine && extra.isLightMode) Color(0xFF071522) else Color.White

                when {
                    message.deleted -> {
                        Text(
                            text = "Mensagem apagada",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                    message.messageType == "image" -> {
                        val bmp = remember(message.mediaBase64) { MediaUtils.decodeBase64ToBitmap(message.mediaBase64) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Imagem recebida",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenImage(bmp) },
                                contentScale = ContentScale.Crop
                            )
                            if (message.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(message.text, color = textColor, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    message.messageType == "audio" -> {
                        AudioMessageBubbleContent(
                            message = message,
                            isMine = isMine,
                            playbackState = playbackState,
                            isTranscribing = isTranscribing,
                            onTogglePlay = onToggleAudioPlay,
                            onCycleSpeed = onCycleAudioSpeed,
                            onRequestTranscription = onTranscribeAudio
                        )
                    }
                    message.messageType == "document" -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.2f))
                                .padding(10.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = LuminousCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.mediaName ?: message.text,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = MediaUtils.formatFileSize(message.mediaSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                    message.messageType == "poll" -> {
                        Text(
                            text = message.pollQuestion ?: message.text,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val totalVotes = message.pollVotes.size.coerceAtLeast(1)
                        message.pollOptions.forEachIndexed { idx, opt ->
                            val votesForOpt = message.pollVotes.values.count { it.toInt() == idx }
                            val myVote = message.pollVotes[currentUserId]?.toInt() == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (myVote) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clickable { onVotePoll(idx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall, color = textColor)
                                    Text(
                                        text = "$votesForOpt (${(votesForOpt * 100 / totalVotes)}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                    message.messageType == "location" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = LuminousCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                    }
                    message.messageType == "contact" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = LuminousCyan)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(message.text, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                    }
                    else -> {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (message.pinned) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Fixada",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (message.edited && !message.deleted) {
                        Text(
                            text = "editada • ",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.7f)
                        )
                    }
                    Text(
                        text = formatTimestampShort(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.75f)
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        val isReadByOther = message.readByUids.any { it != currentUserId }
                        val isDeliveredToOther = message.deliveredToUids.any { it != currentUserId }
                        Icon(
                            imageVector = if (isReadByOther || isDeliveredToOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                            contentDescription = if (isReadByOther) "Lida" else "Enviada",
                            tint = if (isReadByOther) LuminousCyan else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Long-press Message Context Menu
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("👍", "❤️", "😂", "😮", "🔥", "👏").forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.clickable {
                                menuExpanded = false
                                onReact(emoji)
                            }
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Responder") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = { menuExpanded = false; onReply() }
                )
                if (isMine && message.messageType == "text" && !message.deleted) {
                    DropdownMenuItem(
                        text = { Text("Editar") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Copiar") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = { menuExpanded = false; onCopy() }
                )
                DropdownMenuItem(
                    text = { Text("Encaminhar") },
                    leadingIcon = { Icon(Icons.Rounded.Forward, contentDescription = null) },
                    onClick = { menuExpanded = false; onForward() }
                )
                DropdownMenuItem(
                    text = { Text(if (message.pinned) "Desafixar" else "Fixar") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = { menuExpanded = false; onPin() }
                )
                DropdownMenuItem(
                    text = { Text("Traduzir (AI)") },
                    leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, tint = LuminousCyan) },
                    onClick = { menuExpanded = false; onTranslateAi() }
                )
                DropdownMenuItem(
                    text = { Text("Explicar (AI)") },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan) },
                    onClick = { menuExpanded = false; onExplainAi() }
                )
                DropdownMenuItem(
                    text = { Text("Selecionar") },
                    leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null) },
                    onClick = { menuExpanded = false; onSelectToggle() }
                )
                DropdownMenuItem(
                    text = { Text("Compartilhar") },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    onClick = { menuExpanded = false; onShareExternal() }
                )
                if (isMine && !message.deleted) {
                    DropdownMenuItem(
                        text = { Text("Excluir", color = DangerRed) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = DangerRed) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }

        if (message.reactions.isNotEmpty()) {
            val grouped = message.reactions.values.groupingBy { it }.eachCount()
            Row(
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                grouped.forEach { (emoji, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extra.glassFill
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

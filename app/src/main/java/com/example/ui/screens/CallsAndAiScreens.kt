package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiChatMessage
import com.example.data.model.CallSession
import com.example.data.model.ContactEntry
import com.example.data.model.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MensagemBackdrop
import com.example.ui.components.MensagemLogo
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.OnlineGreen
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.CallViewModel

@Composable
fun CallsScreen(
    currentUserId: String,
    calls: List<CallSession>,
    contacts: List<ContactEntry>,
    onStartCall: (calleeUid: String, calleeName: String, isVideo: Boolean) -> Unit,
    onRejoinCall: (String) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalMensagemColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Chamadas (WebRTC)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Chamadas de voz e vídeo com sinalização em tempo real",
            style = MaterialTheme.typography.bodySmall,
            color = extra.mutedText
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (contacts.isNotEmpty()) {
                item {
                    Text("Discagem rápida", style = MaterialTheme.typography.labelLarge, color = LuminousCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        contacts.filter { !it.blocked }.forEach { contact ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onStartCall(contact.contactUid, contact.displayName, false) }
                                    .padding(6.dp)
                            ) {
                                UserAvatar(name = contact.displayName, avatarBase64 = contact.avatarBase64, size = 50.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(contact.displayName.split(" ").first(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item {
                Text("Histórico (${calls.size})", style = MaterialTheme.typography.labelLarge, color = primary)
            }

            if (calls.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhuma chamada realizada ainda. Inicie uma chamada de voz ou vídeo em qualquer conversa ou contato.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(calls, key = { it.id }) { call ->
                    val isOutgoing = call.callerId == currentUserId
                    val peerName = if (isOutgoing) call.calleeName else call.callerName
                    val peerId = if (isOutgoing) call.calleeId else call.callerId

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (call.status == "ringing" || call.status == "connected") onRejoinCall(call.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(name = peerName, avatarBase64 = null, size = 46.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isOutgoing) Icons.AutoMirrored.Rounded.CallMade else Icons.AutoMirrored.Rounded.CallReceived,
                                        contentDescription = null,
                                        tint = if (call.status == "declined" || call.status == "missed") DangerRed else OnlineGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val durText = if (call.durationSeconds > 0) " • ${formatDurationMs(call.durationSeconds * 1000L)}" else ""
                                    Text(
                                        text = "${if (call.callType == "video") "Vídeo" else "Voz"} • ${call.status}$durText • ${formatTimestampShort(call.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.mutedText
                                    )
                                }
                            }
                            IconButton(onClick = { onStartCall(peerId, peerName, false) }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Chamar novamente", tint = primary)
                            }
                            IconButton(onClick = { onStartCall(peerId, peerName, true) }) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "Videochamada", tint = primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallScreen(
    currentUserId: String,
    viewModel: CallViewModel,
    onCallClosed: () -> Unit
) {
    val context = LocalContext.current
    val session by viewModel.callSession.collectAsStateWithLifecycle()
    val iceCandidates by viewModel.iceCandidates.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsStateWithLifecycle()
    val isCameraOn by viewModel.isCameraOn.collectAsStateWithLifecycle()
    val useFrontCamera by viewModel.useFrontCamera.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()

    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPerm = results[Manifest.permission.RECORD_AUDIO] ?: hasAudioPerm
        hasCameraPerm = results[Manifest.permission.CAMERA] ?: hasCameraPerm
    }

    LaunchedEffect(session?.callType) {
        val needed = mutableListOf<String>()
        if (!hasAudioPerm) needed.add(Manifest.permission.RECORD_AUDIO)
        if (session?.callType == "video" && !hasCameraPerm) needed.add(Manifest.permission.CAMERA)
        if (needed.isNotEmpty()) {
            permLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(session?.status) {
        val status = session?.status
        if (status in listOf("ended", "declined", "missed")) {
            onCallClosed()
        }
    }

    BackHandler {
        viewModel.endCall()
        onCallClosed()
    }

    val activeSession = session
    val isVideo = activeSession?.callType == "video"
    val peerName = if (activeSession?.callerId == currentUserId) activeSession.calleeName else activeSession?.callerName ?: "Chamada"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A2440), DeepBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (isVideo && isCameraOn && hasCameraPerm) {
            CameraXCallPreview(
                useFrontCamera = useFrontCamera,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = "WebRTC • ${iceCandidates.size} ICE • ${if (activeSession?.sdpAnswer.isNullOrBlank()) "Sinalizando SDP..." else "Conectado"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                UserAvatar(name = peerName, avatarBase64 = null, size = 104.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val statusLabel = when (activeSession?.status) {
                    "connected" -> formatDurationMs(elapsedSeconds * 1000L)
                    "ringing" -> "Chamando..."
                    else -> "Conectando sinalização..."
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = LuminousCyan
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.toggleMute() },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Microfone",
                            tint = if (isMuted) DeepBlack else Color.White
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleSpeaker() },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isSpeakerOn) CyanPrimary else Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Viva-voz",
                            tint = if (isSpeakerOn) DeepBlack else Color.White
                        )
                    }

                    if (isVideo) {
                        IconButton(
                            onClick = { viewModel.toggleCamera() },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (!isCameraOn) Color.White else Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = if (isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Câmera",
                                tint = if (!isCameraOn) DeepBlack else Color.White
                            )
                        }
                        IconButton(
                            onClick = { viewModel.switchCameraFacing() },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Alternar câmera",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            viewModel.endCall()
                            onCallClosed()
                        },
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(DangerRed)
                            .testTag("end_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "Encerrar chamada",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXCallPreview(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(previewView.context)
            cameraProviderFuture.addListener({
                try {
                    val provider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(previewView.context))
        },
        modifier = modifier
    )
}

@Composable
fun MensagemAiScreen(
    viewModel: AiViewModel,
    onBack: () -> Unit
) {
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val extra = LocalMensagemColors.current
    val primary = MaterialTheme.colorScheme.primary

    BackHandler(onBack = onBack)

    MensagemBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Surface(color = extra.glassFill, tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                    MensagemLogo(size = 34.dp, glowEnabled = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mensagem AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Assistente pessoal inteligente", style = MaterialTheme.typography.labelSmall, color = LuminousCyan)
                    }
                    IconButton(onClick = { viewModel.clearConversation() }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Limpar conversa")
                    }
                }
            }

            // Quick AI Templates
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Ajude-me a escrever uma mensagem educada",
                    "Corrija este texto: ",
                    "Traduza para inglês: ",
                    "Deixe esta mensagem mais formal: ",
                    "Deixe este texto mais descontraído: "
                ).forEachIndexed { index, template ->
                    val label = when (index) {
                        0 -> "Escrever"
                        1 -> "Corrigir"
                        2 -> "Traduzir"
                        3 -> "Tom Formal"
                        else -> "Descontraído"
                    }
                    AssistChip(
                        onClick = { input = template },
                        label = { Text(label) },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                val messages = (historyState as? UiState.Success)?.data.orEmpty()
                LaunchedEffect(messages.size, streamingReply) {
                    if (messages.isNotEmpty()) {
                        listState.animateScrollToItem(messages.lastIndex)
                    }
                }

                if (historyState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = primary)
                } else if (messages.isEmpty() && streamingReply == null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Olá! Sou a Mensagem AI.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Posso responder perguntas, corrigir textos, traduzir idiomas, resumir ideias e escrever mensagens com você.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            AiBubbleRow(message = msg)
                        }
                        if (streamingReply != null) {
                            item(key = "streaming") {
                                AiBubbleRow(
                                    message = AiChatMessage(
                                        id = "streaming",
                                        role = "model",
                                        text = streamingReply!!.ifBlank { "Pensando..." }
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Pergunte à Mensagem AI...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val prompt = input.trim()
                        if (prompt.isNotEmpty() && !isGenerating) {
                            input = ""
                            viewModel.sendPrompt(prompt)
                        }
                    },
                    enabled = input.isNotBlank() && !isGenerating,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CyanPrimary, ElectricBlue)))
                        .testTag("ai_send_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar para AI", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiBubbleRow(message: AiChatMessage) {
    val isUser = message.role == "user"
    val extra = LocalMensagemColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isUser) CyanPrimary else extra.incomingBubble,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = message.text,
                color = if (isUser) DeepBlack else Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

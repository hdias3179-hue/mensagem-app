package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContactEntry
import com.example.data.model.Conversation
import com.example.data.model.DirectoryUser
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.MensagemLogo
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan

private enum class ConversationFilter(val label: String) {
    ALL("Todas"),
    UNREAD("Não lidas"),
    FAVORITES("Favoritas"),
    GROUPS("Grupos"),
    CHANNELS("Canais")
}

@Composable
fun ConversationsScreen(
    currentUserId: String,
    myProfile: UserProfile?,
    conversationsState: UiState<List<Conversation>>,
    contacts: List<ContactEntry>,
    directoryUsers: List<DirectoryUser>,
    onOpenConversation: (String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartDirectChat: (peerUid: String, peerName: String, peerAvatar: String?) -> Unit,
    onCreateRoom: (
        type: String,
        title: String,
        description: String,
        selectedContacts: List<ContactEntry>,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean
    ) -> Unit,
    onTogglePin: (Conversation) -> Unit,
    onToggleFavorite: (Conversation) -> Unit
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ConversationFilter.ALL) }
    var showNewRoomSheet by remember { mutableStateOf(false) }
    var newRoomInitialType by remember { mutableStateOf("direct") }

    val extra = LocalMensagemColors.current
    val primary = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Branded Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MensagemLogo(size = 34.dp, glowEnabled = true)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Mensagem",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { searchExpanded = !searchExpanded; if (!searchExpanded) searchQuery = "" },
                modifier = Modifier.testTag("conversations_search_toggle")
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Pesquisar conversas",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            IconButton(
                onClick = {
                    newRoomInitialType = "direct"
                    showNewRoomSheet = true
                },
                modifier = Modifier.testTag("new_conversation_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = "Nova conversa ou grupo",
                    tint = primary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("header_profile_avatar")
            ) {
                UserAvatar(
                    name = myProfile?.displayName ?: "M",
                    avatarBase64 = myProfile?.avatarBase64,
                    size = 38.dp,
                    showOnline = myProfile?.online == true
                )
            }
        }

        // Functional Search Bar
        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar contatos, grupos, mensagens ou arquivos...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = primary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("conversations_search_input")
            )
        }

        // Quick Mensagem AI Banner Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            primary.copy(alpha = 0.22f),
                            ElectricBlue.copy(alpha = 0.16f)
                        )
                    )
                )
                .clickable(onClick = onOpenAiAssistant)
                .testTag("quick_ai_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = LuminousCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mensagem AI",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Resumir conversas, traduzir, corrigir ou redigir mensagens",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConversationFilter.entries.forEach { filter ->
                val selected = selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primary,
                        selectedLabelColor = DeepBlack
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                )
            }
        }

        // Conversations List
        when (conversationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = primary)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = conversationsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            is UiState.Success -> {
                val directoryById = remember(directoryUsers) { directoryUsers.associateBy { it.userId } }
                val q = searchQuery.trim().lowercase()
                val filtered = remember(conversationsState.data, selectedFilter, q, currentUserId) {
                    conversationsState.data.filter { conv ->
                        val unread = (conv.unreadCounts[currentUserId] ?: 0L) > 0L
                        val isFav = currentUserId in conv.favoriteByUids
                        val matchesCategory = when (selectedFilter) {
                            ConversationFilter.ALL -> true
                            ConversationFilter.UNREAD -> unread
                            ConversationFilter.FAVORITES -> isFav
                            ConversationFilter.GROUPS -> conv.type == "group" || conv.type == "community"
                            ConversationFilter.CHANNELS -> conv.type == "channel"
                        }
                        val matchesSearch = if (q.isEmpty()) true else {
                            conv.title.lowercase().contains(q) ||
                                conv.lastMessageText.lowercase().contains(q) ||
                                conv.participantNames.values.any { it.lowercase().contains(q) }
                        }
                        matchesCategory && matchesSearch
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                MensagemLogo(size = 56.dp, glowEnabled = true)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (q.isNotEmpty()) "Nenhum resultado para \"$searchQuery\""
                                    else "Nenhuma conversa ainda",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Inicie um chat com contatos da rede Mensagem, crie um grupo ou converse com a Mensagem AI.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { showNewRoomSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = DeepBlack)
                                ) {
                                    Text("Iniciar nova conversa", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            val peerUid = conv.participantUids.firstOrNull { it != currentUserId }
                            val peerDir = peerUid?.let { directoryById[it] }
                            val displayTitle = if (conv.type == "direct" && peerUid != null) {
                                conv.participantNames[peerUid] ?: peerDir?.displayName ?: conv.title
                            } else {
                                conv.title
                            }
                            val isOnline = conv.type == "direct" && peerDir?.online == true

                            ConversationRowItem(
                                conversation = conv,
                                displayTitle = displayTitle,
                                avatarBase64 = peerDir?.avatarBase64 ?: conv.avatarBase64,
                                isOnline = isOnline,
                                currentUserId = currentUserId,
                                onClick = { onOpenConversation(conv.id) },
                                onTogglePin = { onTogglePin(conv) },
                                onToggleFavorite = { onToggleFavorite(conv) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewRoomSheet) {
        NewConversationDialog(
            initialMode = newRoomInitialType,
            contacts = contacts,
            directoryUsers = directoryUsers,
            onDismiss = { showNewRoomSheet = false },
            onStartDirectChat = { uid, name, avatar ->
                showNewRoomSheet = false
                onStartDirectChat(uid, name, avatar)
            },
            onCreateRoom = { type, title, desc, selected, allowMsg, allowInv ->
                showNewRoomSheet = false
                onCreateRoom(type, title, desc, selected, allowMsg, allowInv)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRowItem(
    conversation: Conversation,
    displayTitle: String,
    avatarBase64: String?,
    isOnline: Boolean,
    currentUserId: String,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isPinned = currentUserId in conversation.pinnedByUids
    val isFavorite = currentUserId in conversation.favoriteByUids
    val unreadCount = (conversation.unreadCounts[currentUserId] ?: 0L).toInt()
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalMensagemColors.current

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("conversation_row_${conversation.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = displayTitle,
                avatarBase64 = avatarBase64,
                size = 54.dp,
                showOnline = isOnline
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (conversation.type == "group" || conversation.type == "community") {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    } else if (conversation.type == "channel") {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = LuminousCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatTimestampShort(conversation.lastMessageAt ?: conversation.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unreadCount > 0) primary else extra.mutedText
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (conversation.lastMessageSenderId == currentUserId) {
                        val tickIcon = if (conversation.lastMessageStatus == "sent") Icons.Rounded.Done else Icons.Rounded.DoneAll
                        val tickTint = if (conversation.lastMessageStatus == "read") LuminousCyan else extra.mutedText
                        Icon(
                            imageVector = tickIcon,
                            contentDescription = "Status de entrega",
                            tint = tickTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = conversation.lastMessageText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unreadCount > 0) MaterialTheme.colorScheme.onBackground else extra.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Fixada",
                            tint = primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isFavorite) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorita",
                            tint = LuminousCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (unreadCount > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(primary)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DeepBlack
                            )
                        }
                    }
                }
            }
        }

        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(
                text = { Text(if (isPinned) "Desafixar conversa" else "Fixar no topo") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = { menuExpanded = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Remover dos favoritos" else "Marcar como favorita") },
                leadingIcon = {
                    Icon(
                        if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null
                    )
                },
                onClick = { menuExpanded = false; onToggleFavorite() }
            )
        }
    }
}

@Composable
private fun NewConversationDialog(
    initialMode: String,
    contacts: List<ContactEntry>,
    directoryUsers: List<DirectoryUser>,
    onDismiss: () -> Unit,
    onStartDirectChat: (uid: String, name: String, avatar: String?) -> Unit,
    onCreateRoom: (
        type: String,
        title: String,
        description: String,
        selectedContacts: List<ContactEntry>,
        allowMemberMessages: Boolean,
        allowMemberInvites: Boolean
    ) -> Unit
) {
    var mode by remember { mutableStateOf(initialMode) }
    var roomTitle by remember { mutableStateOf("") }
    var roomDesc by remember { mutableStateOf("") }
    var allowMemberMessages by remember { mutableStateOf(true) }
    var allowMemberInvites by remember { mutableStateOf(true) }
    val selectedUids = remember { mutableStateListOf<String>() }

    // Merge contacts + directory users for easy selection
    val mergedPeers = remember(contacts, directoryUsers) {
        val map = linkedMapOf<String, ContactEntry>()
        contacts.filter { !it.blocked }.forEach { map[it.contactUid] = it }
        directoryUsers.forEach { d ->
            if (!map.containsKey(d.userId)) {
                map[d.userId] = ContactEntry(
                    contactUid = d.userId,
                    displayName = d.displayName,
                    username = d.username,
                    bio = d.bio,
                    avatarBase64 = d.avatarBase64
                )
            }
        }
        map.values.toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (mode) {
                    "group" -> "Novo Grupo"
                    "channel" -> "Novo Canal"
                    "community" -> "Nova Comunidade"
                    else -> "Nova Conversa"
                }
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("direct" to "Chat", "group" to "Grupo", "channel" to "Canal", "community" to "Comunidade")
                        .forEach { (key, label) ->
                            FilterChip(
                                selected = mode == key,
                                onClick = { mode = key },
                                label = { Text(label) }
                            )
                        }
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (mode != "direct") {
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { roomTitle = it },
                        label = { Text("Nome") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = roomDesc,
                        onValueChange = { roomDesc = it },
                        label = { Text("Descrição") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Membros podem enviar", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowMemberMessages, onCheckedChange = { allowMemberMessages = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Membros podem convidar", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowMemberInvites, onCheckedChange = { allowMemberInvites = it })
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Participantes (${selectedUids.size}):", style = MaterialTheme.typography.labelLarge)
                }

                if (mergedPeers.isEmpty()) {
                    Text(
                        text = "Nenhum outro usuário encontrado ainda. Convide amigos na aba Contatos ou abra em outro dispositivo com outra conta Google.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(mergedPeers, key = { it.contactUid }) { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (mode == "direct") {
                                            onStartDirectChat(peer.contactUid, peer.displayName, peer.avatarBase64)
                                        } else {
                                            if (peer.contactUid in selectedUids) selectedUids.remove(peer.contactUid)
                                            else selectedUids.add(peer.contactUid)
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(name = peer.displayName, avatarBase64 = peer.avatarBase64, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.displayName, style = MaterialTheme.typography.titleSmall)
                                    if (peer.username.isNotBlank()) {
                                        Text("@${peer.username}", style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                                    }
                                }
                                if (mode != "direct") {
                                    Checkbox(
                                        checked = peer.contactUid in selectedUids,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedUids.add(peer.contactUid)
                                            else selectedUids.remove(peer.contactUid)
                                        }
                                    )
                                } else {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = CyanPrimary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode != "direct") {
                Button(
                    onClick = {
                        val selected = mergedPeers.filter { it.contactUid in selectedUids }
                        onCreateRoom(mode, roomTitle, roomDesc, selected, allowMemberMessages, allowMemberInvites)
                    },
                    enabled = roomTitle.isNotBlank()
                ) {
                    Text("Criar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

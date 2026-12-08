package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.local.LocalAppearancePrefs
import com.example.data.local.ThemePreferences
import com.example.data.model.CallSession
import com.example.data.model.UiState
import com.example.data.repository.CallSignalingRepository
import com.example.data.repository.MensagemAiRepository
import com.example.data.repository.MessagingRepository
import com.example.data.repository.StatusRepository
import com.example.data.repository.UserRepository
import com.example.media.AudioVoiceManager
import com.example.media.WebRtcMediaController
import com.example.ui.components.GlassCard
import com.example.ui.components.MensagemBackdrop
import com.example.ui.components.MensagemLogo
import com.example.ui.components.UserAvatar
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.ConversationsScreen
import com.example.ui.screens.MensagemAiScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StatusScreen
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.MensagemTheme
import com.example.ui.theme.OnlineGreen
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.CallViewModel
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    CONVERSATIONS("Conversas", Icons.AutoMirrored.Rounded.Chat, "nav_tab_conversations"),
    CONTACTS("Contatos", Icons.Rounded.Contacts, "nav_tab_contacts"),
    STATUS("Status", Icons.Rounded.DonutLarge, "nav_tab_status"),
    CALLS("Chamadas", Icons.Rounded.Call, "nav_tab_calls"),
    PROFILE("Perfil", Icons.Rounded.Person, "nav_tab_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val appContext = applicationContext
            val themePrefs = remember(appContext) { ThemePreferences(appContext) }
            val appearancePrefs by themePrefs.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = LocalAppearancePrefs()
            )

            MensagemTheme(
                themePreset = appearancePrefs.themePreset,
                accentColorHex = appearancePrefs.accentColorHex,
                textScale = appearancePrefs.textScale
            ) {
                MensagemAppRoot(
                    themePrefs = themePrefs,
                    appearancePrefs = appearancePrefs
                )
            }
        }
    }
}

@Composable
private fun MensagemAppRoot(
    themePrefs: ThemePreferences,
    appearancePrefs: LocalAppearancePrefs
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
        return
    }

    var pinUnlocked by rememberSaveable(user.uid) { mutableStateOf(false) }
    if (appearancePrefs.pinLockEnabled && appearancePrefs.pinCode.isNotEmpty() && !pinUnlocked) {
        PinLockScreen(
            expectedPin = appearancePrefs.pinCode,
            onUnlocked = { pinUnlocked = true },
            onForgotSignOut = {
                signOut(credentialManager, scope)
            }
        )
        return
    }

    key(user.uid) {
        AuthenticatedAppShell(
            currentUser = user,
            themePrefs = themePrefs,
            appearancePrefs = appearancePrefs,
            onSignOut = {
                signOut(credentialManager, scope)
            }
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUser: FirebaseUser,
    themePrefs: ThemePreferences,
    appearancePrefs: LocalAppearancePrefs,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val uid = currentUser.uid

    val userRepo = remember(appContext) { UserRepository(appContext) }
    val messagingRepo = remember(appContext) { MessagingRepository(appContext) }
    val statusRepo = remember(appContext) { StatusRepository(appContext) }
    val callRepo = remember(appContext) { CallSignalingRepository(appContext) }
    val aiRepo = remember(appContext) { MensagemAiRepository(appContext) }
    val webRtcController = remember(appContext) { WebRtcMediaController(appContext) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$uid",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    currentUserId = uid,
                    userRepo = userRepo,
                    messagingRepo = messagingRepo,
                    statusRepo = statusRepo,
                    callRepo = callRepo,
                    themePrefs = themePrefs,
                    webRtcController = webRtcController
                )
            }
        }
    )

    // Lifecycle online presence updates
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, uid) {
        val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> ioScope.launch { userRepo.setOnlineStatus(true) }
                Lifecycle.Event.ON_STOP -> ioScope.launch { userRepo.setOnlineStatus(false) }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val profileState by mainViewModel.myProfile.collectAsStateWithLifecycle()
    val privateSettings by mainViewModel.privateSettings.collectAsStateWithLifecycle()
    val conversationsState by mainViewModel.conversations.collectAsStateWithLifecycle()
    val contacts by mainViewModel.contacts.collectAsStateWithLifecycle()
    val directoryUsers by mainViewModel.directoryUsers.collectAsStateWithLifecycle()
    val statuses by mainViewModel.statuses.collectAsStateWithLifecycle()
    val calls by mainViewModel.calls.collectAsStateWithLifecycle()
    val feedbackMessage by mainViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isSaving by mainViewModel.isSaving.collectAsStateWithLifecycle()

    when (val state = profileState) {
        is UiState.Loading -> {
            MensagemBackdrop(wallpaperId = appearancePrefs.wallpaperId) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MensagemLogo(size = 72.dp, glowEnabled = true)
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        is UiState.Error -> {
            MensagemBackdrop(wallpaperId = appearancePrefs.wallpaperId) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    GlassCard {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(onClick = onSignOut) {
                                Text("Sair da conta")
                            }
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val myProfile = state.data
            if (myProfile == null) {
                OnboardingProfileScreen(
                    initialName = currentUser.displayName.orEmpty(),
                    initialEmail = currentUser.email.orEmpty(),
                    isSaving = isSaving,
                    errorNotice = feedbackMessage,
                    onSaveProfile = { displayName, username, phone, bio, avatarBase64 ->
                        mainViewModel.completeOnboarding(displayName, username, phone, bio, avatarBase64)
                    }
                )
            } else {
                var selectedTab by rememberSaveable { mutableStateOf(MainTab.CONVERSATIONS) }
                var activeChatId by rememberSaveable { mutableStateOf<String?>(null) }
                var activeCallId by rememberSaveable { mutableStateOf<String?>(null) }
                var showAiScreen by rememberSaveable { mutableStateOf(false) }

                val incomingCall = remember(calls, uid, activeCallId) {
                    calls.firstOrNull {
                        it.status == "ringing" && it.callerId != uid && it.id != activeCallId
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        activeCallId != null -> {
                            val callId = activeCallId!!
                            val callViewModel: CallViewModel = viewModel(
                                key = "call_${uid}_$callId",
                                factory = viewModelFactory {
                                    initializer {
                                        CallViewModel(
                                            currentUserId = uid,
                                            callId = callId,
                                            callRepo = callRepo,
                                            webRtcController = webRtcController
                                        )
                                    }
                                }
                            )
                            ActiveCallScreen(
                                currentUserId = uid,
                                viewModel = callViewModel,
                                onCallClosed = { activeCallId = null }
                            )
                        }

                        showAiScreen -> {
                            val aiViewModel: AiViewModel = viewModel(
                                key = "ai_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        AiViewModel(
                                            currentUserId = uid,
                                            aiRepo = aiRepo
                                        )
                                    }
                                }
                            )
                            MensagemAiScreen(
                                viewModel = aiViewModel,
                                onBack = { showAiScreen = false }
                            )
                        }

                        activeChatId != null -> {
                            val chatId = activeChatId!!
                            val audioScope = rememberCoroutineScope()
                            val chatViewModel: ChatViewModel = viewModel(
                                key = "chat_${uid}_$chatId",
                                factory = viewModelFactory {
                                    initializer {
                                        ChatViewModel(
                                            currentUserId = uid,
                                            conversationId = chatId,
                                            myDisplayName = myProfile.displayName,
                                            messagingRepo = messagingRepo,
                                            aiRepo = aiRepo,
                                            audioManager = AudioVoiceManager(appContext, audioScope)
                                        )
                                    }
                                }
                            )
                            val convList = (conversationsState as? UiState.Success)?.data.orEmpty()
                            ChatScreen(
                                currentUserId = uid,
                                wallpaperId = appearancePrefs.wallpaperId,
                                viewModel = chatViewModel,
                                allConversations = convList,
                                contacts = contacts,
                                directoryUsers = directoryUsers,
                                onBack = { activeChatId = null },
                                onStartVoiceCall = { peerUid, peerName, participants ->
                                    mainViewModel.initiateCall(
                                        calleeId = peerUid,
                                        calleeName = peerName,
                                        participantUids = participants,
                                        callType = "audio"
                                    ) { newCallId -> activeCallId = newCallId }
                                },
                                onStartVideoCall = { peerUid, peerName, participants ->
                                    mainViewModel.initiateCall(
                                        calleeId = peerUid,
                                        calleeName = peerName,
                                        participantUids = participants,
                                        callType = "video"
                                    ) { newCallId -> activeCallId = newCallId }
                                }
                            )
                        }

                        else -> {
                            if (selectedTab != MainTab.CONVERSATIONS) {
                                BackHandler { selectedTab = MainTab.CONVERSATIONS }
                            }
                            MainTabbedShell(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                currentUserId = uid,
                                myProfile = myProfile,
                                privateSettings = privateSettings,
                                appearancePrefs = appearancePrefs,
                                conversationsState = conversationsState,
                                contacts = contacts,
                                directoryUsers = directoryUsers,
                                statuses = statuses,
                                calls = calls,
                                isSaving = isSaving,
                                onOpenConversation = { activeChatId = it },
                                onOpenAiAssistant = { showAiScreen = true },
                                onStartDirectChat = { peerUid, peerName, peerAvatar ->
                                    mainViewModel.openDirectChat(peerUid, peerName, peerAvatar) { convId ->
                                        activeChatId = convId
                                    }
                                },
                                onCreateRoom = { type, title, desc, selected, allowMsg, allowInv ->
                                    mainViewModel.createRoom(type, title, desc, selected, allowMsg, allowInv) { convId ->
                                        activeChatId = convId
                                    }
                                },
                                onTogglePin = mainViewModel::togglePinConversation,
                                onToggleFavorite = mainViewModel::toggleFavoriteConversation,
                                onAddContact = mainViewModel::addContact,
                                onToggleFavoriteContact = mainViewModel::toggleFavoriteContact,
                                onToggleBlockContact = mainViewModel::toggleBlockContact,
                                onRemoveContact = mainViewModel::removeContact,
                                onPublishStatus = mainViewModel::publishStatus,
                                onMarkStatusViewed = mainViewModel::markStatusViewed,
                                onDeleteStatus = mainViewModel::deleteStatus,
                                onStartCall = { peerUid, peerName, isVideo ->
                                    mainViewModel.initiateCall(
                                        calleeId = peerUid,
                                        calleeName = peerName,
                                        participantUids = listOf(uid, peerUid),
                                        callType = if (isVideo) "video" else "audio"
                                    ) { newCallId -> activeCallId = newCallId }
                                },
                                onRejoinCall = { activeCallId = it },
                                onUpdateProfile = mainViewModel::updateProfile,
                                onUpdatePrivacy = mainViewModel::updatePrivacy,
                                onUpdateAppearance = mainViewModel::updateAppearance,
                                onUpdateSecurity = mainViewModel::updatePinLock,
                                onSignOut = onSignOut
                            )
                        }
                    }

                    // Incoming Call Floating Overlay
                    AnimatedVisibility(
                        visible = incomingCall != null,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        incomingCall?.let { call ->
                            IncomingCallBanner(
                                call = call,
                                onAccept = {
                                    mainViewModel.answerIncomingCall(
                                        callId = call.id,
                                        isVideo = call.callType == "video"
                                    ) {
                                        activeCallId = call.id
                                    }
                                },
                                onDecline = {
                                    mainViewModel.declineIncomingCall(call.id)
                                }
                            )
                        }
                    }

                    // Global Feedback Snackbar
                    feedbackMessage?.let { msg ->
                        Snackbar(
                            action = {
                                TextButton(onClick = { mainViewModel.clearFeedback() }) {
                                    Text("OK", color = CyanPrimary)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 86.dp)
                        ) {
                            Text(msg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabbedShell(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    currentUserId: String,
    myProfile: com.example.data.model.UserProfile,
    privateSettings: com.example.data.model.PrivateUserSettings?,
    appearancePrefs: LocalAppearancePrefs,
    conversationsState: UiState<List<com.example.data.model.Conversation>>,
    contacts: List<com.example.data.model.ContactEntry>,
    directoryUsers: List<com.example.data.model.DirectoryUser>,
    statuses: List<com.example.data.model.StatusPost>,
    calls: List<CallSession>,
    isSaving: Boolean,
    onOpenConversation: (String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onStartDirectChat: (String, String, String?) -> Unit,
    onCreateRoom: (String, String, String, List<com.example.data.model.ContactEntry>, Boolean, Boolean) -> Unit,
    onTogglePin: (com.example.data.model.Conversation) -> Unit,
    onToggleFavorite: (com.example.data.model.Conversation) -> Unit,
    onAddContact: (com.example.data.model.DirectoryUser) -> Unit,
    onToggleFavoriteContact: (com.example.data.model.ContactEntry) -> Unit,
    onToggleBlockContact: (com.example.data.model.ContactEntry) -> Unit,
    onRemoveContact: (String) -> Unit,
    onPublishStatus: (String, String, String, String, String?) -> Unit,
    onMarkStatusViewed: (com.example.data.model.StatusPost, String?) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onStartCall: (String, String, Boolean) -> Unit,
    onRejoinCall: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String?) -> Unit,
    onUpdatePrivacy: (String, String, String) -> Unit,
    onUpdateAppearance: (String, String, String, Float, String) -> Unit,
    onUpdateSecurity: (Boolean, String, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val extra = LocalMensagemColors.current
    val primary = MaterialTheme.colorScheme.primary

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        MensagemBackdrop(wallpaperId = appearancePrefs.wallpaperId) {
            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    NavigationRail(
                        containerColor = extra.glassFill,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MensagemLogo(
                            size = 38.dp,
                            glowEnabled = true,
                            modifier = Modifier.clickable(onClick = onOpenAiAssistant)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TabContentArea(
                            selectedTab = selectedTab,
                            currentUserId = currentUserId,
                            myProfile = myProfile,
                            privateSettings = privateSettings,
                            appearancePrefs = appearancePrefs,
                            conversationsState = conversationsState,
                            contacts = contacts,
                            directoryUsers = directoryUsers,
                            statuses = statuses,
                            calls = calls,
                            isSaving = isSaving,
                            onOpenConversation = onOpenConversation,
                            onOpenAiAssistant = onOpenAiAssistant,
                            onOpenProfile = { onSelectTab(MainTab.PROFILE) },
                            onStartDirectChat = onStartDirectChat,
                            onCreateRoom = onCreateRoom,
                            onTogglePin = onTogglePin,
                            onToggleFavorite = onToggleFavorite,
                            onAddContact = onAddContact,
                            onToggleFavoriteContact = onToggleFavoriteContact,
                            onToggleBlockContact = onToggleBlockContact,
                            onRemoveContact = onRemoveContact,
                            onPublishStatus = onPublishStatus,
                            onMarkStatusViewed = onMarkStatusViewed,
                            onDeleteStatus = onDeleteStatus,
                            onStartCall = onStartCall,
                            onRejoinCall = onRejoinCall,
                            onUpdateProfile = onUpdateProfile,
                            onUpdatePrivacy = onUpdatePrivacy,
                            onUpdateAppearance = onUpdateAppearance,
                            onUpdateSecurity = onUpdateSecurity,
                            onSignOut = onSignOut
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Surface(
                            color = extra.glassFill,
                            tonalElevation = 8.dp
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                MainTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == tab,
                                        onClick = { onSelectTab(tab) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = primary,
                                            selectedTextColor = primary,
                                            indicatorColor = primary.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(innerPadding)
                    ) {
                        TabContentArea(
                            selectedTab = selectedTab,
                            currentUserId = currentUserId,
                            myProfile = myProfile,
                            privateSettings = privateSettings,
                            appearancePrefs = appearancePrefs,
                            conversationsState = conversationsState,
                            contacts = contacts,
                            directoryUsers = directoryUsers,
                            statuses = statuses,
                            calls = calls,
                            isSaving = isSaving,
                            onOpenConversation = onOpenConversation,
                            onOpenAiAssistant = onOpenAiAssistant,
                            onOpenProfile = { onSelectTab(MainTab.PROFILE) },
                            onStartDirectChat = onStartDirectChat,
                            onCreateRoom = onCreateRoom,
                            onTogglePin = onTogglePin,
                            onToggleFavorite = onToggleFavorite,
                            onAddContact = onAddContact,
                            onToggleFavoriteContact = onToggleFavoriteContact,
                            onToggleBlockContact = onToggleBlockContact,
                            onRemoveContact = onRemoveContact,
                            onPublishStatus = onPublishStatus,
                            onMarkStatusViewed = onMarkStatusViewed,
                            onDeleteStatus = onDeleteStatus,
                            onStartCall = onStartCall,
                            onRejoinCall = onRejoinCall,
                            onUpdateProfile = onUpdateProfile,
                            onUpdatePrivacy = onUpdatePrivacy,
                            onUpdateAppearance = onUpdateAppearance,
                            onUpdateSecurity = onUpdateSecurity,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContentArea(
    selectedTab: MainTab,
    currentUserId: String,
    myProfile: com.example.data.model.UserProfile,
    privateSettings: com.example.data.model.PrivateUserSettings?,
    appearancePrefs: LocalAppearancePrefs,
    conversationsState: UiState<List<com.example.data.model.Conversation>>,
    contacts: List<com.example.data.model.ContactEntry>,
    directoryUsers: List<com.example.data.model.DirectoryUser>,
    statuses: List<com.example.data.model.StatusPost>,
    calls: List<CallSession>,
    isSaving: Boolean,
    onOpenConversation: (String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartDirectChat: (String, String, String?) -> Unit,
    onCreateRoom: (String, String, String, List<com.example.data.model.ContactEntry>, Boolean, Boolean) -> Unit,
    onTogglePin: (com.example.data.model.Conversation) -> Unit,
    onToggleFavorite: (com.example.data.model.Conversation) -> Unit,
    onAddContact: (com.example.data.model.DirectoryUser) -> Unit,
    onToggleFavoriteContact: (com.example.data.model.ContactEntry) -> Unit,
    onToggleBlockContact: (com.example.data.model.ContactEntry) -> Unit,
    onRemoveContact: (String) -> Unit,
    onPublishStatus: (String, String, String, String, String?) -> Unit,
    onMarkStatusViewed: (com.example.data.model.StatusPost, String?) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onStartCall: (String, String, Boolean) -> Unit,
    onRejoinCall: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String?) -> Unit,
    onUpdatePrivacy: (String, String, String) -> Unit,
    onUpdateAppearance: (String, String, String, Float, String) -> Unit,
    onUpdateSecurity: (Boolean, String, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    when (selectedTab) {
        MainTab.CONVERSATIONS -> ConversationsScreen(
            currentUserId = currentUserId,
            myProfile = myProfile,
            conversationsState = conversationsState,
            contacts = contacts,
            directoryUsers = directoryUsers,
            onOpenConversation = onOpenConversation,
            onOpenAiAssistant = onOpenAiAssistant,
            onOpenProfile = onOpenProfile,
            onStartDirectChat = onStartDirectChat,
            onCreateRoom = onCreateRoom,
            onTogglePin = onTogglePin,
            onToggleFavorite = onToggleFavorite
        )
        MainTab.CONTACTS -> ContactsScreen(
            myProfile = myProfile,
            contacts = contacts,
            directoryUsers = directoryUsers,
            onAddContact = onAddContact,
            onToggleFavorite = onToggleFavoriteContact,
            onToggleBlock = onToggleBlockContact,
            onRemoveContact = onRemoveContact,
            onStartChat = onStartDirectChat,
            onStartCall = onStartCall
        )
        MainTab.STATUS -> StatusScreen(
            currentUserId = currentUserId,
            myProfile = myProfile,
            statuses = statuses,
            onPublishStatus = onPublishStatus,
            onViewAndReact = onMarkStatusViewed,
            onDeleteStatus = onDeleteStatus
        )
        MainTab.CALLS -> CallsScreen(
            currentUserId = currentUserId,
            calls = calls,
            contacts = contacts,
            onStartCall = onStartCall,
            onRejoinCall = onRejoinCall
        )
        MainTab.PROFILE -> ProfileAndSettingsScreen(
            myProfile = myProfile,
            privateSettings = privateSettings,
            appearancePrefs = appearancePrefs,
            isSaving = isSaving,
            onUpdateProfile = onUpdateProfile,
            onUpdatePrivacy = onUpdatePrivacy,
            onUpdateAppearance = onUpdateAppearance,
            onUpdateSecurity = onUpdateSecurity,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun IncomingCallBanner(
    call: CallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    GlassCard(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(name = call.callerName, avatarBase64 = null, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = call.callerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (call.callType == "video") "Chamada de vídeo recebida..." else "Chamada de voz recebida...",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanPrimary
                )
            }
            IconButton(
                onClick = onDecline,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(DangerRed)
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = "Recusar", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onAccept,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OnlineGreen)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = "Atender", tint = DeepBlack)
            }
        }
    }
}

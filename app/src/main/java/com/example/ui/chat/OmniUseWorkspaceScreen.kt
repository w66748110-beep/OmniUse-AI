package com.example.ui.chat

import android.Manifest
import android.app.Activity
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatBubbleAppearance
import com.example.data.ChatExportPayload
import com.example.data.ChatFileExporter
import com.example.data.ChatSession
import com.example.data.ConversationMode
import com.example.data.CharacterCustomizationDefaults
import com.example.data.CustomCharacter
import com.example.notifications.OmniUseNotificationManager
import com.example.speech.TextToSpeechManager
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Violet500
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WorkspaceTab {
    CHAT,
    HOME_CHARACTERS
}

@Composable
fun OmniUseWorkspaceScreen(
    viewModel: ChatViewModel,
    isGuestMode: Boolean,
    userDisplayName: String,
    userEmail: String,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentTab by rememberSaveable { mutableStateOf(WorkspaceTab.CHAT) }

    BackHandler(enabled = currentTab == WorkspaceTab.HOME_CHARACTERS) {
        currentTab = WorkspaceTab.CHAT
    }

    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val bubbleAppearance by viewModel.bubbleAppearance.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val activeVoiceConfig by viewModel.activeVoiceConfig.collectAsStateWithLifecycle()
    val availableDeviceVoices by viewModel.availableDeviceVoices.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val finalTranscript by viewModel.finalTranscript.collectAsStateWithLifecycle()
    val localStorageStats by viewModel.localStorageStats.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val highlightedMessageId by viewModel.highlightedMessageId.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val detectedError by viewModel.detectedError.collectAsStateWithLifecycle()
    val summaryState by viewModel.summaryState.collectAsStateWithLifecycle()
    val handsFreeState by viewModel.handsFreeState.collectAsStateWithLifecycle()
    val audioRmsDb by viewModel.audioRmsDb.collectAsStateWithLifecycle()
    val customCharacters by viewModel.customCharacters.collectAsStateWithLifecycle()
    val activeCustomCharacter by viewModel.activeCustomCharacter.collectAsStateWithLifecycle()
    val characterEditorState by viewModel.characterEditorState.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportAllSessions by remember { mutableStateOf(false) }
    var exportPreviewPayload by remember { mutableStateOf<ChatExportPayload?>(null) }
    var pendingSaveContent by remember { mutableStateOf<String?>(null) }
    var showModeMenu by remember { mutableStateOf(false) }
    var suggestedPromptsExpanded by rememberSaveable { mutableStateOf(true) }
    var inputText by rememberSaveable { mutableStateOf("") }
    var dictationBaseText by remember { mutableStateOf("") }
    var pendingHandsFreeLaunch by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val contentToSave = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && contentToSave != null) {
            scope.launch {
                val writeResult = withContext(Dispatchers.IO) {
                    ChatFileExporter.writeTextToUri(context, uri, contentToSave)
                }
                writeResult.onSuccess {
                    showExportDialog = false
                    viewModel.showToast("Saved chat history .txt file to device storage.")
                }.onFailure { err ->
                    viewModel.showToast(err.localizedMessage ?: "Failed to save chat history file.")
                }
            }
        }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val dictated = matches?.firstOrNull()?.trim().orEmpty()
            if (dictated.isNotEmpty()) {
                inputText = mergeDictationText(dictationBaseText, dictated)
            }
        }
    }

    val launchSpeechInput: () -> Unit = {
        if (viewModel.isDirectSpeechRecognitionAvailable()) {
            val started = viewModel.startDictation()
            if (!started) {
                runCatching {
                    fallbackSpeechLauncher.launch(viewModel.buildSpeechFallbackIntent())
                }.onFailure {
                    viewModel.showToast("Speech recognition is not available on this device.")
                }
            }
        } else {
            runCatching {
                fallbackSpeechLauncher.launch(viewModel.buildSpeechFallbackIntent())
            }.onFailure {
                viewModel.showToast("Speech recognition is not available on this device.")
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onAudioPermissionResult(granted)
        if (granted) {
            if (pendingHandsFreeLaunch) {
                pendingHandsFreeLaunch = false
                viewModel.startHandsFreeMode()
            } else {
                launchSpeechInput()
            }
        } else {
            pendingHandsFreeLaunch = false
        }
    }

    LaunchedEffect(partialTranscript, isListening) {
        if (isListening && partialTranscript.isNotBlank()) {
            inputText = mergeDictationText(dictationBaseText, partialTranscript)
        }
    }

    LaunchedEffect(finalTranscript) {
        val finalized = finalTranscript
        if (!finalized.isNullOrBlank()) {
            inputText = mergeDictationText(dictationBaseText, finalized)
            viewModel.consumeFinalTranscript()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !viewModel.hasPromptedForNotifications() &&
            !hasNotificationPermission
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(showExportDialog, exportAllSessions) {
        if (showExportDialog) {
            exportPreviewPayload = null
            exportPreviewPayload = viewModel.buildExportPayload(exportAllSessions)
        } else {
            exportPreviewPayload = null
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            selectedModel = selectedModel,
            selectedLanguage = selectedLanguage,
            bubbleAppearance = bubbleAppearance,
            activeVoiceConfig = activeVoiceConfig,
            localStorageStats = localStorageStats,
            notificationsEnabled = notificationsEnabled,
            hasNotificationPermission = hasNotificationPermission,
            isGuestMode = isGuestMode,
            userEmail = userEmail,
            onSelectModel = { viewModel.selectModel(it) },
            onSelectLanguage = { viewModel.selectLanguage(it) },
            onSelectBubbleTheme = { viewModel.selectBubbleTheme(it) },
            onSelectBubbleStyle = { viewModel.selectBubbleStyle(it) },
            onOpenVoicePicker = {
                showSettingsDialog = false
                viewModel.prepareVoicePicker()
                showVoiceDialog = true
            },
            onOpenExportHistory = {
                showSettingsDialog = false
                showExportDialog = true
            },
            onToggleNotifications = { enable ->
                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setNotificationsEnabled(enable)
                }
            },
            onSendTestNotification = { viewModel.sendTestNotification() },
            onOpenSystemNotificationSettings = {
                OmniUseNotificationManager.openSystemNotificationSettings(context)
            },
            onSignInWithGoogle = {
                showSettingsDialog = false
                onSignInWithGoogle()
            },
            onSignOut = {
                showSettingsDialog = false
                onSignOut()
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showVoiceDialog) {
        CharacterVoiceDialog(
            voiceConfig = activeVoiceConfig,
            availableDeviceVoices = availableDeviceVoices,
            isPreviewing = speakingMessageId == TextToSpeechManager.PREVIEW_MESSAGE_ID,
            onUpdateVoice = { viewModel.updateCharacterVoice(it) },
            onPreviewVoice = { cfg, sample -> viewModel.previewCharacterVoice(cfg, sample) },
            onStopPreview = { viewModel.stopSpeechPreview() },
            onDismiss = { showVoiceDialog = false }
        )
    }

    if (showSearchDialog) {
        HistorySearchDialog(
            query = searchQuery,
            results = searchResults,
            onQueryChange = { viewModel.updateSearchQuery(it) },
            onSelectResult = { result ->
                viewModel.openSearchResult(result)
                showSearchDialog = false
            },
            onDismiss = { showSearchDialog = false }
        )
    }

    if (showExportDialog) {
        ExportHistoryDialog(
            includeAllSessions = exportAllSessions,
            payload = exportPreviewPayload,
            localStorageStats = localStorageStats,
            onSelectScope = { exportAllSessions = it },
            onShareFile = { payload ->
                ChatFileExporter.shareTextFile(context, payload.fileName, payload.content)
                    .onSuccess {
                        showExportDialog = false
                    }
                    .onFailure { err ->
                        viewModel.showToast(err.localizedMessage ?: "Unable to share exported file.")
                    }
            },
            onSaveToDevice = { payload ->
                pendingSaveContent = payload.content
                saveDocumentLauncher.launch(payload.fileName)
            },
            onDismiss = { showExportDialog = false }
        )
    }

    detectedError?.let { errState ->
        ChatErrorRecoveryDialog(
            errorState = errState,
            onRestartAndRefresh = {
                val restored = viewModel.restartAndRefreshChatArea()
                if (!restored.isNullOrBlank()) {
                    inputText = restored
                }
            },
            onRetry = {
                viewModel.retryFailedPrompt()
            },
            onDismiss = {
                viewModel.dismissDetectedError()
            }
        )
    }

    summaryState?.let { sumState ->
        ConversationSummaryDialog(
            state = sumState,
            isSpeaking = speakingMessageId == ChatViewModel.SUMMARY_TTS_ID,
            onCopySummary = { summaryText ->
                clipboard.setText(AnnotatedString(summaryText))
                viewModel.showToast("Summary copied to clipboard.")
            },
            onReadAloud = { summaryText ->
                viewModel.readSummaryAloud(summaryText)
            },
            onOpenSession = { session ->
                viewModel.selectSession(session)
            },
            onDismiss = {
                viewModel.closeSummaryDialog()
            }
        )
    }

    characterEditorState?.let { editorState ->
        CustomCharacterEditorSheet(
            initialCharacter = editorState.character,
            isEditing = editorState.isEditing,
            onSave = { character -> viewModel.saveCustomCharacter(character) },
            onDelete = { id -> viewModel.deleteCustomCharacter(id) },
            onDismiss = { viewModel.closeCharacterEditor() }
        )
    }

    HandsFreeVoiceOverlay(
        state = handsFreeState,
        audioRmsDb = audioRmsDb,
        selectedMode = selectedMode,
        onInterruptSpeaking = { viewModel.interruptHandsFreeSpeaking() },
        onTogglePause = { viewModel.togglePauseHandsFree() },
        onCycleMode = { viewModel.cycleMode() },
        onClose = { viewModel.stopHandsFreeMode() }
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Obsidian950)) {
        val isExpandedWidth = maxWidth >= 840.dp

        val drawerContent: @Composable (Boolean) -> Unit = { showClose ->
            OmniUseDrawerContent(
                selectedMode = selectedMode,
                selectedModel = selectedModel,
                selectedLanguage = selectedLanguage,
                sessionsState = sessionsState,
                activeSessionId = activeSessionId,
                searchQuery = searchQuery,
                searchResults = searchResults,
                isGuestMode = isGuestMode,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                showCloseButton = showClose,
                onCloseDrawer = { scope.launch { drawerState.close() } },
                onNewChat = {
                    viewModel.startNewSession(selectedMode)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSelectMode = { mode ->
                    viewModel.selectMode(mode)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSelectSession = { session ->
                    viewModel.selectSession(session)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onSelectSearchResult = { result ->
                    viewModel.openSearchResult(result)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onDeleteSession = { sessionId ->
                    viewModel.deleteSession(sessionId)
                },
                onSummarizeSession = { session ->
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    viewModel.summarizeSession(session)
                },
                onExportHistory = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showExportDialog = true
                },
                onOpenSettings = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    showSettingsDialog = true
                },
                customCharacters = customCharacters,
                activeCustomCharacter = activeCustomCharacter,
                onCreateCharacter = {
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    viewModel.openCharacterCreator()
                },
                onSelectCharacter = { character ->
                    viewModel.selectCustomCharacter(character)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onEditCharacter = { character ->
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                    viewModel.openCharacterEditor(character)
                },
                onNavigateHome = {
                    currentTab = WorkspaceTab.HOME_CHARACTERS
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                }
            )
        }

        val mainWorkspace: @Composable () -> Unit = {
            Scaffold(
                containerColor = Obsidian950,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = Obsidian900,
                        contentColor = TextPrimary,
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("workspace_bottom_navigation")
                    ) {
                        NavigationBarItem(
                            selected = currentTab == WorkspaceTab.HOME_CHARACTERS,
                            onClick = { currentTab = WorkspaceTab.HOME_CHARACTERS },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = stringResource(R.string.nav_characters_home)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_characters_home),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Indigo400,
                                selectedTextColor = Indigo400,
                                indicatorColor = Indigo600.copy(alpha = 0.25f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_tab_characters")
                        )
                        NavigationBarItem(
                            selected = currentTab == WorkspaceTab.CHAT,
                            onClick = { currentTab = WorkspaceTab.CHAT },
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = stringResource(R.string.nav_chat_workspace)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.nav_chat_workspace),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Indigo400,
                                selectedTextColor = Indigo400,
                                indicatorColor = Indigo600.copy(alpha = 0.25f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_tab_chat")
                        )
                    }
                },
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Obsidian950)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!isExpandedWidth) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("open_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = stringResource(R.string.cd_open_menu),
                                            tint = TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = Emerald400.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.25f)),
                                    shape = CircleShape
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Emerald400)
                                        )
                                        Text(
                                            text = "Gemini",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Emerald400
                                        )
                                    }
                                }
                                if (isGuestMode) {
                                    Surface(
                                        onClick = { showSettingsDialog = true },
                                        color = Amber400.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.35f)),
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("guest_mode_badge")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.guest_mode_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Amber300,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (currentTab == WorkspaceTab.CHAT) {
                                    IconButton(
                                        onClick = { currentTab = WorkspaceTab.HOME_CHARACTERS },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("topbar_home_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = stringResource(R.string.characters_home_title),
                                            tint = Indigo400
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { currentTab = WorkspaceTab.CHAT },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("topbar_chat_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = stringResource(R.string.nav_chat_workspace),
                                            tint = Indigo400
                                        )
                                    }
                                }
                                ModeSelectorPill(
                                    selectedMode = selectedMode,
                                    expanded = showModeMenu,
                                    onToggleExpanded = { showModeMenu = it },
                                    onSelectMode = { viewModel.selectMode(it) }
                                )
                                IconButton(
                                    onClick = {
                                        val restored = viewModel.restartAndRefreshChatArea()
                                        if (!restored.isNullOrBlank()) {
                                            inputText = restored
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_refresh_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh_chat),
                                        tint = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.cd_open_settings),
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Obsidian800)

                        // Mode & Language Context Bar
                        val accent = selectedMode.accentColor()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Obsidian900.copy(alpha = 0.85f))
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isCustomActive = (selectedMode == ConversationMode.GENERAL_ROLEPLAY && activeCustomCharacter != null)
                            val bannerIcon = if (isCustomActive) {
                                CharacterCustomizationDefaults.resolveAvatarIcon(activeCustomCharacter?.avatarIconId)
                            } else {
                                selectedMode.modeIcon()
                            }
                            val bannerColor = if (isCustomActive) {
                                CharacterCustomizationDefaults.resolveAccentColor(activeCustomCharacter?.colorAccentId)
                            } else {
                                accent
                            }
                            val bannerText = if (isCustomActive) {
                                "${activeCustomCharacter?.name} Active • ${activeCustomCharacter?.tagline?.ifBlank { "Custom Persona" }}"
                            } else {
                                selectedMode.contextBanner
                            }

                            Icon(
                                imageVector = bannerIcon,
                                contentDescription = null,
                                tint = bannerColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = bannerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCustomActive) bannerColor else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val currentSessions = (sessionsState as? UiState.Success)?.data.orEmpty()
                                    val currentSession = currentSessions.firstOrNull { it.id == activeSessionId }
                                        ?: ChatSession(
                                            id = activeSessionId ?: "active",
                                            userId = "",
                                            title = selectedMode.title,
                                            modeId = selectedMode.id
                                        )
                                    viewModel.summarizeSession(currentSession)
                                },
                                color = Obsidian850,
                                border = BorderStroke(1.dp, Obsidian700),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_summarize_chat_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.cd_summarize_session),
                                        tint = Indigo400,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSearchDialog = true },
                                color = Obsidian850,
                                border = BorderStroke(
                                    1.dp,
                                    if (searchQuery.isNotBlank()) Indigo400 else Obsidian700
                                ),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("open_search_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.cd_search_history),
                                        tint = if (searchQuery.isNotBlank()) Indigo400 else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        showSettingsDialog = true
                                    }
                                },
                                color = Obsidian850,
                                border = BorderStroke(1.dp, Obsidian700),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("context_notifications_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (notificationsEnabled && hasNotificationPermission) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = stringResource(R.string.cd_notifications_status),
                                        tint = if (notificationsEnabled && hasNotificationPermission) Indigo400 else TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSettingsDialog = true },
                                color = Obsidian850,
                                border = BorderStroke(1.dp, Obsidian700),
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("context_language_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = stringResource(R.string.cd_open_settings),
                                        tint = Indigo400,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = selectedLanguage.nativeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Obsidian800)
                    }
                }
            ) { innerPadding ->
                if (currentTab == WorkspaceTab.HOME_CHARACTERS) {
                    val currentSessions = (sessionsState as? UiState.Success)?.data.orEmpty()
                    CharactersHomeScreen(
                        customCharacters = customCharacters,
                        activeCustomCharacter = activeCustomCharacter,
                        recentSessions = currentSessions,
                        onCreateCharacter = { viewModel.openCharacterCreator() },
                        onStartChatWithCharacter = { char ->
                            viewModel.startChatWithCharacter(char)
                            currentTab = WorkspaceTab.CHAT
                        },
                        onStartChatWithTemplate = { template ->
                            viewModel.startChatWithTemplate(template)
                            currentTab = WorkspaceTab.CHAT
                        },
                        onCloneTemplate = { template ->
                            viewModel.cloneTemplateIntoEditor(template)
                        },
                        onEditCharacter = { char -> viewModel.openCharacterEditor(char) },
                        onDeleteCharacter = { id -> viewModel.deleteCustomCharacter(id) },
                        onSelectMode = { mode ->
                            viewModel.selectMode(mode)
                            viewModel.startNewSession(mode)
                            currentTab = WorkspaceTab.CHAT
                        },
                        onOpenSession = { session ->
                            viewModel.selectSession(session)
                            currentTab = WorkspaceTab.CHAT
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                    // Error Banner
                    errorBanner?.let { errMsg ->
                        Surface(
                            color = Rose400.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Rose400.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Rose300,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val restored = viewModel.restartAndRefreshChatArea()
                                        if (!restored.isNullOrBlank()) {
                                            inputText = restored
                                        }
                                    },
                                    border = BorderStroke(1.dp, Rose300.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose300),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("banner_restart_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.restart_and_refresh),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.dismissError() },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss error",
                                        tint = Rose300,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Message Stream
                    val listState = rememberLazyListState()
                    val loadedMessages = (messagesState as? UiState.Success)?.data.orEmpty()

                    LaunchedEffect(loadedMessages.size, streamingText.length, isGenerating, highlightedMessageId) {
                        val totalItems = loadedMessages.size + if (isGenerating) 1 else 0
                        if (highlightedMessageId == null && totalItems > 0) {
                            listState.animateScrollToItem(totalItems - 1)
                        }
                    }

                    LaunchedEffect(highlightedMessageId, loadedMessages) {
                        val targetId = highlightedMessageId ?: return@LaunchedEffect
                        val targetIndex = loadedMessages.indexOfFirst { it.id == targetId }
                        if (targetIndex >= 0) {
                            listState.animateScrollToItem(targetIndex)
                            delay(2500L)
                            viewModel.clearHighlightedMessage()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (messagesState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = Indigo400)
                                }
                            }
                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (messagesState as UiState.Error).message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Rose300
                                    )
                                }
                            }
                            is UiState.Success -> {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 780.dp)
                                ) {
                                    items(loadedMessages, key = { it.id }) { msg ->
                                        Box(modifier = Modifier.animateItem()) {
                                            ChatMessageItem(
                                                message = msg,
                                                isSpeaking = speakingMessageId == msg.id,
                                                isHighlighted = highlightedMessageId == msg.id,
                                                bubbleAppearance = bubbleAppearance,
                                                onCopyText = { textToCopy ->
                                                    clipboard.setText(AnnotatedString(textToCopy))
                                                    viewModel.showToast("Copied response to clipboard")
                                                },
                                                onToggleReadAloud = { viewModel.toggleReadAloud(msg) }
                                            )
                                        }
                                    }

                                    if (isGenerating) {
                                        item(key = "streaming_bubble") {
                                            StreamingResponseBubble(
                                                mode = selectedMode,
                                                partialText = streamingText,
                                                bubbleAppearance = bubbleAppearance
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Mode-Adaptive Suggested Prompts Section
                    SuggestedPromptsSection(
                        selectedMode = selectedMode,
                        isGenerating = isGenerating,
                        expanded = suggestedPromptsExpanded,
                        onToggleExpanded = { suggestedPromptsExpanded = !suggestedPromptsExpanded },
                        onSelectPrompt = { prompt ->
                            if (!isGenerating) {
                                viewModel.sendMessage(prompt)
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    // Bottom Chat Input Card
                    Surface(
                        color = Obsidian850,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 780.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            TextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            if (isListening) R.string.dictation_listening else R.string.message_placeholder
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isListening) Indigo400 else TextMuted
                                    )
                                },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = Indigo400
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_input")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { viewModel.cycleMode() },
                                        color = Obsidian900,
                                        border = BorderStroke(1.dp, Obsidian800),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("mode_cycle_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(selectedMode.accentColor())
                                            )
                                            Text(
                                                text = selectedMode.shortTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Repeat,
                                                contentDescription = null,
                                                tint = TextMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            viewModel.prepareVoicePicker()
                                            showVoiceDialog = true
                                        },
                                        color = Obsidian900,
                                        border = BorderStroke(1.dp, Obsidian800),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("character_voice_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RecordVoiceOver,
                                                contentDescription = stringResource(R.string.cd_character_voice),
                                                tint = Indigo400,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = activeVoiceConfig.preset.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                val micPulseTransition = rememberInfiniteTransition(label = "mic_pulse")
                                val micPulseAlpha by micPulseTransition.animateFloat(
                                    initialValue = 0.55f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "mic_alpha"
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            if (isListening) {
                                                viewModel.stopDictation()
                                            } else if (!isGenerating) {
                                                dictationBaseText = inputText
                                                if (!viewModel.hasAudioPermission()) {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                } else {
                                                    launchSpeechInput()
                                                }
                                            }
                                        },
                                        enabled = !isGenerating,
                                        color = if (isListening) Rose400.copy(alpha = 0.16f) else Obsidian900,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isListening) Rose400.copy(alpha = micPulseAlpha) else Obsidian800
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("mic_dictate_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                                contentDescription = stringResource(
                                                    if (isListening) R.string.cd_stop_dictation else R.string.cd_start_dictation
                                                ),
                                                tint = when {
                                                    isListening -> Rose400.copy(alpha = micPulseAlpha)
                                                    !isGenerating -> Indigo400
                                                    else -> TextMuted
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    val canSend = inputText.isNotBlank() && !isGenerating
                                    Surface(
                                        onClick = {
                                            if (canSend) {
                                                if (isListening) {
                                                    viewModel.stopDictation()
                                                }
                                                val toSend = inputText
                                                inputText = ""
                                                dictationBaseText = ""
                                                viewModel.sendMessage(toSend)
                                            }
                                        },
                                        enabled = canSend,
                                        color = if (canSend) Indigo600 else Obsidian800,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isGenerating) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    color = Indigo400,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = stringResource(R.string.cd_send_message),
                                                    tint = if (canSend) Color.White else TextMuted,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        if (isExpandedWidth) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(drawerContainerColor = Obsidian900) {
                        drawerContent(false)
                    }
                },
                content = mainWorkspace
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = Obsidian900,
                        drawerContentColor = TextPrimary
                    ) {
                        drawerContent(true)
                    }
                },
                content = mainWorkspace
            )
        }
    }
}

@Composable
private fun StreamingResponseBubble(
    mode: ConversationMode,
    partialText: String,
    bubbleAppearance: ChatBubbleAppearance
) {
    val accent = mode.accentColor()
    var revealedCount by remember { mutableStateOf(0) }

    LaunchedEffect(partialText) {
        if (partialText.isEmpty()) {
            revealedCount = 0
            return@LaunchedEffect
        }
        if (revealedCount > partialText.length) {
            revealedCount = partialText.length
        }
        while (revealedCount < partialText.length) {
            val remaining = partialText.length - revealedCount
            val step = when {
                remaining > 120 -> (remaining / 10).coerceAtLeast(6)
                remaining > 45 -> 4
                remaining > 16 -> 2
                else -> 1
            }
            revealedCount = (revealedCount + step).coerceAtMost(partialText.length)
            delay(14L)
        }
    }

    val displayedText = remember(partialText, revealedCount) {
        partialText.take(revealedCount)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("streaming_response_bubble"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Indigo600, Violet500))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                    shape = CircleShape
                ) {
                    Text(
                        text = if (displayedText.isBlank()) "${mode.badge} • Thinking" else "${mode.badge} • Typing",
                        style = MaterialTheme.typography.labelSmall,
                        color = mode.badgeTextColor(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                color = aiBubbleContainerColor(bubbleAppearance),
                border = aiBubbleBorder(bubbleAppearance, isHighlighted = false),
                shape = aiBubbleShape(bubbleAppearance.style),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
            ) {
                if (displayedText.isBlank()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TypingDotsIndicator(color = accent)
                        Text(
                            text = "Thinking…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    MarkdownText(
                        markdown = displayedText,
                        showTypingCursor = true,
                        cursorColor = accent,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingDotsIndicator(color: Color) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(0, 140, 280).forEach { delayMs ->
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 560,
                        delayMillis = delayMs,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$delayMs"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        translationY = -progress * 4.dp.toPx()
                    }
                    .scale(0.82f + (0.28f * progress))
                    .alpha(0.35f + (0.65f * progress))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

private fun mergeDictationText(base: String, dictated: String): String {
    val cleanDictated = dictated.trim()
    if (cleanDictated.isEmpty()) return base
    val cleanBase = base.trimEnd()
    return if (cleanBase.isEmpty()) cleanDictated else "$cleanBase $cleanDictated"
}

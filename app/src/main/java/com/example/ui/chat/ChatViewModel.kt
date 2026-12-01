package com.example.ui.chat

import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.CharacterVoiceConfig
import com.example.data.ChatBubbleAppearance
import com.example.data.ChatBubbleStyle
import com.example.data.ChatBubbleTheme
import com.example.data.ChatExportFormatter
import com.example.data.ChatExportPayload
import com.example.data.ChatMessage
import com.example.data.ChatRepository
import com.example.data.ChatSearchResult
import com.example.data.ChatSession
import com.example.data.ConversationMode
import com.example.data.CustomCharacter
import com.example.data.CustomCharacterTemplate
import com.example.data.DeviceVoiceOption
import com.example.data.GeminiChatService
import com.example.data.GeminiModelOption
import com.example.data.HealthTopicDetector
import com.example.data.LocalStorageStats
import com.example.notifications.OmniUseNotificationManager
import com.example.speech.SpeechToTextManager
import com.example.speech.TextToSpeechManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ChatErrorState(
    val message: String,
    val failedPrompt: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ConversationSummaryState(
    val session: ChatSession,
    val summary: String = "",
    val messageCount: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class CharacterEditorState(
    val isEditing: Boolean = false,
    val character: CustomCharacter? = null
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val geminiService: GeminiChatService,
    private val ttsManager: TextToSpeechManager,
    private val sttManager: SpeechToTextManager,
    private val notificationManager: OmniUseNotificationManager,
    private val preferences: AppPreferences,
    private val currentUserId: String
) : ViewModel() {

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _selectedMode = MutableStateFlow(ConversationMode.GENERAL_ROLEPLAY)
    val selectedMode: StateFlow<ConversationMode> = _selectedMode.asStateFlow()

    private val _selectedModel = MutableStateFlow(preferences.getSelectedModel())
    val selectedModel: StateFlow<GeminiModelOption> = _selectedModel.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(preferences.getSelectedLanguage())
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _bubbleAppearance = MutableStateFlow(preferences.getBubbleAppearance())
    val bubbleAppearance: StateFlow<ChatBubbleAppearance> = _bubbleAppearance.asStateFlow()

    val speakingMessageId: StateFlow<String?> = ttsManager.speakingMessageId
    val availableDeviceVoices: StateFlow<List<DeviceVoiceOption>> = ttsManager.availableVoices
    val isListening: StateFlow<Boolean> = sttManager.isListening
    val partialTranscript: StateFlow<String> = sttManager.partialTranscript
    val finalTranscript: StateFlow<String?> = sttManager.finalTranscript

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeVoiceConfig: StateFlow<CharacterVoiceConfig> =
        _activeSessionId
            .flatMapLatest { sessionId ->
                if (sessionId.isNullOrBlank()) {
                    flowOf(preferences.getDefaultVoiceConfig())
                } else {
                    repository.observeSessionVoice(currentUserId, sessionId)
                        .map { saved -> saved ?: preferences.getDefaultVoiceConfig() }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = preferences.getDefaultVoiceConfig()
            )

    private val _hasNotificationPermission = MutableStateFlow(notificationManager.hasPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(
        preferences.getNotificationsEnabled() && notificationManager.hasPermission()
    )
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<ChatSearchResult>> =
        _searchQuery
            .flatMapLatest { query ->
                repository.observeSearchHistory(currentUserId, query)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val _highlightedMessageId = MutableStateFlow<String?>(null)
    val highlightedMessageId: StateFlow<String?> = _highlightedMessageId.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _detectedError = MutableStateFlow<ChatErrorState?>(null)
    val detectedError: StateFlow<ChatErrorState?> = _detectedError.asStateFlow()

    private val _summaryState = MutableStateFlow<ConversationSummaryState?>(null)
    val summaryState: StateFlow<ConversationSummaryState?> = _summaryState.asStateFlow()

    val customCharacters: StateFlow<List<CustomCharacter>> =
        repository.observeCustomCharacters(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val _activeCustomCharacter = MutableStateFlow<CustomCharacter?>(null)
    val activeCustomCharacter: StateFlow<CustomCharacter?> = _activeCustomCharacter.asStateFlow()

    private val _characterEditorState = MutableStateFlow<CharacterEditorState?>(null)
    val characterEditorState: StateFlow<CharacterEditorState?> = _characterEditorState.asStateFlow()

    fun openCharacterCreator() {
        _characterEditorState.value = CharacterEditorState(isEditing = false, character = null)
    }

    fun openCharacterEditor(character: CustomCharacter) {
        _characterEditorState.value = CharacterEditorState(isEditing = true, character = character)
    }

    fun closeCharacterEditor() {
        _characterEditorState.value = null
    }

    fun selectCustomCharacter(character: CustomCharacter?) {
        _activeCustomCharacter.value = character
        if (character != null) {
            _selectedMode.value = ConversationMode.GENERAL_ROLEPLAY
        }
    }

    fun startChatWithCharacter(character: CustomCharacter) {
        selectCustomCharacter(character)
        startNewSession(ConversationMode.GENERAL_ROLEPLAY)
    }

    fun startChatWithTemplate(template: CustomCharacterTemplate) {
        val character = CustomCharacter(
            id = "template_${template.id}",
            userId = currentUserId,
            name = template.name,
            tagline = template.tagline,
            personaDescription = template.personaDescription,
            systemInstructions = template.systemInstructions,
            avatarIconId = template.avatarIconId,
            colorAccentId = template.colorAccentId
        )
        selectCustomCharacter(character)
        startNewSession(ConversationMode.GENERAL_ROLEPLAY)
    }

    fun cloneTemplateIntoEditor(template: CustomCharacterTemplate) {
        val character = CustomCharacter(
            name = template.name,
            tagline = template.tagline,
            personaDescription = template.personaDescription,
            systemInstructions = template.systemInstructions,
            avatarIconId = template.avatarIconId,
            colorAccentId = template.colorAccentId
        )
        _characterEditorState.value = CharacterEditorState(isEditing = false, character = character)
    }

    fun saveCustomCharacter(character: CustomCharacter) {
        viewModelScope.launch {
            repository.saveCustomCharacter(currentUserId, character)
            _activeCustomCharacter.value = character
            _selectedMode.value = ConversationMode.GENERAL_ROLEPLAY
            _characterEditorState.value = null
            _snackbarMessage.value = "Character '${character.name}' saved and activated!"
        }
    }

    fun deleteCustomCharacter(characterId: String) {
        viewModelScope.launch {
            repository.deleteCustomCharacter(currentUserId, characterId)
            if (_activeCustomCharacter.value?.id == characterId) {
                _activeCustomCharacter.value = null
            }
            _characterEditorState.value = null
            _snackbarMessage.value = "Character deleted."
        }
    }

    val voiceTurnController = VoiceTurnController(
        scope = viewModelScope,
        sttManager = sttManager,
        ttsManager = ttsManager,
        onSendSpokenPrompt = { prompt ->
            handleHandsFreeSpokenPrompt(prompt)
        },
        onTtsSpeakRequest = { text ->
            ttsManager.toggleSpeak(
                messageId = HANDS_FREE_TTS_ID,
                rawText = text,
                language = _selectedLanguage.value,
                voiceConfig = activeVoiceConfig.value
            )
        },
        getLanguage = { _selectedLanguage.value }
    )

    val handsFreeState: StateFlow<HandsFreeVoiceState> = voiceTurnController.turnState
    val audioRmsDb: StateFlow<Float> = sttManager.audioRmsDb

    private var didAutoBootstrapSession = false

    init {
        viewModelScope.launch {
            ttsManager.statusNotice.collect { notice ->
                if (!notice.isNullOrBlank()) {
                    _snackbarMessage.value = notice
                    ttsManager.consumeStatusNotice()
                }
            }
        }
        viewModelScope.launch {
            sttManager.statusNotice.collect { notice ->
                if (!notice.isNullOrBlank()) {
                    _snackbarMessage.value = notice
                    sttManager.consumeStatusNotice()
                }
            }
        }
    }

    val localStorageStats: StateFlow<LocalStorageStats> =
        repository.observeLocalStorageStats(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = LocalStorageStats()
            )

    val sessionsState: StateFlow<UiState<List<ChatSession>>> =
        repository.observeSessions(currentUserId)
            .map<List<ChatSession>, UiState<List<ChatSession>>> { sessions ->
                if (_activeSessionId.value == null && sessions.isNotEmpty()) {
                    val savedId = repository.getLastActiveSessionId(currentUserId)
                    val target = sessions.firstOrNull { it.id == savedId } ?: sessions.first()
                    _activeSessionId.value = target.id
                    _selectedMode.value = ConversationMode.fromId(target.modeId)
                    repository.setLastActiveSessionId(currentUserId, target.id)
                } else if (sessions.isEmpty() && !didAutoBootstrapSession) {
                    didAutoBootstrapSession = true
                    createNewSessionInternal(ConversationMode.GENERAL_ROLEPLAY)
                }
                UiState.Success(sessions)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing chat sessions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load conversations"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeSessionId
            .flatMapLatest { sessionId ->
                if (sessionId.isNullOrBlank()) {
                    flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeMessages(currentUserId, sessionId)
                        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing messages", rootError)
                            emit(UiState.Error(rootError.message ?: "Failed to load messages"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun selectSession(session: ChatSession) {
        if (_isGenerating.value) return
        ttsManager.stop()
        _highlightedMessageId.value = null
        _activeSessionId.value = session.id
        _selectedMode.value = ConversationMode.fromId(session.modeId)
        _errorBanner.value = null
        viewModelScope.launch {
            repository.setLastActiveSessionId(currentUserId, session.id)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun openSearchResult(result: ChatSearchResult) {
        if (_isGenerating.value) return
        ttsManager.stop()
        _activeSessionId.value = result.session.id
        _selectedMode.value = ConversationMode.fromId(result.session.modeId)
        _highlightedMessageId.value = result.matchedMessage?.id
        _errorBanner.value = null
        viewModelScope.launch {
            repository.setLastActiveSessionId(currentUserId, result.session.id)
        }
    }

    fun clearHighlightedMessage() {
        _highlightedMessageId.value = null
    }

    fun startNewSession(mode: ConversationMode = _selectedMode.value) {
        if (_isGenerating.value) return
        ttsManager.stop()
        viewModelScope.launch {
            createNewSessionInternal(mode)
        }
    }

    private fun createNewSessionInternal(mode: ConversationMode) {
        viewModelScope.launch {
            repository.createSession(
                userId = currentUserId,
                mode = mode
            ).onSuccess { newId ->
                _activeSessionId.value = newId
                _selectedMode.value = mode
                _errorBanner.value = null
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Unable to create new conversation."
            }
        }
    }

    fun selectMode(mode: ConversationMode) {
        _selectedMode.value = mode
        _snackbarMessage.value = "Switched to ${mode.badge}: ${mode.title}"
        val sessionId = _activeSessionId.value ?: return
        viewModelScope.launch {
            repository.updateSessionMode(currentUserId, sessionId, mode)
        }
    }

    fun cycleMode() {
        val next = when (_selectedMode.value) {
            ConversationMode.GENERAL_ROLEPLAY -> ConversationMode.STANDARD_ASSISTANT
            ConversationMode.STANDARD_ASSISTANT -> ConversationMode.UNFILTERED_DIRECT
            ConversationMode.UNFILTERED_DIRECT -> ConversationMode.GENERAL_ROLEPLAY
        }
        selectMode(next)
    }

    fun selectModel(option: GeminiModelOption) {
        _selectedModel.value = option
        preferences.setSelectedModel(option)
        _snackbarMessage.value = "Active model: ${option.displayName}"
    }

    fun selectLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        preferences.setSelectedLanguage(language)
        ttsManager.stop()
        _snackbarMessage.value = if (language == AppLanguage.AUTO) {
            "Language: Match prompt (Auto)"
        } else {
            "Language set to ${language.displayName} (${language.nativeLabel})"
        }
    }

    fun selectBubbleTheme(theme: ChatBubbleTheme) {
        val updated = _bubbleAppearance.value.copy(theme = theme)
        _bubbleAppearance.value = updated
        preferences.setBubbleAppearance(updated)
        _snackbarMessage.value = "Bubble theme: ${theme.displayName}"
    }

    fun selectBubbleStyle(style: ChatBubbleStyle) {
        val updated = _bubbleAppearance.value.copy(style = style)
        _bubbleAppearance.value = updated
        preferences.setBubbleAppearance(updated)
        _snackbarMessage.value = "Bubble style: ${style.displayName}"
    }

    fun toggleReadAloud(message: ChatMessage) {
        ttsManager.toggleSpeak(
            messageId = message.id,
            rawText = message.text,
            language = _selectedLanguage.value,
            voiceConfig = activeVoiceConfig.value
        )
    }

    fun prepareVoicePicker() {
        ttsManager.prepareVoicesForLanguage(_selectedLanguage.value)
    }

    fun updateCharacterVoice(config: CharacterVoiceConfig) {
        preferences.setDefaultVoiceConfig(config)
        ttsManager.stop()
        val sessionId = _activeSessionId.value
        if (!sessionId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.saveSessionVoice(currentUserId, sessionId, config)
            }
        }
    }

    fun previewCharacterVoice(config: CharacterVoiceConfig, sampleText: String) {
        ttsManager.previewVoice(
            language = _selectedLanguage.value,
            voiceConfig = config,
            sampleText = sampleText
        )
    }

    fun stopSpeechPreview() {
        ttsManager.stop()
    }

    fun hasAudioPermission(): Boolean = sttManager.hasAudioPermission()

    fun isDirectSpeechRecognitionAvailable(): Boolean = sttManager.isRecognitionAvailable()

    fun buildSpeechFallbackIntent(): Intent =
        sttManager.buildFallbackRecognizerIntent(_selectedLanguage.value)

    fun startDictation(): Boolean {
        ttsManager.stop()
        return sttManager.startListening(_selectedLanguage.value)
    }

    fun stopDictation() {
        sttManager.stopListening()
    }

    fun consumeFinalTranscript() {
        sttManager.consumeFinalTranscript()
    }

    fun onAudioPermissionResult(granted: Boolean) {
        if (!granted) {
            _snackbarMessage.value = "Microphone permission is needed to dictate messages."
        }
    }

    fun hasPromptedForNotifications(): Boolean = preferences.hasPromptedForNotifications()

    fun refreshNotificationPermissionState() {
        val granted = notificationManager.hasPermission()
        _hasNotificationPermission.value = granted
        _notificationsEnabled.value = granted && preferences.getNotificationsEnabled()
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        preferences.setPromptedForNotifications(true)
        _hasNotificationPermission.value = granted
        if (granted) {
            preferences.setNotificationsEnabled(true)
            _notificationsEnabled.value = true
            _snackbarMessage.value = "Notifications enabled"
        } else {
            preferences.setNotificationsEnabled(false)
            _notificationsEnabled.value = false
            _snackbarMessage.value = "Notification permission denied"
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        preferences.setNotificationsEnabled(enabled)
        _notificationsEnabled.value = enabled && notificationManager.hasPermission()
        _snackbarMessage.value = if (enabled) {
            "Reply notifications enabled"
        } else {
            "Reply notifications muted"
        }
    }

    fun sendTestNotification() {
        val sent = notificationManager.sendTestNotification(_activeSessionId.value)
        _snackbarMessage.value = if (sent) {
            "Test notification sent"
        } else {
            "Enable notification permission first"
        }
    }

    fun openSessionById(sessionId: String) {
        if (sessionId.isBlank() || _isGenerating.value) return
        ttsManager.stop()
        val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val matched = sessions.firstOrNull { it.id == sessionId }
        _activeSessionId.value = sessionId
        if (matched != null) {
            _selectedMode.value = ConversationMode.fromId(matched.modeId)
        }
        _errorBanner.value = null
        viewModelScope.launch {
            repository.setLastActiveSessionId(currentUserId, sessionId)
        }
    }

    fun deleteSession(sessionId: String) {
        if (_isGenerating.value && _activeSessionId.value == sessionId) return
        if (_activeSessionId.value == sessionId) {
            ttsManager.stop()
        }
        viewModelScope.launch {
            repository.deleteSession(currentUserId, sessionId)
                .onSuccess {
                    if (_activeSessionId.value == sessionId) {
                        val remaining = (sessionsState.value as? UiState.Success)?.data
                            ?.filterNot { it.id == sessionId }
                            .orEmpty()
                        if (remaining.isNotEmpty()) {
                            val fallback = remaining.first()
                            _activeSessionId.value = fallback.id
                            _selectedMode.value = ConversationMode.fromId(fallback.modeId)
                            repository.setLastActiveSessionId(currentUserId, fallback.id)
                        } else {
                            _activeSessionId.value = null
                            repository.setLastActiveSessionId(currentUserId, null)
                            createNewSessionInternal(_selectedMode.value)
                        }
                    }
                    _snackbarMessage.value = "Conversation deleted"
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to delete conversation."
                }
        }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isGenerating.value) return

        val mode = _selectedMode.value
        val modelOption = _selectedModel.value
        val language = _selectedLanguage.value
        _errorBanner.value = null

        viewModelScope.launch {
            _isGenerating.value = true
            _streamingText.value = ""

            try {
                var sessionId = _activeSessionId.value
                val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
                val currentSession = sessions.firstOrNull { it.id == sessionId }

                if (sessionId.isNullOrBlank()) {
                    val created = repository.createSession(
                        userId = currentUserId,
                        mode = mode,
                        title = prompt.take(40),
                        welcomeText = ""
                    )
                    sessionId = created.getOrElse { err ->
                        _errorBanner.value = err.localizedMessage ?: "Failed to start conversation."
                        _isGenerating.value = false
                        return@launch
                    }
                    _activeSessionId.value = sessionId
                }

                val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
                val nextSequence = (currentMessages.maxOfOrNull { it.sequence } ?: 0L) + 1L
                val autoTitle = if (currentSession == null || currentSession.title.startsWith("New ")) {
                    if (prompt.length > 36) prompt.take(36) + "…" else prompt
                } else {
                    null
                }

                val userWrite = repository.appendMessageAndTouchSession(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "user",
                    modeId = mode.id,
                    text = prompt,
                    medicalDisclaimer = false,
                    sequence = nextSequence,
                    updatedTitle = autoTitle
                )
                if (userWrite.isFailure) {
                    val errMsg = userWrite.exceptionOrNull()?.localizedMessage ?: "Failed to save message."
                    _errorBanner.value = errMsg
                    _detectedError.value = ChatErrorState(message = errMsg, failedPrompt = prompt)
                    _isGenerating.value = false
                    return@launch
                }

                var finalReply = ""
                geminiService.streamReply(
                    mode = mode,
                    modelOption = modelOption,
                    language = language,
                    history = currentMessages,
                    userPrompt = prompt,
                    customCharacter = _activeCustomCharacter.value
                ).collect { partial ->
                    finalReply = partial
                    _streamingText.value = partial
                }

                val triggerMedicalBanner = (mode == ConversationMode.STANDARD_ASSISTANT) &&
                    (HealthTopicDetector.isHealthTopic(prompt) || HealthTopicDetector.isHealthTopic(finalReply))

                repository.appendMessageAndTouchSession(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "model",
                    modeId = mode.id,
                    text = finalReply,
                    medicalDisclaimer = triggerMedicalBanner,
                    sequence = nextSequence + 1L
                ).onSuccess {
                    if (_notificationsEnabled.value) {
                        val sessionTitle = autoTitle ?: currentSession?.title ?: mode.title
                        notificationManager.notifyAiReplyReady(
                            sessionId = sessionId,
                            sessionTitle = sessionTitle,
                            mode = mode,
                            replyText = finalReply
                        )
                    }
                }.onFailure { err ->
                    val saveErrMsg = err.localizedMessage ?: "Failed to save AI response."
                    _errorBanner.value = saveErrMsg
                    _detectedError.value = ChatErrorState(message = saveErrMsg, failedPrompt = prompt)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini generation timed out", e)
                val timeoutMsg = "Gemini request timed out after 60 seconds. Please try again."
                _errorBanner.value = timeoutMsg
                _detectedError.value = ChatErrorState(message = timeoutMsg, failedPrompt = prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error generating Gemini reply", e)
                val errorMsg = e.localizedMessage ?: "Gemini request failed. Please try again."
                _errorBanner.value = errorMsg
                _detectedError.value = ChatErrorState(message = errorMsg, failedPrompt = prompt)
            } finally {
                _streamingText.value = ""
                _isGenerating.value = false
            }
        }
    }

    fun restartAndRefreshChatArea(): String? {
        ttsManager.stop()
        _isGenerating.value = false
        _streamingText.value = ""
        val restoredPrompt = _detectedError.value?.failedPrompt
        _detectedError.value = null
        _errorBanner.value = null
        _snackbarMessage.value = "Chat area restarted and refreshed."
        val currentId = _activeSessionId.value
        if (currentId != null) {
            viewModelScope.launch {
                repository.setLastActiveSessionId(currentUserId, currentId)
            }
        }
        return restoredPrompt
    }

    fun retryFailedPrompt() {
        val prompt = _detectedError.value?.failedPrompt
        _detectedError.value = null
        _errorBanner.value = null
        if (!prompt.isNullOrBlank()) {
            sendMessage(prompt)
        }
    }

    fun dismissDetectedError() {
        _detectedError.value = null
    }

    fun summarizeSession(session: ChatSession) {
        _summaryState.value = ConversationSummaryState(
            session = session,
            summary = "",
            isLoading = true,
            error = null
        )
        viewModelScope.launch {
            try {
                val messages = if (session.id == _activeSessionId.value) {
                    (messagesState.value as? UiState.Success)?.data.orEmpty()
                } else {
                    repository.getAllSessionsWithMessages(currentUserId)
                        .firstOrNull { it.first.id == session.id }?.second
                        .orEmpty()
                }
                val summaryText = geminiService.generateConversationSummary(session, messages)
                _summaryState.value = ConversationSummaryState(
                    session = session,
                    summary = summaryText,
                    messageCount = messages.size,
                    isLoading = false,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to summarize session", e)
                val fallback = geminiService.buildLocalFallbackSummary(
                    session = session,
                    messages = emptyList(),
                    mode = ConversationMode.fromId(session.modeId)
                )
                _summaryState.value = ConversationSummaryState(
                    session = session,
                    summary = fallback,
                    messageCount = 0,
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    fun closeSummaryDialog() {
        ttsManager.stop()
        _summaryState.value = null
    }

    fun readSummaryAloud(summaryText: String) {
        ttsManager.toggleSpeak(
            messageId = SUMMARY_TTS_ID,
            rawText = summaryText,
            language = _selectedLanguage.value,
            voiceConfig = activeVoiceConfig.value
        )
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showToast(message: String) {
        _snackbarMessage.value = message
    }

    suspend fun buildExportPayload(includeAllSessions: Boolean): ChatExportPayload {
        val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val activeId = _activeSessionId.value
        val activeLiveMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val storedPairs = repository.getAllSessionsWithMessages(currentUserId)

        return if (includeAllSessions) {
            val mergedPairs = if (storedPairs.isNotEmpty()) {
                storedPairs.map { (session, storedMessages) ->
                    if (session.id == activeId && activeLiveMessages.size >= storedMessages.size && activeLiveMessages.isNotEmpty()) {
                        session to activeLiveMessages
                    } else {
                        session to storedMessages
                    }
                }
            } else if (activeId != null) {
                val activeSession = sessions.firstOrNull { it.id == activeId }
                    ?: ChatSession(
                        id = activeId,
                        userId = currentUserId,
                        title = _selectedMode.value.title,
                        modeId = _selectedMode.value.id
                    )
                listOf(activeSession to activeLiveMessages)
            } else {
                emptyList()
            }
            ChatExportFormatter.formatSessions(
                sessionsWithMessages = mergedPairs,
                exportAll = true
            )
        } else {
            val targetSession = sessions.firstOrNull { it.id == activeId }
                ?: storedPairs.firstOrNull { it.first.id == activeId }?.first
                ?: sessions.firstOrNull()
                ?: storedPairs.firstOrNull()?.first
                ?: ChatSession(
                    id = activeId ?: "current",
                    userId = currentUserId,
                    title = _selectedMode.value.title,
                    modeId = _selectedMode.value.id
                )
            val targetMessages = when {
                targetSession.id == activeId && activeLiveMessages.isNotEmpty() -> activeLiveMessages
                else -> storedPairs.firstOrNull { it.first.id == targetSession.id }?.second ?: activeLiveMessages
            }
            ChatExportFormatter.formatSingleSession(
                session = targetSession,
                messages = targetMessages
            )
        }
    }

    fun startHandsFreeMode(): Boolean {
        if (!sttManager.hasAudioPermission()) {
            _snackbarMessage.value = "Microphone permission is required for voice conversation."
            return false
        }
        return voiceTurnController.startSession()
    }

    fun stopHandsFreeMode() {
        voiceTurnController.stopSession()
    }

    fun interruptHandsFreeSpeaking() {
        voiceTurnController.interruptPlayback(InterruptionSource.USER_TAP)
    }

    fun togglePauseHandsFree() {
        voiceTurnController.togglePause()
    }

    private fun handleHandsFreeSpokenPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || !handsFreeState.value.isActive) return

        val mode = _selectedMode.value
        val modelOption = _selectedModel.value
        val language = _selectedLanguage.value

        viewModelScope.launch {
            _isGenerating.value = true
            _streamingText.value = ""

            try {
                var sessionId = _activeSessionId.value
                val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
                val currentSession = sessions.firstOrNull { it.id == sessionId }

                if (sessionId.isNullOrBlank()) {
                    val created = repository.createSession(
                        userId = currentUserId,
                        mode = mode,
                        title = prompt.take(40),
                        welcomeText = ""
                    )
                    sessionId = created.getOrElse { err ->
                        voiceTurnController.onAiGenerationFailed(
                            err.localizedMessage ?: "Failed to initialize voice session."
                        )
                        _isGenerating.value = false
                        return@launch
                    }
                    _activeSessionId.value = sessionId
                }

                val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
                val nextSequence = (currentMessages.maxOfOrNull { it.sequence } ?: 0L) + 1L
                val autoTitle = if (currentSession == null || currentSession.title.startsWith("New ")) {
                    if (prompt.length > 36) prompt.take(36) + "…" else prompt
                } else {
                    null
                }

                repository.appendMessageAndTouchSession(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "user",
                    modeId = mode.id,
                    text = prompt,
                    medicalDisclaimer = false,
                    sequence = nextSequence,
                    updatedTitle = autoTitle
                )

                var finalReply = ""
                geminiService.streamReply(
                    mode = mode,
                    modelOption = modelOption,
                    language = language,
                    history = currentMessages,
                    userPrompt = prompt,
                    customCharacter = _activeCustomCharacter.value
                ).collect { partial ->
                    finalReply = partial
                    _streamingText.value = partial
                    voiceTurnController.updateStreamingPartial(partial)
                }

                val triggerMedicalBanner = (mode == ConversationMode.STANDARD_ASSISTANT) &&
                    (HealthTopicDetector.isHealthTopic(prompt) || HealthTopicDetector.isHealthTopic(finalReply))

                repository.appendMessageAndTouchSession(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "model",
                    modeId = mode.id,
                    text = finalReply,
                    medicalDisclaimer = triggerMedicalBanner,
                    sequence = nextSequence + 1L
                )

                voiceTurnController.onAiResponseGenerated(finalReply)
            } catch (e: Exception) {
                Log.e(TAG, "Error in hands-free voice loop", e)
                voiceTurnController.onAiGenerationFailed(
                    e.localizedMessage ?: "Failed to process speech. Please try again."
                )
            } finally {
                _streamingText.value = ""
                _isGenerating.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceTurnController.shutdown()
        ttsManager.shutdown()
        sttManager.shutdown()
    }

    companion object {
        const val TAG = "ChatViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val SUMMARY_TTS_ID = "__summary_preview__"
        const val HANDS_FREE_TTS_ID = "__hands_free_tts__"
    }
}

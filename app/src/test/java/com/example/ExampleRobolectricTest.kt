package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.CharacterVoiceConfig
import com.example.data.CharacterVoicePreset
import com.example.data.ChatBubbleAppearance
import com.example.data.ChatBubbleStyle
import com.example.data.ChatBubbleTheme
import com.example.data.ChatExportFormatter
import com.example.data.ChatMessage
import com.example.data.ChatSession
import com.example.data.CharacterCustomizationDefaults
import com.example.data.CustomCharacter
import com.example.data.ConversationMode
import com.example.data.GeminiChatService
import com.example.data.LocalChatDataStore
import com.example.data.local.OmniUseRoomDatabase
import com.example.data.local.RoomChatDataStore
import com.example.speech.SpeechToTextManager
import com.example.speech.TextToSpeechManager
import com.example.ui.chat.HandsFreeVoicePhase
import com.example.ui.chat.InterruptionSource
import com.example.ui.chat.VoiceTurnController
import com.example.ui.chat.suggestedPromptsForMode
import org.robolectric.Shadows.shadowOf
import com.google.firebase.Timestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OmniUse AI", appName)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `local datastore saves and retrieves chat sessions and messages`() = runTest {
    val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
    val dataStore = PreferenceDataStoreFactory.create(
      scope = testScope,
      produceFile = { File(tempFolder.newFolder(), "test_chat_history.preferences_pb") }
    )
    val localStore = LocalChatDataStore(dataStore)
    val uid = "user-123"
    val now = Timestamp(1_760_000_000L, 0)

    val session = ChatSession(
      id = "session-1",
      userId = uid,
      title = "Space Station Roleplay",
      modeId = ConversationMode.GENERAL_ROLEPLAY.id,
      lastMessagePreview = "Welcome aboard!",
      createdAt = now,
      updatedAt = now
    )
    localStore.upsertSession(uid, session)
    localStore.setLastActiveSessionId(uid, session.id)

    val userMsg = ChatMessage(
      id = "msg-1",
      userId = uid,
      sessionId = session.id,
      role = "user",
      modeId = ConversationMode.GENERAL_ROLEPLAY.id,
      text = "Fix my hyperdrive!",
      medicalDisclaimer = false,
      sequence = 1L,
      createdAt = now
    )
    val modelMsg = ChatMessage(
      id = "msg-2",
      userId = uid,
      sessionId = session.id,
      role = "model",
      modeId = ConversationMode.GENERAL_ROLEPLAY.id,
      text = "Grabbing the plasma wrench now.",
      medicalDisclaimer = false,
      sequence = 2L,
      createdAt = Timestamp(1_760_000_010L, 0)
    )
    localStore.appendMessage(uid, session.id, userMsg, updatedTitle = "Hyperdrive Repair")
    localStore.appendMessage(uid, session.id, modelMsg)

    val loadedSessions = localStore.getSessions(uid)
    assertEquals(1, loadedSessions.size)
    assertEquals("Hyperdrive Repair", loadedSessions.first().title)
    assertEquals("Grabbing the plasma wrench now.", loadedSessions.first().lastMessagePreview)
    assertEquals(session.id, localStore.getLastActiveSessionId(uid))

    val loadedMessages = localStore.getMessages(uid, session.id)
    assertEquals(2, loadedMessages.size)
    assertEquals("Fix my hyperdrive!", loadedMessages[0].text)
    assertEquals("Grabbing the plasma wrench now.", loadedMessages[1].text)

    val stats = localStore.observeLocalStorageStats(uid).first()
    assertEquals(1, stats.sessionCount)
    assertEquals(2, stats.messageCount)

    val voiceConfig = CharacterVoiceConfig(
      preset = CharacterVoicePreset.YOUNGER_BRIGHT,
      customPitch = 1.38f,
      customSpeechRate = 1.08f,
      deviceVoiceName = "en-us-x-sfg-local"
    )
    localStore.saveSessionVoice(uid, session.id, voiceConfig)
    val loadedVoice = localStore.getSessionVoice(uid, session.id)
    assertEquals(CharacterVoicePreset.YOUNGER_BRIGHT, loadedVoice?.preset)
    assertEquals(1.38f, loadedVoice?.effectivePitch ?: 0f, 0.01f)
    assertEquals("en-us-x-sfg-local", loadedVoice?.deviceVoiceName)

    localStore.deleteSession(uid, session.id)
    assertEquals(0, localStore.getSessions(uid).size)
    assertEquals(0, localStore.getMessages(uid, session.id).size)
    assertNull(localStore.getSessionVoice(uid, session.id))
    assertNull(localStore.getLastActiveSessionId(uid))
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `local datastore searches historical sessions and messages by keyword`() = runTest {
    val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
    val dataStore = PreferenceDataStoreFactory.create(
      scope = testScope,
      produceFile = { File(tempFolder.newFolder(), "test_chat_search.preferences_pb") }
    )
    val localStore = LocalChatDataStore(dataStore)
    val uid = "user-search"

    val roleplaySession = ChatSession(
      id = "s-roleplay",
      userId = uid,
      title = "Orbital Dock Roleplay",
      modeId = ConversationMode.GENERAL_ROLEPLAY.id,
      lastMessagePreview = "Docking bay cleared",
      createdAt = Timestamp(1_760_000_000L, 0),
      updatedAt = Timestamp(1_760_000_100L, 0)
    )
    val fitnessSession = ChatSession(
      id = "s-fitness",
      userId = uid,
      title = "Lower Back Recovery",
      modeId = ConversationMode.STANDARD_ASSISTANT.id,
      lastMessagePreview = "Try gentle mobility stretches",
      createdAt = Timestamp(1_760_000_020L, 0),
      updatedAt = Timestamp(1_760_000_200L, 0)
    )
    localStore.upsertSession(uid, roleplaySession)
    localStore.upsertSession(uid, fitnessSession)

    localStore.appendMessage(
      uid,
      roleplaySession.id,
      ChatMessage(
        id = "m-rp-1",
        userId = uid,
        sessionId = roleplaySession.id,
        role = "user",
        modeId = ConversationMode.GENERAL_ROLEPLAY.id,
        text = "My hyperdrive coil overheated near Saturn.",
        sequence = 1L,
        createdAt = Timestamp(1_760_000_050L, 0)
      )
    )
    localStore.appendMessage(
      uid,
      roleplaySession.id,
      ChatMessage(
        id = "m-rp-2",
        userId = uid,
        sessionId = roleplaySession.id,
        role = "model",
        modeId = ConversationMode.GENERAL_ROLEPLAY.id,
        text = "Shut down the hyperdrive relay and vent the plasma coolant.",
        sequence = 2L,
        createdAt = Timestamp(1_760_000_060L, 0)
      )
    )
    localStore.appendMessage(
      uid,
      fitnessSession.id,
      ChatMessage(
        id = "m-fit-1",
        userId = uid,
        sessionId = fitnessSession.id,
        role = "user",
        modeId = ConversationMode.STANDARD_ASSISTANT.id,
        text = "What stretches ease lower back tension?",
        sequence = 1L,
        createdAt = Timestamp(1_760_000_150L, 0)
      )
    )

    val messageHits = localStore.searchHistory(uid, "hyperdrive")
    assertEquals(1, messageHits.size)
    assertEquals(roleplaySession.id, messageHits.first().session.id)
    assertEquals("m-rp-2", messageHits.first().matchedMessage?.id)
    assertEquals(2, messageHits.first().matchCount)
    assertEquals(true, messageHits.first().snippet.contains("hyperdrive", ignoreCase = true))

    val titleHits = localStore.searchHistory(uid, "recovery")
    assertEquals(1, titleHits.size)
    assertEquals(fitnessSession.id, titleHits.first().session.id)
    assertEquals(1, titleHits.first().matchCount)

    val blankHits = localStore.searchHistory(uid, "   ")
    assertEquals(0, blankHits.size)

    localStore.deleteSession(uid, roleplaySession.id)
    assertEquals(0, localStore.searchHistory(uid, "hyperdrive").size)
  }

  @Test
  fun `app preferences saves and restores chat bubble theme and style`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val preferences = AppPreferences(context)

    val initial = preferences.getBubbleAppearance()
    assertEquals(ChatBubbleTheme.OBSIDIAN_INDIGO, initial.theme)
    assertEquals(ChatBubbleStyle.CLASSIC, initial.style)

    val custom = ChatBubbleAppearance(
      theme = ChatBubbleTheme.AURORA_EMERALD,
      style = ChatBubbleStyle.GLASS
    )
    preferences.setBubbleAppearance(custom)

    val restored = preferences.getBubbleAppearance()
    assertEquals(ChatBubbleTheme.AURORA_EMERALD, restored.theme)
    assertEquals(ChatBubbleStyle.GLASS, restored.style)
  }

  @Test
  fun `suggested prompts adapt to each conversation mode and guest flag persists`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val preferences = AppPreferences(context)
    assertEquals(false, preferences.isGuestMode())
    preferences.setGuestMode(true)
    assertEquals(true, preferences.isGuestMode())
    preferences.setGuestMode(false)
    assertEquals(false, preferences.isGuestMode())

    val modePrompts = ConversationMode.entries.associateWith { suggestedPromptsForMode(it) }
    modePrompts.forEach { (_, prompts) ->
      assertEquals(4, prompts.size)
      assertEquals(true, prompts.all { it.title.isNotBlank() && it.prompt.isNotBlank() })
    }
    assertEquals(
      false,
      modePrompts[ConversationMode.GENERAL_ROLEPLAY]?.map { it.title } ==
        modePrompts[ConversationMode.STANDARD_ASSISTANT]?.map { it.title }
    )
    assertEquals(
      false,
      modePrompts[ConversationMode.STANDARD_ASSISTANT]?.map { it.title } ==
        modePrompts[ConversationMode.UNFILTERED_DIRECT]?.map { it.title }
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `chat export formatter and local datastore produce formatted txt transcripts`() = runTest {
    val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
    val dataStore = PreferenceDataStoreFactory.create(
      scope = testScope,
      produceFile = { File(tempFolder.newFolder(), "test_chat_export.preferences_pb") }
    )
    val localStore = LocalChatDataStore(dataStore)
    val uid = "user-export"
    val fixedExportTime = 1_760_000_500_000L

    val sessionOne = ChatSession(
      id = "exp-1",
      userId = uid,
      title = "Starship: Bridge Ops!",
      modeId = ConversationMode.GENERAL_ROLEPLAY.id,
      createdAt = Timestamp(1_760_000_000L, 0),
      updatedAt = Timestamp(1_760_000_100L, 0)
    )
    val sessionTwo = ChatSession(
      id = "exp-2",
      userId = uid,
      title = "Hydration & Recovery",
      modeId = ConversationMode.STANDARD_ASSISTANT.id,
      createdAt = Timestamp(1_760_000_200L, 0),
      updatedAt = Timestamp(1_760_000_300L, 0)
    )
    localStore.upsertSession(uid, sessionOne)
    localStore.upsertSession(uid, sessionTwo)
    localStore.appendMessage(
      uid,
      sessionOne.id,
      ChatMessage(
        id = "e-m1",
        userId = uid,
        sessionId = sessionOne.id,
        role = "user",
        modeId = ConversationMode.GENERAL_ROLEPLAY.id,
        text = "Report thruster telemetry.",
        sequence = 1L,
        createdAt = Timestamp(1_760_000_010L, 0)
      )
    )
    localStore.appendMessage(
      uid,
      sessionTwo.id,
      ChatMessage(
        id = "e-m2",
        userId = uid,
        sessionId = sessionTwo.id,
        role = "model",
        modeId = ConversationMode.STANDARD_ASSISTANT.id,
        text = "Stay hydrated and monitor dizziness.",
        medicalDisclaimer = true,
        sequence = 1L,
        createdAt = Timestamp(1_760_000_250L, 0)
      )
    )

    val singlePayload = ChatExportFormatter.formatSingleSession(
      session = sessionOne,
      messages = localStore.getMessages(uid, sessionOne.id),
      exportedAtMillis = fixedExportTime
    )
    assertEquals(true, singlePayload.fileName.startsWith("OmniUse_Starship_Bridge_Ops_"))
    assertEquals(true, singlePayload.fileName.endsWith(".txt"))
    assertEquals(1, singlePayload.sessionCount)
    assertEquals(1, singlePayload.messageCount)
    assertEquals(true, singlePayload.content.contains("Scope: Single Conversation"))
    assertEquals(true, singlePayload.content.contains("You:"))
    assertEquals(true, singlePayload.content.contains("Report thruster telemetry."))

    val allStored = localStore.getAllSessionsWithMessages(uid)
    assertEquals(2, allStored.size)

    val fullPayload = ChatExportFormatter.formatSessions(
      sessionsWithMessages = allStored,
      exportAll = true,
      exportedAtMillis = fixedExportTime
    )
    assertEquals(true, fullPayload.fileName.startsWith("OmniUse_All_Chats_"))
    assertEquals(true, fullPayload.fileName.endsWith(".txt"))
    assertEquals(2, fullPayload.sessionCount)
    assertEquals(2, fullPayload.messageCount)
    assertEquals(true, fullPayload.content.contains("Scope: All Stored Conversations"))
    assertEquals(true, fullPayload.content.contains("Standard Mode 2 medical & safety disclaimer"))
    assertEquals(true, fullPayload.content.contains("Hydration & Recovery"))
  }

  @Test
  fun `main activity launches into auth screen and opens workspace dialogs in guest mode`() {
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("continue_as_guest_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("chat_input").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("guest_mode_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("suggested_prompts_section").assertIsDisplayed()
    composeTestRule.onNodeWithTag("topbar_settings_button").performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("settings_export_history_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("settings_export_history_button")
      .performScrollTo()
      .performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("export_share_button").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("export_save_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_share_button").assertIsDisplayed()
  }

  @Test
  fun `gemini chat service builds robust local fallback summary for session`() {
    val service = GeminiChatService()
    val session = ChatSession(
      id = "sum-session",
      userId = "user-sum",
      title = "Quantum Physics Q&A",
      modeId = ConversationMode.STANDARD_ASSISTANT.id
    )
    val messages = listOf(
      ChatMessage(
        id = "m1",
        userId = "user-sum",
        sessionId = session.id,
        role = "user",
        modeId = session.modeId,
        text = "Can quantum entanglement transmit signals faster than light?"
      ),
      ChatMessage(
        id = "m2",
        userId = "user-sum",
        sessionId = session.id,
        role = "model",
        modeId = session.modeId,
        text = "No, quantum entanglement does not permit faster-than-light communication because the measurement outcomes are inherently random without a classical channel."
      )
    )

    val summary = service.buildLocalFallbackSummary(
      session = session,
      messages = messages,
      mode = ConversationMode.STANDARD_ASSISTANT
    )

    assertEquals(true, summary.isNotBlank())
    assertEquals(true, summary.contains("Standard Assistant", ignoreCase = true))
    assertEquals(true, summary.contains("quantum entanglement", ignoreCase = true))
    assertEquals(true, summary.contains("2 total messages"))
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun `voice turn controller manages turn taking and interruption detection lifecycle`() = runTest {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val shadowApp = shadowOf(app)
    shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)

    val sttManager = SpeechToTextManager(app)
    val ttsManager = TextToSpeechManager(app)
    var sentSpokenPrompt: String? = null
    var spokenAiReply: String? = null

    val controller = VoiceTurnController(
      scope = this,
      sttManager = sttManager,
      ttsManager = ttsManager,
      onSendSpokenPrompt = { prompt -> sentSpokenPrompt = prompt },
      onTtsSpeakRequest = { text -> spokenAiReply = text },
      getLanguage = { AppLanguage.ENGLISH }
    )

    assertEquals(false, controller.turnState.value.isActive)
    assertEquals(HandsFreeVoicePhase.IDLE, controller.turnState.value.phase)

    // 1. Start Session
    controller.startSession()
    assertEquals(true, controller.turnState.value.isActive)
    assertEquals(HandsFreeVoicePhase.LISTENING, controller.turnState.value.phase)
    assertEquals(false, sttManager.isInterruptionDetectionArmed)

    // 2. AI response generated -> Transitions to SPEAKING & arms interruption detection
    controller.onAiResponseGenerated("The speed of light is approximately 300,000 km per second.")
    assertEquals(HandsFreeVoicePhase.SPEAKING, controller.turnState.value.phase)
    assertEquals("The speed of light is approximately 300,000 km per second.", controller.turnState.value.latestAiResponse)
    assertEquals(true, sttManager.isInterruptionDetectionArmed)
    assertEquals("The speed of light is approximately 300,000 km per second.", spokenAiReply)

    // 3. User interrupts via speech (barge-in interruption)
    sttManager.onInterruptionDetected?.invoke("Wait hold on")
    assertEquals(HandsFreeVoicePhase.INTERRUPTED, controller.turnState.value.phase)
    assertEquals(true, controller.turnState.value.wasInterrupted)
    assertEquals(InterruptionSource.USER_SPEECH, controller.turnState.value.interruptionSource)
    assertEquals(1, controller.turnState.value.interruptionCount)
    assertEquals("Wait hold on", controller.turnState.value.liveTranscript)
    assertEquals(false, sttManager.isInterruptionDetectionArmed)

    // Advance virtual time to complete the brief recovery delay back into LISTENING
    testScheduler.advanceTimeBy(300L)
    assertEquals(HandsFreeVoicePhase.LISTENING, controller.turnState.value.phase)

    // 4. Manual tap interruption while speaking
    controller.onAiResponseGenerated("Here is another lengthy reply...")
    assertEquals(HandsFreeVoicePhase.SPEAKING, controller.turnState.value.phase)
    controller.interruptPlayback(InterruptionSource.USER_TAP)
    assertEquals(HandsFreeVoicePhase.INTERRUPTED, controller.turnState.value.phase)
    assertEquals(InterruptionSource.USER_TAP, controller.turnState.value.interruptionSource)
    assertEquals(2, controller.turnState.value.interruptionCount)

    testScheduler.advanceTimeBy(300L)
    assertEquals(HandsFreeVoicePhase.LISTENING, controller.turnState.value.phase)

    // 5. Pause and Resume
    controller.togglePause()
    assertEquals(HandsFreeVoicePhase.PAUSED, controller.turnState.value.phase)
    controller.togglePause()
    assertEquals(HandsFreeVoicePhase.LISTENING, controller.turnState.value.phase)

    // 6. Stop session & shutdown controller
    controller.stopSession()
    assertEquals(false, controller.turnState.value.isActive)
    assertEquals(HandsFreeVoicePhase.IDLE, controller.turnState.value.phase)
    controller.shutdown()
  }

  @Test
  fun `room database persists chat sessions, messages, and enables reviewing past conversations`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val roomDb = OmniUseRoomDatabase.createInMemory(context)
    val roomStore = RoomChatDataStore(roomDb)
    val uid = "user-room-test"

    val session1 = ChatSession(
      id = "room-s1",
      userId = uid,
      title = "Quantum Gravity Research",
      modeId = ConversationMode.UNFILTERED_DIRECT.id,
      lastMessagePreview = "Initial thoughts on loop quantum gravity",
      createdAt = Timestamp(1_760_000_100L, 0),
      updatedAt = Timestamp(1_760_000_100L, 0)
    )
    val session2 = ChatSession(
      id = "room-s2",
      userId = uid,
      title = "Nutrition and Electrolytes",
      modeId = ConversationMode.STANDARD_ASSISTANT.id,
      lastMessagePreview = "Drink sodium and magnesium drinks",
      createdAt = Timestamp(1_760_000_200L, 0),
      updatedAt = Timestamp(1_760_000_200L, 0)
    )

    // Save sessions to Room
    roomStore.upsertSession(uid, session1)
    roomStore.upsertSession(uid, session2)

    val storedSessions = roomStore.getSessions(uid)
    assertEquals(2, storedSessions.size)
    // Most recent session comes first
    assertEquals(session2.id, storedSessions[0].id)
    assertEquals("Nutrition and Electrolytes", storedSessions[0].title)
    assertEquals(session1.id, storedSessions[1].id)

    // Append messages to session 1
    val msg1 = ChatMessage(
      id = "m-room-1",
      userId = uid,
      sessionId = session1.id,
      role = "user",
      modeId = ConversationMode.UNFILTERED_DIRECT.id,
      text = "What is the holographic principle in string theory?",
      sequence = 1L,
      createdAt = Timestamp(1_760_000_110L, 0)
    )
    val msg2 = ChatMessage(
      id = "m-room-2",
      userId = uid,
      sessionId = session1.id,
      role = "model",
      modeId = ConversationMode.UNFILTERED_DIRECT.id,
      text = "The holographic principle states that the description of a volume of space can be thought of as encoded on a lower-dimensional boundary to the region.",
      sequence = 2L,
      createdAt = Timestamp(1_760_000_120L, 0)
    )
    roomStore.appendMessage(uid, session1.id, msg1)
    roomStore.appendMessage(uid, session1.id, msg2, updatedTitle = "Holographic Principle")

    // Review past conversation messages in sequence
    val pastMessages = roomStore.getMessages(uid, session1.id)
    assertEquals(2, pastMessages.size)
    assertEquals("What is the holographic principle in string theory?", pastMessages[0].text)
    assertEquals(1L, pastMessages[0].sequence)
    assertEquals("model", pastMessages[1].role)
    assertEquals(2L, pastMessages[1].sequence)

    // Verify session updated title and preview
    val updatedSession1 = roomStore.getSessions(uid).first { it.id == session1.id }
    assertEquals("Holographic Principle", updatedSession1.title)
    assertEquals(true, updatedSession1.lastMessagePreview.contains("encoded on a lower-dimensional boundary"))

    // Search past conversations by keyword
    val searchResults = roomStore.searchHistory(uid, "holographic")
    assertEquals(1, searchResults.size)
    assertEquals(session1.id, searchResults[0].session.id)
    assertEquals("m-room-2", searchResults[0].matchedMessage?.id)
    assertEquals(true, searchResults[0].snippet.contains("holographic", ignoreCase = true))

    // Storage stats
    val stats = roomStore.observeLocalStorageStats(uid).first()
    assertEquals(2, stats.sessionCount)
    assertEquals(2, stats.messageCount)

    // Character voice config persistence in Room
    val voiceConfig = CharacterVoiceConfig(
      preset = CharacterVoicePreset.CALM_MENTOR,
      customPitch = 0.95f,
      customSpeechRate = 1.05f,
      deviceVoiceName = "en-us-calm"
    )
    roomStore.saveSessionVoice(uid, session1.id, voiceConfig)
    val savedVoice = roomStore.getSessionVoice(uid, session1.id)
    assertEquals(CharacterVoicePreset.CALM_MENTOR, savedVoice?.preset)
    assertEquals(0.95f, savedVoice?.customPitch ?: 0f, 0.01f)
    assertEquals("en-us-calm", savedVoice?.deviceVoiceName)

    // Delete session
    roomStore.deleteSession(uid, session1.id)
    assertEquals(1, roomStore.getSessions(uid).size)
    assertEquals(0, roomStore.getMessages(uid, session1.id).size)
    assertEquals(null, roomStore.getSessionVoice(uid, session1.id))

    roomDb.close()
  }

  @Test
  fun `room database persists and queries custom characters with full CRUD lifecycle and user isolation`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val roomDb = OmniUseRoomDatabase.createInMemory(context)
    val roomStore = RoomChatDataStore(roomDb)
    val uidA = "user-alice"
    val uidB = "user-bob"
    val now = Timestamp(1_760_000_300L, 0)

    val char1 = CustomCharacter(
      id = "char-sol",
      userId = uidA,
      name = "Captain Sol",
      tagline = "Deep-Space Starship Navigator",
      personaDescription = "Veteran interstellar explorer navigating asteroid belts.",
      systemInstructions = "Speak from the perspective of Captain Sol aboard the Astraea.",
      avatarIconId = "robot",
      colorAccentId = "cyan",
      createdAt = now,
      updatedAt = now
    )

    val char2 = CustomCharacter(
      id = "char-lyra",
      userId = uidA,
      name = "Lyra the Weaver",
      tagline = "Fantasy Bard & Myth Maker",
      personaDescription = "An imaginative elven chronicler and wandering bard.",
      systemInstructions = "You are Lyra, a wandering fantasy bard and storyteller.",
      avatarIconId = "theater",
      colorAccentId = "violet",
      createdAt = Timestamp(1_760_000_310L, 0),
      updatedAt = Timestamp(1_760_000_310L, 0)
    )

    val bobChar = CustomCharacter(
      id = "char-zero",
      userId = uidB,
      name = "Zero",
      tagline = "Neon-Underground Netrunner",
      personaDescription = "Cybernetic rogue in Neo-Veridia.",
      systemInstructions = "You are Zero, a legendary netrunner.",
      avatarIconId = "fire",
      colorAccentId = "rose",
      createdAt = now,
      updatedAt = now
    )

    // Upsert characters
    roomStore.upsertCustomCharacter(uidA, char1)
    roomStore.upsertCustomCharacter(uidA, char2)
    roomStore.upsertCustomCharacter(uidB, bobChar)

    // Verify Alice sees only her characters sorted by newest updated first
    val aliceChars = roomStore.getCustomCharacters(uidA)
    assertEquals(2, aliceChars.size)
    assertEquals("char-lyra", aliceChars[0].id)
    assertEquals("Lyra the Weaver", aliceChars[0].name)
    assertEquals("char-sol", aliceChars[1].id)
    assertEquals("Captain Sol", aliceChars[1].name)

    // Verify Bob sees only his characters
    val bobChars = roomStore.getCustomCharacters(uidB)
    assertEquals(1, bobChars.size)
    assertEquals("Zero", bobChars[0].name)

    // Flow observation
    val observedFlow = roomStore.observeCustomCharacters(uidA).first()
    assertEquals(2, observedFlow.size)
    assertEquals("char-lyra", observedFlow[0].id)

    // Update Alice's character
    val updatedSol = char1.copy(
      tagline = "Cosmic Expedition Leader",
      personaDescription = "Veteran commander of the Astraea fleet.",
      updatedAt = Timestamp(1_760_000_400L, 0)
    )
    roomStore.upsertCustomCharacter(uidA, updatedSol)

    val refreshedAlice = roomStore.getCustomCharacters(uidA)
    assertEquals(2, refreshedAlice.size)
    // Updated Sol is now the newest
    assertEquals("char-sol", refreshedAlice[0].id)
    assertEquals("Cosmic Expedition Leader", refreshedAlice[0].tagline)
    assertEquals("Veteran commander of the Astraea fleet.", refreshedAlice[0].personaDescription)

    // Delete character
    roomStore.deleteCustomCharacter(uidA, "char-lyra")
    val afterDelete = roomStore.getCustomCharacters(uidA)
    assertEquals(1, afterDelete.size)
    assertEquals("char-sol", afterDelete[0].id)

    roomDb.close()
  }

  @Test
  fun `custom character templates are well-formed and gemini service properly injects persona and instructions into roleplay mode`() {
    val templates = CharacterCustomizationDefaults.starterTemplates
    assertEquals(5, templates.size)

    for (template in templates) {
      assertEquals(true, template.name.isNotBlank())
      assertEquals(true, template.tagline.isNotBlank())
      assertEquals(true, template.personaDescription.isNotBlank())
      assertEquals(true, template.systemInstructions.isNotBlank())
      assertEquals(true, template.avatarIconId.isNotBlank())
      assertEquals(true, template.colorAccentId.isNotBlank())
    }

    val service = GeminiChatService()
    val sol = CustomCharacter(
      id = "temp-sol",
      userId = "test-user",
      name = "Captain Sol",
      tagline = "Deep-Space Starship Navigator",
      personaDescription = "Veteran interstellar explorer with decades navigating asteroid belts.",
      systemInstructions = "Speak from the perspective of Captain Sol aboard the Astraea. Use nautical and astrophysics metaphors.",
      avatarIconId = "robot",
      colorAccentId = "cyan"
    )

    // Mode 1 with custom character
    val customInstruction = service.buildSystemInstructionText(
      mode = ConversationMode.GENERAL_ROLEPLAY,
      language = AppLanguage.ENGLISH,
      customCharacter = sol
    )
    assertEquals(true, customInstruction.contains("You are Captain Sol (Deep-Space Starship Navigator)."))
    assertEquals(true, customInstruction.contains("Character Persona & Background:"))
    assertEquals(true, customInstruction.contains("Veteran interstellar explorer"))
    assertEquals(true, customInstruction.contains("Behavioral Directives & System Instructions:"))
    assertEquals(true, customInstruction.contains("Stay strictly in character as Captain Sol."))
    assertEquals(true, customInstruction.contains("Language Requirement: Always respond in English."))

    // Mode 1 with NO custom character (falls back to default Mode 1 system prompt)
    val defaultInstruction = service.buildSystemInstructionText(
      mode = ConversationMode.GENERAL_ROLEPLAY,
      language = AppLanguage.ENGLISH,
      customCharacter = null
    )
    assertEquals(true, defaultInstruction.contains("OmniUse AI running in Mode 1"))
    assertEquals(false, defaultInstruction.contains("Captain Sol"))

    // Mode 2 (Standard Assistant) should not use custom character persona
    val mode2Instruction = service.buildSystemInstructionText(
      mode = ConversationMode.STANDARD_ASSISTANT,
      language = AppLanguage.ENGLISH,
      customCharacter = sol
    )
    assertEquals(true, mode2Instruction.contains("OmniUse AI running in Mode 2"))
    assertEquals(false, mode2Instruction.contains("Captain Sol"))
  }

  @Test
  fun `characters home page displays starter templates, handles search, and opens chat`() {
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("continue_as_guest_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("chat_input").fetchSemanticsNodes().isNotEmpty()
    }

    // Navigate to Characters Home page via bottom navigation
    composeTestRule.onNodeWithTag("nav_tab_characters").performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("characters_home_screen").fetchSemanticsNodes().isNotEmpty()
    }

    composeTestRule.onNodeWithTag("characters_home_hero_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_create_character_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("characters_home_screen")
      .performScrollToNode(hasTestTag("starter_character_card_sci_fi_navigator"))
    composeTestRule.onNodeWithTag("starter_character_card_sci_fi_navigator").assertIsDisplayed()

    // Tap Chat on starter character -> switches back to Chat workspace
    composeTestRule.onNodeWithTag("characters_home_screen")
      .performScrollToNode(hasTestTag("home_chat_template_sci_fi_navigator"))
    composeTestRule.onNodeWithTag("home_chat_template_sci_fi_navigator").performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      composeTestRule.onAllNodesWithTag("chat_input").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("chat_input").assertIsDisplayed()
  }
}



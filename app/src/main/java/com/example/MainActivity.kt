package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.ChatRepository
import com.example.data.GeminiChatService
import com.example.data.LocalChatDataStore
import com.example.firebase.configureAppCheck
import com.example.notifications.OmniUseNotificationManager
import com.example.speech.SpeechToTextManager
import com.example.speech.TextToSpeechManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOut
import com.example.ui.chat.ChatViewModel
import com.example.ui.chat.OmniUseWorkspaceScreen
import com.example.ui.theme.OmniUseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val _pendingNotificationSessionId = MutableStateFlow<String?>(null)
    private val pendingNotificationSessionId: StateFlow<String?> =
        _pendingNotificationSessionId.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)
        extractNotificationSession(intent)

        enableEdgeToEdge()
        setContent {
            OmniUseTheme {
                AppNavigation(
                    pendingNotificationSessionId = pendingNotificationSessionId,
                    onConsumeNotificationSession = { _pendingNotificationSessionId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationSession(intent)
    }

    override fun onStart() {
        super.onStart()
        OmniUseNotificationManager.setAppForeground(true)
    }

    override fun onStop() {
        super.onStop()
        OmniUseNotificationManager.setAppForeground(false)
    }

    private fun extractNotificationSession(launchIntent: Intent?) {
        val targetSession = launchIntent?.getStringExtra(OmniUseNotificationManager.EXTRA_SESSION_ID)
        if (!targetSession.isNullOrBlank()) {
            _pendingNotificationSessionId.value = targetSession
        }
    }
}

@Composable
fun AppNavigation(
    pendingNotificationSessionId: StateFlow<String?>,
    onConsumeNotificationSession: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val preferences = remember(context) { AppPreferences(context) }

    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val pendingSessionId by pendingNotificationSessionId.collectAsStateWithLifecycle()
    var isGuestMode by remember { mutableStateOf(preferences.isGuestMode()) }

    LaunchedEffect(currentUser) {
        if (currentUser != null && isGuestMode) {
            preferences.setGuestMode(false)
            isGuestMode = false
        }
    }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null && !isGuestMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    val guestActive = user == null && isGuestMode
    if (user == null && !guestActive) {
        AuthScreen(
            onAuthSuccess = {
                preferences.setGuestMode(false)
                isGuestMode = false
            },
            onContinueAsGuest = {
                preferences.setGuestMode(true)
                isGuestMode = true
            }
        )
    } else {
        val uid = user?.uid ?: ChatRepository.GUEST_USER_ID
        key(uid, guestActive) {
            val chatViewModel: ChatViewModel = viewModel(
                key = "${uid}_$guestActive",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ChatViewModel(
                            repository = ChatRepository(
                                db = db,
                                auth = auth,
                                localStore = LocalChatDataStore(app.applicationContext),
                                isGuestMode = guestActive
                            ),
                            geminiService = GeminiChatService(),
                            ttsManager = TextToSpeechManager(app.applicationContext),
                            sttManager = SpeechToTextManager(app.applicationContext),
                            notificationManager = OmniUseNotificationManager(app.applicationContext),
                            preferences = AppPreferences(app.applicationContext),
                            currentUserId = uid
                        )
                    }
                }
            )

            LaunchedEffect(pendingSessionId) {
                val targetId = pendingSessionId
                if (!targetId.isNullOrBlank()) {
                    chatViewModel.openSessionById(targetId)
                    onConsumeNotificationSession()
                }
            }

            OmniUseWorkspaceScreen(
                viewModel = chatViewModel,
                isGuestMode = guestActive,
                userDisplayName = if (guestActive) "Guest User" else user?.displayName.orEmpty(),
                userEmail = if (guestActive) "" else user?.email.orEmpty(),
                onSignInWithGoogle = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            preferences.setGuestMode(false)
                            isGuestMode = false
                        },
                        onAuthError = { msg ->
                            chatViewModel.showToast(msg)
                        },
                        scope = scope
                    )
                },
                onSignOut = {
                    if (guestActive) {
                        preferences.setGuestMode(false)
                        isGuestMode = false
                    } else {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                }
            )
        }
    }
}

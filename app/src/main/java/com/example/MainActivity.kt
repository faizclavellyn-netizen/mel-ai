package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ChatNotificationHelper
import com.example.core.OwnerNotificationHelper
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.data.MelAiService
import com.example.data.MelFirestoreRepository
import com.example.data.isDevAccountEmail
import com.example.ui.MelViewModel
import com.example.ui.components.MelSplashOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.KEY_PENDING_DISPLAY_NAME
import com.example.ui.screens.MEL_AUTH_PREFS
import com.example.ui.screens.MelChatScreen
import com.example.ui.theme.MelAiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var pendingOpenPeerUid by mutableStateOf<String?>(null)
    private var pendingOpenAppUpdate by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)
        consumeNotificationIntent(intent)

        enableEdgeToEdge()

        setContent {
            MelAiAppRoot(
                pendingOpenPeerUid = pendingOpenPeerUid,
                pendingOpenAppUpdate = pendingOpenAppUpdate,
                onConsumePendingOpenPeer = { pendingOpenPeerUid = null },
                onConsumePendingOpenUpdate = { pendingOpenAppUpdate = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun consumeNotificationIntent(intent: Intent?) {
        val peerUid = intent?.getStringExtra(ChatNotificationHelper.EXTRA_OPEN_MELCHAT_PEER_UID)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (peerUid != null) {
            pendingOpenPeerUid = peerUid
            intent.removeExtra(ChatNotificationHelper.EXTRA_OPEN_MELCHAT_PEER_UID)
        }
        if (intent?.getBooleanExtra(OwnerNotificationHelper.EXTRA_OPEN_APP_UPDATE, false) == true) {
            pendingOpenAppUpdate = true
            intent.removeExtra(OwnerNotificationHelper.EXTRA_OPEN_APP_UPDATE)
        }
    }
}

@Composable
private fun MelAiAppRoot(
    pendingOpenPeerUid: String?,
    pendingOpenAppUpdate: Boolean,
    onConsumePendingOpenPeer: () -> Unit,
    onConsumePendingOpenUpdate: () -> Unit
) {
    val auth = Firebase.auth
    val context = LocalContext.current
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    val systemDark = isSystemInDarkTheme()
    var authDarkOverride by remember { mutableStateOf<Boolean?>(null) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (user == null) {
            val isDark = authDarkOverride ?: systemDark
            MelAiTheme(darkTheme = isDark) {
                AuthScreen(
                    isDarkTheme = isDark,
                    onToggleTheme = { authDarkOverride = !isDark },
                    onAuthSuccess = {}
                )
            }
            if (showSplash) {
                MelSplashOverlay(
                    isDark = isDark,
                    onFinished = { showSplash = false }
                )
            }
        } else {
            key(user.uid) {
                val prefs = remember(context) {
                    context.applicationContext.getSharedPreferences(MEL_AUTH_PREFS, Context.MODE_PRIVATE)
                }
                val pendingName = remember(user.uid) {
                    prefs.getString(KEY_PENDING_DISPLAY_NAME, null)?.trim()?.takeIf { it.isNotEmpty() }
                }
                LaunchedEffect(user.uid) {
                    if (pendingName != null) {
                        prefs.edit().remove(KEY_PENDING_DISPLAY_NAME).apply()
                    }
                }
                val vm: MelViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            MelViewModel(
                                repository = MelFirestoreRepository(db, auth),
                                aiService = MelAiService(),
                                currentUserId = user.uid,
                                userDisplayName = pendingName ?: user.displayName ?: "Pengguna Mel",
                                userEmail = user.email ?: "",
                                isDevAccount = isDevAccountEmail(user.email, user.isEmailVerified)
                            )
                        }
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                MelAiTheme(darkTheme = uiState.darkMode) {
                    MelChatScreen(
                        viewModel = vm,
                        pendingOpenPeerUid = pendingOpenPeerUid,
                        pendingOpenAppUpdate = pendingOpenAppUpdate,
                        onConsumePendingOpenPeer = onConsumePendingOpenPeer,
                        onConsumePendingOpenUpdate = onConsumePendingOpenUpdate
                    )
                }
                if (showSplash) {
                    MelSplashOverlay(
                        isDark = uiState.darkMode,
                        onFinished = { showSplash = false }
                    )
                }
            }
        }
    }
}

package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.auth.signOutFromVault
import com.example.data.VaultRepository
import com.example.data.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.home.VaultHomeScreen
import com.example.ui.room.EscapeRoomScreen
import com.example.ui.theme.CipherVaultTheme
import com.example.viewmodel.VaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            CipherVaultTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Detective"
        key(uid) {
            AuthenticatedVaultFlow(
                currentUserId = uid,
                userDisplayName = displayName,
            )
        }
    }
}

@Composable
private fun AuthenticatedVaultFlow(
    currentUserId: String,
    userDisplayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VaultViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VaultViewModel(
                    repository = VaultRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                )
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val levelProgressMap by viewModel.levelProgressMap.collectAsStateWithLifecycle()
    val detectiveNotes by viewModel.detectiveNotes.collectAsStateWithLifecycle()
    val selectedWing by viewModel.selectedWing.collectAsStateWithLifecycle()
    val levelFilter by viewModel.levelFilter.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val hintTokens = (profileState as? UiState.Success)?.data?.hintTokens ?: 0L
    val canClaimDaily = (profileState as? UiState.Success)?.data?.let {
        viewModel.canClaimDailySupply(it)
    } ?: false

    val room = activeRoom
    if (room != null) {
        EscapeRoomScreen(
            session = room,
            hintTokens = hintTokens,
            notes = detectiveNotes,
            onExitRoom = viewModel::exitRoom,
            onHotspotTap = viewModel::onHotspotTapped,
            onApplyToolToActiveHotspot = viewModel::applyEquippedItemToActiveHotspot,
            onSelectInventoryItem = viewModel::selectInventoryItem,
            onDismissHotspot = viewModel::dismissHotspotSheet,
            onOpenLock = viewModel::openStageLock,
            onDismissLock = viewModel::dismissLockDialog,
            onOpenHints = viewModel::openHintSheet,
            onDismissHints = viewModel::dismissHintSheet,
            onRevealNextHint = viewModel::revealNextHintTier,
            onOpenJournal = viewModel::openJournalSheet,
            onDismissJournal = viewModel::dismissJournalSheet,
            onAddNote = viewModel::addNoteForActiveLevel,
            onDeleteNote = viewModel::deleteNote,
            onDismissStageBanner = viewModel::dismissStageBanner,
            onSubmitKeypad = viewModel::submitKeypadAnswer,
            onSubmitDial = viewModel::submitDialAnswer,
            onSubmitCircuit = viewModel::submitCircuitSolved,
            onSubmitSequence = viewModel::submitSequenceAnswer,
            onSubmitFrequency = viewModel::submitFrequencyAnswer,
            onSubmitCipher = viewModel::submitCipherAnswer,
            onNextLevel = {
                viewModel.enterLevel(room.level.levelNumber + 1, restartFromStageZero = true)
            },
        )
    } else {
        VaultHomeScreen(
            profileState = profileState,
            levelProgressMap = levelProgressMap,
            selectedWing = selectedWing,
            levelFilter = levelFilter,
            canClaimDaily = canClaimDaily,
            bannerMessage = bannerMessage,
            onClearBanner = viewModel::clearBannerMessage,
            onSelectWing = viewModel::selectWing,
            onSelectFilter = viewModel::selectFilter,
            onClaimDaily = viewModel::claimDailySupply,
            onEnterLevel = { levelNum -> viewModel.enterLevel(levelNum) },
            onSignOut = {
                signOutFromVault(
                    credentialManager = credentialManager,
                    scope = scope,
                )
            },
        )
    }
}

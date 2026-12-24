package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VaultRepository
import com.example.data.model.DetectiveNote
import com.example.data.model.LevelProgress
import com.example.data.model.PlayerProfile
import com.example.data.model.UiState
import com.example.game.engine.EscapeLevelGenerator
import com.example.game.model.EscapeRoomLevel
import com.example.game.model.InventoryItem
import com.example.game.model.RoomHotspot
import com.example.game.model.StagePuzzle
import com.example.game.model.WingId
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoveredClue(
    val sourceLabel: String,
    val clueText: String,
    val isUltraviolet: Boolean = false,
)

data class VictorySummary(
    val levelNumber: Int,
    val roomTitle: String,
    val starsEarned: Int,
    val elapsedSec: Int,
    val parTimeSec: Int,
    val hintsUsed: Int,
    val bonusHintTokens: Int,
    val hasNextLevel: Boolean,
)

data class ActiveRoomSession(
    val level: EscapeRoomLevel,
    val currentStageIndex: Int = 0,
    val collectedItems: List<InventoryItem> = emptyList(),
    val equippedItemId: String? = null,
    val unlockedHotspotIds: Set<String> = emptySet(),
    val inspectedHotspotIds: Set<String> = emptySet(),
    val discoveredClues: List<DiscoveredClue> = emptyList(),
    val revealedHintTier: Int = 0,
    val hintsUsedThisRun: Int = 0,
    val elapsedSeconds: Int = 0,
    val activeHotspotId: String? = null,
    val showLockDialog: Boolean = false,
    val showHintSheet: Boolean = false,
    val showJournalSheet: Boolean = false,
    val stageBannerMessage: String? = null,
    val lockErrorMessage: String? = null,
    val lockAttemptNonce: Int = 0,
    val victorySummary: VictorySummary? = null,
) {
    val currentStage get() = level.stages[currentStageIndex.coerceIn(0, level.stages.lastIndex)]
    val activeHotspot: RoomHotspot?
        get() = currentStage.hotspots.firstOrNull { it.id == activeHotspotId }
}

enum class LevelFilter {
    ALL,
    UNSOLVED,
    COMPLETED,
}

class VaultViewModel(
    private val repository: VaultRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<PlayerProfile>> =
        repository.observePlayerProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                if (profile != null) {
                    UiState.Success(profile)
                } else {
                    UiState.Loading
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing player profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load vault profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val levelProgressMap: StateFlow<Map<Int, LevelProgress>> =
        repository.observeAllLevelProgress(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing level progress", firestoreError ?: error)
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap(),
            )

    val detectiveNotes: StateFlow<List<DetectiveNote>> =
        repository.observeDetectiveNotes(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing notes", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private val _selectedWing = MutableStateFlow(WingId.CLOCKMAKER_ANNEX)
    val selectedWing: StateFlow<WingId> = _selectedWing.asStateFlow()

    private val _levelFilter = MutableStateFlow(LevelFilter.ALL)
    val levelFilter: StateFlow<LevelFilter> = _levelFilter.asStateFlow()

    private val _activeRoom = MutableStateFlow<ActiveRoomSession?>(null)
    val activeRoom: StateFlow<ActiveRoomSession?> = _activeRoom.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val result = repository.ensurePlayerProfile(initialDisplayName)
            if (result.isFailure) {
                _bannerMessage.value = "Could not initialize cloud vault profile. Check connection."
            }
        }
    }

    fun selectWing(wing: WingId) {
        _selectedWing.value = wing
    }

    fun selectFilter(filter: LevelFilter) {
        _levelFilter.value = filter
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun canClaimDailySupply(profile: PlayerProfile): Boolean =
        profile.lastDailyClaimDay < currentEpochDay()

    fun claimDailySupply() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val today = currentEpochDay()
        if (profile.lastDailyClaimDay >= today) {
            _bannerMessage.value = "Daily cipher supply already claimed today."
            return
        }
        viewModelScope.launch {
            val result = repository.claimDailyHintSupply(profile, today)
            if (result.isSuccess) {
                val nextStreak = if (profile.lastDailyClaimDay == today - 1L) profile.dailyStreak + 1L else 1L
                val bonus = if (nextStreak % 7L == 0L) 5 else 3
                _bannerMessage.value = "+$bonus Hint Tokens claimed! Day $nextStreak streak active."
            } else {
                _bannerMessage.value = "Could not claim daily supply right now."
            }
        }
    }

    fun enterLevel(levelNumber: Int, restartFromStageZero: Boolean = false) {
        val clamped = levelNumber.coerceIn(1, EscapeLevelGenerator.TOTAL_LEVELS)
        val level = EscapeLevelGenerator.getLevel(clamped)
        val saved = levelProgressMap.value[clamped]
        val startStage = if (!restartFromStageZero && saved != null && !saved.completed) {
            saved.unlockedStageIndex.toInt().coerceIn(0, level.stages.lastIndex)
        } else {
            0
        }
        _selectedWing.value = level.wing
        _activeRoom.value = ActiveRoomSession(
            level = level,
            currentStageIndex = startStage,
            stageBannerMessage = if (startStage > 0) {
                "Resumed checkpoint at Stage ${startStage + 1} of ${level.stages.size}"
            } else {
                null
            },
        )
        startRoomTimer()
        viewModelScope.launch {
            repository.updateActiveLevel(clamped)
        }
    }

    fun exitRoom() {
        stopRoomTimer()
        _activeRoom.value = null
    }

    private fun startRoomTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _activeRoom.update { session ->
                    if (session == null || session.victorySummary != null) {
                        session
                    } else {
                        session.copy(elapsedSeconds = session.elapsedSeconds + 1)
                    }
                }
            }
        }
    }

    private fun stopRoomTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun onHotspotTapped(hotspot: RoomHotspot) {
        _activeRoom.update { session ->
            if (session == null) return@update null
            if (hotspot.isStageLock) {
                return@update session.copy(
                    activeHotspotId = null,
                    showLockDialog = true,
                    lockErrorMessage = null,
                    inspectedHotspotIds = session.inspectedHotspotIds + hotspot.id,
                )
            }

            var updatedItems = session.collectedItems
            var updatedUnlocked = session.unlockedHotspotIds
            var updatedClues = session.discoveredClues
            var updatedEquipped = session.equippedItemId
            var feedback: String? = null

            // Auto-collect item if hotspot grants one
            val item = hotspot.grantsItem
            if (item != null && updatedItems.none { it.id == item.id }) {
                updatedItems = updatedItems + item
                updatedEquipped = item.id // auto-equip newly found tool for smooth flow
                feedback = "Collected: ${item.name} (equipped!)"
            }

            // Record visible clue banner if present
            val banner = hotspot.clueBanner
            if (banner != null && updatedClues.none { it.sourceLabel == hotspot.label && it.clueText == banner }) {
                updatedClues = updatedClues + DiscoveredClue(
                    sourceLabel = hotspot.label,
                    clueText = banner,
                    isUltraviolet = hotspot.isUltravioletClue,
                )
            }

            // If hotspot requires an item and player has it equipped (or unlocks it now)
            val reqId = hotspot.requiredItemId
            if (reqId != null && reqId !in updatedUnlocked) {
                if (updatedEquipped == reqId) {
                    updatedUnlocked = updatedUnlocked + hotspot.id
                    val revClue = hotspot.revealedAfterItemClue
                    if (revClue != null && updatedClues.none { it.clueText == revClue }) {
                        updatedClues = updatedClues + DiscoveredClue(
                            sourceLabel = hotspot.label,
                            clueText = revClue,
                            isUltraviolet = hotspot.isUltravioletClue,
                        )
                    }
                    feedback = "Used tool on ${hotspot.label} — hidden clue revealed!"
                }
            }

            session.copy(
                activeHotspotId = hotspot.id,
                collectedItems = updatedItems,
                equippedItemId = updatedEquipped,
                unlockedHotspotIds = updatedUnlocked,
                inspectedHotspotIds = session.inspectedHotspotIds + hotspot.id,
                discoveredClues = updatedClues,
                stageBannerMessage = feedback ?: session.stageBannerMessage,
            )
        }
    }

    fun applyEquippedItemToActiveHotspot() {
        _activeRoom.update { session ->
            val hotspot = session?.activeHotspot ?: return@update session
            val reqId = hotspot.requiredItemId ?: return@update session
            val hasItem = session.collectedItems.any { it.id == reqId }
            if (!hasItem) return@update session
            val updatedUnlocked = session.unlockedHotspotIds + hotspot.id
            var updatedClues = session.discoveredClues
            val revClue = hotspot.revealedAfterItemClue
            if (revClue != null && updatedClues.none { it.clueText == revClue }) {
                updatedClues = updatedClues + DiscoveredClue(
                    sourceLabel = hotspot.label,
                    clueText = revClue,
                    isUltraviolet = hotspot.isUltravioletClue,
                )
            }
            session.copy(
                equippedItemId = reqId,
                unlockedHotspotIds = updatedUnlocked,
                discoveredClues = updatedClues,
                stageBannerMessage = "Hidden clue revealed at ${hotspot.label}!",
            )
        }
    }

    fun selectInventoryItem(itemId: String) {
        _activeRoom.update { session ->
            if (session == null) return@update null
            val next = if (session.equippedItemId == itemId) null else itemId
            session.copy(equippedItemId = next)
        }
    }

    fun dismissHotspotSheet() {
        _activeRoom.update { it?.copy(activeHotspotId = null) }
    }

    fun openStageLock() {
        _activeRoom.update {
            it?.copy(
                activeHotspotId = null,
                showLockDialog = true,
                lockErrorMessage = null,
            )
        }
    }

    fun dismissLockDialog() {
        _activeRoom.update { it?.copy(showLockDialog = false, lockErrorMessage = null) }
    }

    fun openHintSheet() {
        _activeRoom.update { it?.copy(showHintSheet = true) }
    }

    fun dismissHintSheet() {
        _activeRoom.update { it?.copy(showHintSheet = false) }
    }

    fun openJournalSheet() {
        _activeRoom.update { it?.copy(showJournalSheet = true) }
    }

    fun dismissJournalSheet() {
        _activeRoom.update { it?.copy(showJournalSheet = false) }
    }

    fun dismissStageBanner() {
        _activeRoom.update { it?.copy(stageBannerMessage = null) }
    }

    fun revealNextHintTier() {
        val session = _activeRoom.value ?: return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val nextTier = session.revealedHintTier + 1
        if (nextTier > 3) return
        val cost = if (nextTier == 3) 2 else 1
        if (profile.hintTokens < cost) {
            _bannerMessage.value = "Need $cost Hint Token${if (cost > 1) "s" else ""}. Claim Daily Supply or earn 3-star escapes!"
            return
        }
        _activeRoom.update {
            it?.copy(
                revealedHintTier = nextTier,
                hintsUsedThisRun = it.hintsUsedThisRun + 1,
            )
        }
        viewModelScope.launch {
            repository.spendHintTokens(profile, cost)
        }
    }

    fun submitKeypadAnswer(code: String) {
        val session = _activeRoom.value ?: return
        val puzzle = session.currentStage.puzzle as? StagePuzzle.KeypadPuzzle ?: return
        if (code == puzzle.expectedCode) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("Incorrect vault code — double-check your room clues.")
        }
    }

    fun submitDialAnswer(indices: List<Int>) {
        val session = _activeRoom.value ?: return
        val puzzle = session.currentStage.puzzle as? StagePuzzle.DialLockPuzzle ?: return
        if (indices == puzzle.expectedIndices) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("Tumbler pins jammed — verify each wheel's rotation offset.")
        }
    }

    fun submitCircuitSolved(litMask: List<Boolean>) {
        val session = _activeRoom.value ?: return
        if (session.currentStage.puzzle !is StagePuzzle.CircuitGridPuzzle) return
        if (litMask.all { it }) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("All relays must be energized simultaneously.")
        }
    }

    fun submitSequenceAnswer(orderIndices: List<Int>) {
        val session = _activeRoom.value ?: return
        val puzzle = session.currentStage.puzzle as? StagePuzzle.SequenceLockPuzzle ?: return
        if (orderIndices == puzzle.expectedOrderIndices) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("Wrong plate order — recheck the Carved Relief and Iron Casket rules.")
        }
    }

    fun submitFrequencyAnswer(values: List<Int>) {
        val session = _activeRoom.value ?: return
        val puzzle = session.currentStage.puzzle as? StagePuzzle.FrequencySliderPuzzle ?: return
        if (values == puzzle.expectedValues) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("Manifold pressure imbalanced — check the simultaneous equations.")
        }
    }

    fun submitCipherAnswer(input: String) {
        val session = _activeRoom.value ?: return
        val puzzle = session.currentStage.puzzle as? StagePuzzle.CipherTerminalPuzzle ?: return
        if (input.trim().uppercase() == puzzle.expectedWord.uppercase()) {
            onCurrentStageSolved()
        } else {
            recordWrongLockAttempt("ACCESS DENIED — verify the cipher direction and key.")
        }
    }

    private fun recordWrongLockAttempt(message: String) {
        _activeRoom.update {
            it?.copy(
                lockErrorMessage = message,
                lockAttemptNonce = it.lockAttemptNonce + 1,
            )
        }
    }

    private fun onCurrentStageSolved() {
        val session = _activeRoom.value ?: return
        val narration = session.currentStage.completionNarration
        val nextStageIndex = session.currentStageIndex + 1

        if (nextStageIndex < session.level.stages.size) {
            // Advance to next chamber stage & save cloud checkpoint!
            _activeRoom.update {
                it?.copy(
                    currentStageIndex = nextStageIndex,
                    collectedItems = emptyList(),
                    equippedItemId = null,
                    unlockedHotspotIds = emptySet(),
                    inspectedHotspotIds = emptySet(),
                    discoveredClues = emptyList(),
                    revealedHintTier = 0,
                    activeHotspotId = null,
                    showLockDialog = false,
                    lockErrorMessage = null,
                    stageBannerMessage = "$narration  Stage ${nextStageIndex + 1}/${session.level.stages.size} unlocked!",
                )
            }
            viewModelScope.launch {
                repository.saveStageCheckpoint(
                    levelNumber = session.level.levelNumber,
                    unlockedStageIndex = nextStageIndex,
                    hintsUsed = session.hintsUsedThisRun,
                )
            }
        } else {
            // ESCAPED THE ENTIRE ROOM!
            stopRoomTimer()
            val stars = computeStars(
                elapsedSec = session.elapsedSeconds,
                parTimeSec = session.level.parTimeSec,
                hintsUsed = session.hintsUsedThisRun,
            )
            val existingRecord = levelProgressMap.value[session.level.levelNumber]
            val firstClear = existingRecord?.completed != true
            val bonusTokens = buildBonusHintTokens(
                levelNumber = session.level.levelNumber,
                stars = stars,
                isFirstClear = firstClear,
                isBossVault = session.level.isBossVault,
            )

            val summary = VictorySummary(
                levelNumber = session.level.levelNumber,
                roomTitle = session.level.roomTitle,
                starsEarned = stars,
                elapsedSec = session.elapsedSeconds.coerceAtLeast(1),
                parTimeSec = session.level.parTimeSec,
                hintsUsed = session.hintsUsedThisRun,
                bonusHintTokens = bonusTokens,
                hasNextLevel = session.level.levelNumber < EscapeLevelGenerator.TOTAL_LEVELS,
            )

            _activeRoom.update {
                it?.copy(
                    showLockDialog = false,
                    activeHotspotId = null,
                    lockErrorMessage = null,
                    victorySummary = summary,
                )
            }

            val profile = (profileState.value as? UiState.Success)?.data
            if (profile != null) {
                viewModelScope.launch {
                    val result = repository.recordLevelCompletion(
                        profile = profile,
                        existingProgress = existingRecord,
                        levelNumber = session.level.levelNumber,
                        starsEarned = stars,
                        elapsedSec = summary.elapsedSec,
                        hintsUsed = session.hintsUsedThisRun,
                        totalStages = session.level.stages.size,
                        bonusHintTokens = bonusTokens,
                    )
                    if (result.isFailure) {
                        _bannerMessage.value = "Room escaped! Cloud sync will retry when online."
                    }
                }
            }
        }
    }

    private fun computeStars(elapsedSec: Int, parTimeSec: Int, hintsUsed: Int): Int = when {
        hintsUsed == 0 && elapsedSec <= (parTimeSec * 1.45f) -> 3
        hintsUsed <= 2 -> 2
        else -> 1
    }

    private fun buildBonusHintTokens(
        levelNumber: Int,
        stars: Int,
        isFirstClear: Boolean,
        isBossVault: Boolean,
    ): Int {
        if (!isFirstClear) return 0
        var tokens = 0
        if (stars == 3) tokens += 1
        if (isBossVault) tokens += 3
        else if (levelNumber % 5 == 0) tokens += 2
        return tokens
    }

    fun addNoteForActiveLevel(content: String) {
        val levelNum = _activeRoom.value?.level?.levelNumber ?: return
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val res = repository.addDetectiveNote(levelNum, trimmed)
            if (res.isFailure) {
                _bannerMessage.value = "Could not save field note."
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteDetectiveNote(noteId)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopRoomTimer()
    }

    private companion object {
        const val TAG = "VaultViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.DetectiveNote
import com.example.data.model.LevelProgress
import com.example.data.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun levelProgressCol(uid: String) =
        userDoc(uid).collection("level_progress")

    private fun journalNotesCol(uid: String) =
        userDoc(uid).collection("journal_notes")

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllLevelProgress(userId: String): Flow<Map<Int, LevelProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/level_progress"
        emitAll(
            levelProgressCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LevelProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).associateBy { it.levelNumber.toInt() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeDetectiveNotes(userId: String): Flow<List<DetectiveNote>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/journal_notes"
        emitAll(
            journalNotesCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DetectiveNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun ensurePlayerProfile(displayName: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Detective" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "highestUnlockedLevel" to 1L,
                    "currentLevel" to 1L,
                    "totalCompletedLevels" to 0L,
                    "totalStars" to 0L,
                    "hintTokens" to 12L,
                    "totalHintsUsed" to 0L,
                    "totalPlayTimeSec" to 0L,
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStageCheckpoint(
        levelNumber: Int,
        unlockedStageIndex: Int,
        hintsUsed: Int,
    ): Result<Unit> {
        val safeLevel = levelNumber.coerceIn(1, 200)
        val safeStage = unlockedStageIndex.coerceIn(0, 10)
        val safeHints = hintsUsed.coerceIn(0, 50)
        var docPath = "users/unauthenticated/level_progress/level_$safeLevel"
        return try {
            val uid = requireUserId()
            val ref = levelProgressCol(uid).document("level_$safeLevel")
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "levelNumber" to safeLevel.toLong(),
                    "completed" to false,
                    "stars" to 0L,
                    "bestTimeSec" to 0L,
                    "hintsUsed" to safeHints.toLong(),
                    "attempts" to 1L,
                    "unlockedStageIndex" to safeStage.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val prevStage = (existing.getLong("unlockedStageIndex") ?: 0L).toInt()
                val prevAttempts = (existing.getLong("attempts") ?: 0L).coerceAtMost(9999L)
                val nextStage = maxOf(prevStage, safeStage).coerceIn(0, 10)
                ref.update(
                    mapOf(
                        "unlockedStageIndex" to nextStage.toLong(),
                        "hintsUsed" to safeHints.toLong(),
                        "attempts" to (prevAttempts + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordLevelCompletion(
        profile: PlayerProfile,
        existingProgress: LevelProgress?,
        levelNumber: Int,
        starsEarned: Int,
        elapsedSec: Int,
        hintsUsed: Int,
        totalStages: Int,
        bonusHintTokens: Int,
    ): Result<Unit> {
        val safeLevel = levelNumber.coerceIn(1, 200)
        val safeStars = starsEarned.coerceIn(1, 3)
        val safeElapsed = elapsedSec.coerceIn(1, 86400)
        val safeHints = hintsUsed.coerceIn(0, 50)
        val safeStage = totalStages.coerceIn(0, 10)
        var docPath = "users/unauthenticated/level_progress/level_$safeLevel"
        return try {
            val uid = requireUserId()
            val levelRef = levelProgressCol(uid).document("level_$safeLevel")
            docPath = levelRef.path
            val snap = levelRef.get().await()

            val wasCompleted = existingProgress?.completed == true || (snap.getBoolean("completed") == true)
            val prevStars = (snap.getLong("stars") ?: existingProgress?.stars ?: 0L).toInt().coerceIn(0, 3)
            val prevBestTime = (snap.getLong("bestTimeSec") ?: existingProgress?.bestTimeSec ?: 0L).toInt()
            val prevAttempts = (snap.getLong("attempts") ?: existingProgress?.attempts ?: 0L).coerceAtMost(9999L)

            val newStars = maxOf(prevStars, safeStars).coerceIn(0, 3)
            val newBestTime = if (prevBestTime > 0) minOf(prevBestTime, safeElapsed) else safeElapsed

            if (!snap.exists()) {
                levelRef.set(
                    mapOf(
                        "userId" to uid,
                        "levelNumber" to safeLevel.toLong(),
                        "completed" to true,
                        "stars" to newStars.toLong(),
                        "bestTimeSec" to newBestTime.toLong(),
                        "hintsUsed" to safeHints.toLong(),
                        "attempts" to 1L,
                        "unlockedStageIndex" to safeStage.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                levelRef.update(
                    mapOf(
                        "completed" to true,
                        "stars" to newStars.toLong(),
                        "bestTimeSec" to newBestTime.toLong(),
                        "hintsUsed" to safeHints.toLong(),
                        "attempts" to (prevAttempts + 1L),
                        "unlockedStageIndex" to safeStage.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }

            // Update campaign summary in PlayerProfile
            val profileRef = userDoc(uid)
            docPath = profileRef.path
            val starDelta = (newStars - prevStars).coerceAtLeast(0)
            val completedDelta = if (wasCompleted) 0L else 1L
            val nextUnlocked = maxOf(profile.highestUnlockedLevel, (safeLevel + 1L).coerceAtMost(200L))
            val nextCurrent = (safeLevel + 1L).coerceAtMost(200L)
            val nextCompleted = (profile.totalCompletedLevels + completedDelta).coerceIn(0L, 200L)
            val nextTotalStars = (profile.totalStars + starDelta).coerceIn(0L, 600L)
            val nextTokens = (profile.hintTokens + bonusHintTokens).coerceIn(0L, 999L)
            val nextPlayTime = (profile.totalPlayTimeSec + safeElapsed).coerceIn(0L, 100000000L)

            profileRef.update(
                mapOf(
                    "highestUnlockedLevel" to nextUnlocked,
                    "currentLevel" to nextCurrent,
                    "totalCompletedLevels" to nextCompleted,
                    "totalStars" to nextTotalStars,
                    "hintTokens" to nextTokens,
                    "totalPlayTimeSec" to nextPlayTime,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun spendHintTokens(profile: PlayerProfile, cost: Int): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            require(cost in 1..10) { "Invalid hint token cost" }
            val remaining = (profile.hintTokens - cost).coerceAtLeast(0L)
            val used = (profile.totalHintsUsed + 1L).coerceAtMost(100000L)
            ref.update(
                mapOf(
                    "hintTokens" to remaining,
                    "totalHintsUsed" to used,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyHintSupply(profile: PlayerProfile, epochDay: Long): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val safeDay = epochDay.coerceIn(1L, 100000L)
            val newStreak = if (profile.lastDailyClaimDay == safeDay - 1L) {
                (profile.dailyStreak + 1L).coerceAtMost(10000L)
            } else {
                1L
            }
            val bonus = if (newStreak % 7L == 0L) 5L else 3L
            val nextTokens = (profile.hintTokens + bonus).coerceIn(0L, 999L)
            ref.update(
                mapOf(
                    "hintTokens" to nextTokens,
                    "dailyStreak" to newStreak,
                    "lastDailyClaimDay" to safeDay,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateActiveLevel(levelNumber: Int): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val safeLevel = levelNumber.coerceIn(1, 200).toLong()
            ref.update(
                mapOf(
                    "currentLevel" to safeLevel,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addDetectiveNote(levelNumber: Int, rawContent: String): Result<Unit> {
        var docPath = "users/unauthenticated/journal_notes"
        return try {
            val uid = requireUserId()
            val trimmed = rawContent.trim().take(500)
            require(trimmed.isNotEmpty()) { "Note content cannot be empty." }
            val safeLevel = levelNumber.coerceIn(1, 200).toLong()
            val ref = journalNotesCol(uid).document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "levelNumber" to safeLevel,
                    "content" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDetectiveNote(noteId: String): Result<Unit> {
        var docPath = "users/unauthenticated/journal_notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val ref = journalNotesCol(uid).document(noteId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}

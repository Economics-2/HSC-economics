package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.EssayFeedbackResult
import com.example.model.EssayPrompt
import com.example.model.EssaySubmission
import com.example.model.FlashcardProgress
import com.example.model.LeaderboardEntry
import com.example.model.McqProgress
import com.example.model.McqQuestion
import com.example.model.UserProgressStats
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDisplayName(name: String?): String {
        val cleaned = name?.trim().orEmpty().take(60)
        return cleaned.ifBlank { "HSC Candidate" }
    }

    fun observeUserStats(userId: String): Flow<UserProgressStats?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/profile/stats"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("stats")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProgressStats::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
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
                }
        )
    }

    fun observeMcqProgress(userId: String): Flow<List<McqProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/mcq_progress"
        emitAll(
            db.collection("users").document(uid).collection("mcq_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        McqProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                }
        )
    }

    fun observeFlashcardProgress(userId: String): Flow<List<FlashcardProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/flashcard_progress"
        emitAll(
            db.collection("users").document(uid).collection("flashcard_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FlashcardProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                }
        )
    }

    fun observeEssaySubmissions(userId: String): Flow<List<EssaySubmission>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/essay_submissions"
        emitAll(
            db.collection("users").document(uid).collection("essay_submissions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EssaySubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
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
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("totalXp", 0L)
                .orderBy("totalXp", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                }
        )
    }

    suspend fun ensureUserInitialized(userId: String, displayName: String?): Result<Unit> {
        val statsPath = "users/$userId/profile/stats"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeName = sanitizeDisplayName(displayName)

            val statsRef = db.collection("users").document(uid).collection("profile").document("stats")
            val statsSnap = statsRef.get().await()
            if (!statsSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "paper1Attempted" to 0L,
                    "paper1Correct" to 0L,
                    "paper2Attempted" to 0L,
                    "paper2Correct" to 0L,
                    "flashcardsMastered" to 0L,
                    "essaysCompleted" to 0L,
                    "totalXp" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                statsRef.set(payload).await()
            }

            val lbRef = db.collection("leaderboard").document(uid)
            val lbSnap = lbRef.get().await()
            if (!lbSnap.exists()) {
                val lbPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "paper1Xp" to 0L,
                    "paper2Xp" to 0L,
                    "paper1Correct" to 0L,
                    "paper1Attempted" to 0L,
                    "paper2Correct" to 0L,
                    "paper2Attempted" to 0L,
                    "flashcardsMastered" to 0L,
                    "essaysCompleted" to 0L,
                    "totalXp" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                lbRef.set(lbPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, statsPath)
            Result.failure(e)
        }
    }

    suspend fun recordMcqAnswer(
        userId: String,
        displayName: String?,
        question: McqQuestion,
        selectedOption: Int,
        currentFlashcardsMastered: Int,
        currentEssaysCompleted: Int
    ): Result<Unit> {
        val mcqPath = "users/$userId/mcq_progress/${question.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(question.id.isNotBlank() && question.id.length <= 40)
            require(question.paper == 1 || question.paper == 2)
            require(selectedOption in 0..3)

            val isCorrect = selectedOption == question.correctIndex
            val docRef = db.collection("users").document(uid)
                .collection("mcq_progress").document(question.id)
            val existing = docRef.get().await()

            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "questionId" to question.id,
                        "paper" to question.paper.toLong(),
                        "selectedOption" to selectedOption.toLong(),
                        "answeredCorrectly" to isCorrect,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "selectedOption" to selectedOption.toLong(),
                        "answeredCorrectly" to isCorrect,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            syncSummaryAndLeaderboard(
                uid = uid,
                displayName = sanitizeDisplayName(displayName),
                fallbackFlashcardsMastered = currentFlashcardsMastered,
                fallbackEssaysCompleted = currentEssaysCompleted
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, mcqPath)
            Result.failure(e)
        }
    }

    suspend fun recordFlashcardReview(
        userId: String,
        displayName: String?,
        cardId: String,
        paper: Int,
        mastered: Boolean
    ): Result<Unit> {
        val safeCardId = cardId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        val path = "users/$userId/flashcard_progress/$safeCardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(safeCardId.isNotBlank())
            require(paper == 1 || paper == 2)

            val docRef = db.collection("users").document(uid)
                .collection("flashcard_progress").document(safeCardId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "cardId" to safeCardId,
                        "paper" to paper.toLong(),
                        "mastered" to mastered,
                        "reviewCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevReviews = (existing.getLong("reviewCount") ?: 0L).coerceIn(0L, 9999L)
                docRef.update(
                    mapOf(
                        "mastered" to mastered,
                        "reviewCount" to (prevReviews + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            syncSummaryAndLeaderboard(
                uid = uid,
                displayName = sanitizeDisplayName(displayName)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEssaySubmission(
        userId: String,
        displayName: String?,
        prompt: EssayPrompt,
        essayText: String,
        feedback: EssayFeedbackResult
    ): Result<Unit> {
        val submissionId = "essay_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "users/$userId/essay_submissions/$submissionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeEssay = essayText.trim().take(12000)
            require(safeEssay.length >= 10) { "Essay must be at least 10 characters." }

            val safeSummary = buildString {
                append("Score: ${feedback.scoreOutOf10}/10 (K:${feedback.knowledgeScore}/3, A:${feedback.analysisScore}/4, E:${feedback.evaluationScore}/3)\n\n")
                if (feedback.strengths.isNotEmpty()) {
                    append("Strengths:\n")
                    feedback.strengths.forEach { append("• $it\n") }
                    append("\n")
                }
                if (feedback.missingConcepts.isNotEmpty()) {
                    append("Missing Concepts:\n")
                    feedback.missingConcepts.forEach { append("• $it\n") }
                    append("\n")
                }
                if (feedback.improvements.isNotEmpty()) {
                    append("How to Improve:\n")
                    feedback.improvements.forEach { append("• $it\n") }
                    append("\n")
                }
                if (feedback.modelParagraph.isNotBlank()) {
                    append("Model Paragraph:\n${feedback.modelParagraph}")
                }
            }.take(6000)

            val docRef = db.collection("users").document(uid)
                .collection("essay_submissions").document(submissionId)
            docRef.set(
                mapOf(
                    "promptId" to prompt.id.take(64),
                    "paper" to prompt.paper.toLong(),
                    "promptTitle" to prompt.title.take(300),
                    "essayText" to safeEssay,
                    "scoreOutOf10" to feedback.scoreOutOf10.coerceIn(0, 10).toLong(),
                    "feedbackSummary" to safeSummary,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncSummaryAndLeaderboard(
                uid = uid,
                displayName = sanitizeDisplayName(displayName)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncSummaryAndLeaderboard(
        uid: String,
        displayName: String,
        fallbackFlashcardsMastered: Int = 0,
        fallbackEssaysCompleted: Int = 0
    ) {
        val mcqSnap = db.collection("users").document(uid).collection("mcq_progress").get().await()
        val mcqs = mcqSnap.toObjects(McqProgress::class.java)

        val p1Mcqs = mcqs.filter { it.paper == 1L }
        val p2Mcqs = mcqs.filter { it.paper == 2L }
        val p1Attempted = p1Mcqs.size.toLong().coerceIn(0L, 250L)
        val p1Correct = p1Mcqs.count { it.answeredCorrectly }.toLong().coerceIn(0L, p1Attempted)
        val p2Attempted = p2Mcqs.size.toLong().coerceIn(0L, 250L)
        val p2Correct = p2Mcqs.count { it.answeredCorrectly }.toLong().coerceIn(0L, p2Attempted)

        val fcSnap = db.collection("users").document(uid).collection("flashcard_progress").get().await()
        val flashcards = fcSnap.toObjects(FlashcardProgress::class.java)
        val masteredP1 = flashcards.count { it.mastered && it.paper == 1L }.toLong()
        val masteredP2 = flashcards.count { it.mastered && it.paper == 2L }.toLong()
        val totalMastered = (masteredP1 + masteredP2)
            .coerceAtLeast(fallbackFlashcardsMastered.toLong())
            .coerceIn(0L, 500L)

        val essaySnap = db.collection("users").document(uid).collection("essay_submissions").get().await()
        val essays = essaySnap.toObjects(EssaySubmission::class.java)
        val essayP1Xp = essays.filter { it.paper == 1L }.sumOf { it.scoreOutOf10 * 5L }
        val essayP2Xp = essays.filter { it.paper == 2L }.sumOf { it.scoreOutOf10 * 5L }
        val totalEssays = essays.size.toLong()
            .coerceAtLeast(fallbackEssaysCompleted.toLong())
            .coerceIn(0L, 10000L)

        // XP Formula: 15 XP per correct MCQ + 5 XP per attempted MCQ + 10 XP per mastered card + 5*score XP per essay
        val paper1Xp = (p1Correct * 15L + p1Attempted * 5L + masteredP1 * 10L + essayP1Xp).coerceIn(0L, 1000000L)
        val paper2Xp = (p2Correct * 15L + p2Attempted * 5L + masteredP2 * 10L + essayP2Xp).coerceIn(0L, 1000000L)
        val totalXp = (paper1Xp + paper2Xp).coerceIn(0L, 2000000L)

        val statsRef = db.collection("users").document(uid).collection("profile").document("stats")
        val statsSnap = statsRef.get().await()
        if (!statsSnap.exists()) {
            statsRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "paper1Attempted" to p1Attempted,
                    "paper1Correct" to p1Correct,
                    "paper2Attempted" to p2Attempted,
                    "paper2Correct" to p2Correct,
                    "flashcardsMastered" to totalMastered,
                    "essaysCompleted" to totalEssays,
                    "totalXp" to totalXp,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            statsRef.update(
                mapOf(
                    "displayName" to displayName,
                    "paper1Attempted" to p1Attempted,
                    "paper1Correct" to p1Correct,
                    "paper2Attempted" to p2Attempted,
                    "paper2Correct" to p2Correct,
                    "flashcardsMastered" to totalMastered,
                    "essaysCompleted" to totalEssays,
                    "totalXp" to totalXp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val lbRef = db.collection("leaderboard").document(uid)
        val lbSnap = lbRef.get().await()
        if (!lbSnap.exists()) {
            lbRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "paper1Xp" to paper1Xp,
                    "paper2Xp" to paper2Xp,
                    "paper1Correct" to p1Correct,
                    "paper1Attempted" to p1Attempted,
                    "paper2Correct" to p2Correct,
                    "paper2Attempted" to p2Attempted,
                    "flashcardsMastered" to totalMastered,
                    "essaysCompleted" to totalEssays,
                    "totalXp" to totalXp,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            lbRef.update(
                mapOf(
                    "displayName" to displayName,
                    "paper1Xp" to paper1Xp,
                    "paper2Xp" to paper2Xp,
                    "paper1Correct" to p1Correct,
                    "paper1Attempted" to p1Attempted,
                    "paper2Correct" to p2Correct,
                    "paper2Attempted" to p2Attempted,
                    "flashcardsMastered" to totalMastered,
                    "essaysCompleted" to totalEssays,
                    "totalXp" to totalXp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }
}

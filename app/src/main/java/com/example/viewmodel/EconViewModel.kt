package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EconContentRepository
import com.example.data.FirestoreProgressRepository
import com.example.data.GeminiTutorRepository
import com.example.i18n.AppLanguage
import com.example.model.EssayFeedbackResult
import com.example.model.EssayPrompt
import com.example.model.EssaySubmission
import com.example.model.Flashcard
import com.example.model.FlashcardProgress
import com.example.model.LeaderboardEntry
import com.example.model.McqProgress
import com.example.model.McqQuestion
import com.example.model.TutorChatMessage
import com.example.model.UserProgressStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class EconViewModel(
    private val contentRepo: EconContentRepository,
    private val progressRepo: FirestoreProgressRepository,
    private val aiRepo: GeminiTutorRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    companion object {
        private const val TAG = "EconViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    // 500 Bundled MCQs + Curated Flashcards & Essay Prompts
    private val _allMcqs = MutableStateFlow<List<McqQuestion>>(emptyList())
    val allMcqs: StateFlow<List<McqQuestion>> = _allMcqs.asStateFlow()

    private val _customFlashcards = MutableStateFlow<List<Flashcard>>(emptyList())
    val curatedFlashcards: List<Flashcard> = contentRepo.getCuratedFlashcards()
    val customFlashcards: StateFlow<List<Flashcard>> = _customFlashcards.asStateFlow()

    val essayPrompts: List<EssayPrompt> = contentRepo.getEssayPrompts()

    // Live Firestore streams with two-tier Flow unwrapping
    val userStatsState: StateFlow<StreamUiState<UserProgressStats?>> =
        progressRepo.observeUserStats(currentUserId)
            .map<UserProgressStats?, StreamUiState<UserProgressStats?>> { StreamUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing stats", root)
                emit(StreamUiState.Error(root.localizedMessage ?: "Failed to load study stats."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val mcqProgressState: StateFlow<StreamUiState<Map<String, McqProgress>>> =
        progressRepo.observeMcqProgress(currentUserId)
            .map<List<McqProgress>, StreamUiState<Map<String, McqProgress>>> { list ->
                StreamUiState.Success(list.associateBy { it.questionId })
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing MCQ progress", root)
                emit(StreamUiState.Error(root.localizedMessage ?: "Failed to load MCQ progress."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val flashcardProgressState: StateFlow<StreamUiState<Map<String, FlashcardProgress>>> =
        progressRepo.observeFlashcardProgress(currentUserId)
            .map<List<FlashcardProgress>, StreamUiState<Map<String, FlashcardProgress>>> { list ->
                StreamUiState.Success(list.associateBy { it.cardId })
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing flashcard progress", root)
                emit(StreamUiState.Error(root.localizedMessage ?: "Failed to load flashcard progress."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val essaySubmissionsState: StateFlow<StreamUiState<List<EssaySubmission>>> =
        progressRepo.observeEssaySubmissions(currentUserId)
            .map<List<EssaySubmission>, StreamUiState<List<EssaySubmission>>> { StreamUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing essay submissions", root)
                emit(StreamUiState.Error(root.localizedMessage ?: "Failed to load essay submissions."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    val leaderboardState: StateFlow<StreamUiState<List<LeaderboardEntry>>> =
        progressRepo.observeLeaderboard()
            .map<List<LeaderboardEntry>, StreamUiState<List<LeaderboardEntry>>> { StreamUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing leaderboard", root)
                emit(StreamUiState.Error(root.localizedMessage ?: "Failed to load leaderboard."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StreamUiState.Loading)

    // AI States
    private val _essayGradeState = MutableStateFlow<AiTaskState<EssayFeedbackResult>>(AiTaskState.Idle)
    val essayGradeState: StateFlow<AiTaskState<EssayFeedbackResult>> = _essayGradeState.asStateFlow()

    private val _customCardsState = MutableStateFlow<AiTaskState<List<Flashcard>>>(AiTaskState.Idle)
    val customCardsState: StateFlow<AiTaskState<List<Flashcard>>> = _customCardsState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            TutorChatMessage(
                id = "welcome_tutor",
                isFromUser = false,
                text = "Hello! I'm your HSC Economics Tutor. Ask me anything about Paper 1 (Microeconomics) or Paper 2 (Macroeconomics & Development)—from elasticity formulas and market failure diagrams to monetary policy and Balance of Payments!"
            )
        )
    )
    val chatMessages: StateFlow<List<TutorChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingTutorReply = MutableStateFlow<String?>(null)
    val streamingTutorReply: StateFlow<String?> = _streamingTutorReply.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                _allMcqs.value = contentRepo.loadAllMcqs()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load bundled 500 MCQs", e)
                _actionError.value = "Failed to load question bank: ${e.localizedMessage}"
            }
        }
        viewModelScope.launch {
            val initResult = progressRepo.ensureUserInitialized(currentUserId, displayName)
            initResult.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Failed to initialize candidate profile."
            }
        }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun clearEssayGradeState() {
        _essayGradeState.value = AiTaskState.Idle
    }

    fun clearCustomCardsState() {
        _customCardsState.value = AiTaskState.Idle
    }

    fun submitMcqAnswer(question: McqQuestion, selectedOption: Int) {
        viewModelScope.launch {
            val masteredCount = (flashcardProgressState.value as? StreamUiState.Success)
                ?.data?.values?.count { it.mastered } ?: 0
            val essaysCount = (essaySubmissionsState.value as? StreamUiState.Success)
                ?.data?.size ?: 0
            val result = progressRepo.recordMcqAnswer(
                userId = currentUserId,
                displayName = displayName,
                question = question,
                selectedOption = selectedOption,
                currentFlashcardsMastered = masteredCount,
                currentEssaysCompleted = essaysCount
            )
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Could not save MCQ answer."
            }
        }
    }

    fun markFlashcard(card: Flashcard, mastered: Boolean) {
        viewModelScope.launch {
            val result = progressRepo.recordFlashcardReview(
                userId = currentUserId,
                displayName = displayName,
                cardId = card.id,
                paper = card.paper,
                mastered = mastered
            )
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Could not save flashcard progress."
            }
        }
    }

    fun generateCustomFlashcards(
        paper: Int,
        topic: String,
        language: AppLanguage = AppLanguage.EN
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.length < 2) {
            _customCardsState.value = AiTaskState.Error(
                if (language == AppLanguage.BN) {
                    "অনুগ্রহ করে অর্থনীতির একটি টপিক লিখুন (কমপক্ষে ২ অক্ষর)।"
                } else {
                    "Please enter an economics topic (at least 2 characters)."
                }
            )
            return
        }
        viewModelScope.launch {
            _customCardsState.value = AiTaskState.Loading
            try {
                val cards = aiRepo.generateCustomFlashcards(paper, cleanTopic, language)
                _customFlashcards.value = cards + _customFlashcards.value
                _customCardsState.value = AiTaskState.Success(cards)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Custom flashcard generation timed out", e)
                _customCardsState.value = AiTaskState.Error(
                    if (language == AppLanguage.BN) {
                        "সময়সীমা শেষ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    } else {
                        "Generation timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Custom flashcard generation failed", e)
                _customCardsState.value = AiTaskState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.BN) {
                        "ফ্ল্যাশকার্ড তৈরি করা যায়নি।"
                    } else {
                        "Failed to generate flashcards."
                    }
                )
            }
        }
    }

    fun submitPracticeEssay(
        prompt: EssayPrompt,
        essayText: String,
        language: AppLanguage = AppLanguage.EN
    ) {
        val trimmed = essayText.trim()
        if (trimmed.length < 30) {
            _essayGradeState.value = AiTaskState.Error(
                if (language == AppLanguage.BN) {
                    "মূল্যায়নের জন্য কমপক্ষে ৩০ অক্ষরের উত্তর লিখুন।"
                } else {
                    "Write at least 30 characters so the examiner can evaluate your economic reasoning."
                }
            )
            return
        }
        viewModelScope.launch {
            _essayGradeState.value = AiTaskState.Loading
            try {
                val feedback = aiRepo.gradeEssay(prompt, trimmed, language)
                _essayGradeState.value = AiTaskState.Success(feedback)
                val saveRes = progressRepo.saveEssaySubmission(
                    userId = currentUserId,
                    displayName = displayName,
                    prompt = prompt,
                    essayText = trimmed,
                    feedback = feedback
                )
                saveRes.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "Graded essay, but failed to save to history."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Essay grading timed out", e)
                _essayGradeState.value = AiTaskState.Error(
                    if (language == AppLanguage.BN) {
                        "মূল্যায়নের সময়সীমা শেষ হয়েছে। অনুগ্রহ করে আবার জমা দিন।"
                    } else {
                        "Examiner timed out. Please try submitting again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Essay grading failed", e)
                _essayGradeState.value = AiTaskState.Error(
                    e.localizedMessage ?: if (language == AppLanguage.BN) {
                        "রচনা মূল্যায়ন ব্যর্থ হয়েছে।"
                    } else {
                        "Failed to grade essay."
                    }
                )
            }
        }
    }

    fun sendTutorQuestion(
        questionText: String,
        language: AppLanguage = AppLanguage.EN
    ) {
        val clean = questionText.trim()
        if (clean.isEmpty() || _streamingTutorReply.value != null) return

        val historySnapshot = _chatMessages.value
        val userMsg = TutorChatMessage(
            id = "u_${UUID.randomUUID()}",
            isFromUser = true,
            text = clean
        )
        _chatMessages.value = historySnapshot + userMsg
        _tutorError.value = null
        _streamingTutorReply.value = ""

        viewModelScope.launch {
            try {
                val finalReply = aiRepo.streamTutorReply(
                    historyMessages = historySnapshot,
                    userMessage = clean,
                    language = language,
                    onPartialUpdate = { partial ->
                        _streamingTutorReply.value = partial
                    }
                )
                _streamingTutorReply.value = null
                if (finalReply.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + TutorChatMessage(
                        id = "m_${UUID.randomUUID()}",
                        isFromUser = false,
                        text = finalReply
                    )
                } else {
                    _tutorError.value = if (language == AppLanguage.BN) {
                        "টিউটর থেকে কোনো উত্তর পাওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    } else {
                        "Tutor returned an empty response. Please try again."
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _streamingTutorReply.value = null
                Log.e(TAG, "Tutor chat timed out", e)
                _tutorError.value = if (language == AppLanguage.BN) {
                    "টিউটরের উত্তরে সময়সীমা শেষ হয়েছে। আবার চেষ্টা করুন।"
                } else {
                    "Tutor response timed out. Please try again."
                }
            } catch (e: CancellationException) {
                _streamingTutorReply.value = null
                throw e
            } catch (e: Exception) {
                _streamingTutorReply.value = null
                Log.e(TAG, "Tutor chat failed", e)
                _tutorError.value = e.localizedMessage ?: if (language == AppLanguage.BN) {
                    "টিউটর উত্তর দিতে পারেনি।"
                } else {
                    "Tutor failed to respond."
                }
            }
        }
    }
}

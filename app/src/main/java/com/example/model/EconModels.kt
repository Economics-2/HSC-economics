package com.example.model

import androidx.annotation.Keep
import com.example.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class McqQuestion(
    val id: String,
    val paper: Int,
    val chapter: String,
    val difficulty: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val chapterBn: String? = null,
    val difficultyBn: String? = null,
    val questionBn: String? = null,
    val optionsBn: List<String>? = null,
    val explanationBn: String? = null
) {
    fun localizedChapter(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !chapterBn.isNullOrBlank()) chapterBn else chapter

    fun localizedDifficulty(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !difficultyBn.isNullOrBlank()) difficultyBn else difficulty

    fun localizedQuestion(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !questionBn.isNullOrBlank()) questionBn else question

    fun localizedOptions(lang: AppLanguage): List<String> =
        if (lang == AppLanguage.BN && optionsBn != null && optionsBn.size == options.size) optionsBn else options

    fun localizedExplanation(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !explanationBn.isNullOrBlank()) explanationBn else explanation
}

data class Flashcard(
    val id: String,
    val paper: Int,
    val chapter: String,
    val term: String,
    val definition: String,
    val diagramCue: String,
    val examTip: String,
    val aiGenerated: Boolean = false,
    val chapterBn: String? = null,
    val termBn: String? = null,
    val definitionBn: String? = null,
    val diagramCueBn: String? = null,
    val examTipBn: String? = null
) {
    fun localizedChapter(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !chapterBn.isNullOrBlank()) chapterBn else chapter

    fun localizedTerm(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !termBn.isNullOrBlank()) termBn else term

    fun localizedDefinition(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !definitionBn.isNullOrBlank()) definitionBn else definition

    fun localizedDiagramCue(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !diagramCueBn.isNullOrBlank()) diagramCueBn else diagramCue

    fun localizedExamTip(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !examTipBn.isNullOrBlank()) examTipBn else examTip
}

data class EssayPrompt(
    val id: String,
    val paper: Int,
    val chapter: String,
    val title: String,
    val marks: Int,
    val stimulus: String,
    val rubricChecklist: List<String>,
    val modelOutline: String,
    val chapterBn: String? = null,
    val titleBn: String? = null,
    val stimulusBn: String? = null,
    val rubricChecklistBn: List<String>? = null,
    val modelOutlineBn: String? = null
) {
    fun localizedChapter(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !chapterBn.isNullOrBlank()) chapterBn else chapter

    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !titleBn.isNullOrBlank()) titleBn else title

    fun localizedStimulus(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !stimulusBn.isNullOrBlank()) stimulusBn else stimulus

    fun localizedRubricChecklist(lang: AppLanguage): List<String> =
        if (lang == AppLanguage.BN && !rubricChecklistBn.isNullOrEmpty()) rubricChecklistBn else rubricChecklist

    fun localizedModelOutline(lang: AppLanguage): String =
        if (lang == AppLanguage.BN && !modelOutlineBn.isNullOrBlank()) modelOutlineBn else modelOutline
}

data class EssayFeedbackResult(
    val scoreOutOf10: Int,
    val knowledgeScore: Int,
    val analysisScore: Int,
    val evaluationScore: Int,
    val strengths: List<String>,
    val missingConcepts: List<String>,
    val improvements: List<String>,
    val modelParagraph: String
)

data class TutorChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class UserProgressStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "HSC Candidate",
    val paper1Attempted: Long = 0L,
    val paper1Correct: Long = 0L,
    val paper2Attempted: Long = 0L,
    val paper2Correct: Long = 0L,
    val flashcardsMastered: Long = 0L,
    val essaysCompleted: Long = 0L,
    val totalXp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class McqProgress(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val paper: Long = 1L,
    val selectedOption: Long = 0L,
    val answeredCorrectly: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlashcardProgress(
    @DocumentId val id: String = "",
    val cardId: String = "",
    val paper: Long = 1L,
    val mastered: Boolean = false,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EssaySubmission(
    @DocumentId val id: String = "",
    val promptId: String = "",
    val paper: Long = 1L,
    val promptTitle: String = "",
    val essayText: String = "",
    val scoreOutOf10: Long = 0L,
    val feedbackSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "HSC Candidate",
    val paper1Xp: Long = 0L,
    val paper2Xp: Long = 0L,
    val paper1Correct: Long = 0L,
    val paper1Attempted: Long = 0L,
    val paper2Correct: Long = 0L,
    val paper2Attempted: Long = 0L,
    val flashcardsMastered: Long = 0L,
    val essaysCompleted: Long = 0L,
    val totalXp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

package com.example.data

import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.EssayFeedbackResult
import com.example.model.EssayPrompt
import com.example.model.Flashcard
import com.example.model.TutorChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiTutorRepository {

    private fun tutorSystemInstruction(language: AppLanguage): Content = content {
        val base = "You are an expert, encouraging HSC Economics Tutor specializing in both " +
            "1st Paper (Microeconomics: scarcity, utility, demand & elasticity, production, " +
            "costs, market structures, market failure) and 2nd Paper (Macroeconomics & Development: " +
            "GDP/GNI, monetary policy, inflation & unemployment, fiscal policy, BoP & trade, " +
            "agriculture/industry, inequality & sustainable development). " +
            "Explain concepts clearly for high school HSC candidates, highlight diagram cues " +
            "(axes, curve shifts, equilibrium), and give concise exam-ready bullet points."
        val langDirective = if (language == AppLanguage.BN) {
            " ALWAYS respond in clear, natural academic Bengali (বাংলা) suitable for Bangladesh HSC Economics students, " +
                "keeping key formulas and curve labels (e.g. MC, ATC, AD, SRAS, PPF) easy to follow."
        } else {
            " Respond in clear English."
        }
        text(base + langDirective)
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        language: AppLanguage
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction(language),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModelEn by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, AppLanguage.EN)
    }

    private val fallbackChatModelEn by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, AppLanguage.EN)
    }

    private val primaryChatModelBn by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, AppLanguage.BN)
    }

    private val fallbackChatModelBn by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, AppLanguage.BN)
    }

    private val essayFeedbackSchema = Schema.obj(
        properties = mapOf(
            "scoreOutOf10" to Schema.integer("Overall mark out of 10"),
            "knowledgeScore" to Schema.integer("Knowledge & definitions mark out of 3"),
            "analysisScore" to Schema.integer("Economic analysis & diagram reasoning mark out of 4"),
            "evaluationScore" to Schema.integer("Critical evaluation & policy judgement mark out of 3"),
            "strengths" to Schema.array(Schema.string(), "2-3 concrete strengths in the student's essay"),
            "missingConcepts" to Schema.array(Schema.string(), "2-3 key concepts, diagrams, or caveats missed"),
            "improvements" to Schema.array(Schema.string(), "2-3 actionable steps to reach Band 6 / A+"),
            "modelParagraph" to Schema.string("One polished sample A+ analytical paragraph tailored to the prompt")
        )
    )

    private fun createEssayModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are an official HSC Economics Board Examiner. Grade student practice essays " +
                        "fairly and constructively on a 10-mark rubric (Knowledge 3, Analysis/Diagrams 4, Evaluation 3). " +
                        "Reward accurate terminology, causal chains, and balanced real-world evaluation. " +
                        "Follow any language instruction specified in the user prompt."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = essayFeedbackSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryEssayModel by lazy {
        createEssayModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackEssayModel by lazy {
        createEssayModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string("Concise economic concept title"),
                        "definition" to Schema.string("Clear 1-2 sentence HSC definition"),
                        "diagramCue" to Schema.string("Key axes, curve shifts, or formula"),
                        "examTip" to Schema.string("Common HSC exam trap or evaluation tip")
                    )
                ),
                description = "3 high-yield HSC Economics flashcards"
            )
        )
    )

    private fun createFlashcardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = flashcardSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryFlashcardModel by lazy {
        createFlashcardModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackFlashcardModel by lazy {
        createFlashcardModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamTutorReply(
        historyMessages: List<TutorChatMessage>,
        userMessage: String,
        language: AppLanguage,
        onPartialUpdate: (String) -> Unit
    ): String {
        val historyContent: List<Content> = historyMessages.takeLast(12).map { msg ->
            content(role = if (msg.isFromUser) "user" else "model") {
                text(msg.text)
            }
        }
        val primary = if (language == AppLanguage.BN) primaryChatModelBn else primaryChatModelEn
        val fallback = if (language == AppLanguage.BN) fallbackChatModelBn else fallbackChatModelEn

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = historyContent)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialUpdate(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun gradeEssay(
        prompt: EssayPrompt,
        studentEssay: String,
        language: AppLanguage
    ): EssayFeedbackResult {
        val examinerPrompt = buildString {
            append("HSC Economics Paper ${prompt.paper} (${prompt.localizedChapter(language)})\n")
            append("Question (${prompt.marks} marks): ${prompt.localizedTitle(language)}\n")
            append("Stimulus: ${prompt.localizedStimulus(language)}\n")
            append("Checklist criteria: ${prompt.localizedRubricChecklist(language).joinToString("; ")}\n")
            if (language == AppLanguage.BN) {
                append(
                    "LANGUAGE REQUIREMENT: Write ALL text fields (strengths, missingConcepts, " +
                        "improvements, modelParagraph) exclusively in clear, natural academic Bengali (বাংলা) " +
                        "suitable for Bangladesh HSC Economics candidates. Grade accurately regardless of whether " +
                        "the student wrote in Bangla or English.\n"
                )
            }
            append("\nStudent Essay:\n$studentEssay")
        }

        val jsonString = runWithFallback(primaryEssayModel, fallbackEssayModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(examinerPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Examiner returned an empty evaluation.")
        }

        val obj = JSONObject(jsonString)
        val strengthsArr = obj.optJSONArray("strengths")
        val missingArr = obj.optJSONArray("missingConcepts")
        val improvementsArr = obj.optJSONArray("improvements")

        val knowledge = obj.optInt("knowledgeScore", 2).coerceIn(0, 3)
        val analysis = obj.optInt("analysisScore", 2).coerceIn(0, 4)
        val evaluation = obj.optInt("evaluationScore", 2).coerceIn(0, 3)
        val total = obj.optInt("scoreOutOf10", knowledge + analysis + evaluation).coerceIn(0, 10)

        return EssayFeedbackResult(
            scoreOutOf10 = total,
            knowledgeScore = knowledge,
            analysisScore = analysis,
            evaluationScore = evaluation,
            strengths = (0 until (strengthsArr?.length() ?: 0)).map { strengthsArr!!.getString(it) },
            missingConcepts = (0 until (missingArr?.length() ?: 0)).map { missingArr!!.getString(it) },
            improvements = (0 until (improvementsArr?.length() ?: 0)).map { improvementsArr!!.getString(it) },
            modelParagraph = obj.optString("modelParagraph", "")
        )
    }

    suspend fun generateCustomFlashcards(
        paper: Int,
        topic: String,
        language: AppLanguage
    ): List<Flashcard> {
        val paperLabel = if (paper == 1) "1st Paper (Microeconomics)" else "2nd Paper (Macroeconomics & Development)"
        val prompt = buildString {
            append("Generate 3 high-yield HSC Economics $paperLabel flashcards specifically focused on: $topic. ")
            append("Include clear definitions, diagram/formula cues, and practical exam tips.")
            if (language == AppLanguage.BN) {
                append(
                    " LANGUAGE REQUIREMENT: Write all fields (term, definition, diagramCue, examTip) " +
                        "exclusively in clear, natural academic Bengali (বাংলা) for Bangladesh HSC Economics students."
                )
            }
        }

        val jsonString = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty flashcard deck.")
        }

        val obj = JSONObject(jsonString)
        val cardsArray = obj.getJSONArray("cards")
        val batchPrefix = UUID.randomUUID().toString().replace("-", "").take(8)
        return (0 until cardsArray.length()).map { idx ->
            val item = cardsArray.getJSONObject(idx)
            Flashcard(
                id = "ai_p${paper}_${batchPrefix}_$idx",
                paper = paper,
                chapter = topic.take(40),
                term = item.getString("term"),
                definition = item.getString("definition"),
                diagramCue = item.getString("diagramCue"),
                examTip = item.getString("examTip"),
                aiGenerated = true
            )
        }
    }
}

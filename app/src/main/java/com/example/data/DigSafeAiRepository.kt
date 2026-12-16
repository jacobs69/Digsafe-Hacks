package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "DigSafeAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class TenderAnalysisResult(
    val documentTitle: String,
    val estimatedValueInr: String,
    val workQuantities: List<String>,
    val missingDocuments: List<String>,
    val inspectionChecklist: List<String>,
    val riskObservations: String
)

class DigSafeAiRepository {

    private val systemPrompt = content {
        text(
            """
            You are DIGSAFE Intelligence, an enterprise GovTech infrastructure analyst for municipal roadwork coordination in India.
            STRICT GOVERNANCE RULES:
            1. Rely ONLY on the verified platform records supplied in the user context. Never invent budgets, contract codes, roads, or statuses.
            2. Always cite exact record IDs (e.g., ROAD-MH-001, PROP-2026-001, CON-2026-01, ANOM-001, INSP-2026-01).
            3. Clearly label what comes from [Verified Platform Data] vs [AI Observation].
            4. Never accuse any contractor of corruption or fraud. Use neutral terms such as "anomaly detected", "requires authorised review", or "documentation discrepancy".
            5. Explicitly state that human engineering or administrative approval is required before any financial release or road reopening.
            6. Format all currency in Indian Rupees (INR) and keep responses concise, structured, and executive-ready.
            """.trimIndent()
        )
    }

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryGeneralModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackGeneralModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val tenderSchema = Schema.obj(
        properties = mapOf(
            "documentTitle" to Schema.string("Title or reference of the analyzed tender/contract"),
            "estimatedValueInr" to Schema.string("Extracted sanctioned or revised value in INR"),
            "workQuantities" to Schema.array(
                items = Schema.string(),
                description = "Extracted physical quantities such as pipe length, trench depth, asphalt area"
            ),
            "missingDocuments" to Schema.array(
                items = Schema.string(),
                description = "Missing permissions, test logs, or compliance documents identified"
            ),
            "inspectionChecklist" to Schema.array(
                items = Schema.string(),
                description = "Recommended site inspection checklist items for municipal engineers"
            ),
            "riskObservations" to Schema.string("Neutral governance observations requiring human review")
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tenderSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStructuredModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamIntelligenceAnswer(
        question: String,
        platformContext: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            LIVE PLATFORM RECORDS (SIMULATED DEMO DATA):
            $platformContext

            USER QUERY:
            $question
        """.trimIndent()

        return runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onChunk(acc.toString())
                }
            }
            acc.toString()
        }
    }

    suspend fun analyzeTenderDocumentStructured(tenderText: String): TenderAnalysisResult {
        val prompt = """
            Analyze the following municipal tender/contract excerpt and return structured JSON matching the schema.
            Extract contract value in INR, physical work quantities, missing compliance documentation, and a 5-point site inspection checklist.
            Keep all observations neutral and factual.

            DOCUMENT TEXT:
            $tenderText
        """.trimIndent()

        val jsonString = runWithFallback(primaryStructuredModel, fallbackStructuredModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonString)
        fun readList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }
        return TenderAnalysisResult(
            documentTitle = obj.optString("documentTitle", "Contract Document"),
            estimatedValueInr = obj.optString("estimatedValueInr", "Not specified"),
            workQuantities = readList("workQuantities"),
            missingDocuments = readList("missingDocuments"),
            inspectionChecklist = readList("inspectionChecklist"),
            riskObservations = obj.optString("riskObservations", "Requires authorised municipal verification.")
        )
    }

    suspend fun compareSitePhotos(
        roadCode: String,
        roadName: String,
        beforeBitmap: Bitmap,
        afterBitmap: Bitmap,
        onChunk: (String) -> Unit
    ): String {
        val multimodalPrompt = content {
            text(
                """
                Compare these two roadwork site photographs for $roadCode ($roadName).
                Image 1: During/Pre-restoration excavation stage.
                Image 2: Post-restoration resurfaced road stage.

                Provide concise, structured engineering observations covering:
                1. Visible surface condition change between trench work and resurfaced tarmac.
                2. Apparent alignment, edge finishing, lane markings, and kerb/drainage cleanliness.
                3. Any visible items requiring manual site engineer verification (compaction core test, level check, safety clearance).
                IMPORTANT: End with a clear statement that AI image comparison assists documentation review only and does NOT certify engineering quality.
                """.trimIndent()
            )
            image(beforeBitmap)
            image(afterBitmap)
        }

        return runWithFallback(primaryGeneralModel, fallbackGeneralModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onChunk(acc.toString())
                }
            }
            acc.toString()
        }
    }
}

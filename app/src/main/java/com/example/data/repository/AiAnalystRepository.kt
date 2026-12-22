package com.example.data.repository

import android.util.Log
import com.example.data.models.BenchmarkAuditOutput
import com.example.data.models.DesignSpecOutput
import com.example.data.models.UniqueItemOutput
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

private const val AI_TAG = "AiAnalystRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val SYSTEM_PERSONA = """
You are a senior 2D/2.5D Action RPG systems designer and balance analyst specializing in titles inspired by Path of Exile, Diablo, and Torchlight.
Give concise, practical, systems-first recommendations focused on progression pacing (Early/Mid/Endgame), combat feel, skill synergy, loot economy, grind fatigue mitigation, and 2.5D visual feedback loops.
Keep responses crisp and scannable with clear structure.
"""

class AiAnalystRepository {

    private fun isTransientFailure(e: Exception): Boolean {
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
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig { thinkingLevel = level }
        maxOutputTokens = 4096
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val designSpecSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise mechanic or system title"),
            "phase" to Schema.enumeration(
                values = listOf("CONCEPT", "EARLY", "MID", "ENDGAME", "POST_LAUNCH"),
                description = "Primary progression phase"
            ),
            "category" to Schema.enumeration(
                values = listOf("COMBAT", "SKILLS", "LOOT", "GRIND", "FEEDBACK", "FRAMEWORK"),
                description = "Primary ARPG system category"
            ),
            "coreLoop" to Schema.string(description = "Concise trigger -> action -> reward -> escalation loop"),
            "scalingFormula" to Schema.string(description = "Recommended math curve or scaling formula"),
            "feedbackMechanisms" to Schema.array(
                items = Schema.string(),
                description = "3-4 concrete 2.5D visual, audio, or haptic cues"
            ),
            "fatigueRisks" to Schema.array(
                items = Schema.string(),
                description = "2-3 burnout or exploit risks"
            ),
            "balanceTargets" to Schema.array(
                items = Schema.string(),
                description = "3 concrete measurable playtest tuning targets"
            ),
            "summary" to Schema.string(description = "2-sentence strategic recommendation")
        )
    )

    private fun specConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = designSpecSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySpecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = specConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val fallbackSpecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = specConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val uniqueItemSchema = Schema.obj(
        properties = mapOf(
            "itemName" to Schema.string(description = "Evocative Torchlight/Diablo-style unique name"),
            "slot" to Schema.string(description = "Equipment slot"),
            "rarity" to Schema.enumeration(values = listOf("UNIQUE", "MYTHIC")),
            "buildIdentity" to Schema.string(description = "How this item transforms a playstyle"),
            "keyAffixes" to Schema.array(items = Schema.string(), description = "3-5 flavorful affixes with numbers"),
            "downsideOrTension" to Schema.string(description = "Meaningful trade-off or build tension"),
            "dropSource" to Schema.string(description = "Target farm boss/tier & soft-pity suggestion"),
            "chaseRationale" to Schema.string(description = "Why grinding for this item feels memorable")
        )
    )

    private fun itemConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = uniqueItemSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryItemModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = itemConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val fallbackItemModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = itemConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "conceptTitle" to Schema.string(description = "Short title summarizing the audited concept"),
            "poeAlignmentScore" to Schema.integer(description = "1-10 alignment with PoE depth & agency"),
            "diabloAlignmentScore" to Schema.integer(description = "1-10 alignment with Diablo feel & pacing"),
            "torchlightAlignmentScore" to Schema.integer(description = "1-10 alignment with Torchlight clarity & joy"),
            "strengths" to Schema.array(items = Schema.string(), description = "2-4 core strengths"),
            "blindSpots" to Schema.array(items = Schema.string(), description = "2-4 risks or blind spots"),
            "recommendedIterations" to Schema.array(items = Schema.string(), description = "3 prioritized next steps"),
            "verdict" to Schema.string(description = "Concise 2-sentence design verdict")
        )
    )

    private fun auditConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = auditSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAuditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = auditConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    private val fallbackAuditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = auditConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_PERSONA) }
        )
    }

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        onPartial: (String) -> Unit
    ): String = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial(buffer.toString())
            }
        }
        buffer.toString()
    }

    suspend fun generateDesignSpec(prompt: String): DesignSpecOutput {
        val raw = runWithFallback(primarySpecModel, fallbackSpecModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "Create a structured 2.5D ARPG system design specification for: $prompt"
            ).collect { chunk -> buffer.append(chunk.text.orEmpty()) }
            buffer.toString()
        }
        val json = JSONObject(raw)
        return DesignSpecOutput(
            title = json.getString("title"),
            phase = json.getString("phase"),
            category = json.getString("category"),
            coreLoop = json.getString("coreLoop"),
            scalingFormula = json.getString("scalingFormula"),
            feedbackMechanisms = json.getJSONArray("feedbackMechanisms").toStringList(),
            fatigueRisks = json.getJSONArray("fatigueRisks").toStringList(),
            balanceTargets = json.getJSONArray("balanceTargets").toStringList(),
            summary = json.getString("summary")
        )
    }

    suspend fun generateUniqueItem(prompt: String): UniqueItemOutput {
        val raw = runWithFallback(primaryItemModel, fallbackItemModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "Architect a build-defining 2.5D ARPG Unique or Mythic item based on: $prompt"
            ).collect { chunk -> buffer.append(chunk.text.orEmpty()) }
            buffer.toString()
        }
        val json = JSONObject(raw)
        return UniqueItemOutput(
            itemName = json.getString("itemName"),
            slot = json.getString("slot"),
            rarity = json.getString("rarity"),
            buildIdentity = json.getString("buildIdentity"),
            keyAffixes = json.getJSONArray("keyAffixes").toStringList(),
            downsideOrTension = json.getString("downsideOrTension"),
            dropSource = json.getString("dropSource"),
            chaseRationale = json.getString("chaseRationale")
        )
    }

    suspend fun generateBenchmarkAudit(prompt: String): BenchmarkAuditOutput {
        val raw = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "Audit this 2.5D ARPG mechanic idea against Path of Exile, Diablo, and Torchlight best practices: $prompt"
            ).collect { chunk -> buffer.append(chunk.text.orEmpty()) }
            buffer.toString()
        }
        val json = JSONObject(raw)
        return BenchmarkAuditOutput(
            conceptTitle = json.getString("conceptTitle"),
            poeAlignmentScore = json.getInt("poeAlignmentScore").coerceIn(1, 10),
            diabloAlignmentScore = json.getInt("diabloAlignmentScore").coerceIn(1, 10),
            torchlightAlignmentScore = json.getInt("torchlightAlignmentScore").coerceIn(1, 10),
            strengths = json.getJSONArray("strengths").toStringList(),
            blindSpots = json.getJSONArray("blindSpots").toStringList(),
            recommendedIterations = json.getJSONArray("recommendedIterations").toStringList(),
            verdict = json.getString("verdict")
        )
    }

    private fun org.json.JSONArray.toStringList(): List<String> =
        (0 until length()).map { getString(it) }
}

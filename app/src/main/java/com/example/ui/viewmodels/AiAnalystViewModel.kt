package com.example.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.AiMode
import com.example.data.models.AnalystMessage
import com.example.data.models.BenchmarkAuditOutput
import com.example.data.models.DesignSpecOutput
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.UniqueItemOutput
import com.example.data.models.VaultDraft
import com.example.data.repository.AiAnalystRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiAnalystVM"

sealed interface AnalystResultState {
    data object Idle : AnalystResultState
    data object Loading : AnalystResultState
    data class Streaming(val partialText: String) : AnalystResultState
    data class SpecReady(val spec: DesignSpecOutput, val prompt: String) : AnalystResultState
    data class ItemReady(val item: UniqueItemOutput, val prompt: String) : AnalystResultState
    data class AuditReady(val audit: BenchmarkAuditOutput, val prompt: String) : AnalystResultState
    data class ChatReady(val latestReply: String, val prompt: String) : AnalystResultState
    data class Error(val message: String) : AnalystResultState
}

data class AiAnalystUiState(
    val selectedMode: AiMode = AiMode.CHAT,
    val promptInput: String = "",
    val messages: List<AnalystMessage> = emptyList(),
    val resultState: AnalystResultState = AnalystResultState.Idle
)

class AiAnalystViewModel(
    private val repository: AiAnalystRepository = AiAnalystRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiAnalystUiState())
    val uiState: StateFlow<AiAnalystUiState> = _uiState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    fun selectMode(mode: AiMode) {
        _uiState.update { it.copy(selectedMode = mode, resultState = AnalystResultState.Idle) }
    }

    fun updatePrompt(text: String) {
        _uiState.update { it.copy(promptInput = text) }
    }

    fun applyQuickPrompt(text: String) {
        _uiState.update { it.copy(promptInput = text) }
        submitPrompt()
    }

    fun submitPrompt() {
        val current = _uiState.value
        val prompt = current.promptInput.trim()
        if (prompt.isEmpty() || current.resultState is AnalystResultState.Loading || current.resultState is AnalystResultState.Streaming) {
            return
        }

        val mode = current.selectedMode
        _uiState.update {
            it.copy(
                promptInput = if (mode == AiMode.CHAT) "" else it.promptInput,
                resultState = AnalystResultState.Loading,
                messages = if (mode == AiMode.CHAT) {
                    it.messages + AnalystMessage(UUID.randomUUID().toString(), true, prompt, mode)
                } else it.messages
            )
        }

        viewModelScope.launch {
            try {
                when (mode) {
                    AiMode.CHAT -> {
                        val reply = repository.streamChatReply(
                            history = chatHistory.toList(),
                            userMessage = prompt,
                            onPartial = { partial ->
                                _uiState.update {
                                    it.copy(resultState = AnalystResultState.Streaming(partial))
                                }
                            }
                        )
                        if (reply.isNotBlank()) {
                            chatHistory.add(content("user") { text(prompt) })
                            chatHistory.add(content("model") { text(reply) })
                            _uiState.update {
                                it.copy(
                                    messages = it.messages + AnalystMessage(
                                        UUID.randomUUID().toString(),
                                        false,
                                        reply,
                                        mode
                                    ),
                                    resultState = AnalystResultState.ChatReady(reply, prompt)
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(resultState = AnalystResultState.Error("Analyst returned an empty reply."))
                            }
                        }
                    }

                    AiMode.SPEC -> {
                        val spec = repository.generateDesignSpec(prompt)
                        _uiState.update {
                            it.copy(resultState = AnalystResultState.SpecReady(spec, prompt))
                        }
                    }

                    AiMode.UNIQUE_ITEM -> {
                        val item = repository.generateUniqueItem(prompt)
                        _uiState.update {
                            it.copy(resultState = AnalystResultState.ItemReady(item, prompt))
                        }
                    }

                    AiMode.AUDIT -> {
                        val audit = repository.generateBenchmarkAudit(prompt)
                        _uiState.update {
                            it.copy(resultState = AnalystResultState.AuditReady(audit, prompt))
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback", e)
                _uiState.update {
                    it.copy(resultState = AnalystResultState.Error("Request timed out. Please retry with a shorter prompt."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Analyst failed", e)
                _uiState.update {
                    it.copy(
                        resultState = AnalystResultState.Error(
                            e.localizedMessage ?: "AI Analyst request failed. Verify connection and try again."
                        )
                    )
                }
            }
        }
    }

    fun clearChat() {
        chatHistory.clear()
        _uiState.update {
            it.copy(messages = emptyList(), resultState = AnalystResultState.Idle)
        }
    }

    fun buildVaultDraftFromResult(): VaultDraft? {
        return when (val result = _uiState.value.resultState) {
            is AnalystResultState.SpecReady -> {
                val s = result.spec
                val body = buildString {
                    appendLine(s.summary)
                    appendLine()
                    appendLine("Core Loop: ${s.coreLoop}")
                    appendLine("Scaling Formula: ${s.scalingFormula}")
                    appendLine()
                    appendLine("2.5D Feedback Cues:")
                    s.feedbackMechanisms.forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("Fatigue Risks:")
                    s.fatigueRisks.forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("Balance Targets:")
                    s.balanceTargets.forEach { appendLine("• $it") }
                }.trim()
                VaultDraft(
                    title = s.title,
                    phase = KnowledgePhase.safeParse(s.phase),
                    category = KnowledgeCategory.safeParse(s.category),
                    promptText = result.prompt,
                    content = body,
                    inspirationTags = listOf("AI Spec", "Original"),
                    sourceType = KnowledgeSource.AI_GENERATED
                )
            }

            is AnalystResultState.ItemReady -> {
                val i = result.item
                val body = buildString {
                    appendLine("${i.rarity} ${i.slot}")
                    appendLine()
                    appendLine("Build Identity: ${i.buildIdentity}")
                    appendLine()
                    appendLine("Affixes:")
                    i.keyAffixes.forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("Tension / Downside: ${i.downsideOrTension}")
                    appendLine("Drop Source: ${i.dropSource}")
                    appendLine()
                    appendLine("Chase Rationale: ${i.chaseRationale}")
                }.trim()
                VaultDraft(
                    title = "${i.itemName} (${i.slot})",
                    phase = KnowledgePhase.ENDGAME,
                    category = KnowledgeCategory.LOOT,
                    promptText = result.prompt,
                    content = body,
                    inspirationTags = listOf("Unique Item", "AI Spec"),
                    sourceType = KnowledgeSource.AI_GENERATED
                )
            }

            is AnalystResultState.AuditReady -> {
                val a = result.audit
                val body = buildString {
                    appendLine("Alignment — PoE: ${a.poeAlignmentScore}/10 | Diablo: ${a.diabloAlignmentScore}/10 | Torchlight: ${a.torchlightAlignmentScore}/10")
                    appendLine()
                    appendLine("Verdict: ${a.verdict}")
                    appendLine()
                    appendLine("Strengths:")
                    a.strengths.forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("Blind Spots:")
                    a.blindSpots.forEach { appendLine("• $it") }
                    appendLine()
                    appendLine("Recommended Iterations:")
                    a.recommendedIterations.forEach { appendLine("• $it") }
                }.trim()
                VaultDraft(
                    title = "Audit: ${a.conceptTitle}",
                    phase = KnowledgePhase.CONCEPT,
                    category = KnowledgeCategory.FRAMEWORK,
                    promptText = result.prompt,
                    content = body,
                    inspirationTags = listOf("PoE", "Diablo", "Torchlight"),
                    sourceType = KnowledgeSource.AI_GENERATED
                )
            }

            is AnalystResultState.ChatReady -> VaultDraft(
                title = result.prompt.take(64).ifBlank { "AI Design Critique" },
                phase = KnowledgePhase.CONCEPT,
                category = KnowledgeCategory.PROMPT_LOG,
                promptText = result.prompt,
                content = result.latestReply,
                inspirationTags = listOf("AI Critique"),
                sourceType = KnowledgeSource.AI_GENERATED
            )

            else -> null
        }
    }
}

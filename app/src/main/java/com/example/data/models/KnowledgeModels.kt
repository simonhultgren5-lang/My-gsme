package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class KnowledgePhase(val label: String) {
    CONCEPT("Concept"),
    EARLY("Early Game"),
    MID("Mid Game"),
    ENDGAME("Endgame"),
    POST_LAUNCH("Post-Launch");

    companion object {
        fun safeParse(raw: String): KnowledgePhase =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONCEPT
    }
}

enum class KnowledgeCategory(val label: String) {
    COMBAT("Combat"),
    SKILLS("Skills"),
    LOOT("Loot"),
    GRIND("Grind"),
    FEEDBACK("Feedback"),
    PROMPT_LOG("Prompt Log"),
    FRAMEWORK("Framework");

    companion object {
        fun safeParse(raw: String): KnowledgeCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FRAMEWORK
    }
}

enum class KnowledgeStatus(val label: String) {
    DRAFT("Draft"),
    TESTING("Testing"),
    VALIDATED("Validated"),
    ARCHIVED("Archived");

    companion object {
        fun safeParse(raw: String): KnowledgeStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class KnowledgeSource(val label: String) {
    MANUAL("Manual"),
    AI_GENERATED("AI Analyst");

    companion object {
        fun safeParse(raw: String): KnowledgeSource =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class KnowledgeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val phase: String = KnowledgePhase.CONCEPT.name,
    val category: String = KnowledgeCategory.FRAMEWORK.name,
    val status: String = KnowledgeStatus.DRAFT.name,
    val iterationVersion: Long = 1L,
    val promptText: String = "",
    val content: String = "",
    val inspirationTags: List<String> = emptyList(),
    val sourceType: String = KnowledgeSource.MANUAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedPhase(): KnowledgePhase = KnowledgePhase.safeParse(phase)
    fun parsedCategory(): KnowledgeCategory = KnowledgeCategory.safeParse(category)
    fun parsedStatus(): KnowledgeStatus = KnowledgeStatus.safeParse(status)
    fun parsedSource(): KnowledgeSource = KnowledgeSource.safeParse(sourceType)

    companion object {
        const val MAX_TITLE_LEN = 140
        const val MAX_PROMPT_LEN = 4000
        const val MAX_CONTENT_LEN = 12000
        const val MAX_TAGS = 8
        const val MAX_TAG_LEN = 32

        fun sanitizeTags(rawTags: List<String>): List<String> =
            rawTags.map { it.trim().take(MAX_TAG_LEN) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_TAGS)

        fun toCreateMap(
            userId: String,
            title: String,
            phase: KnowledgePhase,
            category: KnowledgeCategory,
            status: KnowledgeStatus,
            iterationVersion: Long,
            promptText: String,
            content: String,
            inspirationTags: List<String>,
            sourceType: KnowledgeSource
        ): Map<String, Any> = mapOf(
            "userId" to userId,
            "title" to title.trim().take(MAX_TITLE_LEN),
            "phase" to phase.name,
            "category" to category.name,
            "status" to status.name,
            "iterationVersion" to iterationVersion.coerceIn(1L, 9999L),
            "promptText" to promptText.trim().take(MAX_PROMPT_LEN),
            "content" to content.trim().take(MAX_CONTENT_LEN),
            "inspirationTags" to sanitizeTags(inspirationTags),
            "sourceType" to sourceType.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(
            title: String,
            phase: KnowledgePhase,
            category: KnowledgeCategory,
            status: KnowledgeStatus,
            iterationVersion: Long,
            promptText: String,
            content: String,
            inspirationTags: List<String>,
            sourceType: KnowledgeSource
        ): Map<String, Any> = mapOf(
            "title" to title.trim().take(MAX_TITLE_LEN),
            "phase" to phase.name,
            "category" to category.name,
            "status" to status.name,
            "iterationVersion" to iterationVersion.coerceIn(1L, 9999L),
            "promptText" to promptText.trim().take(MAX_PROMPT_LEN),
            "content" to content.trim().take(MAX_CONTENT_LEN),
            "inspirationTags" to sanitizeTags(inspirationTags),
            "sourceType" to sourceType.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class KnowledgeRevision(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryId: String = "",
    val versionNumber: Long = 1L,
    val title: String = "",
    val phase: String = KnowledgePhase.CONCEPT.name,
    val category: String = KnowledgeCategory.FRAMEWORK.name,
    val status: String = KnowledgeStatus.DRAFT.name,
    val changeNote: String = "",
    val promptText: String = "",
    val content: String = "",
    val inspirationTags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedPhase(): KnowledgePhase = KnowledgePhase.safeParse(phase)
    fun parsedCategory(): KnowledgeCategory = KnowledgeCategory.safeParse(category)
    fun parsedStatus(): KnowledgeStatus = KnowledgeStatus.safeParse(status)

    companion object {
        const val MAX_CHANGE_NOTE_LEN = 500

        fun toCreateMap(
            userId: String,
            entryId: String,
            versionNumber: Long,
            title: String,
            phase: KnowledgePhase,
            category: KnowledgeCategory,
            status: KnowledgeStatus,
            changeNote: String,
            promptText: String,
            content: String,
            inspirationTags: List<String>
        ): Map<String, Any> = mapOf(
            "userId" to userId,
            "entryId" to entryId,
            "versionNumber" to versionNumber.coerceIn(1L, 9999L),
            "title" to title.trim().take(KnowledgeEntry.MAX_TITLE_LEN),
            "phase" to phase.name,
            "category" to category.name,
            "status" to status.name,
            "changeNote" to changeNote.trim().take(MAX_CHANGE_NOTE_LEN),
            "promptText" to promptText.trim().take(KnowledgeEntry.MAX_PROMPT_LEN),
            "content" to content.trim().take(KnowledgeEntry.MAX_CONTENT_LEN),
            "inspirationTags" to KnowledgeEntry.sanitizeTags(inspirationTags),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}

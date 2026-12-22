package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgeEntry
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeRevision
import com.example.data.models.KnowledgeSource
import com.example.data.models.KnowledgeStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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
import java.text.SimpleDateFormat
import java.util.Locale

class KnowledgeVaultRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to access your Knowledge Vault.")

    fun observeEntries(): Flow<List<KnowledgeEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/entries"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("entries")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KnowledgeEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createEntry(
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        promptText: String,
        content: String,
        inspirationTags: List<String>,
        sourceType: KnowledgeSource
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries"
        return try {
            val uid = requireUserId()
            require(title.trim().isNotEmpty()) { "Title cannot be empty." }
            require(title.trim().length <= KnowledgeEntry.MAX_TITLE_LEN) { "Title exceeds 140 characters." }
            require(content.trim().isNotEmpty()) { "Content cannot be empty." }
            require(content.trim().length <= KnowledgeEntry.MAX_CONTENT_LEN) { "Content exceeds 12,000 characters." }
            require(promptText.trim().length <= KnowledgeEntry.MAX_PROMPT_LEN) { "Prompt exceeds 4,000 characters." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("entries")
                .document()
            docPath = docRef.path

            val payload = KnowledgeEntry.toCreateMap(
                userId = uid,
                title = title,
                phase = phase,
                category = category,
                status = status,
                iterationVersion = 1L,
                promptText = promptText,
                content = content,
                inspirationTags = inspirationTags,
                sourceType = sourceType
            )
            docRef.set(payload).await()
            // Write initial v1 snapshot to immutable revisions subcollection
            val revRef = docRef.collection("revisions").document()
            revRef.set(
                KnowledgeRevision.toCreateMap(
                    userId = uid,
                    entryId = docRef.id,
                    versionNumber = 1L,
                    title = title,
                    phase = phase,
                    category = category,
                    status = status,
                    changeNote = "Initial snapshot logged",
                    promptText = promptText,
                    content = content,
                    inspirationTags = inspirationTags
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRevisions(entryId: String): Flow<List<KnowledgeRevision>> = flow {
        val uid = requireUserId()
        require(entryId.isNotBlank()) { "Entry ID is required." }
        val path = "users/$uid/entries/$entryId/revisions"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)
                .collection("revisions")
                .orderBy("versionNumber", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KnowledgeRevision::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateEntry(
        entryId: String,
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        iterationVersion: Long,
        promptText: String,
        content: String,
        inspirationTags: List<String>,
        sourceType: KnowledgeSource,
        changeNote: String = "",
        recordSnapshot: Boolean = true
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required for update." }
            require(title.trim().isNotEmpty()) { "Title cannot be empty." }
            require(content.trim().isNotEmpty()) { "Content cannot be empty." }

            val docRef = db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)
            docPath = docRef.path

            val payload = KnowledgeEntry.toUpdateMap(
                title = title,
                phase = phase,
                category = category,
                status = status,
                iterationVersion = iterationVersion,
                promptText = promptText,
                content = content,
                inspirationTags = inspirationTags,
                sourceType = sourceType
            )
            docRef.update(payload).await()

            if (recordSnapshot || changeNote.isNotBlank()) {
                val revRef = docRef.collection("revisions").document()
                val resolvedNote = changeNote.trim().ifBlank { "Saved iteration v$iterationVersion" }
                revRef.set(
                    KnowledgeRevision.toCreateMap(
                        userId = uid,
                        entryId = entryId,
                        versionNumber = iterationVersion,
                        title = title,
                        phase = phase,
                        category = category,
                        status = status,
                        changeNote = resolvedNote,
                        promptText = promptText,
                        content = content,
                        inspirationTags = inspirationTags
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreRevision(
        entry: KnowledgeEntry,
        revision: KnowledgeRevision
    ): Result<Long> {
        val nextVersion = (entry.iterationVersion + 1L).coerceIn(1L, 9999L)
        val res = updateEntry(
            entryId = entry.id,
            title = revision.title,
            phase = revision.parsedPhase(),
            category = revision.parsedCategory(),
            status = revision.parsedStatus(),
            iterationVersion = nextVersion,
            promptText = revision.promptText,
            content = revision.content,
            inspirationTags = revision.inspirationTags,
            sourceType = entry.parsedSource(),
            changeNote = "Restored from v${revision.versionNumber}",
            recordSnapshot = true
        )
        return res.map { nextVersion }
    }

    suspend fun deleteEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID is required for deletion." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("entries")
                .document(entryId)
            docPath = docRef.path
            // Clean up child revision snapshots before removing parent entry
            val revSnap = docRef.collection("revisions").get().await()
            for (revDoc in revSnap.documents) {
                revDoc.reference.delete().await()
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun exportMarkdownBrief(entries: List<KnowledgeEntry>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("# Emberforge — 2.5D ARPG Dynamic Knowledge Base")
        sb.appendLine()
        sb.appendLine("Total documented entries: **${entries.size}**")
        sb.appendLine()
        entries.forEach { entry ->
            sb.appendLine("## ${entry.title} (v${entry.iterationVersion})")
            sb.appendLine("- **Phase**: ${entry.parsedPhase().label}  |  **Category**: ${entry.parsedCategory().label}  |  **Status**: ${entry.parsedStatus().label}")
            if (entry.inspirationTags.isNotEmpty()) {
                sb.appendLine("- **Inspirations**: ${entry.inspirationTags.joinToString(", ")}")
            }
            entry.updatedAt?.let {
                sb.appendLine("- **Updated**: ${dateFormat.format(it.toDate())}")
            }
            if (entry.promptText.isNotBlank()) {
                sb.appendLine()
                sb.appendLine("> **Prompt**: ${entry.promptText}")
            }
            sb.appendLine()
            sb.appendLine(entry.content)
            sb.appendLine()
            sb.appendLine("---")
            sb.appendLine()
        }
        return sb.toString()
    }
}

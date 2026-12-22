package com.example.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgeEntry
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeRevision
import com.example.data.models.KnowledgeSource
import com.example.data.models.KnowledgeStatus
import com.example.data.models.VaultDraft
import com.example.data.repository.ArpgCodexRepository
import com.example.data.repository.KnowledgeVaultRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface VaultEntriesState {
    data object Loading : VaultEntriesState
    data class Success(val entries: List<KnowledgeEntry>) : VaultEntriesState
    data class Error(val message: String) : VaultEntriesState
}

sealed interface RevisionsUiState {
    data object Idle : RevisionsUiState
    data object Loading : RevisionsUiState
    data class Success(val revisions: List<KnowledgeRevision>) : RevisionsUiState
    data class Error(val message: String) : RevisionsUiState
}

data class VaultFilterState(
    val query: String = "",
    val selectedPhase: KnowledgePhase? = null,
    val selectedCategory: KnowledgeCategory? = null,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class KnowledgeVaultViewModel(
    private val repository: KnowledgeVaultRepository
) : ViewModel() {

    val entriesState: StateFlow<VaultEntriesState> = repository.observeEntries()
        .map<List<KnowledgeEntry>, VaultEntriesState> { VaultEntriesState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(VaultEntriesState.Error(rootError.localizedMessage ?: "Failed to sync Knowledge Vault."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = VaultEntriesState.Loading
        )

    private val selectedHistoryEntryId = MutableStateFlow<String?>(null)

    val revisionsState: StateFlow<RevisionsUiState> = selectedHistoryEntryId
        .flatMapLatest { entryId ->
            if (entryId.isNullOrBlank()) {
                flowOf<RevisionsUiState>(RevisionsUiState.Idle)
            } else {
                repository.observeRevisions(entryId)
                    .map<List<KnowledgeRevision>, RevisionsUiState> { RevisionsUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(RevisionsUiState.Error(rootError.localizedMessage ?: "Failed to load version history."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = RevisionsUiState.Idle
        )

    private val _filterState = MutableStateFlow(VaultFilterState())
    val filterState: StateFlow<VaultFilterState> = _filterState.asStateFlow()

    fun openHistory(entryId: String?) {
        selectedHistoryEntryId.value = entryId
    }

    fun updateSearch(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun selectPhase(phase: KnowledgePhase?) {
        _filterState.update { it.copy(selectedPhase = if (it.selectedPhase == phase) null else phase) }
    }

    fun selectCategory(category: KnowledgeCategory?) {
        _filterState.update { it.copy(selectedCategory = if (it.selectedCategory == category) null else category) }
    }

    fun clearFeedback() {
        _filterState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun saveNewEntry(
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        promptText: String,
        content: String,
        tagsCsv: String,
        sourceType: KnowledgeSource = KnowledgeSource.MANUAL,
        onComplete: () -> Unit = {}
    ) {
        val tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        saveDraft(
            VaultDraft(
                title = title,
                phase = phase,
                category = category,
                promptText = promptText,
                content = content,
                inspirationTags = tags,
                sourceType = sourceType
            ),
            status = status,
            onComplete = onComplete
        )
    }

    fun saveDraft(
        draft: VaultDraft,
        status: KnowledgeStatus = KnowledgeStatus.DRAFT,
        onComplete: () -> Unit = {}
    ) {
        if (draft.title.isBlank() || draft.content.isBlank()) {
            _filterState.update { it.copy(errorMessage = "Title and content are required.") }
            return
        }
        _filterState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            val result = repository.createEntry(
                title = draft.title,
                phase = draft.phase,
                category = draft.category,
                status = status,
                promptText = draft.promptText,
                content = draft.content,
                inspirationTags = draft.inspirationTags,
                sourceType = draft.sourceType
            )
            result.fold(
                onSuccess = {
                    _filterState.update {
                        it.copy(isBusy = false, feedbackMessage = "Saved \"${draft.title.take(32)}\" to Vault.")
                    }
                    onComplete()
                },
                onFailure = { e ->
                    _filterState.update {
                        it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to save entry.")
                    }
                }
            )
        }
    }

    fun updateEntry(
        entry: KnowledgeEntry,
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        bumpIteration: Boolean,
        changeNote: String,
        promptText: String,
        content: String,
        tagsCsv: String,
        onComplete: () -> Unit = {}
    ) {
        if (title.isBlank() || content.isBlank()) {
            _filterState.update { it.copy(errorMessage = "Title and content are required.") }
            return
        }
        val nextVersion = if (bumpIteration) entry.iterationVersion + 1L else entry.iterationVersion
        val tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        _filterState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            val result = repository.updateEntry(
                entryId = entry.id,
                title = title,
                phase = phase,
                category = category,
                status = status,
                iterationVersion = nextVersion,
                promptText = promptText,
                content = content,
                inspirationTags = tags,
                sourceType = entry.parsedSource(),
                changeNote = changeNote,
                recordSnapshot = bumpIteration
            )
            result.fold(
                onSuccess = {
                    val label = if (bumpIteration) "Logged snapshot v$nextVersion." else "Updated entry."
                    _filterState.update { it.copy(isBusy = false, feedbackMessage = label) }
                    onComplete()
                },
                onFailure = { e ->
                    _filterState.update {
                        it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to update entry.")
                    }
                }
            )
        }
    }

    fun restoreRevision(
        entry: KnowledgeEntry,
        revision: KnowledgeRevision,
        onComplete: () -> Unit = {}
    ) {
        _filterState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            val result = repository.restoreRevision(entry, revision)
            result.fold(
                onSuccess = { nextVersion ->
                    _filterState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Restored v${revision.versionNumber} as new snapshot v$nextVersion."
                        )
                    }
                    onComplete()
                },
                onFailure = { e ->
                    _filterState.update {
                        it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to restore revision.")
                    }
                }
            )
        }
    }

    fun deleteEntry(entryId: String) {
        _filterState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            val result = repository.deleteEntry(entryId)
            result.fold(
                onSuccess = {
                    _filterState.update { it.copy(isBusy = false, feedbackMessage = "Entry removed.") }
                },
                onFailure = { e ->
                    _filterState.update {
                        it.copy(isBusy = false, errorMessage = e.localizedMessage ?: "Failed to delete entry.")
                    }
                }
            )
        }
    }

    fun seedStarterTemplates() {
        _filterState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            var successCount = 0
            for (tpl in ArpgCodexRepository.starterVaultTemplates) {
                val res = repository.createEntry(
                    title = tpl.title,
                    phase = tpl.phase,
                    category = tpl.category,
                    status = KnowledgeStatus.TESTING,
                    promptText = tpl.promptText,
                    content = tpl.content,
                    inspirationTags = tpl.inspirationTags,
                    sourceType = tpl.sourceType
                )
                if (res.isSuccess) successCount++
            }
            _filterState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = if (successCount > 0) "Added $successCount starter templates to your Vault." else null,
                    errorMessage = if (successCount == 0) "Could not seed templates. Check connection." else null
                )
            }
        }
    }

    fun buildMarkdownExport(entries: List<KnowledgeEntry>): String =
        repository.exportMarkdownBrief(entries)
}

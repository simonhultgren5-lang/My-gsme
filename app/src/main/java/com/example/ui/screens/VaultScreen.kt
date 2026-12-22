package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgeEntry
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.KnowledgeStatus
import com.example.ui.components.EmberDivider
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalForgeColors
import com.example.ui.viewmodels.KnowledgeVaultViewModel
import com.example.ui.viewmodels.VaultEntriesState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun VaultScreen(
    viewModel: KnowledgeVaultViewModel,
    userEmail: String?,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val entriesState by viewModel.entriesState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val revisionsState by viewModel.revisionsState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var editorOpen by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<KnowledgeEntry?>(null) }
    var historyEntry by remember { mutableStateOf<KnowledgeEntry?>(null) }

    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val dateFormat = remember { SimpleDateFormat("MMM d · HH:mm", Locale.US) }

    val allEntries = (entriesState as? VaultEntriesState.Success)?.entries.orEmpty()
    val filteredEntries = remember(allEntries, filterState.query, filterState.selectedPhase, filterState.selectedCategory) {
        allEntries.filter { entry ->
            val matchesPhase = filterState.selectedPhase == null || entry.parsedPhase() == filterState.selectedPhase
            val matchesCat = filterState.selectedCategory == null || entry.parsedCategory() == filterState.selectedCategory
            val q = filterState.query.trim()
            val matchesQuery = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.promptText.contains(q, ignoreCase = true) ||
                entry.content.contains(q, ignoreCase = true) ||
                entry.inspirationTags.any { it.contains(q, ignoreCase = true) }
            matchesPhase && matchesCat && matchesQuery
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Export & Sign Out
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        title = "Dynamic Knowledge Vault",
                        subtitle = userEmail?.let { "Synced · $it" } ?: "Every prompt, iteration & milestone.",
                        icon = Icons.Rounded.LibraryBooks,
                        accentColor = amber,
                        modifier = Modifier.weight(1f)
                    )
                    Row {
                        IconButton(
                            onClick = {
                                if (allEntries.isNotEmpty()) {
                                    val md = viewModel.buildMarkdownExport(allEntries)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Emberforge ARPG Knowledge Base")
                                        putExtra(Intent.EXTRA_TEXT, md)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Export Knowledge Base"))
                                }
                            },
                            enabled = allEntries.isNotEmpty(),
                            modifier = Modifier.testTag("vault_export_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Export Markdown", tint = cyan)
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("vault_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = forge.mutedText)
                        }
                    }
                }
            }

            // KPI Strip
            item {
                val validated = allEntries.count { it.parsedStatus() == KnowledgeStatus.VALIDATED }
                val totalIterations = allEntries.sumOf { it.iterationVersion }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VaultKpi("ENTRIES", "${allEntries.size}", amber, Modifier.weight(1f))
                    VaultKpi("ITERATIONS", "$totalIterations", cyan, Modifier.weight(1f))
                    VaultKpi("VALIDATED", "$validated", forge.success, Modifier.weight(1f))
                }
            }

            // Feedback / Error Banner
            if (!filterState.feedbackMessage.isNullOrBlank() || !filterState.errorMessage.isNullOrBlank()) {
                item {
                    val isError = !filterState.errorMessage.isNullOrBlank()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.clearFeedback() },
                        shape = MaterialTheme.shapes.small,
                        color = if (isError) MaterialTheme.colorScheme.errorContainer else forge.successContainer,
                        border = BorderStroke(1.dp, if (isError) forge.danger else forge.success)
                    ) {
                        Text(
                            text = filterState.errorMessage ?: filterState.feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else forge.success,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Search & Filters
            item {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search titles, prompts, tags...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KnowledgePhase.entries) { p ->
                        FilterChip(
                            selected = filterState.selectedPhase == p,
                            onClick = { viewModel.selectPhase(p) },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = amber.copy(alpha = 0.22f),
                                selectedLabelColor = amber
                            )
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KnowledgeCategory.entries) { c ->
                        FilterChip(
                            selected = filterState.selectedCategory == c,
                            onClick = { viewModel.selectCategory(c) },
                            label = { Text(c.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyan.copy(alpha = 0.2f),
                                selectedLabelColor = cyan
                            )
                        )
                    }
                }
            }

            // Content State
            when (val state = entriesState) {
                is VaultEntriesState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = amber)
                        }
                    }
                }

                is VaultEntriesState.Error -> {
                    item {
                        ForgeCard(borderColor = forge.danger) {
                            Text("Sync Error", style = MaterialTheme.typography.titleMedium, color = forge.danger)
                            Spacer(Modifier.height(4.dp))
                            Text(state.message, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                        }
                    }
                }

                is VaultEntriesState.Success -> {
                    if (allEntries.isEmpty()) {
                        item {
                            ForgeCard(borderColor = amber.copy(alpha = 0.4f)) {
                                Text(
                                    text = "Your Forge Vault Is Empty",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Document every prompt, playtest finding, and balancing tweak across Early, Mid, and Endgame progression—or load starter ARPG templates below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = forge.mutedText
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            editingEntry = null
                                            editorOpen = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = amber, contentColor = MaterialTheme.colorScheme.onPrimary),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("vault_empty_add_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("New Entry")
                                    }
                                    OutlinedButton(
                                        onClick = viewModel::seedStarterTemplates,
                                        enabled = !filterState.isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("vault_seed_templates_button")
                                    ) {
                                        Text("Load 3 Starters")
                                    }
                                }
                            }
                        }
                    } else if (filteredEntries.isEmpty()) {
                        item {
                            ForgeCard {
                                Text("No entries match your active filters.", style = MaterialTheme.typography.bodyMedium, color = forge.mutedText)
                            }
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val statusColor = when (entry.parsedStatus()) {
                                KnowledgeStatus.VALIDATED -> forge.success
                                KnowledgeStatus.TESTING -> cyan
                                KnowledgeStatus.ARCHIVED -> forge.subtleText
                                KnowledgeStatus.DRAFT -> amber
                            }
                            ForgeCard(
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        editingEntry = entry
                                        editorOpen = true
                                    }
                                    .testTag("vault_entry_${entry.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ForgeTagPill(entry.parsedPhase().label, amber)
                                        ForgeTagPill(entry.parsedCategory().label, cyan)
                                        ForgeTagPill("v${entry.iterationVersion}", violet)
                                    }
                                    ForgeTagPill(entry.parsedStatus().label, statusColor)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(entry.title, style = MaterialTheme.typography.titleMedium)

                                if (entry.promptText.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Prompt: ${entry.promptText}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cyan,
                                            maxLines = 2,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.mutedText,
                                    maxLines = 4
                                )

                                Spacer(Modifier.height(8.dp))
                                EmberDivider()
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (entry.parsedSource() == KnowledgeSource.AI_GENERATED) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = "AI Generated",
                                                tint = cyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        val timeStr = entry.updatedAt?.let { dateFormat.format(it.toDate()) } ?: "Syncing..."
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = forge.subtleText
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                historyEntry = entry
                                                viewModel.openHistory(entry.id)
                                            },
                                            modifier = Modifier.testTag("vault_history_${entry.id}")
                                        ) {
                                            Icon(Icons.Rounded.History, contentDescription = "View version history", tint = violet)
                                        }
                                        IconButton(
                                            onClick = {
                                                editingEntry = entry
                                                editorOpen = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", tint = amber)
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteEntry(entry.id) }
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", tint = forge.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Primary Add FAB anchored cleanly above bottom nav padding
        Button(
            onClick = {
                editingEntry = null
                editorOpen = true
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = amber,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
                .height(52.dp)
                .testTag("vault_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add knowledge entry")
            Spacer(Modifier.width(6.dp))
            Text("Log Entry", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (editorOpen) {
        VaultEditorSheet(
            existingEntry = editingEntry,
            isBusy = filterState.isBusy,
            onDismiss = { editorOpen = false },
            onSaveNew = { title, phase, category, status, prompt, content, tags ->
                viewModel.saveNewEntry(title, phase, category, status, prompt, content, tags) {
                    editorOpen = false
                }
            },
            onUpdateExisting = { entry, title, phase, category, status, bump, changeNote, prompt, content, tags ->
                viewModel.updateEntry(entry, title, phase, category, status, bump, changeNote, prompt, content, tags) {
                    editorOpen = false
                }
            }
        )
    }

    historyEntry?.let { entry ->
        VaultHistorySheet(
            entry = entry,
            revisionsState = revisionsState,
            isBusy = filterState.isBusy,
            onDismiss = {
                historyEntry = null
                viewModel.openHistory(null)
            },
            onRestore = { revision ->
                viewModel.restoreRevision(entry, revision) {
                    historyEntry = null
                    viewModel.openHistory(null)
                }
            }
        )
    }
}

@Composable
private fun VaultKpi(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = LocalForgeColors.current.subtleText)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
        }
    }
}

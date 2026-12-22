package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgeEntry
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeRevision
import com.example.data.models.KnowledgeStatus
import com.example.ui.theme.LocalForgeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultEditorSheet(
    existingEntry: KnowledgeEntry?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        promptText: String,
        content: String,
        tagsCsv: String
    ) -> Unit,
    onUpdateExisting: (
        entry: KnowledgeEntry,
        title: String,
        phase: KnowledgePhase,
        category: KnowledgeCategory,
        status: KnowledgeStatus,
        bumpIteration: Boolean,
        changeNote: String,
        promptText: String,
        content: String,
        tagsCsv: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingEntry) { mutableStateOf(existingEntry?.title.orEmpty()) }
    var phase by remember(existingEntry) { mutableStateOf(existingEntry?.parsedPhase() ?: KnowledgePhase.CONCEPT) }
    var category by remember(existingEntry) { mutableStateOf(existingEntry?.parsedCategory() ?: KnowledgeCategory.FRAMEWORK) }
    var status by remember(existingEntry) { mutableStateOf(existingEntry?.parsedStatus() ?: KnowledgeStatus.DRAFT) }
    var promptText by remember(existingEntry) { mutableStateOf(existingEntry?.promptText.orEmpty()) }
    var content by remember(existingEntry) { mutableStateOf(existingEntry?.content.orEmpty()) }
    var tagsCsv by remember(existingEntry) { mutableStateOf(existingEntry?.inspirationTags?.joinToString(", ").orEmpty()) }
    var changeNote by remember(existingEntry) { mutableStateOf("") }
    var bumpIteration by remember(existingEntry) { mutableStateOf(true) }

    val forge = LocalForgeColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingEntry == null) "Log New Knowledge Entry" else "Iterate on v${existingEntry.iterationVersion}",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= KnowledgeEntry.MAX_TITLE_LEN) title = it },
                label = { Text("Entry Title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_editor_title")
            )

            Text("PROGRESSION PHASE", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KnowledgePhase.entries) { p ->
                    FilterChip(
                        selected = phase == p,
                        onClick = { phase = p },
                        label = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KnowledgeCategory.entries) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("LIFECYCLE STATUS", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KnowledgeStatus.entries) { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { status = s },
                        label = { Text(s.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = { if (it.length <= KnowledgeEntry.MAX_PROMPT_LEN) promptText = it },
                label = { Text("Original Prompt / Design Question") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_editor_prompt")
            )

            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= KnowledgeEntry.MAX_CONTENT_LEN) content = it },
                label = { Text("Design Notes, Spec, or Iteration Findings *") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_editor_content")
            )

            OutlinedTextField(
                value = tagsCsv,
                onValueChange = { tagsCsv = it },
                label = { Text("Inspiration Tags (comma-separated: PoE, Diablo, Torchlight)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_editor_tags")
            )

            if (existingEntry != null) {
                OutlinedTextField(
                    value = changeNote,
                    onValueChange = { if (it.length <= KnowledgeRevision.MAX_CHANGE_NOTE_LEN) changeNote = it },
                    label = { Text("What changed in this iteration?") },
                    placeholder = { Text("e.g., Buffed Rare affix floor, tightened Act 2 pacing") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_editor_change_note")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Save Immutable Snapshot", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (bumpIteration) "Archives v${existingEntry.iterationVersion + 1} in Version History" else "Updates live entry at v${existingEntry.iterationVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText
                        )
                    }
                    Switch(checked = bumpIteration, onCheckedChange = { bumpIteration = it })
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = !isBusy && title.isNotBlank() && content.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    onClick = {
                        if (existingEntry == null) {
                            onSaveNew(title, phase, category, status, promptText, content, tagsCsv)
                        } else {
                            onUpdateExisting(existingEntry, title, phase, category, status, bumpIteration, changeNote, promptText, content, tagsCsv)
                        }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("vault_editor_save_button")
                ) {
                    Text(if (existingEntry == null) "Save Entry" else "Save Iteration")
                }
            }
        }
    }
}

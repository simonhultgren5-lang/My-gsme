package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.data.models.KnowledgeSource
import com.example.data.models.VaultDraft
import com.example.ui.theme.LocalForgeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogComposerSheet(
    contextLabel: String,
    defaultPhase: KnowledgePhase,
    defaultCategory: KnowledgeCategory,
    onDismiss: () -> Unit,
    onSaveToVault: (VaultDraft) -> Unit,
    onAskAnalyst: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var promptText by remember { mutableStateOf("") }
    var phase by remember(defaultPhase) { mutableStateOf(defaultPhase) }
    var category by remember(defaultCategory) { mutableStateOf(defaultCategory) }

    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = amber)
                Column {
                    Text("Quick-Log Prompt & Note", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Context: $contextLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = cyan
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= KnowledgeEntry.MAX_TITLE_LEN) title = it },
                label = { Text("Short Title (optional for AI)") },
                placeholder = { Text("e.g., Soft-pity threshold note") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_composer_title")
            )

            OutlinedTextField(
                value = promptText,
                onValueChange = { if (it.length <= KnowledgeEntry.MAX_PROMPT_LEN) promptText = it },
                label = { Text("Prompt, hypothesis, or playtest note *") },
                placeholder = { Text("Capture a mechanic idea to save directly or analyze with Gemini...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_composer_input")
            )

            Text("PHASE", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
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

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = promptText.isNotBlank(),
                    onClick = {
                        val trimmed = promptText.trim()
                        onAskAnalyst(trimmed)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_composer_ask_ai")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Analyst")
                }

                Button(
                    enabled = promptText.isNotBlank(),
                    onClick = {
                        val trimmed = promptText.trim()
                        val resolvedTitle = title.trim().ifBlank { trimmed.take(64) }
                        onSaveToVault(
                            VaultDraft(
                                title = resolvedTitle,
                                phase = phase,
                                category = category,
                                promptText = trimmed,
                                content = trimmed,
                                inspirationTags = listOf(contextLabel, "Quick Log"),
                                sourceType = KnowledgeSource.MANUAL
                            )
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_composer_save_vault")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save to Vault")
                }
            }
        }
    }
}

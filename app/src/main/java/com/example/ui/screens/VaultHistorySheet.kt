package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.models.KnowledgeEntry
import com.example.data.models.KnowledgeRevision
import com.example.ui.components.EmberDivider
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.theme.LocalForgeColors
import com.example.ui.viewmodels.RevisionsUiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHistorySheet(
    entry: KnowledgeEntry,
    revisionsState: RevisionsUiState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRestore: (KnowledgeRevision) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val dateFormat = remember { SimpleDateFormat("MMM d · HH:mm", Locale.US) }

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
                Icon(Icons.Rounded.History, contentDescription = null, tint = violet)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Version History", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${entry.title} · Current v${entry.iterationVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = forge.mutedText,
                        maxLines = 1
                    )
                }
            }

            when (revisionsState) {
                is RevisionsUiState.Idle,
                is RevisionsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = amber)
                    }
                }

                is RevisionsUiState.Error -> {
                    ForgeCard(borderColor = forge.danger) {
                        Text(revisionsState.message, style = MaterialTheme.typography.bodySmall, color = forge.danger)
                    }
                }

                is RevisionsUiState.Success -> {
                    if (revisionsState.revisions.isEmpty()) {
                        ForgeCard {
                            Text(
                                text = "No immutable snapshots recorded yet for this entry. Save a new iteration to begin tracking snapshots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.mutedText
                            )
                        }
                    } else {
                        revisionsState.revisions.forEachIndexed { idx, rev ->
                            val isLatest = idx == 0 && rev.versionNumber == entry.iterationVersion
                            ForgeCard(
                                borderColor = if (isLatest) amber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ForgeTagPill("v${rev.versionNumber}", if (isLatest) amber else violet)
                                        ForgeTagPill(rev.parsedStatus().label, cyan)
                                        if (isLatest) {
                                            ForgeTagPill("CURRENT", forge.success)
                                        }
                                    }
                                    Text(
                                        text = rev.createdAt?.let { dateFormat.format(it.toDate()) } ?: "Just now",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = forge.subtleText
                                    )
                                }
                                if (rev.changeNote.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = violet.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, violet.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "Note: ${rev.changeNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(rev.title, style = MaterialTheme.typography.titleSmall)
                                if (rev.promptText.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Prompt: ${rev.promptText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cyan,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rev.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.mutedText,
                                    maxLines = 5
                                )
                                if (!isLatest) {
                                    Spacer(Modifier.height(8.dp))
                                    EmberDivider()
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { onRestore(rev) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("restore_revision_${rev.versionNumber}")
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restore as v${entry.iterationVersion + 1}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    }
}

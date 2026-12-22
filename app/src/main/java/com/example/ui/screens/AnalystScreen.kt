package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.models.AiMode
import com.example.data.models.BenchmarkAuditOutput
import com.example.data.models.DesignSpecOutput
import com.example.data.models.UniqueItemOutput
import com.example.data.models.VaultDraft
import com.example.ui.components.BulletRow
import com.example.ui.components.EmberDivider
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.ScoreBar
import com.example.ui.theme.LocalForgeColors
import com.example.ui.viewmodels.AiAnalystViewModel
import com.example.ui.viewmodels.AnalystResultState

@Composable
fun AnalystScreen(
    viewModel: AiAnalystViewModel,
    onLogToVault: (VaultDraft) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val isBusy = state.resultState is AnalystResultState.Loading || state.resultState is AnalystResultState.Streaming

    val quickPrompts = when (state.selectedMode) {
        AiMode.CHAT -> listOf(
            "How do I avoid mid-game resistance walls?",
            "Best camera pitch & fog rules for 2.5D combat?"
        )
        AiMode.SPEC -> listOf(
            "Rift altar risk-reward encounter for Lv 50–80",
            "Combo Charge bar that empowers mobility skills"
        )
        AiMode.UNIQUE_ITEM -> listOf(
            "Lightning ember hammer that converts armor into crit",
            "Mythic lantern ring that buffs pet aura & loot speed"
        )
        AiMode.AUDIT -> listOf(
            "No-respec permanent skill branches with seasonal reset",
            "Auto-salvage pet that turns commons into pity shards"
        )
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
            // Oracle Header
            item {
                ForgeCard(borderColor = cyan.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_oracle_1797951504100),
                            contentDescription = "Arcane astrolabe AI analyst emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            ForgeTagPill("AI SYSTEMS ORACLE", cyan)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Design Analyst & Generator",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Critique mechanics, generate structured specs, and log results directly to your Knowledge Vault.",
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.mutedText
                            )
                        }
                    }
                }
            }

            // Mode Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiMode.entries) { mode ->
                        FilterChip(
                            selected = state.selectedMode == mode,
                            onClick = { viewModel.selectMode(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyan.copy(alpha = 0.22f),
                                selectedLabelColor = cyan
                            ),
                            modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Input Box
            item {
                ForgeCard {
                    Text(
                        text = state.selectedMode.shortHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = amber
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.promptInput,
                        onValueChange = viewModel::updatePrompt,
                        placeholder = {
                            Text(
                                text = "Describe a mechanic, balance problem, or item fantasy...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = forge.subtleText
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.messages.isNotEmpty() && state.selectedMode == AiMode.CHAT) {
                            TextButton(
                                onClick = viewModel::clearChat,
                                modifier = Modifier.testTag("ai_clear_chat_button")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        Button(
                            onClick = viewModel::submitPrompt,
                            enabled = !isBusy && state.promptInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cyan,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_submit_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Analyzing...", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Analyze", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("QUICK PROMPTS", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
                    Spacer(Modifier.height(6.dp))
                    quickPrompts.forEach { qp ->
                        OutlinedButton(
                            onClick = { viewModel.applyQuickPrompt(qp) },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = qp,
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.mutedText,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Streaming / Loading / Error states
            when (val res = state.resultState) {
                is AnalystResultState.Loading -> {
                    item {
                        ForgeCard(borderColor = cyan.copy(alpha = 0.4f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = cyan, strokeWidth = 2.5.dp)
                                Text(
                                    text = "Consulting the Arcane Forge...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cyan
                                )
                            }
                        }
                    }
                }

                is AnalystResultState.Streaming -> {
                    item {
                        ForgeCard(borderColor = cyan.copy(alpha = 0.5f)) {
                            ForgeTagPill("STREAMING ANALYSIS", cyan)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = res.partialText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is AnalystResultState.Error -> {
                    item {
                        ForgeCard(
                            borderColor = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    text = res.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = viewModel::submitPrompt,
                                modifier = Modifier.testTag("ai_retry_button")
                            ) {
                                Text("Retry", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                is AnalystResultState.SpecReady -> {
                    item {
                        SpecResultCard(
                            spec = res.spec,
                            onSave = { viewModel.buildVaultDraftFromResult()?.let(onLogToVault) }
                        )
                    }
                }

                is AnalystResultState.ItemReady -> {
                    item {
                        UniqueItemResultCard(
                            item = res.item,
                            onSave = { viewModel.buildVaultDraftFromResult()?.let(onLogToVault) }
                        )
                    }
                }

                is AnalystResultState.AuditReady -> {
                    item {
                        AuditResultCard(
                            audit = res.audit,
                            onSave = { viewModel.buildVaultDraftFromResult()?.let(onLogToVault) }
                        )
                    }
                }

                is AnalystResultState.ChatReady -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.buildVaultDraftFromResult()?.let(onLogToVault) },
                                border = BorderStroke(1.dp, amber.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ai_log_to_vault_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = amber)
                                Spacer(Modifier.width(6.dp))
                                Text("Log Latest Reply to Vault", color = amber, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                AnalystResultState.Idle -> Unit
            }

            // Chat History Feed
            if (state.selectedMode == AiMode.CHAT && state.messages.isNotEmpty()) {
                items(state.messages, key = { it.id }) { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (msg.fromUser) amber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (msg.fromUser) amber.copy(alpha = 0.45f) else violet.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (msg.fromUser) "DESIGNER PROMPT" else "AI ANALYST",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.fromUser) amber else cyan
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecResultCard(spec: DesignSpecOutput, onSave: () -> Unit) {
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val forge = LocalForgeColors.current

    ForgeCard(borderColor = amber.copy(alpha = 0.6f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ForgeTagPill(spec.phase, amber)
            ForgeTagPill(spec.category, cyan)
        }
        Spacer(Modifier.height(8.dp))
        Text(spec.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(spec.summary, style = MaterialTheme.typography.bodyMedium, color = forge.mutedText)
        Spacer(Modifier.height(10.dp))
        Surface(color = MaterialTheme.colorScheme.background, shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("CORE LOOP", style = MaterialTheme.typography.labelSmall, color = cyan)
                Text(spec.coreLoop, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                Text("SCALING FORMULA", style = MaterialTheme.typography.labelSmall, color = violet)
                Text(spec.scalingFormula, style = MaterialTheme.typography.labelMedium, color = violet)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("2.5D FEEDBACK MECHANISMS", style = MaterialTheme.typography.labelSmall, color = cyan)
        spec.feedbackMechanisms.forEach { BulletRow(it, cyan) }
        Spacer(Modifier.height(6.dp))
        Text("FATIGUE RISKS", style = MaterialTheme.typography.labelSmall, color = forge.danger)
        spec.fatigueRisks.forEach { BulletRow(it, forge.danger) }
        Spacer(Modifier.height(6.dp))
        Text("BALANCE TARGETS", style = MaterialTheme.typography.labelSmall, color = forge.success)
        spec.balanceTargets.forEach { BulletRow(it, forge.success) }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = amber, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_log_spec_button")
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Log Spec to Knowledge Vault", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun UniqueItemResultCard(item: UniqueItemOutput, onSave: () -> Unit) {
    val forge = LocalForgeColors.current
    val accent = if (item.rarity == "MYTHIC") forge.rarityMythic else forge.rarityUnique

    ForgeCard(borderColor = accent.copy(alpha = 0.7f)) {
        ForgeTagPill("${item.rarity} ${item.slot.uppercase()}", accent)
        Spacer(Modifier.height(8.dp))
        Text(item.itemName, style = MaterialTheme.typography.headlineSmall, color = accent)
        Spacer(Modifier.height(4.dp))
        Text(item.buildIdentity, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        EmberDivider()
        Spacer(Modifier.height(8.dp))
        Text("SIGNATURE AFFIXES", style = MaterialTheme.typography.labelSmall, color = accent)
        item.keyAffixes.forEach { BulletRow(it, accent) }
        Spacer(Modifier.height(6.dp))
        Text("Build Tension: ${item.downsideOrTension}", style = MaterialTheme.typography.bodySmall, color = forge.warning)
        Spacer(Modifier.height(4.dp))
        Text("Drop Source: ${item.dropSource}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(4.dp))
        Text("Chase Rationale: ${item.chaseRationale}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MaterialTheme.colorScheme.background),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_log_item_button")
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Log Unique Item to Vault", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun AuditResultCard(audit: BenchmarkAuditOutput, onSave: () -> Unit) {
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val forge = LocalForgeColors.current

    ForgeCard(borderColor = violet.copy(alpha = 0.6f)) {
        ForgeTagPill("BENCHMARK AUDIT", violet)
        Spacer(Modifier.height(6.dp))
        Text(audit.conceptTitle, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        ScoreBar("PoE", audit.poeAlignmentScore, barColor = violet)
        Spacer(Modifier.height(6.dp))
        ScoreBar("Diablo", audit.diabloAlignmentScore, barColor = amber)
        Spacer(Modifier.height(6.dp))
        ScoreBar("Torchlight", audit.torchlightAlignmentScore, barColor = cyan)
        Spacer(Modifier.height(10.dp))
        Text(audit.verdict, style = MaterialTheme.typography.bodyMedium, color = forge.mutedText)
        Spacer(Modifier.height(8.dp))
        Text("STRENGTHS", style = MaterialTheme.typography.labelSmall, color = forge.success)
        audit.strengths.forEach { BulletRow(it, forge.success) }
        Spacer(Modifier.height(6.dp))
        Text("BLIND SPOTS", style = MaterialTheme.typography.labelSmall, color = forge.danger)
        audit.blindSpots.forEach { BulletRow(it, forge.danger) }
        Spacer(Modifier.height(6.dp))
        Text("NEXT ITERATIONS", style = MaterialTheme.typography.labelSmall, color = amber)
        audit.recommendedIterations.forEach { BulletRow(it, amber) }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = violet, contentColor = MaterialTheme.colorScheme.background),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_log_audit_button")
        ) {
            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Log Audit to Knowledge Vault", style = MaterialTheme.typography.labelLarge)
        }
    }
}

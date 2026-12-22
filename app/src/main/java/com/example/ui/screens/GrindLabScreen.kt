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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ForgeSoundSynth
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.LootItem
import com.example.data.models.RarityTier
import com.example.data.models.VaultDraft
import com.example.data.repository.ArpgCodexRepository
import com.example.ui.components.BulletRow
import com.example.ui.components.EmberDivider
import com.example.ui.components.FatigueGauge
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.GrindCurveChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.rarityColorFor
import com.example.ui.theme.LocalForgeColors
import com.example.ui.viewmodels.GrindLabViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun GrindLabScreen(
    viewModel: GrindLabViewModel,
    contentPadding: PaddingValues,
    onLogToVault: (VaultDraft) -> Unit = {},
    onPlayArena: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var soundEnabled by remember { mutableStateOf(true) }
    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Loot Header Art
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_loot_pillars_1797951504692),
                        contentDescription = "Treasure chest erupting with rarity light beams",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                    0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                    1f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                            .fillMaxWidth(0.75f)
                    ) {
                        ForgeTagPill("GRIND & REWARD BALANCE LAB", amber)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tune Drop Curves & Test Fatigue",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onPlayArena,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amber,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grind_launch_arena_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Play 2.5D Arena (Lv ${state.playerLevel} · +${state.magicFindPercent.roundToInt()}% MF)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Grind Balance Simulator
            item {
                SectionHeader(
                    title = "Drop-Rate & Pity Simulator",
                    subtitle = "Balance pure RNG thrill against dry-streak burnout risk.",
                    icon = Icons.Rounded.Tune,
                    accentColor = cyan
                )
            }

            item {
                ForgeCard(borderColor = cyan.copy(alpha = 0.4f)) {
                    FatigueGauge(
                        score = state.simResult.fatigueRiskScore,
                        label = state.simResult.flowStateLabel
                    )
                    Spacer(Modifier.height(14.dp))
                    GrindCurveChart(points = state.simResult.curvePoints)
                    Spacer(Modifier.height(12.dp))

                    // KPI strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricMiniBox(
                            label = "AVG RUNS",
                            value = String.format("%.1f", state.simResult.expectedRunsWithPity),
                            sub = "Pure: ${String.format("%.1f", state.simResult.expectedRunsPure)}",
                            color = cyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricMiniBox(
                            label = "TIME / DROP",
                            value = "${String.format("%.1f", state.simResult.expectedHoursWithPity)}h",
                            sub = "${state.params.avgRunMinutes.roundToInt()}m run",
                            color = amber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricMiniBox(
                            label = "PER SESSION",
                            value = String.format("%.1f", state.simResult.rewardsPerSession),
                            sub = "${state.params.sessionMinutes.roundToInt()}m play",
                            color = violet,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Tuning Tip: ${state.simResult.recommendation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    EmberDivider()
                    Spacer(Modifier.height(10.dp))

                    LabeledSlider(
                        label = "Base Drop Rate",
                        valueText = "${state.params.baseDropRatePercent.roundToInt()}%",
                        value = state.params.baseDropRatePercent,
                        range = 1f..40f,
                        onValueChange = viewModel::updateDropRate,
                        accent = amber,
                        tag = "slider_drop_rate"
                    )
                    LabeledSlider(
                        label = "Soft-Pity Cap",
                        valueText = if (state.params.pityThresholdRuns == 0) "Off" else "${state.params.pityThresholdRuns} runs",
                        value = state.params.pityThresholdRuns.toFloat(),
                        range = 0f..50f,
                        onValueChange = { viewModel.updatePityThreshold(it.roundToInt()) },
                        accent = cyan,
                        tag = "slider_pity_cap"
                    )
                    LabeledSlider(
                        label = "Avg Run Length",
                        valueText = "${state.params.avgRunMinutes.roundToInt()} min",
                        value = state.params.avgRunMinutes,
                        range = 2f..20f,
                        onValueChange = viewModel::updateRunDuration,
                        accent = violet,
                        tag = "slider_run_length"
                    )
                    LabeledSlider(
                        label = "Target Upgrade Gain",
                        valueText = "+${state.params.targetPowerGainPercent.roundToInt()}%",
                        value = state.params.targetPowerGainPercent,
                        range = 5f..60f,
                        onValueChange = viewModel::updatePowerGain,
                        accent = forge.success,
                        tag = "slider_power_gain"
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val p = state.params
                            val s = state.simResult
                            val body = buildString {
                                appendLine("Flow State: ${s.flowStateLabel} (Fatigue Risk: ${s.fatigueRiskScore}/100)")
                                appendLine("Base Drop Rate: ${p.baseDropRatePercent.roundToInt()}%")
                                appendLine("Soft-Pity Cap: ${if (p.pityThresholdRuns == 0) "Off" else "${p.pityThresholdRuns} runs"}")
                                appendLine("Avg Run Length: ${p.avgRunMinutes.roundToInt()} min")
                                appendLine("Target Upgrade Gain: +${p.targetPowerGainPercent.roundToInt()}%")
                                appendLine()
                                appendLine("Outcomes:")
                                appendLine("• Expected Runs (with Pity): ${String.format("%.1f", s.expectedRunsWithPity)} (Pure RNG: ${String.format("%.1f", s.expectedRunsPure)})")
                                appendLine("• Expected Hours / Drop: ${String.format("%.1f", s.expectedHoursWithPity)}h")
                                appendLine("• Rewards / ${p.sessionMinutes.roundToInt()}m Session: ${String.format("%.1f", s.rewardsPerSession)}")
                                appendLine()
                                appendLine("Tuning Tip: ${s.recommendation}")
                            }.trim()
                            onLogToVault(
                                VaultDraft(
                                    title = "Grind Sim: ${p.baseDropRatePercent.roundToInt()}% Drop · ${if (p.pityThresholdRuns == 0) "No Pity" else "Pity ${p.pityThresholdRuns}"}",
                                    phase = KnowledgePhase.ENDGAME,
                                    category = KnowledgeCategory.GRIND,
                                    promptText = "Grind simulator configuration snapshot",
                                    content = body,
                                    inspirationTags = listOf("Grind Sim", s.flowStateLabel, "Pity"),
                                    sourceType = KnowledgeSource.MANUAL
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("log_sim_config_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Sim Config to Vault")
                    }
                }
            }

            // Loot Chest Roller
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SectionHeader(
                        title = "Weighted Loot Chest Roller",
                        subtitle = "Smart-loot weighting, magic find & audio cues.",
                        icon = Icons.Rounded.Casino,
                        accentColor = amber,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { soundEnabled = !soundEnabled },
                        modifier = Modifier.testTag("chest_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Mute loot audio" else "Enable loot audio",
                            tint = if (soundEnabled) amber else forge.subtleText
                        )
                    }
                }
            }

            item {
                ForgeCard(borderColor = amber.copy(alpha = 0.45f)) {
                    LabeledSlider(
                        label = "Player Level (Affix Tier)",
                        valueText = "Lv ${state.playerLevel} · ${ArpgCodexRepository.activeAffixTierForLevel(state.playerLevel).tierCode}",
                        value = state.playerLevel.toFloat(),
                        range = 1f..100f,
                        onValueChange = { viewModel.updatePlayerLevel(it.roundToInt()) },
                        accent = cyan,
                        tag = "slider_player_level"
                    )
                    LabeledSlider(
                        label = "Magic Find Bonus",
                        valueText = "+${state.magicFindPercent.roundToInt()}%",
                        value = state.magicFindPercent,
                        range = 0f..200f,
                        onValueChange = viewModel::updateMagicFind,
                        accent = amber,
                        tag = "slider_magic_find"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("70/30 Smart-Loot Bias", style = MaterialTheme.typography.titleSmall)
                            Text("Weights affixes toward active class.", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                        }
                        Switch(
                            checked = state.smartLootEnabled,
                            onCheckedChange = viewModel::toggleSmartLoot,
                            modifier = Modifier.testTag("switch_smart_loot")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rolls: ${state.totalRolls}  ·  Pity Stacks: ${state.pityStacks}",
                            style = MaterialTheme.typography.labelMedium,
                            color = cyan
                        )
                        if (state.totalRolls > 0) {
                            TextButton(
                                onClick = viewModel::clearRollHistory,
                                modifier = Modifier.testTag("clear_rolls_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                                Text("Reset", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.rollEncounter()
                            val rolled = viewModel.uiState.value.latestDrop
                            if (soundEnabled && rolled != null) {
                                scope.launch {
                                    ForgeSoundSynth.playLootCue(rolled.rarity)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = amber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("roll_chest_button")
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Boss Loot Chest", style = MaterialTheme.typography.labelLarge)
                    }

                    state.latestDrop?.let { drop ->
                        Spacer(Modifier.height(14.dp))
                        LootItemCard(
                            item = drop,
                            onSaveToVault = {
                                val phase = when {
                                    drop.itemLevel >= 65 -> KnowledgePhase.ENDGAME
                                    drop.itemLevel >= 25 -> KnowledgePhase.MID
                                    else -> KnowledgePhase.EARLY
                                }
                                val body = buildString {
                                    appendLine("${drop.rarity.label} ${drop.slot} (iLvl ${drop.itemLevel})")
                                    appendLine("Chase Score: ${drop.chaseScore}/100")
                                    appendLine("Base Stat: ${drop.baseStat}")
                                    if (drop.affixes.isNotEmpty()) {
                                        appendLine()
                                        appendLine("Rolled Affixes:")
                                        drop.affixes.forEach { a ->
                                            appendLine("• [${if (a.isPrefix) "P" else "S"} · ${a.tierLabel}] ${a.statText}")
                                        }
                                    }
                                    appendLine()
                                    appendLine("Design Note: ${drop.designNote}")
                                }.trim()
                                onLogToVault(
                                    VaultDraft(
                                        title = "${drop.name} (${drop.rarity.label})",
                                        phase = phase,
                                        category = KnowledgeCategory.LOOT,
                                        promptText = "Rolled chest drop at Lv ${state.playerLevel} (+${state.magicFindPercent.roundToInt()}% MF)",
                                        content = body,
                                        inspirationTags = listOf("Rolled Loot", drop.rarity.label, drop.slot),
                                        sourceType = KnowledgeSource.MANUAL
                                    )
                                )
                            }
                        )
                    }

                    if (state.recentDrops.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        Text("RECENT DROPS", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
                        Spacer(Modifier.height(6.dp))
                        state.recentDrops.drop(1).forEach { past ->
                            val c = rarityColorFor(past.rarity)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = past.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${past.slot} · Score ${past.chaseScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = forge.subtleText
                                )
                            }
                        }
                    }
                }
            }

            // Micro / Meso / Macro Loop Matrix
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Feedback Loop Architecture",
                    subtitle = "How Micro, Meso & Macro loops stack to prevent grind fatigue.",
                    icon = Icons.Rounded.Loop,
                    accentColor = violet
                )
            }

            items(ArpgCodexRepository.feedbackLoops, key = { it.tierName }) { loop ->
                ForgeCard(borderColor = violet.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(loop.tierName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        ForgeTagPill(loop.timescale, violet)
                    }
                    Spacer(Modifier.height(8.dp))
                    LoopStepRow("Trigger", loop.trigger, amber)
                    LoopStepRow("Action", loop.action, cyan)
                    LoopStepRow("Reward", loop.reward, forge.success)
                    LoopStepRow("Escalate", loop.escalation, violet)
                    Spacer(Modifier.height(8.dp))
                    EmberDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("JUICE CHECKLIST", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
                    loop.juiceChecklist.forEach { BulletRow(it, amber) }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniBox(
    label: String,
    value: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = LocalForgeColors.current.subtleText)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = LocalForgeColors.current.mutedText)
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: Color,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun LootItemCard(
    item: LootItem,
    onSaveToVault: (() -> Unit)? = null
) {
    val c = rarityColorFor(item.rarity)
    val forge = LocalForgeColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = c.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, c.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ForgeTagPill("${item.rarity.label.uppercase()} ${item.slot.uppercase()}", c)
                Text(
                    text = "Chase ${item.chaseScore}/100",
                    style = MaterialTheme.typography.labelMedium,
                    color = c
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineSmall,
                color = c
            )
            Text(
                text = "iLvl ${item.itemLevel}  ·  ${item.baseStat}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.affixes.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                item.affixes.forEach { affix ->
                    Text(
                        text = "• [${if (affix.isPrefix) "P" else "S"} · ${affix.tierLabel}] ${affix.statText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.designNote,
                style = MaterialTheme.typography.bodySmall,
                color = forge.mutedText
            )
            if (onSaveToVault != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSaveToVault,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("log_rolled_item_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Rolled Item to Vault")
                }
            }
        }
    }
}

@Composable
private fun LoopStepRow(step: String, detail: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = step.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.width(64.dp)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = LocalForgeColors.current.mutedText,
            modifier = Modifier.weight(1f)
        )
    }
}

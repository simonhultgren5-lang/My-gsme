package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.models.GameBenchmark
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.ProgressionStage
import com.example.data.models.VaultDraft
import com.example.data.repository.ArpgCodexRepository
import com.example.ui.components.BulletRow
import com.example.ui.components.EmberDivider
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.ProgressionChart
import com.example.ui.components.ScoreBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalForgeColors

@Composable
fun CodexScreen(
    contentPadding: PaddingValues,
    onLogToVault: (VaultDraft) -> Unit = {},
    onPlayArena: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedStage by remember { mutableStateOf(ProgressionStage.EARLY) }
    var expandedBenchmark by remember { mutableStateOf<String?>(ArpgCodexRepository.benchmarks.first().system) }

    val phaseInfo = remember(selectedStage) {
        ArpgCodexRepository.progressionPhases.first { it.stage == selectedStage }
    }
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
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_arcane_forge_hero_1797951489822),
                        contentDescription = "Torchlight-inspired isometric arcane forge",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                    0.58f to MaterialTheme.colorScheme.background.copy(alpha = 0.62f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.78f)
                    ) {
                        ForgeTagPill("2.5D ARPG RESEARCH CODEX", cyan)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Emberforge Framework",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Distilled systems analysis from Path of Exile, Diablo, and Torchlight for unforgettable Early → Endgame loops.",
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText
                        )
                    }
                }
            }

            // Dedicated Play 2.5D Arena Launch Card
            item {
                ForgeCard(borderColor = amber.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ForgeTagPill("PLAYABLE DEMO", amber)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Emberforge 2.5D Arena",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fight 3 waves + Forge Warden boss with real loot beams & level-up boons.",
                                style = MaterialTheme.typography.bodySmall,
                                color = forge.mutedText
                            )
                        }
                        Button(
                            onClick = onPlayArena,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = amber,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("launch_arena_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Play", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Progression Phases Header + Selector
            item {
                SectionHeader(
                    title = "Progression Phases & Scaling",
                    subtitle = "Pacing cadence, difficulty curves, and psychological motivators.",
                    icon = Icons.Rounded.Timeline,
                    accentColor = amber
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProgressionStage.entries.forEach { stage ->
                        FilterChip(
                            selected = selectedStage == stage,
                            onClick = { selectedStage = stage },
                            label = {
                                Text(
                                    text = "${stage.label} · ${stage.levelRange}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = amber.copy(alpha = 0.22f),
                                selectedLabelColor = amber
                            ),
                            modifier = Modifier.testTag("codex_stage_${stage.name.lowercase()}")
                        )
                    }
                }
            }

            // Progression Chart & Selected Phase Detail
            item {
                ForgeCard(borderColor = amber.copy(alpha = 0.45f)) {
                    ProgressionChart(
                        points = ArpgCodexRepository.scalingCurve,
                        selectedStage = selectedStage
                    )
                    Spacer(Modifier.height(14.dp))
                    EmberDivider()
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = phaseInfo.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = phaseInfo.durationTarget,
                                style = MaterialTheme.typography.labelSmall,
                                color = cyan
                            )
                        }
                        ForgeTagPill(phaseInfo.stage.levelRange, amber)
                    }

                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = phaseInfo.pacingFormula,
                            style = MaterialTheme.typography.labelMedium,
                            color = violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = phaseInfo.difficultySummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = forge.mutedText
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("PRIMARY MOTIVATORS", style = MaterialTheme.typography.labelSmall, color = amber)
                    phaseInfo.primaryMotivators.forEach { BulletRow(it, amber) }

                    Spacer(Modifier.height(8.dp))
                    Text("DESIGN PILLARS", style = MaterialTheme.typography.labelSmall, color = cyan)
                    phaseInfo.designPillars.forEach { BulletRow(it, cyan) }

                    Spacer(Modifier.height(8.dp))
                    Text("COMMON PITFALLS", style = MaterialTheme.typography.labelSmall, color = forge.danger)
                    phaseInfo.commonPitfalls.forEach { BulletRow(it, forge.danger) }

                    Spacer(Modifier.height(10.dp))
                    EmberDivider()
                    Spacer(Modifier.height(10.dp))
                    Text("BENCHMARK REFERENCES", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
                    Spacer(Modifier.height(4.dp))
                    Text("PoE: ${phaseInfo.poeExample}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                    Spacer(Modifier.height(3.dp))
                    Text("Diablo: ${phaseInfo.diabloExample}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                    Spacer(Modifier.height(3.dp))
                    Text("Torchlight: ${phaseInfo.torchlightExample}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val vaultPhase = when (phaseInfo.stage) {
                                ProgressionStage.EARLY -> KnowledgePhase.EARLY
                                ProgressionStage.MID -> KnowledgePhase.MID
                                ProgressionStage.ENDGAME -> KnowledgePhase.ENDGAME
                            }
                            val body = buildString {
                                appendLine("Duration Target: ${phaseInfo.durationTarget}")
                                appendLine("Pacing Formula: ${phaseInfo.pacingFormula}")
                                appendLine()
                                appendLine(phaseInfo.difficultySummary)
                                appendLine()
                                appendLine("Primary Motivators:")
                                phaseInfo.primaryMotivators.forEach { appendLine("• $it") }
                                appendLine()
                                appendLine("Design Pillars:")
                                phaseInfo.designPillars.forEach { appendLine("• $it") }
                                appendLine()
                                appendLine("Pitfalls to Avoid:")
                                phaseInfo.commonPitfalls.forEach { appendLine("• $it") }
                                appendLine()
                                appendLine("PoE: ${phaseInfo.poeExample}")
                                appendLine("Diablo: ${phaseInfo.diabloExample}")
                                appendLine("Torchlight: ${phaseInfo.torchlightExample}")
                            }.trim()
                            onLogToVault(
                                VaultDraft(
                                    title = "${phaseInfo.stage.label} Phase: ${phaseInfo.title}",
                                    phase = vaultPhase,
                                    category = KnowledgeCategory.FRAMEWORK,
                                    promptText = "Codex snapshot for ${phaseInfo.stage.label} (${phaseInfo.stage.levelRange})",
                                    content = body,
                                    inspirationTags = listOf("Codex", phaseInfo.stage.label, "PoE", "Diablo", "Torchlight"),
                                    sourceType = KnowledgeSource.MANUAL
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("codex_log_phase_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Log ${phaseInfo.stage.label} Phase to Vault")
                    }
                }
            }

            // Benchmark Matrix
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Genre Benchmark Matrix",
                    subtitle = "Tap any pillar to compare PoE, Diablo, and Torchlight trade-offs.",
                    icon = Icons.Rounded.BarChart,
                    accentColor = cyan
                )
            }

            items(ArpgCodexRepository.benchmarks, key = { it.system }) { bench ->
                BenchmarkExpandableCard(
                    benchmark = bench,
                    expanded = expandedBenchmark == bench.system,
                    onToggle = {
                        expandedBenchmark = if (expandedBenchmark == bench.system) null else bench.system
                    }
                )
            }

            // 2.5D Framework Blueprint
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "2.5D Design Framework",
                    subtitle = "Cohesive recommendations tailored to isometric action RPGs.",
                    icon = Icons.Rounded.Architecture,
                    accentColor = violet
                )
            }

            items(ArpgCodexRepository.frameworkGuidelines, key = { it.id }) { guide ->
                ForgeCard(borderColor = violet.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ForgeTagPill(guide.pillar.uppercase(), violet)
                        Text(
                            text = guide.targetMetric,
                            style = MaterialTheme.typography.labelSmall,
                            color = cyan
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = guide.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = forge.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun BenchmarkExpandableCard(
    benchmark: GameBenchmark,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary

    ForgeCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onToggle() }
            .testTag("benchmark_${benchmark.system.lowercase().replace(" ", "_")}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = benchmark.system,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = forge.mutedText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        ScoreBar("PoE", benchmark.poeScore, barColor = violet)
        Spacer(Modifier.height(6.dp))
        ScoreBar("Diablo", benchmark.diabloScore, barColor = amber)
        Spacer(Modifier.height(6.dp))
        ScoreBar("Torchlight", benchmark.torchlightScore, barColor = cyan)

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                EmberDivider()
                Spacer(Modifier.height(10.dp))
                Text("Path of Exile: ${benchmark.poeNote}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                Spacer(Modifier.height(4.dp))
                Text("Diablo: ${benchmark.diabloNote}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                Spacer(Modifier.height(4.dp))
                Text("Torchlight: ${benchmark.torchlightNote}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = cyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Framework Takeaway: ${benchmark.takeaway}",
                        style = MaterialTheme.typography.labelMedium,
                        color = cyan,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

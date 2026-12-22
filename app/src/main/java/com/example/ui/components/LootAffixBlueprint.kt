package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.models.ArchetypeUnique
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.VaultDraft
import com.example.data.repository.ArpgCodexRepository
import com.example.ui.theme.LocalForgeColors
import kotlin.math.roundToInt

@Composable
fun AffixScalingExplorerCard(
    onLogToVault: ((VaultDraft) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var levelFloat by remember { mutableFloatStateOf(52f) }
    val level = levelFloat.roundToInt().coerceIn(1, 100)
    val band = remember(level) { ArpgCodexRepository.activeAffixTierForLevel(level) }
    val forge = LocalForgeColors.current
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary

    val scaledLife = (32f * band.rollMultiplier).roundToInt()
    val scaledDmgPct = (9f * band.rollMultiplier).roundToInt()
    val scaledCritPct = (4.5f * band.rollMultiplier).roundToInt()
    val scaledSpeedPct = (4f * band.rollMultiplier).roundToInt()

    ForgeCard(
        modifier = modifier,
        borderColor = cyan.copy(alpha = 0.45f)
    ) {
        SectionHeader(
            title = "Level-to-Affix Scaling Explorer",
            subtitle = "Drag player level to inspect tier unlocks & affix budgets.",
            icon = Icons.Rounded.TrendingUp,
            accentColor = cyan
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Player Level $level",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ForgeTagPill(
                text = "${band.tierCode} · ${band.label.uppercase()}",
                color = if (level >= 85) violet else if (level >= 40) amber else cyan
            )
        }

        Slider(
            value = levelFloat,
            onValueChange = { levelFloat = it },
            valueRange = 1f..100f,
            colors = SliderDefaults.colors(thumbColor = cyan, activeTrackColor = cyan),
            modifier = Modifier.testTag("affix_level_slider")
        )

        // Visual Tier Ladder Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ArpgCodexRepository.affixTierBands.forEach { t ->
                val active = t.tierCode == band.tierCode
                val color = when {
                    t.minLevel >= 95 -> violet
                    t.minLevel >= 65 -> amber
                    t.minLevel >= 40 -> cyan
                    else -> forge.mutedText
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) color.copy(alpha = 0.28f) else MaterialTheme.colorScheme.background)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t.tierCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) color else forge.subtleText
                    )
                }
            }
        }

        // Formula & Budget Box
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Roll(L) = BaseAffix × ${String.format("%.2f", band.rollMultiplier)}x (${band.tierCode})  |  Lv ${band.minLevel}–${band.maxLevel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = violet
                )
                Text(
                    text = "Max Rare Budget: ${band.maxPrefixes} Prefixes · ${band.maxSuffixes} Suffixes",
                    style = MaterialTheme.typography.labelSmall,
                    color = amber
                )
                Text(
                    text = band.craftingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = forge.mutedText
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("SAMPLE SCALED AFFIX ROLLS", style = MaterialTheme.typography.labelSmall, color = forge.subtleText)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScaledRollPill("PREFIX", "+$scaledLife Life", cyan, Modifier.weight(1f))
            ScaledRollPill("PREFIX", "+$scaledDmgPct% Elem", amber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScaledRollPill("SUFFIX", "+$scaledCritPct% Crit", violet, Modifier.weight(1f))
            ScaledRollPill("SUFFIX", "+$scaledSpeedPct% Speed", forge.success, Modifier.weight(1f))
        }
        if (onLogToVault != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    val phase = when {
                        level >= 65 -> KnowledgePhase.ENDGAME
                        level >= 25 -> KnowledgePhase.MID
                        else -> KnowledgePhase.EARLY
                    }
                    val body = buildString {
                        appendLine("Player Level: $level (${band.tierCode} · ${band.label})")
                        appendLine("Band Range: Lv ${band.minLevel}–${band.maxLevel}")
                        appendLine("Roll Multiplier: ${String.format("%.2f", band.rollMultiplier)}x")
                        appendLine("Max Rare Budget: ${band.maxPrefixes} Prefixes · ${band.maxSuffixes} Suffixes")
                        appendLine()
                        appendLine("Sample Scaled Rolls:")
                        appendLine("• Prefix: +$scaledLife Life")
                        appendLine("• Prefix: +$scaledDmgPct% Elemental Damage")
                        appendLine("• Suffix: +$scaledCritPct% Crit Chance")
                        appendLine("• Suffix: +$scaledSpeedPct% Attack/Cast Speed")
                        appendLine()
                        appendLine("Crafting Note: ${band.craftingNote}")
                    }.trim()
                    onLogToVault(
                        VaultDraft(
                            title = "Affix Scaling Lv $level (${band.tierCode})",
                            phase = phase,
                            category = KnowledgeCategory.LOOT,
                            promptText = "Level-to-affix scaling snapshot at player level $level",
                            content = body,
                            inspirationTags = listOf("Affix Scaling", band.tierCode, "Loot"),
                            sourceType = KnowledgeSource.MANUAL
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_affix_scaling_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Lv $level Scaling to Vault")
            }
        }
    }
}

@Composable
private fun ScaledRollPill(
    bucket: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(bucket, style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun ArchetypeUniquesSection(
    onLogToVault: ((VaultDraft) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expandedId by remember { mutableStateOf<String?>(ArpgCodexRepository.archetypeUniques.first().id) }
    val violet = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = "Archetype-Bending Uniques",
            subtitle = "How keystone item rules transform builds with fair trade-offs.",
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = violet
        )
        ArpgCodexRepository.archetypeUniques.forEach { unique ->
            ArchetypeUniqueCard(
                item = unique,
                expanded = expandedId == unique.id,
                onToggle = { expandedId = if (expandedId == unique.id) null else unique.id },
                onLogToVault = onLogToVault
            )
        }
    }
}

@Composable
private fun ArchetypeUniqueCard(
    item: ArchetypeUnique,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLogToVault: ((VaultDraft) -> Unit)?
) {
    val accent = rarityColorFor(item.rarity)
    val forge = LocalForgeColors.current
    val cyan = MaterialTheme.colorScheme.secondary

    ForgeCard(
        borderColor = accent.copy(alpha = if (expanded) 0.7f else 0.38f),
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onToggle() }
            .testTag("unique_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ForgeTagPill("${item.rarity.label.uppercase()} · ${item.slot.uppercase()}", accent)
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse unique" else "Expand unique",
                tint = forge.mutedText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(item.name, style = MaterialTheme.typography.headlineSmall, color = accent)
        Spacer(Modifier.height(6.dp))

        // Before -> After Archetype Shift
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.baseArchetype,
                style = MaterialTheme.typography.bodySmall,
                color = forge.mutedText,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "transforms into",
                tint = cyan,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = item.mutatedArchetype,
                style = MaterialTheme.typography.bodySmall,
                color = cyan,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                EmberDivider()
                Spacer(Modifier.height(8.dp))
                Text("KEYSTONE RULE SHIFT", style = MaterialTheme.typography.labelSmall, color = accent)
                Spacer(Modifier.height(2.dp))
                Text(item.keystoneRule, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text("BUILD TENSION / DOWNSIDE", style = MaterialTheme.typography.labelSmall, color = forge.danger)
                Spacer(Modifier.height(2.dp))
                Text(item.downsideTension, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.synergyTags.forEach { tag -> ForgeTagPill(tag, cyan) }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Drop Source: ${item.dropSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = forge.gold
                )
                if (onLogToVault != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val body = buildString {
                                appendLine("${item.rarity.label} ${item.slot}")
                                appendLine("Shift: ${item.baseArchetype} -> ${item.mutatedArchetype}")
                                appendLine()
                                appendLine("Keystone Rule: ${item.keystoneRule}")
                                appendLine("Tension / Downside: ${item.downsideTension}")
                                appendLine("Drop Source: ${item.dropSource}")
                                appendLine("Synergies: ${item.synergyTags.joinToString(", ")}")
                            }.trim()
                            onLogToVault(
                                VaultDraft(
                                    title = "Unique Blueprint: ${item.name}",
                                    phase = KnowledgePhase.ENDGAME,
                                    category = KnowledgeCategory.LOOT,
                                    promptText = "Archetype-bending unique item blueprint (${item.slot})",
                                    content = body,
                                    inspirationTags = (item.synergyTags + listOf("Unique", "Blueprint")).distinct().take(8),
                                    sourceType = KnowledgeSource.MANUAL
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("log_unique_${item.id}")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Log Unique Blueprint to Vault")
                    }
                }
            }
        }
    }
}

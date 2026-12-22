package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.models.MechanicCategory
import com.example.data.models.RarityTier
import com.example.data.models.VaultDraft
import com.example.data.repository.ArpgCodexRepository
import com.example.ui.components.AffixScalingExplorerCard
import com.example.ui.components.ArchetypeUniquesSection
import com.example.ui.components.BulletRow
import com.example.ui.components.EmberDivider
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.JuiceTesterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkillTreeExplorerCard
import com.example.ui.components.rarityColorFor
import com.example.ui.theme.LocalForgeColors

@Composable
fun SystemsScreen(
    contentPadding: PaddingValues,
    onLogToVault: (VaultDraft) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<MechanicCategory?>(null) }
    val filteredGuides = remember(selectedCategory) {
        if (selectedCategory == null) ArpgCodexRepository.mechanicGuides
        else ArpgCodexRepository.mechanicGuides.filter { it.category == selectedCategory }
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
            item {
                SectionHeader(
                    title = "Core Gameplay Systems",
                    subtitle = "Combat feel, skill trees, loot budgets, customization & pathways.",
                    icon = Icons.Rounded.Category,
                    accentColor = cyan
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All Systems", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = amber.copy(alpha = 0.22f),
                                selectedLabelColor = amber
                            ),
                            modifier = Modifier.testTag("sys_filter_all")
                        )
                    }
                    items(MechanicCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cyan.copy(alpha = 0.22f),
                                selectedLabelColor = cyan
                            ),
                            modifier = Modifier.testTag("sys_filter_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Interactive Skill Tree Explorer (shown when All or Skill Trees)
            if (selectedCategory == null || selectedCategory == MechanicCategory.SKILL_TREES) {
                item {
                    SkillTreeExplorerCard()
                }
            }

            // Playable Feedback & Juice Lab (shown when All or Combat/Loot)
            if (selectedCategory == null || selectedCategory == MechanicCategory.COMBAT || selectedCategory == MechanicCategory.LOOT) {
                item {
                    JuiceTesterCard()
                }
            }

            // Interactive Level-to-Affix Scaling & Archetype-Bending Uniques
            if (selectedCategory == null || selectedCategory == MechanicCategory.LOOT) {
                item {
                    AffixScalingExplorerCard(onLogToVault = onLogToVault)
                }
                item {
                    ArchetypeUniquesSection(onLogToVault = onLogToVault)
                }
            }

            // Mechanic Deep-Dive Cards
            items(filteredGuides, key = { it.id }) { guide ->
                ForgeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ForgeTagPill(guide.category.label.uppercase(), amber)
                        Text(
                            text = guide.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = forge.subtleText
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    guide.coreMechanics.forEach { BulletRow(it, cyan) }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = guide.balanceFormula,
                            style = MaterialTheme.typography.labelMedium,
                            color = violet,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    EmberDivider()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Why it retains: ${guide.retentionWhy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = forge.mutedText
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Recommendation: ${guide.referenceCompare}",
                        style = MaterialTheme.typography.labelSmall,
                        color = amber
                    )
                }
            }

            // Loot Rarity Ladder
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Loot Rarity Tier Ladder",
                    subtitle = "Contrast ratios, affix budgets & audio/visual signifiers.",
                    icon = Icons.Rounded.Diamond,
                    accentColor = violet
                )
            }

            item {
                ForgeCard {
                    RarityTier.entries.forEachIndexed { idx, tier ->
                        val c = rarityColorFor(tier)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ForgeTagPill(tier.label.uppercase(), c)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tier.dropWeight}% base weight · ${tier.affixCount} affixes · ${tier.hitStopMs}ms stop",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tier.feedbackCue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.mutedText
                                )
                            }
                        }
                        if (idx < RarityTier.entries.lastIndex) {
                            EmberDivider()
                        }
                    }
                }
            }

            // Summary callout
            item {
                ForgeCard(borderColor = cyan.copy(alpha = 0.4f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = cyan
                        )
                        Text(
                            text = "Test these drop weights quantitatively inside Grind Lab, or ask the AI Analyst to architect custom uniques.",
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText
                        )
                    }
                }
            }
        }
    }
}

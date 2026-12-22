package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.models.SkillArchetype
import com.example.data.repository.ArpgCodexRepository
import com.example.ui.theme.LocalForgeColors
import kotlin.math.roundToInt

@Composable
fun SkillTreeExplorerCard(modifier: Modifier = Modifier) {
    var archetype by remember { mutableStateOf(SkillArchetype.SPRAWLING_WEB) }
    val nodes = remember(archetype) { ArpgCodexRepository.skillTreeFor(archetype) }
    var selectedId by remember(archetype) { mutableStateOf(nodes.first().id) }
    val selectedNode = nodes.firstOrNull { it.id == selectedId } ?: nodes.first()

    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val forge = LocalForgeColors.current

    ForgeCard(modifier = modifier) {
        Text(
            text = "Interactive Skill Architecture Explorer",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Tap nodes to inspect synergy paths across iconic ARPG topologies.",
            style = MaterialTheme.typography.bodySmall,
            color = forge.mutedText
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SkillArchetype.entries.forEach { option ->
                FilterChip(
                    selected = archetype == option,
                    onClick = { archetype = option },
                    label = {
                        Text(
                            text = option.gameRef.substringBefore(" "),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cyan.copy(alpha = 0.2f),
                        selectedLabelColor = cyan
                    ),
                    modifier = Modifier.testTag("skill_arch_${option.name.lowercase()}")
                )
            }
        }

        Text(
            text = "${archetype.label} · Inspired by ${archetype.gameRef}",
            style = MaterialTheme.typography.labelSmall,
            color = amber,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val nodeMap = remember(nodes) { nodes.associateBy { it.id } }
            val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                nodes.forEach { node ->
                    val start = Offset(node.nx * size.width, node.ny * size.height)
                    node.connections.forEach { targetId ->
                        val target = nodeMap[targetId] ?: return@forEach
                        val end = Offset(target.nx * size.width, target.ny * size.height)
                        val isHighlighted = node.id == selectedId || target.id == selectedId
                        drawLine(
                            color = if (isHighlighted) cyan else outlineColor,
                            start = start,
                            end = end,
                            strokeWidth = if (isHighlighted) 3.dp.toPx() else 1.5.dp.toPx()
                        )
                    }
                }
            }

            nodes.forEach { node ->
                val isSelected = node.id == selectedId
                val nodeColor = when (node.tier) {
                    0 -> amber
                    1 -> MaterialTheme.colorScheme.onSurfaceVariant
                    2 -> cyan
                    else -> violet
                }
                val visualSize = when (node.tier) {
                    3 -> 34.dp
                    2 -> 28.dp
                    else -> 24.dp
                }
                val touchPx = with(density) { 48.dp.toPx() }
                val cx = (node.nx * widthPx - touchPx / 2f).roundToInt()
                val cy = (node.ny * heightPx - touchPx / 2f).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(cx, cy) }
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { selectedId = node.id }
                        .semantics { contentDescription = "Skill node ${node.label}" }
                        .testTag("skill_node_${node.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(visualSize)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) nodeColor.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (isSelected) 2.5.dp else 1.5.dp,
                                color = if (isSelected) cyan else nodeColor,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = node.label.take(1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else nodeColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedNode.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = selectedNode.statSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = forge.mutedText
                )
            }
            ForgeTagPill(
                text = selectedNode.synergyTag,
                color = if (selectedNode.tier == 3) violet else cyan
            )
        }
    }
}

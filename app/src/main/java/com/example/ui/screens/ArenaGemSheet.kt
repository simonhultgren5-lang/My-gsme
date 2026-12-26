package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.models.GemLoadout
import com.example.data.models.GemRules
import com.example.data.models.SkillGemId
import com.example.data.models.SupportGemId
import com.example.ui.components.ForgeCard
import com.example.ui.theme.LocalForgeColors

@DrawableRes
internal fun SkillGemId.iconRes(): Int = when (this) {
    SkillGemId.CLEAVE -> R.drawable.gem_cleave
    SkillGemId.BOLT -> R.drawable.gem_bolt
    SkillGemId.FLAME_WAVE, SkillGemId.SHOCKWAVE, SkillGemId.BRINEHOOK -> R.drawable.gem_flame_wave
}

@DrawableRes
internal fun SupportGemId.iconRes(): Int = when (this) {
    SupportGemId.KINDLE -> R.drawable.gem_kindle
    SupportGemId.SPLIT -> R.drawable.gem_split
    SupportGemId.ECHO -> R.drawable.gem_echo
    SupportGemId.WIDEN -> R.drawable.gem_widen
    SupportGemId.CHAIN -> R.drawable.gem_chain
    SupportGemId.BACKDRAFT -> R.drawable.gem_backdraft
    SupportGemId.HOMEWARD -> R.drawable.gem_homeward
    SupportGemId.AFTERGLOW -> R.drawable.gem_afterglow
    SupportGemId.COLD_CORE -> R.drawable.gem_cold_core
    SupportGemId.FORCE -> R.drawable.gem_force
    SupportGemId.SWIFT -> R.drawable.gem_swift
    SupportGemId.CHILL -> R.drawable.gem_chill
}

internal fun SkillGemId.shortLabel(): String = when (this) {
    SkillGemId.CLEAVE -> "Cleave"
    SkillGemId.BOLT -> "Bolt"
    SkillGemId.FLAME_WAVE -> "Flame"
    SkillGemId.SHOCKWAVE -> "Shock"
    SkillGemId.BRINEHOOK -> "Hook"
}

/** Opens the gem menu. A gold dot means there is a gem waiting to be placed. */
@Composable
internal fun GemMenuButton(hasNew: Boolean, onClick: () -> Unit) {
    val gold = LocalForgeColors.current.gold
    Box {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, if (hasNew) gold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("arena_gems_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, tint = if (hasNew) gold else MaterialTheme.colorScheme.secondary)
                Text("Gems", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (hasNew) {
            Surface(color = gold, shape = CircleShape, modifier = Modifier.align(Alignment.TopEnd).size(10.dp)) {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArenaGemSheet(
    gems: GemLoadout,
    level: Int,
    onDismiss: () -> Unit,
    onToggleSkill: (SkillGemId) -> Unit,
    onToggleSupport: (SkillGemId, SupportGemId) -> Unit
) {
    val forge = LocalForgeColors.current
    val slots = GemRules.skillSlots(level)
    val sockets = GemRules.supportSockets(level)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gems", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Skills ${gems.skills.size}/$slots. " + when (sockets) {
                                0 -> "Support sockets open at level 2."
                                1 -> "1 support per skill."
                                else -> "$sockets supports per skill."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("gems_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close gems")
                    }
                }
            }

            items(SkillGemId.entries) { skill ->
                val unlocked = skill.unlockLevel <= level
                val active = skill in gems.skills
                ForgeCard(
                    borderColor = if (active) forge.gold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GemIcon(skill.iconRes(), size = 56.dp, dimmed = !unlocked)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skill.title, style = MaterialTheme.typography.titleMedium)
                            Text(skill.description, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                            Text(
                                skill.tags.joinToString("  ") { it.label },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        when {
                            !unlocked -> Text("Level ${skill.unlockLevel}", style = MaterialTheme.typography.labelLarge, color = forge.mutedText)
                            active -> OutlinedButton(
                                onClick = { onToggleSkill(skill) },
                                enabled = gems.skills.size > 1,
                                modifier = Modifier.testTag("skill_${skill.name.lowercase()}")
                            ) { Text("Remove") }
                            else -> Button(
                                onClick = { onToggleSkill(skill) },
                                enabled = gems.skills.size < slots,
                                modifier = Modifier.testTag("skill_${skill.name.lowercase()}")
                            ) { Text("Use") }
                        }
                    }

                    if (active) {
                        val here = gems.supportsOf(skill)
                        SupportGemId.entries.filter { GemRules.fits(skill, it) }.forEach { support ->
                            val owner = gems.ownerOf(support)
                            val socketed = support in here
                            val available = support in gems.owned
                            SupportRow(
                                support = support,
                                socketed = socketed,
                                note = when {
                                    !available -> "Not found"
                                    socketed -> "In use"
                                    owner != null -> "In ${owner.shortLabel()}"
                                    here.size >= sockets -> "No free socket"
                                    else -> "Tap to add"
                                },
                                enabled = available && (socketed || here.size < sockets),
                                onClick = { onToggleSupport(skill, support) },
                                modifier = Modifier.testTag("support_${skill.name.lowercase()}_${support.name.lowercase()}")
                            )
                        }
                    }
                }
            }
            item { Box(Modifier.size(16.dp)) }
        }
    }
}

@Composable
private fun SupportRow(
    support: SupportGemId,
    socketed: Boolean,
    note: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forge = LocalForgeColors.current
    val shape = RoundedCornerShape(12.dp)
    Surface(
        color = if (socketed) forge.gold.copy(alpha = 0.12f) else Color.Transparent,
        shape = shape,
        border = BorderStroke(1.dp, if (socketed) forge.gold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(8.dp)
        ) {
            GemIcon(support.iconRes(), size = 40.dp, dimmed = !enabled)
            Column(modifier = Modifier.weight(1f)) {
                Text(support.title, style = MaterialTheme.typography.titleSmall)
                Text(support.description, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
            }
            Text(note, style = MaterialTheme.typography.labelSmall, color = if (socketed) forge.gold else forge.mutedText)
        }
    }
}

@Composable
private fun GemIcon(@DrawableRes res: Int, size: Dp, dimmed: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF10131D),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.size(size).alpha(if (dimmed) 0.4f else 1f)
    ) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

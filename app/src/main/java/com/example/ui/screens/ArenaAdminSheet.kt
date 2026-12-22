package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.models.ArenaDungeon
import com.example.data.models.ArenaState
import com.example.data.models.EquipmentSlot
import com.example.data.models.LegendaryId
import com.example.data.models.RarityTier
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.LegendaryArtThumb
import com.example.ui.theme.LocalForgeColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArenaAdminSheet(
    state: ArenaState,
    onDismiss: () -> Unit,
    onGrantLegendary: (LegendaryId, Boolean) -> Unit,
    onRollCustomItem: (RarityTier, EquipmentSlot) -> Unit,
    onLootLevelChange: (Int) -> Unit,
    onMagicFindChange: (Float) -> Unit,
    onSelectDungeon: (ArenaDungeon) -> Unit,
    onTriggerBladestorm: () -> Unit,
    onSpawnLootShower: () -> Unit,
    onSpawnBoss: () -> Unit,
    onClearBag: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val forge = LocalForgeColors.current
    var selectedRarity by remember { mutableStateOf(RarityTier.RARE) }
    var selectedSlot by remember { mutableStateOf(EquipmentSlot.WEAPON) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Admin Item Browser & Tools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Test legendaries, randomized rolls, and combat effects", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("admin_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Admin Tools")
                    }
                }
            }

            // Dungeon Selector
            item {
                ForgeCard(borderColor = Color(state.dungeon.accentHex).copy(alpha = 0.65f)) {
                    Text("DUNGEON REALM", style = MaterialTheme.typography.labelMedium, color = Color(state.dungeon.accentHex))
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ArenaDungeon.entries.forEach { d ->
                            val selected = state.dungeon == d
                            val accent = Color(d.accentHex)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = if (selected) 0.9f else 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(d.displayName, style = MaterialTheme.typography.titleSmall, color = accent, fontWeight = FontWeight.Bold)
                                        Text(d.description, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            onSelectDungeon(d)
                                            onDismiss()
                                        },
                                        enabled = !selected,
                                        modifier = Modifier.testTag("select_dungeon_${d.name.lowercase()}")
                                    ) {
                                        Text(if (selected) "Active" else "Enter")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Test Actions
            item {
                ForgeCard(borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)) {
                    Text("COMBAT & LOOT TEST ACTIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onTriggerBladestorm()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier.weight(1f).testTag("admin_bladestorm_button")
                        ) {
                            Icon(Icons.Rounded.Whatshot, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Bladestorm 2s")
                        }
                        OutlinedButton(
                            onClick = {
                                onSpawnLootShower()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).testTag("admin_loot_shower_button")
                        ) {
                            Text("Loot Shower (5)")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSpawnBoss()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).testTag("admin_spawn_boss_button")
                        ) {
                            Text("Spawn Boss")
                        }
                        OutlinedButton(
                            onClick = onClearBag,
                            modifier = Modifier.weight(1f).testTag("admin_clear_bag_button")
                        ) {
                            Text("Clear Bag")
                        }
                    }
                }
            }

            // Level & Magic Find Sliders
            item {
                ForgeCard {
                    Text("Item Level Scaling: Lv ${state.lootItemLevel}", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.lootItemLevel.toFloat(),
                        onValueChange = { onLootLevelChange(it.roundToInt()) },
                        valueRange = 1f..100f
                    )
                    Text("Magic Find Bonus: +${state.magicFindPercent.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = state.magicFindPercent,
                        onValueChange = onMagicFindChange,
                        valueRange = 0f..300f
                    )
                }
            }

            // Custom Item Spawner
            item {
                ForgeCard {
                    Text("GENERATE RANDOM ITEM", style = MaterialTheme.typography.labelMedium, color = forge.mutedText)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RarityTier.entries.forEach { tier ->
                            FilterChip(
                                selected = selectedRarity == tier,
                                onClick = { selectedRarity = tier },
                                label = { Text(tier.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EquipmentSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = selectedSlot == slot,
                                onClick = { selectedSlot = slot },
                                label = { Text(slot.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onRollCustomItem(selectedRarity, selectedSlot) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_roll_custom_button")
                    ) {
                        Text("Grant ${selectedRarity.label} ${selectedSlot.label} (Lv ${state.lootItemLevel})")
                    }
                }
            }

            // Legendary Item Browser (All 5)
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = forge.gold)
                    Spacer(Modifier.width(6.dp))
                    Text("LEGENDARY BROWSER (5 UNIQUE ITEMS)", style = MaterialTheme.typography.labelMedium, color = forge.gold)
                }
            }

            items(LegendaryId.entries, key = { it.name }) { leg ->
                val accent = Color(leg.accentHex)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LegendaryArtThumb(legendary = leg, size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(leg.displayName, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                                Text("${leg.itemSubType} · ${leg.slot.label}", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                            }
                            ForgeTagPill(text = leg.themeTag, color = accent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${leg.effectName}: ${leg.effectDescription}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onGrantLegendary(leg, false) },
                                modifier = Modifier.weight(1f).testTag("admin_grant_${leg.name.lowercase()}")
                            ) {
                                Text("Add to Bag")
                            }
                            Button(
                                onClick = { onGrantLegendary(leg, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF120C06)),
                                modifier = Modifier.weight(1f).testTag("admin_equip_${leg.name.lowercase()}")
                            ) {
                                Text("Equip Now")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

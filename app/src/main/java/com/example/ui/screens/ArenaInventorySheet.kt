package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.ArenaState
import com.example.data.models.EquipmentSlot
import com.example.data.models.ForgeCrafting
import com.example.data.models.LootBalanceConfig
import com.example.data.models.LootItem
import com.example.data.models.RarityTier
import com.example.data.repository.InventoryRepository
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.ItemArtBadge
import com.example.ui.components.rarityColorFor
import com.example.ui.theme.LocalForgeColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArenaInventorySheet(
    state: ArenaState,
    onDismiss: () -> Unit,
    onEquip: (String) -> Unit,
    onUnequip: (EquipmentSlot) -> Unit,
    onSalvage: (String) -> Unit,
    onEquipBest: () -> Unit,
    onReforge: (String) -> Unit,
    onTemper: (String) -> Unit,
    onUpgradeRarity: (String) -> Unit,
    onCraftSlot: (EquipmentSlot) -> Unit,
    onUpgradeMastery: (String) -> Unit,
    onLogItemToVault: (LootItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val forge = LocalForgeColors.current
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var filterRarity by remember { mutableStateOf<RarityTier?>(null) }

    val visibleBag = remember(state.backpack, filterRarity) {
        if (filterRarity == null) state.backpack else state.backpack.filter { it.rarity == filterRarity }
    }
    val selectedItem = remember(state.backpack, selectedItemId) {
        state.backpack.firstOrNull { it.id == selectedItemId } ?: state.backpack.firstOrNull()
    }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hero Gear & Bag (${state.backpack.size}/${LootBalanceConfig.INVENTORY_CAPACITY})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Shards: ${state.shards} · Auto-saved on device",
                            style = MaterialTheme.typography.bodySmall,
                            color = forge.mutedText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("inventory_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Inventory")
                    }
                }
            }

            // Core 5 Attributes & Weapon Damage Range
            item {
                val p = state.player
                ForgeCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WEAPON DAMAGE", style = MaterialTheme.typography.labelSmall, color = forge.mutedText)
                            Text(
                                text = "${p.weaponMinDamage}–${p.weaponMaxDamage}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = forge.gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ATK ${p.attackPower.roundToInt()} · SPL ${p.spellPower.roundToInt()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "Crit ${(p.critChance * 100).roundToInt()}% (${String.format("%.2f", p.critMultiplier)}x) · Spd ${String.format("%.2f", p.attackSpeedMult)}x",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatChip("STR", p.attributes.strength, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        StatChip("INT", p.attributes.intelligence, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        StatChip("DEX", p.attributes.dexterity, forge.gold, Modifier.weight(1f))
                        StatChip("VIT", p.attributes.vitality, forge.success, Modifier.weight(1f))
                        StatChip("HST", p.attributes.haste, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                    }
                    if (p.activeLegendaries.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            p.activeLegendaries.forEach { leg ->
                                ForgeTagPill(text = "★ ${leg.effectName}", color = Color(leg.accentHex))
                            }
                        }
                    }
                }
            }

            // 6 Equipment Slots
            item {
                Text("EQUIPPED", style = MaterialTheme.typography.labelMedium, color = forge.mutedText)
                Spacer(Modifier.height(6.dp))
                val slots = EquipmentSlot.entries
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { slot ->
                                val item = state.equipped[slot]
                                EquippedSlotCard(
                                    slot = slot,
                                    item = item,
                                    onUnequip = { onUnequip(slot) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Selected Item Comparison + Forge Anvil Card
            if (selectedItem != null) {
                item {
                    val comparison = InventoryRepository.compare(selectedItem, state.equipped)
                    ItemComparisonCard(
                        item = selectedItem,
                        shards = state.shards,
                        powerDelta = comparison.itemPowerDelta,
                        minDmgDelta = comparison.minDamageDelta,
                        maxDmgDelta = comparison.maxDamageDelta,
                        statDelta = comparison.statDelta,
                        equippedName = comparison.equipped?.name,
                        onEquip = {
                            onEquip(selectedItem.id)
                            selectedItemId = null
                        },
                        onSalvage = {
                            onSalvage(selectedItem.id)
                            selectedItemId = null
                        },
                        onReforge = { onReforge(selectedItem.id) },
                        onTemper = { onTemper(selectedItem.id) },
                        onUpgradeRarity = { onUpgradeRarity(selectedItem.id) },
                        onLogToVault = { onLogItemToVault(selectedItem) }
                    )
                }
            }

            // Persistent Forge Masteries (Shard Talent Nodes)
            item {
                ForgeCard(borderColor = forge.gold.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FORGE MASTERIES (PERSISTENT)", style = MaterialTheme.typography.labelMedium, color = forge.gold)
                        ForgeTagPill("${state.shards} Shards", forge.gold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MasteryUpgradeTile(
                            label = "Might",
                            bonus = "+${state.mightLevel * 4}% ATK",
                            level = state.mightLevel,
                            shards = state.shards,
                            color = MaterialTheme.colorScheme.primary,
                            onUpgrade = { onUpgradeMastery("might") },
                            modifier = Modifier.weight(1f).testTag("mastery_might_button")
                        )
                        MasteryUpgradeTile(
                            label = "Arcana",
                            bonus = "+${state.arcanaLevel * 5}% SPL",
                            level = state.arcanaLevel,
                            shards = state.shards,
                            color = MaterialTheme.colorScheme.secondary,
                            onUpgrade = { onUpgradeMastery("arcana") },
                            modifier = Modifier.weight(1f).testTag("mastery_arcana_button")
                        )
                        MasteryUpgradeTile(
                            label = "Fortune",
                            bonus = "+${state.fortuneLevel * 10}% MF",
                            level = state.fortuneLevel,
                            shards = state.shards,
                            color = forge.gold,
                            onUpgrade = { onUpgradeMastery("fortune") },
                            modifier = Modifier.weight(1f).testTag("mastery_fortune_button")
                        )
                    }
                }
            }

            // Forge Anvil: Craft Fresh Slot Item
            item {
                var craftSlot by remember { mutableStateOf(EquipmentSlot.WEAPON) }
                ForgeCard(borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("FORGE ANVIL · CRAFT GEAR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        ForgeTagPill("${state.shards} Shards", forge.gold)
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EquipmentSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = craftSlot == slot,
                                onClick = { craftSlot = slot },
                                label = { Text(slot.shortLabel) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { onCraftSlot(craftSlot) },
                        enabled = state.shards >= ForgeCrafting.COST_CRAFT_SLOT && state.backpack.size < LootBalanceConfig.INVENTORY_CAPACITY,
                        modifier = Modifier.fillMaxWidth().testTag("craft_slot_button")
                    ) {
                        Text("Craft ${craftSlot.label} (${ForgeCrafting.COST_CRAFT_SLOT} Shards)")
                    }
                }
            }

            // Bag Header + Quick Auto-Equip + Rarity Filters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BACKPACK (${visibleBag.size})", style = MaterialTheme.typography.labelMedium, color = forge.mutedText)
                    OutlinedButton(
                        onClick = onEquipBest,
                        enabled = state.backpack.isNotEmpty(),
                        modifier = Modifier.testTag("equip_best_button")
                    ) {
                        Text("Equip Best")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = filterRarity == null,
                        onClick = { filterRarity = null },
                        label = { Text("All") }
                    )
                    RarityTier.entries.reversed().forEach { tier ->
                        FilterChip(
                            selected = filterRarity == tier,
                            onClick = { filterRarity = if (filterRarity == tier) null else tier },
                            label = { Text(tier.label) }
                        )
                    }
                }
            }

            if (visibleBag.isEmpty()) {
                item {
                    ForgeCard {
                        Text(
                            text = "No items in backpack. Defeat Arena enemies or use the Admin tool to test loot & Legendaries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = forge.mutedText
                        )
                    }
                }
            } else {
                items(visibleBag, key = { it.id }) { item ->
                    val rColor = rarityColorFor(item.rarity)
                    val isSelected = selectedItem?.id == item.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedItemId = item.id }
                            .testTag("bag_item_${item.slotType.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) rColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, rColor.copy(alpha = if (isSelected) 0.9f else 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ItemArtBadge(item = item, size = 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = rColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.rarity.label} ${item.slot} · iLvl ${item.itemLevel} · ${item.baseStat}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = forge.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val eq = state.equipped[item.slotType]
                            val delta = item.itemPower - (eq?.itemPower ?: 0)
                            Text(
                                text = if (delta >= 0) "+$delta PWR" else "$delta PWR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (delta >= 0) forge.success else forge.danger
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun StatChip(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            Text("$value", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun EquippedSlotCard(
    slot: EquipmentSlot,
    item: LootItem?,
    onUnequip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val forge = LocalForgeColors.current
    val borderCol = if (item != null) rarityColorFor(item.rarity) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Surface(
        modifier = modifier
            .clickable(enabled = item != null, onClick = onUnequip)
            .testTag("equipped_slot_${slot.name.lowercase()}"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderCol.copy(alpha = if (item != null) 0.85f else 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ItemArtBadge(item = item, slot = slot, size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(slot.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = forge.mutedText)
                    if (item != null) {
                        Text("PWR ${item.itemPower}", style = MaterialTheme.typography.labelSmall, color = borderCol)
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = item?.name ?: "Empty Slot",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (item != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (item != null) borderCol else forge.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item?.baseStat ?: "Tap bag item to equip",
                    style = MaterialTheme.typography.labelSmall,
                    color = forge.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemComparisonCard(
    item: LootItem,
    shards: Int,
    powerDelta: Int,
    minDmgDelta: Int,
    maxDmgDelta: Int,
    statDelta: com.example.data.models.CharacterAttributes,
    equippedName: String?,
    onEquip: () -> Unit,
    onSalvage: () -> Unit,
    onReforge: () -> Unit,
    onTemper: () -> Unit,
    onUpgradeRarity: () -> Unit,
    onLogToVault: () -> Unit
) {
    val forge = LocalForgeColors.current
    val rColor = rarityColorFor(item.rarity)
    ForgeCard(borderColor = rColor.copy(alpha = 0.85f)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ItemArtBadge(item = item, size = 60.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, color = rColor, fontWeight = FontWeight.Bold)
                Text(
                    text = "${item.rarity.label} ${item.slot} · iLvl ${item.itemLevel} · Power ${item.itemPower}",
                    style = MaterialTheme.typography.bodySmall,
                    color = forge.mutedText
                )
            }
            ForgeTagPill(
                text = if (powerDelta >= 0) "+$powerDelta PWR" else "$powerDelta PWR",
                color = if (powerDelta >= 0) forge.success else forge.danger
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.baseStat,
            style = MaterialTheme.typography.titleSmall,
            color = if (item.isWeapon) forge.gold else MaterialTheme.colorScheme.onSurface
        )
        if (equippedName != null) {
            Text(
                text = "Compared vs: $equippedName",
                style = MaterialTheme.typography.labelSmall,
                color = forge.mutedText
            )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (item.isWeapon && (minDmgDelta != 0 || maxDmgDelta != 0)) {
                val sign = if (minDmgDelta + maxDmgDelta >= 0) "+" else ""
                ForgeTagPill(
                    text = "DMG $sign$minDmgDelta/$sign$maxDmgDelta",
                    color = if (minDmgDelta + maxDmgDelta >= 0) forge.success else forge.danger
                )
            }
            DeltaPill("STR", statDelta.strength, forge.success, forge.danger)
            DeltaPill("INT", statDelta.intelligence, forge.success, forge.danger)
            DeltaPill("DEX", statDelta.dexterity, forge.success, forge.danger)
            DeltaPill("VIT", statDelta.vitality, forge.success, forge.danger)
            DeltaPill("HST", statDelta.haste, forge.success, forge.danger)
        }
        if (item.stats.isEmpty().not()) {
            Spacer(Modifier.height(6.dp))
            val parts = buildList {
                if (item.stats.strength > 0) add("+${item.stats.strength} STR")
                if (item.stats.intelligence > 0) add("+${item.stats.intelligence} INT")
                if (item.stats.dexterity > 0) add("+${item.stats.dexterity} DEX")
                if (item.stats.vitality > 0) add("+${item.stats.vitality} VIT")
                if (item.stats.haste > 0) add("+${item.stats.haste} HASTE")
            }
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
        if (!item.legendaryEffectName.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = forge.gold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(item.legendaryEffectName, style = MaterialTheme.typography.labelMedium, color = forge.gold, fontWeight = FontWeight.Bold)
                        Text(item.legendaryEffectDesc.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onEquip,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.weight(1f).testTag("equip_selected_item_button")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Equip")
            }
            OutlinedButton(
                onClick = onSalvage,
                modifier = Modifier.testTag("salvage_item_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Salvage", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = onLogToVault,
                modifier = Modifier.testTag("log_bag_item_vault_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Log to Vault", modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = onTemper,
                enabled = shards >= ForgeCrafting.COST_TEMPER_LEVEL && item.itemLevel < 100,
                modifier = Modifier.weight(1f).testTag("temper_item_button")
            ) {
                Text("+3 Lv (${ForgeCrafting.COST_TEMPER_LEVEL})", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onReforge,
                enabled = shards >= ForgeCrafting.COST_REFORGE_STATS,
                modifier = Modifier.weight(1f).testTag("reforge_item_button")
            ) {
                Text("Reforge (${ForgeCrafting.COST_REFORGE_STATS})", style = MaterialTheme.typography.labelSmall)
            }
            if (item.rarity.ordinal < RarityTier.UNIQUE.ordinal) {
                OutlinedButton(
                    onClick = onUpgradeRarity,
                    enabled = shards >= ForgeCrafting.COST_UPGRADE_RARITY,
                    modifier = Modifier.weight(1f).testTag("upgrade_rarity_button")
                ) {
                    Text("Tier+ (${ForgeCrafting.COST_UPGRADE_RARITY})", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MasteryUpgradeTile(
    label: String,
    bonus: String,
    level: Int,
    shards: Int,
    color: Color,
    onUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val max = ArenaState.MAX_MASTERY_LEVEL
    val cost = ArenaState.masteryCost(level)
    val canBuy = level < max && shards >= cost
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = if (canBuy) 0.8f else 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            Text("Lv $level/$max · $bonus", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
            OutlinedButton(
                onClick = onUpgrade,
                enabled = canBuy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (level >= max) "MAX" else "$cost Shd", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun DeltaPill(label: String, delta: Int, pos: Color, neg: Color) {
    if (delta == 0) return
    val text = if (delta > 0) "+$delta $label" else "$delta $label"
    ForgeTagPill(text = text, color = if (delta > 0) pos else neg)
}

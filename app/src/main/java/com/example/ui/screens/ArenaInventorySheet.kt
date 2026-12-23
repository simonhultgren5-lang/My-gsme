package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.models.ArenaState
import com.example.data.models.EquipmentSlot
import com.example.data.models.Item
import com.example.data.models.ItemRules
import com.example.ui.components.ForgeCard
import com.example.ui.components.ItemArtBadge
import com.example.ui.components.rarityColorFor

/** The four worn items and the bag. The browser version has the full item screens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaInventorySheet(
    state: ArenaState,
    onDismiss: () -> Unit,
    onTake: (String) -> Unit,
    onWear: (String) -> Unit,
    onMelt: (String) -> Unit,
    onLock: (String) -> Unit
) {
    val level = state.player.level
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
                .padding(horizontal = 16.dp)
                .testTag("arena_bag_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.choice.isNotEmpty()) {
                item { Text("Choose one", style = MaterialTheme.typography.titleMedium) }
                items(state.choice.map { it.item }, key = { "choice_${it.id}" }) { item ->
                    ItemRow(item, level) { Button(onClick = { onTake(item.id) }) { Text("Take") } }
                }
            }
            item { Text("Wearing", style = MaterialTheme.typography.titleMedium) }
            items(EquipmentSlot.entries, key = { it.name }) { slot ->
                val item = state.equipped[slot]
                if (item == null) Text("${slot.label}: empty", style = MaterialTheme.typography.bodyMedium)
                else ItemRow(item, level) {}
            }
            item { Text("Bag (${state.backpack.size}), ${state.shards} shards", style = MaterialTheme.typography.titleMedium) }
            items(state.backpack, key = { it.id }) { item ->
                ItemRow(item, level) {
                    Button(onClick = { onWear(item.id) }) { Text("Wear") }
                    OutlinedButton(onClick = { onLock(item.id) }) { Text(if (item.locked) "Unlock" else "Lock") }
                    OutlinedButton(onClick = { onMelt(item.id) }, enabled = !item.locked) { Text("Melt") }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ItemRow(item: Item, level: Int, buttons: @Composable () -> Unit) {
    val color = rarityColorFor(item.kind.rarity)
    ForgeCard(borderColor = color.copy(alpha = 0.5f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ItemArtBadge(item = item, size = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, color = color)
                Text("${ItemRules.label(item.slot)} ${ItemRules.text(item, level)}", style = MaterialTheme.typography.bodySmall)
                item.trait?.let { Text(it.describe(item.living), style = MaterialTheme.typography.bodySmall) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.models.EquipmentSlot
import com.example.data.models.Item
import com.example.data.models.LegendaryId

fun legendaryDrawableRes(legendaryId: LegendaryId): Int = when (legendaryId) {
    LegendaryId.MAGMA_REAVER -> R.drawable.img_leg_magma_reaver_1797956895070
    LegendaryId.FROSTBOUND_HEART -> R.drawable.img_leg_frostbound_heart_1797956894893
    LegendaryId.VOIDCALLER -> R.drawable.img_leg_voidcaller_1797956892251
    LegendaryId.STORMKEEPER -> R.drawable.img_leg_stormkeeper_1797956891387
    LegendaryId.BLOODFORGED_CROWN -> R.drawable.img_leg_bloodforged_crown_1797956890510
}

fun slotIconFor(slot: EquipmentSlot): ImageVector = when (slot) {
    EquipmentSlot.WEAPON -> Icons.Rounded.Hardware
    EquipmentSlot.CUIRASS -> Icons.Rounded.Shield
    EquipmentSlot.GLOVES -> Icons.Rounded.FrontHand
    EquipmentSlot.AMULET -> Icons.Rounded.Diamond
    EquipmentSlot.BOOTS -> Icons.Rounded.DirectionsWalk
    EquipmentSlot.HELMET -> Icons.Rounded.Shield
    EquipmentSlot.RING -> Icons.Rounded.Diamond
}

/**
 * A badge for an item: the icon of its slot in the colour of its kind.
 */
@Composable
fun ItemArtBadge(
    item: Item?,
    slot: EquipmentSlot = item?.slot ?: EquipmentSlot.WEAPON,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val accent = if (item != null) rarityColorFor(item.kind.rarity) else Color(0xFF4A5368)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF10131D),
        border = BorderStroke(1.dp, accent.copy(alpha = if (item != null) 0.85f else 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = if (item != null) 0.28f else 0.08f), Color(0xFF0E111A))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = slotIconFor(slot),
                contentDescription = "${slot.label} icon",
                tint = accent.copy(alpha = if (item != null) 0.95f else 0.45f),
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Displays the artwork tile for a LegendaryId directly, kept for Act 2.
 */
@Composable
fun LegendaryArtThumb(
    legendary: LegendaryId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val accent = Color(legendary.accentHex)
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = Color(0xFF0D1018),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.9f))
    ) {
        Image(
            painter = painterResource(id = legendaryDrawableRes(legendary)),
            contentDescription = "${legendary.displayName} artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
        )
    }
}

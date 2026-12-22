package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import com.example.data.models.LegendaryId
import com.example.data.models.LootItem
import com.example.data.models.RarityTier

fun legendaryDrawableRes(legendaryId: LegendaryId): Int = when (legendaryId) {
    LegendaryId.MAGMA_REAVER -> R.drawable.img_leg_magma_reaver_1797956895070
    LegendaryId.FROSTBOUND_HEART -> R.drawable.img_leg_frostbound_heart_1797956894893
    LegendaryId.VOIDCALLER -> R.drawable.img_leg_voidcaller_1797956892251
    LegendaryId.STORMKEEPER -> R.drawable.img_leg_stormkeeper_1797956891387
    LegendaryId.BLOODFORGED_CROWN -> R.drawable.img_leg_bloodforged_crown_1797956890510
}

fun slotIconFor(slot: EquipmentSlot): ImageVector = when (slot) {
    EquipmentSlot.WEAPON -> Icons.Rounded.Hardware
    EquipmentSlot.HELM -> Icons.Rounded.MilitaryTech
    EquipmentSlot.CUIRASS -> Icons.Rounded.Shield
    EquipmentSlot.GLOVES -> Icons.Rounded.FrontHand
    EquipmentSlot.RING -> Icons.Rounded.RadioButtonUnchecked
    EquipmentSlot.AMULET -> Icons.Rounded.Diamond
}

/**
 * Displays bespoke dark-fantasy artwork for any of the 5 Legendaries,
 * or a styled rarity-gradient vector badge for Common/Uncommon/Rare/Epic gear.
 */
@Composable
fun ItemArtBadge(
    item: LootItem?,
    slot: EquipmentSlot = item?.slotType ?: EquipmentSlot.WEAPON,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val leg = LegendaryId.fromId(item?.legendaryId)
    val accent = when {
        leg != null -> Color(leg.accentHex)
        item != null -> rarityColorFor(item.rarity)
        else -> Color(0xFF4A5368)
    }
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = Color(0xFF10131D),
        border = BorderStroke(
            width = if (leg != null) 1.5.dp else 1.dp,
            color = accent.copy(alpha = if (item != null) 0.85f else 0.35f)
        )
    ) {
        if (leg != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = legendaryDrawableRes(leg)),
                    contentDescription = "${leg.displayName} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                )
                // Subtle rarity corner glint
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, accent.copy(alpha = 0.22f))
                            )
                        )
                )
            }
        } else {
            val isEpicOrHigher = item != null && item.rarity.ordinal >= RarityTier.UNIQUE.ordinal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = if (item != null) 0.28f else 0.08f),
                                Color(0xFF0E111A)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isEpicOrHigher) Icons.Rounded.AutoAwesome else slotIconFor(slot),
                    contentDescription = "${slot.label} icon",
                    tint = accent.copy(alpha = if (item != null) 0.95f else 0.45f),
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }
    }
}

/**
 * Displays the artwork tile for a LegendaryId directly (used in Admin Legendary Browser).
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

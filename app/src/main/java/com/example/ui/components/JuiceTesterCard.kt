package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.ForgeSoundSynth
import com.example.data.models.RarityTier
import com.example.ui.theme.LocalForgeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun JuiceTesterCard(modifier: Modifier = Modifier) {
    var selectedTier by remember { mutableStateOf(RarityTier.UNIQUE) }
    var comboCount by remember { mutableIntStateOf(0) }
    var soundEnabled by remember { mutableStateOf(true) }
    var lastDamageText by remember { mutableStateOf("Tap to test impact") }

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pulseScale = remember { Animatable(1f) }
    val shakeX = remember { Animatable(0f) }
    val pillarAlpha = remember { Animatable(0f) }
    val critOffsetY = remember { Animatable(0f) }
    val critAlpha = remember { Animatable(0f) }

    val tierColor = rarityColorFor(selectedTier)
    val forge = LocalForgeColors.current

    ForgeCard(
        modifier = modifier,
        borderColor = tierColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionHeader(
                title = "Live Feedback & Juice Tester",
                subtitle = "Hit-stop, light pillars, haptics & synthesized chimes.",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = tierColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { soundEnabled = !soundEnabled },
                modifier = Modifier.testTag("juice_sound_toggle")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = if (soundEnabled) "Mute synthesized audio" else "Enable synthesized audio",
                    tint = if (soundEnabled) tierColor else forge.subtleText
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(RarityTier.MAGIC, RarityTier.RARE, RarityTier.UNIQUE, RarityTier.MYTHIC).forEach { tier ->
                val c = rarityColorFor(tier)
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { selectedTier = tier },
                    label = { Text(tier.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.copy(alpha = 0.22f),
                        selectedLabelColor = c
                    ),
                    modifier = Modifier.testTag("juice_tier_${tier.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .offset { IntOffset(shakeX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, tierColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Vertical rarity light pillar
            Box(
                modifier = Modifier
                    .width((46 + 44 * selectedTier.pillarIntensity).dp)
                    .height(136.dp)
                    .alpha(pillarAlpha.value)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                tierColor.copy(alpha = 0.55f),
                                tierColor.copy(alpha = 0.9f)
                            )
                        )
                    )
            )

            // Hit target emblem
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .scale(pulseScale.value)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tierColor.copy(alpha = 0.2f))
                    .border(2.dp, tierColor, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Simulated drop core",
                    tint = tierColor,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Floating crit text
            Text(
                text = lastDamageText,
                style = MaterialTheme.typography.labelLarge,
                color = tierColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .offset { IntOffset(0, critOffsetY.value.roundToInt()) }
                    .alpha(if (comboCount == 0) 0.7f else critAlpha.value)
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "${selectedTier.label} · Hit-stop ${selectedTier.hitStopMs}ms · ${selectedTier.feedbackCue}",
            style = MaterialTheme.typography.labelSmall,
            color = forge.mutedText
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                comboCount++
                val critNum = (180 + selectedTier.ordinal * 420) + Random.nextInt(40, 260)
                lastDamageText = if (selectedTier.ordinal >= 3) "CRIT $critNum!  x$comboCount" else "$critNum  x$comboCount"

                haptics.performHapticFeedback(
                    if (selectedTier.ordinal >= 3) HapticFeedbackType.LongPress
                    else HapticFeedbackType.TextHandleMove
                )

                if (soundEnabled) {
                    scope.launch {
                        ForgeSoundSynth.playLootCue(selectedTier)
                    }
                }

                scope.launch {
                    pulseScale.snapTo(1.28f)
                    pillarAlpha.snapTo(selectedTier.pillarIntensity)
                    critAlpha.snapTo(1f)
                    critOffsetY.snapTo(18f)

                    launch {
                        if (selectedTier.hitStopMs > 0) {
                            delay(selectedTier.hitStopMs)
                        }
                        pulseScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
                    }
                    launch {
                        val amp = 3f + selectedTier.ordinal * 2.5f
                        shakeX.snapTo(amp)
                        shakeX.animateTo(-amp * 0.7f, tween(45))
                        shakeX.animateTo(amp * 0.4f, tween(45))
                        shakeX.animateTo(0f, tween(55))
                    }
                    launch {
                        critOffsetY.animateTo(-14f, tween(420))
                        critAlpha.animateTo(0.25f, tween(280))
                    }
                    launch {
                        delay(180)
                        pillarAlpha.animateTo(0.18f, tween(480))
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = tierColor,
                contentColor = MaterialTheme.colorScheme.background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("trigger_juice_button")
        ) {
            Text(
                text = "Trigger ${selectedTier.label} Drop / Crit",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

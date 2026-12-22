package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.ForgeSoundSynth
import com.example.data.models.ArenaBoon
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.ParticleColor
import com.example.data.models.RarityTier
import com.example.data.models.VaultDraft
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.rarityColorFor
import com.example.ui.theme.LocalForgeColors
import com.example.ui.viewmodels.ArenaEngine
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ArenaScreen(
    playerLevel: Int,
    magicFindPercent: Float,
    onExit: () -> Unit,
    onLogRunToVault: (VaultDraft) -> Unit
) {
    BackHandler(onBack = onExit)

    var state by remember { mutableStateOf(ArenaState.initial(playerLevel, magicFindPercent)) }
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var joyActive by remember { mutableStateOf(false) }
    var joyOrigin by remember { mutableStateOf(Offset.Zero) }
    var soundEnabled by remember { mutableStateOf(true) }
    var lastSoundId by remember { mutableLongStateOf(-1L) }

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val forge = LocalForgeColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    val amber = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    val violet = MaterialTheme.colorScheme.tertiary
    val gold = forge.gold
    val danger = forge.danger
    val success = forge.success
    val rarityCommon = forge.rarityCommon
    val rarityMagic = forge.rarityMagic
    val rarityRare = forge.rarityRare
    val rarityUnique = forge.rarityUnique
    val rarityMythic = forge.rarityMythic

    val rarityPalette = remember(rarityCommon, rarityMagic, rarityRare, rarityUnique, rarityMythic) {
        mapOf(
            RarityTier.COMMON to rarityCommon,
            RarityTier.MAGIC to rarityMagic,
            RarityTier.RARE to rarityRare,
            RarityTier.UNIQUE to rarityUnique,
            RarityTier.MYTHIC to rarityMythic
        )
    }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    // Play synthesized audio cues on combat/loot events
    LaunchedEffect(state.soundEvent?.id, soundEnabled) {
        val evt = state.soundEvent
        if (soundEnabled && evt != null && evt.id != lastSoundId) {
            lastSoundId = evt.id
            scope.launch {
                ForgeSoundSynth.playLootCue(evt.rarity)
            }
        }
    }

    // 60fps simulation loop
    LaunchedEffect(state.phase) {
        if (state.phase != ArenaPhase.PLAYING) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (prevNanos == 0L) {
                    prevNanos = nanos
                    return@withFrameNanos
                }
                val dt = (nanos - prevNanos) / 1_000_000_000f
                prevNanos = nanos
                // Convert screen-space joystick input into isometric world axes
                val worldMoveX = (joyX + joyY) * 0.78f
                val worldMoveY = (joyY - joyX) * 0.78f
                state = ArenaEngine.step(state, dt, worldMoveX, worldMoveY)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Full-screen 2.5D Isometric Arena Canvas + Left-Half Floating Joystick
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase) {
                    if (state.phase != ArenaPhase.PLAYING) return@pointerInput
                    detectDragGestures(
                        onDragStart = { start ->
                            joyOrigin = start
                            joyActive = true
                            joyX = 0f
                            joyY = 0f
                        },
                        onDragEnd = {
                            joyActive = false
                            joyX = 0f
                            joyY = 0f
                        },
                        onDragCancel = {
                            joyActive = false
                            joyX = 0f
                            joyY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val delta = change.position - joyOrigin
                            val maxR = 135f
                            val d = hypot(delta.x, delta.y).coerceAtLeast(1f)
                            val clamped = (d / maxR).coerceAtMost(1f)
                            joyX = (delta.x / d) * clamped
                            joyY = (delta.y / d) * clamped
                            if (dragAmount == Offset.Zero && d == 0f) {
                                joyX = 0f
                                joyY = 0f
                            }
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val shakeX = if (state.shakeMagnitude > 0.2f) (Random.nextFloat() - 0.5f) * state.shakeMagnitude else 0f
            val shakeY = if (state.shakeMagnitude > 0.2f) (Random.nextFloat() - 0.5f) * state.shakeMagnitude else 0f
            val cx = w * 0.5f + shakeX
            val cy = h * 0.48f + shakeY
            val tileScaleX = minOf(w * 0.45f, h * 0.36f)
            val tileScaleY = tileScaleX * 0.56f

            fun iso(wx: Float, wy: Float): Offset =
                Offset(cx + (wx - wy) * tileScaleX, cy + (wx + wy) * tileScaleY)

            // Ambient molten forge background glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(amber.copy(alpha = 0.20f), violet.copy(alpha = 0.08f), bgColor),
                    center = Offset(cx, cy),
                    radius = maxOf(w, h) * 0.72f
                )
            )

            // Isometric Diamond Arena Floor Platform
            val top = iso(-1f, -1f)
            val right = iso(1f, -1f)
            val bottom = iso(1f, 1f)
            val left = iso(-1f, 1f)

            val cliffDepth = 26f
            val cliffLeft = Path().apply {
                moveTo(left.x, left.y)
                lineTo(bottom.x, bottom.y)
                lineTo(bottom.x, bottom.y + cliffDepth)
                lineTo(left.x, left.y + cliffDepth)
                close()
            }
            val cliffRight = Path().apply {
                moveTo(bottom.x, bottom.y)
                lineTo(right.x, right.y)
                lineTo(right.x, right.y + cliffDepth)
                lineTo(bottom.x, bottom.y + cliffDepth)
                close()
            }
            drawPath(cliffLeft, bgColor.copy(alpha = 0.9f))
            drawPath(cliffRight, surfaceColor.copy(alpha = 0.6f))

            val floorPath = Path().apply {
                moveTo(top.x, top.y)
                lineTo(right.x, right.y)
                lineTo(bottom.x, bottom.y)
                lineTo(left.x, left.y)
                close()
            }
            drawPath(
                path = floorPath,
                brush = Brush.radialGradient(
                    colors = listOf(surfaceVar, surfaceColor),
                    center = Offset(cx, cy),
                    radius = tileScaleX * 1.35f
                )
            )

            // Isometric stone grid lines
            val gridSteps = 8
            for (g in 1 until gridSteps) {
                val t = -1f + (2f * g) / gridSteps
                drawLine(outlineColor.copy(alpha = 0.3f), iso(t, -1f), iso(t, 1f), strokeWidth = 1.5f)
                drawLine(outlineColor.copy(alpha = 0.3f), iso(-1f, t), iso(1f, t), strokeWidth = 1.5f)
            }

            // Glowing center arcane hearth circle
            drawOval(
                color = amber.copy(alpha = 0.14f),
                topLeft = Offset(cx - tileScaleX * 0.28f, cy - tileScaleY * 0.28f),
                size = Size(tileScaleX * 0.56f, tileScaleY * 0.56f)
            )
            drawOval(
                color = amber.copy(alpha = 0.42f),
                topLeft = Offset(cx - tileScaleX * 0.28f, cy - tileScaleY * 0.28f),
                size = Size(tileScaleX * 0.56f, tileScaleY * 0.56f),
                style = Stroke(width = 2.5f)
            )

            // Molten ember border rim
            drawPath(floorPath, color = amber.copy(alpha = 0.62f), style = Stroke(width = 3.5f))

            // Expanding boss slam telegraphs
            state.enemies.filter { it.telegraphTimer > 0f }.forEach { boss ->
                val center = iso(boss.x, boss.y)
                val rx = boss.telegraphRadius * tileScaleX * 1.15f
                val ry = rx * 0.56f
                val progress = 1f - (boss.telegraphTimer / boss.telegraphDuration).coerceIn(0f, 1f)
                drawOval(
                    color = danger.copy(alpha = 0.18f),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                drawOval(
                    color = danger.copy(alpha = 0.85f),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 3f)
                )
                drawOval(
                    color = danger.copy(alpha = 0.52f),
                    topLeft = Offset(center.x - rx * progress, center.y - ry * progress),
                    size = Size(rx * 2f * progress, ry * 2f * progress)
                )
            }

            // Slash arcs & nova rings
            state.slashArcs.forEach { arc ->
                val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
                val center = iso(arc.x, arc.y)
                val r = arc.range * tileScaleX * 0.96f
                if (arc.isNova) {
                    drawOval(
                        color = amber.copy(alpha = alpha * 0.85f),
                        topLeft = Offset(center.x - r, center.y - r * 0.56f),
                        size = Size(r * 2f, r * 1.12f),
                        style = Stroke(width = 12f * alpha)
                    )
                } else {
                    val screenDirX = arc.x + cos(arc.angleRad) * 0.1f - (arc.y + sin(arc.angleRad) * 0.1f)
                    val screenDirY = (arc.x + cos(arc.angleRad) * 0.1f + (arc.y + sin(arc.angleRad) * 0.1f)) * 0.56f
                    val baseOriginX = arc.x - arc.y
                    val baseOriginY = (arc.x + arc.y) * 0.56f
                    val screenAngleDeg = Math.toDegrees(atan2((screenDirY - baseOriginY).toDouble(), (screenDirX - baseOriginX).toDouble())).toFloat()
                    drawArc(
                        color = gold.copy(alpha = alpha * 0.92f),
                        startAngle = screenAngleDeg - 62f,
                        sweepAngle = 124f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r * 0.62f),
                        size = Size(r * 2f, r * 1.24f),
                        style = Stroke(width = 16f * alpha, cap = StrokeCap.Round)
                    )
                }
            }

            // Depth-sorted entities (player, enemies, ground loot)
            val renderItems = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            // Ground Loot with rarity vertical light pillars
            state.groundLoot.forEach { drop ->
                val depth = drop.x + drop.y
                val col = rarityPalette[drop.item.rarity] ?: rarityCommon
                renderItems.add(depth to {
                    val pos = iso(drop.x, drop.y)
                    val pulse = 0.82f + 0.18f * sin(drop.age * 5f)
                    val pillarH = (36f + drop.item.rarity.ordinal * 28f) * pulse
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, col.copy(alpha = 0.42f * pulse), col.copy(alpha = 0.9f)),
                            startY = pos.y - pillarH,
                            endY = pos.y
                        ),
                        topLeft = Offset(pos.x - 10f, pos.y - pillarH),
                        size = Size(20f, pillarH)
                    )
                    drawOval(
                        color = col.copy(alpha = 0.6f),
                        topLeft = Offset(pos.x - 13f, pos.y - 6f),
                        size = Size(26f, 12f)
                    )
                    drawCircle(color = col, radius = 7.5f, center = Offset(pos.x, pos.y - 4f))
                })
            }

            // Enemies
            state.enemies.forEach { e ->
                val depth = e.x + e.y
                renderItems.add(depth to {
                    val pos = iso(e.x, e.y)
                    val radPx = e.type.radius * tileScaleX * 1.1f
                    val bodyH = radPx * 1.35f
                    val fill = when {
                        e.hitFlash > 0f -> Color.White
                        e.type == ArenaEnemyType.BOSS -> violet
                        e.type == ArenaEnemyType.BRUTE -> amber.copy(alpha = 0.85f)
                        e.type == ArenaEnemyType.WARLOCK -> cyan
                        else -> danger
                    }
                    // Ground shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.48f),
                        topLeft = Offset(pos.x - radPx * 0.95f, pos.y - radPx * 0.35f),
                        size = Size(radPx * 1.9f, radPx * 0.72f)
                    )
                    // Body silhouette
                    drawOval(
                        color = fill,
                        topLeft = Offset(pos.x - radPx * 0.72f, pos.y - bodyH),
                        size = Size(radPx * 1.44f, bodyH)
                    )
                    // Glowing eyes / crown for boss
                    drawCircle(Color.White, radius = (radPx * 0.14f).coerceAtLeast(2.5f), center = Offset(pos.x - radPx * 0.24f, pos.y - bodyH * 0.56f))
                    drawCircle(Color.White, radius = (radPx * 0.14f).coerceAtLeast(2.5f), center = Offset(pos.x + radPx * 0.24f, pos.y - bodyH * 0.56f))
                    if (e.type == ArenaEnemyType.BOSS) {
                        drawCircle(gold, radius = radPx * 0.3f, center = Offset(pos.x, pos.y - bodyH - 8f), style = Stroke(4f))
                    }
                    // HP bar above damaged enemy or boss
                    if (e.hp < e.maxHp || e.type == ArenaEnemyType.BOSS) {
                        val bw = if (e.type == ArenaEnemyType.BOSS) radPx * 2.2f else radPx * 1.7f
                        val bx = pos.x - bw * 0.5f
                        val by = pos.y - bodyH - (if (e.type == ArenaEnemyType.BOSS) 22f else 12f)
                        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = 0.7f), Offset(bx, by), Size(bw, 6f))
                        drawRect(if (e.type == ArenaEnemyType.BOSS) violet else danger, Offset(bx, by), Size(bw * frac, 6f))
                    }
                })
            }

            // Player hero
            val p = state.player
            renderItems.add((p.x + p.y) to {
                val pos = iso(p.x, p.y)
                val pr = 0.085f * tileScaleX * 1.05f
                val ph = pr * 1.65f
                // Soft hero aura
                drawOval(
                    color = cyan.copy(alpha = if (p.invulnTimer > 0f) 0.55f else 0.22f),
                    topLeft = Offset(pos.x - pr * 1.35f, pos.y - pr * 0.52f),
                    size = Size(pr * 2.7f, pr * 1.04f)
                )
                // Shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.52f),
                    topLeft = Offset(pos.x - pr, pos.y - pr * 0.36f),
                    size = Size(pr * 2f, pr * 0.74f)
                )
                // Armored torso & gold pauldrons
                val heroColor = when {
                    p.hurtFlash > 0f -> danger
                    p.dashTimer > 0f -> cyan
                    else -> amber
                }
                drawOval(
                    color = heroColor,
                    topLeft = Offset(pos.x - pr * 0.75f, pos.y - ph),
                    size = Size(pr * 1.5f, ph)
                )
                drawCircle(
                    color = gold,
                    radius = pr * 0.42f,
                    center = Offset(pos.x, pos.y - ph * 0.92f)
                )
                drawCircle(
                    color = Color.White,
                    radius = pr * 0.14f,
                    center = Offset(pos.x, pos.y - ph * 0.94f)
                )
            })

            renderItems.sortedBy { it.first }.forEach { it.second.invoke(this) }

            // Projectiles
            state.projectiles.forEach { proj ->
                val pos = iso(proj.x, proj.y)
                val pc = if (proj.fromPlayer) cyan else danger
                drawCircle(pc.copy(alpha = 0.35f), radius = 14f, center = Offset(pos.x, pos.y - 10f))
                drawCircle(Color.White, radius = 6.5f, center = Offset(pos.x, pos.y - 10f))
            }

            // Particles
            state.particles.forEach { pt ->
                val pos = iso(pt.x, pt.y)
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val pc = when (pt.colorKey) {
                    ParticleColor.EMBER -> amber
                    ParticleColor.CYAN -> cyan
                    ParticleColor.VIOLET -> violet
                    ParticleColor.GOLD -> gold
                    ParticleColor.DANGER -> danger
                }
                drawCircle(pc.copy(alpha = a), radius = pt.sizeDp.dp.toPx() * a, center = Offset(pos.x, pos.y - 8f))
            }

            // Floating Combat & Loot Texts
            state.floatingTexts.forEach { ft ->
                val pos = iso(ft.x, ft.y)
                val a = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                textPaint.textSize = when {
                    ft.isCrit -> 38f
                    ft.isLoot -> 28f
                    else -> 28f
                }
                val col = when {
                    ft.isLoot && ft.lootRarity != null -> rarityPalette[ft.lootRarity] ?: gold
                    ft.isCrit -> gold
                    ft.isHeal -> success
                    ft.text.startsWith("-") -> danger
                    else -> Color.White
                }
                textPaint.color = col.copy(alpha = a).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ft.text, pos.x, pos.y - 26f, textPaint)
            }

            // Virtual joystick feedback ring
            if (joyActive) {
                drawCircle(Color.White.copy(alpha = 0.16f), radius = 66f, center = joyOrigin, style = Stroke(2.5f))
                drawCircle(
                    cyan.copy(alpha = 0.65f),
                    radius = 24f,
                    center = Offset(joyOrigin.x + joyX * 52f, joyOrigin.y + joyY * 52f)
                )
            }
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceColor.copy(alpha = 0.78f))
                            .testTag("arena_exit_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit arena", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    ForgeTagPill("WAVE ${state.wave}/${state.maxWaves}", amber)
                    ForgeTagPill("LV ${state.player.level}", cyan)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ForgeTagPill("${state.kills} KO", gold)
                    IconButton(
                        onClick = { soundEnabled = !soundEnabled },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceColor.copy(alpha = 0.78f))
                            .testTag("arena_sound_toggle")
                    ) {
                        Icon(
                            if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Mute arena audio" else "Enable arena audio",
                            tint = if (soundEnabled) amber else forge.subtleText
                        )
                    }
                }
            }

            // Compact HP + XP Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("HP", style = MaterialTheme.typography.labelSmall, color = danger)
                        Text("${state.player.hp.roundToInt()} / ${state.player.maxHp.roundToInt()}", style = MaterialTheme.typography.labelSmall)
                    }
                    LinearProgressIndicator(
                        progress = { (state.player.hp / state.player.maxHp).coerceIn(0f, 1f) },
                        color = danger,
                        trackColor = surfaceColor.copy(alpha = 0.8f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
                Column(modifier = Modifier.weight(0.7f)) {
                    Text("XP", style = MaterialTheme.typography.labelSmall, color = cyan)
                    LinearProgressIndicator(
                        progress = { (state.player.xp / state.player.xpToNext).coerceIn(0f, 1f) },
                        color = cyan,
                        trackColor = surfaceColor.copy(alpha = 0.8f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Wave Banner or Loot Pickup Toast
            if (state.waveBannerTimer > 0f) {
                Surface(
                    color = surfaceColor.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, amber.copy(alpha = 0.6f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (state.wave == state.maxWaves) "BOSS WAVE · FORGE WARDEN" else "WAVE ${state.wave} INCOMING",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.wave == state.maxWaves) violet else amber,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            } else if (state.pickupBannerTimer > 0f && state.latestPickup != null) {
                val drop = state.latestPickup!!
                val c = rarityColorFor(drop.rarity)
                Surface(
                    color = surfaceColor.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Looted ${drop.rarity.label}: ${drop.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom Controls HUD: Movement hint (left) & Skill buttons (right)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Surface(
                color = surfaceColor.copy(alpha = 0.68f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Drag anywhere\nto move",
                    style = MaterialTheme.typography.labelSmall,
                    color = forge.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                SkillPadButton(
                    label = "Dash",
                    icon = Icons.Rounded.DirectionsRun,
                    accent = violet,
                    cooldownRemaining = state.player.dashCd,
                    cooldownMax = state.player.dashMaxCd * state.player.cooldownScale,
                    sizeDp = 58,
                    tag = "arena_skill_dash",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        state = ArenaEngine.triggerDash(state, (joyX + joyY), (joyY - joyX))
                    }
                )
                SkillPadButton(
                    label = "Bolt",
                    icon = Icons.Rounded.Bolt,
                    accent = cyan,
                    cooldownRemaining = state.player.boltCd,
                    cooldownMax = state.player.boltMaxCd * state.player.cooldownScale,
                    sizeDp = 64,
                    tag = "arena_skill_bolt",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        state = ArenaEngine.triggerBolt(state)
                    }
                )
                SkillPadButton(
                    label = "Cleave",
                    icon = Icons.Rounded.Whatshot,
                    accent = amber,
                    cooldownRemaining = state.player.cleaveCd,
                    cooldownMax = state.player.cleaveMaxCd * state.player.cooldownScale,
                    sizeDp = 74,
                    tag = "arena_skill_cleave",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        state = ArenaEngine.triggerCleave(state)
                    }
                )
            }
        }

        // Level-Up Boon Selection Overlay
        if (state.phase == ArenaPhase.LEVEL_UP) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ForgeTagPill("LEVEL ${state.player.level} UNLOCKED", gold)
                    Text("Choose a Forge Boon", style = MaterialTheme.typography.headlineSmall)
                    state.boonChoices.forEach { boon ->
                        ForgeCard(
                            borderColor = amber.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    state = ArenaEngine.chooseBoon(state, boon)
                                }
                                .testTag("boon_${boon.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ForgeTagPill(boon.shortTag, cyan)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(boon.title, style = MaterialTheme.typography.titleMedium)
                                    Text(boon.description, style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                                }
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = amber)
                            }
                        }
                    }
                }
            }
        }

        // Victory / Defeat Summary Overlay
        if (state.phase == ArenaPhase.VICTORY || state.phase == ArenaPhase.DEFEAT) {
            val isWin = state.phase == ArenaPhase.VICTORY
            val best = state.bestDrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                ForgeCard(
                    borderColor = if (isWin) gold else danger,
                    modifier = Modifier.widthIn(max = 440.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ForgeTagPill(if (isWin) "ARENA CLEARED" else "FORGE FALLEN", if (isWin) gold else danger)
                        IconButton(onClick = onExit) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close arena summary")
                        }
                    }
                    Text(
                        text = if (isWin) "Forge Warden Defeated!" else "Try Again, Forger",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Score ${state.score}  ·  ${state.kills} Defeated  ·  ${state.collectedLoot.size} Drops  ·  ${state.elapsedSeconds.roundToInt()}s",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cyan
                    )
                    if (best != null) {
                        Spacer(Modifier.height(10.dp))
                        val bc = rarityColorFor(best.rarity)
                        Surface(
                            color = bc.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, bc.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("BEST DROP · ${best.rarity.label.uppercase()} (iLvl ${best.itemLevel})", style = MaterialTheme.typography.labelSmall, color = bc)
                                Text(best.name, style = MaterialTheme.typography.titleMedium, color = bc)
                                Text("${best.slot} · Chase ${best.chaseScore}/100", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val body = buildString {
                                    appendLine("Outcome: ${if (isWin) "Victory (Wave ${state.wave}/${state.maxWaves})" else "Defeat (Wave ${state.wave}/${state.maxWaves})"}")
                                    appendLine("Score: ${state.score}  |  Kills: ${state.kills}  |  Time: ${state.elapsedSeconds.roundToInt()}s")
                                    appendLine("Configured iLvl: ${state.lootItemLevel}  |  Magic Find: +${state.magicFindPercent.roundToInt()}%")
                                    appendLine("Total Drops Looted: ${state.collectedLoot.size}")
                                    if (best != null) {
                                        appendLine()
                                        appendLine("Best Drop: ${best.name} (${best.rarity.label} ${best.slot}, Chase ${best.chaseScore}/100)")
                                        best.affixes.forEach { appendLine("• [${it.tierLabel}] ${it.statText}") }
                                    }
                                }.trim()
                                onLogRunToVault(
                                    VaultDraft(
                                        title = "Arena Run: ${if (isWin) "Victory" else "Wave ${state.wave}"} · ${state.score} pts",
                                        phase = KnowledgePhase.ENDGAME,
                                        category = KnowledgeCategory.COMBAT,
                                        promptText = "Playable 2.5D Arena run telemetry (Lv ${state.lootItemLevel})",
                                        content = body,
                                        inspirationTags = listOf("Arena Run", if (isWin) "Victory" else "Playtest", "2.5D"),
                                        sourceType = KnowledgeSource.MANUAL
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("arena_log_run_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Log Run")
                        }

                        Button(
                            onClick = { state = ArenaState.initial(playerLevel, magicFindPercent) },
                            colors = ButtonDefaults.buttonColors(containerColor = amber, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("arena_replay_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play Again")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillPadButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    cooldownRemaining: Float,
    cooldownMax: Float,
    sizeDp: Int,
    tag: String,
    onClick: () -> Unit
) {
    val ready = cooldownRemaining <= 0.01f
    val progress = if (cooldownMax > 0f) (cooldownRemaining / cooldownMax).coerceIn(0f, 1f) else 0f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (ready) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .clickable(enabled = ready, onClick = onClick)
            .testTag(tag)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = if (ready) accent else accent.copy(alpha = 0.35f),
                style = Stroke(width = 3.dp.toPx())
            )
            if (!ready) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * (1f - progress),
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (ready) Color.White else accent.copy(alpha = 0.5f),
                modifier = Modifier.size((sizeDp * 0.36f).dp)
            )
            Text(
                text = if (ready) label else String.format("%.1f", cooldownRemaining),
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) Color.White else accent.copy(alpha = 0.75f)
            )
        }
    }
}

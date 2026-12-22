package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ForgeSoundSynth
import com.example.data.models.ArenaBoon
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.data.models.GemRules
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.ParticleColor
import com.example.data.models.RarityTier
import com.example.data.models.SkillGemId
import com.example.data.models.VaultDraft
import com.example.data.repository.GrindSimulatorEngine
import com.example.data.repository.InventoryRepository
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeTagPill
import com.example.ui.components.ItemArtBadge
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

/**
 * A circle on the arena floor becomes an oval that is this much wider than its radius times tileScaleX
 * (the square root of 2, from the isometric view). Using it everywhere keeps what you see equal to what hits.
 */
private const val GROUND_CIRCLE = 1.41421f

@Composable
fun ArenaScreen(
    playerLevel: Int,
    magicFindPercent: Float,
    onExit: () -> Unit,
    onLogRunToVault: (VaultDraft) -> Unit
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val inventoryRepo = remember(context) { InventoryRepository(context.applicationContext) }
    var state by remember {
        val savedLoadout = inventoryRepo.load()
        mutableStateOf(ArenaState.initial(savedLoadout.heroLevel, magicFindPercent, savedLoadout))
    }
    var inventoryOpen by remember { mutableStateOf(false) }
    var adminOpen by remember { mutableStateOf(false) }
    var gemsOpen by remember { mutableStateOf(false) }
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

    // Play synthesized combat SFX or rarity loot chimes
    LaunchedEffect(state.soundEvent?.id, soundEnabled) {
        val evt = state.soundEvent
        if (soundEnabled && evt != null && evt.id != lastSoundId) {
            lastSoundId = evt.id
            scope.launch {
                val sfx = evt.combatSfx
                if (sfx != null) ForgeSoundSynth.playCombatSfx(sfx)
                else ForgeSoundSynth.playLootCue(evt.rarity)
            }
        }
    }

    // Auto-save inventory, equipped gear, masteries, shards, and best score
    LaunchedEffect(state.backpack, state.equipped, state.shards, state.lootItemLevel, state.mightLevel, state.arcanaLevel, state.fortuneLevel, state.bestScore, state.player.level, state.gems) {
        inventoryRepo.save(state.toLoadout())
    }

    // 60fps simulation loop (pauses cleanly while Bag/Admin sheets are open)
    val paused = inventoryOpen || adminOpen || gemsOpen
    LaunchedEffect(state.phase, paused) {
        if (state.phase != ArenaPhase.PLAYING || paused) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (prevNanos == 0L) {
                    prevNanos = nanos
                    return@withFrameNanos
                }
                val dt = (nanos - prevNanos) / 1_000_000_000f
                prevNanos = nanos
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

            // Dungeon-themed environment, beveled flagstones, rotating rune circle, & 4 animated corner braziers
            val dungeonAccent = Color(state.dungeon.accentHex)
            val dungeonSecondary = Color(state.dungeon.secondaryHex)
            val dungeonFloor = Color(state.dungeon.floorHex)
            val dungeonFloorCenter = Color(state.dungeon.floorCenterHex)
            drawArenaEnvironment(
                cx = cx,
                cy = cy,
                w = w,
                h = h,
                tileScaleX = tileScaleX,
                tileScaleY = tileScaleY,
                elapsed = state.elapsedSeconds,
                dungeonAccent = dungeonAccent,
                dungeonSecondary = dungeonSecondary,
                dungeonFloor = dungeonFloor,
                dungeonFloorCenter = dungeonFloorCenter,
                bgColor = bgColor,
                surfaceColor = surfaceColor,
                iso = ::iso
            )

            // Expanding boss slam telegraphs
            state.enemies.filter { it.telegraphTimer > 0f }.forEach { boss ->
                val center = iso(boss.x, boss.y)
                val rx = boss.telegraphRadius * tileScaleX * GROUND_CIRCLE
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

            // Voidcaller Rift Singularities (pull vortex rings)
            state.voidRifts.forEach { rift ->
                val center = iso(rift.x, rift.y)
                val alpha = (rift.life / rift.maxLife).coerceIn(0f, 1f)
                val rx = rift.radius * tileScaleX * GROUND_CIRCLE
                val ry = rx * 0.56f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.78f * alpha), violet.copy(alpha = 0.55f * alpha), Color.Transparent),
                        center = center,
                        radius = rx
                    ),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                drawOval(
                    color = violet.copy(alpha = 0.9f * alpha),
                    topLeft = Offset(center.x - rx * 0.65f, center.y - ry * 0.65f),
                    size = Size(rx * 1.3f, ry * 1.3f),
                    style = Stroke(width = 3.5f)
                )
            }

            // Flame Wave rolls over the floor, under the characters
            state.flameWaves.forEach { wave ->
                val dx = cos(wave.angleRad)
                val dy = sin(wave.angleRad)
                drawFlameWave(
                    center = iso(wave.x, wave.y),
                    screenAngleDeg = Math.toDegrees(atan2((dx + dy).toDouble(), (dx - dy).toDouble())).toFloat(),
                    radiusPx = wave.range * tileScaleX * GROUND_CIRCLE,
                    progress = 1f - (wave.life / wave.maxLife).coerceIn(0f, 1f)
                )
            }

            // Slash arcs & nova rings (color-coded by element / Legendary)
            state.slashArcs.forEach { arc ->
                val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
                val center = iso(arc.x, arc.y)
                val r = arc.range * tileScaleX * GROUND_CIRCLE
                val arcColor = when (arc.colorKey) {
                    ParticleColor.FROST -> Color(0xFF4CC9FF)
                    ParticleColor.VIOLET -> violet
                    ParticleColor.DANGER -> danger
                    ParticleColor.CYAN -> cyan
                    ParticleColor.CRIMSON -> Color(0xFFFF4B62)
                    ParticleColor.GOLD -> gold
                    ParticleColor.EMBER -> amber
                }
                if (arc.isNova) {
                    drawOval(
                        color = arcColor.copy(alpha = alpha * 0.88f),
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
                        color = (if (arc.colorKey == ParticleColor.EMBER) gold else arcColor).copy(alpha = alpha * 0.92f),
                        startAngle = screenAngleDeg - 62f,
                        sweepAngle = 124f,
                        useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r * 0.56f),
                        size = Size(r * 2f, r * 1.12f),
                        style = Stroke(width = 16f * alpha, cap = StrokeCap.Round)
                    )
                }
            }

            // Depth-sorted entities (player, enemies, ground loot)
            val renderItems = mutableListOf<Pair<Float, DrawScope.() -> Unit>>()

            // Ground Loot with tapered light pillars, shimmering sparks, gem relics & nameplates
            state.groundLoot.forEach { drop ->
                val depth = drop.x + drop.y
                val col = rarityPalette[drop.item.rarity] ?: rarityCommon
                val isLeg = drop.item.rarity == RarityTier.MYTHIC
                renderItems.add(depth to {
                    val pos = iso(drop.x, drop.y)
                    drawArenaLootDrop(
                        pos = pos,
                        col = col,
                        gold = gold,
                        rarity = drop.item.rarity,
                        age = drop.age
                    )

                    // Floating item nameplate near the drop
                    val label = drop.item.name.take(20)
                    textPaint.textSize = if (isLeg) 25f else 21f
                    val tw = textPaint.measureText(label) + 18f
                    val th = if (isLeg) 30f else 25f
                    val ly = pos.y - (if (isLeg) 62f else 42f)
                    drawRoundRect(
                        color = Color(0xE00E111A),
                        topLeft = Offset(pos.x - tw * 0.5f, ly - th + 6f),
                        size = Size(tw, th),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = col.copy(alpha = 0.9f),
                        topLeft = Offset(pos.x - tw * 0.5f, ly - th + 6f),
                        size = Size(tw, th),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f),
                        style = Stroke(width = if (isLeg) 2.5f else 1.5f)
                    )
                    textPaint.color = col.toArgb()
                    drawContext.canvas.nativeCanvas.drawText(label, pos.x, ly, textPaint)
                })
            }

            // Distinct dark-fantasy enemy silhouettes
            state.enemies.forEach { e ->
                val depth = e.x + e.y
                renderItems.add(depth to {
                    drawArenaEnemy(
                        pos = iso(e.x, e.y),
                        e = e,
                        radPx = e.type.radius * tileScaleX * 1.1f,
                        amber = amber,
                        cyan = cyan,
                        violet = violet,
                        gold = gold,
                        danger = danger
                    )
                    if (e.burnTimer > 0f) {
                        drawBurning(iso(e.x, e.y), e.type.radius * tileScaleX * 1.1f, state.elapsedSeconds + e.id * 0.37f)
                    }
                })
            }

            // Hero with flowing cape, horned helm, equipped weapon & Bladestorm dual axes
            val p = state.player
            renderItems.add((p.x + p.y) to {
                drawArenaHero(
                    pos = iso(p.x, p.y),
                    p = p,
                    pr = 0.085f * tileScaleX * 1.05f,
                    tileScaleX = tileScaleX,
                    elapsed = state.elapsedSeconds,
                    amber = amber,
                    cyan = cyan,
                    gold = gold,
                    danger = danger
                )
            })

            renderItems.sortedBy { it.first }.forEach { it.second.invoke(this) }

            // Stormkeeper jagged lightning arcs
            state.lightningArcs.forEach { bolt ->
                val a = (bolt.life / bolt.maxLife).coerceIn(0f, 1f)
                val s1 = iso(bolt.x1, bolt.y1)
                val s2 = iso(bolt.x2, bolt.y2)
                val mid = Offset((s1.x + s2.x) * 0.5f + (Random.nextFloat() - 0.5f) * 26f, (s1.y + s2.y) * 0.5f - 18f)
                val path = Path().apply {
                    moveTo(s1.x, s1.y - 16f)
                    lineTo(mid.x, mid.y)
                    lineTo(s2.x, s2.y - 16f)
                }
                drawPath(path, color = cyan.copy(alpha = a), style = Stroke(width = 6f * a, cap = StrokeCap.Round))
                drawPath(path, color = Color.White.copy(alpha = a), style = Stroke(width = 2.5f * a, cap = StrokeCap.Round))
            }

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
                    ParticleColor.FROST -> Color(0xFF4CC9FF)
                    ParticleColor.CRIMSON -> Color(0xFFFF4B62)
                }
                drawCircle(pc.copy(alpha = a), radius = pt.sizeDp.dp.toPx() * a, center = Offset(pos.x, pos.y - 8f))
            }

            // Floating Combat & Loot Texts
            state.floatingTexts.forEach { ft ->
                val pos = iso(ft.x, ft.y)
                val a = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                textPaint.textSize = when {
                    ft.isLegendaryProc -> 36f
                    ft.isCrit -> 38f
                    else -> 26f
                }
                val col = when {
                    ft.isLoot && ft.lootRarity != null -> rarityPalette[ft.lootRarity] ?: gold
                    ft.isLegendaryProc -> Color(0xFFFFD147)
                    ft.isCrit -> gold
                    ft.isHeal -> success
                    ft.text.startsWith("-") -> danger
                    else -> Color.White
                }
                textPaint.color = col.copy(alpha = a).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ft.text, pos.x, pos.y - 26f, textPaint)
            }

            // Atmospheric screen vignette + pulsing crimson Low-HP warning
            drawArenaVignette(w, h)
            if (state.phase == ArenaPhase.PLAYING && state.player.hp > 0f && state.player.hp / state.player.maxHp < 0.30f) {
                val pulse = 0.22f + 0.16f * sin(state.elapsedSeconds * 7.5f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, danger.copy(alpha = pulse)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.62f
                    ),
                    size = Size(w, h)
                )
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
                    ForgeTagPill(state.dungeon.shortName.uppercase(), Color(state.dungeon.accentHex))
                    ForgeTagPill("W${state.wave}/${state.maxWaves}", amber)
                    ForgeTagPill("LV ${state.player.level}", cyan)
                    if (state.comboCount >= 2) {
                        ForgeTagPill("${state.comboCount}x COMBO", gold)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { inventoryOpen = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceColor.copy(alpha = 0.84f))
                            .testTag("arena_bag_button")
                    ) {
                        Icon(Icons.Rounded.Checkroom, contentDescription = "Open Inventory & Equipment", tint = gold)
                    }
                    IconButton(
                        onClick = { adminOpen = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceColor.copy(alpha = 0.84f))
                            .testTag("arena_admin_button")
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = "Open Admin Tools", tint = cyan)
                    }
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

            // Compact HP + XP Bars + Weapon DMG readout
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
                Column(modifier = Modifier.weight(0.75f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("DMG ${state.player.weaponMinDamage}–${state.player.weaponMaxDamage}", style = MaterialTheme.typography.labelSmall, color = gold)
                        Text("BAG ${state.backpack.size}", style = MaterialTheme.typography.labelSmall, color = cyan)
                    }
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

            // Legendary Proc Banner / Wave Banner / Loot Pickup Toast
            if (state.activeBannerTimer > 0f && !state.activeBannerText.isNullOrBlank()) {
                Surface(
                    color = Color(0xE62B1206),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, gold),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = state.activeBannerText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = gold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            } else if (state.waveBannerTimer > 0f) {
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
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (state.wave == 1 && state.elapsedSeconds < 12f) {
                    Text(
                        text = "Drag anywhere to move",
                        style = MaterialTheme.typography.labelSmall,
                        color = forge.mutedText
                    )
                }
                GemMenuButton(
                    hasNew = GemRules.hasSomethingToPlace(state.gems, state.player.level),
                    onClick = { gemsOpen = true }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                SkillPadButton(
                    label = "Dash",
                    iconRes = R.drawable.gem_dash,
                    accent = violet,
                    cooldownRemaining = state.player.dashCd,
                    cooldownMax = state.player.dashMaxCd / state.player.attackSpeedMult.coerceAtLeast(1f),
                    sizeDp = 58,
                    tag = "arena_skill_dash",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        state = ArenaEngine.triggerDash(state, (joyX + joyY), (joyY - joyX))
                    }
                )
                // The first skill sits closest to the thumb
                state.gems.skills.reversed().forEach { skill ->
                    val p = state.player
                    val first = skill == state.gems.skills.first()
                    val (left, max) = when (skill) {
                        SkillGemId.CLEAVE -> p.cleaveCd to p.cleaveMaxCd
                        SkillGemId.BOLT -> p.boltCd to p.boltMaxCd
                        SkillGemId.FLAME_WAVE -> p.flameCd to p.flameMaxCd
                    }
                    SkillPadButton(
                        label = skill.shortLabel(),
                        iconRes = skill.iconRes(),
                        accent = when (skill) {
                            SkillGemId.CLEAVE -> amber
                            SkillGemId.BOLT -> cyan
                            SkillGemId.FLAME_WAVE -> danger
                        },
                        cooldownRemaining = left,
                        cooldownMax = max / p.attackSpeedMult.coerceAtLeast(1f),
                        sizeDp = if (first) 74 else 62,
                        tag = "arena_skill_${skill.name.lowercase()}",
                        onClick = {
                            haptics.performHapticFeedback(if (first) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                            state = ArenaEngine.castSkill(state, skill)
                        }
                    )
                }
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
                    val newGems = GemRules.unlockedAt(state.player.level)
                    if (newGems.isNotEmpty()) {
                        Text(
                            text = "New gem: ${newGems.joinToString(" and ")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = cyan
                        )
                    }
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
                        text = "Score ${state.score} (Best ${state.bestScore})  ·  ${state.kills} Defeated  ·  ${state.collectedLoot.size} Drops  ·  ${state.elapsedSeconds.roundToInt()}s",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cyan
                    )
                    if (best != null) {
                        Spacer(Modifier.height(10.dp))
                        val bc = rarityColorFor(best.rarity)
                        Surface(
                            color = bc.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, bc.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ItemArtBadge(item = best, size = 56.dp)
                                Column {
                                    Text("BEST DROP · ${best.rarity.label.uppercase()} (iLvl ${best.itemLevel})", style = MaterialTheme.typography.labelSmall, color = bc)
                                    Text(best.name, style = MaterialTheme.typography.titleMedium, color = bc)
                                    Text("${best.slot} · Chase ${best.chaseScore}/100", style = MaterialTheme.typography.bodySmall, color = forge.mutedText)
                                }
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
                            onClick = { state = ArenaState.initial(state.lootItemLevel, state.magicFindPercent, state.toLoadout(), state.dungeon) },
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

        // Inventory, Equipment & Forge Crafting Sheet
        if (inventoryOpen) {
            ArenaInventorySheet(
                state = state,
                onDismiss = { inventoryOpen = false },
                onEquip = { itemId -> state = ArenaEngine.equipItem(state, itemId) },
                onUnequip = { slot -> state = ArenaEngine.unequipSlot(state, slot) },
                onSalvage = { itemId -> state = ArenaEngine.salvageItem(state, itemId) },
                onEquipBest = { state = ArenaEngine.equipBestGear(state) },
                onReforge = { itemId -> state = ArenaEngine.reforgeItem(state, itemId) },
                onTemper = { itemId -> state = ArenaEngine.temperItem(state, itemId) },
                onUpgradeRarity = { itemId -> state = ArenaEngine.upgradeItemRarity(state, itemId) },
                onCraftSlot = { slot -> state = ArenaEngine.craftItemForSlot(state, slot) },
                onUpgradeMastery = { kind -> state = ArenaEngine.upgradeMastery(state, kind) },
                onLogItemToVault = { item ->
                    inventoryOpen = false
                    val body = buildString {
                        appendLine("Slot: ${item.slot}  |  Rarity: ${item.rarity.label}  |  iLvl: ${item.itemLevel}  |  Power: ${item.itemPower}")
                        appendLine("Primary: ${item.baseStat}")
                        if (!item.stats.isEmpty()) {
                            appendLine("Attributes: STR +${item.stats.strength}, INT +${item.stats.intelligence}, DEX +${item.stats.dexterity}, VIT +${item.stats.vitality}, HASTE +${item.stats.haste}")
                        }
                        if (!item.legendaryEffectName.isNullOrBlank()) {
                            appendLine("Legendary Effect (${item.legendaryEffectName}): ${item.legendaryEffectDesc.orEmpty()}")
                        }
                    }.trim()
                    onLogRunToVault(
                        VaultDraft(
                            title = "${item.rarity.label}: ${item.name}",
                            phase = KnowledgePhase.ENDGAME,
                            category = KnowledgeCategory.LOOT,
                            promptText = "Equipped/looted item snapshot from Emberforge Arena",
                            content = body,
                            inspirationTags = listOf(item.rarity.label, item.slot, "Loot"),
                            sourceType = KnowledgeSource.MANUAL
                        )
                    )
                }
            )
        }

        // Skill & support gems
        if (gemsOpen) {
            ArenaGemSheet(
                gems = state.gems,
                level = state.player.level,
                onDismiss = { gemsOpen = false },
                onToggleSkill = { skill -> state = ArenaEngine.toggleSkillGem(state, skill) },
                onToggleSupport = { skill, support -> state = ArenaEngine.toggleSupportGem(state, skill, support) }
            )
        }

        // Admin Item Browser & Test Sheet
        if (adminOpen) {
            ArenaAdminSheet(
                state = state,
                onDismiss = { adminOpen = false },
                onGrantLegendary = { legId, equipNow ->
                    val rolled = GrindSimulatorEngine.rollLegendary(legId, state.lootItemLevel)
                    state = ArenaEngine.grantItem(state, rolled, autoEquip = equipNow)
                },
                onRollCustomItem = { rarity, slot ->
                    val rolled = GrindSimulatorEngine.rollSpecific(rarity, slot, state.lootItemLevel)
                    state = ArenaEngine.grantItem(state, rolled, autoEquip = false)
                },
                onLootLevelChange = { lvl -> state = ArenaEngine.setLootLevel(state, lvl) },
                onMagicFindChange = { mf -> state = ArenaEngine.setMagicFind(state, mf) },
                onSelectDungeon = { d -> state = ArenaEngine.switchDungeon(state, d) },
                onTriggerBladestorm = { state = ArenaEngine.triggerBladestormNow(state) },
                onSpawnLootShower = { state = ArenaEngine.spawnLootShower(state, 5) },
                onSpawnBoss = { state = ArenaEngine.spawnBossNow(state) },
                onClearBag = { state = ArenaEngine.clearBackpack(state) }
            )
        }
    }
}

@Composable
private fun SkillPadButton(
    label: String,
    @DrawableRes iconRes: Int,
    accent: Color,
    cooldownRemaining: Float,
    cooldownMax: Float,
    sizeDp: Int,
    tag: String,
    onClick: () -> Unit
) {
    val ready = cooldownRemaining <= 0.01f
    val fractionLeft = if (!ready && cooldownMax > 0f) (cooldownRemaining / cooldownMax).coerceIn(0f, 1f) else 0f

    // A short flash when the cooldown ends, softer for skills that come back several times a second
    val flash = remember { Animatable(0f) }
    var wasCooling by remember { mutableStateOf(false) }
    val flashPeak = if (cooldownMax < 1f) 0.4f else 1f
    LaunchedEffect(ready) {
        if (!ready) {
            wasCooling = true
            flash.snapTo(0f)
        } else if (wasCooling) {
            wasCooling = false
            flash.snapTo(flashPeak)
            flash.animateTo(0f, tween(durationMillis = 300))
        }
    }
    val textShadow = Shadow(color = Color.Black, offset = Offset(0f, 2f), blurRadius = 8f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF0B0C12))
            .clickable(enabled = ready, onClick = onClick)
            .testTag(tag)
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            alpha = if (ready) 1f else 0.7f,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSkillCooldown(accent = accent, fractionLeft = fractionLeft, flash = flash.value)
        }
        if (ready) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (sizeDp * 0.12f).dp)
            )
        } else {
            Text(
                text = String.format("%.1f", cooldownRemaining.coerceAtLeast(0.1f)),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (sizeDp * 0.28f).sp,
                    fontWeight = FontWeight.Bold,
                    shadow = textShadow
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPlayer
import com.example.data.models.LegendaryId
import com.example.data.models.RarityTier
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawArenaEnvironment(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    tileScaleX: Float,
    tileScaleY: Float,
    elapsed: Float,
    dungeonAccent: Color,
    dungeonSecondary: Color,
    dungeonFloor: Color,
    dungeonFloorCenter: Color,
    bgColor: Color,
    surfaceColor: Color,
    iso: (Float, Float) -> Offset
) {
    // Rich atmospheric dungeon backdrop glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                dungeonAccent.copy(alpha = 0.25f),
                dungeonSecondary.copy(alpha = 0.08f),
                bgColor
            ),
            center = Offset(cx, cy),
            radius = maxOf(w, h) * 0.72f
        )
    )

    val top = iso(-1f, -1f)
    val right = iso(1f, -1f)
    val bottom = iso(1f, 1f)
    val left = iso(-1f, 1f)

    // Deep sculpted stone pedestal cliff edges
    val cliffDepth = 34f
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
    drawPath(
        cliffLeft,
        brush = Brush.verticalGradient(
            colors = listOf(dungeonFloor.copy(alpha = 0.96f), Color(0xFF06070C)),
            startY = left.y,
            endY = bottom.y + cliffDepth
        )
    )
    drawPath(
        cliffRight,
        brush = Brush.verticalGradient(
            colors = listOf(surfaceColor.copy(alpha = 0.72f), Color(0xFF05060A)),
            startY = right.y,
            endY = bottom.y + cliffDepth
        )
    )
    // Vertical carved stone seams along the cliffs
    for (i in 1 until 6) {
        val f = i / 6f
        val lx = left.x + (bottom.x - left.x) * f
        val ly = left.y + (bottom.y - left.y) * f
        drawLine(dungeonAccent.copy(alpha = 0.14f), Offset(lx, ly), Offset(lx, ly + cliffDepth), strokeWidth = 1.5f)
        val rx = bottom.x + (right.x - bottom.x) * f
        val ry = bottom.y + (right.y - bottom.y) * f
        drawLine(dungeonAccent.copy(alpha = 0.18f), Offset(rx, ry), Offset(rx, ry + cliffDepth), strokeWidth = 1.5f)
    }

    // Main isometric stone floor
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
            colors = listOf(dungeonFloorCenter, dungeonFloor),
            center = Offset(cx, cy),
            radius = tileScaleX * 1.4f
        )
    )

    // Alternating beveled flagstones for tactile dark-fantasy floor depth
    val gridSteps = 8
    for (gx in 0 until gridSteps) {
        for (gy in 0 until gridSteps) {
            if ((gx + gy) % 2 == 0) {
                val x0 = -1f + (2f * gx) / gridSteps
                val y0 = -1f + (2f * gy) / gridSteps
                val x1 = -1f + (2f * (gx + 1)) / gridSteps
                val y1 = -1f + (2f * (gy + 1)) / gridSteps
                val tilePath = Path().apply {
                    val p0 = iso(x0, y0)
                    val p1 = iso(x1, y0)
                    val p2 = iso(x1, y1)
                    val p3 = iso(x0, y1)
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    close()
                }
                val tone = if ((gx * 7 + gy * 13) % 3 == 0) 0.09f else 0.045f
                drawPath(tilePath, color = Color.White.copy(alpha = tone))
            }
        }
    }

    // Fine stone mortar lines
    for (g in 1 until gridSteps) {
        val t = -1f + (2f * g) / gridSteps
        drawLine(dungeonAccent.copy(alpha = 0.14f), iso(t, -1f), iso(t, 1f), strokeWidth = 1.4f)
        drawLine(dungeonAccent.copy(alpha = 0.14f), iso(-1f, t), iso(1f, t), strokeWidth = 1.4f)
    }

    // Cracked magma/frost/void fissures radiating from the center altar
    val fissures = listOf(
        listOf(-0.18f to -0.14f, -0.36f to -0.22f, -0.52f to -0.18f),
        listOf(0.16f to -0.12f, 0.34f to -0.30f, 0.48f to -0.42f),
        listOf(0.15f to 0.16f, 0.32f to 0.28f, 0.56f to 0.30f),
        listOf(-0.14f to 0.18f, -0.30f to 0.38f, -0.44f to 0.52f)
    )
    fissures.forEachIndexed { idx, pts ->
        val p = Path().apply {
            val s = iso(pts[0].first, pts[0].second)
            moveTo(s.x, s.y)
            pts.drop(1).forEach { (fx, fy) ->
                val n = iso(fx, fy)
                lineTo(n.x, n.y)
            }
        }
        val glow = 0.22f + 0.10f * sin(elapsed * 2.2f + idx * 1.4f)
        drawPath(p, color = dungeonAccent.copy(alpha = glow), style = Stroke(width = 4.2f, cap = StrokeCap.Round))
        drawPath(p, color = dungeonSecondary.copy(alpha = glow * 1.25f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
    }

    // Glowing rotating center dungeon rune sanctum
    val runePulse = 0.72f + 0.28f * sin(elapsed * 2.4f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(dungeonAccent.copy(alpha = 0.22f * runePulse), Color.Transparent),
            center = Offset(cx, cy),
            radius = tileScaleX * 0.38f
        ),
        topLeft = Offset(cx - tileScaleX * 0.38f, cy - tileScaleY * 0.38f),
        size = Size(tileScaleX * 0.76f, tileScaleY * 0.76f)
    )
    drawOval(
        color = dungeonAccent.copy(alpha = 0.52f * runePulse),
        topLeft = Offset(cx - tileScaleX * 0.28f, cy - tileScaleY * 0.28f),
        size = Size(tileScaleX * 0.56f, tileScaleY * 0.56f),
        style = Stroke(width = 2.6f)
    )
    drawOval(
        color = dungeonSecondary.copy(alpha = 0.35f * runePulse),
        topLeft = Offset(cx - tileScaleX * 0.21f, cy - tileScaleY * 0.21f),
        size = Size(tileScaleX * 0.42f, tileScaleY * 0.42f),
        style = Stroke(width = 1.5f)
    )
    // Rotating rune ticks around the sanctum circle
    for (r in 0 until 8) {
        val ang = elapsed * 0.35f + r * (Math.PI.toFloat() / 4f)
        val rx0 = cx + cos(ang) * tileScaleX * 0.21f
        val ry0 = cy + sin(ang) * tileScaleY * 0.21f
        val rx1 = cx + cos(ang) * tileScaleX * 0.275f
        val ry1 = cy + sin(ang) * tileScaleY * 0.275f
        drawLine(
            color = dungeonSecondary.copy(alpha = 0.55f * runePulse),
            start = Offset(rx0, ry0),
            end = Offset(rx1, ry1),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
    }

    // Outer metallic arena trim
    drawPath(floorPath, color = dungeonAccent.copy(alpha = 0.78f), style = Stroke(width = 3.8f))

    // 4 Corner Sanctuary Braziers casting dynamic light pools
    val corners = listOf(-0.92f to -0.92f, 0.92f to -0.92f, 0.92f to 0.92f, -0.92f to 0.92f)
    corners.forEachIndexed { idx, (bx, by) ->
        val pos = iso(bx, by)
        val flicker = 0.85f + 0.15f * sin(elapsed * 9.5f + idx * 2.1f)
        // Floor light pool
        val poolR = tileScaleX * 0.24f * flicker
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(dungeonAccent.copy(alpha = 0.28f), Color.Transparent),
                center = pos,
                radius = poolR
            ),
            topLeft = Offset(pos.x - poolR, pos.y - poolR * 0.54f),
            size = Size(poolR * 2f, poolR * 1.08f)
        )
        // Pedestal base
        drawOval(
            color = Color(0xFF0A0C12),
            topLeft = Offset(pos.x - 14f, pos.y - 6f),
            size = Size(28f, 12f)
        )
        drawRect(
            color = Color(0xFF282D3B),
            topLeft = Offset(pos.x - 8f, pos.y - 26f),
            size = Size(16f, 24f)
        )
        // Iron bowl rim
        drawOval(
            color = Color(0xFF42485B),
            topLeft = Offset(pos.x - 13f, pos.y - 31f),
            size = Size(26f, 11f)
        )
        // Animated flickering flame tongue
        val flameH = 22f * flicker
        val sway = sin(elapsed * 7.2f + idx * 1.7f) * 3.5f
        val outerFlame = Path().apply {
            moveTo(pos.x - 9f, pos.y - 27f)
            quadraticTo(pos.x - 4f, pos.y - 27f - flameH * 0.7f, pos.x + sway, pos.y - 27f - flameH)
            quadraticTo(pos.x + 6f, pos.y - 27f - flameH * 0.7f, pos.x + 9f, pos.y - 27f)
            close()
        }
        drawPath(outerFlame, color = dungeonAccent.copy(alpha = 0.92f))
        val innerFlame = Path().apply {
            moveTo(pos.x - 4.5f, pos.y - 27f)
            quadraticTo(pos.x, pos.y - 27f - flameH * 0.55f, pos.x + sway * 0.6f, pos.y - 27f - flameH * 0.68f)
            quadraticTo(pos.x + 3f, pos.y - 27f - flameH * 0.48f, pos.x + 4.5f, pos.y - 27f)
            close()
        }
        drawPath(innerFlame, color = Color.White.copy(alpha = 0.9f))
    }

    // Drifting ambient atmospheric embers / frost crystals / void motes
    for (m in 0 until 12) {
        val mx = cx + cos(m * 0.8f + elapsed * 0.28f) * tileScaleX * (0.45f + (m % 4) * 0.14f)
        val my = cy + sin(m * 1.1f + elapsed * 0.36f) * tileScaleY * 0.85f - ((elapsed * 18f + m * 22f) % 72f)
        val moteAlpha = 0.22f + 0.2f * sin(elapsed * 3.2f + m)
        drawCircle(
            color = (if (m % 2 == 0) dungeonAccent else dungeonSecondary).copy(alpha = moteAlpha),
            radius = if (m % 3 == 0) 3.8f else 2.4f,
            center = Offset(mx, my)
        )
    }
}

internal fun DrawScope.drawArenaLootDrop(
    pos: Offset,
    col: Color,
    gold: Color,
    rarity: RarityTier,
    age: Float
) {
    val tier = rarity.ordinal
    val isLeg = rarity == RarityTier.MYTHIC
    val isEpic = rarity == RarityTier.UNIQUE
    val pulse = 0.9f + 0.1f * sin(age * (if (isLeg) 7f else 4.5f))

    // Rarity ladder: every step is clearly taller and wider. Common is only a small glint.
    val beamH: Float
    val glowHalfW: Float
    val coreW: Float
    val ringR: Float
    val gemR: Float
    when (rarity) {
        RarityTier.COMMON -> { beamH = 28f; glowHalfW = 9f; coreW = 1.6f; ringR = 0f; gemR = 5f }
        RarityTier.MAGIC -> { beamH = 110f; glowHalfW = 14f; coreW = 2.4f; ringR = 15f; gemR = 7f }
        RarityTier.RARE -> { beamH = 190f; glowHalfW = 21f; coreW = 3.2f; ringR = 22f; gemR = 8f }
        RarityTier.UNIQUE -> { beamH = 290f; glowHalfW = 30f; coreW = 4.2f; ringR = 31f; gemR = 9.5f }
        RarityTier.MYTHIC -> { beamH = 420f; glowHalfW = 42f; coreW = 5.6f; ringR = 43f; gemR = 11f }
    }

    // Ground ring, squashed like the rest of the isometric floor
    if (ringR > 0f) {
        val ringTopLeft = Offset(pos.x - ringR, pos.y - ringR * 0.56f)
        val ringSize = Size(ringR * 2f, ringR * 1.12f)
        drawOval(color = col.copy(alpha = 0.3f * pulse), topLeft = ringTopLeft, size = ringSize)
        drawOval(
            color = col.copy(alpha = 0.85f * pulse),
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(width = if (isLeg) 3f else 2f)
        )
        // Epic and Legendary send a slow ripple outward
        if (isLeg || isEpic) {
            val ripple = (age * 0.8f) % 1f
            val rr = ringR * (0.5f + 0.9f * ripple)
            drawOval(
                color = (if (isLeg) gold else col).copy(alpha = 0.6f * (1f - ripple)),
                topLeft = Offset(pos.x - rr, pos.y - rr * 0.56f),
                size = Size(rr * 2f, rr * 1.12f),
                style = Stroke(width = 1.8f)
            )
        }
    }

    // Outer glow: one radial gradient squeezed sideways, so the sides and the top both fade out softly
    scale(scaleX = glowHalfW / beamH, scaleY = 1f, pivot = pos) {
        drawRect(
            brush = Brush.radialGradient(
                0f to col.copy(alpha = 0.62f * pulse),
                0.3f to col.copy(alpha = 0.34f * pulse),
                0.65f to col.copy(alpha = 0.12f * pulse),
                1f to col.copy(alpha = 0f),
                center = pos,
                radius = beamH
            ),
            topLeft = Offset(pos.x - beamH, pos.y - beamH),
            size = Size(beamH * 2f, beamH)
        )
    }

    // Thin bright core, strongest at the ground and faint higher up where damage numbers float
    val coreH = beamH * 0.88f
    val core = Path().apply {
        moveTo(pos.x - coreW * 0.5f, pos.y)
        lineTo(pos.x, pos.y - coreH)
        lineTo(pos.x + coreW * 0.5f, pos.y)
        close()
    }
    drawPath(
        path = core,
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0f),
            0.6f to Color.White.copy(alpha = 0.42f * pulse),
            1f to Color.White.copy(alpha = (if (tier == 0) 0.6f else 0.95f) * pulse),
            startY = pos.y - coreH,
            endY = pos.y
        )
    )

    // Rising sparks for Epic & Legendary drops
    if (isLeg || isEpic) {
        val count = if (isLeg) 4 else 2
        for (i in 0 until count) {
            val t = (age * 0.7f + i / count.toFloat()) % 1f
            drawCircle(
                color = (if (i % 2 == 0) Color.White else gold).copy(alpha = 1f - t),
                radius = if (isLeg) 2.8f else 2f,
                center = Offset(
                    pos.x + sin(age * 3f + i * 2.2f) * glowHalfW * 0.4f,
                    pos.y - t * beamH * 0.8f
                )
            )
        }
    }

    // Faceted hovering relic diamond at ground drop anchor
    val cy = pos.y - (if (tier == 0) 6f else 10f) + sin(age * 4.5f) * (if (tier == 0) 1.5f else 3.5f)
    val gem = Path().apply {
        moveTo(pos.x, cy - gemR)
        lineTo(pos.x + gemR * 0.8f, cy)
        lineTo(pos.x, cy + gemR)
        lineTo(pos.x - gemR * 0.8f, cy)
        close()
    }
    drawPath(gem, color = col)
    drawPath(gem, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = if (isLeg) 2f else 1.2f))
    if (isLeg) {
        drawCircle(color = Color.White, radius = 3.5f, center = Offset(pos.x, cy))
    }
}

private val flameTongueHeights = floatArrayOf(1f, 0.82f, 1.1f, 0.76f, 1.04f, 0.88f, 1.12f, 0.8f, 0.96f)

/** Fills [path] with a curved band whose outer edge is a row of flame tongues that all hook the same way. */
private fun buildFlameBand(
    path: Path,
    center: Offset,
    angleDeg: Float,
    halfAngleDeg: Float,
    innerR: Float,
    outerR: Float,
    tongueH: Float
) {
    val n = flameTongueHeights.size
    val degToRad = Math.PI.toFloat() / 180f
    val start = (angleDeg - halfAngleDeg) * degToRad
    val step = 2f * halfAngleDeg * degToRad / n
    fun px(a: Float, r: Float) = center.x + cos(a) * r
    fun py(a: Float, r: Float) = center.y + sin(a) * r

    path.reset()
    path.moveTo(px(start, innerR), py(start, innerR))
    path.lineTo(px(start, outerR), py(start, outerR))
    for (i in 0 until n) {
        val a = start + i * step
        val u = (i + 0.5f) / n
        val th = tongueH * flameTongueHeights[i] * (0.55f + 0.45f * sin(u * Math.PI.toFloat()))
        path.quadraticTo(
            px(a + step * 0.1f, outerR + th * 0.75f), py(a + step * 0.1f, outerR + th * 0.75f),
            px(a + step * 0.72f, outerR + th), py(a + step * 0.72f, outerR + th)
        )
        path.quadraticTo(
            px(a + step * 0.66f, outerR + th * 0.3f), py(a + step * 0.66f, outerR + th * 0.3f),
            px(a + step, outerR), py(a + step, outerR)
        )
    }
    for (i in n downTo 0) {
        val a = start + i * step
        path.lineTo(px(a, innerR), py(a, innerR))
    }
    path.close()
}

// screenAngleDeg is the angle BEFORE the vertical squash: x = center.x + cos(a) * r, y = center.y + sin(a) * r * 0.56f, with a from screenAngleDeg - 50 to screenAngleDeg + 50.
internal fun DrawScope.drawFlameWave(center: Offset, screenAngleDeg: Float, radiusPx: Float, progress: Float) {
    val p = progress.coerceIn(0f, 1f)
    if (p >= 1f || radiusPx <= 0f) return
    val eased = 1f - (1f - p) * (1f - p)
    val fade = if (p < 0.55f) 1f else (1f - p) / 0.45f
    val front = radiusPx * (0.25f + 0.63f * eased)
    val tongue = radiusPx * 0.12f
    // The tail lets go of the caster as the wave rolls out
    val back = front * (0.1f + 0.45f * p)
    val reach = front + tongue
    val path = Path()

    scale(scaleX = 1f, scaleY = 0.56f, pivot = center) {
        // Ember body: dark and see-through at the back, orange towards the front
        buildFlameBand(path, center, screenAngleDeg, 50f, back, front, tongue)
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                back / reach to Color(0xFF7A1805).copy(alpha = 0f),
                (back + (front - back) * 0.45f) / reach to Color(0xFFD63C0A).copy(alpha = 0.55f * fade),
                (back + (front - back) * 0.82f) / reach to Color(0xFFFF8A1F).copy(alpha = 0.9f * fade),
                front / reach to Color(0xFFFFB648).copy(alpha = 0.92f * fade),
                1f to Color(0xFFF0520F).copy(alpha = 0.7f * fade),
                center = center,
                radius = reach
            )
        )
        // Hot front edge
        buildFlameBand(path, center, screenAngleDeg, 46f, front - radiusPx * 0.10f, front - radiusPx * 0.02f, tongue * 0.55f)
        drawPath(path, color = Color(0xFFFFC65A).copy(alpha = 0.8f * fade))
        // Pale core
        buildFlameBand(path, center, screenAngleDeg, 42f, front - radiusPx * 0.055f, front - radiusPx * 0.025f, tongue * 0.32f)
        drawPath(path, color = Color(0xFFFFF4D0).copy(alpha = 0.95f * fade))
    }
}

/** Small flames on a burning enemy. Draw it right after the enemy. Five flat paths and no gradients, so 60 at once is fine. */
internal fun DrawScope.drawBurning(pos: Offset, radPx: Float, elapsed: Float) {
    // Position-based seed keeps neighbours out of step with each other
    val seed = pos.x * 0.037f + pos.y * 0.021f
    val path = Path()
    for (i in 0 until 3) {
        val middle = i == 1
        val phase = seed + i * 2.1f
        val flicker = 0.78f + 0.22f * sin(elapsed * 13f + phase * 1.7f)
        val flameH = radPx * (if (middle) 1.15f else 0.85f) * flicker
        val baseX = pos.x + (i - 1) * radPx * 0.52f
        val baseY = pos.y - radPx * (if (middle) 0.62f else 0.36f)
        val lean = sin(elapsed * 8f + phase) * radPx * 0.16f
        buildFlameTongue(path, baseX, baseY, flameH, radPx * 0.2f, lean)
        drawPath(path, color = Color(0xFFFF5E14).copy(alpha = 0.88f))
        if (i != 2) {
            buildFlameTongue(path, baseX, baseY, flameH * 0.55f, radPx * 0.1f, lean * 0.5f)
            drawPath(path, color = Color(0xFFFFE39A).copy(alpha = 0.95f))
        }
    }
}

private fun buildFlameTongue(path: Path, x: Float, y: Float, h: Float, halfW: Float, lean: Float) {
    path.reset()
    path.moveTo(x - halfW, y)
    path.quadraticTo(x - halfW * 0.9f, y - h * 0.5f, x + lean, y - h)
    path.quadraticTo(x + halfW * 1.1f, y - h * 0.4f, x + halfW, y)
    path.quadraticTo(x, y + halfW * 0.7f, x - halfW, y)
    path.close()
}

internal fun DrawScope.drawArenaEnemy(
    pos: Offset,
    e: ArenaEnemy,
    radPx: Float,
    amber: Color,
    cyan: Color,
    violet: Color,
    gold: Color,
    danger: Color
) {
    val bodyH = radPx * 1.48f
    val chilled = e.chillTimer > 0f
    val flash = e.hitFlash > 0f
    val fill = when {
        flash -> Color.White
        chilled -> Color(0xFF4CC9FF)
        e.type == ArenaEnemyType.BOSS -> Color(0xFF461D6E)
        e.type == ArenaEnemyType.BRUTE -> Color(0xFF7C3B1A)
        e.type == ArenaEnemyType.WARLOCK -> Color(0xFF154E63)
        else -> Color(0xFF8C1E2B)
    }
    val rim = when {
        flash -> Color.White
        chilled -> Color(0xFFB5F1FF)
        e.type == ArenaEnemyType.BOSS -> violet
        e.type == ArenaEnemyType.BRUTE -> amber
        e.type == ArenaEnemyType.WARLOCK -> cyan
        else -> danger
    }

    // Contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.54f),
        topLeft = Offset(pos.x - radPx * 1.05f, pos.y - radPx * 0.36f),
        size = Size(radPx * 2.1f, radPx * 0.72f)
    )

    when (e.type) {
        ArenaEnemyType.BOSS -> {
            // Ominous pulsing boss dread aura (blazing crimson/gold when Phase 2 Enraged!)
            val auraCol = if (e.enraged) Color(0xFFFF4B2B) else violet
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(auraCol.copy(alpha = if (e.enraged) 0.58f else 0.42f), Color.Transparent),
                    center = pos,
                    radius = radPx * (if (e.enraged) 2.05f else 1.7f)
                ),
                topLeft = Offset(pos.x - radPx * 1.9f, pos.y - radPx * 0.95f),
                size = Size(radPx * 3.8f, radPx * 1.9f)
            )
            if (e.enraged) {
                drawOval(
                    color = gold.copy(alpha = 0.72f),
                    topLeft = Offset(pos.x - radPx * 1.32f, pos.y - radPx * 0.52f),
                    size = Size(radPx * 2.64f, radPx * 1.04f),
                    style = Stroke(width = 2.8f)
                )
            }
            // Towering dark-iron greatsword silhouette
            drawLine(
                color = Color(0xFFCBD2E1),
                start = Offset(pos.x + radPx * 0.92f, pos.y - bodyH * 0.15f),
                end = Offset(pos.x + radPx * 1.38f, pos.y - bodyH * 1.25f),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            // Heavy armored torso
            val torso = Path().apply {
                moveTo(pos.x - radPx * 0.92f, pos.y - bodyH * 0.62f)
                lineTo(pos.x + radPx * 0.92f, pos.y - bodyH * 0.62f)
                lineTo(pos.x + radPx * 0.68f, pos.y)
                lineTo(pos.x - radPx * 0.68f, pos.y)
                close()
            }
            drawPath(torso, color = fill)
            drawPath(torso, color = rim, style = Stroke(width = 2.6f))
            // Massive spiked shoulder pauldrons
            drawOval(fill, Offset(pos.x - radPx * 1.1f, pos.y - bodyH * 0.92f), Size(radPx * 0.75f, radPx * 0.56f))
            drawOval(fill, Offset(pos.x + radPx * 0.35f, pos.y - bodyH * 0.92f), Size(radPx * 0.75f, radPx * 0.56f))
            // Glowing chest furnace core
            drawCircle(gold, radius = radPx * 0.18f, center = Offset(pos.x, pos.y - bodyH * 0.44f))
            // Horned Helm & floating golden crown
            drawCircle(Color(0xFF1F162B), radius = radPx * 0.42f, center = Offset(pos.x, pos.y - bodyH * 0.88f))
            val crown = Path().apply {
                moveTo(pos.x - radPx * 0.38f, pos.y - bodyH * 1.14f)
                lineTo(pos.x - radPx * 0.24f, pos.y - bodyH * 1.38f)
                lineTo(pos.x, pos.y - bodyH * 1.24f)
                lineTo(pos.x + radPx * 0.24f, pos.y - bodyH * 1.38f)
                lineTo(pos.x + radPx * 0.38f, pos.y - bodyH * 1.14f)
                close()
            }
            drawPath(crown, color = gold)
            // Blazing eyes
            drawCircle(Color(0xFFFFD147), radius = 3.8f, center = Offset(pos.x - radPx * 0.16f, pos.y - bodyH * 0.90f))
            drawCircle(Color(0xFFFFD147), radius = 3.8f, center = Offset(pos.x + radPx * 0.16f, pos.y - bodyH * 0.90f))
        }

        ArenaEnemyType.BRUTE -> {
            // Broad iron juggernaut body
            drawOval(fill, Offset(pos.x - radPx * 0.86f, pos.y - bodyH * 0.92f), Size(radPx * 1.72f, bodyH * 0.95f))
            drawOval(rim, Offset(pos.x - radPx * 0.86f, pos.y - bodyH * 0.92f), Size(radPx * 1.72f, bodyH * 0.95f), style = Stroke(2f))
            // Heavy warhammer silhouette
            drawLine(Color(0xFF8B93A7), Offset(pos.x - radPx * 0.85f, pos.y - bodyH * 0.28f), Offset(pos.x - radPx * 1.05f, pos.y - bodyH * 1.05f), strokeWidth = 4f)
            drawRect(Color(0xFF474E61), Offset(pos.x - radPx * 1.28f, pos.y - bodyH * 1.16f), Size(radPx * 0.56f, radPx * 0.30f))
            // Glowing visor eyes
            drawCircle(gold, radius = 3f, center = Offset(pos.x - radPx * 0.24f, pos.y - bodyH * 0.62f))
            drawCircle(gold, radius = 3f, center = Offset(pos.x + radPx * 0.24f, pos.y - bodyH * 0.62f))
        }

        ArenaEnemyType.WARLOCK -> {
            // Floating hooded cloak
            val cloak = Path().apply {
                moveTo(pos.x, pos.y - bodyH * 1.12f)
                lineTo(pos.x + radPx * 0.78f, pos.y - radPx * 0.12f)
                lineTo(pos.x - radPx * 0.78f, pos.y - radPx * 0.12f)
                close()
            }
            drawPath(cloak, color = fill)
            drawPath(cloak, color = rim, style = Stroke(1.8f))
            // Orbiting arcane energy orb
            drawCircle(cyan.copy(alpha = 0.45f), radius = radPx * 0.34f, center = Offset(pos.x + radPx * 0.82f, pos.y - bodyH * 0.68f))
            drawCircle(Color.White, radius = radPx * 0.16f, center = Offset(pos.x + radPx * 0.82f, pos.y - bodyH * 0.68f))
            // Glowing hood eyes
            drawCircle(Color(0xFF9DF7FF), radius = 2.6f, center = Offset(pos.x - radPx * 0.16f, pos.y - bodyH * 0.72f))
            drawCircle(Color(0xFF9DF7FF), radius = 2.6f, center = Offset(pos.x + radPx * 0.16f, pos.y - bodyH * 0.72f))
        }

        else -> {
            // Horned Swarm Fiend
            drawOval(fill, Offset(pos.x - radPx * 0.68f, pos.y - bodyH * 0.86f), Size(radPx * 1.36f, bodyH * 0.88f))
            drawOval(rim, Offset(pos.x - radPx * 0.68f, pos.y - bodyH * 0.86f), Size(radPx * 1.36f, bodyH * 0.88f), style = Stroke(1.6f))
            // Small curved horns
            drawLine(rim, Offset(pos.x - radPx * 0.38f, pos.y - bodyH * 0.78f), Offset(pos.x - radPx * 0.62f, pos.y - bodyH * 1.12f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(rim, Offset(pos.x + radPx * 0.38f, pos.y - bodyH * 0.78f), Offset(pos.x + radPx * 0.62f, pos.y - bodyH * 1.12f), strokeWidth = 3f, cap = StrokeCap.Round)
            // Burning fiend eyes
            drawCircle(Color(0xFFFFE066), radius = (radPx * 0.14f).coerceAtLeast(2.4f), center = Offset(pos.x - radPx * 0.22f, pos.y - bodyH * 0.56f))
            drawCircle(Color(0xFFFFE066), radius = (radPx * 0.14f).coerceAtLeast(2.4f), center = Offset(pos.x + radPx * 0.22f, pos.y - bodyH * 0.56f))
        }
    }

    // Crisp enemy HP bar
    if (e.hp < e.maxHp || e.type == ArenaEnemyType.BOSS) {
        val bw = if (e.type == ArenaEnemyType.BOSS) radPx * 2.4f else radPx * 1.75f
        val bx = pos.x - bw * 0.5f
        val by = pos.y - bodyH - (if (e.type == ArenaEnemyType.BOSS) radPx * 0.9f else 18f)
        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xCC090B11), Offset(bx - 1f, by - 1f), Size(bw + 2f, 8f))
        drawRect(if (e.type == ArenaEnemyType.BOSS) violet else danger, Offset(bx, by), Size(bw * frac, 6f))
    }
}

internal fun DrawScope.drawArenaHero(
    pos: Offset,
    p: ArenaPlayer,
    pr: Float,
    tileScaleX: Float,
    elapsed: Float,
    amber: Color,
    cyan: Color,
    gold: Color,
    danger: Color
) {
    val ph = pr * 1.82f

    // Hero footing aura
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                (if (p.bladestormTimer > 0f) Color(0xFFFF6A1A) else cyan).copy(alpha = if (p.invulnTimer > 0f) 0.52f else 0.26f),
                Color.Transparent
            ),
            center = pos,
            radius = pr * 1.75f
        ),
        topLeft = Offset(pos.x - pr * 1.75f, pos.y - pr * 0.7f),
        size = Size(pr * 3.5f, pr * 1.4f)
    )
    // Contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(pos.x - pr * 1.02f, pos.y - pr * 0.36f),
        size = Size(pr * 2.04f, pr * 0.72f)
    )

    // Enhanced Bladestorm VFX: fiery vortex + dual spinning two-handed magma axes!
    if (p.bladestormTimer > 0f) {
        val br = 0.48f * tileScaleX
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(gold.copy(alpha = 0.42f), Color(0xFFFF5511).copy(alpha = 0.28f), Color.Transparent),
                center = Offset(pos.x, pos.y - 10f),
                radius = br
            ),
            topLeft = Offset(pos.x - br, pos.y - br * 0.56f - 10f),
            size = Size(br * 2f, br * 1.12f)
        )
        val deg = Math.toDegrees(p.spinAngleRad.toDouble()).toFloat()
        repeat(2) { idx ->
            val start = deg + idx * 180f
            drawArc(
                color = if (idx == 0) gold else Color(0xFFFF5511),
                startAngle = start,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(pos.x - br * 0.92f, pos.y - br * 0.52f - 10f),
                size = Size(br * 1.84f, br * 1.04f),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
            // Twin spinning magma axe head silhouette
            val rad = Math.toRadians((start + 95f).toDouble())
            val ax = pos.x + cos(rad).toFloat() * br * 0.86f
            val ay = pos.y - 10f + sin(rad).toFloat() * br * 0.48f
            rotate(degrees = start + 115f, pivot = Offset(ax, ay)) {
                val blade = Path().apply {
                    moveTo(ax, ay - 14f)
                    lineTo(ax + 12f, ay - 2f)
                    lineTo(ax + 4f, ay + 12f)
                    lineTo(ax - 10f, ay + 2f)
                    close()
                }
                drawPath(blade, color = Color(0xFFFF7A29))
                drawPath(blade, color = Color.White, style = Stroke(2f))
            }
        }
    }

    // Bloodforged crimson heal ring
    if (p.crimsonPulseTimer > 0f) {
        val ca = (p.crimsonPulseTimer / 0.3f).coerceIn(0f, 1f)
        drawOval(
            color = Color(0xFFFF4B62).copy(alpha = 0.62f * ca),
            topLeft = Offset(pos.x - pr * 2.15f, pos.y - pr * 0.96f),
            size = Size(pr * 4.3f, pr * 1.92f),
            style = Stroke(width = 4.5f)
        )
    }

    // Flowing dark-fantasy cape
    val sway = sin(elapsed * 6.4f) * 5f
    val cape = Path().apply {
        moveTo(pos.x - pr * 0.48f, pos.y - ph * 0.72f)
        lineTo(pos.x + pr * 0.48f, pos.y - ph * 0.72f)
        lineTo(pos.x + pr * 0.72f + sway, pos.y - 2f)
        lineTo(pos.x - pr * 0.65f + sway * 0.8f, pos.y - 4f)
        close()
    }
    drawPath(cape, color = if (p.bladestormTimer > 0f) Color(0xFFD93B14) else Color(0xFF7B212D))

    // Equipped weapon in hand (Magma Reaver / Voidcaller / Steel Blade)
    val hasMagma = p.activeLegendaries.contains(LegendaryId.MAGMA_REAVER)
    val hasVoid = p.activeLegendaries.contains(LegendaryId.VOIDCALLER)
    val weaponTint = when {
        hasMagma -> Color(0xFFFF6A1A)
        hasVoid -> Color(0xFFA77BFF)
        else -> Color(0xFFD2DAE8)
    }
    val wTop = Offset(pos.x + pr * 1.15f, pos.y - ph * 1.08f)
    val wBase = Offset(pos.x + pr * 0.56f, pos.y - ph * 0.25f)
    drawLine(Color(0xFF3E312B), wBase, wTop, strokeWidth = 4.5f, cap = StrokeCap.Round)
    if (hasMagma) {
        val axeHead = Path().apply {
            moveTo(wTop.x - 10f, wTop.y - 4f)
            lineTo(wTop.x + 12f, wTop.y + 4f)
            lineTo(wTop.x + 4f, wTop.y + 18f)
            lineTo(wTop.x - 8f, wTop.y + 8f)
            close()
        }
        drawPath(axeHead, color = weaponTint)
        drawPath(axeHead, color = gold, style = Stroke(1.8f))
    } else if (hasVoid) {
        drawCircle(weaponTint.copy(alpha = 0.45f), radius = 12f, center = wTop)
        drawCircle(Color.White, radius = 4.5f, center = wTop)
    } else {
        drawLine(weaponTint, Offset(pos.x + pr * 0.72f, pos.y - ph * 0.48f), wTop, strokeWidth = 4f, cap = StrokeCap.Round)
    }

    // Armored torso & gold pauldrons
    val armorColor = when {
        p.bladestormTimer > 0f -> Color(0xFFFF5511)
        p.hurtFlash > 0f -> danger
        p.dashTimer > 0f -> cyan
        else -> Color(0xFF384158)
    }
    val torso = Path().apply {
        moveTo(pos.x - pr * 0.72f, pos.y - ph * 0.72f)
        lineTo(pos.x + pr * 0.72f, pos.y - ph * 0.72f)
        lineTo(pos.x + pr * 0.52f, pos.y - 4f)
        lineTo(pos.x - pr * 0.52f, pos.y - 4f)
        close()
    }
    drawPath(torso, color = armorColor)
    drawPath(torso, color = amber.copy(alpha = 0.85f), style = Stroke(2f))
    // Shoulder pauldrons
    drawOval(gold, Offset(pos.x - pr * 0.88f, pos.y - ph * 0.82f), Size(pr * 0.52f, pr * 0.42f))
    drawOval(gold, Offset(pos.x + pr * 0.36f, pos.y - ph * 0.82f), Size(pr * 0.52f, pr * 0.42f))

    // Horned Knight Helm & glowing visor
    val hasCrown = p.activeLegendaries.contains(LegendaryId.BLOODFORGED_CROWN)
    drawCircle(Color(0xFF202636), radius = pr * 0.42f, center = Offset(pos.x, pos.y - ph * 0.94f))
    drawCircle(if (hasCrown) Color(0xFFFF4B62) else gold, radius = pr * 0.42f, center = Offset(pos.x, pos.y - ph * 0.94f), style = Stroke(2f))
    // Horns
    drawLine(gold, Offset(pos.x - pr * 0.3f, pos.y - ph * 1.12f), Offset(pos.x - pr * 0.58f, pos.y - ph * 1.42f), strokeWidth = 3f, cap = StrokeCap.Round)
    drawLine(gold, Offset(pos.x + pr * 0.3f, pos.y - ph * 1.12f), Offset(pos.x + pr * 0.58f, pos.y - ph * 1.42f), strokeWidth = 3f, cap = StrokeCap.Round)
    // Glowing eye visor
    drawLine(
        color = if (hasCrown) Color(0xFFFF4B62) else cyan,
        start = Offset(pos.x - pr * 0.22f, pos.y - ph * 0.93f),
        end = Offset(pos.x + pr * 0.22f, pos.y - ph * 0.93f),
        strokeWidth = 3.4f,
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawArenaVignette(w: Float, h: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.48f)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.68f
        ),
        size = Size(w, h)
    )
}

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

// Enemy silhouettes. Points are x, y pairs in units of the enemy's radius, with 0, 0 at its feet and minus y upwards.
private val impBody = floatArrayOf(-0.66f, -0.84f, -0.4f, -1.18f, 0.4f, -1.18f, 0.66f, -0.84f, 0.44f, -0.32f, -0.44f, -0.32f)
private val impBodyLit = floatArrayOf(-0.6f, -0.84f, -0.4f, -1.1f, -0.24f, -0.9f, -0.32f, -0.5f, -0.44f, -0.44f)
private val impHead = floatArrayOf(-0.4f, -1.14f, -0.22f, -1.32f, 0.22f, -1.32f, 0.4f, -1.14f, 0.36f, -0.8f, 0f, -0.52f, -0.36f, -0.8f)
private val impHeadLit = floatArrayOf(-0.36f, -1.12f, -0.2f, -1.27f, 0.14f, -1.27f, -0.12f, -1.12f)
private val impHorn = floatArrayOf(-0.16f, -1.26f, -0.5f, -1.44f, -0.58f, -2.02f, -0.88f, -1.6f, -0.78f, -1.24f, -0.38f, -1.02f)
private val impArm = floatArrayOf(-0.5f, -1.02f, -0.94f, -0.66f, -1.0f, -0.24f, -0.94f, 0.04f, -0.8f, -0.1f, -0.68f, 0.04f, -0.66f, -0.26f, -0.68f, -0.52f, -0.4f, -0.68f)
private val impLeg = floatArrayOf(-0.12f, -0.4f, -0.56f, -0.5f, -0.46f, -0.18f, -0.58f, 0f, -0.16f, 0f, -0.22f, -0.2f)
private val impTail = floatArrayOf(0.3f, -0.36f, 0.96f, -0.3f, 1.3f, -0.62f, 1.24f, -1.02f, 1.1f, -0.7f, 0.86f, -0.52f, 0.36f, -0.6f)

private val bruteTorso = floatArrayOf(-0.98f, -1.3f, -0.5f, -1.52f, 0.5f, -1.52f, 0.98f, -1.3f, 0.74f, -0.56f, 0.44f, -0.34f, -0.44f, -0.34f, -0.74f, -0.56f)
private val bruteTorsoLit = floatArrayOf(-0.86f, -1.28f, -0.46f, -1.46f, 0.08f, -1.46f, -0.2f, -1.04f, -0.62f, -0.8f)
private val bruteArm = floatArrayOf(-0.74f, -1.42f, -1.16f, -1.34f, -1.42f, -0.92f, -1.52f, -0.42f, -1.4f, -0.02f, -0.98f, -0.02f, -0.86f, -0.4f, -0.94f, -0.84f)
private val bruteFist = floatArrayOf(-1.54f, -0.46f, -1.48f, -0.04f, -1.3f, 0.04f, -0.98f, 0.02f, -0.84f, -0.3f, -0.98f, -0.54f)
private val bruteShard = floatArrayOf(-1.3f, -1.1f, -1.4f, -1.7f, -1.06f, -1.42f, -0.9f, -1.86f, -0.6f, -1.42f, -0.8f, -1.1f)
private val bruteLeg = floatArrayOf(-0.6f, -0.52f, -0.72f, 0f, -0.16f, 0f, -0.1f, -0.44f)
private val bruteHead = floatArrayOf(-0.27f, -1.4f, -0.2f, -1.68f, 0.2f, -1.68f, 0.27f, -1.4f, 0.13f, -1.16f, -0.13f, -1.16f)
private val bruteCracks = floatArrayOf(-0.5f, -1.24f, -0.2f, -0.98f, -0.3f, -0.72f, 0.02f, -0.5f)
private val bruteCracks2 = floatArrayOf(0.62f, -1.22f, 0.3f, -0.92f, 0.44f, -0.66f)

private val warlockRobe = floatArrayOf(-0.3f, -1.56f, 0.3f, -1.56f, 0.36f, -0.95f, 0.58f, -0.36f, 0.4f, -0.46f, 0.28f, -0.16f, 0.1f, -0.42f, -0.06f, -0.08f, -0.22f, -0.42f, -0.42f, -0.2f, -0.6f, -0.44f, -0.36f, -0.95f)
private val warlockRobeLit = floatArrayOf(-0.26f, -1.4f, -0.04f, -1.3f, -0.12f, -0.8f, -0.26f, -0.5f, -0.5f, -0.48f, -0.3f, -0.95f)
private val warlockMantle = floatArrayOf(-0.62f, -1.22f, -0.26f, -1.68f, 0.26f, -1.68f, 0.62f, -1.22f, 0.3f, -1.26f, 0f, -0.98f, -0.3f, -1.26f)
private val warlockHood = floatArrayOf(-0.3f, -1.5f, -0.38f, -1.86f, -0.18f, -2.16f, 0.16f, -2.42f, 0.24f, -2.06f, 0.36f, -1.84f, 0.3f, -1.5f, 0f, -1.38f)
private val warlockFace = floatArrayOf(-0.2f, -1.6f, -0.23f, -1.86f, 0f, -2.06f, 0.23f, -1.86f, 0.2f, -1.6f, 0f, -1.48f)
private val warlockSleeve = floatArrayOf(0.3f, -1.46f, 0.66f, -1.28f, 0.82f, -1.18f, 0.8f, -1.02f, 0.54f, -0.84f, 0.3f, -1.08f)
private val warlockCrystal = floatArrayOf(0.8f, -2.5f, 0.98f, -2.24f, 0.8f, -1.94f, 0.62f, -2.24f)

private val wardenLeg = floatArrayOf(-0.6f, -0.95f, -0.72f, -0.4f, -0.84f, 0f, -0.22f, 0f, -0.2f, -0.42f, -0.12f, -0.85f)
private val wardenKnee = floatArrayOf(-0.7f, -0.62f, -0.44f, -0.76f, -0.24f, -0.58f, -0.42f, -0.34f)
private val wardenTorso = floatArrayOf(-0.98f, -1.92f, 0.98f, -1.92f, 0.76f, -1.3f, 0.6f, -0.72f, 0.2f, -0.82f, 0f, -0.46f, -0.2f, -0.82f, -0.6f, -0.72f, -0.76f, -1.3f)
private val wardenTorsoLit = floatArrayOf(-0.86f, -1.84f, -0.1f, -1.84f, -0.4f, -1.5f, -0.44f, -1.12f, -0.7f, -1.3f)
private val wardenPauldron = floatArrayOf(-0.56f, -1.98f, -0.94f, -2.2f, -1.24f, -2.6f, -1.22f, -2.12f, -1.62f, -2.12f, -1.44f, -1.78f, -1.42f, -1.46f, -0.98f, -1.4f, -0.6f, -1.64f)
private val wardenPauldronLit = floatArrayOf(-0.62f, -1.94f, -0.96f, -2.12f, -1.26f, -2.02f, -1.36f, -1.76f, -0.98f, -1.84f)
private val wardenArm = floatArrayOf(-1.34f, -1.5f, -1.44f, -1.08f, -1.36f, -0.7f, -1.02f, -0.66f, -0.92f, -1.04f, -0.96f, -1.5f)
private val wardenHelm = floatArrayOf(-0.32f, -1.86f, -0.38f, -2.22f, -0.22f, -2.44f, 0.22f, -2.44f, 0.38f, -2.22f, 0.32f, -1.86f, 0f, -1.72f)
private val wardenCrown = floatArrayOf(-0.36f, -2.28f, -0.5f, -2.78f, -0.2f, -2.5f, 0f, -2.82f, 0.2f, -2.5f, 0.5f, -2.78f, 0.36f, -2.28f, 0f, -2.4f)
private val wardenCracksL = floatArrayOf(-0.24f, -1.4f, -0.5f, -1.56f, -0.62f, -1.8f)
private val wardenCracksR = floatArrayOf(0.24f, -1.4f, 0.52f, -1.5f, 0.7f, -1.78f)
private val wardenCracksDown = floatArrayOf(0f, -1.16f, -0.12f, -0.94f, 0f, -0.66f)
// The hammer is drawn around the hand that holds it, pointing straight up
private val wardenHammerHead = floatArrayOf(-0.56f, -1.42f, -0.46f, -1.58f, 0.4f, -1.58f, 0.6f, -1.34f, 0.6f, -1.1f, 0.4f, -0.98f, -0.46f, -0.98f, -0.56f, -1.14f)
private val wardenHammerLit = floatArrayOf(-0.5f, -1.4f, -0.42f, -1.52f, 0.36f, -1.52f, 0.48f, -1.38f)

/** The last moments before a Warlock fires. Its attackCd always ends in a bolt, so this is a real warning. */
private const val WARLOCK_CHARGE_SECONDS = 0.5f

private fun Path.addShape(pos: Offset, r: Float, pts: FloatArray, mirror: Boolean = false, close: Boolean = true) {
    val sx = if (mirror) -r else r
    moveTo(pos.x + pts[0] * sx, pos.y + pts[1] * r)
    var i = 2
    while (i < pts.size) {
        lineTo(pos.x + pts[i] * sx, pos.y + pts[i + 1] * r)
        i += 2
    }
    if (close) close()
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
    val r = radPx
    val chilled = e.chillTimer > 0f
    val flash = e.hitFlash > 0f
    val isBoss = e.type == ArenaEnemyType.BOSS
    // Hot parts (cracks, molten core) keep their own color unless the enemy is chilled or flashing
    val fill: Color
    val shade: Color
    val lit: Color
    val rim: Color
    when {
        flash -> { fill = Color.White; shade = Color(0xFFE2E6F0); lit = Color.White; rim = Color.White }
        chilled -> { fill = Color(0xFF4CC9FF); shade = Color(0xFF2487BD); lit = Color(0xFF9BE4FF); rim = Color(0xFFB5F1FF) }
        isBoss && e.enraged -> { fill = Color(0xFF5C2018); shade = Color(0xFF2E1014); lit = Color(0xFF9A3A1E); rim = Color(0xFFFF6A1A) }
        isBoss -> { fill = Color(0xFF3B2A5A); shade = Color(0xFF211832); lit = Color(0xFF64508C); rim = violet }
        e.type == ArenaEnemyType.BRUTE -> { fill = Color(0xFF34303F); shade = Color(0xFF211E2A); lit = Color(0xFF625C74); rim = Color(0xFFB5652A) }
        e.type == ArenaEnemyType.WARLOCK -> { fill = Color(0xFF154E63); shade = Color(0xFF0C2F3E); lit = Color(0xFF2A7C94); rim = cyan }
        else -> { fill = Color(0xFF8C1E2B); shade = Color(0xFF571420); lit = Color(0xFFC03A36); rim = danger }
    }
    val hot = if (flash) Color.White else if (chilled) Color(0xFFE2FAFF) else amber
    // A small bob that follows the distance walked, so a standing enemy stands still
    val step = sin((e.x - e.y) * 42f + (e.id % 7L).toFloat())
    val path = Path()
    val shadowW = when (e.type) {
        ArenaEnemyType.BRUTE -> 1.5f
        ArenaEnemyType.WARLOCK -> 0.62f
        ArenaEnemyType.BOSS -> 1.3f
        else -> 1.05f
    }

    // Contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.54f),
        topLeft = Offset(pos.x - r * shadowW, pos.y - r * shadowW * 0.34f),
        size = Size(r * shadowW * 2f, r * shadowW * 0.68f)
    )

    // Where the health bar sits: just above the head
    val barY: Float
    when (e.type) {
        ArenaEnemyType.BOSS -> {
            barY = pos.y - r * 3.05f
            // Ominous boss dread aura (blazing crimson/gold when Phase 2 Enraged!)
            val auraCol = if (e.enraged) Color(0xFFFF4B2B) else violet
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(auraCol.copy(alpha = if (e.enraged) 0.58f else 0.42f), Color.Transparent),
                    center = pos,
                    radius = r * (if (e.enraged) 2.05f else 1.7f)
                ),
                topLeft = Offset(pos.x - r * 1.9f, pos.y - r * 0.95f),
                size = Size(r * 3.8f, r * 1.9f)
            )
            if (e.enraged) {
                drawOval(
                    color = gold.copy(alpha = 0.72f),
                    topLeft = Offset(pos.x - r * 1.32f, pos.y - r * 0.52f),
                    size = Size(r * 2.64f, r * 1.04f),
                    style = Stroke(width = 2.8f)
                )
            }

            // The hammer rises while the slam charges, hangs for the last moment, and is back down when it lands
            val charge = if (e.telegraphTimer > 0f && e.telegraphDuration > 0f) {
                (1f - e.telegraphTimer / e.telegraphDuration).coerceIn(0f, 1f)
            } else 0f
            val t = (charge / 0.8f).coerceAtMost(1f)
            val lift = t * t * (3f - 2f * t)
            val shoulder = Offset(pos.x + r * 1.12f, pos.y - r * 1.62f)
            val hand = Offset(pos.x + r * (1.26f - 0.22f * lift), pos.y - r * (0.86f + 1.66f * lift))
            val hammerDeg = 158f - 176f * lift

            // Outline of the whole figure first, so the rim runs around it and not between the plates
            path.addShape(pos, r, wardenLeg)
            path.addShape(pos, r, wardenLeg, mirror = true)
            path.addShape(pos, r, wardenArm)
            path.addShape(pos, r, wardenTorso)
            path.addShape(pos, r, wardenPauldron)
            path.addShape(pos, r, wardenPauldron, mirror = true)
            path.addShape(pos, r, wardenHelm)
            drawPath(path, color = rim, style = Stroke(width = 5.2f))
            path.reset()
            path.addShape(pos, r, wardenLeg)
            path.addShape(pos, r, wardenLeg, mirror = true)
            path.addShape(pos, r, wardenArm)
            drawPath(path, color = shade)
            path.reset()
            path.addShape(pos, r, wardenTorso)
            path.addShape(pos, r, wardenKnee)
            path.addShape(pos, r, wardenKnee, mirror = true)
            drawPath(path, color = fill)
            path.reset()
            path.addShape(pos, r, wardenTorsoLit)
            drawPath(path, color = lit)

            // Molten core and the cracks that spread from it
            val core = Offset(pos.x, pos.y - r * 1.4f)
            val heat = if (e.enraged) 1f else 0.62f + 0.38f * charge
            path.reset()
            path.addShape(pos, r, wardenCracksL, close = false)
            path.addShape(pos, r, wardenCracksR, close = false)
            path.addShape(pos, r, wardenCracksDown, close = false)
            drawPath(path, color = hot.copy(alpha = heat), style = Stroke(width = r * (if (e.enraged) 0.085f else 0.05f), cap = StrokeCap.Round))
            val glowR = r * (if (e.enraged) 0.95f else 0.62f + 0.2f * charge)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(hot.copy(alpha = 0.9f * heat), hot.copy(alpha = 0f)),
                    center = core,
                    radius = glowR
                ),
                radius = glowR,
                center = core
            )
            drawCircle(color = shade, radius = r * 0.29f, center = core)
            drawCircle(color = if (e.enraged) gold else hot, radius = r * 0.23f, center = core)
            drawCircle(color = Color(0xFFFFF4D0), radius = r * (if (e.enraged) 0.17f else 0.09f + 0.06f * charge), center = core)

            // Helm, golden crown and blazing eyes
            path.reset()
            path.addShape(pos, r, wardenHelm)
            drawPath(path, color = shade)
            path.reset()
            path.addShape(pos, r, wardenCrown)
            drawPath(path, color = gold)
            val eye = if (e.enraged) Color(0xFFFFF4D0) else Color(0xFFFFD147)
            drawLine(eye, Offset(pos.x - r * 0.25f, pos.y - r * 2.14f), Offset(pos.x - r * 0.07f, pos.y - r * 2.06f), strokeWidth = r * 0.075f, cap = StrokeCap.Round)
            drawLine(eye, Offset(pos.x + r * 0.25f, pos.y - r * 2.14f), Offset(pos.x + r * 0.07f, pos.y - r * 2.06f), strokeWidth = r * 0.075f, cap = StrokeCap.Round)

            // Hammer
            rotate(degrees = hammerDeg, pivot = hand) {
                drawLine(rim, Offset(hand.x, hand.y + r * 0.3f), Offset(hand.x, hand.y - r * 1.1f), strokeWidth = r * 0.2f, cap = StrokeCap.Round)
                drawLine(Color(0xFF5A4636), Offset(hand.x, hand.y + r * 0.3f), Offset(hand.x, hand.y - r * 1.1f), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
                path.reset()
                path.addShape(hand, r, wardenHammerHead)
                drawPath(path, color = rim, style = Stroke(width = 5.2f))
                drawPath(path, color = if (flash || chilled) fill else Color(0xFF474E61))
                path.reset()
                path.addShape(hand, r, wardenHammerLit)
                drawPath(path, color = if (flash || chilled) lit else Color(0xFF8B93A7))
                // The striking face heats up with the charge
                drawLine(
                    hot.copy(alpha = if (e.enraged) 1f else 0.35f + 0.65f * charge),
                    Offset(hand.x + r * 0.5f, hand.y - r * 1.36f),
                    Offset(hand.x + r * 0.5f, hand.y - r * 1.1f),
                    strokeWidth = r * 0.11f,
                    cap = StrokeCap.Round
                )
            }
            // The arm hangs under the shoulder plate at rest and passes in front of it when raised
            val armRaised = lift > 0.4f
            if (!armRaised) {
                drawLine(shade, shoulder, hand, strokeWidth = r * 0.36f, cap = StrokeCap.Round)
                drawCircle(color = lit, radius = r * 0.21f, center = hand)
            }
            path.reset()
            path.addShape(pos, r, wardenPauldron)
            path.addShape(pos, r, wardenPauldron, mirror = true)
            drawPath(path, color = fill)
            path.reset()
            path.addShape(pos, r, wardenPauldronLit)
            drawPath(path, color = lit)
            if (armRaised) {
                drawLine(rim, shoulder, hand, strokeWidth = r * 0.36f + 5f, cap = StrokeCap.Round)
                drawLine(shade, shoulder, hand, strokeWidth = r * 0.36f, cap = StrokeCap.Round)
                drawCircle(color = lit, radius = r * 0.21f, center = hand)
            }
        }

        ArenaEnemyType.BRUTE -> {
            barY = pos.y - r * 2.1f
            val p = Offset(pos.x + step * r * 0.05f, pos.y)
            // Wide obsidian mass with splinters on the shoulders and fists on the ground
            path.addShape(p, r, bruteLeg)
            path.addShape(p, r, bruteLeg, mirror = true)
            path.addShape(p, r, bruteShard)
            path.addShape(p, r, bruteShard, mirror = true)
            path.addShape(p, r, bruteArm)
            path.addShape(p, r, bruteArm, mirror = true)
            path.addShape(p, r, bruteTorso)
            path.addShape(p, r, bruteHead)
            drawPath(path, color = rim, style = Stroke(width = 4.2f))
            drawPath(path, color = shade)
            path.reset()
            path.addShape(p, r, bruteTorso)
            path.addShape(p, r, bruteFist)
            path.addShape(p, r, bruteFist, mirror = true)
            drawPath(path, color = fill)
            path.reset()
            path.addShape(p, r, bruteTorsoLit)
            drawPath(path, color = lit)
            path.reset()
            path.addShape(p, r, bruteCracks, close = false)
            path.addShape(p, r, bruteCracks2, close = false)
            drawPath(path, color = hot, style = Stroke(width = r * 0.07f, cap = StrokeCap.Round))
            path.reset()
            path.addShape(p, r, bruteHead)
            drawPath(path, color = shade)
            // Glowing visor eyes
            drawCircle(gold, radius = r * 0.065f, center = Offset(p.x - r * 0.11f, p.y - r * 1.46f))
            drawCircle(gold, radius = r * 0.065f, center = Offset(p.x + r * 0.11f, p.y - r * 1.46f))
        }

        ArenaEnemyType.WARLOCK -> {
            barY = pos.y - r * 2.6f - 12f
            // Floats: the hem never touches its shadow
            val p = Offset(pos.x, pos.y - r * (0.12f + 0.05f * step))
            val charge = if (e.attackCd < WARLOCK_CHARGE_SECONDS) {
                1f - (e.attackCd / WARLOCK_CHARGE_SECONDS).coerceIn(0f, 1f)
            } else 0f
            val staffTop = Offset(p.x + r * 0.8f, p.y - r * 2.22f)
            drawLine(rim, Offset(p.x + r * 0.8f, p.y - r * 0.2f), staffTop, strokeWidth = r * 0.1f + 2.4f, cap = StrokeCap.Round)
            path.addShape(p, r, warlockRobe)
            path.addShape(p, r, warlockSleeve)
            path.addShape(p, r, warlockMantle)
            path.addShape(p, r, warlockHood)
            drawPath(path, color = rim, style = Stroke(width = 3.8f))
            drawPath(path, color = fill)
            path.reset()
            path.addShape(p, r, warlockRobeLit)
            drawPath(path, color = lit)
            path.reset()
            path.addShape(p, r, warlockSleeve)
            path.addShape(p, r, warlockMantle)
            drawPath(path, color = shade)
            path.reset()
            path.addShape(p, r, warlockFace)
            drawPath(path, color = Color(0xFF060A10))
            // Staff in front of the sleeve
            drawLine(Color(0xFF4A3A4E), Offset(p.x + r * 0.8f, p.y - r * 0.2f), staffTop, strokeWidth = r * 0.1f, cap = StrokeCap.Round)
            // The crystal turns from cyan to danger red and swells just before the bolt leaves
            val orb = if (charge > 0f) danger else cyan
            drawCircle(orb.copy(alpha = 0.3f + 0.3f * charge), radius = r * (0.36f + 0.34f * charge), center = staffTop)
            path.reset()
            path.addShape(p, r, warlockCrystal)
            drawPath(path, color = orb)
            drawCircle(Color.White, radius = r * (0.1f + 0.12f * charge), center = staffTop)
            // Glowing hood eyes
            drawCircle(Color(0xFF9DF7FF), radius = r * 0.065f, center = Offset(p.x - r * 0.09f, p.y - r * 1.76f))
            drawCircle(Color(0xFF9DF7FF), radius = r * 0.065f, center = Offset(p.x + r * 0.09f, p.y - r * 1.76f))
        }

        else -> {
            barY = pos.y - r * 2.02f - 14f
            // Small crouching imp: the head hangs low between the shoulders, big horns, claws on the ground, ember on the tail
            val head = Offset(pos.x, pos.y + step * r * 0.06f)
            path.addShape(pos, r, impTail)
            path.addShape(pos, r, impLeg)
            path.addShape(pos, r, impLeg, mirror = true)
            path.addShape(pos, r, impArm)
            path.addShape(pos, r, impArm, mirror = true)
            path.addShape(pos, r, impBody)
            path.addShape(head, r, impHorn)
            path.addShape(head, r, impHorn, mirror = true)
            drawPath(path, color = rim, style = Stroke(width = 3.4f))
            drawPath(path, color = shade)
            path.reset()
            path.addShape(pos, r, impBodyLit)
            path.addShape(head, r, impHead)
            drawPath(path, color = fill)
            path.reset()
            path.addShape(head, r, impHeadLit)
            drawPath(path, color = lit)
            drawCircle(hot, radius = r * 0.13f, center = Offset(pos.x + r * 1.24f, pos.y - r * 1.04f))
            // Burning fiend eyes
            val eyeW = (r * 0.13f).coerceAtLeast(2.4f)
            drawLine(Color(0xFFFFE066), Offset(head.x - r * 0.25f, head.y - r * 1.02f), Offset(head.x - r * 0.1f, head.y - r * 0.92f), strokeWidth = eyeW, cap = StrokeCap.Round)
            drawLine(Color(0xFFFFE066), Offset(head.x + r * 0.25f, head.y - r * 1.02f), Offset(head.x + r * 0.1f, head.y - r * 0.92f), strokeWidth = eyeW, cap = StrokeCap.Round)
        }
    }

    // Crisp enemy HP bar
    if (e.hp < e.maxHp || isBoss) {
        val bw = if (isBoss) r * 2.4f else r * 1.75f
        val bx = pos.x - bw * 0.5f
        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xCC090B11), Offset(bx - 1f, barY - 1f), Size(bw + 2f, 8f))
        drawRect(if (isBoss) violet else danger, Offset(bx, barY), Size(bw * frac, 6f))
    }
}

/**
 * Cooldown layer on top of a skill icon. fractionLeft is 1 right after use and 0 when ready;
 * flash runs from 1 to 0 just after the skill becomes ready.
 */
internal fun DrawScope.drawSkillCooldown(accent: Color, fractionLeft: Float, flash: Float) {
    val left = fractionLeft.coerceIn(0f, 1f)
    val thin = size.minDimension * 0.05f
    if (left > 0f) {
        // The dark part shrinks clockwise from the top. The bright edge stays clear of the seconds in the middle.
        val edgeDeg = -90f + 360f * (1f - left)
        drawArc(color = Color(0xFF05060A).copy(alpha = 0.66f), startAngle = edgeDeg, sweepAngle = 360f * left, useCenter = true)
        val rad = edgeDeg * Math.PI.toFloat() / 180f
        val reach = size.minDimension * 0.5f
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(center.x + cos(rad) * reach * 0.62f, center.y + sin(rad) * reach * 0.62f),
            end = Offset(center.x + cos(rad) * reach, center.y + sin(rad) * reach),
            strokeWidth = thin * 0.4f
        )
    }
    val inset = thin * 0.5f
    val ringTopLeft = Offset(inset, inset)
    val ringSize = Size(size.width - thin, size.height - thin)
    drawArc(
        color = accent.copy(alpha = if (left > 0f) 0.28f else 1f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = ringTopLeft,
        size = ringSize,
        style = Stroke(width = thin)
    )
    if (left > 0f) {
        drawArc(
            color = accent,
            startAngle = -90f,
            sweepAngle = 360f * (1f - left),
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringSize,
            style = Stroke(width = thin)
        )
    }
    if (flash > 0f) {
        drawCircle(color = Color.White.copy(alpha = 0.45f * flash))
        val w = thin * (1f + 2f * flash)
        drawCircle(
            color = Color.White.copy(alpha = flash),
            radius = (size.minDimension - w) * 0.5f,
            style = Stroke(width = w)
        )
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

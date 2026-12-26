package com.example.data.models

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The shape of a warning. What is drawn is exactly what hits. */
enum class TelShape { CIRCLE, LANE, CONE, RING }

/**
 * Everything an enemy can do. [reach] is the length or radius, [wide] is half the width of a lane,
 * half the angle of a cone, or the thickness of a ring. [rest] is how long it stands open afterwards.
 */
enum class MobMove(
    val shape: TelShape?, val windUp: Float, val reach: Float, val wide: Float, val power: Float, val rest: Float
) {
    NONE(null, 0f, 0f, 0f, 1f, 0f),
    CLAW(TelShape.CIRCLE, 0.40f, 0.18f, 0f, 1f, 0.35f),
    LEAP(TelShape.LANE, 0.45f, 0.46f, 0.055f, 1f, 0.40f),
    SMASH(TelShape.CONE, 0.70f, 0.32f, 0.80f, 1.15f, 0.70f),
    CHARGE(TelShape.LANE, 0.85f, 1.20f, 0.090f, 1.30f, 0.50f),
    SHOT(TelShape.LANE, 0.65f, 1.30f, 0.045f, 1f, 0.15f),
    PIT(null, 0.45f, 0.17f, 0f, 1.2f, 0.25f),
    BASH(TelShape.CONE, 0.60f, 0.27f, 0.75f, 1f, 0.70f),
    MEND(null, 1.80f, 0.90f, 0f, 0f, 0.30f),
    ASH_STEP(TelShape.CIRCLE, 0.95f, 0.20f, 0f, 1.2f, 0.70f),
    HOOK(TelShape.LANE, 0.90f, 1.05f, 0.060f, 0f, 1.00f),
    BREACH(TelShape.CIRCLE, 1.05f, 0.17f, 0f, 1.25f, 1.70f),
    TOLL(null, 1.35f, 1.0f, 0f, 0f, 0.9f),
    // The Forge Warden
    COMBO(TelShape.CONE, 0.70f, 0.42f, 0.90f, 0.75f, 0.90f),
    SLAM(TelShape.CIRCLE, 1.10f, 0.46f, 0f, 1.25f, 1.80f),
    RUSH(TelShape.LANE, 1.00f, 2.40f, 0.130f, 1.15f, 0.80f),
    RAIN(null, 2.40f, 0f, 0f, 0.7f, 0.60f),
    FLOOR(null, 1.00f, 0f, 0f, 0.4f, 0.40f),
    // Old Hinge
    PINCH(TelShape.CONE, 0.80f, 0.46f, 0.75f, 1.0f, 0.80f),
    PRESS(TelShape.CONE, 1.10f, 0.90f, 0.90f, 1.35f, 1.70f),
    WALLS(null, 1.60f, 0f, 0f, 0.8f, 1.60f),
    // The Bellmother
    SWEEP(TelShape.CONE, 0.75f, 0.46f, 0.95f, 0.95f, 0.75f),
    CLAPPER(TelShape.CONE, 1.15f, 0.64f, 0.55f, 1.40f, 1.70f),
    RINGS(null, 1.50f, 0f, 0f, 0.75f, 1.50f);

    /** A heavy blow shakes every fold out of the blade. Any other blow takes one. */
    val heavy: Boolean get() = this == SLAM || this == PRESS || this == CLAPPER || this == RUSH || this == CHARGE

    /** Moves that carry the enemy along its lane. */
    val travels: Boolean get() = this == LEAP || this == CHARGE || this == RUSH
    val speed: Float get() = when (this) { LEAP -> 2.4f; CHARGE -> 1.9f; RUSH -> 2.1f; else -> 0f }

    companion object {
        /** The slam forgives the outermost edge of its ring. */
        const val EDGE = 0.93f
        /** The wave that rolls out after the slam comes this soon. */
        const val AFTERSHOCK = 0.75f
        const val AFTERSHOCK_LATE = 0.55f
        /** Down for this long after running into a wall (brute) or a pillar (Warden). */
        const val WALL_STUN = 1.5f
        const val PILLAR_STUN = 2.4f
        /** The circle of an Underwing follows the hero until this much of the warning is left. */
        const val BREACH_LOCKS = 0.45f
        /** How long it lies on the surface after a leap, and after a quench has thrown it up. What it takes there. */
        const val BREACH_UP = 1.9f
        const val THROWN_UP = 2.4f
        const val BELLY = 1.25f
        /** A Shieldbearer lets this much through from the front, inside this half angle, and turns this fast. */
        const val SHIELD_TAKES = 0.2f
        const val SHIELD_HALF = 1.15f
        const val SHIELD_TURN = 1.9f
    }
}

enum class HazardKind { PIT, LAST_EMBER, CINDERS, EMBER_RAIN, FLOOR, SHOCK }

/** Danger lying on the floor. It warns while [wait] runs; then it bursts once, or burns for [life] seconds. */
data class MobHazard(
    val id: Long, val kind: HazardKind, val shape: TelShape, val x: Float, val y: Float,
    val r: Float, val a: Float = 0f, val len: Float = 0f, val w: Float = 0f,
    val wait: Float, val waitMax: Float, val life: Float = 0f, val lifeMax: Float = 0f, val damage: Float
) {
    val armed: Boolean get() = wait <= 0f
    fun holds(px: Float, py: Float): Boolean = when (shape) {
        TelShape.LANE -> Shapes.holds(shape, x, y, a, len, w, px, py)
        else -> Shapes.holds(shape, x, y, a, r, w, px, py)
    }
}

/** A line between two enemies: a chain that burns, or a Mender's thread. */
data class MobLink(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val kind: String, val armed: Boolean)

object Shapes {
    fun holds(shape: TelShape, x: Float, y: Float, a: Float, len: Float, wide: Float, px: Float, py: Float): Boolean {
        val dx = px - x
        val dy = py - y
        return when (shape) {
            TelShape.CIRCLE -> hypot(dx, dy) <= len
            TelShape.RING -> hypot(dx, dy).let { it <= len && it >= len - wide }
            TelShape.CONE -> hypot(dx, dy).let { it <= len && (it < 0.05f || abs(turn(atan2(dy, dx) - a)) <= wide) }
            TelShape.LANE -> {
                val along = dx * cos(a) + dy * sin(a)
                along >= -0.02f && along <= len && abs(dy * cos(a) - dx * sin(a)) <= wide
            }
        }
    }

    fun toLine(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val t = (((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        return hypot(px - x1 - dx * t, py - y1 - dy * t)
    }

    /** An angle brought into -PI..PI. */
    fun turn(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= 2f * PI.toFloat()
        while (r < -PI.toFloat()) r += 2f * PI.toFloat()
        return r
    }
}

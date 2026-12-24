package com.example.data.models

import kotlin.math.cos
import kotlin.math.sin

/** A wave of broken stone that rolls out from the hero. Whoever it reaches is hit once, when it reaches them. */
data class Shock(
    val id: Long, val x: Float, val y: Float, val angle: Float, val length: Float, val half: Float,
    val stage: HeatStage, val power: Float, val t: Float = 0f, val hit: Set<Long> = emptySet(),
    /** Heat is only won by waves the hero made himself, and for a few enemies each. */
    val warms: Boolean = true
) {
    val reach: Float get() = length * (t / AbilityRules.WAVE_SECONDS).coerceAtMost(1f)
}

/** A thrown hook. The bite is dealt when it is thrown, the pile it drags in may burst when it is home. */
data class Hook(val id: Long, val x: Float, val y: Float, val angle: Float, val length: Float, val stage: HeatStage, val power: Float, val caught: Set<Long>, val t: Float = 0f)

/** Shockwave and Brinehook. They are not learnt by level: they lie in the zones of Act 2 and are found. */
object AbilityRules {
    // Shockwave
    const val WAVE_SECONDS = 0.45f
    /** The page lets the cracks cool this long after the wave has rolled out. */
    const val WAVE_COOLS = 0.8f
    const val WAVE_LENGTH = 0.9f
    const val WAVE_HALF = 0.15f
    const val WAVE_HITS = 1.9f
    const val WAVE_ASIDE = 1.6f
    const val WAVE_BURN = 0.5f
    /** At white three waves go out, this far apart. */
    const val WAVE_FAN = 0.45f

    // Brinehook
    const val OUT = 0.16f
    const val HOME = 0.30f
    const val HOOK_LENGTH = 0.95f
    const val HOOK_HALF = 0.09f
    const val HOOK_HITS = 1.7f
    /** So close to him the caught ones stop. */
    const val HOOK_STOPS = 0.2f
    const val HOOK_FURTHER = 1.3f
    const val HOOK_BURN = 0.5f
    const val PILE_REACH = 0.38f
    const val PILE_POWER = 1.2f

    /** Once he has none, the next zone has one for certain. After that they are rarer. */
    const val NEXT_CHANCE = 0.4f

    val found: List<SkillGemId> = SkillGemId.entries.filter { it.act > 0 }

    /** How far along the line and how far beside it a point lies. */
    fun along(x: Float, y: Float, angle: Float, px: Float, py: Float): Pair<Float, Float> {
        val c = cos(angle); val s = sin(angle)
        return ((px - x) * c + (py - y) * s) to (-(px - x) * s + (py - y) * c)
    }

    /** The first place on the line where something stands in the way. */
    fun free(map: ActMap?, x: Float, y: Float, angle: Float, length: Float): Float {
        if (map == null) return length
        var d = 0.04f
        while (d < length) { if (map.blocksShot(x + cos(angle) * d, y + sin(angle) * d)) return d; d += 0.04f }
        return length
    }

    fun drop(known: Set<SkillGemId>, act: Int, random: kotlin.random.Random): SkillGemId? {
        val left = found.filter { it.act <= act && it !in known }
        if (left.isEmpty() || known.any { it.act > 0 } && random.nextFloat() >= NEXT_CHANCE) return null
        return left.first()
    }
}

package com.example.data.models

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** What a skill does at one colour. cost: heat paid when it is used, hit or miss. fold: adds one when it hits. */
data class HeatMove(val text: String, val cost: Float = 0f, val fold: Boolean = false)

/**
 * The colour of the blade changes what every skill does, one clear thing for each colour.
 * Every skill heats the blade when it hits, so each can carry a build. Hot Bolts and Flame Waves also cost heat that a quench could
 * have used: with many enemies in the way they win it back, against one they do not.
 */
object SkillHeat {
    // Cleave
    const val PULL = 1.3f
    const val PULL_STOPS = 0.18f
    const val SECOND_CUT = 0.22f
    const val SECOND_CUT_DELAY = 0.17f
    // Bolt
    const val SPLASH = 0.24f
    const val SPLASH_POWER = 0.4f
    const val SHARDS = 3
    const val SHARD_POWER = 0.7f
    // Flame Wave
    const val WAVE_PUSH = 1.7f
    const val TONGUE_REACH = 1.5f
    const val TONGUE_ANGLE = 0.6f
    const val POP_REACH = 0.24f
    const val POP_POWER = 1f
    // Dash
    const val DASH_REACH = 0.13f
    const val DASH_PUSH = 1.5f
    const val DASH_BURN = 0.6f
    const val DASH_CUT = 0.8f

    /** Heat for each enemy a Bolt or a Flame Wave hits, for at most this many. Cleave has its own rule in HeatRules. */
    const val HEAT_PER_HIT = 8f
    const val HITS_THAT_HEAT = 3
    /** A wave reaches many at once and comes seldom, so more of them count. */
    const val WAVE_HITS_THAT_HEAT = 6

    /** The hands are busy this long after a skill, so the skills share the time instead of adding up. */
    const val HANDS = 0.3f

    /** Cold Core gives more heat, but never white. Only for spells: on Cleave it cleared packs twice as fast as anything else. */
    const val COLD_CORE_HEAT = 1.5f

    val dash: Map<HeatStage, HeatMove> = mapOf(
        HeatStage.COLD to HeatMove("Carries you past danger."),
        HeatStage.RED to HeatMove("Shoves light enemies aside and stops their blows."),
        HeatStage.ORANGE to HeatMove("Sets everyone you pass on fire."),
        HeatStage.WHITE to HeatMove("Cuts everyone you pass.")
    )

    private val moves: Map<SkillGemId, Map<HeatStage, HeatMove>> = mapOf(
        SkillGemId.CLEAVE to mapOf(
            HeatStage.COLD to HeatMove("An arc in front of you."),
            HeatStage.RED to HeatMove("Drags light enemies closer."),
            HeatStage.ORANGE to HeatMove("The same cut opens again a moment later."),
            HeatStage.WHITE to HeatMove("Cuts all the way around you.")
        ),
        SkillGemId.BOLT to mapOf(
            HeatStage.COLD to HeatMove("Stops at the first enemy."),
            HeatStage.RED to HeatMove("Bursts and hurts those beside it."),
            HeatStage.ORANGE to HeatMove("Flies through everyone.", 4f),
            HeatStage.WHITE to HeatMove("Splits into three that seek new enemies.", 20f, fold = true)
        ),
        SkillGemId.FLAME_WAVE to mapOf(
            HeatStage.COLD to HeatMove("A fan of fire."),
            HeatStage.RED to HeatMove("Throws light enemies back and stops their blows."),
            HeatStage.ORANGE to HeatMove("A narrow tongue that reaches half as far again.", 4f),
            HeatStage.WHITE to HeatMove("Enemies that already burn burst.", 20f, fold = true)
        ),
        SkillGemId.SHOCKWAVE to mapOf(
            HeatStage.COLD to HeatMove("A straight wave of stone."),
            HeatStage.RED to HeatMove("Throws light enemies aside and stops their blows."),
            HeatStage.ORANGE to HeatMove("The cracks set everyone on fire.", 4f),
            HeatStage.WHITE to HeatMove("Three waves at once.", 20f, fold = true)
        ),
        SkillGemId.BRINEHOOK to mapOf(
            HeatStage.COLD to HeatMove("Drags light enemies to your feet."),
            HeatStage.RED to HeatMove("Stops the blows of those it drags."),
            HeatStage.ORANGE to HeatMove("Reaches a third further and sets them on fire.", 4f),
            HeatStage.WHITE to HeatMove("The pile at your feet bursts when the hook is home.", 20f, fold = true)
        )
    )

    fun move(skill: SkillGemId, stage: HeatStage): HeatMove = moves.getValue(skill).getValue(stage)

    /** The line in the skills screen. The heat comes from the rule itself, so it is never wrong. */
    fun describe(move: HeatMove): String = move.text +
        if (move.cost > 0f) " Costs ${move.cost.toInt()} heat" + (if (move.fold) ", adds a fold." else ".") else ""

    /** The colour a skill acts as. A repeat is as hot as the blade was when it was set off. */
    fun stage(p: ArenaPlayer, mods: SkillMods, echo: PendingEcho? = null): HeatStage =
        if (mods.coldCore) HeatStage.COLD else echo?.stage ?: TraitRules.hotter(p, HeatRules.stage(p.heat))

    fun waveHeat(hits: Int): Float = hits.coerceAtMost(WAVE_HITS_THAT_HEAT) * HEAT_PER_HIT

    fun gained(p: ArenaPlayer, amount: Float, coldHeat: Float): ArenaPlayer {
        if (coldHeat <= 0f) return HeatRules.heated(p, amount)
        val hot = HeatRules.heated(p, amount * coldHeat)
        return hot.copy(heat = hot.heat.coerceAtMost(maxOf(p.heat, HeatStage.WHITE.from - 1f)))
    }

    /** A white spell that hits folds the steel like a blow does. That is why leaving white for it can be worth it. */
    fun folded(p: ArenaPlayer, move: HeatMove, hits: Int): ArenaPlayer =
        if (move.fold && hits > 0) p.copy(folds = (p.folds + 1).coerceAtMost(HeatRules.maxFolds(p))) else p

    /** Paid at once, hit or miss. */
    fun paid(p: ArenaPlayer, move: HeatMove): ArenaPlayer =
        if (move.cost <= 0f || TreeRules.valve(p)) p else p.copy(heat = (p.heat - move.cost).coerceAtLeast(0f), heatIdle = 0f)

    /** Afterglow: a quench made by hand repeats the last skill once. A repeat can never set off another. */
    fun afterglow(before: ArenaState, after: ArenaState): ArenaState {
        val skill = before.lastSkill ?: return after
        if (before.player.afterglowCd > 0f || skill !in before.gems.skills || !before.gems.modsFor(skill).afterglow) return after
        return after.copy(
            pendingEchoes = after.pendingEchoes + PendingEcho(skill, GemRules.AFTERGLOW_DELAY, HeatRules.stage(before.player.heat), before.gems.modsFor(skill).afterPower),
            player = after.player.copy(afterglowCd = GemRules.AFTERGLOW_COOLDOWN)
        )
    }
}

/** Where the hero's shots go after a hit. Forked pieces carry no further tricks, so nothing can grow without end. */
object ShotRules {
    const val SEEK = 0.75f
    const val SHARD_LIFE = 0.42f
    private const val HERO = 0.09f

    /** The shots that fly on after hitting [target], which is already in the shot's hitIds. */
    fun afterHit(shot: ArenaProjectile, target: ArenaEnemy, enemies: List<ArenaEnemy>, hero: ArenaPlayer): List<ArenaProjectile> {
        val pieces = if (shot.fork) pieces(shot, target, enemies) else emptyList()
        val s = shot.copy(fork = false)
        if (s.jumps > 0) {
            val next = near(target, enemies, s.hitIds, SEEK).firstOrNull()
            if (next != null) return pieces + aimed(s, target.x, target.y, atan2(next.y - target.y, next.x - target.x))
                .copy(jumps = s.jumps - 1, splash = 0f, damage = s.damage * s.chainKeeps, life = maxOf(s.life, SHARD_LIFE))
        }
        return if (s.pierce) pieces + s else pieces + listOfNotNull(turned(s.copy(x = target.x, y = target.y), hero))
    }

    private fun pieces(shot: ArenaProjectile, target: ArenaEnemy, enemies: List<ArenaEnemy>): List<ArenaProjectile> {
        val seek = near(target, enemies, shot.hitIds, SEEK)
        val ahead = atan2(shot.vy, shot.vx)
        return List(SkillHeat.SHARDS) { i ->
            val e = seek.getOrNull(i)
            val a = if (e != null) atan2(e.y - target.y, e.x - target.x) else ahead + (i - 1) * 0.6f
            aimed(shot, target.x, target.y, a).copy(
                damage = shot.damage * SkillHeat.SHARD_POWER, life = SHARD_LIFE, radius = 0.04f, hitIds = setOf(target.id),
                fork = false, jumps = 0, comesBack = false, pierce = false, splash = 0f, folds = false, toll = 0f, piece = true
            )
        }
    }

    private fun near(from: ArenaEnemy, enemies: List<ArenaEnemy>, hit: Set<Long>, reach: Float): List<ArenaEnemy> = enemies
        .filter { it.awake && it.hp > 0f && !it.under && it.id !in hit && it.id != from.id && hypot(it.x - from.x, it.y - from.y) <= reach }
        .sortedBy { hypot(it.x - from.x, it.y - from.y) }

    private fun aimed(s: ArenaProjectile, x: Float, y: Float, angle: Float): ArenaProjectile {
        val v = hypot(s.vx, s.vy)
        return s.copy(x = x, y = y, vx = cos(angle) * v, vy = sin(angle) * v)
    }

    /** Homeward: at the end of its way the shot turns once, flies back through everyone and can hit them again. */
    fun turned(s: ArenaProjectile, hero: ArenaPlayer): ArenaProjectile? = if (!s.comesBack) null else
        aimed(s, s.x, s.y, atan2(hero.y - s.y, hero.x - s.x)).copy(
            comesBack = false, returning = true, pierce = true, fork = false, jumps = 0, splash = 0f, heat = 0f, folds = false,
            hitIds = emptySet(), damage = s.damage * s.homePower, life = 1.5f
        )

    /** A returning shot follows the hero, and is caught when it reaches him. */
    fun homing(s: ArenaProjectile, hero: ArenaPlayer): ArenaProjectile? = when {
        !s.returning -> s
        hypot(hero.x - s.x, hero.y - s.y) < HERO -> null
        else -> aimed(s, s.x, s.y, atan2(hero.y - s.y, hero.x - s.x))
    }
}

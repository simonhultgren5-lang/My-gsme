package com.example.data.models

/** How hot the weapon is. Hotter swings are stronger, and a hotter quench is far stronger. */
enum class HeatStage(
    val from: Float,
    val swingPower: Float,
    val swingReach: Float,
    val burn: Float,
    val quenchPower: Float,
    val quenchRadius: Float,
    val stagger: Float
) {
    COLD(0f, 1f, 1f, 0f, 0f, 0f, 0f),
    RED(25f, 1.05f, 1f, 0.10f, 0.8f, 0.46f, 0.7f),
    ORANGE(60f, 1.15f, 1.12f, 0.20f, 4.2f, 0.54f, 1.0f),
    WHITE(90f, 1.35f, 1.25f, 0.35f, 9f, 0.72f, 1.6f)
}

/**
 * White Heat: every blow heats the weapon, and the hero chooses when to quench it.
 * Quench early and it is a small burst. Hold on to white heat too long and it is lost.
 */
object HeatRules {
    const val MAX = 100f
    const val PER_SWING = 8f
    const val PER_EXTRA_TARGET = 2f
    const val MAX_EXTRA_TARGETS = 3
    const val PER_FLAME_WAVE = 10f
    /** Seconds without a blow before the weapon starts to cool, and how fast it then cools. */
    const val COOL_AFTER = 2.2f
    const val COOL_PER_SECOND = 12f
    /** White heat holds this long. Then the edge goes soft and most of the heat is lost. */
    const val WHITE_SECONDS = 5f
    const val AFTER_OVERHEAT = 30f
    /** Every blow landed at white folds the steel: the next quench is this much stronger. A heavy blow on the hero shakes out all folds, any other hit takes one. */
    const val FOLD_POWER = 0.20f
    const val MAX_FOLDS = 5
    const val QUENCH_COOLDOWN = 0.6f
    const val STOLEN_BY_SPELL = 20f

    /** Imps are cinders: a hot blade draws them in. */
    const val IMP_RUSH = 1.3f
    /** Brutes are cold slag: swings only do part of their damage until an orange or white quench cracks them. */
    const val SHELL_TAKES = 0.45f
    const val CRACK_STAGGER = 2.2f
    const val HIT_STAGGER = 0.20f
    /** After being stopped by a swing, an enemy cannot be stopped by one again for this long. */
    const val STAGGER_GUARD = 1.4f

    fun stage(heat: Float): HeatStage = HeatStage.entries.last { heat >= it.from }

    fun gain(hits: Int): Float =
        if (hits <= 0) 0f else PER_SWING + (hits - 1).coerceAtMost(MAX_EXTRA_TARGETS) * PER_EXTRA_TARGET

    fun heated(p: ArenaPlayer, amount: Float): ArenaPlayer =
        if (amount <= 0f) p else p.copy(heat = (p.heat + amount * (1f + p.tree.heat)).coerceAtMost(top(p)), heatIdle = 0f)

    fun cooled(p: ArenaPlayer, dt: Float): ArenaPlayer {
        val idle = p.heatIdle + dt
        val white = if (stage(p.heat) == HeatStage.WHITE) p.whiteTimer + dt else 0f
        if (white > 0f && TraitRules.holdsWhite(p)) return p.copy(heatIdle = 0f, whiteTimer = 0f, quenchCd = (p.quenchCd - dt).coerceAtLeast(0f))
        if (white >= whiteSeconds(p)) return p.copy(heat = AFTER_OVERHEAT, heatIdle = 0f, whiteTimer = 0f, folds = 0)
        val heat = if (idle > if (FiringFlaw.COLD_DRAUGHT in p.flaws) FiringRules.DRAUGHT_COOL_AFTER else COOL_AFTER) (p.heat - COOL_PER_SECOND * (1f - p.tree.slowCool) * dt).coerceAtLeast(0f) else p.heat
        return p.copy(heat = heat, heatIdle = idle, whiteTimer = white, quenchCd = (p.quenchCd - dt).coerceAtLeast(0f))
    }

    /** A blow that landed while the blade was already white. */
    fun folded(p: ArenaPlayer, hits: Int): ArenaPlayer =
        if (hits > 0 && stage(p.heat) == HeatStage.WHITE) p.copy(folds = (p.folds + 1).coerceAtMost(maxFolds(p))) else p

    /** True when this step ends white heat by itself. */
    fun whiteEnds(p: ArenaPlayer, dt: Float): Boolean =
        stage(p.heat) == HeatStage.WHITE && !TraitRules.holdsWhite(p) && p.whiteTimer + dt >= whiteSeconds(p)

    fun maxFolds(p: ArenaPlayer): Int = MAX_FOLDS + p.tree.folds

    /** How long white heat holds. With No Water it never ends. */
    fun whiteSeconds(p: ArenaPlayer): Float = if (Keystone.NO_WATER in p.tree.keystones) 1e9f else WHITE_SECONDS + p.tree.white

    /** Cold Forge stops the blade just short of white. */
    private fun top(p: ArenaPlayer): Float = if (Keystone.COLD_FORGE in p.tree.keystones) HeatStage.WHITE.from - 1f else MAX

    fun swingPower(p: ArenaPlayer): Float {
        val stage = stage(p.heat)
        return stage.swingPower * if (stage != HeatStage.COLD && Keystone.NO_WATER in p.tree.keystones) 1.6f else 1f
    }

    fun quenchPower(p: ArenaPlayer): Float {
        val stage = TraitRules.quenchStage(p)
        val fold = FOLD_POWER * if (Keystone.GLASS_EDGE in p.tree.keystones) 2f else 1f
        val forge = if (stage == HeatStage.ORANGE && Keystone.COLD_FORGE in p.tree.keystones) 1.7f else 1f
        return stage.quenchPower * forge * (1f + p.folds * fold)
    }

    /** Quenches that make the dash ready again. */
    fun readiesDash(p: ArenaPlayer, stage: HeatStage): Boolean =
        stage == HeatStage.RED || (stage == HeatStage.ORANGE && Keystone.COLD_FORGE in p.tree.keystones)

    fun canQuench(p: ArenaPlayer): Boolean = p.quenchCd <= 0f && Keystone.NO_WATER !in p.tree.keystones && stage(p.heat) != HeatStage.COLD
}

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
    const val PER_EXTRA_TARGET = 1f
    const val MAX_EXTRA_TARGETS = 3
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
        if (amount <= 0f || p.storm != null) p else p.copy(heat = (p.heat + amount * StatRules.heat(p.stats)).coerceAtMost(MAX), heatIdle = 0f)

    fun cooled(p: ArenaPlayer, dt: Float): ArenaPlayer {
        // A storm burns the heat by its own clock
        if (p.storm != null) return p.copy(heat = p.storm.heat, heatIdle = 0f, whiteTimer = 0f)
        val idle = p.heatIdle + dt
        val rest = (p.stormRest - dt).coerceAtLeast(0f)
        val white = if (stage(p.heat) == HeatStage.WHITE) p.whiteTimer + dt else 0f
        if (white > 0f && TraitRules.holdsWhite(p)) return p.copy(heatIdle = 0f, whiteTimer = 0f, quenchCd = (p.quenchCd - dt).coerceAtLeast(0f), stormRest = rest)
        if (white >= whiteSeconds(p)) return p.copy(heat = AFTER_OVERHEAT, heatIdle = 0f, whiteTimer = 0f, folds = 0, stormRest = rest)
        // White holds its full time, also when the hero only walks
        val heat = if (white <= 0f && idle > if (FiringFlaw.COLD_DRAUGHT in p.flaws) FiringRules.DRAUGHT_COOL_AFTER else COOL_AFTER) (p.heat - COOL_PER_SECOND * (1f - p.tree.slowCool) * dt).coerceAtLeast(0f) else p.heat
        return p.copy(heat = heat, heatIdle = idle, whiteTimer = white, quenchCd = (p.quenchCd - dt).coerceAtLeast(0f), stormRest = rest)
    }

    /** A blow that landed while the blade was already white. */
    fun folded(p: ArenaPlayer, hits: Int): ArenaPlayer =
        if (hits > 0 && stage(p.heat) == HeatStage.WHITE) p.copy(folds = (p.folds + 1).coerceAtMost(maxFolds(p))) else p

    /** True when this step ends white heat by itself. */
    fun whiteEnds(p: ArenaPlayer, dt: Float): Boolean =
        p.storm == null && stage(p.heat) == HeatStage.WHITE && !TraitRules.holdsWhite(p) && p.whiteTimer + dt >= whiteSeconds(p)

    fun maxFolds(p: ArenaPlayer): Int = if (Keystone.SHALLOW_BUCKET in p.tree) 0 else MAX_FOLDS + p.tree.folds + TraitRules.moreFolds(p)

    /** How long white heat holds. */
    fun whiteSeconds(p: ArenaPlayer): Float = (if (TreeRules.valve(p)) TreeRules.VALVE_SECONDS else if (TraitRules.lidded(p)) TraitRules.LID_WHITE else WHITE_SECONDS) + p.tree.white

    fun swingPower(p: ArenaPlayer, stage: HeatStage = stage(p.heat)): Float = stage.swingPower

    fun quenchPower(p: ArenaPlayer): Float = TraitRules.quenchStage(p).quenchPower * (1f + p.folds * FOLD_POWER) * (1f + p.hold)

    /** Quenches that make the dash ready again. */
    fun readiesDash(p: ArenaPlayer, stage: HeatStage): Boolean = stage == HeatStage.RED

    fun canQuench(p: ArenaPlayer): Boolean = p.quenchCd <= 0f && p.stormRest <= 0f && !TreeRules.valve(p) && stage(p.heat) != HeatStage.COLD
}

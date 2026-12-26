package com.example.data.models

/** The rules behind the big nodes and the keystones. The engine calls each at one moment, as it does with the traits. */
object TreeRules {
    const val ANVIL_HEAT = 6f
    const val HEEL_HITS = 3
    const val HEEL_PULL = 1.2f
    const val TURNED_FOLDS = 2
    const val TEETH_REACH = 0.24f
    const val TEETH_MORE = 1.5f
    const val TOLL_HEAT = 8f
    const val KINDLING_HEAT = 10f
    const val TIPS_MORE = 1.35f
    const val FLUE_ANGLE = 1.57f
    const val REBATE_HEAT = 15f
    const val LADLE_WIDE = 1.35f
    const val CRACK_MORE = 1.6f
    const val BOOTS_TAKES = 0.85f
    const val CREASE_NEEDS = 3
    const val JACKET_HEAL = 0.08f
    const val FEET_PACE = 1.2f
    const val CROSSING_HEAT = 12f
    const val BELL_REACH = 1.3f

    const val NAIL_ALONE = 1.6f
    const val NAIL_MORE_THAN_ONE = 0.25f
    const val MILL_POWER = 1.35f
    const val MILL_REACH = 0.65f
    const val RIVETS = 2
    const val ROAST_BURN = 3f
    const val BUCKET_HEAT = 10f
    const val TROUGH_POWER = 1.25f
    const val TROUGH_PULL = -2.2f
    const val VALVE_SECONDS = 3f
    const val VALVE_POWER = 0.8f
    const val KILN_RUNNING = 1.6f
    const val KILN_STILL = 0.85f

    private infix fun ArenaPlayer.has(s: TreeSkill) = s in tree
    private infix fun ArenaPlayer.has(k: Keystone) = k in tree

    /** Kills in a row that still count. */
    fun row(s: ArenaState): Int = if (s.comboTimer > 0f) s.comboCount else 0
    fun running(s: ArenaState): Boolean = row(s) >= PassiveTree.ROW

    /** On everything the hero deals. */
    fun dealt(s: ArenaState): Float = (1f + s.player.might) * if (!(s.player has Keystone.RUNNING_THE_KILN)) 1f else if (running(s)) KILN_RUNNING else KILN_STILL
    fun reach(s: ArenaState): Float = if (s.player has TreeSkill.BELL_RUNNER && running(s)) BELL_REACH else 1f
    fun pace(s: ArenaState): Float = if (s.player has TreeSkill.MARKET_FEET && running(s)) FEET_PACE else 1f
    fun rowReadiesDash(p: ArenaPlayer, before: Int, after: Int): Boolean = p has TreeSkill.OPEN_ROAD && after / PassiveTree.ROW > before / PassiveTree.ROW

    // --- Cleave ---
    fun mill(p: ArenaPlayer): Boolean = p has Keystone.MILL_OF_BLADES
    fun cleavePower(p: ArenaPlayer): Float = if (mill(p)) MILL_POWER else 1f
    fun cleaveReach(p: ArenaPlayer): Float = if (mill(p)) MILL_REACH else 1f
    fun close(p: ArenaPlayer, stage: HeatStage, dist: Float): Float = if (p has TreeSkill.BACK_TEETH && stage == HeatStage.WHITE && dist <= TEETH_REACH) TEETH_MORE else 1f
    fun drags(p: ArenaPlayer, hits: Int): Boolean = p has TreeSkill.HOOKED_HEEL && hits >= HEEL_HITS
    fun afterCleave(p: ArenaPlayer, hits: Int): ArenaPlayer = when {
        hits != 1 -> p
        else -> {
            // The blow itself already folded once
            val turned = if (p has TreeSkill.TWICE_TURNED && HeatRules.stage(p.heat) == HeatStage.WHITE) p.copy(folds = (p.folds + TURNED_FOLDS - 1).coerceAtMost(HeatRules.maxFolds(p))) else p
            if (p has TreeSkill.BARE_ANVIL) HeatRules.heated(turned, ANVIL_HEAT) else turned
        }
    }

    // --- Fire and Bolts ---
    fun rivets(p: ArenaPlayer): Boolean = p has Keystone.SCATTER_RIVETS
    fun toll(p: ArenaPlayer): Float = if (p has TreeSkill.SPARK_TOLL) TOLL_HEAT else 0f
    fun firstHit(p: ArenaPlayer, stage: HeatStage): Float = if (p has TreeSkill.COPPER_TIPS && stage >= HeatStage.ORANGE) TIPS_MORE else 1f
    fun waveAngle(p: ArenaPlayer, stage: HeatStage, half: Float): Float = if (p has TreeSkill.WIDE_FLUE && stage >= HeatStage.ORANGE) maxOf(half, FLUE_ANGLE) else half
    fun kindling(p: ArenaPlayer, hitABurning: Boolean): Float = if (hitABurning && p has TreeSkill.DRY_KINDLING) KINDLING_HEAT else 0f
    fun roasts(p: ArenaPlayer): Boolean = p has Keystone.SLOW_ROAST

    // --- Quench ---
    fun quenchReach(p: ArenaPlayer, stage: HeatStage): Float = if (p has TreeSkill.EMPTY_LADLE && stage == HeatStage.WHITE && p.folds == 0) LADLE_WIDE else 1f
    fun quenchPower(p: ArenaPlayer, stage: HeatStage, hits: Int): Float = when {
        p has Keystone.ONE_GOOD_NAIL && stage == HeatStage.WHITE -> if (hits == 1) NAIL_ALONE else NAIL_MORE_THAN_ONE
        p has Keystone.UNDERTOW_TROUGH && stage == HeatStage.ORANGE -> TROUGH_POWER
        p has Keystone.UNDERTOW_TROUGH && stage == HeatStage.WHITE -> 0f
        else -> 1f
    }
    fun crackPower(p: ArenaPlayer, stage: HeatStage): Float = if (p has TreeSkill.CRACK_LINE && stage == HeatStage.ORANGE) CRACK_MORE else 1f
    fun quenchPush(p: ArenaPlayer, stage: HeatStage, push: Float): Float = if (p has Keystone.UNDERTOW_TROUGH && stage == HeatStage.ORANGE) TROUGH_PULL else push
    fun afterQuench(p: ArenaPlayer, stage: HeatStage, cracked: Boolean, auto: Boolean): ArenaPlayer {
        val left = when {
            auto -> 0f
            stage == HeatStage.RED && p has Keystone.SHALLOW_BUCKET -> BUCKET_HEAT
            stage == HeatStage.ORANGE && cracked && p has TreeSkill.HEAT_REBATE -> REBATE_HEAT
            else -> 0f
        }
        val hot = if (left > p.heat) p.copy(heat = left) else p
        return if (stage == HeatStage.RED && !auto && p has TreeSkill.QUICK_DIP) hot.copy(cleaveCd = 0f, boltCd = 0f, flameCd = 0f, shockCd = 0f, hookCd = 0f) else hot
    }

    // --- White heat that runs out ---
    fun valve(p: ArenaPlayer): Boolean = p has Keystone.SHUT_THE_VALVE
    fun jacket(p: ArenaPlayer): Float = if (p has TreeSkill.STEAM_JACKET) p.maxHp * JACKET_HEAL else 0f

    // --- Being hit ---
    fun takes(p: ArenaPlayer): Float = (1f - StatRules.shield(p)) * (if (p has TreeSkill.BRACED_BOOTS && p.dashCd > 0f) BOOTS_TAKES else 1f) * if (p.storm != null) StormRules.TAKES else 1f
    fun keepsHeat(p: ArenaPlayer): Boolean = p has TreeSkill.LOW_APRON && p.hp < p.maxHp * 0.5f
    /** What is left of the folds after a heavy blow. */
    fun foldsAfterHeavy(p: ArenaPlayer): Int = if (!TraitRules.crowned(p) && p has TreeSkill.LAST_CREASE && p.folds >= CREASE_NEEDS) 1 else 0
}

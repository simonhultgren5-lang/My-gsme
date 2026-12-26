package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class HeadHandTest {
    private fun imp(id: Long, x: Float, y: Float = 0f, hp: Float = 1e6f) = ArenaEnemy(id, ArenaEnemyType.IMP, x, y, hp, 1e6f, 1f, 0.0001f, awake = true, attackCd = 99f)
    private fun hero(vararg t: Pair<TraitId, Boolean>, heat: Float = 0f, foes: List<ArenaEnemy> = listOf(imp(1, 0.15f))): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 16))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, traits = t.toMap(), facingX = 1f, facingY = 0f), enemies = foes)
    }
    private fun ArenaState.run(t: Float): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f) }; return s }
    private fun ArenaState.hurt() = copy(player = player.copy(sinceHurt = 0f))
    private fun cut(s: ArenaState) = ArenaEngine.castSkill(s.copy(player = s.player.copy(cleaveCd = 0f)), SkillGemId.CLEAVE)

    @Test fun theirNumbersCount() {
        fun with(slot: EquipmentSlot?) = ArenaState.initial(HeroLoadout(heroLevel = 16, equipped = if (slot == null) emptyMap() else mapOf(slot to Item("a", slot, quality = 1))))
        assertEquals(0.04f, with(EquipmentSlot.HELMET).player.stats.resistance - with(null).player.stats.resistance, 0.001f)
        assertEquals(1.04f, TreeRules.dealt(with(EquipmentSlot.RING)), 0.001f)
    }

    @Test fun theyDropFromActThreeAndTheFirstComesSoon() {
        for (act in 1..2) assertTrue(List(3000) { LootRules.find(act, it % 2 == 0, Random(it)) }.none { it.slot == EquipmentSlot.HELMET || it.slot == EquipmentSlot.RING })
        val done = ActOneProgress(clearedZones = ActOneZone.entries.filter { it.act < 3 }.toSet())
        var s = ArenaState.initial(HeroLoadout(heroLevel = 15, act = done, backpack = listOf(Item("b", EquipmentSlot.BOOTS)))).copy(actRun = ActOneRun(ActOneZone.BELL_FOUNDRY))
        val first = LootRules.steelDrop(s); s = s.copy(backpack = s.backpack + first)
        assertEquals(listOf(EquipmentSlot.HELMET, EquipmentSlot.RING), listOf(first.slot, LootRules.steelDrop(s).slot))
    }

    @Test fun nearCoalWarmsWhoeverIsNotHurt() {
        val t = TraitId.NEAR_COAL to false
        assertEquals(1.4f, cut(hero(t)).player.heat / cut(hero()).player.heat, 0.01f)
        assertEquals(cut(hero()).player.heat, cut(hero(t).hurt()).player.heat, 0.01f)
    }

    @Test fun reboundAndBellChangeTheReach() {
        fun reach(s: ArenaState) = TraitRules.quenchRadius(s.player)
        val plain = reach(hero(heat = 65f))
        assertEquals(1.3f, reach(hero(TraitId.REBOUND_QUENCH to false, heat = 65f).hurt()) / plain, 0.01f)
        assertEquals(1f, reach(hero(TraitId.REBOUND_QUENCH to false, heat = 65f)) / plain, 0.01f)
        val bell = hero(TraitId.QUENCH_BELL to false, heat = 65f)
        assertEquals(TraitRules.BELL_NARROW, reach(bell) / plain, 0.01f)
        val killed = bell.copy(enemies = listOf(imp(1, 0.2f, hp = 0f), imp(2, 0.9f))).run(0.1f)
        assertEquals(TraitRules.BELL_WIDE, reach(killed) / plain, 0.02f)
        assertEquals(TraitRules.BELL_NARROW, reach(killed.run(1.2f).let { it.copy(player = it.player.copy(heat = 65f)) }) / plain, 0.02f)
    }

    @Test fun aCrowdIsStruckTwice() {
        fun lost(n: Int, vararg t: Pair<TraitId, Boolean>): Float { val s = cut(hero(*t, foes = List(n) { imp(it + 1L, 0.12f + it * 0.02f, it * 0.03f - 0.05f) })).run(0.6f); return s.enemies.sumOf { (1e6f - it.hp).toDouble() }.toFloat() }
        assertTrue(cut(hero(TraitId.CROWD_STRIKE to false, foes = List(4) { imp(it + 1L, 0.15f, it * 0.05f) })).pendingEchoes.any { it.power == 0.25f })
        assertTrue(cut(hero(TraitId.CROWD_STRIKE to false, foes = List(3) { imp(it + 1L, 0.15f, it * 0.05f) })).pendingEchoes.isEmpty())
        assertTrue(lost(5, TraitId.CROWD_STRIKE to false) > lost(5))
        // The second strike never sets off a third
        assertTrue(cut(hero(TraitId.CROWD_STRIKE to true, foes = List(5) { imp(it + 1L, 0.15f, it * 0.05f) })).run(0.5f).pendingEchoes.isEmpty())
    }

    @Test fun theAbilityAfterADashIsHotter() {
        val s = ArenaEngine.triggerDash(hero(TraitId.NEXT_TEMPER to true, heat = 30f), 1f, 0f)
        assertEquals(2, s.player.temper)
        assertEquals(HeatStage.ORANGE, SkillHeat.stage(s.player, s.gems.modsFor(SkillGemId.CLEAVE)))
        val once = cut(s); assertEquals(1, once.player.temper); assertEquals(0, cut(once).player.temper)
        assertEquals(HeatStage.RED, HeatRules.stage(once.player.heat))
    }

    @Test fun redChainNeverKeepsItselfGoing() {
        val many = List(20) { imp(it + 1L, 0.1f, it * 0.01f) }
        for (best in listOf(false, true)) {
            val s = ArenaEngine.triggerQuench(hero(TraitId.RED_CHAIN to best, heat = 30f, foes = many))
            assertTrue(s.player.heat > 10f && HeatRules.stage(s.player.heat) == HeatStage.COLD)
        }
        assertEquals(0f, ArenaEngine.triggerQuench(hero(TraitId.RED_CHAIN to true, heat = 65f, foes = many)).player.heat, 0f)
    }

    @Test fun waitingAtWhiteIsPaidAndAHitTakesIt() {
        val s = hero(TraitId.WHITE_HOLD to false, heat = 95f, foes = emptyList()).let { it.copy(player = it.player.copy(heatIdle = 0f)) }.run(2.4f)
        assertEquals(0.31f, s.player.hold, 0.03f)
        assertEquals(1f + s.player.hold, HeatRules.quenchPower(s.player) / HeatRules.quenchPower(s.player.copy(hold = 0f)), 0.001f)
        assertEquals(0f, ArenaEngine.triggerQuench(s).player.hold, 0f)
        assertEquals(0f, s.copy(player = s.player.copy(heat = 40f)).run(0.04f).player.hold, 0f)
    }

    @Test fun theCrownAndTheLid() {
        val crown = hero(TraitId.TEMPER_CROWN to false, heat = 95f)
        assertEquals(HeatRules.maxFolds(hero().player) + 2, HeatRules.maxFolds(crown.player))
        assertTrue(TraitRules.quenchRadius(crown.player.copy(folds = 7)) > TraitRules.quenchRadius(crown.player.copy(folds = 5)) * 1.2f)
        val lid = ArenaEngine.triggerQuench(hero(TraitId.STEADY_LID to false, heat = 65f))
        assertTrue(lid.player.lid)
        assertFalse(ArenaEngine.triggerQuench(hero(TraitId.STEADY_LID to false, heat = 30f)).player.lid)
        assertEquals(TraitRules.LID_WHITE, HeatRules.whiteSeconds(lid.player), 0f)
        val t = MobTurn(lid, lid.player, mutableListOf(), mutableListOf(), mutableListOf(), mutableListOf(), mutableListOf(), 1L, 0f, Random(1))
        assertFalse(t.hurt(50f)); assertFalse(t.player.lid); assertEquals(lid.player.hp, t.player.hp, 0f)
        t.player = t.player.copy(invulnTimer = 0f); assertTrue(t.hurt(50f))
    }

    @Test fun everyThirdBlowJumpsAndAMissStartsOver() {
        var s = hero(TraitId.THIRD_BLOW to false)
        s = cut(s); assertEquals(0f, s.player.heat, 0f); s = cut(s); assertEquals(0f, s.player.heat, 0f); assertEquals(2, s.player.studs)
        assertEquals(HeatStage.RED, HeatRules.stage(cut(s).player.heat))
        assertEquals(0, cut(s.copy(enemies = listOf(imp(1, 5f)))).player.studs)
    }

    @Test fun edricOnlyCountsWithAHelmetOn() {
        val act = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), favours = mapOf(Favour.FIRST_LID to FavourState.TAKEN))
        val r = ArenaEnemy(1L, ArenaEnemyType.BELL_RINGER, 1f, 1f, 9f, 9f, 1f, 0f, awake = true, move = MobMove.TOLL, telegraphTimer = 0.5f)
        val was = hero().copy(act = act, actRun = ActOneRun(ActOneZone.BELL_FOUNDRY), enemies = listOf(r))
        val now = was.copy(enemies = listOf(r.copy(move = MobMove.NONE, telegraphTimer = 0f)))
        assertEquals(0, FavourRules.watch(was, now).favour.counts[Favour.FIRST_LID])
        assertEquals(1, FavourRules.watch(was, now.copy(equipped = mapOf(EquipmentSlot.HELMET to Item("h", EquipmentSlot.HELMET)))).favour.counts[Favour.FIRST_LID])
    }
}

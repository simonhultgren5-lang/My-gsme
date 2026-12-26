package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class HordeTest {
    private fun imp(id: Long, x: Float, hp: Float = 40f) = ArenaEnemy(id, ArenaEnemyType.IMP, x, 0f, hp, 40f, 1f, 0f).copy(awake = true, speed = 0f)
    private fun run(heat: Float, first: Float = 0f): ArenaState {
        var s = ArenaState.initial().let { it.copy(enemies = listOf(imp(1, -0.15f, first)) + (2L..6L).map { i -> imp(i, -0.15f + (i - 1) * 0.2f, 20f) } + imp(9, 0.8f, 20f).copy(y = 0.8f), player = it.player.copy(x = -0.9f, y = -0.9f, heat = heat)) }
        repeat(12) { s = ArenaEngine.step(s.copy(player = s.player.copy(invulnTimer = 1f)), 0.02f, 0f, 0f) }
        return s
    }

    @Test fun aKillAtWhiteRunsThroughThePack() {
        val left = run(95f).enemies.map { it.id }.toSet()
        assertTrue("The one beside the fallen goes along", 1L !in left && 2L !in left)
        assertTrue("It fades before it has eaten the whole line", left.size in 2..5 && 9L in left)
        assertEquals("Not without white heat", 6, run(50f).enemies.size)
    }

    @Test fun killsInARowGiveSpeedUpToALimit() {
        assertEquals(1f, HordeRules.pace(9), 0f)
        assertEquals(1.07f, HordeRules.pace(10), 0.001f)
        assertEquals(1.35f, HordeRules.pace(500), 0.001f)
        fun walked(row: Int): Float = ArenaState.initial().let { ArenaEngine.step(it.copy(enemies = listOf(imp(1, 3f)), comboCount = row, comboTimer = 2f), 0.04f, 1f, 0f).player.x - it.player.x }
        assertTrue(walked(50) > walked(0) * 1.3f)
    }

    @Test fun theExtraBodiesAreWorthLess() {
        val s = ArenaEngine.startZone(ArenaState.initial(), ActOneZone.ASHFORD_FIELDS)
        val plan = ActOneZone.ASHFORD_FIELDS.totalEnemies
        assertTrue(s.enemies.size > plan)
        assertEquals(s.enemies.size - plan, s.enemies.count { it.worth < 1f })
    }

    private fun wearing(t: TraitId, living: Boolean = false, heat: Float = 0f, folds: Int = 0, vararg foes: ArenaEnemy) =
        ArenaState.initial().let { it.copy(enemies = foes.toList() + imp(99, 6f), player = it.player.copy(x = 0f, y = 0f, heat = heat, folds = folds, traits = mapOf(t to living), invulnTimer = 1f)) }
    private fun ArenaState.go(n: Int): ArenaState { var s = this; repeat(n) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }; return s }

    @Test fun deepTraitsOnlyComeFromTheForge() {
        repeat(200) { n -> val r = kotlin.random.Random(n)
            assertTrue((LootRules.pair(setOf(TraitId.COLD_BITE), random = r) + LootRules.surprise(r)).all { it.trait!!.act == 1 })
            assertTrue(ShopRules.stock(10, TraitId.common.toSet(), emptyMap(), r).all { it.item.trait!!.act == 1 })
        }
        assertTrue(LootRules.pair(TraitId.common.toSet(), act = 4)[0].trait!!.act > 1)
        assertEquals(EquipmentSlot.entries.toSet(), TraitId.entries.filter { it.act > 1 }.map { it.slot }.toSet())
    }

    @Test fun slagEdgeLeavesFireAtOrange() {
        val s = ArenaEngine.triggerQuench(wearing(TraitId.SLAG_EDGE, heat = 70f))
        assertEquals(1, s.pools.size)
        val burnt = s.copy(hitStopRemaining = 0f, enemies = s.enemies + imp(3, 0.2f, 4000f)).go(20)
        assertTrue(burnt.enemies.first { it.id == 3L }.hp < 4000f)
        assertEquals(0, ArenaEngine.triggerQuench(wearing(TraitId.SLAG_EDGE, heat = 30f)).pools.size)
        assertTrue(s.copy(hitStopRemaining = 0f).go(200).pools.isEmpty())
    }

    @Test fun tongsGripTakesThemAlong() {
        val s = ArenaEngine.triggerDash(wearing(TraitId.TONGS_GRIP, true, 0f, 0, imp(1, 0.12f)), 1f, 0f).go(6)
        val e = s.enemies.first { it.id == 1L }
        assertTrue("moved ${e.x}", e.x > 0.3f && kotlin.math.hypot(e.x - s.player.x, e.y - s.player.y) < 0.35f)
        assertEquals("Heat once for each", 5f, s.player.heat, 0.5f)
    }

    @Test fun bellowsPlateTurnsLostFoldsIntoAWave() {
        fun after(t: TraitId) = wearing(t, heat = 95f, folds = 3, foes = arrayOf(imp(1, 0.05f, 9000f).copy(damage = 5f, telegraphTimer = 0.01f, telegraphRadius = 0.3f), imp(2, 0.4f, 9000f).copy(speed = 0f)))
            .let { it.copy(player = it.player.copy(invulnTimer = 0f)) }.go(2)
        assertEquals(2, after(TraitId.BELLOWS_PLATE).player.folds)
        assertTrue(after(TraitId.BELLOWS_PLATE).enemies.first { it.id == 2L }.hp < 9000f)
        assertEquals(9000f, after(TraitId.LAST_COAL).enemies.first { it.id == 2L }.hp, 0f)
    }

    @Test fun runningFireBurstsAtOrange() {
        assertFalse(HordeRules.bursts(ArenaPlayer(heat = 70f)))
        assertTrue(HordeRules.bursts(ArenaPlayer(heat = 70f, traits = mapOf(TraitId.RUNNING_FIRE to false))))
        assertFalse(HordeRules.bursts(ArenaPlayer(heat = 40f, traits = mapOf(TraitId.RUNNING_FIRE to false))))
    }
}

package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class HeatTest {
    private fun state(heat: Float, vararg types: ArenaEnemyType): ArenaState {
        val s = ArenaState.initial()
        return s.copy(
            player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f),
            enemies = types.mapIndexed { i, t -> ArenaEnemy(i + 1L, t, 0.2f, 0.02f * i, 5000f, 5000f, 5f, t.speed) }
        )
    }
    private fun ArenaState.lost(i: Int = 0) = enemies[i].maxHp - enemies[i].hp

    @Test fun blowsHeatTheWeaponAndRestCoolsIt() {
        var s = ArenaEngine.triggerCleave(state(0f, ArenaEnemyType.IMP))
        assertEquals(HeatRules.PER_SWING, s.player.heat, 0.01f)
        assertEquals(0f, ArenaEngine.triggerCleave(state(0f)).player.heat, 0f)
        s = s.copy(enemies = emptyList())
        repeat(200) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }
        assertEquals(0f, s.player.heat, 0f)
    }

    @Test fun coldWeaponCannotQuenchAndQuenchSpendsAllHeat() {
        assertEquals(0, ArenaEngine.triggerQuench(state(10f, ArenaEnemyType.IMP)).player.quenches)
        val s = ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP))
        assertEquals(0f, s.player.heat, 0f)
        assertEquals(HeatStage.WHITE, s.player.lastQuench)
    }

    @Test fun waitingForWhiteBeatsManySmallQuenches() {
        val perHeat = listOf(HeatStage.RED, HeatStage.ORANGE, HeatStage.WHITE).map { it.quenchPower / it.from }
        assertEquals(perHeat.sorted(), perHeat)
    }

    @Test fun whiteHeatIsLostWhenHeldTooLong() {
        var p = ArenaPlayer(heat = 95f)
        repeat(260) { p = HeatRules.cooled(p.copy(heatIdle = 0f), 0.02f) }
        assertTrue(p.heat <= HeatRules.AFTER_OVERHEAT)
    }

    @Test fun blowsAtWhiteFoldTheSteelAndAHitTakesOne() {
        var s = state(95f, ArenaEnemyType.IMP)
        repeat(7) { s = ArenaEngine.triggerCleave(s.copy(player = s.player.copy(cleaveCd = 0f))) }
        assertEquals(HeatRules.MAX_FOLDS, s.player.folds)
        assertEquals(HeatStage.WHITE.quenchPower * 2f, HeatRules.quenchPower(s.player), 0.01f)
        s = s.copy(hitStopRemaining = 0f, enemies = s.enemies.map { it.copy(x = 0.05f, y = 0f, staggerTimer = 0f, telegraphTimer = 0.01f, telegraphRadius = 0.3f) })
        s = ArenaEngine.step(s, 0.02f, 0f, 0f)
        assertEquals(HeatRules.MAX_FOLDS - 1, s.player.folds)
        assertEquals(0, ArenaEngine.triggerCleave(state(80f, ArenaEnemyType.IMP)).player.folds)
    }

    @Test fun redQuenchReadiesTheDash() {
        val s = state(30f, ArenaEnemyType.IMP)
        assertEquals(0f, ArenaEngine.triggerQuench(s.copy(player = s.player.copy(dashCd = 2f))).player.dashCd, 0f)
    }

    @Test fun slagMustBeCrackedByAHotQuench() {
        assertTrue(ArenaEngine.triggerQuench(state(30f, ArenaEnemyType.BRUTE)).enemies[0].shell)
        val s = ArenaEngine.triggerQuench(state(65f, ArenaEnemyType.BRUTE))
        assertFalse(s.enemies[0].shell)
        assertTrue(s.enemies[0].staggerTimer > 1f)
        val brute = ArenaEngine.triggerCleave(state(0f, ArenaEnemyType.BRUTE)).lost()
        val imp = ArenaEngine.triggerCleave(state(0f, ArenaEnemyType.IMP)).lost()
        assertTrue(brute < imp)
    }

    @Test fun aSwingStopsAnImpButNotForever() {
        var s = state(0f, ArenaEnemyType.IMP)
        s = s.copy(enemies = s.enemies.map { it.copy(telegraphTimer = 0.2f) })
        s = ArenaEngine.triggerCleave(s)
        assertEquals(0f, s.enemies[0].telegraphTimer, 0f)
        s = s.copy(player = s.player.copy(cleaveCd = 0f), enemies = s.enemies.map { it.copy(telegraphTimer = 0.2f) })
        assertTrue(ArenaEngine.triggerCleave(s).enemies[0].telegraphTimer > 0f)
    }

    @Test fun redKnocksALeaderBackOnlyOnceInAWhile() {
        fun red(rank: MobRank, s0: ArenaState = state(30f, ArenaEnemyType.BRUTE).let { it.copy(enemies = it.enemies.map { e -> e.copy(rank = rank, awake = true, shell = false) }) }) =
            ArenaEngine.triggerQuench(s0.copy(player = s0.player.copy(heat = 30f, quenchCd = 0f)))
        // Some time passes: the knock is over, but he still stands on his guard
        fun later(s: ArenaState, t: Float) = s.copy(hitStopRemaining = 0f, enemies = s.enemies.map { it.copy(staggerTimer = (it.staggerTimer - t).coerceAtLeast(0f), staggerGuard = (it.staggerGuard - t).coerceAtLeast(0f), x = 0.2f, y = 0f) })
        val first = red(MobRank.ELITE)
        assertTrue(first.enemies[0].staggerTimer > 0.5f)
        val soon = red(MobRank.ELITE, later(first, 0.8f))
        assertEquals("He stands", 0f, soon.enemies[0].staggerTimer, 0f)
        assertTrue("But it hurts", soon.enemies[0].hp < first.enemies[0].hp)
        assertTrue("After a while it works again", red(MobRank.ELITE, later(first, 2.2f)).enemies[0].staggerTimer > 0.5f)
        assertTrue("Ordinary ones always give way", red(MobRank.NORMAL, later(red(MobRank.NORMAL), 0.8f)).enemies[0].staggerTimer > 0.5f)
        val white = later(first, 0.8f).let { ArenaEngine.triggerQuench(it.copy(player = it.player.copy(heat = 95f, quenchCd = 0f))) }
        assertTrue("White always stops him", white.enemies[0].staggerTimer > 1f)
    }
}

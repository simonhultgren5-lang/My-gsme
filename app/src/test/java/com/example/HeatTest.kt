package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class HeatTest {
    private fun state(heat: Float, vararg types: ArenaEnemyType): ArenaState {
        val s = ArenaState.initial(1, 0f)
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
        s = s.copy(enemies = emptyList(), spawnQueue = 9, spawnTimer = 99f)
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
}

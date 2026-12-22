package com.example

import com.example.data.models.ArenaBoon
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaEngineTest {

    @Test
    fun arenaLoopRunsCleanlyAcrossCombatAndSkills() {
        var state = ArenaState.initial(playerLevel = 55, magicFindPercent = 35f)
        repeat(600) { tick ->
            state = ArenaEngine.step(state, 0.016f, 0.35f, -0.25f)
            if (tick % 30 == 0) state = ArenaEngine.triggerCleave(state)
            if (tick % 90 == 0) state = ArenaEngine.triggerBolt(state)
            if (tick % 160 == 0) state = ArenaEngine.triggerDash(state, 0.5f, 0.5f)
            if (state.phase == ArenaPhase.LEVEL_UP) {
                state = ArenaEngine.chooseBoon(state, state.boonChoices.firstOrNull() ?: ArenaBoon.WIDE_CLEAVE)
            }
            if (state.phase == ArenaPhase.VICTORY || state.phase == ArenaPhase.DEFEAT) {
                return@repeat
            }
        }
        assertTrue("Expected time to advance", state.elapsedSeconds > 0f)
        assertTrue("Expected player HP valid", !state.player.hp.isNaN())
    }

    @Test
    fun initialStateHasEnemiesQueued() {
        val state = ArenaState.initial(playerLevel = 1, magicFindPercent = 0f)
        assertEquals(ArenaPhase.PLAYING, state.phase)
        assertTrue(state.spawnQueue > 0)
    }
}

package com.example

import com.example.data.models.ActOneZone
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaEngineTest {

    @Test
    fun aZoneRunsCleanlyAcrossCombatAndSkills() {
        var state = ArenaEngine.startZone(ArenaState.initial(), ActOneZone.ASHFORD_FIELDS)
        repeat(600) { tick ->
            state = ArenaEngine.step(state, 0.016f, -0.35f, -0.25f)
            if (tick % 30 == 0) state = ArenaEngine.triggerCleave(state)
            if (tick % 90 == 0) state = ArenaEngine.triggerBolt(state)
            if (tick % 160 == 0) state = ArenaEngine.triggerDash(state, 0.5f, 0.5f)
        }
        assertTrue("Expected time to advance", state.elapsedSeconds > 0f)
        assertTrue("Expected player HP valid", !state.player.hp.isNaN())
    }

    @Test
    fun theVillageIsQuiet() {
        var state = ArenaState.initial()
        repeat(100) { state = ArenaEngine.step(state, 0.04f, 0f, 0f) }
        assertEquals(ArenaPhase.PLAYING, state.phase)
        assertTrue(state.enemies.isEmpty())
    }
}

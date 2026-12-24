package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class SaltTest {
    private val actOne = ActOneZone.entries.filter { it.act == 1 }.toSet()
    private fun lane(dist: Float = 0.7f): ArenaState {
        val s = ArenaState.initial()
        val e = ArenaEnemy(1L, ArenaEnemyType.TUGMUSSEL, dist, 0f, 500f, 500f, 10f, 0.3f, awake = true)
        return s.copy(enemyLevel = 11, player = s.player.copy(x = 0f, y = 0f, hp = 500f, maxHp = 500f), enemies = listOf(e))
    }
    private fun ArenaState.until(limit: Float = 6f, stop: (ArenaState) -> Boolean): ArenaState { var s = this; var t = 0f; while (t < limit && !stop(s)) { s = ArenaEngine.step(s, 0.02f, 0f, 0f); t += 0.02f }; return s }

    @Test fun theFordOpensWhenTheWardenIsDeadAndDoesNotCloseTheGreatForge() {
        assertNull(ActOneRules.startZone(ActOneProgress(actOne - ActOneZone.FORGE_DEPTHS), ActOneZone.WHITE_FORD))
        val done = ActOneProgress(actOne)
        assertNotNull(ActOneRules.startZone(done, ActOneZone.WHITE_FORD))
        assertTrue("an old save that finished Act 1 keeps the forge and the forms", done.isComplete && FiringRules.isOpen(done) && GemRules.formSockets(done) == 1)
        assertTrue(ActOneRules.availableQuests(done).contains(ActOneQuest.SALT_IN_THE_WELL))
        repeat(40) { assertTrue(FiringRules.cards(3).all { it.zone.act == 1 }) }
    }

    @Test fun theFordGivesWhatTheSecondActMayGive() {
        assertEquals(2, LootRules.act(ActOneRun(ActOneZone.WHITE_FORD)))
        assertEquals(1, LootRules.act(ActOneRun(ActOneZone.FORGE_DEPTHS)))
        val s = ArenaEngine.startZone(ArenaState.initial().copy(act = ActOneProgress(actOne)), ActOneZone.WHITE_FORD)
        assertEquals(ActOneZone.WHITE_FORD, s.actRun?.zone)
        assertTrue(s.enemies.any { it.type == ArenaEnemyType.TUGMUSSEL } && s.enemies.none { it.type == ArenaEnemyType.MENDER })
    }

    @Test fun theRopeReelsHimInWithoutHurting() {
        val caught = lane().until { it.player.pull != null }
        assertNotNull("it throws within six seconds", caught.player.pull)
        val hp = caught.player.hp
        val far = Math.hypot((caught.enemies[0].x - caught.player.x).toDouble(), (caught.enemies[0].y - caught.player.y).toDouble())
        val after = caught.until(1f) { it.player.pull == null }
        val near = Math.hypot((after.enemies[0].x - after.player.x).toDouble(), (after.enemies[0].y - after.player.y).toDouble())
        assertTrue("from $far to $near", near < 0.3 && near < far)
        assertEquals(hp, after.player.hp, 0.01f)
    }

    @Test fun dashAndQuenchSnapTheRope() {
        val caught = lane().until { it.player.pull != null }
        assertNull(ArenaEngine.triggerDash(caught, 0f, 1f).player.pull)
        assertNull(ArenaEngine.triggerQuench(caught.copy(player = caught.player.copy(heat = 30f))).player.pull)
        assertNull("and so does stopping the mussel", ArenaEngine.step(caught.copy(enemies = caught.enemies.map { it.copy(staggerTimer = 1f) }), 0.02f, 0f, 0f).player.pull)
    }

    @Test fun whoeverStepsOutOfTheLaneIsNotCaught() {
        var s = lane().until { it.enemies[0].move == MobMove.HOOK && it.enemies[0].telegraphTimer in 0.01f..0.40f }
        assertEquals(MobMove.HOOK, s.enemies[0].move)
        repeat(40) { s = ArenaEngine.step(s, 0.02f, 0f, 1f) }
        assertNull(s.player.pull)
    }
}

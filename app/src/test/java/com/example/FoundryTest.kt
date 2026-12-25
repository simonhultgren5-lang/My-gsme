package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FoundryTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet())
    private val map = ActMap(listOf(MapRoom(MapRect(-1f, -1f, 1f, 1f), RoomKind.FIGHT)), emptyList(), emptyList(), emptyList(), emptyList())
    private fun foe(id: Long, x: Float, y: Float, hp: Float = 1e5f, type: ArenaEnemyType = ArenaEnemyType.IMP) = ArenaEnemy(id, type, x, y, hp, hp, 0f, 0.0001f, awake = true, room = 0)
    private val lane = BronzePour(1, -1f, 0f, 0f, 2f, 0)
    private fun field(heat: Float = 0f, pour: BronzePour = lane, y: Float = 0f, vararg foes: ArenaEnemy = arrayOf(foe(9, -0.9f, -0.9f))): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 17, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = y, heat = heat, critChance = 0f), map = map, pours = listOf(pour), enemies = foes.toList(), actRun = ActOneRun(ActOneZone.BELL_FOUNDRY))
    }
    private fun ArenaState.run(t: Float): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f) }; return s }

    @Test fun theChannelWarnsBeforeItBurns() {
        val s = field(pour = lane.copy(t = FoundryRules.REST))
        assertEquals("Nothing while it only glows", s.player.hp, s.run(FoundryRules.WARN - 0.1f).player.hp, 0.01f)
        assertTrue(s.run(FoundryRules.WARN + 0.2f).player.hp < s.player.hp * 0.93f)
        assertEquals("Beside it nobody burns", s.player.hp, s.copy(player = s.player.copy(y = 0.22f)).run(3f).player.hp, 0.01f)
        assertEquals("And it goes hard again", 0f, s.run(FoundryRules.ROUND - FoundryRules.REST + 0.1f).pours[0].t, 0.2f)
    }

    @Test fun itRestsWithoutAFightAndNeverKillsHim() {
        assertEquals(1f, field(pour = lane.copy(t = 1f), foes = emptyArray()).run(3f).pours[0].t, 0.001f)
        val weak = field(pour = lane.copy(t = FoundryRules.HOT_FROM)).let { it.copy(player = it.player.copy(hp = 3f)) }
        assertTrue(weak.run(2f).player.hp >= 1f)
    }

    @Test fun enemiesBurnInItAndLeadersMuchLess() {
        val s = field(y = 0.8f, pour = lane.copy(t = FoundryRules.HOT_FROM), foes = arrayOf(foe(1, 0.3f, 0f), foe(2, 0.5f, 0f).copy(rank = MobRank.ELITE), foe(3, 0.3f, -0.6f))).run(3f)
        fun lost(id: Long) = 1f - s.enemies.first { it.id == id }.hp / 1e5f
        assertTrue("${lost(1)}", lost(1) in 0.2f..0.45f)
        assertTrue("${lost(2)}", lost(2) < 0.06f)
        assertEquals(0f, lost(3), 0f)
    }

    @Test fun theBladeWarmsBesideItButNotToWhite() {
        val s = field(heat = 30f, y = 0.25f, pour = lane.copy(t = FoundryRules.HOT_FROM))
        assertTrue(s.run(1.5f).player.heat > 45f)
        assertTrue(HeatRules.stage(field(heat = 78f, y = 0.25f, pour = lane.copy(t = FoundryRules.HOT_FROM)).run(3f).player.heat) < HeatStage.WHITE)
        assertTrue("Far away it cools as always", field(heat = 30f, y = 0.8f, pour = lane.copy(t = FoundryRules.HOT_FROM)).run(3.5f).player.heat < 30f)
    }

    @Test fun aQuenchBurstsTheWholeChannelAndHardensIt() {
        fun after(t: Float) = ArenaEngine.triggerQuench(field(heat = 65f, y = 0.25f, pour = lane.copy(t = t), foes = arrayOf(foe(1, 0.9f, 0.1f), foe(2, 0.9f, 0.85f)))).run(0.1f)
        val hot = after(FoundryRules.HOT_FROM + 0.5f)
        assertTrue("Far along the channel", hot.enemies.first { it.id == 1L }.hp < 1e5f)
        assertEquals("But not beside it", 1e5f, hot.enemies.first { it.id == 2L }.hp, 0f)
        assertTrue(hot.pours[0].t < 0.2f)
        assertEquals("A cold channel does nothing", 1e5f, after(1f).enemies.first { it.id == 1L }.hp, 0f)
    }

    @Test fun theBellCallsTheBronzeUnlessABlowStopsIt() {
        val ringer = foe(1, 0.35f, 0f, type = ArenaEnemyType.BELL_RINGER).copy(attackCd = 9f)
        val s = field(foes = arrayOf(ringer, foe(2, 0.6f, 0.3f))).let { it.copy(player = it.player.copy(facingX = 1f, facingY = 0f)) }
        var up = s; var n = 0
        while (up.enemies.first().move != MobMove.TOLL && n++ < 100) up = up.run(0.02f)
        assertEquals("He lifts his arm", MobMove.TOLL, up.enemies.first().move)
        val rung = up.run(MobMove.TOLL.windUp + 0.1f)
        assertTrue("The channel begins", rung.pours[0].warns)
        assertTrue("They go wild", rung.enemies.first { it.id == 2L }.mind.rage > 1f)
        val hit = ArenaEngine.castSkill(up.copy(enemies = up.enemies.map { it.copy(staggerGuard = 1f) }), SkillGemId.CLEAVE).run(MobMove.TOLL.windUp + 0.1f)
        assertTrue("Stopped", !hit.pours[0].warns && hit.enemies.first { it.id == 2L }.mind.rage <= 0f)
    }

    @Test fun everyMapHasChannelsThatNothingStandsIn() {
        repeat(300) { n ->
            val m = ActMap.build(ActOneZone.BELL_FOUNDRY)
            val crusts = SaltRules.crusts(ActOneZone.BELL_FOUNDRY, m, emptySet(), Random(n)).map { it.x to it.y }
            val p = FoundryRules.make(ActOneZone.BELL_FOUNDRY, m, crusts, Random(n))
            assertTrue("Enough of them: ${p.size}", p.size >= 6)
            assertTrue(p.none { it.room == m.fightRooms.first() })
            for (q in p) { assertTrue(crusts.none { FoundryRules.inside(q, it.first, it.second) }); assertTrue(m.pillars.none { FoundryRules.inside(q, it.x, it.y) }) }
        }
        assertTrue(FoundryRules.make(ActOneZone.WHITE_FORD, ActMap.build(ActOneZone.WHITE_FORD), emptyList()).isEmpty())
    }

    @Test fun quietHoursCountsStoppedBells() {
        val r = foe(1, 0.3f, 0f, type = ArenaEnemyType.BELL_RINGER).copy(move = MobMove.TOLL, telegraphTimer = 0.8f, telegraphDuration = 1.35f)
        val s = field(foes = arrayOf(r, foe(2, 0.9f, 0.9f))).let { it.copy(player = it.player.copy(facingX = 1f, facingY = 0f), act = it.act.copy(favours = mapOf(Favour.QUIET_HOURS to FavourState.TAKEN))) }
        val hit = FavourRules.watch(s, ArenaEngine.castSkill(s, SkillGemId.CLEAVE).run(0.02f))
        assertEquals(1, hit.favour.counts[Favour.QUIET_HOURS])
        assertEquals("One that rings does not count", 0, FavourRules.watch(s.copy(enemies = listOf(r.copy(telegraphTimer = 0.01f), foe(2, 0.9f, 0.9f))), s.copy(enemies = listOf(r.copy(telegraphTimer = 0f, move = MobMove.NONE), foe(2, 0.9f, 0.9f)))).favour.counts[Favour.QUIET_HOURS])
    }
}

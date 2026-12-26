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
        val onlyFord = ActOneProgress(actOne + ActOneZone.WHITE_FORD)
        val fordCards = (0 until 80).flatMap { FiringRules.cards(3, kotlin.random.Random(it), onlyFord).map { c -> c.zone } }.toSet()
        assertTrue(ActOneZone.WHITE_FORD in fordCards)
        assertTrue(fordCards.none { it.act == 2 && it != ActOneZone.WHITE_FORD })
        val salt = ActOneProgress(ActOneZone.entries.toSet())
        val seen = (0 until 80).flatMap { FiringRules.cards(3, kotlin.random.Random(it), salt).map { c -> c.zone } }.toSet()
        assertTrue(seen.containsAll(ActOneZone.entries.filter { it.act == 2 }))
        assertTrue(FiringRules.cards(FiringRules.STEPS - 1, kotlin.random.Random(1), salt).all { it.zone == ActOneZone.FORGE_DEPTHS })
        val ford = Firing(4, ActOneZone.WHITE_FORD, emptySet(), FiringPrize.PURSE)
        val lit = ArenaEngine.startFiring(ArenaState.initial(com.example.data.repository.HeroLoadout(heroLevel = 14, act = salt, firing = FiringProgress(3, listOf(ford, ford, ford)))), 0)
        assertTrue(lit.crusts.isNotEmpty())
        assertEquals(ActOneZone.WHITE_FORD, lit.actRun?.zone)
        val crust = SaltCrust(1, lit.player.x + 0.2f, lit.player.y, 0, CrustHolds.AMBUSH)
        heatOf = 100f
        val woken = lit.copy(enemies = emptyList(), crusts = listOf(crust)).blows(1)
        val raw = MobRules.make(1L, ArenaEnemyType.IMP, 0f, 0f, lit.enemyLevel, weak = true)
        val hot = ActOneRules.hardened(raw, ActOneZone.WHITE_FORD, true)
        val step = 4
        val wantHp = hot.maxHp * Math.pow(FiringRules.CROWD_LIFE_PER_STEP.toDouble(), step.toDouble()).toFloat()
        val wantHit = hot.damage * Math.pow(FiringRules.DAMAGE_PER_STEP.toDouble(), step.toDouble()).toFloat()
        assertEquals(SaltRules.AMBUSH, woken.enemies.size)
        assertTrue(woken.enemies.all { kotlin.math.abs(it.maxHp - wantHp) < 0.05f && kotlin.math.abs(it.damage - wantHit) < 0.05f })
    }

    @Test fun theFordGivesWhatTheSecondActMayGive() {
        assertEquals(2, LootRules.act(ActOneRun(ActOneZone.WHITE_FORD), ActOneProgress()))
        assertEquals(1, LootRules.act(ActOneRun(ActOneZone.FORGE_DEPTHS), ActOneProgress()))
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

    // --- Crusts of salt ---

    private fun beside(holds: CrustHolds, heat: Float = 0f): ArenaState {
        val z = ArenaEngine.startZone(ArenaState.initial().copy(act = ActOneProgress(actOne)), ActOneZone.WHITE_FORD)
        val c = SaltCrust(1, z.player.x + 0.2f, z.player.y, 0, holds, SupportGemId.WIDEN)
        return z.copy(enemies = emptyList(), crusts = listOf(c), player = z.player.copy(heat = heat, hp = 60f))
    }
    private fun ArenaState.blows(n: Int): ArenaState { var s = this; repeat(n) { s = ArenaEngine.triggerCleave(s.copy(player = s.player.copy(cleaveCd = 0f, heat = heatOf))) }; return s }
    private var heatOf = 0f

    @Test fun aHotBladeOpensSaltFaster() {
        heatOf = 0f
        assertFalse(beside(CrustHolds.SHARDS).blows(3).crusts[0].broken)
        assertTrue(beside(CrustHolds.SHARDS).blows(4).crusts[0].broken)
        heatOf = 30f
        assertTrue("red needs two", beside(CrustHolds.SHARDS).blows(2).crusts[0].broken)
        heatOf = 100f
        assertTrue("white needs one", beside(CrustHolds.SHARDS).blows(1).crusts[0].broken)
        assertTrue("an orange quench goes straight through", ArenaEngine.triggerQuench(beside(CrustHolds.SHARDS, 60f)).crusts[0].broken)
        assertTrue("striking salt warms the blade", ArenaEngine.triggerCleave(beside(CrustHolds.SHARDS)).player.heat > 0f)
    }

    @Test fun whatWasInsideComesOut() {
        heatOf = 100f
        assertTrue(beside(CrustHolds.SHARDS).blows(1).groundLoot.single().shards >= 8)
        assertEquals(SupportGemId.WIDEN, beside(CrustHolds.GEM).blows(1).groundLoot.single().gem)
        assertNotNull(beside(CrustHolds.ITEM).blows(1).groundLoot.single().item)
        assertTrue(beside(CrustHolds.SPRING).blows(1).player.hp > 60f)
        val woken = beside(CrustHolds.AMBUSH).blows(1)
        assertEquals(SaltRules.AMBUSH, woken.enemies.size)
        assertTrue(woken.enemies.all { it.awake && it.type == ArenaEnemyType.IMP })
        assertEquals("a second blow finds nothing", 1, beside(CrustHolds.SHARDS).blows(3).groundLoot.size)
    }

    @Test fun crustsStandWhereTheyCanBeReached() {
        repeat(300) { seed ->
            val dice = kotlin.random.Random(seed)
            for (zone in listOf(ActOneZone.WHITE_FORD, ActOneZone.MIRROR_PANS)) {
                val map = ActMap.build(zone, dice)
                val c = SaltRules.crusts(zone, map, emptySet(), dice)
                assertTrue("$seed", c.size >= 4 && c.first().room == 0 && c.first().holds == CrustHolds.SHARDS)
                assertTrue(c.all { map.roomAt(it.x, it.y) == it.room && it.room != map.finalRoom })
                assertTrue("never two gems", c.count { it.holds == CrustHolds.GEM } <= 1)
                for (q in SaltRules.hotPools(zone, map, dice)) assertTrue(map.roomAt(q.x, q.y) in map.fightRooms)
            }
        }
        assertTrue(SaltRules.crusts(ActOneZone.OLD_MINE, ActMap.build(ActOneZone.OLD_MINE), emptySet()).isEmpty())
    }

    @Test fun aPanbackThatRunsIntoSaltBreaksItAndFalls() {
        val s = beside(CrustHolds.SHARDS)
        val e = ArenaEnemy(1L, ArenaEnemyType.BRUTE, s.crusts[0].x - 0.12f, s.crusts[0].y, 500f, 500f, 10f, 0.3f, awake = true, move = MobMove.CHARGE, moveTimer = 0.5f, telX = s.crusts[0].x - 0.12f, telY = s.crusts[0].y, telLen = 1f, telWide = 0.09f)
        val after = ArenaEngine.step(s.copy(enemies = listOf(e), player = s.player.copy(y = s.player.y + 0.4f)), 0.02f, 0f, 0f)
        assertTrue(after.crusts[0].broken)
        assertTrue(after.enemies[0].staggerTimer > 1f)
    }

    // --- The Mirror Pans ---

    @Test fun aQuenchBesideAHotPoolBoilsThoseItWouldNotHaveReached() {
        val z = beside(CrustHolds.SHARDS, 60f).copy(crusts = emptyList())
        val r = HeatStage.ORANGE.quenchRadius
        val pool = HotPool(1, z.player.x + r * 0.9f, z.player.y, 0.16f)
        val far = ArenaEnemy(5L, ArenaEnemyType.BRUTE, z.player.x + r + 0.3f, z.player.y, 900f, 900f, 10f, 0.3f, awake = true)
        val dry = ArenaEngine.triggerQuench(z.copy(enemies = listOf(far)))
        assertEquals("out of reach of the quench itself", 900f, dry.enemies[0].hp, 0.1f)
        val wet = ArenaEngine.triggerQuench(z.copy(enemies = listOf(far), hotPools = listOf(pool)))
        assertTrue(wet.enemies[0].hp < 900f)
        assertFalse("orange steam loosens the shell", wet.enemies[0].shell)
        assertEquals(SaltRules.DRY, wet.hotPools[0].dry, 0.01f)
        var s = wet.copy(enemies = emptyList(), map = null)
        repeat(470) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }
        assertEquals("it fills again", 0f, s.hotPools[0].dry, 0.001f)
    }

    private fun ray(x: Float = 0.3f): ArenaState = lane().let { it.copy(enemies = listOf(ArenaEnemy(1L, ArenaEnemyType.UNDERWING, x, 0f, 500f, 500f, 10f, 0.5f, awake = true))) }

    @Test fun nothingButAQuenchReachesARayUnderTheSurface() {
        val s = ray(0.2f)
        assertTrue(s.enemies[0].under)
        assertEquals(500f, ArenaEngine.triggerCleave(s).enemies[0].hp, 0.01f)
        assertEquals(500f, ArenaEngine.triggerFlameWave(s.copy(gems = s.gems.copy(skills = listOf(SkillGemId.CLEAVE, SkillGemId.FLAME_WAVE)))).enemies[0].hp, 0.01f)
        val up = ArenaEngine.triggerQuench(s.copy(player = s.player.copy(heat = 30f)))
        assertTrue(up.enemies[0].hp < 500f)
        assertFalse("a quench throws it up", up.enemies[0].under)
        assertTrue(ArenaEngine.triggerCleave(up).enemies[0].hp < up.enemies[0].hp)
    }

    @Test fun theRayLeapsUpUnderHimAndThenLiesOpen() {
        val warned = ray().until { it.enemies[0].move == MobMove.BREACH }
        assertEquals(MobMove.BREACH, warned.enemies[0].move)
        val hit = warned.until(3f) { !it.enemies[0].under }
        assertTrue("he stood still", hit.player.hp < 500f)
        assertTrue("now it can be struck", ArenaEngine.triggerCleave(hit).enemies[0].hp < 500f)
        assertTrue("and it dives again", hit.until(6f) { it.enemies[0].under }.enemies[0].under)
        var s = warned
        while (s.enemies[0].under && s.enemies[0].move == MobMove.BREACH) s = ArenaEngine.step(s, 0.02f, if (s.enemies[0].telegraphTimer < MobMove.BREACH_LOCKS) 1f else 0f, 0f)
        assertEquals("a step aside is enough", 500f, s.player.hp, 0.01f)
    }

    @Test fun thePansOpenAfterTheFordAndHaveARoomThatLooksEmpty() {
        assertNull(ActOneRules.startZone(ActOneProgress(actOne), ActOneZone.MIRROR_PANS))
        val done = ActOneProgress(actOne + ActOneZone.WHITE_FORD)
        val s = ArenaEngine.startZone(ArenaState.initial().copy(act = done), ActOneZone.MIRROR_PANS)
        assertEquals(ActOneZone.MIRROR_PANS, s.actRun?.zone)
        assertTrue(s.hotPools.size >= s.map!!.fightRooms.size)
        assertTrue(ActOneZone.MIRROR_PANS.waves.any { it.enemies.keys == setOf(ArenaEnemyType.UNDERWING) })
        assertEquals("Scalding Steps", MobPower.CINDER_STEPS.called(2))
    }
}

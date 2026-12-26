package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class MotherTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet() - ActOneZone.BLACK_BELFRY, acceptedQuests = ActOneQuest.entries.toSet())
    // One quiet room far away, so that hers is not the first
    private val map = ActMap(listOf(MapRoom(MapRect(-9f, -9f, -7f, -7f), RoomKind.FIGHT), MapRoom(MapRect(-1.4f, -1.4f, 1.4f, 1.4f), RoomKind.FINAL)), emptyList(), emptyList(), emptyList(), emptyList())
    private fun mother(hp: Float = 1e5f, x: Float = 0.3f, y: Float = 0f) = ArenaEnemy(1L, ArenaEnemyType.BOSS, x, y, hp, 1e5f, 20f, 0.0001f, awake = true, room = 1, pack = 0, title = Mother.NAME, shell = true, mood = MobMood.CHASE)
    private fun field(e: ArenaEnemy, heat: Float = 0f, life: Float = 1e5f): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 18, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, hp = life, maxHp = life), map = map, enemies = listOf(e), actRun = ActOneRun(ActOneZone.BLACK_BELFRY))
    }
    private fun ArenaState.boss() = enemies.first { Mother.isIt(it) }
    private fun ArenaState.run(t: Float, each: (ArenaState) -> Unit = {}): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f); each(s) }; return s }

    @Test fun sheWaitsInTheLastRoomInsideHerBell() {
        for (seed in 0 until 20) {
            MobBrain.dice = Random(seed)
            val s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 18, act = done)), ActOneZone.BLACK_BELFRY)
            val b = s.boss()
            assertTrue(b.shell && b.room == s.map!!.finalRoom)
            assertEquals(1, s.enemies.count { it.type == ArenaEnemyType.BOSS })
            assertTrue(s.enemies.none { Hinge.isIt(it) })
            assertTrue("Channels in her room", s.pours.any { it.room == b.room })
            assertTrue("The first room is quiet", s.pours.none { it.room == s.map!!.fightRooms[0] })
            // No room between has both
            s.map!!.fightRooms.dropLast(1).forEachIndexed { n, r -> if (ChainRules.cranes(ActOneZone.BLACK_BELFRY, s.map!!, n)) assertTrue(s.pours.none { it.room == r }) }
            assertTrue("She keeps it when the hero falls", MobRules.asleep(b.copy(shell = false)).shell)
        }
    }

    @Test fun orangeCracksTheBellAndItClosesAgain() {
        val hit = ArenaEngine.triggerQuench(field(mother(), heat = 66f).run(0.04f)).run(0.1f)
        assertFalse(hit.boss().shell)
        assertTrue(hit.boss().staggerTimer > 1.5f)
        assertTrue("Red does not", ArenaEngine.triggerQuench(field(mother(), heat = 40f).run(0.04f)).run(0.1f).boss().shell)
        assertFalse(hit.run(Mother.LIFTS - 1f).boss().shell)
        assertTrue(hit.run(Mother.LIFTS + 0.5f).boss().shell)
    }

    @Test fun aMouldOnHerHeadCracksItToo() {
        val under = field(mother()).copy(moulds = listOf(FallingMould(9L, 0.3f, 0f, 1)))
        assertTrue("Not before it lands", under.run(ChainRules.WARN - 0.1f).boss().shell)
        val hit = under.run(ChainRules.WARN + 0.1f)
        assertFalse(hit.boss().shell)
        assertTrue(hit.boss().staggerTimer > 1f)
        assertTrue("It is the crack that counts", hit.boss().hp >= 1e5f * (1f - Mother.MOULD) - 1f && hit.boss().hp < 1e5f)
        val beside = field(mother()).copy(moulds = listOf(FallingMould(9L, -0.6f, 0.6f, 1))).run(ChainRules.WARN + 0.1f)
        assertTrue(beside.boss().shell)
    }

    @Test fun theCranesWakeAndThenTheBellBreaks() {
        MobBrain.dice = Random(2)
        assertTrue("No cranes before she calls", field(mother()).copy(mouldIn = 0.1f).run(1.2f).moulds.isEmpty())
        val woken = field(mother(hp = 6.7e4f)).run(0.1f)
        assertEquals(1, woken.boss().mind.phase)
        assertEquals(2, woken.enemies.count { it.type == ArenaEnemyType.BELL_RINGER })
        assertNotNull(woken.bellRings)
        var most = 0
        woken.run(4f) { most = maxOf(most, it.moulds.size) }
        assertTrue(most > 0)
        val broken = field(mother(hp = 3e4f).let { it.copy(mind = it.mind.copy(phase = 1)) }).run(0.1f)
        assertEquals(2, broken.boss().mind.phase)
        assertFalse(broken.run(10f).boss().shell)
        assertEquals(Mother.SOFT, Mother.takes(broken.boss()), 0f)
    }

    /** She stands in the middle and he at [a], [d] away. */
    private fun ringing(gap: Float, d: Float, a: Float = 0f): ArenaState {
        val e = mother(x = 0f, y = 0f).copy(move = MobMove.RINGS, telegraphTimer = Mother.RING_WARN, telegraphDuration = Mother.RING_WARN, attackCd = 99f, mind = MobMind(powerCd = 99f))
        val s = field(e).copy(bellRings = BellRings(0f, 0f, List(3) { gap }, 100f), mouldIn = 99f)
        return s.copy(player = s.player.copy(x = d * cos(a), y = d * sin(a)))
    }

    @Test fun theRingsWarnFirstAndTheGapIsSafe() {
        val hp = 1e5f
        assertEquals("Nothing before it rolls", hp, ringing(2.5f, 0.8f).run(1.45f).player.hp, 0.1f)
        var hits = 0
        ringing(2.5f, 0.8f).run(4.6f) { hits = maxOf(hits, it.bellRings?.struck?.size ?: 0) }
        assertEquals("One for each ring", 3, hits)
        var hurt = false
        ringing(0.1f, 0.8f).run(4.4f) { if (it.bellRings?.struck?.isNotEmpty() == true) hurt = true }
        assertFalse("The gap lets him through", hurt)
        assertTrue("A blow that stops her arm stops the sound", ringing(2.5f, 0.8f).let { s -> s.copy(enemies = s.enemies.map { it.copy(telegraphTimer = 0f, move = MobMove.NONE, staggerTimer = 1.5f) }) }.run(0.1f).bellRings == null)
    }

    @Test fun oneStepIsAlwaysEnoughForTheNextGap() {
        for (seed in 0 until 60) {
            MobBrain.dice = Random(seed)
            val s = field(mother(hp = 6.7e4f)).run(0.1f)
            val g = s.bellRings!!.gaps
            assertTrue("The first is close to him", kotlin.math.abs(Shapes.turn(g[0] - kotlin.math.PI.toFloat())) < 0.85f)
            for (i in 0..1) assertTrue("Two gaps after each other overlap", kotlin.math.abs(g[i + 1] - g[i]) in 0.3f..2 * Mother.RING_GAP)
        }
    }

    @Test fun herOwnBellStartsTheBronzeAndOneMould() {
        val pour = BronzePour(1, -1.4f, 0.5f, 0f, 2.8f, 1)
        val s = ringing(0f, 0.8f).copy(pours = listOf(pour)).run(1.6f)
        assertTrue(s.pours[0].warns)
        assertEquals(1, s.moulds.size)
    }

    @Test fun sheUsesEverythingSheHas() {
        val seen = mutableSetOf<MobMove>()
        for (seed in 0 until 6) for (life in listOf(1e5f, 6e4f, 3e4f)) {
            MobBrain.dice = Random(seed)
            val e = mother(hp = life, x = 0.5f).copy(speed = 0.1f, mind = MobMind(phase = if (life < 3.5e4f) 1 else 0))
            field(e).run(24f) { seen += it.boss().move }
        }
        assertTrue(seen.toString(), seen.containsAll(listOf(MobMove.SWEEP, MobMove.CLAPPER, MobMove.RINGS, MobMove.RUSH)))
    }

    @Test fun sheGivesOneEpicTheFirstTimeSheFalls() {
        fun fallen(s: ArenaState) = ArenaEngine.step(s.copy(hitStopRemaining = 0f, enemies = s.enemies.map { if (Mother.isIt(it)) it.copy(hp = 0f, shell = false) else it }), 0.02f, 0f, 0f)
        fun gifts(s: ArenaState) = s.choice.filter { it.pair == 2 }.map { it.item } + s.groundLoot.filter { it.pair == 2 }.mapNotNull { it.item }
        val first = fallen(field(mother()).copy(livingGiven = true, hingeGiven = true))
        val epic = gifts(first).single { it.kind == ItemKind.LIVING }
        assertTrue(epic.trait!! in TraitId.pool(3))
        assertTrue(first.bellGiven)
        val saved = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(first.toLoadout()))
        assertTrue(saved.bellGiven)
        assertEquals(0, gifts(fallen(field(mother()).copy(livingGiven = true, hingeGiven = true, bellGiven = saved.bellGiven))).count { it.kind == ItemKind.LIVING })
        assertFalse(InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":13}""").bellGiven)
    }

    @Test fun tobysBetCountsOnlyTheBell() {
        val act = done.copy(favours = mapOf(Favour.RING_HER_BELL to FavourState.TAKEN))
        val s = field(mother()).copy(act = act, moulds = listOf(FallingMould(9L, 0.3f, 0f, 1)))
        assertEquals(1, s.run(ChainRules.WARN + 0.1f).favour.counts[Favour.RING_HER_BELL])
        assertEquals("Already open", 0, s.copy(enemies = listOf(mother().copy(shell = false, mind = MobMind(trailCd = 9f)))).run(ChainRules.WARN + 0.1f).favour.counts[Favour.RING_HER_BELL] ?: 0)
    }
}

package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class HingeTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet() - ActOneZone.EMPTY_SLUICE, acceptedQuests = ActOneQuest.entries.toSet())
    private val map = ActMap(listOf(MapRoom(MapRect(-1f, -1f, 1f, 1f), RoomKind.FINAL)), emptyList(), emptyList(), emptyList(), emptyList())
    private fun hinge(hp: Float = 1e5f, x: Float = 0.3f, y: Float = 0f) = ArenaEnemy(1L, ArenaEnemyType.BOSS, x, y, hp, 1e5f, 20f, 0.0001f, awake = true, room = 0, pack = 0, title = Hinge.NAME, shell = true, mood = MobMood.CHASE)
    private fun field(e: ArenaEnemy, heat: Float = 0f, life: Float = 1e5f): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 13, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, hp = life, maxHp = life), map = map, enemies = listOf(e), actRun = ActOneRun(ActOneZone.EMPTY_SLUICE))
    }
    private fun ArenaState.boss() = enemies.first { Hinge.isIt(it) }
    private fun ArenaState.run(t: Float, each: (ArenaState) -> Unit = {}): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f); each(s) }; return s }

    @Test fun heWaitsInTheLastRoomWithHisGateOn() {
        MobBrain.dice = Random(3)
        val s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 13, act = done)), ActOneZone.EMPTY_SLUICE)
        val b = s.boss()
        assertTrue(b.shell && b.room == s.map!!.finalRoom)
        assertEquals(1, s.enemies.count { it.type == ArenaEnemyType.BOSS })
        assertTrue("The Warden is not him", ArenaEngine.startZone(s, ActOneZone.FORGE_DEPTHS).enemies.none { Hinge.isIt(it) })
        assertTrue("He keeps it when the hero falls", MobRules.asleep(b.copy(shell = false)).shell)
    }

    @Test fun orangeCracksTheGateAndHeLiftsItAgain() {
        val hit = ArenaEngine.triggerQuench(field(hinge(), heat = 66f).run(0.04f)).run(0.1f)
        assertFalse(hit.boss().shell)
        assertTrue(hit.boss().staggerTimer > 1.5f)
        assertTrue("Red does not", ArenaEngine.triggerQuench(field(hinge(), heat = 40f).run(0.04f)).run(0.1f).boss().shell)
        assertFalse(hit.run(Hinge.LIFTS - 1f).boss().shell)
        assertTrue(hit.run(Hinge.LIFTS + 0.5f).boss().shell)
    }

    @Test fun theWaterClimbsAndThenTheGateBreaks() {
        val wet = field(hinge(hp = 6.9e4f)).run(0.1f)
        assertEquals(1, wet.boss().mind.phase)
        assertEquals(2, wet.enemies.count { it.type == ArenaEnemyType.TUGMUSSEL })
        assertNotNull(wet.walls)
        val broken = field(hinge(hp = 3e4f).let { it.copy(mind = it.mind.copy(phase = 1)) }).run(0.1f)
        assertEquals(2, broken.boss().mind.phase)
        assertFalse(broken.run(9f).boss().shell)
        assertEquals(Hinge.SOFT, Hinge.takes(broken.boss()), 0f)
    }

    @Test fun theWallsWarnFirstAndTheGapIsSafe() {
        fun roll(gap: Float): ArenaState {
            val e = hinge(x = 0.9f, y = 0.9f).copy(move = MobMove.WALLS, telegraphTimer = 1.6f, telegraphDuration = 1.6f)
            return field(e).copy(walls = BrineWalls(0f, 0f, 0f, 1f, List(3) { gap }, 100f))
        }
        val hp = 1e5f
        assertEquals("Nothing before it rolls", hp, roll(0.6f).run(1.55f).player.hp, 0.1f)
        var hits = 0; var last = hp
        roll(0.6f).run(3.6f) { if (it.player.hp < last - 50f) hits++; last = it.player.hp }
        assertTrue("It hits outside the gap", hits >= 1)
        // Only the walls are looked at here
        var struck = 0
        roll(0f).run(3.6f) { struck = maxOf(struck, it.walls?.struck?.size ?: 0) }
        assertEquals("The gap is safe", 0, struck)
    }

    @Test fun whoeverStopsTheWinchStopsTheWater() {
        val e = hinge().copy(move = MobMove.WALLS, telegraphTimer = 1.4f, telegraphDuration = 1.6f)
        val s = field(e, heat = 65f).copy(walls = BrineWalls(0f, 0f, 0f, 1f, listOf(0f, 0f, 0f), 100f, t = 0.2f))
        assertNull(ArenaEngine.triggerQuench(s).run(0.1f).walls)
    }

    @Test fun theNextGapCanAlwaysBeReached() {
        repeat(300) { n ->
            val s = field(hinge())
            val t = MobTurn(s, s.player, s.enemies.toMutableList(), mutableListOf(), mutableListOf(), mutableListOf(), mutableListOf(), 1L, 0f, Random(n))
            Hinge.flood(t, s.boss())
            val g = t.walls!!.gaps
            assertTrue(g.toString(), g.zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) <= 0.35f } && g.all { kotlin.math.abs(it) < 0.85f })
        }
    }

    @Test fun heFightsAWholeFightWithEveryMove() {
        MobBrain.dice = Random(5)
        val seen = mutableSetOf<MobMove>()
        for (phase in 0..2) for (far in listOf(0.3f, 0.7f)) {
            val hp = listOf(1e5f, 6e4f, 2e4f)[phase]
            val e = hinge(hp = hp, x = far).let { it.copy(shell = phase < 2, speed = 0.15f, mind = it.mind.copy(phase = phase)) }
            field(e).run(30f) { seen += it.boss().move }
        }
        assertTrue(seen.toString(), seen.containsAll(listOf(MobMove.PINCH, MobMove.PRESS, MobMove.HOOK, MobMove.WALLS, MobMove.RUSH)))
    }

    @Test fun heGivesOneEpicTheFirstTimeHeFalls() {
        fun fallen(s: ArenaState) = ArenaEngine.step(s.copy(hitStopRemaining = 0f, enemies = s.enemies.map { if (Hinge.isIt(it)) it.copy(hp = 0f, shell = false) else it }), 0.02f, 0f, 0f)
        fun gifts(s: ArenaState) = s.choice.filter { it.pair == 2 }.map { it.item } + s.groundLoot.filter { it.pair == 2 }.mapNotNull { it.item }
        fun beams(s: ArenaState) = s.choice.count { it.pair == 2 } + s.groundLoot.count { it.beam && it.pair == 2 }
        val first = fallen(field(hinge()).copy(livingGiven = true))
        val epic = gifts(first).single { it.kind == ItemKind.LIVING }
        assertEquals(2, beams(first))
        assertEquals(3, epic.lines.size)
        assertTrue(epic.lines.all { it.tier == 2 })
        assertTrue(epic.trait!! in TraitId.pool(2))
        assertTrue(first.hingeGiven)
        val saved = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(first.toLoadout()))
        assertTrue(saved.hingeGiven)
        val again = fallen(field(hinge()).copy(livingGiven = true, hingeGiven = saved.hingeGiven))
        assertEquals(0, gifts(again).count { it.kind == ItemKind.LIVING })
        assertEquals(2, beams(again))
        assertTrue(gifts(again).all { it.kind == ItemKind.MARKED })
        assertFalse(InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":13}""").hingeGiven)
    }
}

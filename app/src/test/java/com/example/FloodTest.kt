package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class FloodTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet())
    private val map = ActMap(listOf(MapRoom(MapRect(-1f, -1f, 1f, 1f), RoomKind.FIGHT)), emptyList(), emptyList(), emptyList(), emptyList())
    private fun foe(id: Long, x: Float, y: Float, hp: Float = 1e5f) = ArenaEnemy(id, ArenaEnemyType.IMP, x, y, hp, hp, 0f, 0.0001f, awake = true, room = 0)
    private fun field(heat: Float = 0f, water: Float = 0f, wheels: List<SluiceWheel> = listOf(SluiceWheel(1, 0.8f, 0.8f, 0)), mouths: List<WaterMouth> = emptyList(), vararg foes: ArenaEnemy = arrayOf(foe(9, -0.9f, -0.9f))): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 13, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f), map = map, wheels = wheels, mouths = mouths, water = mapOf(0 to water), enemies = foes.toList(), actRun = ActOneRun(ActOneZone.EMPTY_SLUICE))
    }
    private fun ArenaState.run(t: Float, mx: Float = 0f): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, mx, 0f) }; return s }

    @Test fun waterRisesInAFightAndMakesHimSlow() {
        val wet = field().run(5f)
        assertEquals(5f / FloodRules.RISE_SECONDS, wet.water[0]!!, 0.02f)
        assertTrue("Without a fight it sinks", (field(water = 0.8f, foes = emptyArray()).run(4f).water[0] ?: 0f) < 0.7f)
        val dry = field().run(0.4f, 1f).player.x
        val deep = field(water = 0.9f).run(0.4f, 1f).player.x
        assertEquals(FloodRules.SLOW, deep / dry, 0.05f)
    }

    @Test fun aWholeTurnDrainsTheRoomAndDragsTheLightOnes() {
        val w = SluiceWheel(1, 0.25f, 0f, 0)
        var s = field(water = 1f, wheels = listOf(w), foes = arrayOf(foe(1, 0.25f, 0.5f)))
        repeat(FloodRules.TURNS - 1) { s = FloodRules.struck(s, 1) { x, y -> hypot(x, y) < 0.4f } }
        assertEquals(0f, s.wheels[0].open, 0f)
        s = FloodRules.struck(s, 1) { x, y -> hypot(x, y) < 0.4f }
        assertTrue(s.wheels[0].open > 0f)
        assertTrue("The drain pulls", s.enemies[0].knockVy < 0f && s.enemies[0].staggerTimer > 0f)
        assertEquals(0f, s.run(2f).water[0] ?: 0f, 0f)
        assertEquals("It closes again", 0, s.run(FloodRules.OPEN_SECONDS + 0.1f).wheels[0].turned)
    }

    @Test fun cleaveTurnsTheWheelAndAQuenchTurnsItAllTheWay() {
        val w = SluiceWheel(1, 0.2f, 0f, 0)
        val aimed = field(wheels = listOf(w), foes = arrayOf(foe(1, 0.3f, 0f))).let { it.copy(player = it.player.copy(facingX = 1f, facingY = 0f)) }
        assertTrue(ArenaEngine.castSkill(aimed, SkillGemId.CLEAVE).wheels[0].turned > 0)
        assertTrue(ArenaEngine.triggerQuench(field(heat = 65f, wheels = listOf(w), foes = arrayOf(foe(1, 0.3f, 0f)))).run(0.1f).wheels[0].open > 0f)
    }

    @Test fun aQuenchInDeepWaterReachesFurther() {
        val at = 0.54f * 1.12f
        fun hurt(water: Float) = ArenaEngine.triggerQuench(field(heat = 65f, water = water, foes = arrayOf(foe(1, 0f, -at - 0.05f)))).run(0.1f).enemies.first().hp < 1e5f
        assertFalse(hurt(0f))
        assertTrue(hurt(0.9f))
    }

    @Test fun theMouthWarnsFirstAndThrowsEverybody() {
        val m = WaterMouth(1, -1f, 0f, 0f, 0, t = FloodRules.REST)
        val s = field(heat = 50f, mouths = listOf(m), foes = arrayOf(foe(1, -0.4f, 0f))).let { it.copy(player = it.player.copy(x = -0.6f)) }
        val warned = s.run(FloodRules.WARN - 0.1f)
        assertEquals("Nothing before the warning is over", s.player.hp, warned.player.hp, 0.01f)
        val hit = s.run(FloodRules.WARN + 0.2f)
        assertTrue(hit.player.hp < s.player.hp && hit.player.heat < 45f)
        assertTrue("It throws them too", hit.enemies[0].x > -0.35f)
        assertEquals("Only once", hit.player.hp, hit.run(0.5f).player.hp, 0.01f)
    }

    @Test fun everyRoomHasAWheelAndTheWayIsFree() {
        repeat(300) { n ->
            val map = ActMap.build(ActOneZone.EMPTY_SLUICE, Random(n))
            val (wheels, mouths) = FloodRules.make(ActOneZone.EMPTY_SLUICE, map, emptyList(), Random(n))
            assertTrue("${wheels.size} of ${map.fightRooms.size}", wheels.size >= map.fightRooms.size - 1)
            assertTrue(mouths.isNotEmpty())
            for (w in wheels) { assertTrue(map.halls.none { it.contains(w.x, w.y, 0.12f) }); val r = map.rooms[w.room].rect; assertTrue("Never on the way between two doors", kotlin.math.abs(w.x - r.cx) > 0.29f && kotlin.math.abs(w.y - r.cy) > 0.29f) }
        }
        assertEquals(0, FloodRules.make(ActOneZone.WHITE_FORD, ActMap.build(ActOneZone.WHITE_FORD, Random(1)), emptyList()).first.size)
    }
}

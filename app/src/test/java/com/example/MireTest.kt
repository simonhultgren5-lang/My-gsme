package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class MireTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet())
    private fun field(heat: Float = 0f, mires: List<Mire> = emptyList(), poles: List<WayPole> = emptyList(), vararg foes: ArenaEnemy): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 13, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f), mires = mires, poles = poles, enemies = foes.toList(), actRun = ActOneRun(ActOneZone.ROPE_MILE))
    }
    private fun ArenaState.run(t: Float, mx: Float = 0f): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, mx, 0f) }; return s }
    private fun foe(id: Long, type: ArenaEnemyType, x: Float, y: Float = 0f, hp: Float = 1e5f) = ArenaEnemy(id, type, x, y, hp, hp, 0f, 0.0001f, awake = true)

    @Test fun softGroundPullsHimDownAndLetsGoOnce() {
        val s = field(mires = listOf(Mire(1, 0f, 0f, 0.2f)), foes = arrayOf(foe(9, ArenaEnemyType.IMP, 3f)))
        val half = s.run(0.7f)
        assertTrue(half.player.sunk in 0.3f..0.6f)
        assertEquals("No harm before he goes under", s.player.hp, half.player.hp, 0.01f)
        val after = s.run(1.6f)
        assertEquals(s.player.maxHp * (1f - MireRules.SWALLOW), after.player.hp, 2f)
        assertTrue("Thrown up on firm ground", hypot(after.player.x, after.player.y) > 0.2f)
        assertTrue(s.run(0.4f, 1f).player.x < field(foes = arrayOf(foe(9, ArenaEnemyType.IMP, 3f))).run(0.4f, 1f).player.x * 0.75f)
        assertEquals("A dash is out at once", 0f, ArenaEngine.triggerDash(half, 1f, 0f).run(0.06f).player.sunk, 0f)
    }

    @Test fun theMireNeverKills() {
        val s = field(mires = listOf(Mire(1, 0f, 0f, 0.2f)), foes = arrayOf(foe(9, ArenaEnemyType.IMP, 3f))).let { it.copy(player = it.player.copy(hp = 3f)) }
        assertTrue(s.run(1.7f).player.hp >= 1f)
    }

    @Test fun aHotQuenchBakesItAndHoldsThoseInIt() {
        val s = field(70f, listOf(Mire(1, 0.2f, 0f, 0.2f)), foes = arrayOf(foe(1, ArenaEnemyType.IMP, 0.2f), foe(2, ArenaEnemyType.IMP, 3f)))
        val q = ArenaEngine.triggerQuench(s)
        assertTrue(q.mires[0].dry > 8f)
        assertTrue(q.enemies.first { it.id == 1L }.staggerTimer > 0.4f)
        assertNull("Hard ground carries", MireRules.under(q, 0.2f, 0f))
        assertEquals("A red one does not", 0f, ArenaEngine.triggerQuench(s.copy(player = s.player.copy(heat = 35f))).mires[0].dry, 0f)
        assertTrue("It softens again", q.copy(enemies = listOf(foe(2, ArenaEnemyType.IMP, 3f))).run(9.4f).mires[0].dry == 0f)
    }

    @Test fun aFalsePoleGivesUpWhatItHidOnlyWhenItIsStruck() {
        val s = field(0f, listOf(Mire(1, 0.25f, 0f, 0.2f, hidden = true)), listOf(WayPole(1, 0.25f, 0f, mire = 1), WayPole(2, -0.2f, 0f)))
        val hit = ArenaEngine.triggerCleave(s)
        assertTrue(hit.poles[0].down && !hit.poles[1].down)
        assertFalse(hit.mires[0].hidden)
        assertEquals(1, hit.groundLoot.count { it.item != null })
        val fooled = s.copy(player = s.player.copy(x = 0.25f), enemies = listOf(foe(9, ArenaEnemyType.IMP, 3f))).run(0.1f)
        assertTrue("Who treads in it sees it fall", fooled.poles[0].down && !fooled.mires[0].hidden)
        assertTrue("and what was there sinks", fooled.groundLoot.isEmpty())
    }

    @Test fun aTruePoleKeepsTheBladeWarm() {
        val far = foe(9, ArenaEnemyType.IMP, 3f)
        val with = field(60f, listOf(Mire(1, 2f, 2f, 0.2f)), listOf(WayPole(1, 0.1f, 0f)), far).run(5f).player.heat
        val without = field(60f, listOf(Mire(1, 2f, 2f, 0.2f)), emptyList(), far).run(5f).player.heat
        assertTrue("$with against $without", with > 58f && without < with - 5f)
    }

    @Test fun leechesDrinkHeatAndGiveItBack() {
        val s = field(60f, foes = arrayOf(foe(1, ArenaEnemyType.LEECH, 0.1f, hp = 40f)))
        val sucked = s.run(1f)
        assertTrue(sucked.player.heat < 55f)
        val drunk = sucked.enemies[0].drunk
        assertTrue(drunk > 6f)
        val freed = sucked.copy(enemies = sucked.enemies.map { it.copy(hp = 0f) }).run(0.02f)
        assertTrue(freed.player.heat >= sucked.player.heat + drunk * 0.9f)
        val white = field(96f, foes = arrayOf(foe(1, ArenaEnemyType.LEECH, 0.1f, hp = 40f))).run(1f)
        assertTrue("White steel burns it and loses nothing", white.player.heat >= 95f && (white.enemies.firstOrNull()?.hp ?: 0f) < 20f)
    }

    @Test fun everyRopeMileHasFirmGroundWhereItMatters() {
        repeat(60) { n ->
            val map = ActMap.build(ActOneZone.ROPE_MILE, Random(n))
            val (mires, poles) = MireRules.make(ActOneZone.ROPE_MILE, map, Random(n))
            assertTrue(mires.size >= 8 && poles.any { it.lies } && poles.count { !it.lies } >= 6)
            for (m in mires) assertTrue("Never in a doorway", map.halls.none { it.contains(m.x, m.y, m.r * 0.6f) })
            for (p in poles.filter { !it.lies }) assertTrue("A true pole tells the truth", mires.none { hypot(it.x - p.x, it.y - p.y) < it.r + 0.2f })
            for (p in poles.filter { it.lies }) assertTrue(mires.first { it.id == p.mire }.hidden)
        }
        assertTrue(MireRules.make(ActOneZone.WHITE_FORD, ActMap.build(ActOneZone.WHITE_FORD, Random(1))).first.isEmpty())
        val s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 13, act = done)), ActOneZone.ROPE_MILE)
        assertTrue(s.enemies.any { it.type == ArenaEnemyType.LEECH } && s.mires.isNotEmpty())
    }
}

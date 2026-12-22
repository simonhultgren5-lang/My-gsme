package com.example

import com.example.data.models.ActMap
import com.example.data.models.ActOneZone
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.data.models.RoomKind
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ActMapTest {

    @Test
    fun aThousandMapsHoldTogether() {
        repeat(250) { seed ->
            ActOneZone.entries.forEach { zone ->
                val m = ActMap.build(zone, Random(seed))
                val name = "$zone seed $seed"
                for (a in m.rooms.indices) for (b in a + 1 until m.rooms.size) {
                    val p = m.rooms[a].rect
                    val q = m.rooms[b].rect
                    assertFalse("$name rooms $a and $b overlap", p.x0 < q.x1 && q.x0 < p.x1 && p.y0 < q.y1 && q.y0 < p.y1)
                }
                assertEquals(name, zone.totalEnemies, m.spawns.size)
                m.spawns.forEach { assertEquals("$name spawn", it.room, m.roomAt(it.x, it.y)) }
                m.spawns.filter { it.type == ArenaEnemyType.BOSS }.forEach { assertEquals(name, m.finalRoom, it.room) }
                assertTrue(name, m.chests.isNotEmpty())
                assertEquals("$name everything can be reached", m.rooms.indices.toSet(), reachable(m))
            }
        }
    }

    /** Rooms that a walker of normal size can reach from the start. */
    private fun reachable(m: ActMap): Set<Int> {
        val step = 0.08f
        val seen = HashSet<Pair<Int, Int>>()
        val todo = ArrayDeque(listOf(0 to 0))
        val rooms = mutableSetOf<Int>()
        while (todo.isNotEmpty()) {
            val c = todo.removeLast()
            if (!seen.add(c)) continue
            val x = c.first * step
            val y = c.second * step
            m.roomAt(x, y).takeIf { it >= 0 }?.let { rooms += it }
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val nx = x + dx * step
                val ny = y + dy * step
                val (ax, ay) = m.move(x, y, nx, ny)
                if (kotlin.math.abs(ax - nx) < 0.001f && kotlin.math.abs(ay - ny) < 0.001f) todo += (c.first + dx) to (c.second + dy)
            }
        }
        return rooms
    }

    @Test
    fun packsSleepUntilYouComeNearAndDeathKeepsProgress() {
        var s = ArenaEngine.startZone(ArenaState.initial(1, 0f, HeroLoadout()), ActOneZone.ASHFORD_FIELDS)
        repeat(100) { s = ArenaEngine.step(s, 0.03f, 0f, 0f) }
        assertTrue("Nobody comes to the start room", s.enemies.none { it.awake })
        val map = s.map!!
        val first = map.fightRooms.first()
        val r = map.rooms[first].rect
        s = ArenaEngine.step(s.copy(player = s.player.copy(x = r.cx, y = r.cy)), 0.03f, 0f, 0f)
        assertTrue(s.enemies.any { it.awake && it.room == first })

        val left = s.enemies.count { it.room != first }
        s = ArenaEngine.step(s.copy(enemies = s.enemies.map { if (it.room == first) it.copy(hp = 0f) else it }), 0.03f, 0f, 0f)
        if (s.phase == ArenaPhase.LEVEL_UP) s = ArenaEngine.chooseBoon(s, s.boonChoices.first())
        assertTrue(first in s.clearedRooms)
        s = ArenaEngine.retryZone(s.copy(phase = ArenaPhase.DEFEAT, player = s.player.copy(hp = 0f)))
        assertEquals(ArenaPhase.PLAYING, s.phase)
        assertEquals(left, s.enemies.size)
        assertEquals(s.player.maxHp, s.player.hp, 0.01f)
        assertEquals(first, map.roomAt(s.player.x, s.player.y))
    }

    @Test
    fun chestsOpenOnce() {
        var s = ArenaEngine.startZone(ArenaState.initial(1, 0f, HeroLoadout()), ActOneZone.ASHFORD_FIELDS)
        val c = s.chests.first()
        val before = s.shards
        s = ArenaEngine.step(s.copy(player = s.player.copy(x = c.x, y = c.y)), 0.03f, 0f, 0f)
        assertTrue(s.chests.first().opened)
        assertTrue(s.shards > before)
        val after = s.shards
        repeat(5) { s = ArenaEngine.step(s, 0.03f, 0f, 0f) }
        assertEquals(after, s.shards)
        assertEquals(1, s.map!!.rooms.count { it.kind == RoomKind.FINAL })
    }
}

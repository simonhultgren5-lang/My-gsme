package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class VillageTest {
    @Test fun oneCanWalkAroundAndNothingHappens() {
        var s = ArenaEngine.enterVillage(ArenaState.initial())
        val seen = mutableSetOf<Pair<Int, Int>>()
        val r = kotlin.random.Random(4)
        var ax = 0f
        var ay = 1f
        repeat(9000) { i ->
            if (i % 25 == 0) { ax = r.nextFloat() * 2 - 1; ay = r.nextFloat() * 2 - 1 }
            s = ArenaEngine.step(s, 0.03f, ax, ay)
            seen += (s.player.x * 2).toInt() to (s.player.y * 2).toInt()
            assertTrue(Village.map.pillars.none { hypot(it.x - s.player.x, it.y - s.player.y) < it.r })
        }
        assertEquals(ArenaPhase.PLAYING, s.phase)
        assertTrue("saw ${seen.size}", seen.size > 30)
        assertTrue(s.enemies.isEmpty())
    }

    /** Everybody can be reached on foot from the gate. */
    @Test fun nobodyIsShutIn() {
        val step = 0.1f
        val todo = ArrayDeque(listOf(0 to -14))
        val been = todo.toMutableSet()
        while (todo.isNotEmpty()) {
            val (a, b) = todo.removeFirst()
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val n = a + dx to b + dy
                val at = Village.map.move(a * step, b * step, n.first * step, n.second * step)
                if (n !in been && hypot(at.first - n.first * step, at.second - n.second * step) < 0.01f) { been += n; todo += n }
            }
        }
        for ((name, x, y) in listOf(Triple("Hilda", -0.95f, 0.75f), Triple("Bram", 1.05f, -1.05f), Triple("Edric", 0.42f, 0.3f), Triple("Maren", 1.1f, 1.2f), Triple("Signe", 0.45f, 1.3f), Triple("Orvar", 1.5f, 0.75f), Triple("Gate", 0f, -2.3f)))
            assertTrue(name, been.any { (a, b) -> hypot(a * step - x, b * step - y) < 0.3f })
    }
}

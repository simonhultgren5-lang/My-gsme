package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

/** Enemies take turns: no two blows land together, a turn is never lost, and nobody is pushed out of the line. */
class TurnTest {
    private class Tally { val gaps = mutableListOf<Float>(); val turns = mutableMapOf<Long, Int>(); val byType = mutableMapOf<ArenaEnemyType, Int>(); var peak = 0; var stray = 0; var blows = 0; var longest = 0f }

    private val mixes = listOf(
        List(10) { ArenaEnemyType.IMP },
        List(8) { ArenaEnemyType.IMP } + List(2) { ArenaEnemyType.BRUTE } + List(2) { ArenaEnemyType.WARLOCK },
        List(5) { ArenaEnemyType.IMP } + List(3) { ArenaEnemyType.SHIELDBEARER } + List(2) { ArenaEnemyType.TUGMUSSEL } + List(2) { ArenaEnemyType.BRUTE }
    )

    /** The moment a move that has been begun should reach the hero, in seconds from now. */
    private fun reach(e: ArenaEnemy, px: Float, py: Float): Float = MobAttacks.landsIn(e, px, py)

    private fun fight(level: Int, mix: List<ArenaEnemyType>, seed: Int, seconds: Float = 30f, each: (ArenaState) -> ArenaState = { it }): Tally {
        MobBrain.dice = Random(seed); val out = Tally(); val dice = Random(seed)
        var s = ArenaState.initial(HeroLoadout(heroLevel = level)).copy(enemyLevel = level)
        s = s.copy(player = s.player.copy(x = 0f, y = 0f), enemies = mix.mapIndexed { i, t -> val a = dice.nextFloat() * 6.28f; MobRules.make(i + 1L, t, cos(a) * 0.6f, sin(a) * 0.6f, level).copy(awake = true, hp = 1e6f, maxHp = 1e6f) })
        val lands = mutableListOf<Float>(); val was = mutableMapOf<Long, MobMove>(); val last = mutableMapOf<Long, Float>(); var t = 0f
        while (t < seconds) {
            // He walks a slow figure, is never stopped by a wound and never kills
            val dx = cos(t * 0.9f) * 0.35f; val dy = sin(t * 1.7f) * 0.35f
            s = ArenaEngine.step(s.copy(hitStopRemaining = 0f, player = s.player.copy(hp = s.player.maxHp, hurtFlash = 0f, invulnTimer = 0f)), 0.02f, dx, dy); t += 0.02f
            s = each(s)
            val busy = s.enemies.count { it.hp > 0f && (it.telegraphTimer > 0f || it.moveTimer > 0f) && it.move != MobMove.MEND }
            out.peak = maxOf(out.peak, busy)
            for (e in s.enemies) {
                val began = e.telegraphTimer > 0f && e.telegraphTimer > e.telegraphDuration - 0.021f && was[e.id] != e.move
                if (began && e.move != MobMove.MEND) {
                    lands += t + reach(e, s.player.x, s.player.y); out.blows++; out.turns.merge(e.id, 1, Int::plus); out.byType.merge(e.type, 1, Int::plus)
                    out.longest = maxOf(out.longest, t - (last[e.id] ?: 0f)); last[e.id] = t
                }
                was[e.id] = if (e.telegraphTimer > 0f) e.move else MobMove.NONE
                // The step after the stun, for the test itself stuns between two steps
                if (e.staggerTimer > 0f && e.staggerTimer < 0.39f && (e.telegraphTimer > 0f || e.moveTimer > 0f)) out.stray++
            }
        }
        MobBrain.dice = Random.Default
        lands.sorted().zipWithNext { a, b -> out.gaps += b - a }
        return out
    }

    @Test fun measure() {
        if (Integer.getInteger("turns", 0) == 0) return
        for (level in listOf(3, 8, 13)) for ((m, mix) in mixes.withIndex()) {
            val all = (1..6).map { fight(level, mix, it) }; val gaps = all.flatMap { it.gaps }; val heavy = mix.count { it != ArenaEnemyType.IMP && it != ArenaEnemyType.WARLOCK }
            val per = ArenaEnemyType.entries.filter { it in mix }.joinToString { ty -> "$ty %.1f".format(all.sumOf { it.byType[ty] ?: 0 } / 6f / mix.count { it == ty }) }
            val counts = all.flatMap { a -> mix.indices.map { a.turns[it + 1L] ?: 0 } }
            println("TURNS level $level mix $m: %.2f blows a second, closest %.0f ms, %.0f%% closer than 340, peak ${all.maxOf { it.peak }}, turns each in 30 s: $per, never got a turn ${counts.count { it == 0 }} of ${counts.size}".format(all.sumOf { it.blows } / 180f, gaps.min() * 1000, gaps.count { it < 0.34f } * 100f / gaps.size))
        }
    }

    @Test fun noTwoBlowsLandTogether() {
        for (level in listOf(3, 13)) for (mix in mixes) {
            val all = (1..4).map { fight(level, mix, it) }; val gaps = all.flatMap { it.gaps }
            assertTrue("They still fight: ${gaps.size}", gaps.size > 150)
            // The hero walks while they leap, so a few land a little beside the moment that was booked
            assertTrue("level $level: ${gaps.count { it < 0.34f }} of ${gaps.size} too close", gaps.count { it < 0.34f } <= gaps.size * 0.05f)
            assertTrue(all.all { it.peak <= MobRules.maxAttackers(level) })
        }
    }

    @Test fun everybodyGetsHisTurn() {
        for (level in listOf(3, 13)) {
            val all = (1..4).map { fight(level, mixes[1], it) }
            for (type in listOf(ArenaEnemyType.IMP, ArenaEnemyType.BRUTE, ArenaEnemyType.WARLOCK)) {
                val each = all.sumOf { it.byType[type] ?: 0 } / 4f / mixes[1].count { it == type }
                assertTrue("$type at level $level: $each turns in half a minute", each > 1.2f)
            }
        }
    }

    @Test fun aTurnIsNeverLost() {
        // Whoever has just begun is stunned or killed, over and over. The others must go on striking to the end
        for (kill in listOf(false, true)) for (seed in 1..4) {
            var cut = 0; var lastBlow = 0f; var time = 0f; val dice = Random(seed)
            val done = fight(8, List(14) { ArenaEnemyType.IMP } + List(4) { ArenaEnemyType.BRUTE }, seed, 20f) { s ->
                time += 0.02f
                val hit = s.enemies.firstOrNull { it.telegraphTimer > 0f && it.telegraphTimer < it.telegraphDuration * 0.6f }
                if (hit != null) lastBlow = time
                if (hit == null || dice.nextFloat() > 0.05f || kill && cut >= 10) return@fight s
                cut++
                s.copy(enemies = s.enemies.map { if (it.id != hit.id) it else if (kill) it.copy(hp = 0f) else it.copy(staggerTimer = 0.4f) })
            }
            assertTrue("$cut were cut short", cut >= if (kill) 8 else 15)
            assertTrue("Struck last at $lastBlow", lastBlow > 18f)
            assertEquals("Nobody strikes while he is stunned", 0, done.stray)
        }
    }

    @Test fun aHeavyOneIsNotPushedOutOfTheLine() {
        val all = (1..4).map { fight(13, List(16) { ArenaEnemyType.IMP } + ArenaEnemyType.BRUTE, it) }
        assertTrue("${all.map { it.byType[ArenaEnemyType.BRUTE] }}", all.all { (it.byType[ArenaEnemyType.BRUTE] ?: 0) >= 5 })
    }
}

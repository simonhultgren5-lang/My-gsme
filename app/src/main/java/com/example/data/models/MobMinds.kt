package com.example.data.models

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Where each kind wants to be. Called a few times each second for every enemy, never every step.
 * The attack is chosen in MobAttacks, the walking is done by MobFeet.
 */
object MobMinds {
    const val WARLOCK_RANGE = 0.72f
    const val WARLOCK_FEAR = 0.34f
    const val CHASE_LIMIT = 3.2f

    private fun MobMind.near(a: Float, r: Float, pace: Float = 1f) = copy(goalX = cos(a) * r, goalY = sin(a) * r, track = true, pace = pace)
    private fun MobMind.at(x: Float, y: Float, pace: Float = 1f) = copy(goalX = x, goalY = y, track = false, pace = pace)

    /** Life before the hero comes: imps feed and wander, guards stand watch, everyone finds the way home. */
    fun idle(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        val m = e.mind
        if (m.thinkIn > 0f) return e
        if (hypot(m.homeX - e.x, m.homeY - e.y) > 0.3f) {
            return notStuck(e).let { it.copy(mind = it.mind.at(m.homeX, m.homeY, 0.8f).copy(thinkIn = 0.3f)) }
        }
        val watch = e.type == ArenaEnemyType.BRUTE || e.type == ArenaEnemyType.SHIELDBEARER || e.type == ArenaEnemyType.BOSS || m.ambush
        val rest = t.dice.nextFloat() < if (watch) 1f else 0.45f
        val a = t.dice.nextFloat() * 2f * PI.toFloat()
        val mind = if (rest) m.at(e.x, e.y, 0f) else m.at(m.homeX + cos(a) * 0.13f, m.homeY + sin(a) * 0.13f, 0.28f)
        return e.copy(face = if (watch) e.face + (t.dice.nextFloat() - 0.5f) else a, mind = mind.copy(thinkIn = 0.8f + t.dice.nextFloat() * 2f, stuck = 0))
    }

    /** Wanted to walk but did not get anywhere: go round for a moment, the other way next time. */
    private fun notStuck(e: ArenaEnemy): ArenaEnemy {
        val m = e.mind
        val still = m.pace > 0f && hypot(e.x - m.lastX, e.y - m.lastY) < 0.012f
        val stuck = if (still) m.stuck + 1 else 0
        return e.copy(mind = if (stuck >= 3) m.copy(lastX = e.x, lastY = e.y, stuck = 0, detour = 0.55f, side = -m.side) else m.copy(lastX = e.x, lastY = e.y, stuck = stuck))
    }

    fun think(t: MobTurn, e0: ArenaEnemy, pack: List<ArenaEnemy>): ArenaEnemy {
        val p = t.player
        val dist = t.distance(e0)
        // Standing where it wants to be is not being stuck
        val gx = if (e0.mind.track) p.x + e0.mind.goalX else e0.mind.goalX
        val gy = if (e0.mind.track) p.y + e0.mind.goalY else e0.mind.goalY
        val e = if (hypot(gx - e0.x, gy - e0.y) > 0.12f && dist > 0.3f) notStuck(e0) else e0.copy(mind = e0.mind.copy(lastX = e0.x, lastY = e0.y, stuck = 0))
        val every = 0.2f + t.dice.nextFloat() * 0.12f
        var m = e.mind.copy(thinkIn = every)

        // Chase, but not for ever
        if (t.map != null) {
            val far = hypot(e.x - m.homeX, e.y - m.homeY)
            m = m.copy(lost = if (dist > 1.4f || (dist > 0.9f && !t.sees(e.x, e.y, p.x, p.y))) m.lost + every else 0f)
            // He does not follow far out of his room, but never turns his back on a hero beside him
            if (e.type == ArenaEnemyType.BOSS && dist > 0.9f && t.map.roomAt(p.x, p.y) != e.room) return e.copy(mood = MobMood.IDLE, mind = m.at(m.homeX, m.homeY))
            if (m.lost > 5f || (far > CHASE_LIMIT && dist > 0.8f)) {
                return e.copy(awake = false, mood = MobMood.IDLE, mind = m.at(m.homeX, m.homeY, 0.8f).copy(lost = 0f, called = false))
            }
        }

        val a = atan2(e.y - p.y, e.x - p.x)
        if (m.flee > 0f) return e.copy(mood = MobMood.FLEE, mind = m.near(a + m.side * 0.35f, dist + 0.5f, 1.25f))
        val hot = HeatRules.stage(p.heat).ordinal
        val calm = if (m.rage > 0f) MobMood.RAGE else if (dist > 0.75f) MobMood.CHASE else MobMood.CIRCLE
        return when (e.type) {
            ArenaEnemyType.IMP -> {
                // Wait on a ring, in the widest gap. The hotter the blade, the closer they dare to come.
                val leads = e.rank == MobRank.ELITE
                val ring = if (rushes(t, e, pack) || leads) 0.30f else 0.46f - 0.05f * hot + (e.id % 3) * 0.07f
                e.copy(mood = calm, mind = m.near(a + gap(t, e, a), ring + (e.size - 1f) * 0.1f, if (dist > 0.75f) 1f else 0.75f))
            }
            // Straight on, never sideways
            ArenaEnemyType.BRUTE -> e.copy(mood = if (m.rage > 0f) MobMood.RAGE else MobMood.CHASE, mind = m.near(a, 0.21f * e.size))
            ArenaEnemyType.WARLOCK -> {
                if (dist < WARLOCK_FEAR && m.fleeCd <= 0f) {
                    return e.copy(mood = MobMood.FLEE, mind = m.near(a, dist + 0.6f, 1.25f).copy(flee = 0.9f, fleeCd = 3.2f))
                }
                // Behind the nearest friend who can take a blow; after a shot, to another place
                val wall = pack.filter { it.id != e.id && it.type != ArenaEnemyType.WARLOCK && it.type != ArenaEnemyType.MENDER && it.hp > 0f }
                    .minByOrNull { hypot(it.x - e.x, it.y - e.y) }
                val behind = if (wall != null) atan2(wall.y - p.y, wall.x - p.x) else a
                val lean = if (e.attackCd > 1f) m.side * 0.75f else 0f
                val to = a + Shapes.turn(behind - a).coerceIn(-0.6f, 0.6f) + lean
                e.copy(mood = calm, mind = m.near(to, WARLOCK_RANGE, 0.9f))
            }
            // Straight for the warm blade
            ArenaEnemyType.LEECH -> e.copy(mood = calm, mind = m.near(a + m.side * 0.25f, 0.10f, if (dist > 0.5f) 1.15f else 1f))
            // Keeps the length of its rope between itself and the hero, and comes in when he hangs on it
            ArenaEnemyType.TUGMUSSEL -> e.copy(mood = calm, mind = m.near(a + gap(t, e, a) * 0.5f, if (m.moveCd > 0f) 0.5f else 0.72f, 0.95f))
            // Behind the others, where the hero has to come and fetch him
            ArenaEnemyType.BELL_RINGER -> e.copy(mood = calm, mind = m.near(a + m.side * 0.3f, if (m.moveCd > 3f) 0.40f else 0.66f, 0.9f))
            // Round and round under the surface, closer the sooner it can leap. Above it only lies there.
            ArenaEnemyType.UNDERWING -> if (!e.under) e.copy(mood = calm, mind = m.at(e.x, e.y, 0f))
                else e.copy(mood = calm, mind = m.near(a + m.side * 0.95f, 0.30f + 0.09f * m.moveCd.coerceAtMost(2f), 1f))
            ArenaEnemyType.SHIELDBEARER -> {
                val ward = ward(e, pack)
                if (ward == null) e.copy(mood = calm, mind = m.near(a + gap(t, e, a) * 0.4f, 0.24f))
                else {
                    // Between the hero and the one it guards, a little closer to the hero than to its ward
                    val wx = ward.x - p.x
                    val wy = ward.y - p.y
                    val wd = hypot(wx, wy).coerceAtLeast(0.01f)
                    e.copy(mood = calm, mind = m.near(atan2(wy, wx), (wd * 0.45f).coerceIn(0.2f, 0.5f)))
                }
            }
            ArenaEnemyType.MENDER -> {
                val friends = pack.filter { it.id != e.id && it.hp > 0f && it.type != ArenaEnemyType.MENDER }
                if (friends.isEmpty()) {
                    // Alone: run, stop to look, run again
                    if (m.fleeCd > 0f) e.copy(mood = MobMood.FLEE, mind = m.at(e.x, e.y, 0f))
                    else e.copy(mood = MobMood.FLEE, mind = m.near(a, dist + 0.6f, 1.2f).copy(flee = 1f, fleeCd = 2f))
                } else {
                    val worst = friends.filter { it.hp < it.maxHp * 0.85f }.minByOrNull { it.hp / it.maxHp }
                    val by = worst ?: friends.maxBy { t.distance(it) }
                    val out = atan2(by.y - p.y, by.x - p.x)
                    e.copy(mood = calm, mind = m.at(by.x + cos(out) * 0.2f, by.y + sin(out) * 0.2f, if (worst != null) 1.25f else 0.9f))
                }
            }
            ArenaEnemyType.BOSS -> e.copy(mood = calm, mind = m.near(a, 0.26f))
        }
    }

    /** The one a Shieldbearer stands in front of: its leader, else the nearest shooter or Mender. */
    fun ward(e: ArenaEnemy, pack: List<ArenaEnemy>): ArenaEnemy? =
        pack.firstOrNull { it.id != e.id && it.hp > 0f && it.rank == MobRank.ELITE && it.type != ArenaEnemyType.SHIELDBEARER }
            ?: pack.filter { it.hp > 0f && (it.type == ArenaEnemyType.WARLOCK || it.type == ArenaEnemyType.MENDER) }
                .minByOrNull { hypot(it.x - e.x, it.y - e.y) }

    /** Imps come in turns: half of a big pack rushes, then the other half. */
    fun rushes(t: MobTurn, e: ArenaEnemy, pack: List<ArenaEnemy>): Boolean =
        pack.size < 5 || (t.state.elapsedSeconds / 1.6f).toInt() % 2 == (e.id % 2).toInt()

    /** Which way to walk along the ring to get away from the neighbours. */
    private fun gap(t: MobTurn, e: ArenaEnemy, a: Float): Float {
        val p = t.player
        var left = PI.toFloat()
        var right = PI.toFloat()
        for (o in t.enemies) {
            if (o.id == e.id || !o.awake || o.hp <= 0f) continue
            val dx = o.x - p.x
            val dy = o.y - p.y
            if (dx * dx + dy * dy > 0.7f) continue
            val d = Shapes.turn(atan2(dy, dx) - a)
            if (d >= 0f) { if (d < left) left = d } else if (-d < right) right = -d
        }
        return ((left - right) * 0.5f).coerceIn(-0.6f, 0.6f)
    }
}

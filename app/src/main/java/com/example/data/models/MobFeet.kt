package com.example.data.models

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Walking: through halls, around pillars, and without standing inside each other or the hero. */
object MobFeet {
    const val HERO_ROOM = 0.075f

    fun body(e: ArenaEnemy): Float = e.type.radius * e.size

    /** Towards the place it chose beside the hero. While a wall is between them, first towards the hero himself. */
    fun follow(t: MobTurn, e: ArenaEnemy, speed: Float, dt: Float): ArenaEnemy {
        val p = t.player
        val m = e.mind
        if (!m.track) return step(t, e, m.goalX, m.goalY, speed, dt)
        val way = m.flee <= 0f && t.map?.nav?.apart(e.x, e.y, p.x, p.y) == true
        return if (way) step(t, e, p.x, p.y, speed, dt) else step(t, e, p.x + m.goalX, p.y + m.goalY, speed, dt)
    }

    /** One step towards a point on the floor. [speed] is units per second. */
    fun step(t: MobTurn, e: ArenaEnemy, gx: Float, gy: Float, speed: Float, dt: Float): ArenaEnemy {
        var x = e.x
        var y = e.y
        val far = hypot(gx - x, gy - y)
        val (wx, wy) = if (far < 0.12f) gx to gy else t.map?.nav?.toward(x, y, gx, gy) ?: (gx to gy)
        val dx = wx - x
        val dy = wy - y
        val d = hypot(dx, dy)
        var vx = 0f
        var vy = 0f
        if (d > 0.02f && speed > 0f) {
            var nx = dx / d
            var ny = dy / d
            val around = around(t.map, x, y, nx, ny, d, body(e) * 0.7f, e.mind.side)
            val bend = around + if (e.mind.detour > 0f) e.mind.side * 1.35f else 0f
            if (bend != 0f) {
                val c = cos(bend)
                val s = sin(bend)
                val ox = nx
                nx = ox * c - ny * s
                ny = ox * s + ny * c
            }
            // Slow down on arrival, so nobody trembles on the spot
            val v = speed * (d / 0.08f).coerceAtMost(1f)
            vx = nx * v
            vy = ny * v
        }
        val hold = if (e.type == ArenaEnemyType.BOSS) 0.15f else if (e.rank == MobRank.ELITE) 0.45f else 1f
        val (ex, ey) = t.walk(x, y, x + (vx + e.knockVx * hold) * dt, y + (vy + e.knockVy * hold) * dt, body(e) * 0.7f)
        x = ex
        y = ey
        return if (x == e.x && y == e.y) e else e.copy(x = x, y = y)
    }

    /** The angle to turn away with when a pillar stands in the way. */
    private fun around(map: ActMap?, x: Float, y: Float, nx: Float, ny: Float, goal: Float, size: Float, side: Float): Float {
        for (p in map?.pillars ?: return 0f) {
            val px = p.x - x
            val py = p.y - y
            if (abs(px) > 0.45f || abs(py) > 0.45f) continue
            val along = px * nx + py * ny
            if (along <= 0f || along > 0.38f || along > goal) continue
            val off = nx * py - ny * px
            val need = p.r + size + 0.03f
            if (abs(off) >= need) continue
            val turn = (1f - (along / 0.38f)) * 1.1f + 0.35f
            return if (abs(off) < 0.01f) side * turn else if (off > 0f) -turn else turn
        }
        return 0f
    }

    private fun weight(e: ArenaEnemy): Float = when {
        e.type == ArenaEnemyType.BOSS -> 30f
        e.telegraphTimer > 0f || e.restTimer > 0f -> 12f
        e.rank == MobRank.ELITE -> 8f
        e.type == ArenaEnemyType.BRUTE -> 7f
        e.type == ArenaEnemyType.SHIELDBEARER -> 3f
        else -> 1f
    }

    /** Pushes overlapping bodies apart. Sorted along x, so each one only looks at its near neighbours. */
    fun separate(t: MobTurn) {
        val p = t.player
        val list = t.enemies
        val near = ArrayList<Int>(list.size)
        for (i in list.indices) {
            val e = list[i]
            if (e.hp > 0f && !e.under && e.moveTimer <= 0f && abs(e.x - p.x) + abs(e.y - p.y) < 3.2f) near.add(i)
        }
        val order = near.sortedBy { list[it].x }
        val n = order.size
        val xs = FloatArray(n) { list[order[it]].x }
        val ys = FloatArray(n) { list[order[it]].y }
        val rs = FloatArray(n) { body(list[order[it]]) }
        val ws = FloatArray(n) { weight(list[order[it]]) }
        val moved = BooleanArray(n)
        for (a in 0 until n) {
            var b = a + 1
            while (b < n && xs[b] - xs[a] < 0.42f) {
                val need = (rs[a] + rs[b]) * 1.28f
                var dx = xs[b] - xs[a]
                var dy = ys[b] - ys[a]
                val q = dx * dx + dy * dy
                if (q < need * need) {
                    var d = sqrt(q)
                    if (d < 0.004f) { dx = 0.004f; dy = if (a % 2 == 0) 0.004f else -0.004f; d = 0.0057f }
                    val push = (need - d) * 0.5f / d
                    val share = ws[b] / (ws[a] + ws[b])
                    xs[a] -= dx * push * share
                    ys[a] -= dy * push * share
                    xs[b] += dx * push * (1f - share)
                    ys[b] += dy * push * (1f - share)
                    moved[a] = true
                    moved[b] = true
                }
                b++
            }
        }
        for (k in 0 until n) {
            // Nobody stands inside the hero. The Warden is too heavy to be moved, but keeps his own distance.
            val dx = xs[k] - p.x
            val dy = ys[k] - p.y
            val d = hypot(dx, dy)
            val need = rs[k] + HERO_ROOM
            if (d < need) {
                val f = (need - d) * 0.7f
                if (d > 0.004f) { xs[k] += dx / d * f; ys[k] += dy / d * f } else xs[k] += f
                moved[k] = true
            }
            if (!moved[k]) continue
            val e = list[order[k]]
            if (abs(xs[k] - e.x) + abs(ys[k] - e.y) < 0.0012f) continue
            val (x, y) = t.walk(e.x, e.y, xs[k], ys[k], rs[k] * 0.7f)
            list[order[k]] = e.copy(x = x, y = y)
        }
    }
}

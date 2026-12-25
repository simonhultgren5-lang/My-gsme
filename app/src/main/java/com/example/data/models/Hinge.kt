package com.example.data.models

import com.example.core.CombatSfx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Three walls of brine that roll through his room, one after the other. Each has one gap. [t] runs from the first warning. */
data class BrineWalls(
    val x: Float, val y: Float, val a: Float, val scale: Float, val gaps: List<Float>, val damage: Float,
    val t: Float = 0f, val struck: Set<Int> = emptySet()
) {
    /** How far wall [i] has come, -1.1 to 1.1, or null when it is not rolling. */
    fun at(i: Int): Float? = (t - Hinge.WALL_WARN - i * Hinge.WALL_APART).takeIf { it in 0f..Hinge.WALL_ROLL }?.let { -1.1f + 2.2f * it / Hinge.WALL_ROLL }
    val over: Boolean get() = t > Hinge.WALL_WARN + 2 * Hinge.WALL_APART + Hinge.WALL_ROLL
}

/**
 * Old Hinge, the crab that walked off with the sluice gate. The gate is his shell: orange or white cracks it and he goes down,
 * but he lifts it again after a while. At 70% the water climbs, at 35% the gate breaks for good and he runs wild.
 */
object Hinge {
    const val NAME = "Old Hinge"
    const val FLOOD_AT = 0.70f
    const val BREAK_AT = 0.35f
    /** Down after his gate has cracked, and how long before he has lifted it again. */
    const val DOWN = 1.9f
    const val LIFTS = 7f
    /** Without the gate every hit bites deeper. */
    const val SOFT = 1.25f
    const val OPEN_PRESS = 1.25f
    const val TIDE = 2f
    const val WALL_WARN = 1.6f
    const val WALL_APART = 0.42f
    const val WALL_ROLL = 1.0f
    const val WALL_GAP = 0.175f
    const val WALL_THICK = 0.06f
    /** Against the numbers of the Warden. */
    const val LONGER = 1.25f
    const val HARDER = 1.0f

    fun isIt(e: ArenaEnemy): Boolean = e.type == ArenaEnemyType.BOSS && e.title == NAME

    /** The boss of the zone puts on the gate. */
    fun dressed(e: ArenaEnemy, zone: ActOneZone): ArenaEnemy =
        if (zone != ActOneZone.EMPTY_SLUICE || e.type != ArenaEnemyType.BOSS) e
        else e.copy(title = NAME, shell = true, hp = e.hp * LONGER, maxHp = e.maxHp * LONGER, damage = e.damage * HARDER)

    fun takes(e: ArenaEnemy): Float = (if (e.mind.phase >= 2) SOFT else 1f) * if (e.move == MobMove.PRESS && e.restTimer > 0f) OPEN_PRESS else 1f

    fun start(t: MobTurn, e: ArenaEnemy): ArenaEnemy? {
        val p = t.player
        val m = e.mind
        val life = e.hp / e.maxHp
        val a = atan2(p.y - e.y, p.x - e.x)
        val dist = t.distance(e)
        if (m.phase == 0 && life <= FLOOD_AT) {
            t.banner = "The water climbs!"
            t.shake = maxOf(t.shake, 12f)
            t.play(CombatSfx.BOSS_ENRAGE)
            for (side in listOf(-1f, 1f)) MobBrain.minion(t, e, ArenaEnemyType.TUGMUSSEL, a + side * PI.toFloat() / 2f, 0.35f, MobRules.make(0L, ArenaEnemyType.TUGMUSSEL, 0f, 0f, t.level).maxHp, 1f)
            return walls(e.copy(mind = m.copy(phase = 1)), a)
        }
        if (m.phase == 1 && life <= BREAK_AT) {
            t.banner = "The gate breaks!"
            t.shake = maxOf(t.shake, 16f)
            t.play(CombatSfx.BOSS_ENRAGE)
            t.ring(e.x, e.y, 0.4f)
            return e.copy(shell = false, enraged = true, speed = e.speed * 1.3f, attackCd = 0.9f, restTimer = 0.9f, mind = m.copy(phase = 2, called = false, powerCd = 5f))
        }
        if (e.attackCd > 0f) return null
        val options = mutableListOf<Pair<MobMove, Float>>()
        if (dist < 0.42f) options += MobMove.PINCH to 3f
        if (dist < 0.80f) options += MobMove.PRESS to 2f
        if (dist in 0.45f..1.05f && m.moveCd <= 0f && p.pull == null && t.sees(e.x, e.y, p.x, p.y)) options += MobMove.HOOK to 3f
        if (m.phase >= 1 && m.powerCd <= 0f) options += MobMove.WALLS to 3f
        val run = if (m.phase >= 2 && dist > 0.40f) MobAttacks.lane(t, e, MobMove.RUSH, a, dist) else null
        if (run != null) options += MobMove.RUSH to 3f
        val fresh = options.filter { it.first != m.lastMove }.ifEmpty { options }
        if (fresh.isEmpty()) return null
        var pick = t.dice.nextFloat() * fresh.sumOf { it.second.toDouble() }.toFloat()
        val move = fresh.firstOrNull { pick -= it.second; pick <= 0f }?.first ?: fresh.last().first
        val next = e.copy(mind = m.copy(lastMove = move))
        return when (move) {
            MobMove.HOOK -> MobAttacks.begin(next, move, a).copy(telWide = 0.11f, mind = next.mind.copy(moveCd = 6f))
            MobMove.RUSH -> run!!.copy(mind = next.mind)
            MobMove.WALLS -> walls(next, a)
            else -> MobAttacks.begin(next, move, a)
        }
    }

    private fun walls(e: ArenaEnemy, a: Float) = MobAttacks.begin(e, MobMove.WALLS, a).copy(mind = e.mind.copy(powerCd = 14f, lastMove = MobMove.WALLS))

    /** Called when his warning begins: the walls show themselves while he winches. */
    fun flood(t: MobTurn, e: ArenaEnemy) {
        val r = t.map?.rooms?.getOrNull(e.room)?.rect ?: MapRect(-1f, -1f, 1f, 1f)
        val a = t.dice.nextInt(4) * PI.toFloat() / 2f
        // The next gap is always near enough to reach
        var g = (t.dice.nextFloat() - 0.5f) * 0.9f
        val gaps = List(3) { i -> if (i > 0) { val s = 0.18f + t.dice.nextFloat() * 0.16f; g = if (g > 0.35f || g > -0.35f && t.dice.nextBoolean()) g - s else g + s }; g }
        t.walls = BrineWalls(r.cx, r.cy, a, max(r.x1 - r.x0, r.y1 - r.y0) / 2.2f, gaps, e.damage * MobMove.WALLS.power)
    }

    fun blow(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        val p = t.player
        return when (e.move) {
            MobMove.PINCH, MobMove.PRESS -> {
                val press = e.move == MobMove.PRESS
                if (Shapes.holds(TelShape.CONE, e.x, e.y, e.telA, e.telLen * MobMove.EDGE, e.telWide, p.x, p.y)) t.hurt(e.damage * e.move.power, heavy = press)
                t.shake = maxOf(t.shake, if (press) 15f else 7f)
                t.play(CombatSfx.BOSS_SLAM)
                t.sparks(e.x + cos(e.telA) * 0.35f, e.y + sin(e.telA) * 0.35f, if (press) 12 else 6, ParticleColor.FROST)
                e.copy(attackCd = if (press) 2.3f else if (e.mind.phase >= 2) 1.0f else 1.5f)
            }
            MobMove.HOOK -> {
                val caught = p.invulnTimer <= 0f && p.dashTimer <= 0f && Shapes.holds(TelShape.LANE, e.x, e.y, e.telA, e.telLen, e.telWide, p.x, p.y)
                if (!caught) return e.copy(attackCd = 1.6f)
                t.player = p.copy(pull = Pull(e.id, e.x, e.y, Pull.SECONDS))
                t.texts.add(ArenaFloatingText(t.nextId++, p.x, p.y - 0.16f, "Hooked", isCrit = true))
                t.shake = maxOf(t.shake, 6f)
                // He reels him in and reaches for him with the claw
                e.copy(attackCd = 0.35f, restTimer = 0.35f)
            }
            else -> e.copy(attackCd = 1.2f)
        }
    }

    /** The gate goes up again, and the walls roll. */
    fun step(s: ArenaState, dt: Float): ArenaState {
        val i = s.enemies.indexOfFirst { isIt(it) }
        if (i < 0) return if (s.walls == null) s else s.copy(walls = null)
        var out = s
        val e = s.enemies[i]
        if (e.awake && e.hp > 0f && e.mind.phase < 2) {
            val m = e.mind
            val next = when {
                e.shell && !m.called -> e.copy(mind = m.copy(called = true))
                // It has just cracked
                !e.shell && m.called -> e.copy(mind = m.copy(called = false, trailCd = LIFTS))
                !e.shell && m.trailCd <= 0f && e.staggerTimer <= 0f -> e.copy(shell = true, mind = m.copy(called = true))
                else -> e
            }
            if (next !== e) out = out.copy(enemies = s.enemies.toMutableList().also { it[i] = next })
        }
        val w = out.walls ?: return out
        // Whoever stops the winch stops the water
        val stopped = w.t < WALL_WARN - 0.05f && (e.move != MobMove.WALLS || e.telegraphTimer <= 0f)
        if (e.hp <= 0f || !e.awake || stopped) return out.copy(walls = null)
        var now = w.copy(t = w.t + dt)
        if (now.over) return out.copy(walls = null)
        var p = out.player
        for (n in 0..2) {
            val at = now.at(n) ?: continue
            if (n in now.struck) continue
            val dx = (p.x - w.x) / w.scale
            val dy = (p.y - w.y) / w.scale
            val along = dx * cos(w.a) + dy * sin(w.a)
            val across = -dx * sin(w.a) + dy * cos(w.a)
            if (abs(along - at) > WALL_THICK || abs(across - w.gaps[n]) <= WALL_GAP || abs(across) > 1.15f) continue
            if (p.dashTimer > 0f || p.invulnTimer > 0f || p.hp <= 0f) continue
            val harm = kotlin.math.round(w.damage * TreeRules.takes(p)).coerceAtLeast(1f)
            val (x, y) = s.map?.move(p.x, p.y, p.x + cos(w.a) * 0.16f, p.y + sin(w.a) * 0.16f) ?: (p.x to p.y)
            p = p.copy(x = x, y = y, hp = (p.hp - harm).coerceAtLeast(0f), hurtFlash = 0.3f, invulnTimer = 0.45f, heat = (p.heat - FloodRules.STEALS).coerceAtLeast(0f))
            now = now.copy(struck = now.struck + n)
            out = out.copy(floatingTexts = out.floatingTexts + ArenaFloatingText(out.nextId, p.x, p.y - 0.14f, "-${harm.toInt()}", isCrit = true, style = 1), nextId = out.nextId + 1, shakeMagnitude = maxOf(out.shakeMagnitude, 9f))
        }
        return out.copy(walls = now, player = p)
    }

    /** The water climbs faster while he calls it. */
    fun tide(s: ArenaState): Float = if (s.enemies.any { isIt(it) && it.awake && it.hp > 0f && it.mind.phase >= 1 }) TIDE else 1f
}

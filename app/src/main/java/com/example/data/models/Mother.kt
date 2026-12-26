package com.example.data.models

import com.example.core.CombatSfx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Three rings of sound that roll out from her bell. Each has one gap, an angle seen from her. [t] runs from when she lifts her arm. */
data class BellRings(val x: Float, val y: Float, val gaps: List<Float>, val damage: Float, val t: Float = 0f, val struck: Set<Int> = emptySet()) {
    /** How far out ring [i] is, or null when it is not on its way. */
    fun at(i: Int): Float? = (t - Mother.RING_WARN - i * Mother.RING_APART).takeIf { it in 0f..Mother.RING_ROLL }?.let { Mother.RING_REACH * it / Mother.RING_ROLL }
    val over: Boolean get() = t > Mother.RING_WARN + 2 * Mother.RING_APART + Mother.RING_ROLL
}

/**
 * The Bellmother. The bell is her shell: an orange or white quench cracks it and she goes down, and so does a mould that falls on her.
 * When she strikes it herself, rings of sound roll out, the bronze runs, and from 68% the cranes let go as well. At 35% the bell breaks for good.
 */
object Mother {
    const val NAME = "The Bellmother"
    const val CRANES_AT = 0.68f
    const val BREAK_AT = 0.35f
    const val LIFTS = 8f
    const val SOFT = 1.25f
    const val OPEN_CLAPPER = 1.25f
    /** What a mould takes of her life when it falls on her. The bell it cracks is worth more. */
    const val MOULD = 0.02f
    const val RING_WARN = 1.5f
    const val RING_APART = 0.65f
    const val RING_ROLL = 1.5f
    const val RING_REACH = 1.9f
    /** Half the gap, as an angle, so it is wide far out and narrow close to her. */
    const val RING_GAP = 0.42f
    const val RING_THICK = 0.055f
    /** Against the numbers of the Warden. */
    const val LONGER = 2.4f
    const val HARDER = 1.15f

    fun isIt(e: ArenaEnemy): Boolean = e.type == ArenaEnemyType.BOSS && e.title == NAME

    fun dressed(e: ArenaEnemy, zone: ActOneZone): ArenaEnemy =
        if (zone != ActOneZone.BLACK_BELFRY || e.type != ArenaEnemyType.BOSS) e
        else e.copy(title = NAME, shell = true, hp = e.hp * LONGER, maxHp = e.maxHp * LONGER, damage = e.damage * HARDER)

    fun takes(e: ArenaEnemy): Float = (if (e.mind.phase >= 2) SOFT else 1f) * if (e.move == MobMove.CLAPPER && e.restTimer > 0f) OPEN_CLAPPER else 1f

    fun start(t: MobTurn, e: ArenaEnemy): ArenaEnemy? {
        val p = t.player
        val m = e.mind
        val life = e.hp / e.maxHp
        val a = atan2(p.y - e.y, p.x - e.x)
        val dist = t.distance(e)
        if (m.phase == 0 && life <= CRANES_AT) {
            t.banner = "The cranes wake!"
            t.shake = maxOf(t.shake, 12f)
            t.play(CombatSfx.BOSS_ENRAGE)
            for (side in listOf(-1f, 1f)) MobBrain.minion(t, e, ArenaEnemyType.BELL_RINGER, a + side * PI.toFloat() / 2f, 0.5f, MobRules.make(0L, ArenaEnemyType.BELL_RINGER, 0f, 0f, t.level).maxHp, 1f)
            return rings(e.copy(mind = m.copy(phase = 1)), a)
        }
        if (m.phase == 1 && life <= BREAK_AT) {
            t.banner = "The bell breaks!"
            t.shake = maxOf(t.shake, 16f)
            t.play(CombatSfx.BOSS_ENRAGE)
            t.ring(e.x, e.y, 0.4f)
            return e.copy(shell = false, enraged = true, speed = e.speed * 1.35f, attackCd = 0.9f, restTimer = 0.9f, mind = m.copy(phase = 2, called = false, powerCd = 4f))
        }
        if (e.attackCd > 0f) return null
        val options = mutableListOf<Pair<MobMove, Float>>()
        if (dist < 0.44f) options += MobMove.SWEEP to 3f
        if (dist < 0.62f) options += MobMove.CLAPPER to 2.5f
        if (m.powerCd <= 0f) options += MobMove.RINGS to 4f
        val run = if (m.phase >= 2 && dist > 0.40f) MobAttacks.lane(t, e, MobMove.RUSH, a, dist) else null
        if (run != null) options += MobMove.RUSH to 3f
        val fresh = options.filter { it.first != m.lastMove }.ifEmpty { options }
        if (fresh.isEmpty()) return null
        var pick = t.dice.nextFloat() * fresh.sumOf { it.second.toDouble() }.toFloat()
        val move = fresh.firstOrNull { pick -= it.second; pick <= 0f }?.first ?: fresh.last().first
        val next = e.copy(mind = m.copy(lastMove = move))
        return when (move) {
            MobMove.RUSH -> run!!.copy(mind = next.mind)
            MobMove.RINGS -> rings(next, a)
            else -> MobAttacks.begin(next, move, a)
        }
    }

    private fun rings(e: ArenaEnemy, a: Float) = MobAttacks.begin(e, MobMove.RINGS, a).copy(mind = e.mind.copy(powerCd = if (e.mind.phase >= 2) 9f else 12f, lastMove = MobMove.RINGS))

    /** Called when her arm goes up: where the gaps are is shown at once. The first is near him, each next one a short walk away. */
    fun ringing(t: MobTurn, e: ArenaEnemy) {
        fun side() = if (t.dice.nextBoolean()) 1f else -1f
        var g = atan2(t.player.y - e.y, t.player.x - e.x) + side() * (0.45f + t.dice.nextFloat() * 0.35f)
        val gaps = List(3) { i -> if (i > 0) g += side() * (0.38f + t.dice.nextFloat() * 0.25f); g }
        t.bellRings = BellRings(e.x, e.y, gaps, e.damage * MobMove.RINGS.power)
    }

    fun blow(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        val p = t.player
        if (e.move == MobMove.RINGS) {
            // Her own bell does what every bell down here does
            t.bells += e.x to e.y
            t.shake = maxOf(t.shake, 10f)
            return e.copy(attackCd = 1.3f)
        }
        if (e.move != MobMove.SWEEP && e.move != MobMove.CLAPPER) return e.copy(attackCd = 1.2f)
        val clapper = e.move == MobMove.CLAPPER
        if (Shapes.holds(TelShape.CONE, e.x, e.y, e.telA, e.telLen * MobMove.EDGE, e.telWide, p.x, p.y)) t.hurt(e.damage * e.move.power, heavy = clapper)
        t.shake = maxOf(t.shake, if (clapper) 15f else 7f)
        t.play(CombatSfx.BOSS_SLAM)
        t.sparks(e.x + cos(e.telA) * 0.35f, e.y + sin(e.telA) * 0.35f, if (clapper) 12 else 6, ParticleColor.EMBER)
        return e.copy(attackCd = if (clapper) 2.1f else if (e.mind.phase >= 2) 0.9f else 1.4f)
    }

    /** Something heavy fell on the bell. */
    fun cracked(e: ArenaEnemy): ArenaEnemy = if (!e.shell) e else e.copy(shell = false, staggerTimer = maxOf(e.staggerTimer, Hinge.DOWN), staggerGuard = 6f, telegraphTimer = 0f, move = MobMove.NONE)

    /** The bell closes again, and the rings roll. */
    fun step(s: ArenaState, dt: Float): ArenaState {
        val i = s.enemies.indexOfFirst { isIt(it) }
        if (i < 0) return if (s.bellRings == null) s else s.copy(bellRings = null)
        var out = s
        val e = s.enemies[i]
        if (e.awake && e.hp > 0f && e.mind.phase < 2) {
            val m = e.mind
            val next = when {
                e.shell && !m.called -> e.copy(mind = m.copy(called = true))
                !e.shell && m.called -> e.copy(mind = m.copy(called = false, trailCd = LIFTS))
                !e.shell && m.trailCd <= 0f && e.staggerTimer <= 0f -> e.copy(shell = true, mind = m.copy(called = true))
                else -> e
            }
            if (next !== e) out = out.copy(enemies = s.enemies.toMutableList().also { it[i] = next })
        }
        val w = out.bellRings ?: return out
        // Whoever stops her arm stops the bell
        val stopped = w.t < RING_WARN - 0.05f && (e.move != MobMove.RINGS || e.telegraphTimer <= 0f)
        if (e.hp <= 0f || !e.awake || stopped) return out.copy(bellRings = null)
        var now = w.copy(t = w.t + dt)
        if (now.over) return out.copy(bellRings = null)
        var p = out.player
        for (n in 0..2) {
            val r = now.at(n) ?: continue
            if (n in now.struck) continue
            val dx = p.x - w.x
            val dy = p.y - w.y
            // The walls of her room keep the sound in
            if (s.map != null && s.map.roomAt(p.x, p.y) != e.room) continue
            if (abs(hypot(dx, dy) - r) > RING_THICK || abs(Shapes.turn(atan2(dy, dx) - w.gaps[n])) <= RING_GAP) continue
            if (p.dashTimer > 0f || p.invulnTimer > 0f || p.hp <= 0f) continue
            val harm = kotlin.math.round(w.damage * TreeRules.takes(p)).coerceAtLeast(1f)
            p = p.copy(hp = (p.hp - harm).coerceAtLeast(0f), hurtFlash = 0.3f, invulnTimer = 0.4f, folds = (p.folds - 1).coerceAtLeast(0))
            now = now.copy(struck = now.struck + n)
            out = out.copy(floatingTexts = out.floatingTexts + ArenaFloatingText(out.nextId, p.x, p.y - 0.14f, "-${harm.toInt()}", isCrit = true, style = 1), nextId = out.nextId + 1, shakeMagnitude = maxOf(out.shakeMagnitude, 9f))
        }
        return out.copy(bellRings = now, player = p)
    }
}

package com.example.data.models

import com.example.core.CombatSfx
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The Forge Warden. He learns a new trick at 60% and one more at 25%. */
object Warden {
    const val RAIN_AT = 0.60f
    const val FLOOR_AT = 0.25f
    /** The three blows of the combo: half angle, reach, power. */
    private val blows = listOf(Triple(0.85f, 0.42f, 0.7f), Triple(0.85f, 0.42f, 0.7f), Triple(1.25f, 0.50f, 1.1f))

    fun start(t: MobTurn, e: ArenaEnemy): ArenaEnemy? {
        val p = t.player
        val m = e.mind
        val life = e.hp / e.maxHp
        val a = atan2(p.y - e.y, p.x - e.x)
        val dist = t.distance(e)
        // A new part of the fight always opens with its new trick
        if (m.phase == 0 && life <= RAIN_AT) {
            t.banner = "Embers fall!"
            t.shake = maxOf(t.shake, 14f)
            t.play(CombatSfx.BOSS_ENRAGE)
            return rain(e.copy(enraged = true, speed = e.speed * 1.15f), a).let { it.copy(mind = it.mind.copy(phase = 1)) }
        }
        if (m.phase == 1 && life <= FLOOR_AT) {
            t.banner = "The floor burns!"
            t.shake = maxOf(t.shake, 14f)
            t.play(CombatSfx.BOSS_ENRAGE)
            return floor(e, a).let { it.copy(mind = it.mind.copy(phase = 2)) }
        }
        if (e.attackCd > 0f) return null
        val options = mutableListOf<Pair<MobMove, Float>>()
        if (dist < 0.44f) options += MobMove.COMBO to 3f
        if (dist < 0.52f) options += MobMove.SLAM to 2f
        val run = if (dist > 0.40f) MobAttacks.lane(t, e, MobMove.RUSH, a, dist) else null
        if (run != null) options += MobMove.RUSH to 3f
        if (m.phase >= 1 && m.moveCd <= 0f) options += MobMove.RAIN to 2.5f
        if (m.phase >= 2 && m.powerCd <= 0f) options += MobMove.FLOOR to 2.5f
        val fresh = options.filter { it.first != m.lastMove }.ifEmpty { options }
        if (fresh.isEmpty()) return null
        var pick = t.dice.nextFloat() * fresh.sumOf { it.second.toDouble() }.toFloat()
        val move = fresh.firstOrNull { pick -= it.second; pick <= 0f }?.first ?: fresh.last().first
        val next = e.copy(mind = m.copy(lastMove = move))
        return when (move) {
            MobMove.COMBO -> swing(next, a, 0)
            MobMove.SLAM -> MobAttacks.begin(next, move, a)
            MobMove.RUSH -> MobAttacks.lane(t, next, move, a, dist)
            MobMove.RAIN -> rain(next, a)
            else -> floor(next, a)
        }
    }

    private fun swing(e: ArenaEnemy, a: Float, n: Int): ArenaEnemy {
        val (half, reach, _) = blows[n]
        return MobAttacks.begin(e, MobMove.COMBO, a, reach, wind = if (n == 0) 0.75f else 0.65f).copy(telWide = half, mind = e.mind.copy(combo = n))
    }

    private fun rain(e: ArenaEnemy, a: Float) = MobAttacks.begin(e, MobMove.RAIN, a).copy(mind = e.mind.copy(moveCd = 13f, lastMove = MobMove.RAIN))
    private fun floor(e: ArenaEnemy, a: Float) = MobAttacks.begin(e, MobMove.FLOOR, a).copy(mind = e.mind.copy(powerCd = 12f, lastMove = MobMove.FLOOR))

    /** Three volleys while he strikes the anvil: one circle under the hero, the others around. */
    fun volley(t: MobTurn, e: ArenaEnemy, left: Float) {
        for (at in listOf(2.3f, 1.55f, 0.8f)) if (e.telegraphTimer > at && left <= at) {
            val spin = t.dice.nextFloat() * 6f
            repeat(5) { i ->
                val a = spin + i * PI.toFloat() / 2f
                val r = if (i == 0) 0f else 0.32f + t.dice.nextFloat() * 0.18f
                t.danger(HazardKind.EMBER_RAIN, TelShape.CIRCLE, t.player.x + cos(a) * r, t.player.y + sin(a) * r, 0.13f, 1.0f, e.damage * MobMove.RAIN.power)
            }
        }
    }

    fun blow(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        val p = t.player
        when (e.move) {
            MobMove.COMBO -> {
                if (Shapes.holds(TelShape.CONE, e.x, e.y, e.telA, e.telLen, e.telWide, p.x, p.y)) t.hurt(e.damage * blows[e.mind.combo].third)
                t.shake = maxOf(t.shake, 7f)
                t.play(CombatSfx.BOSS_SLAM)
                t.sparks(e.x + cos(e.telA) * 0.3f, e.y + sin(e.telA) * 0.3f, 6)
                if (e.mind.combo >= 2) return e.copy(attackCd = 1.5f)
                val a = atan2(p.y - e.y, p.x - e.x)
                val (x, y) = t.walk(e.x, e.y, e.x + cos(a) * 0.08f, e.y + sin(a) * 0.08f, MobFeet.body(e) * 0.7f)
                return swing(if (t.distance(e) > 0.3f) e.copy(x = x, y = y, restTimer = 0f) else e.copy(restTimer = 0f), a, e.mind.combo + 1)
            }
            MobMove.SLAM -> {
                t.hitStop = maxOf(t.hitStop, 0.045f)
                t.shake = maxOf(t.shake, 16f)
                t.play(CombatSfx.BOSS_SLAM)
                t.ring(e.x, e.y, e.telLen)
                t.sparks(e.x, e.y, 14)
                if (t.distance(e) <= e.telLen * MobMove.EDGE) t.hurt(e.damage * MobMove.SLAM.power, heavy = true)
                // The floor answers further out: step in to the stuck hammer, or stay well away
                t.danger(HazardKind.SHOCK, TelShape.RING, e.x, e.y, 0.80f, if (e.mind.phase >= 2) MobMove.AFTERSHOCK_LATE else MobMove.AFTERSHOCK, e.damage * 0.6f, w = 0.34f)
                return e.copy(attackCd = 2.4f)
            }
            MobMove.FLOOR -> {
                val r = t.map?.rooms?.getOrNull(e.room)?.rect ?: MapRect(-0.92f, -0.92f, 0.92f, 0.92f)
                val alongX = t.dice.nextBoolean()
                val from = if (alongX) r.y0 else r.x0
                val span = if (alongX) r.y1 - r.y0 else r.x1 - r.x0
                val shift = t.dice.nextFloat() * 0.12f
                // Four strips with a wide clean lane between them
                repeat(4) { i ->
                    val c = from + span * (0.08f + shift + i * 0.24f)
                    t.danger(
                        HazardKind.FLOOR, TelShape.LANE, if (alongX) r.x0 else c, if (alongX) c else r.y0, 0f, 1.4f, e.damage * MobMove.FLOOR.power, life = 5f,
                        a = if (alongX) 0f else PI.toFloat() / 2f, len = if (alongX) r.x1 - r.x0 else r.y1 - r.y0, w = span * 0.055f
                    )
                }
                return e.copy(attackCd = 0.8f)
            }
            else -> return e.copy(attackCd = 1f)
        }
    }
}

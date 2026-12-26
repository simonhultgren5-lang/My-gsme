package com.example.data.models

import com.example.core.CombatSfx
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Starting a move, the warning, the blow, and the opening afterwards. */
object MobAttacks {
    const val SHOT_SPEED = 1.25f
    /** The pit glows this long before it bursts. */
    const val PIT_WAIT = 0.9f

    fun begin(e: ArenaEnemy, move: MobMove, a: Float, len: Float = move.reach, x: Float = e.x, y: Float = e.y, wind: Float = move.windUp): ArenaEnemy = e.copy(
        move = move, telegraphTimer = wind, telegraphDuration = wind,
        telegraphRadius = if (move.shape == TelShape.CIRCLE) len else 0f,
        telX = x, telY = y, telA = a, telLen = len,
        // A lane grows with the body, a cone keeps its angle
        telWide = move.wide * if (move.shape == TelShape.LANE) e.size else 1f, face = a
    )

    /** So long before what an enemy has begun reaches the hero, if he stays where he is. */
    fun landsIn(e: ArenaEnemy, px: Float, py: Float): Float {
        val far = (hypot(px - e.x, py - e.y) - 0.12f).coerceAtLeast(0f)
        val run = if (e.move.travels) minOf(far, e.telLen) / e.move.speed else 0f
        return if (e.telegraphTimer <= 0f) run else e.telegraphTimer + when (e.move) {
            MobMove.SHOT -> far / SHOT_SPEED
            MobMove.PIT -> PIT_WAIT
            else -> run
        }
    }

    /** A new attack if this enemy wants one and it is its turn. */
    fun start(t: MobTurn, e: ArenaEnemy, pack: List<ArenaEnemy>): ArenaEnemy? {
        val p = t.player
        val m = e.mind
        val dist = t.distance(e)
        if (e.type == ArenaEnemyType.MENDER) return mend(e, pack, dist)
        // The bell needs no turn: it hurts nobody by itself
        if (e.type == ArenaEnemyType.BELL_RINGER && m.moveCd <= 0f && dist in 0.24f..1.3f) return begin(e, MobMove.TOLL, atan2(p.y - e.y, p.x - e.x), 0f).copy(mind = m.copy(moveCd = FoundryRules.BELL_EVERY + t.dice.nextFloat() * 2f))
        val limit = MobRules.maxAttackers(t.level) + if (e.rank == MobRank.ELITE) 1 else 0
        if (e.attackCd > 0f || t.attackGap > 0f || t.attackers >= limit || dist > 1.35f) return null
        // The hero is worth a moment after a blow
        if (p.hurtFlash > 0f) return null
        val a = atan2(p.y - e.y, p.x - e.x)

        if (MobPower.ASH_STEP in e.powers && m.powerCd <= 0f && dist < 1f) {
            val bx = p.x - p.facingX * 0.17f
            val by = p.y - p.facingY * 0.17f
            val (x, y) = t.walk(p.x, p.y, bx, by, MobFeet.body(e))
            if (hypot(x - bx, y - by) < 0.02f && t.sees(p.x, p.y, bx, by)) {
                return begin(e, MobMove.ASH_STEP, a, MobMove.ASH_STEP.reach * e.size.coerceAtMost(1.2f), x, y).copy(mind = m.copy(powerCd = 6.5f))
            }
        }
        return when (e.type) {
            ArenaEnemyType.IMP -> when {
                !MobMinds.rushes(t, e, pack) && e.rank != MobRank.ELITE -> null
                dist < 0.17f * e.size -> begin(e, MobMove.CLAW, a, MobMove.CLAW.reach * e.size)
                dist < 0.50f -> lane(t, e, MobMove.LEAP, a, dist)
                else -> null
            }
            ArenaEnemyType.BRUTE -> when {
                dist < 0.27f * e.size -> begin(e, MobMove.SMASH, a, MobMove.SMASH.reach * e.size)
                dist in 0.42f..1.15f && m.moveCd <= 0f && (t.track.still > 0.35f || t.track.straight > 0.5f) -> {
                    // Aims at where a running hero will be
                    val ax = p.x + t.track.vx * 0.45f - e.x
                    val ay = p.y + t.track.vy * 0.45f - e.y
                    lane(t, e, MobMove.CHARGE, atan2(ay, ax), dist)?.copy(mind = m.copy(moveCd = 5f))
                }
                else -> null
            }
            ArenaEnemyType.WARLOCK -> when {
                dist > 1.25f || !t.sees(e.x, e.y, p.x, p.y) -> null
                t.dice.nextFloat() < 0.6f || dist > 0.95f || t.hazards.count { it.kind == HazardKind.PIT } > 1 -> begin(e, MobMove.SHOT, a, shotLength(t, e, a))
                else -> begin(e, MobMove.PIT, a, MobMove.PIT.reach * e.size, p.x, p.y)
            }
            ArenaEnemyType.TUGMUSSEL -> when {
                dist < 0.20f * e.size -> begin(e, MobMove.CLAW, a, MobMove.CLAW.reach * e.size)
                dist > 1f || dist < 0.32f || m.moveCd > 0f || p.pull != null || !t.sees(e.x, e.y, p.x, p.y) -> null
                else -> begin(e, MobMove.HOOK, a, shotLength(t, e, a, MobMove.HOOK.reach)).copy(mind = m.copy(moveCd = 3.6f))
            }
            ArenaEnemyType.UNDERWING -> if (!e.under || m.moveCd > 0f || dist > 0.8f) null
                else begin(e, MobMove.BREACH, a, MobMove.BREACH.reach * e.size.coerceAtMost(1.25f), p.x, p.y).copy(mind = m.copy(moveCd = 2.4f))
            ArenaEnemyType.BELL_RINGER -> if (dist < 0.22f * e.size) begin(e, MobMove.BASH, a, MobMove.BASH.reach * e.size) else null
            ArenaEnemyType.SHIELDBEARER -> if (dist < 0.24f * e.size) begin(e, MobMove.BASH, a, MobMove.BASH.reach * e.size) else null
            else -> null
        }
    }

    private fun shotLength(t: MobTurn, e: ArenaEnemy, a: Float, reach: Float = MobMove.SHOT.reach): Float {
        var d = 0.1f
        while (d < reach && t.map?.blocksShot(e.x + cos(a) * d, e.y + sin(a) * d) != true) d += 0.06f
        return d
    }

    /** A lane as long as the floor allows. Nobody jumps when a wall or pillar is in between. */
    fun lane(t: MobTurn, e: ArenaEnemy, move: MobMove, a: Float, dist: Float): ArenaEnemy? {
        val len = t.runway(e.x, e.y, a, move.reach * if (move == MobMove.LEAP) e.size else 1f, MobFeet.body(e) * 0.7f)
        return if (len < minOf(dist * 0.85f, move.reach)) null else begin(e, move, a, len)
    }

    private fun mend(e: ArenaEnemy, pack: List<ArenaEnemy>, dist: Float): ArenaEnemy? {
        if (e.mind.moveCd > 0f || dist < 0.22f) return null
        val hurt = pack.filter { it.id != e.id && it.hp > 0f && it.hp < it.maxHp * 0.85f && hypot(it.x - e.x, it.y - e.y) < MobMove.MEND.reach }
            .minByOrNull { it.hp / it.maxHp } ?: return null
        return begin(e, MobMove.MEND, atan2(hurt.y - e.y, hurt.x - e.x), 0f, hurt.x, hurt.y).copy(mind = e.mind.copy(moveCd = 5f, patient = hurt.id))
    }

    /** One step of a warning. The blow falls when it runs out. */
    fun windUp(t: MobTurn, e0: ArenaEnemy, dt: Float): ArenaEnemy {
        val p = t.player
        // Being hit still shoves it a little, and the drawn shape follows
        var e = MobFeet.step(t, e0.copy(knockVx = e0.knockVx * 0.35f, knockVy = e0.knockVy * 0.35f), e0.x, e0.y, 0f, dt)
            .copy(knockVx = e0.knockVx, knockVy = e0.knockVy)
        if (e.move == MobMove.BREACH) {
            // The dark circle slides after him, stops, and the ray waits right under it
            if (e.telegraphTimer > MobMove.BREACH_LOCKS) e = e.copy(telX = p.x, telY = p.y)
            val k = (dt * 7f).coerceAtMost(1f)
            e = e.copy(x = e.x + (e.telX - e.x) * k, y = e.y + (e.telY - e.y) * k)
        }
        val fixed = e.move == MobMove.BREACH || e.move == MobMove.ASH_STEP || e.move == MobMove.PIT || e.move == MobMove.MEND
        if (!fixed) e = e.copy(telX = e.x, telY = e.y)
        // The aimed shot follows the hero until just before it leaves
        if (e.move == MobMove.SHOT && e.telegraphTimer > 0.3f || e.move == MobMove.HOOK && e.telegraphTimer > 0.42f) {
            val a = atan2(p.y - e.y, p.x - e.x)
            e = e.copy(telA = a, face = a, telLen = shotLength(t, e, a, e.move.reach))
        }
        val left = e.telegraphTimer - dt
        if (e.move == MobMove.RAIN) Warden.volley(t, e, left)
        if (left > 0f) return e.copy(telegraphTimer = left)
        return blow(t, e.copy(telegraphTimer = 0f), dt)
    }

    private fun p0(t: MobTurn) = t.player

    private fun blow(t: MobTurn, e: ArenaEnemy, dt: Float): ArenaEnemy {
        val thief = MobPower.HEAT_THIEF in e.powers
        val move = e.move
        val again = e.copy(restTimer = move.rest, attackCd = (if (e.type == ArenaEnemyType.WARLOCK) 1.9f else 1.15f) + t.dice.nextFloat() * 0.8f)
        if (Hinge.isIt(e) && !move.travels) return Hinge.blow(t, again)
        if (Mother.isIt(e) && !move.travels) return Mother.blow(t, again)
        when (move) {
            MobMove.LEAP, MobMove.CHARGE, MobMove.RUSH -> return travel(t, again.copy(moveTimer = e.telLen / move.speed + 0.02f, restTimer = 0f), dt)
            MobMove.SHOT -> t.projectiles.add(
                ArenaProjectile(t.nextId++, false, e.x, e.y, cos(e.telA) * SHOT_SPEED, sin(e.telA) * SHOT_SPEED, e.damage, 1.8f, 0.042f)
            )
            MobMove.HOOK -> if (p0(t).let { it.invulnTimer <= 0f && it.dashTimer <= 0f } && Shapes.holds(TelShape.LANE, e.x, e.y, e.telA, e.telLen, e.telWide + 0.03f, t.player.x, t.player.y)) {
                t.player = t.player.copy(pull = Pull(e.id, e.x, e.y, Pull.SECONDS))
                t.texts.add(ArenaFloatingText(t.nextId++, t.player.x, t.player.y - 0.16f, "Hooked", isCrit = true))
                t.shake = maxOf(t.shake, 5f)
            }
            MobMove.BREACH -> {
                t.ring(e.telX, e.telY, e.telLen)
                t.sparks(e.telX, e.telY, 8, ParticleColor.FROST)
                t.shake = maxOf(t.shake, 5f)
                if (hypot(p0(t).x - e.telX, p0(t).y - e.telY) <= e.telLen) t.hurt(e.damage * move.power, thief)
                return again.copy(x = e.telX, y = e.telY, mind = e.mind.copy(up = MobMove.BREACH_UP))
            }
            MobMove.PIT -> t.danger(HazardKind.PIT, TelShape.CIRCLE, e.telX, e.telY, e.telLen, PIT_WAIT, e.damage * move.power)
            MobMove.TOLL -> { t.bells += e.x to e.y; t.ring(e.x, e.y, FoundryRules.HEARD); t.shake = maxOf(t.shake, 6f) }
            MobMove.MEND -> {
                val i = t.enemies.indexOfFirst { it.id == e.mind.patient && it.hp > 0f }
                if (i >= 0) {
                    val o = t.enemies[i]
                    val heal = o.maxHp * if (o.rank == MobRank.ELITE) 0.10f else 0.40f
                    t.enemies[i] = o.copy(hp = (o.hp + heal).coerceAtMost(o.maxHp))
                    t.texts.add(ArenaFloatingText(t.nextId++, o.x, o.y - 0.12f, "+${heal.roundToInt()}", isCrit = false, isHeal = true))
                }
            }
            MobMove.ASH_STEP -> {
                t.sparks(e.x, e.y, 8)
                t.ring(e.telX, e.telY, e.telLen)
                if (hypot(t.player.x - e.telX, t.player.y - e.telY) <= e.telLen) t.hurt(e.damage * move.power, thief)
                return again.copy(x = e.telX, y = e.telY)
            }
            MobMove.COMBO, MobMove.SLAM, MobMove.RAIN, MobMove.FLOOR -> return Warden.blow(t, again)
            else -> {
                val hits = if (move.shape == TelShape.CONE) Shapes.holds(TelShape.CONE, e.x, e.y, e.telA, e.telLen, e.telWide, t.player.x, t.player.y)
                else t.distance(e) <= e.telegraphRadius
                if (hits) t.hurt(e.damage * move.power, thief)
                if (move == MobMove.SMASH) { t.sparks(e.x + cos(e.telA) * 0.2f, e.y + sin(e.telA) * 0.2f, 6); t.shake = maxOf(t.shake, 5f) }
            }
        }
        return again
    }

    /** Leaping or charging along the lane. Only what is inside the drawn lane can be hit. */
    fun travel(t: MobTurn, e: ArenaEnemy, dt: Float): ArenaEnemy {
        val v = e.move.speed * dt
        val wantX = e.x + cos(e.telA) * v
        val wantY = e.y + sin(e.telA) * v
        val (x, y) = t.walk(e.x, e.y, wantX, wantY, MobFeet.body(e) * 0.7f)
        val p = t.player
        if (hypot(p.x - x, p.y - y) < 0.09f + MobFeet.body(e) && Shapes.holds(TelShape.LANE, e.telX, e.telY, e.telA, e.telLen, e.telWide, p.x, p.y)) {
            t.hurt(e.damage * e.move.power, MobPower.HEAT_THIEF in e.powers, heavy = e.move.heavy)
        }
        val next = e.copy(x = x, y = y, moveTimer = e.moveTimer - dt)
        // A crust of salt stops a charge like a wall does, and breaks
        if (e.move == MobMove.CHARGE) t.state.crusts.firstOrNull { !it.broken && hypot(it.x - x, it.y - y) < SaltRules.SIZE + MobFeet.body(e) }?.let {
            t.rammed += it.id
            return crash(t, next)
        }
        if (hypot(x - wantX, y - wantY) > v * 0.5f) return crash(t, next)
        if (next.moveTimer > 0f) return next
        // The end of the lane may be the wall itself
        val wall = e.telLen < e.move.reach - 0.02f && e.move != MobMove.LEAP
        return if (wall) crash(t, next) else next.copy(moveTimer = 0f, restTimer = e.move.rest)
    }

    private fun crash(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        if (e.move == MobMove.LEAP) return e.copy(moveTimer = 0f, restTimer = e.move.rest)
        t.shake = maxOf(t.shake, 12f)
        t.sparks(e.x, e.y, 10, ParticleColor.GOLD)
        t.play(CombatSfx.BOSS_SLAM)
        val ahead = 0.12f + MobFeet.body(e)
        val pillar = t.map?.pillars?.any { hypot(it.x - e.x - cos(e.telA) * ahead * 0.6f, it.y - e.y - sin(e.telA) * ahead * 0.6f) < it.r + ahead * 0.75f } ?: false
        if (e.move == MobMove.RUSH && !pillar) return e.copy(moveTimer = 0f, restTimer = e.move.rest)
        val down = if (e.move == MobMove.RUSH) MobMove.PILLAR_STUN else MobMove.WALL_STUN
        t.texts.add(ArenaFloatingText(t.nextId++, e.x, e.y - 0.2f, "STUNNED", true, life = 1.1f, maxLife = 1.1f))
        return e.copy(moveTimer = 0f, restTimer = 0f, staggerTimer = down, move = MobMove.NONE)
    }
}

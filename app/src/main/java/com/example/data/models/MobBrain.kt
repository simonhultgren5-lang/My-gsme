package com.example.data.models

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Runs all enemies for one step. ArenaEngine calls [step] before the hero's shots land and [deaths] before the dead are counted. */
object MobBrain {
    /** Tests put a seeded one here. */
    var dice: Random = Random.Default

    private const val WAKE = 0.85f

    fun step(t: MobTurn, dt: Float) {
        watchHero(t, dt)
        t.attackGap = (t.attackGap - dt).coerceAtLeast(0f)
        t.floorBurnCd = (t.floorBurnCd - dt).coerceAtLeast(0f)
        val list = t.enemies
        t.attackers = list.count { it.hp > 0f && (it.telegraphTimer > 0f || it.moveTimer > 0f) && it.type != ArenaEnemyType.BOSS && it.move != MobMove.MEND }
        val packs = list.filter { it.awake }.groupBy { it.pack }
        val woken = mutableSetOf<Int>()
        for (i in list.indices) {
            val e = list[i]
            if (e.hp <= 0f) continue
            if (e.awake) {
                list[i] = act(t, tick(t, e, dt), packs[e.pack].orEmpty(), dt, i)
                continue
            }
            val dist = t.distance(e)
            // Far away and calm: costs nothing
            if (dist > 3.2f && e.hitFlash <= 0f && e.burnTimer <= 0f && e.mind.homeX == e.x) continue
            if (notices(t, e, dist)) woken += e.pack
            val m = tick(t, e, dt)
            val calm = MobMinds.idle(t, m)
            list[i] = MobFeet.step(t, calm, calm.mind.goalX, calm.mind.goalY, if (calm.mind.track) 0f else calm.speed * calm.mind.pace, dt)
        }
        giveTurn(t, packs)
        if (woken.isNotEmpty()) alarm(t, woken)
        MobFeet.separate(t)
        chains(t)
        cold(t, dt)
        floor(t, dt)
    }

    private fun watchHero(t: MobTurn, dt: Float) {
        val old = t.track
        val vx = (t.player.x - t.state.player.x) / dt
        val vy = (t.player.y - t.state.player.y) / dt
        val v = hypot(vx, vy)
        val ov = hypot(old.vx, old.vy)
        val same = v > 0.2f && ov > 0.2f && (vx * old.vx + vy * old.vy) / (v * ov) > 0.95f
        t.track = HeroTrack(vx, vy, if (v < 0.15f) old.still + dt else 0f, if (same) old.straight + dt else 0f)
    }

    private fun tick(t: MobTurn, e: ArenaEnemy, dt: Float): ArenaEnemy {
        val m = e.mind
        val hot = if (e.type == ArenaEnemyType.IMP) 1f + 0.2f * HeatRules.stage(t.player.heat).ordinal else 1f
        fun down(v: Float) = if (v > dt) v - dt else 0f
        // One copy for each step at most here: these objects are large and there can be sixty of them
        return e.copy(
            hitFlash = down(e.hitFlash), chillTimer = down(e.chillTimer), staggerGuard = down(e.staggerGuard),
            attackCd = (e.attackCd - dt * hot * if (m.rage > 0f) 1.4f else 1f).coerceAtLeast(0f),
            knockVx = e.knockVx * (1f - dt * 10f), knockVy = e.knockVy * (1f - dt * 10f),
            mind = m.copy(
                thinkIn = down(m.thinkIn), alarm = down(m.alarm), flee = if (e.staggerTimer > 0f) m.flee else down(m.flee), fleeCd = down(m.fleeCd), rage = down(m.rage),
                up = if (e.staggerTimer > 0f || e.restTimer > 0f) m.up else down(m.up), moveCd = down(m.moveCd), powerCd = down(m.powerCd), open = down(m.open), trailCd = down(m.trailCd), detour = down(m.detour),
                waited = if (e.attackCd <= 0f && e.staggerTimer <= 0f && e.telegraphTimer <= 0f && e.moveTimer <= 0f) m.waited + dt else 0f
            )
        )
    }

    // --- Taking turns ---

    /**
     * One of those who want to strike may do it. The turn is not something he owns: who is striking is counted anew in each step,
     * so whoever is killed, stunned or scattered can never take a turn with him.
     */
    private fun giveTurn(t: MobTurn, packs: Map<Int, List<ArenaEnemy>>) {
        if (t.wishes.isEmpty()) return
        val p = t.player
        val falling = t.enemies.filter { it.hp > 0f && it.move != MobMove.MEND && it.move != MobMove.TOLL && (it.telegraphTimer > 0f || it.moveTimer > 0f) }.map { MobAttacks.landsIn(it, p.x, p.y) } +
            t.projectiles.filter { !it.fromPlayer }.map { hypot(it.x - p.x, it.y - p.y) / MobAttacks.SHOT_SPEED } +
            t.hazards.filter { it.kind == HazardKind.PIT && !it.armed }.map { it.wait }
        fun free(e: ArenaEnemy): Boolean = MobAttacks.landsIn(e, p.x, p.y).let { at -> falling.none { abs(it - at) < MobRules.LANDING_GAP } }
        for ((i, wish) in t.wishes.sortedByDescending { (_, e) -> e.mind.waited * MobRules.WAIT_WORTH + (1f - t.distance(e)) * 0.4f }) {
            // Killed or thrown by something else in this step
            if (t.enemies[i].id != wish.id || t.enemies[i].hp <= 0f) continue
            if (!free(wish)) {
                // His blow would land on top of another. A heavy one keeps his place in the line and all wait for him, a light one lets the next try
                if (heavy(wish)) return else continue
            }
            t.enemies[i] = guarded(t, wish.copy(mind = wish.mind.copy(waited = 0f)), packs[wish.pack].orEmpty())
            t.attackGap = MobRules.attackGap(t.level)
            t.attackers++
            return
        }
    }

    private fun heavy(e: ArenaEnemy): Boolean = e.rank == MobRank.ELITE || e.type == ArenaEnemyType.BRUTE || e.type == ArenaEnemyType.SHIELDBEARER

    // --- Waking up ---

    private fun notices(t: MobTurn, e: ArenaEnemy, dist: Float): Boolean {
        if (e.hitFlash > 0f || e.staggerTimer > 0f) return true
        val map = t.map ?: return dist < WAKE
        if (dist < 0.4f) return true
        if (map.roomAt(t.player.x, t.player.y) != e.room) return false
        if (!e.mind.ambush) return dist < WAKE
        // An ambush lets the hero walk into the middle first
        val r = map.rooms[e.room].rect
        return hypot(t.player.x - r.cx, t.player.y - r.cy) < 0.4f
    }

    /** The whole pack looks up, one after the other. A leader also calls the packs nearby. */
    private fun alarm(t: MobTurn, woken: Set<Int>) {
        val list = t.enemies
        val leader = list.firstOrNull { it.pack in woken && !it.awake && it.rank == MobRank.ELITE && it.hp > 0f }
        val called = if (leader == null) emptySet() else list.filter {
            !it.awake && it.pack !in woken && it.type != ArenaEnemyType.BOSS && hypot(it.x - leader.x, it.y - leader.y) < 1.5f && it.room == leader.room
        }.map { it.pack }.toSet()
        for (i in list.indices) {
            val e = list[i]
            if (e.awake || (e.pack !in woken && e.pack !in called)) continue
            val wait = 0.28f + (t.distance(e) * 0.3f).coerceAtMost(0.45f) + t.dice.nextFloat() * 0.15f + if (e.pack in called) 0.7f else 0f
            list[i] = e.copy(
                awake = true, mood = MobMood.ALARM, attackCd = 0.4f + t.dice.nextFloat() * 0.8f, face = atan2(t.player.y - e.y, t.player.x - e.x),
                mind = e.mind.copy(alarm = wait, thinkIn = 0f, called = e.pack in called, lost = 0f, powerCd = maxOf(e.mind.powerCd, 1.5f))
            )
        }
        if (leader != null) t.banner = leader.title + ": " + leader.powers.joinToString(", ") { it.called(t.state.actRun?.zone?.act ?: 1) }
    }

    // --- Awake ---

    private fun act(t: MobTurn, e0: ArenaEnemy, pack: List<ArenaEnemy>, dt: Float, place: Int): ArenaEnemy {
        var e = scattered(t, e0)
        val p = t.player
        if (e.staggerTimer > 0f) {
            e = MobFeet.step(t, e, e.x, e.y, 0f, dt)
            return guarded(t, e.copy(staggerTimer = (e.staggerTimer - dt).coerceAtLeast(0f), mood = MobMood.STUNNED, move = MobMove.NONE, moveTimer = 0f, restTimer = 0f, telegraphTimer = 0f), pack)
        }
        if (e.telegraphTimer > 0f) return powers(t, guarded(t, MobAttacks.windUp(t, e, dt), pack), dt)
        if (e.moveTimer > 0f) return MobAttacks.travel(t, e, dt)
        if (e.restTimer > 0f) {
            val left = (e.restTimer - dt).coerceAtLeast(0f)
            return guarded(t, MobFeet.step(t, e, e.x, e.y, 0f, dt).copy(restTimer = left, move = if (left > 0f) e.move else MobMove.NONE), pack)
        }
        if (e.mind.alarm > 0f) return e.copy(mood = MobMood.ALARM)
        if (e.move != MobMove.NONE) e = e.copy(move = MobMove.NONE)

        if (e.mind.thinkIn <= 0f) e = MobMinds.think(t, e, pack)
        if (!e.awake) return e
        val boss = e.type == ArenaEnemyType.BOSS
        if (e.mind.flee <= 0f) {
            val attack = if (!boss) MobAttacks.start(t, e, pack) else if (e.mood != MobMood.IDLE) (if (Hinge.isIt(e)) Hinge.start(t, e) else if (Mother.isIt(e)) Mother.start(t, e) else Warden.start(t, e)) else null
            if (attack != null) {
                if (attack.move == MobMove.WALLS) Hinge.flood(t, attack)
                if (attack.move == MobMove.RINGS) Mother.ringing(t, attack)
                if (boss || attack.move == MobMove.MEND || attack.move == MobMove.TOLL) return guarded(t, attack, pack)
                // Not yet: first everybody says what he wants, then one of them gets the turn
                t.wishes += place to attack
            }
        }
        e = MobFeet.follow(t, e, e.speed * e.mind.pace * haste(t, e), dt)
        // Shooting the Warden from outside his room does not work
        if (boss && e.mood == MobMood.IDLE && t.distance(e) > 0.9f) e = e.copy(hp = (e.hp + e.maxHp * 0.04f * dt).coerceAtMost(e.maxHp))
        val want = atan2(p.y - e.y, p.x - e.x)
        e = e.copy(
            face = if (e.type == ArenaEnemyType.SHIELDBEARER) e.face + Shapes.turn(want - e.face).coerceIn(-MobMove.SHIELD_TURN * dt, MobMove.SHIELD_TURN * dt) else want
        )
        return powers(t, guarded(t, e, pack), dt)
    }

    /** Imps are blown apart by a white quench: for a moment they only want to get away. */
    private fun scattered(t: MobTurn, e: ArenaEnemy): ArenaEnemy {
        val p = t.player
        val now = p.lastQuench == HeatStage.WHITE && p.quenchCd > HeatRules.QUENCH_COOLDOWN - 0.06f
        if (!now || e.type != ArenaEnemyType.IMP || e.rank == MobRank.ELITE || e.mind.flee > 0.5f || t.distance(e) > 1.1f) return e
        return e.copy(telegraphTimer = 0f, mind = e.mind.copy(flee = 0.9f, thinkIn = 0f))
    }

    private fun haste(t: MobTurn, e: ArenaEnemy): Float {
        val stage = HeatRules.stage(t.player.heat)
        var k = if (e.chillTimer > 0f) LootBalanceConfig.FROST_CHILL_SLOW_MULT else 1f
        if (e.type == ArenaEnemyType.IMP && stage >= HeatStage.ORANGE) k *= HeatRules.IMP_RUSH
        if (e.mind.rage > 0f) k *= 1.3f
        if (MobPower.BLOOD_RUSH in e.powers) k *= 1f + 0.6f * (1f - e.hp / e.maxHp)
        if (feeds(t, e)) k *= 1.2f
        return k
    }

    private fun feeds(t: MobTurn, e: ArenaEnemy): Boolean =
        MobPower.WHITE_HUNGER in e.powers && e.mind.open <= 0f && HeatRules.stage(t.player.heat) == HeatStage.WHITE && t.distance(e) < MobRules.HUNGER_REACH

    /** How much of the next hit gets through. */
    private fun guarded(t: MobTurn, e: ArenaEnemy, pack: List<ArenaEnemy>): ArenaEnemy {
        var k = 1f
        if (e.type == ArenaEnemyType.SHIELDBEARER && e.telegraphTimer <= 0f && e.restTimer <= 0f && e.staggerTimer <= 0f && e.mind.flee <= 0f) {
            if (abs(Shapes.turn(atan2(t.player.y - e.y, t.player.x - e.x) - e.face)) < MobMove.SHIELD_HALF) k *= MobMove.SHIELD_TAKES
        }
        if (e.rank != MobRank.ELITE && pack.any { it.rank == MobRank.ELITE && it.hp > 0f && MobPower.OATH in it.powers }) k *= MobRules.WARD_TAKES
        if (e.mind.open > 0f) k *= MobRules.OPEN_TAKES
        if (e.type == ArenaEnemyType.UNDERWING && !e.under) k *= MobMove.BELLY
        if (e.move == MobMove.SLAM && e.restTimer > 0f) k *= 1.25f
        if (Hinge.isIt(e)) k *= Hinge.takes(e)
        if (Mother.isIt(e)) k *= Mother.takes(e)
        return if (k == e.takes) e else e.copy(takes = k)
    }

    /** Powers that work all the time. */
    private fun powers(t: MobTurn, e: ArenaEnemy, dt: Float): ArenaEnemy {
        if (e.powers.isEmpty() && e.rank != MobRank.ELITE) return e
        var m = e.mind
        var hp = e.hp
        val life = e.hp / e.maxHp
        if (MobPower.CINDER_STEPS in e.powers && m.trailCd <= 0f && hypot(e.x - m.homeX, e.y - m.homeY) > 0.05f) {
            t.danger(HazardKind.CINDERS, TelShape.CIRCLE, e.x, e.y, 0.09f, 0.45f, e.damage * 0.35f, life = 2.6f)
            m = m.copy(trailCd = 0.38f)
        }
        if (MobPower.CINDER_CALL in e.powers && ((m.calls == 0 && life < 0.66f) || (m.calls == 1 && life < 0.33f))) {
            repeat(3) { i ->
                val a = e.face + PI.toFloat() + (i - 1) * 0.9f
                minion(t, e, ArenaEnemyType.IMP, a, 0.2f, LootHp.weakImp(t.level), 1f)
            }
            t.sparks(e.x, e.y, 10, ParticleColor.EMBER)
            m = m.copy(calls = m.calls + 1)
        }
        if (feeds(t, e)) hp = (hp + e.maxHp * 0.03f * dt).coerceAtMost(e.maxHp)
        if (e.rank == MobRank.ELITE && !m.shaken && life < 0.4f) {
            m = m.copy(shaken = true)
            react(t, e, rage = true)
        }
        return if (m === e.mind && hp == e.hp) e else e.copy(hp = hp, mind = m)
    }

    private object LootHp {
        fun weakImp(level: Int): Float = MobRules.make(0L, ArenaEnemyType.IMP, 0f, 0f, level, weak = true).maxHp
    }

    /** Someone who joins in the middle of the fight. Gives no loot. */
    internal fun minion(t: MobTurn, from: ArenaEnemy, type: ArenaEnemyType, a: Float, r: Float, hp: Float, size: Float) {
        val (x, y) = t.walk(from.x, from.y, from.x + cos(a) * r, from.y + sin(a) * r, 0.05f)
        val made = MobRules.make(t.nextId++, type, x, y, t.level, weak = type == ArenaEnemyType.IMP && size == 1f)
        t.enemies.add(
            made.copy(
                // As hard as the zone made its caller, or called enemies would only tickle
                damage = made.damage * from.damage / MobRules.make(0L, from.type, 0f, 0f, t.level, from.rank).damage,
                hp = hp, maxHp = hp, size = made.size * size, room = from.room, pack = from.pack, lootWeight = 0f, shell = false,
                attackCd = 0.8f, face = from.face, mood = MobMood.ALARM, mind = made.mind.copy(alarm = 0.4f)
            )
        )
    }

    /** What the guards do when their leader is badly hurt or falls: the brave get angry, the small ones run. */
    private fun react(t: MobTurn, leader: ArenaEnemy, rage: Boolean) {
        for (i in t.enemies.indices) {
            val o = t.enemies[i]
            if (o.pack != leader.pack || o.id == leader.id || !o.awake || o.hp <= 0f || o.pack < 0) continue
            val brave = rage || o.type == ArenaEnemyType.BRUTE || o.type == ArenaEnemyType.SHIELDBEARER
            t.enemies[i] = if (brave) o.copy(mood = MobMood.RAGE, mind = o.mind.copy(rage = if (rage) 3.5f else 5f, thinkIn = 0f))
            else o.copy(telegraphTimer = 0f, move = MobMove.NONE, mood = MobMood.FLEE, mind = o.mind.copy(flee = 1.8f, thinkIn = 0f))
        }
    }

    // --- After everyone has moved ---

    private fun chains(t: MobTurn) {
        val p = t.player
        for (i in t.enemies.indices) {
            val e = t.enemies[i]
            if (!e.awake || e.hp <= 0f) continue
            if (e.move == MobMove.MEND && e.telegraphTimer > 0f) {
                t.enemies.firstOrNull { it.id == e.mind.patient }?.let { t.links.add(MobLink(e.x, e.y, it.x, it.y, "MEND", false)) }
            }
            if (MobPower.CHAIN_GANG !in e.powers || e.mind.alarm > 0f) continue
            val armed = e.mind.powerCd <= 0f && e.staggerTimer <= 0f
            var bitten = false
            var n = 0
            for (o in t.enemies) {
                if (n >= 3 || o.pack != e.pack || o.id == e.id || !o.awake || o.hp <= 0f || o.lootWeight == 0f || hypot(o.x - e.x, o.y - e.y) > 0.8f) continue
                n++
                t.links.add(MobLink(e.x, e.y, o.x, o.y, "CHAIN", armed))
                if (armed && !bitten && Shapes.toLine(p.x, p.y, e.x, e.y, o.x, o.y) < 0.045f) bitten = t.hurt(e.damage * 0.5f)
            }
            // After a bite the chains go dark for a while
            if (bitten) t.enemies[i] = e.copy(mind = e.mind.copy(powerCd = 1.8f))
        }
    }

    private fun cold(t: MobTurn, dt: Float) {
        if (t.player.heat <= 0f) return
        if (t.enemies.any { it.awake && it.hp > 0f && MobPower.COLD_IRON in it.powers && t.distance(it) < MobRules.COLD_REACH }) {
            t.player = t.player.copy(heat = (t.player.heat - MobRules.COLD_PER_SECOND * dt).coerceAtLeast(0f))
        }
    }

    private fun floor(t: MobTurn, dt: Float) {
        if (t.hazards.isEmpty()) return
        val now = t.hazards.toList()
        t.hazards.clear()
        for (h in now) {
            if (h.wait > 0f) {
                val left = h.wait - dt
                if (left > 0f) { t.hazards.add(h.copy(wait = left)); continue }
                if (h.life <= 0f) {
                    if (h.holds(t.player.x, t.player.y)) t.hurt(h.damage)
                    t.ring(h.x, h.y, h.r)
                    t.sparks(h.x, h.y, 5)
                    t.shake = maxOf(t.shake, 4f)
                    continue
                }
                t.hazards.add(h.copy(wait = 0f))
                continue
            }
            val left = h.life - dt
            if (left <= 0f) continue
            t.hazards.add(h.copy(life = left))
            val p = t.player
            if (t.floorBurnCd <= 0f && p.invulnTimer <= 0f && h.holds(p.x, p.y)) {
                val before = p.invulnTimer
                t.hurt(h.damage)
                // Fire ticks. It does not protect the hero from the next blow.
                t.player = t.player.copy(invulnTimer = before)
                t.floorBurnCd = 0.5f
            }
        }
    }

    /** Last words. Runs just before the dead are counted; whoever is added here joins the fight. */
    fun deaths(t: MobTurn, dead: Set<Long>) {
        for (i in t.enemies.indices) {
            val e = t.enemies[i]
            if (e.hp > 0f && e.id !in dead) continue
            if (e.rank == MobRank.ELITE) react(t, e, rage = false)
            if (e.powers.isEmpty()) continue
            if (MobPower.LAST_EMBER in e.powers && (e.rank == MobRank.ELITE || t.hazards.count { it.kind == HazardKind.LAST_EMBER } < 5)) {
                val big = e.rank == MobRank.ELITE
                t.danger(HazardKind.LAST_EMBER, TelShape.CIRCLE, e.x, e.y, if (big) 0.32f else 0.17f, if (big) 1.3f else 1.0f, e.damage * if (big) 1.4f else 0.9f)
            }
            if (MobPower.TWICE_CAST in e.powers) for (side in listOf(-1f, 1f)) {
                minion(t, e, e.type, e.face + side * PI.toFloat() / 2f, 0.12f, e.maxHp * 0.3f, 1.05f)
            }
        }
    }
}

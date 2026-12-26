package com.example.data.models

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** A channel in the floor with a crucible at its head. [t] runs through the whole round: rest, warning, pour, hot. */
data class BronzePour(val id: Int, val x: Float, val y: Float, val a: Float, val len: Float, val room: Int, val t: Float = 0f, /** Until the bronze burns him again. */ val bites: Float = 0f) {
    val warns: Boolean get() = t >= FoundryRules.REST && t < FoundryRules.REST + FoundryRules.WARN
    val pours: Boolean get() = t >= FoundryRules.REST + FoundryRules.WARN && t < FoundryRules.HOT_FROM
    val hot: Boolean get() = t >= FoundryRules.HOT_FROM
    /** 1 when it has just been poured, 0 when it has gone hard. */
    val glow: Float get() = if (hot) (1f - (t - FoundryRules.HOT_FROM) / FoundryRules.HOT).coerceIn(0f, 1f) else 0f
}

/**
 * The Bell Foundry: bronze runs through the channels in the floor while he fights. In it everybody burns, his enemies too.
 * Beside it the blade grows warm by itself, and a quench that reaches it bursts the whole channel at once.
 * A Bell Ringer calls the next pour. Any blow that stops his arm stops the bell.
 */
object FoundryRules {
    const val REST = 6.5f
    const val WARN = 1.1f
    const val POUR = 0.5f
    const val HOT = 4f
    const val HOT_FROM = REST + WARN + POUR
    const val ROUND = HOT_FROM + HOT
    const val HALF = 0.13f

    /** Of his life: when it is poured over him, and each time he stands in it after that. */
    const val POURED = 0.10f
    const val STANDS = 0.05f
    const val BITE_EVERY = 0.6f
    /** Of an enemy's life in each second. It burns on for a moment afterwards. Leaders and bosses feel little of it. */
    const val MELTS = 0.11f
    const val MELTS_LEADER = 0.012f
    const val BURNS_ON = 1f

    /** Beside the bronze the blade grows warm, but the last step up to white is his own work. */
    const val NEAR = 0.24f
    const val WARMS = 14f
    const val WARMS_TO = 80f

    /** The burst: how far from the channel it reaches, and how hard it is against the quench that set it off. */
    const val BURST = 0.30f
    const val BURST_SHARE = 0.75f

    /** The bell: how far it is heard, and how long those who hear it are wild. */
    const val HEARD = 1.0f
    const val WILD = 2.5f
    const val BELL_EVERY = 6f

    fun make(zone: ActOneZone, map: ActMap, taken: List<Pair<Float, Float>>, dice: Random = Random): List<BronzePour> {
        val belfry = zone == ActOneZone.BLACK_BELFRY
        if (zone != ActOneZone.BELL_FOUNDRY && !belfry) return emptyList()
        val made = mutableListOf<BronzePour>()
        for ((n, room) in map.fightRooms.withIndex()) {
            val r = map.rooms[room].rect
            val last = map.rooms[room].kind == RoomKind.FINAL
            // The first room is quiet, the second shows one channel
            // In the Belfry every other room has cranes instead, and she has both
            val many = if (n == 0) 0 else if (belfry) (if (last) 2 else if (ChainRules.cranes(zone, map, n)) 0 else 1) else if (last) 3 else if (n < 3) 1 else 1 + dice.nextInt(2)
            repeat(many) { i ->
                val alongX = (n + i) % 2 == 0
                for (attempt in 0 until 40) {
                    val x = if (alongX) r.x0 else r.x0 + 0.26f + dice.nextFloat() * (r.x1 - r.x0 - 0.52f)
                    val y = if (alongX) r.y0 + 0.26f + dice.nextFloat() * (r.y1 - r.y0 - 0.52f) else r.y0
                    val a = if (alongX) 0f else PI.toFloat() / 2f
                    val pour = BronzePour(made.size + 1, x, y, a, if (alongX) r.x1 - r.x0 else r.y1 - r.y0, room, t = i * ROUND / many)
                    if (map.halls.any { it.contains(x, y, 0.16f) }) continue
                    if (map.pillars.any { inside(pour, it.x, it.y, it.r + 0.02f) } || taken.any { inside(pour, it.first, it.second, SaltRules.SIZE) }) continue
                    if (made.any { it.room == room && it.a == a && abs(if (alongX) it.y - y else it.x - x) < 0.5f }) continue
                    made += pour
                    break
                }
            }
        }
        return made
    }

    fun inside(m: BronzePour, x: Float, y: Float, wide: Float = 0f): Boolean {
        val dx = x - m.x
        val dy = y - m.y
        return dx * cos(m.a) + dy * sin(m.a) in -0.02f..m.len && abs(-dx * sin(m.a) + dy * cos(m.a)) < HALF + wide
    }

    fun step(s: ArenaState, dt: Float): ArenaState {
        if (s.pours.isEmpty()) return s
        val here = s.map?.roomAt(s.player.x, s.player.y) ?: -1
        val fight = here >= 0 && s.enemies.any { it.awake && it.hp > 0f && it.room == here }
        if (s.pours.none { it.t > REST } && !fight) return s
        var p = s.player
        var id = s.nextId
        val texts = s.floatingTexts.toMutableList()
        val pours = s.pours.map { m ->
            // It only begins while there is a fight, but what has begun runs its course
            if (m.t < REST && (m.room != here || !fight)) return@map m
            val t = m.t + dt
            if (t >= ROUND) return@map m.copy(t = 0f, bites = 0f)
            var next = m.copy(t = t, bites = (m.bites - dt).coerceAtLeast(0f))
            if (!next.pours && !next.hot) return@map next
            if (next.bites <= 0f && p.hp > 0f && p.dashTimer <= 0f && p.invulnTimer <= 0f && inside(m, p.x, p.y)) {
                val harm = (p.maxHp * if (next.pours) POURED else STANDS).roundToInt().toFloat()
                p = p.copy(hp = (p.hp - harm).coerceAtLeast(1f), hurtFlash = 0.3f)
                texts.add(ArenaFloatingText(id++, p.x, p.y - 0.14f, "-${harm.toInt()}", isCrit = true, style = 1))
                next = next.copy(bites = BITE_EVERY)
            }
            next
        }
        val melt = pours.filter { it.pours || it.hot }
        if (melt.isEmpty()) return s.copy(pours = pours, player = p)
        if (p.storm == null && p.heat < WARMS_TO && melt.any { inside(it, p.x, p.y, NEAR) }) p = p.copy(heat = (p.heat + WARMS * dt).coerceAtMost(WARMS_TO), heatIdle = 0f)
        val enemies = s.enemies.map { e ->
            if (e.hp <= 0f || !e.awake || melt.none { inside(it, e.x, e.y, e.type.radius * 0.4f) }) return@map e
            val leader = e.rank == MobRank.ELITE || e.rank == MobRank.BOSS
            val burn = e.maxHp * if (leader) MELTS_LEADER else MELTS
            e.copy(burnTimer = maxOf(e.burnTimer, BURNS_ON), burnPerSecond = maxOf(if (e.burnTimer > 0f) e.burnPerSecond else 0f, burn), burnTickCd = if (e.burnTimer > 0f) e.burnTickCd else GemRules.BURN_TICK)
        }
        return s.copy(pours = pours, player = p, enemies = enemies, floatingTexts = texts, nextId = id)
    }

    /** The bell has rung. The channel nearest to the hero begins at once, and those who heard it go wild. */
    fun tolled(s: ArenaState, bells: List<Pair<Float, Float>>): ArenaState {
        if (bells.isEmpty()) return s
        val room = s.map?.roomAt(s.player.x, s.player.y) ?: -1
        val next = s.pours.filter { it.room == room && it.t < REST }.minByOrNull { val dx = s.player.x - it.x; val dy = s.player.y - it.y; abs(-dx * sin(it.a) + dy * cos(it.a)) }
        return s.copy(
            pours = if (next == null) s.pours else s.pours.map { if (it.id == next.id) it.copy(t = REST) else it },
            enemies = s.enemies.map { e -> if (e.awake && e.hp > 0f && e.type != ArenaEnemyType.BELL_RINGER && e.type != ArenaEnemyType.BOSS && bells.any { hypot(it.first - e.x, it.second - e.y) <= HEARD }) e.copy(mind = e.mind.copy(rage = maxOf(e.mind.rage, WILD))) else e }
        )
    }

    /** The hot channels that a quench here would burst. */
    fun ripe(s: ArenaState, x: Float, y: Float, radius: Float): List<BronzePour> = s.pours.filter { it.hot && inside(it, x, y, radius - HALF) }
    fun hardened(s: ArenaState, burst: List<BronzePour>): ArenaState = if (burst.isEmpty()) s else s.copy(pours = s.pours.map { m -> if (burst.any { it.id == m.id }) m.copy(t = 0f, bites = 0f) else m })
}

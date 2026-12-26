package com.example.data.models

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** A casting mould that a crane lets go of. [t] is how long ago its shadow showed. */
data class FallingMould(val id: Long, val x: Float, val y: Float, val room: Int, val t: Float = 0f) {
    val landed: Boolean get() = t >= ChainRules.WARN
}

/**
 * The Chain Walk: walkways that hang in chains over the melt, with cranes above them. In a fight they drop moulds where he stands.
 * The mould does not care who is under it, so he can bring his enemies there and step aside. Afterwards it stands on the floor with
 * the casting still hot inside: a blow bursts it over everybody near, and warms the blade that did it. A bell calls three at once.
 */
object ChainRules {
    const val WARN = 1.2f
    /** How long it stands before the casting is cold and it is gone. */
    const val STANDS = 5f
    const val R = 0.24f
    const val EVERY = 4.4f
    const val EVERY_LAST = 3.4f
    const val FIRST = 2.2f

    /** Of a life: his, that of an enemy under it, and that of a leader or a boss. */
    const val HITS_HIM = 0.14f
    const val CRUSHES = 0.40f
    const val CRUSHES_LEADER = 0.05f
    const val STUNS = 0.8f

    /** The burst of a mould that stands: of an enemy's life for each step of force in the blow. Leaders feel a tenth. */
    const val BURST = 0.42f
    const val BURST_EACH = 0.08f
    const val LEADER_FEELS = 0.1f
    const val WARMS = 8f

    fun here(s: ArenaState): Boolean = s.actRun?.zone.let { it == ActOneZone.CHAIN_WALK || it == ActOneZone.BLACK_BELFRY }

    /** Are there cranes over fight room [n]? The first room is always quiet. */
    fun cranes(zone: ActOneZone?, map: ActMap, n: Int): Boolean =
        n > 0 && (zone == ActOneZone.CHAIN_WALK || zone == ActOneZone.BLACK_BELFRY && (n % 2 == 0 || n == map.fightRooms.size - 1))

    private fun drop(s: ArenaState, room: Int, spots: List<Pair<Float, Float>>): ArenaState {
        val r = s.map?.rooms?.getOrNull(room)?.rect ?: return s
        var id = s.nextId
        return s.copy(moulds = s.moulds + spots.map { (x, y) -> FallingMould(id++, x.coerceIn(r.x0 + 0.05f, r.x1 - 0.05f), y.coerceIn(r.y0 + 0.05f, r.y1 - 0.05f), room) }, nextId = id)
    }

    fun step(s0: ArenaState, dt: Float): ArenaState {
        if (!here(s0)) return s0
        var s = s0
        val map = s.map ?: return s
        val room = map.roomAt(s.player.x, s.player.y)
        val n = map.fightRooms.indexOf(room)
        val mother = s.enemies.firstOrNull { Mother.isIt(it) && it.room == room }
        // Over the Bellmother they only wake when she calls them
        if (cranes(s.actRun?.zone, map, n) && (mother == null || mother.mind.phase > 0) && s.enemies.any { it.awake && it.hp > 0f && it.room == room }) {
            s = s.copy(mouldIn = s.mouldIn - dt)
            if (s.mouldIn <= 0f) s = drop(s, room, listOf(s.player.x to s.player.y)).copy(mouldIn = if (map.rooms[room].kind == RoomKind.FINAL) EVERY_LAST else EVERY)
        } else if (s.mouldIn < FIRST) s = s.copy(mouldIn = FIRST)
        if (s.moulds.isEmpty()) return s
        var p = s.player
        var foes = s.enemies
        var id = s.nextId
        var shake = s.shakeMagnitude
        val texts = s.floatingTexts.toMutableList()
        val moulds = s.moulds.map { it.copy(t = it.t + dt) }
        for (m in moulds) {
            if (!m.landed || m.t - dt >= WARN) continue
            shake = maxOf(shake, 8f)
            if (p.hp > 0f && p.dashTimer <= 0f && p.invulnTimer <= 0f && hypot(p.x - m.x, p.y - m.y) <= R) {
                val harm = (p.maxHp * HITS_HIM).roundToInt().toFloat()
                p = p.copy(hp = (p.hp - harm).coerceAtLeast(1f), hurtFlash = 0.3f)
                texts.add(ArenaFloatingText(id++, p.x, p.y - 0.14f, "-${harm.toInt()}", isCrit = true, style = 1))
            }
            foes = foes.map { e ->
                if (e.hp <= 0f || !e.awake || hypot(e.x - m.x, e.y - m.y) > R + e.type.radius * 0.4f) return@map e
                val mum = Mother.isIt(e)
                val harm = e.maxHp * if (mum) Mother.MOULD else if (leads(e)) CRUSHES_LEADER else CRUSHES
                texts.add(ArenaFloatingText(id++, e.x, e.y - 0.16f, "${harm.roundToInt()}", isCrit = true, style = 5))
                if (mum) Mother.cracked(e.copy(hp = e.hp - harm, hitFlash = 0.2f)) else e.copy(hp = e.hp - harm, hitFlash = 0.2f).let { if (MobRules.standsFirm(it)) it else it.copy(staggerTimer = maxOf(it.staggerTimer, STUNS), telegraphTimer = 0f) }
            }
        }
        return s.copy(moulds = moulds.filter { it.t < WARN + STANDS }, player = p, enemies = foes, floatingTexts = texts, nextId = id, shakeMagnitude = shake)
    }

    private fun leads(e: ArenaEnemy) = e.rank == MobRank.ELITE || e.rank == MobRank.BOSS || e.type == ArenaEnemyType.BOSS

    /** A blow of [force] reached the places where [hit] is true. What stands there bursts. */
    fun struck(s: ArenaState, force: Int, hit: (Float, Float) -> Boolean): ArenaState {
        val burst = s.moulds.filter { it.landed && hit(it.x, it.y) }
        if (burst.isEmpty()) return s
        val ids = burst.map { it.id }.toSet()
        var id = s.nextId
        val texts = s.floatingTexts.toMutableList()
        val foes = s.enemies.map { e ->
            // Two moulds side by side hit once: the best answer is to fetch the next pack, not to heap them up
            if (e.hp <= 0f || !e.awake || burst.none { hypot(e.x - it.x, e.y - it.y) <= BURST + e.type.radius }) return@map e
            val harm = e.maxHp * BURST_EACH * force.coerceIn(1, 4) * if (leads(e)) LEADER_FEELS else 1f
            texts.add(ArenaFloatingText(id++, e.x, e.y - 0.16f, "${harm.roundToInt()}", isCrit = false, style = 5))
            e.copy(hp = e.hp - harm, hitFlash = 0.2f)
        }
        val p = s.player
        val warm = if (p.storm == null && p.heat < FoundryRules.WARMS_TO) p.copy(heat = (p.heat + WARMS * burst.size).coerceAtMost(FoundryRules.WARMS_TO), heatIdle = 0f) else p
        return s.copy(moulds = s.moulds.filter { it.id !in ids }, enemies = foes, player = warm, floatingTexts = texts, nextId = id, shakeMagnitude = maxOf(s.shakeMagnitude, 7f))
    }

    /** The bell: one falls on him and one on each side, so standing still is wrong and so is one short step. */
    fun tolled(s: ArenaState, bells: List<Pair<Float, Float>>): ArenaState {
        if (bells.isEmpty() || !here(s)) return s
        val p = s.player
        val room = s.map?.roomAt(p.x, p.y) ?: return s
        if (room < 0 || !cranes(s.actRun?.zone, s.map, s.map.fightRooms.indexOf(room))) return s
        // Her own bell shakes one loose: the rings are enough to think about
        if (s.enemies.any { Mother.isIt(it) && it.room == room }) return drop(s, room, listOf(p.x to p.y))
        val (bx, by) = bells.first()
        val a = kotlin.math.atan2(by - p.y, bx - p.x) + 1.5708f
        return drop(s, room, listOf(0f, 0.5f, -0.5f).map { p.x + cos(a) * it to p.y + sin(a) * it })
    }
}

package com.example.data.models

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** An iron wheel on a stone. Blows turn it. A whole turn opens the drain under the room. */
data class SluiceWheel(val id: Int, val x: Float, val y: Float, val room: Int, val turned: Int = 0, /** Seconds that the drain still stands open. */ val open: Float = 0f)

/** A stone mouth in the wall. It gurgles, shows its lane, and then throws water along it. [t] runs through the whole round. */
data class WaterMouth(val id: Int, val x: Float, val y: Float, val a: Float, val room: Int, val t: Float = 0f, val struck: Set<Long> = emptySet(), val heroStruck: Boolean = false) {
    val warns: Boolean get() = t in FloodRules.REST..(FloodRules.REST + FloodRules.WARN)
    val runs: Boolean get() = t > FloodRules.REST + FloodRules.WARN
}

/**
 * The Empty Sluice: the water rises where he fights. Deep water is heavy to walk in and cools a blade that rests,
 * but a quench in it goes up in steam and reaches further. Whoever wants dry ground turns the wheel, and the drain drags the light ones to it.
 */
object FloodRules {
    /** From dry to deep while he fights in the room. */
    const val RISE_SECONDS = 20f
    const val SINK_SECONDS = 1.6f
    const val OPEN_SECONDS = 12f
    const val TURNS = 4
    const val WHEEL = 0.10f
    /** From here on the water is felt. */
    const val DEEP = 0.55f
    const val SLOW = 0.78f
    const val COOLS = 5f
    /** A quench in deep water reaches this much further. */
    const val STEAM = 1.25f
    const val DRAGS = 0.7f
    const val DRAG_PUSH = 1.5f
    const val DRAG_STUN = 0.7f
    // The mouths
    const val REST = 4.2f
    const val WARN = 0.95f
    const val RUNS = 0.7f
    const val ROUND = REST + WARN + RUNS
    const val LANE = 0.95f
    const val HALF = 0.10f
    const val HURTS = 0.07f
    const val STEALS = 20f
    const val PUSH = 2.2f

    fun make(zone: ActOneZone, map: ActMap, taken: List<Pair<Float, Float>>, dice: Random = Random): Pair<List<SluiceWheel>, List<WaterMouth>> {
        if (zone != ActOneZone.EMPTY_SLUICE) return emptyList<SluiceWheel>() to emptyList()
        val wheels = mutableListOf<SluiceWheel>()
        val mouths = mutableListOf<WaterMouth>()
        for ((n, room) in map.fightRooms.withIndex()) {
            val last = map.rooms[room].kind == RoomKind.FINAL
            val whole = map.rooms[room].rect
            // Beside the straight ways between the doors, never on them
            (0 until 6).firstNotNullOfOrNull { SaltRules.inner(map, room, dice) { x, y -> abs(x - whole.cx) > 0.3f && abs(y - whole.cy) > 0.3f && taken.none { hypot(it.first - x, it.second - y) < 0.34f } } }?.let { (x, y) -> wheels += SluiceWheel(wheels.size + 1, x, y, room) }
            // The first room only has the water, the second shows a mouth
            if (n == 0 || n % 2 == 0 && !last) continue
            val r = map.rooms[room].rect
            repeat(if (last) 2 else 1) { i ->
                val alongX = (n + i) % 2 == 0
                for (attempt in 0 until 20) {
                    val x = if (alongX) r.x0 + 0.24f + dice.nextFloat() * (r.x1 - r.x0 - 0.48f) else r.x0
                    val y = if (alongX) r.y0 else r.y0 + 0.24f + dice.nextFloat() * (r.y1 - r.y0 - 0.48f)
                    if (map.halls.any { it.contains(x, y, 0.16f) } || wheels.any { it.room == room && (if (alongX) abs(it.x - x) else abs(it.y - y)) < 0.2f }) continue
                    mouths += WaterMouth(mouths.size + 1, x, y, if (alongX) PI.toFloat() / 2f else 0f, room, t = i * ROUND / 2f)
                    break
                }
            }
        }
        return wheels to mouths
    }

    private fun roomOf(s: ArenaState): Int = s.map?.roomAt(s.player.x, s.player.y) ?: -1
    fun depth(s: ArenaState): Float = if (s.wheels.isEmpty()) 0f else s.water[roomOf(s)] ?: 0f
    fun deep(s: ArenaState): Boolean = depth(s) >= DEEP
    fun pace(s: ArenaState): Float = if (s.player.dashTimer <= 0f && deep(s) && !TraitRules.sureFooted(s.player)) SLOW else 1f
    /** How far a quench reaches here. */
    fun reach(s: ArenaState): Float = if (deep(s)) STEAM else 1f

    fun inLane(m: WaterMouth, x: Float, y: Float, wide: Float = 0f): Boolean {
        val dx = x - m.x
        val dy = y - m.y
        val along = dx * cos(m.a) + dy * sin(m.a)
        val aside = -dx * sin(m.a) + dy * cos(m.a)
        return along in -0.02f..LANE && abs(aside) < HALF + wide
    }

    fun step(s: ArenaState, dt: Float): ArenaState {
        if (s.wheels.isEmpty()) return s
        val here = roomOf(s)
        val fight = here >= 0 && s.enemies.any { it.awake && it.hp > 0f && it.room == here }
        val wheels = s.wheels.map { if (it.open > 0f) it.copy(open = (it.open - dt).coerceAtLeast(0f), turned = if (it.open <= dt) 0 else it.turned) else it }
        val open = wheels.filter { it.open > 0f }.map { it.room }.toSet()
        val water = s.water.toMutableMap()
        for (w in wheels) {
            val now = water[w.room] ?: 0f
            val next = when {
                w.room in open -> now - dt / SINK_SECONDS
                w.room == here && fight -> now + dt / RISE_SECONDS * Hinge.tide(s)
                // A room without a fight runs dry by itself, slowly
                else -> now - dt / RISE_SECONDS
            }.coerceIn(0f, 1f)
            if (next > 0f) water[w.room] = next else water.remove(w.room)
        }
        var p = s.player
        if ((water[here] ?: 0f) >= DEEP && !TraitRules.dryBlade(p) && p.storm == null && p.heatIdle > 0.8f && HeatRules.stage(p.heat) != HeatStage.WHITE) p = p.copy(heat = (p.heat - COOLS * dt).coerceAtLeast(0f))
        return jets(s.copy(wheels = wheels, water = water, player = p), here, fight, dt)
    }

    private fun jets(s: ArenaState, here: Int, fight: Boolean, dt: Float): ArenaState {
        if (s.mouths.none { it.room == here || it.t > 0f }) return s
        var p = s.player
        var id = s.nextId
        val texts = s.floatingTexts.toMutableList()
        val pushed = mutableMapOf<Long, Float>()
        val mouths = s.mouths.map { m ->
            // It only begins while there is a fight, but what has begun runs its course
            if (m.room != here && !m.warns && !m.runs || !fight && !m.warns && !m.runs) return@map m
            val t = m.t + dt
            if (t >= ROUND) return@map m.copy(t = 0f, struck = emptySet(), heroStruck = false)
            var next = m.copy(t = t)
            if (!next.runs) return@map next
            val hit = s.enemies.filter { it.hp > 0f && it.awake && !it.under && it.id !in m.struck && inLane(m, it.x, it.y, it.type.radius * 0.6f) }
            hit.forEach { pushed[it.id] = m.a }
            next = next.copy(struck = m.struck + hit.map { it.id })
            if (!m.heroStruck && p.dashTimer <= 0f && p.invulnTimer <= 0f && p.hp > 0f && inLane(m, p.x, p.y)) {
                val harm = (p.maxHp * HURTS).roundToInt().toFloat()
                val (x, y) = s.map?.move(p.x, p.y, p.x + cos(m.a) * 0.16f, p.y + sin(m.a) * 0.16f) ?: (p.x to p.y)
                p = p.copy(x = x, y = y, hp = (p.hp - harm).coerceAtLeast(1f), heat = (p.heat - STEALS).coerceAtLeast(0f), hurtFlash = 0.3f, invulnTimer = maxOf(p.invulnTimer, 0.35f))
                texts.add(ArenaFloatingText(id++, p.x, p.y - 0.14f, "-${harm.toInt()}", isCrit = true, style = 1))
                next = next.copy(heroStruck = true)
            }
            next
        }
        val enemies = if (pushed.isEmpty()) s.enemies else s.enemies.map { e ->
            val a = pushed[e.id] ?: return@map e
            if (MobRules.standsFirm(e)) e else e.copy(knockVx = cos(a) * PUSH, knockVy = sin(a) * PUSH, staggerTimer = maxOf(e.staggerTimer, 0.6f), telegraphTimer = 0f)
        }
        return s.copy(player = p, mouths = mouths, enemies = enemies, floatingTexts = texts, nextId = id)
    }

    /** A blow on the wheel gives it a quarter of a turn. A quench turns it all the way. The whole turn opens the drain. */
    fun struck(s: ArenaState, turns: Int, hit: (Float, Float) -> Boolean): ArenaState {
        val on = s.wheels.filter { it.open <= 0f && hit(it.x, it.y) }
        if (on.isEmpty()) return s
        val ids = on.map { it.id }.toSet()
        val wheels = s.wheels.map { if (it.id in ids) { val t = (it.turned + turns).coerceAtMost(TURNS); it.copy(turned = t, open = if (t >= TURNS) OPEN_SECONDS else 0f) } else it }
        val opened = wheels.filter { it.id in ids && it.open > 0f }
        if (opened.isEmpty()) return s.copy(wheels = wheels)
        val enemies = s.enemies.map { e ->
            val w = opened.firstOrNull { hypot(it.x - e.x, it.y - e.y) < DRAGS && (s.water[it.room] ?: 0f) > 0.2f }
            if (w == null || !e.awake || e.hp <= 0f || e.under || MobRules.standsFirm(e)) return@map e
            val dx = w.x - e.x
            val dy = w.y - e.y
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            e.copy(knockVx = dx / d * DRAG_PUSH, knockVy = dy / d * DRAG_PUSH, staggerTimer = maxOf(e.staggerTimer, DRAG_STUN), telegraphTimer = 0f)
        }
        return s.copy(wheels = wheels, enemies = enemies, shakeMagnitude = maxOf(s.shakeMagnitude, 5f))
    }

    /** He walks round the wheel. */
    fun around(s: ArenaState, to: Pair<Float, Float>): Pair<Float, Float> {
        val w = s.wheels.firstOrNull { hypot(it.x - to.first, it.y - to.second) < WHEEL + 0.04f } ?: return to
        val dx = to.first - w.x
        val dy = to.second - w.y
        val d = hypot(dx, dy)
        if (d < 0.001f) return to
        return s.map?.move(s.player.x, s.player.y, w.x + dx / d * (WHEEL + 0.04f), w.y + dy / d * (WHEEL + 0.04f)) ?: to
    }
}

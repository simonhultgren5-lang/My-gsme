package com.example.data.models

import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/** Soft ground. [hidden] until somebody treads in it. [dry] is how long a hot quench has baked it hard. */
data class Mire(val id: Int, val x: Float, val y: Float, val r: Float, val hidden: Boolean = false, val dry: Float = 0f)

/** A pole with a yellow cloth. A true one stands on firm ground. A false one was moved there: [mire] is what it hides, and who strikes it finds what the thief left. */
data class WayPole(val id: Int, val x: Float, val y: Float, val mire: Int? = null, val down: Boolean = false) {
    val lies: Boolean get() = mire != null
}

/** The Rope Mile: ground that gives way, and signs that cannot all be trusted. */
object MireRules {
    /** From knee to waist. After this the mire has him. */
    const val SINK_SECONDS = 1.5f
    const val SLOW = 0.5f
    /** Share of the whole life, once, when he goes under. Then he is thrown up on firm ground. */
    const val SWALLOW = 0.14f
    const val DRY = 9f
    /** Whoever stands in ground that is baked around his legs stands still. */
    const val BAKED = 1.1f
    const val POLE = 0.05f
    /** So close to a true pole the blade keeps its heat. */
    const val SHELTER = 0.34f

    fun make(zone: ActOneZone, map: ActMap, dice: Random = Random): Pair<List<Mire>, List<WayPole>> {
        if (zone != ActOneZone.ROPE_MILE) return emptyList<Mire>() to emptyList()
        val mires = mutableListOf<Mire>()
        val poles = mutableListOf<WayPole>()
        val fights = map.fightRooms
        // The first liar comes when he has seen a few true ones, and then in every other room
        for ((n, room) in fights.withIndex()) {
            val free = { x: Float, y: Float -> mires.none { hypot(it.x - x, it.y - y) < it.r + 0.36f } && poles.none { hypot(it.x - x, it.y - y) < 0.3f } }
            repeat(if (map.rooms[room].kind == RoomKind.FINAL) 3 else 1 + dice.nextInt(2)) {
                val at = SaltRules.inner(map, room, dice, free) ?: return@repeat
                mires += Mire(mires.size + 1, at.first, at.second, 0.17f + dice.nextFloat() * 0.06f)
            }
            if (n >= 2 && n % 2 == 0) SaltRules.inner(map, room, dice, free)?.let { (x, y) ->
                mires += Mire(mires.size + 1, x, y, 0.2f, hidden = true)
                poles += WayPole(poles.size + 1, x, y, mire = mires.size)
            }
            SaltRules.inner(map, room, dice, free)?.let { (x, y) -> poles += WayPole(poles.size + 1, x, y) }
        }
        return mires to poles
    }

    fun under(s: ArenaState, x: Float, y: Float): Mire? = s.mires.firstOrNull { it.dry <= 0f && hypot(it.x - x, it.y - y) < it.r * 0.86f }

    fun pace(s: ArenaState): Float = if (s.mires.isNotEmpty() && !TraitRules.sureFooted(s.player) && s.player.dashTimer <= 0f && under(s, s.player.x, s.player.y) != null) SLOW else 1f

    fun sheltered(s: ArenaState): Boolean = s.poles.any { !it.lies && !it.down && hypot(it.x - s.player.x, it.y - s.player.y) < SHELTER }

    /** One step of the ground: it pulls at the hero and at whoever hunts him. */
    fun step(s: ArenaState, dt: Float): ArenaState {
        if (s.mires.isEmpty()) return s
        var p = s.player
        var out = s
        val here = if (p.dashTimer > 0f || p.hp <= 0f) null else under(s, p.x, p.y)
        val dug = here?.takeIf { it.hidden }
        if (dug != null) out = out.copy(
            mires = out.mires.map { if (it.id == dug.id) it.copy(hidden = false) else it },
            // Who walks in finds out the hard way, and what was hidden there sinks
            poles = out.poles.map { if (it.mire == dug.id) it.copy(down = true) else it }
        )
        if (here == null) p = p.copy(sunk = if (p.dashTimer > 0f) 0f else (p.sunk - dt * 2f).coerceAtLeast(0f))
        else {
            val sunk = p.sunk + dt / SINK_SECONDS
            if (sunk < 1f) p = p.copy(sunk = sunk)
            else {
                // In the very middle there is no nearest side, so it lets him go the way he looks
                val middle = hypot(p.x - here.x, p.y - here.y) < 0.02f
                val dx = if (middle) p.facingX else p.x - here.x
                val dy = if (middle) p.facingY else p.y - here.y
                val d = hypot(dx, dy).coerceAtLeast(0.01f)
                val ox = here.x + dx / d * (here.r + 0.1f)
                val oy = here.y + dy / d * (here.r + 0.1f)
                val (x, y) = out.map?.move(p.x, p.y, ox, oy) ?: (ox to oy)
                val hurt = (p.maxHp * SWALLOW).roundToInt().toFloat()
                p = p.copy(x = x, y = y, sunk = 0f, hp = (p.hp - hurt).coerceAtLeast(1f), hurtFlash = 0.3f, invulnTimer = maxOf(p.invulnTimer, 0.6f))
                out = out.copy(floatingTexts = out.floatingTexts + ArenaFloatingText(out.nextId, x, y - 0.14f, "-${hurt.toInt()}", isCrit = true, style = 1), nextId = out.nextId + 1, shakeMagnitude = maxOf(out.shakeMagnitude, 8f))
            }
        }
        if (sheltered(out)) p = p.copy(heatIdle = 0f)
        return out.copy(
            player = p,
            mires = if (out.mires.none { it.dry > 0f }) out.mires else out.mires.map { if (it.dry > 0f) it.copy(dry = (it.dry - dt).coerceAtLeast(0f)) else it },
            enemies = out.enemies.map { e -> if (e.awake && !e.under && e.type != ArenaEnemyType.UNDERWING && e.type != ArenaEnemyType.LEECH && e.type != ArenaEnemyType.BOSS && under(out, e.x, e.y) != null) e.copy(chillTimer = maxOf(e.chillTimer, 0.12f)) else e }
        )
    }

    /** A blow that reaches a false pole knocks it over, shows the mire and gives up what was buried by it. True poles stand. */
    fun struck(s: ArenaState, dice: Random = Random, hit: (Float, Float) -> Boolean): ArenaState {
        val fallen = s.poles.filter { it.lies && !it.down && hit(it.x, it.y) }
        if (fallen.isEmpty()) return s
        var id = s.nextId
        val act = LootRules.act(s.actRun, s.act)
        val loot = fallen.flatMap { f ->
            // It lies beside the soft ground, on the side where he stands
            val dx = s.player.x - f.x
            val dy = s.player.y - f.y
            val d = hypot(dx, dy).coerceAtLeast(0.01f)
            val x = f.x + dx / d * 0.3f
            val y = f.y + dy / d * 0.3f
            listOf(ArenaGroundLoot(id++, x, y, item = LootRules.surprise(dice, act, LootRules.tier(act))), ArenaGroundLoot(id++, x + 0.05f, y - 0.05f, shards = 10 + dice.nextInt(9)))
        }
        val gone = fallen.map { it.id }.toSet()
        val shown = fallen.mapNotNull { it.mire }.toSet()
        return s.copy(
            poles = s.poles.map { if (it.id in gone) it.copy(down = true) else it },
            mires = s.mires.map { if (it.id in shown) it.copy(hidden = false) else it },
            groundLoot = s.groundLoot + loot, nextId = id
        )
    }

    /** An orange or white quench bakes every mire it reaches the middle of. Those who stood in it are caught by the legs. */
    fun baked(s: ArenaState, stage: HeatStage, cx: Float, cy: Float, radius: Float): Pair<ArenaState, Set<Long>> {
        if (stage < HeatStage.ORANGE) return s to emptySet()
        val hot = s.mires.filter { it.dry <= 0f && hypot(it.x - cx, it.y - cy) <= radius }
        if (hot.isEmpty()) return s to emptySet()
        val ids = hot.map { it.id }.toSet()
        val held = s.enemies.filter { e -> e.hp > 0f && !e.under && hot.any { hypot(it.x - e.x, it.y - e.y) < it.r } }.map { it.id }.toSet()
        return s.copy(mires = s.mires.map { if (it.id in ids) it.copy(dry = DRY, hidden = false) else it }, player = s.player.copy(sunk = 0f)) to held
    }
}

/** The Salt Leech lives on warmth. It does little harm by itself, but it takes the quench away from him. */
object LeechRules {
    const val CLINGS = 0.17f
    /** Heat each one drinks in a second. No more than three find room. */
    const val DRINKS = 9f
    const val ROOM = 3
    const val FULL = 26f
    /** With a cold blade there is only blood: this share of his life each second. */
    const val BITES = 0.009f
    /** White steel burns those that hang on: this share of their own life each second. */
    const val BURNS = 0.55f

    fun step(s: ArenaState, dt: Float): ArenaState {
        val p = s.player
        val on = s.enemies.filter { it.type == ArenaEnemyType.LEECH && it.awake && it.hp > 0f && it.staggerTimer <= 0f && hypot(it.x - p.x, it.y - p.y) < CLINGS + it.type.radius * (it.size - 1f) }.take(ROOM)
        if (on.isEmpty() || p.dashTimer > 0f || p.hp <= 0f || p.storm != null) return s
        val white = HeatRules.stage(p.heat) == HeatStage.WHITE
        var heat = p.heat
        var hp = p.hp
        val fed = on.associate { e ->
            if (white) e.id to e.copy(hp = e.hp - e.maxHp * BURNS * dt, hitFlash = maxOf(e.hitFlash, 0.05f))
            else {
                val sip = minOf(DRINKS * dt, heat, FULL - e.drunk).coerceAtLeast(0f)
                heat -= sip
                if (heat <= 0.5f && p.invulnTimer <= 0f) hp -= p.maxHp * BITES * dt
                e.id to e.copy(drunk = e.drunk + sip)
            }
        }
        return s.copy(player = p.copy(heat = heat, hp = hp.coerceAtLeast(1f)), enemies = s.enemies.map { fed[it.id] ?: it })
    }
}

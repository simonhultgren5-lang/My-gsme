package com.example.data.models

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What a crust of salt has grown over. The player is only told by a faint sign: the ones with something alive inside breathe. */
enum class CrustHolds { SHARDS, GEM, ITEM, SPRING, AMBUSH }

/** A lump of salt with something inside. Any blow cracks it, a hot blade cracks it faster. */
data class SaltCrust(val id: Int, val x: Float, val y: Float, val room: Int, val holds: CrustHolds, val gem: SupportGemId? = null, val cracks: Int = 0) {
    val broken: Boolean get() = cracks >= SaltRules.TOUGH
}

/** Hot water over a crack in the mountain. Quench beside it and it goes up in steam. [dry] is how long until it has filled again. */
data class HotPool(val id: Int, val x: Float, val y: Float, val r: Float, val dry: Float = 0f)

/** The Salt Stair: things on the floor that answer to a hot blade. */
object SaltRules {
    /** Four cold blows, two red or orange, one white. */
    const val TOUGH = 4
    const val SIZE = 0.10f
    const val SPRING_HEALS = 0.25f
    const val AMBUSH = 5

    const val STEAM_REACH = 0.50f
    /** How hard the steam hits, against the quench that set it off. */
    const val STEAM_SHARE = 0.75f
    const val SCALD = 0.9f
    const val DRY = 9f

    fun force(stage: HeatStage): Int = when (stage) {
        HeatStage.COLD -> 1
        HeatStage.RED, HeatStage.ORANGE -> 2
        HeatStage.WHITE -> TOUGH
    }

    /** A quench is a heavy blow: from orange it always goes through. */
    fun quenchForce(stage: HeatStage): Int = if (stage >= HeatStage.ORANGE) TOUGH else 2

    private fun count(zone: ActOneZone): Int = when (zone) {
        ActOneZone.WHITE_FORD -> 10
        ActOneZone.MIRROR_PANS -> 5
        ActOneZone.ROPE_MILE -> 4
        ActOneZone.EMPTY_SLUICE -> 5
        // In the foundry they are clay moulds with something cast inside
        ActOneZone.BELL_FOUNDRY -> 6
        ActOneZone.CHAIN_WALK -> 6
        ActOneZone.BLACK_BELFRY -> 6
        else -> 0
    }

    /** Where the crusts stand and what is in them. The first lies in the calm room at the start, so that it can be tried in peace. */
    fun crusts(zone: ActOneZone, map: ActMap, owned: Set<SupportGemId>, dice: Random = Random): List<SaltCrust> {
        val n = count(zone)
        if (n == 0) return emptyList()
        val gem = (SupportGemId.entries.filter { it.act <= zone.act } - owned).ifEmpty { null }?.random(dice)
        val inside = (listOf(CrustHolds.ITEM, CrustHolds.SPRING, CrustHolds.AMBUSH) + listOf(CrustHolds.GEM) +
            if (n > 6) listOf(CrustHolds.ITEM, CrustHolds.SPRING, CrustHolds.AMBUSH) else emptyList()).shuffled(dice)
        // Nobody could come back for one in the last room: the zone ends when it is empty
        val fights = map.rooms.indices.filter { map.rooms[it].kind == RoomKind.FIGHT }
        val rooms = listOf(0) + List(n - 1) { fights[(it * fights.size / (n - 1) + dice.nextInt(2)) % fights.size] }
        val made = mutableListOf<SaltCrust>()
        for ((i, room) in rooms.withIndex()) {
            val (x, y) = spot(map, room, 0.17f, dice) { sx, sy -> made.none { hypot(it.x - sx, it.y - sy) < 0.34f } } ?: continue
            val holds = if (i == 0) CrustHolds.SHARDS else inside.getOrNull(i - 1) ?: CrustHolds.SHARDS
            made += SaltCrust(i + 1, x, y, room, holds, gem.takeIf { holds == CrustHolds.GEM })
        }
        return made
    }

    fun hotPools(zone: ActOneZone, map: ActMap, dice: Random = Random): List<HotPool> {
        if (zone != ActOneZone.MIRROR_PANS) return emptyList()
        val made = mutableListOf<HotPool>()
        for (room in map.fightRooms) repeat(if (map.rooms[room].kind == RoomKind.FINAL) 3 else 1 + dice.nextInt(2)) {
            val r = 0.15f + dice.nextFloat() * 0.04f
            val at = inner(map, room, dice) { x, y -> made.none { hypot(it.x - x, it.y - y) < 0.55f } } ?: return@repeat
            made += HotPool(made.size + 1, at.first, at.second, r)
        }
        return made
    }

    /** A place along a wall, clear of the doors, the pillars and the chest. */
    private fun spot(map: ActMap, room: Int, from: Float, dice: Random, free: (Float, Float) -> Boolean): Pair<Float, Float>? {
        val r = map.rooms[room].rect
        repeat(40) { n ->
            // Mostly along the two walls at the back, where it is seen best
            val back = n > 24 || dice.nextFloat() < 0.75f
            val alongX = dice.nextBoolean()
            val x = if (alongX) r.x0 + from + dice.nextFloat() * (r.x1 - r.x0 - from * 2) else if (back) r.x0 + from else r.x1 - from
            val y = if (!alongX) r.y0 + from + dice.nextFloat() * (r.y1 - r.y0 - from * 2) else if (back) r.y0 + from else r.y1 - from
            if (clear(map, x, y, 0.17f) && free(x, y)) return x to y
        }
        return null
    }

    internal fun inner(map: ActMap, room: Int, dice: Random, free: (Float, Float) -> Boolean): Pair<Float, Float>? {
        val r = map.rooms[room].rect
        repeat(30) {
            val x = r.cx + (dice.nextFloat() - 0.5f) * (r.x1 - r.x0 - 0.62f)
            val y = r.cy + (dice.nextFloat() - 0.5f) * (r.y1 - r.y0 - 0.62f)
            if (clear(map, x, y, 0.16f) && free(x, y)) return x to y
        }
        return null
    }

    private fun clear(map: ActMap, x: Float, y: Float, room: Float): Boolean =
        map.pillars.none { hypot(it.x - x, it.y - y) < it.r + room } && map.halls.none { it.contains(x, y, room) } && map.chests.none { hypot(it.first - x, it.second - y) < 0.3f }

    /** The hero walks round a crust that is still whole. */
    fun around(s: ArenaState, to: Pair<Float, Float>): Pair<Float, Float> {
        val c = s.crusts.firstOrNull { !it.broken && hypot(it.x - to.first, it.y - to.second) < SIZE + 0.05f } ?: return to
        val dx = to.first - c.x
        val dy = to.second - c.y
        val d = hypot(dx, dy)
        if (d < 0.001f) return to
        val x = c.x + dx / d * (SIZE + 0.05f)
        val y = c.y + dy / d * (SIZE + 0.05f)
        return s.map?.move(s.player.x, s.player.y, x, y) ?: (x to y)
    }

    /** Cracks every crust that [hit] says was struck. What breaks gives up what it held. */
    fun struck(at: ArenaState, force: Int, dice: Random = Random, hit: (SaltCrust) -> Boolean): ArenaState {
        val there = { x: Float, y: Float -> hit(SaltCrust(-1, x, y, 0, CrustHolds.SHARDS)) }
        val cast = if (at.moulds.isEmpty()) at else ChainRules.struck(at, force, there)
        val poled = if (cast.poles.isEmpty()) cast else MireRules.struck(cast, dice, there)
        val s = if (poled.wheels.isEmpty()) poled else FloodRules.struck(poled, force, there)
        if (s.crusts.none { !it.broken && hit(it) }) return s
        var out = s
        val crusts = s.crusts.map { c ->
            if (c.broken || !hit(c)) return@map c
            val next = c.copy(cracks = (c.cracks + force).coerceAtMost(TOUGH))
            if (next.broken) out = opened(out, next, dice)
            next
        }
        return out.copy(crusts = crusts, shakeMagnitude = maxOf(out.shakeMagnitude, 3f))
    }

    private fun opened(s: ArenaState, c: SaltCrust, dice: Random): ArenaState {
        var id = s.nextId
        val act = LootRules.act(s.actRun, s.act)
        fun text(t: String, heal: Boolean = false) = ArenaFloatingText(id++, c.x, c.y - 0.14f, t, isCrit = !heal, isHeal = heal, life = 1.2f, maxLife = 1.2f)
        return when (c.holds) {
            CrustHolds.SHARDS -> s.copy(groundLoot = s.groundLoot + ArenaGroundLoot(id++, c.x, c.y, shards = 8 + dice.nextInt(7)), nextId = id)
            CrustHolds.GEM -> s.copy(groundLoot = s.groundLoot + (if (c.gem != null) ArenaGroundLoot(id++, c.x, c.y, gem = c.gem, gemKind = PassiveGems.grade(act, dice)) else ArenaGroundLoot(id++, c.x, c.y, stone = PassiveGems.roll(act, dice))), nextId = id)
            CrustHolds.ITEM -> s.copy(groundLoot = s.groundLoot + ArenaGroundLoot(id++, c.x, c.y, item = LootRules.surprise(dice, act, LootRules.tier(act))), nextId = id)
            CrustHolds.SPRING -> {
                val heal = (s.player.maxHp * SPRING_HEALS).roundToInt()
                s.copy(player = s.player.copy(hp = (s.player.hp + heal).coerceAtMost(s.player.maxHp)), floatingTexts = s.floatingTexts + text(if (s.actRun?.zone?.act == 3) "Quenching water +$heal" else "Sweet water +$heal", heal = true), nextId = id)
            }
            CrustHolds.AMBUSH -> {
                val zone = s.actRun?.zone ?: return s
                val firing = s.actRun?.firing
                val out = (0 until AMBUSH).map { i ->
                    val a = i * 2f * PI.toFloat() / AMBUSH + dice.nextFloat()
                    val (x, y) = s.map?.move(c.x, c.y, c.x + cos(a) * 0.13f, c.y + sin(a) * 0.13f) ?: (c.x to c.y)
                    val e = MobRules.make(id++, ArenaEnemyType.IMP, x, y, s.enemyLevel, weak = true)
                    val hard = ActOneRules.hardened(e, zone, firing != null)
                    // A forge visit heats these the same way as the rest of the crowd
                    val hot = if (firing == null) hard else hard.copy(
                        hp = hard.hp * FiringRules.CROWD_LIFE_PER_STEP.pow(firing.step),
                        maxHp = hard.maxHp * FiringRules.CROWD_LIFE_PER_STEP.pow(firing.step),
                        damage = hard.damage * FiringRules.DAMAGE_PER_STEP.pow(firing.step)
                    )
                    hot.copy(
                        room = c.room, pack = 1000 + c.id, face = a, attackCd = 0.7f, worth = HordeRules.EXTRA_WORTH, mood = MobMood.ALARM, mind = e.mind.copy(alarm = 0.35f)
                    )
                }
                s.copy(enemies = s.enemies + out, floatingTexts = s.floatingTexts + text("Something was asleep in there"), nextId = id)
            }
        }
    }
}

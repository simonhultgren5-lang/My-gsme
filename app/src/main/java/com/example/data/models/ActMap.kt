package com.example.data.models

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

/** A rectangle of floor in world units. Up on the screen is towards smaller x and smaller y. */
data class MapRect(val x0: Float, val y0: Float, val x1: Float, val y1: Float) {
    val cx: Float get() = (x0 + x1) / 2f
    val cy: Float get() = (y0 + y1) / 2f

    fun contains(x: Float, y: Float, margin: Float = 0f): Boolean =
        x >= x0 - margin && x <= x1 + margin && y >= y0 - margin && y <= y1 + margin
}

enum class RoomKind { START, FIGHT, TREASURE, FINAL }

data class MapRoom(val rect: MapRect, val kind: RoomKind)

data class MapPillar(val x: Float, val y: Float, val r: Float = 0.07f)

data class MapSpawn(val type: ArenaEnemyType, val x: Float, val y: Float, val room: Int, val pack: Int)

/**
 * One walk through a zone: a start room, a path of fights that always leads up the screen,
 * side rooms with a chest, and a last room. The packs come from the zone's own wave list.
 */
data class ActMap(
    val rooms: List<MapRoom>,
    val halls: List<MapRect>,
    val pillars: List<MapPillar>,
    val spawns: List<MapSpawn>,
    val chests: List<Pair<Float, Float>>
) {
    /** The way through the rooms, worked out when it is first needed. */
    val nav: MapNav by lazy(LazyThreadSafetyMode.NONE) { MapNav(this) }

    val finalRoom: Int get() = rooms.indexOfFirst { it.kind == RoomKind.FINAL }
    val fightRooms: List<Int> get() = rooms.indices.filter { rooms[it].kind == RoomKind.FIGHT || rooms[it].kind == RoomKind.FINAL }

    fun roomAt(x: Float, y: Float): Int = rooms.indexOfFirst { it.rect.contains(x, y) }

    private fun onFloor(x: Float, y: Float): Boolean =
        rooms.any { it.rect.contains(x, y, -EDGE) } || halls.any { it.contains(x, y) }

    fun blocksShot(x: Float, y: Float): Boolean =
        (rooms.none { it.rect.contains(x, y) } && halls.none { it.contains(x, y, 0.05f) }) ||
            pillars.any { hypot(x - it.x, y - it.y) < it.r }

    /** Where something ends up when it tries to go from (ox, oy) to (nx, ny). It slides along walls and pillars. */
    fun move(ox: Float, oy: Float, nx: Float, ny: Float, size: Float = 0.05f): Pair<Float, Float> {
        var x = nx
        var y = ny
        for (p in pillars) {
            val dx = x - p.x
            val dy = y - p.y
            val d = hypot(dx, dy)
            val need = p.r + size
            if (d < need) {
                if (d < 0.001f) { x = p.x + need } else { x = p.x + dx / d * need; y = p.y + dy / d * need }
            }
        }
        return when {
            onFloor(x, y) -> x to y
            onFloor(x, oy) -> x to oy
            onFloor(ox, y) -> ox to y
            else -> ox to oy
        }
    }

    companion object {
        const val EDGE = 0.07f
        private const val HALL = 0.55f
        /** Half the width of a passage. The page tells which way one runs by its longer side, so keep it well under the length. */
        private const val HALL_HALF = 0.26f

        fun build(zone: ActOneZone, random: Random = Random): ActMap {
            val rooms = mutableListOf<MapRoom>()
            val halls = mutableListOf<MapRect>()
            val chests = mutableListOf<Pair<Float, Float>>()
            val fights = (zone.waves.size * 2 + 2) / 3
            fun size(big: Boolean) = if (big) 1.25f else 0.80f + random.nextFloat() * 0.28f

            rooms += MapRoom(MapRect(-0.65f, -0.65f, 0.65f, 0.65f), RoomKind.START)
            var here = rooms[0].rect
            var alongX = random.nextBoolean()
            var straight = 1

            /** A new room next to [from], up-left on the screen when [toX], else up-right. */
            fun attach(from: MapRect, toX: Boolean, hx: Float, hy: Float): MapRect =
                if (toX) {
                    val x1 = from.x0 - HALL
                    halls += MapRect(x1 - EDGE * 2, from.cy - HALL_HALF, from.x0 + EDGE * 2, from.cy + HALL_HALF)
                    MapRect(x1 - hx * 2, from.cy - hy, x1, from.cy + hy)
                } else {
                    val y1 = from.y0 - HALL
                    halls += MapRect(from.cx - HALL_HALF, y1 - EDGE * 2, from.cx + HALL_HALF, from.y0 + EDGE * 2)
                    MapRect(from.cx - hx, y1 - hy * 2, from.cx + hx, y1)
                }

            val sideAt = setOf(1 + random.nextInt(2), fights - 2)
            repeat(fights) { i ->
                val last = i == fights - 1
                val turn = straight >= 2 || random.nextFloat() < 0.6f
                if (turn) { alongX = !alongX; straight = 1 } else straight++
                val previous = here
                here = attach(previous, alongX, size(last), size(last))
                rooms += MapRoom(here, if (last) RoomKind.FINAL else RoomKind.FIGHT)
                if (i in sideAt && i > 0) {
                    // The side room leaves the previous room on the wall the path does not use
                    val side = attach(previous, !alongX, 0.52f, 0.52f)
                    rooms += MapRoom(side, RoomKind.TREASURE)
                    chests += side.cx to side.cy
                }
            }

            val pillars = mutableListOf<MapPillar>()
            val boss = zone.waves.any { ArenaEnemyType.BOSS in it.enemies }
            rooms.filter { it.kind == RoomKind.FIGHT || (boss && it.kind == RoomKind.FINAL) }.forEach { room ->
                val r = room.rect
                val w = (r.x1 - r.x0) / 2f
                val h = (r.y1 - r.y0) / 2f
                val spots = listOf(-1f to -1f, 1f to 1f, -1f to 1f, 1f to -1f).shuffled(random)
                // The Warden's room always has its four pillars: he can be lured into them
                repeat(if (room.kind == RoomKind.FINAL) 4 else random.nextInt(0, 4)) { k ->
                    pillars += MapPillar(r.cx + spots[k].first * w * 0.52f, r.cy + spots[k].second * h * 0.52f)
                }
            }

            val spawns = mutableListOf<MapSpawn>()
            val path = rooms.indices.filter { rooms[it].kind == RoomKind.FIGHT || rooms[it].kind == RoomKind.FINAL }
            zone.waves.forEachIndexed { pack, wave ->
                val room = path[pack * fights / zone.waves.size]
                val r = rooms[room].rect
                // The first pack stands in the middle, the second further in
                val deep = pack > 0 && (pack - 1) * fights / zone.waves.size == pack * fights / zone.waves.size
                val back = if (deep) 0.24f else 0f
                wave.spawnOrder().forEachIndexed { i, type ->
                    // The hero comes from the lower side of the screen: larger x and larger y
                    val (ox, oy) = when (wave.kind) {
                        PackKind.AMBUSH -> if (i % 2 == 0) 0.30f to -0.30f else -0.30f to 0.30f
                        PackKind.GUARD -> if (type == ArenaEnemyType.WARLOCK || type == ArenaEnemyType.MENDER) -0.12f to -0.12f else 0.06f to 0.06f
                        else -> 0f to 0f
                    }
                    val ax = r.cx + (ox - back) * (r.x1 - r.x0)
                    val ay = r.cy + (oy - back) * (r.y1 - r.y0)
                    val spread = 0.58f + wave.total * 0.036f
                    var best = -1f
                    var x = ax
                    var y = ay
                    // Of a few places, the one with the most room around it
                    for (attempt in 0 until 14) {
                        val tx = (ax + (random.nextFloat() - 0.5f) * spread).coerceIn(r.x0 + 0.14f, r.x1 - 0.14f)
                        val ty = (ay + (random.nextFloat() - 0.5f) * spread).coerceIn(r.y0 + 0.14f, r.y1 - 0.14f)
                        if (pillars.any { max(abs(tx - it.x), abs(ty - it.y)) < it.r + 0.09f }) continue
                        val space = spawns.filter { it.room == room }.minOfOrNull { hypot(it.x - tx, it.y - ty) } ?: 1f
                        if (space > best) { best = space; x = tx; y = ty }
                        if (space > 0.17f) break
                    }
                    spawns += MapSpawn(type, x, y, room, pack)
                }
            }
            return ActMap(rooms, halls, pillars, spawns, chests)
        }
    }
}

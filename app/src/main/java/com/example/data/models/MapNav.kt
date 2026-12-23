package com.example.data.models

import kotlin.math.abs
import kotlin.math.hypot

/**
 * The way through a map. Rooms and halls are plain rectangles, so walking is: which hall is next, go to its
 * mouth, go straight through. Worked out once for each map.
 */
class MapNav(private val map: ActMap) {
    private val parts: List<MapRect> = map.rooms.map { it.rect } + map.halls
    private val roomCount = map.rooms.size
    /** next[from][to] is the neighbour to walk to, or -1. */
    private val next: Array<IntArray>

    init {
        val hall = { i: Int -> i >= roomCount }
        val near = parts.indices.map { a ->
            parts.indices.filter { b ->
                hall(a) != hall(b) && parts[a].x0 < parts[b].x1 && parts[b].x0 < parts[a].x1 && parts[a].y0 < parts[b].y1 && parts[b].y0 < parts[a].y1
            }
        }
        next = Array(parts.size) { IntArray(parts.size) { -1 } }
        for (goal in parts.indices) {
            val todo = ArrayDeque(listOf(goal))
            val seen = BooleanArray(parts.size)
            seen[goal] = true
            while (todo.isNotEmpty()) {
                val at = todo.removeFirst()
                for (n in near[at]) if (!seen[n]) { seen[n] = true; next[n][goal] = at; todo += n }
            }
        }
    }

    private fun partAt(x: Float, y: Float): Int {
        val room = map.roomAt(x, y)
        if (room >= 0) return room
        for (i in map.halls.indices) if (map.halls[i].contains(x, y, 0.02f)) return roomCount + i
        return -1
    }

    /** In different rooms, or one of them in a hall: a straight walk may end at a wall. */
    fun apart(x: Float, y: Float, tx: Float, ty: Float): Boolean = partAt(x, y) != partAt(tx, ty)

    /** The point to walk towards now, to end up at (tx, ty). */
    fun toward(x: Float, y: Float, tx: Float, ty: Float): Pair<Float, Float> {
        val from = partAt(x, y)
        val to = partAt(tx, ty)
        if (from < 0 || to < 0 || from == to) return tx to ty
        val step = next[from][to]
        if (step < 0) return tx to ty
        val hall = parts[if (from >= roomCount) from else step]
        val room = parts[if (from >= roomCount) step else from]
        val alongX = hall.x1 - hall.x0 > hall.y1 - hall.y0
        if (from >= roomCount) {
            // Out of the hall on its middle line, a little way into the room
            return if (alongX) (if (room.cx < hall.cx) hall.x0 - 0.1f else hall.x1 + 0.1f) to hall.cy
            else hall.cx to (if (room.cy < hall.cy) hall.y0 - 0.1f else hall.y1 + 0.1f)
        }
        // In a room: line up with the opening first, then walk through
        val lined = abs(if (alongX) y - hall.cy else x - hall.cx) < 0.11f
        return if (alongX) (if (lined) hall.cx else if (room.cx > hall.cx) room.x0 + 0.12f else room.x1 - 0.12f) to hall.cy
        else hall.cx to (if (lined) hall.cy else if (room.cy > hall.cy) room.y0 + 0.12f else room.y1 - 0.12f)
    }

    /** Can something walk or fly straight from one point to the other? */
    fun clear(x: Float, y: Float, tx: Float, ty: Float): Boolean {
        val d = hypot(tx - x, ty - y)
        val n = (d / 0.08f).toInt()
        for (i in 1 until n) if (map.blocksShot(x + (tx - x) * i / n, y + (ty - y) * i / n)) return false
        return true
    }
}

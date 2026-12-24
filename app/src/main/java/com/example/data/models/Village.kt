package com.example.data.models

/**
 * Ashford as a place to walk in: one open square with a road out through the gate. Nobody fights here.
 * The houses are drawn by web/village.js at the same places, so change both together.
 */
object Village {
    private const val HALF = 2f

    /** Rings of floor that are taken. A house is several circles in a row, so that one slides along its walls. */
    private fun block(cx: Float, cy: Float, w: Float, d: Float): List<MapPillar> {
        val r = minOf(w, d) / 2f
        val n = ((maxOf(w, d) - 2 * r) / (r * 0.8f)).toInt() + 1
        val run = maxOf(w, d) - 2 * r
        return List(n + 1) { i ->
            val t = -run / 2 + run * i / n
            if (w >= d) MapPillar(cx + t, cy, r) else MapPillar(cx, cy + t, r)
        }
    }

    val map: ActMap = ActMap(
        rooms = listOf(MapRoom(MapRect(-HALF, -HALF, HALF, HALF), RoomKind.START)),
        halls = listOf(MapRect(-0.17f, -2.75f, 0.17f, -1.86f)),
        pillars = block(-1.08f, -1.52f, 1.08f, 0.76f) + block(1.5f, -0.2f, 0.72f, 0.9f) +
            block(-1.55f, 0.55f, 0.72f, 0.94f) + block(1.05f, -1.5f, 0.72f, 0.4f) +
            listOf(
                MapPillar(0.05f, 0.1f, 0.24f), MapPillar(-0.95f, 0.42f, 0.1f), MapPillar(1.35f, 1.2f, 0.17f), MapPillar(0.35f, 1.66f, 0.2f),
                MapPillar(0.62f, 1.66f, 0.2f), MapPillar(1.72f, 0.62f, 0.18f), MapPillar(-1.68f, -0.62f, 0.14f), MapPillar(-1.5f, 1.5f, 0.16f),
                MapPillar(-0.4f, -1.2f, 0.13f)
            ),
        spawns = emptyList(),
        chests = emptyList()
    )
    const val START_X = 0f
    const val START_Y = -1.45f
}

package com.example.data.models

import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * What makes a hero race through a horde: more bodies, bodies that burst at white heat and take the next ones along,
 * and speed for those who keep killing.
 */
object HordeRules {
    /** Extra imps in each zone, as a share of those in the plan. The first zone stays calm while the player learns. */
    val EXTRA_BY_ZONE = listOf(0.25f, 0.45f, 0.6f, 0.6f, 0.65f, 0.55f, 0.6f, 0.6f, 0.6f, 0.6f, 0.55f)
    /** The great forge fills up with every step. */
    const val FIRING_EXTRA = 0.7f
    const val FIRING_EXTRA_PER_STEP = 0.07f
    /** The crowd gives experience and shards like fewer enemies would. */
    const val EXTRA_WORTH = 0.35f

    /** Somebody killed at white heat bursts and takes this share of its own life from those beside it. */
    const val BURST_REACH = 0.26f
    const val BURST_SHARE = 0.6f

    /** A burst that was lit by another is weaker, and the third lights nothing more. */
    val BURST_FADES = listOf(1f, 0.75f, 0.5f)

    /** Every tenth kill in a row makes the feet faster, until the row breaks. */
    const val RUSH_KILLS = 10
    const val RUSH_STEP = 0.07f
    const val RUSH_MAX = 5
    const val ROW_SECONDS = 3.5f

    fun extra(zone: ActOneZone, firing: Firing?): Float =
        if (firing == null) EXTRA_BY_ZONE[zone.ordinal]
        else FIRING_EXTRA + FIRING_EXTRA_PER_STEP * (firing.step - 1) + if (FiringFlaw.FULL_KILN in firing.flaws) FiringRules.MORE_IMPS else 0f

    /** More imps are put into the plan before anybody is made, so that a retry finds them again. They come last in the list. */
    fun crowd(map: ActMap, share: Float, dice: Random = Random): ActMap {
        val imps = map.spawns.filter { it.type == ArenaEnemyType.IMP && it.room != map.fightRooms.first() }
        if (imps.isEmpty()) return map
        val more = List((imps.size * share).roundToInt()) { imps[it % imps.size] }.shuffled(dice).map { s ->
            val r = map.rooms[s.room].rect
            s.copy(
                x = (s.x + dice.nextFloat() * 0.36f - 0.18f).coerceIn(r.x0 + 0.14f, r.x1 - 0.14f),
                y = (s.y + dice.nextFloat() * 0.36f - 0.18f).coerceIn(r.y0 + 0.14f, r.y1 - 0.14f)
            )
        }
        return map.copy(spawns = map.spawns + more)
    }

    /** White now, or still white from the quench a moment ago. */
    fun bursts(p: ArenaPlayer): Boolean =
        (if (TraitRules.burstsAtOrange(p)) HeatStage.ORANGE else HeatStage.WHITE).let { from -> HeatRules.stage(p.heat) >= from || (p.lastQuench >= from && p.quenchCd > 0f) }

    /** Those that stand beside the fallen are hurt. Whoever dies of it bursts in the next step, so it runs through the pack like fire, but a little weaker each time. */
    fun chain(alive: List<ArenaEnemy>, fallen: List<ArenaEnemy>, reach: Float = BURST_REACH): List<ArenaEnemy> = if (fallen.isEmpty()) alive else alive.map { e ->
        var hurt = 0f
        var lit = 0
        for (f in fallen) if (e.awake && !e.under && f.fuse < BURST_FADES.size && f.room == e.room && hypot(f.x - e.x, f.y - e.y) <= reach) {
            hurt += f.maxHp * BURST_SHARE * BURST_FADES[f.fuse]
            lit = maxOf(lit, f.fuse + 1)
        }
        val left = e.hp - hurt * (if (e.shell) HeatRules.SHELL_TAKES else 1f) * e.takes
        if (hurt <= 0f) e else e.copy(hp = left, hitFlash = 0.14f, fuse = if (left <= 0f) lit else 0)
    }

    fun rush(row: Int): Int = (row / RUSH_KILLS).coerceAtMost(RUSH_MAX)
    fun pace(row: Int): Float = 1f + RUSH_STEP * rush(row)
}

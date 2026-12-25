package com.example.data.models

import kotlin.random.Random

/** A line Hilda has rolled again. The item keeps the old line until the hero chooses. */
data class MarkOffer(val itemId: String, val line: Int, val roll: Int)

/**
 * Whetstone and Hilda's Mark. They lie in their own pocket and take no place in the bag.
 * A whetstone gives a common item one more stat. A mark rolls one line again, never to the highest number, and the hero keeps the old line or takes the new one.
 */
object SmithRules {
    const val WHETSTONE_CHANCE = 0.08f
    const val MARK_CHANCE = 0.04f

    fun whetstoneOpen(act: ActOneProgress): Boolean = ShopRules.forgeOpen(act)
    fun markOpen(act: ActOneProgress): Boolean = ActOneZone.BURNED_VILLAGE in act.clearedZones

    /** Common becomes uncommon, and the line it already has stays. */
    fun whetted(item: Item, random: Random = Random): Item? {
        if (item.kind != ItemKind.PLAIN || item.lines.size != 1) return null
        return StatRules.filled(item.copy(kind = ItemKind.FINE), item.lines.first().tier, random)
    }

    /** The same stat and the same tier. The highest number is left for a find. */
    fun rolled(line: StatLine, random: Random = Random): StatLine {
        val range = line.stat.range(line.tier)
        val hi = (range.last - 1).coerceAtLeast(range.first)
        val roll = if (hi <= range.first) range.first else range.first + random.nextInt(hi - range.first + 1)
        return line.copy(roll = roll)
    }

    fun fromMelts(openStone: Boolean, openMark: Boolean, melts: Int, random: Random = Random): Pair<Int, Int> {
        var stones = 0
        var marks = 0
        repeat(melts.coerceAtLeast(0)) {
            if (openStone && random.nextFloat() < WHETSTONE_CHANCE) stones++
            if (openMark && random.nextFloat() < MARK_CHANCE) marks++
        }
        return stones to marks
    }
}

package com.example.data.models

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * What the hero is made of. Gear, the tree and his level all give the same stats, so they can be compared.
 * A roll is a whole number of [step]s. [ranges] holds the lowest and highest roll for each tier.
 */
enum class StatId(val title: String, val text: String, val percent: Boolean, val step: Float, val ranges: List<IntRange>) {
    STRENGTH("Strength", "Cleave, Shockwave and Brinehook deal 0.5% more for each point. Quench uses this or Focus, whichever is higher.", false, 1f, listOf(3..8, 5..12, 9..20)),
    FOCUS("Focus", "Bolt and Flame Wave deal 0.4% more for each point, and are ready sooner. Quench uses this or Strength, whichever is higher.", false, 1f, listOf(3..8, 5..12, 9..20)),
    STAMINA("Stamina", "0.5% more life for each point.", false, 1f, listOf(3..8, 5..12, 9..20)),
    RESISTANCE("Resistance", "Blows hurt less. Dangerous places take some of it away.", true, 0.001f, listOf(20..60, 40..90, 80..160)),
    LEECH("Life leech", "Life back each second while your blows land.", true, 0.0001f, listOf(10..20, 10..30, 10..50)),
    CRIT("Crit chance", "The chance that a blow or a quench deals 80% more.", true, 0.001f, listOf(10..40, 10..60, 10..100)),
    HEAT("Heat gain", "Your blows heat the blade faster.", true, 0.001f, listOf(10..30, 10..40, 20..60));

    fun range(tier: Int): IntRange = ranges[(tier - 1).coerceIn(0, ranges.size - 1)]
    fun value(roll: Int): Float = roll * step

    /** "7" for points, "7%" or "0.2%" for shares. */
    fun show(value: Float): String {
        if (!percent) return value.roundToInt().toString()
        // Leech is small, so it needs one more figure
        val fine = if (this == LEECH) 100 else 10
        val n = (value * 100f * fine).roundToInt()
        val rest = (n % fine).toString().padStart(if (fine == 100) 2 else 1, '0').trimEnd('0')
        return "${n / fine}${if (rest.isEmpty()) "" else ".$rest"}%"
    }
}

/** One random line on an item. The tier is kept, so the item always shows the range it was rolled in. */
data class StatLine(val stat: StatId, val tier: Int, val roll: Int) {
    val value: Float get() = stat.value(roll)
    val perfect: Boolean get() = roll >= stat.range(tier).last
}

/** The sum of level, gear and tree. */
data class HeroStats(
    val strength: Float = 0f, val focus: Float = 0f, val stamina: Float = 0f,
    val resistance: Float = 0f, val leech: Float = 0f, val crit: Float = 0f, val heat: Float = 0f
) {
    operator fun plus(o: HeroStats) = HeroStats(
        strength + o.strength, focus + o.focus, stamina + o.stamina, resistance + o.resistance, leech + o.leech, crit + o.crit, heat + o.heat
    )
    operator fun get(s: StatId): Float = when (s) {
        StatId.STRENGTH -> strength
        StatId.FOCUS -> focus
        StatId.STAMINA -> stamina
        StatId.RESISTANCE -> resistance
        StatId.LEECH -> leech
        StatId.CRIT -> crit
        StatId.HEAT -> heat
    }
}

/** How stats are rolled and what they do. Written up in docs/GAME_PLAN.md. */
object StatRules {
    const val PER_STRENGTH = 0.005f
    const val PER_FOCUS = 0.004f
    const val PER_STAMINA = 0.005f
    /** More Strength or Focus than this does nothing more. */
    const val MAX_POWER = 160f
    const val MAX_CRIT = 0.5f
    const val MAX_HEAT = 0.6f
    const val MAX_RESISTANCE = 0.6f
    const val MIN_RESISTANCE = -0.5f
    const val MAX_LEECH = 0.012f
    const val MAX_COOLDOWN = 0.25f
    const val HALF_WAY = 300f
    /** Leech works this long after a blow has landed. */
    const val LEECH_SECONDS = 1.5f
    /** One line in about thirty is as good as it can be. */
    const val PERFECT_CHANCE = 0.03f
    const val TOP_TIER = 3

    /** What each place on the body can carry. */
    val pools: Map<EquipmentSlot, List<StatId>> = mapOf(
        EquipmentSlot.WEAPON to listOf(StatId.STRENGTH, StatId.FOCUS, StatId.CRIT, StatId.LEECH, StatId.HEAT),
        EquipmentSlot.GLOVES to listOf(StatId.STRENGTH, StatId.FOCUS, StatId.CRIT, StatId.LEECH),
        EquipmentSlot.CUIRASS to listOf(StatId.STAMINA, StatId.RESISTANCE, StatId.STRENGTH, StatId.FOCUS),
        EquipmentSlot.AMULET to listOf(StatId.FOCUS, StatId.HEAT, StatId.STAMINA, StatId.RESISTANCE),
        EquipmentSlot.BOOTS to listOf(StatId.STAMINA, StatId.RESISTANCE, StatId.HEAT, StatId.LEECH),
        EquipmentSlot.HELMET to listOf(StatId.RESISTANCE, StatId.STAMINA, StatId.FOCUS, StatId.HEAT),
        EquipmentSlot.RING to listOf(StatId.CRIT, StatId.LEECH, StatId.STRENGTH, StatId.FOCUS, StatId.HEAT)
    )

    fun linesFor(kind: ItemKind): Int = when (kind) {
        ItemKind.PLAIN -> 1
        ItemKind.FINE, ItemKind.MARKED -> 2
        ItemKind.LIVING, ItemKind.LEGENDARY, ItemKind.UNIQUE -> 3
    }

    fun rollLine(stat: StatId, tier: Int, random: Random = Random): StatLine {
        val r = stat.range(tier)
        return StatLine(stat, tier, if (random.nextFloat() < PERFECT_CHANCE) r.last else r.first + random.nextInt(r.last - r.first))
    }

    /** Gives an item the lines it lacks. The lines it already has never change, and no stat comes twice. */
    fun filled(item: Item, tier: Int, random: Random = Random): Item {
        val lines = item.lines.toMutableList()
        val left = (pools.getValue(item.slot) - lines.map { it.stat }.toSet()).toMutableList()
        while (lines.size < linesFor(item.kind) && left.isNotEmpty()) {
            val stat = left.removeAt(random.nextInt(left.size))
            lines.add(rollLine(stat, tier, random))
        }
        return if (lines.size == item.lines.size) item else item.copy(lines = lines)
    }

    /** Items from before stats get theirs from their own name, so loading twice gives the same lines. */
    fun aged(item: Item): Item = filled(item, 1, Random(item.id.hashCode()))

    // --- Where the stats come from ---
    fun ofLevel(level: Int): HeroStats = (level - 1).coerceAtLeast(0).toFloat().let { HeroStats(strength = it, focus = it, stamina = it) }

    fun ofGear(items: Collection<Item>): HeroStats {
        fun sum(s: StatId) = items.sumOf { i -> i.lines.filter { it.stat == s }.sumOf { it.roll } } * s.step
        return HeroStats(sum(StatId.STRENGTH), sum(StatId.FOCUS), sum(StatId.STAMINA), sum(StatId.RESISTANCE), sum(StatId.LEECH), sum(StatId.CRIT), sum(StatId.HEAT))
    }

    fun ofTree(t: TreeGain): HeroStats =
        HeroStats(t.strength.toFloat(), t.focus.toFloat(), t.stamina.toFloat(), t.resistance, crit = t.crit, heat = t.heat)

    // --- What they do ---
    fun blows(s: HeroStats): Float = 1f + s.strength.coerceAtMost(MAX_POWER) * PER_STRENGTH
    fun spells(s: HeroStats): Float = 1f + s.focus.coerceAtMost(MAX_POWER) * PER_FOCUS
    /** The quench asks both and takes the stronger, so a hero of fire and bolts has a real one too. */
    fun quench(s: HeroStats): Float = 1f + maxOf(s.strength, s.focus).coerceAtMost(MAX_POWER) * PER_STRENGTH
    /** What the quench gains over a blow, which already carries the Strength. */
    fun quenchEdge(s: HeroStats): Float = quench(s) / blows(s)
    fun life(s: HeroStats): Float = 1f + s.stamina * PER_STAMINA
    fun crit(base: Float, s: HeroStats): Float = (base + s.crit).coerceAtMost(MAX_CRIT)
    fun heat(s: HeroStats): Float = 1f + s.heat.coerceAtMost(MAX_HEAT)
    fun leech(s: HeroStats): Float = s.leech.coerceAtMost(MAX_LEECH)

    /** Each point helps a little less than the one before. Only Bolt and Flame Wave: on the others it would break the game. */
    fun cooldownCut(s: HeroStats, gems: Float = 0f): Float = (s.focus / (s.focus + HALF_WAY) + gems).coerceIn(0f, MAX_COOLDOWN)

    /** What is left of the resistance where the hero stands. */
    fun shield(p: ArenaPlayer): Float = (p.stats.resistance - p.pressure).coerceIn(MIN_RESISTANCE, MAX_RESISTANCE)
}

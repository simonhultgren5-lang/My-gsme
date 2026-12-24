package com.example.data.models

import kotlin.random.Random

/**
 * Passive gems: one random stat each, found in the zones. They take the same places as support gems, so every place is a choice.
 * [ranges] holds the lowest and highest roll for common, uncommon, rare and epic, in steps of the stat.
 */
enum class PassiveId(val title: String, val stat: StatId?, val text: String, val ranges: List<IntRange>) {
    STRENGTH("Strength", StatId.STRENGTH, "Cleave and Quench hit harder.", listOf(2..4, 4..7, 6..10, 9..14)),
    FOCUS("Focus", StatId.FOCUS, "Spells hit harder and are ready sooner.", listOf(2..4, 4..7, 6..10, 9..14)),
    STAMINA("Stamina", StatId.STAMINA, "More life.", listOf(2..4, 4..7, 6..10, 9..14)),
    CRIT("Crit chance", StatId.CRIT, "More blows deal 80% more.", listOf(5..10, 10..15, 15..25, 20..35)),
    RESISTANCE("Resistance", StatId.RESISTANCE, "Blows hurt less.", listOf(10..20, 20..30, 30..50, 40..70)),
    LEECH("Life leech", StatId.LEECH, "Life back while your blows land.", listOf(3..6, 6..10, 10..16, 14..24)),
    HEAT("Heat gain", StatId.HEAT, "Your blows heat the blade faster.", listOf(10..20, 20..30, 30..50, 40..70)),
    /** The only one that works on a single ability: the one it lies with. */
    COOLDOWN("Cooldown", null, "Only the ability it lies with is ready sooner.", listOf(10..15, 15..20, 20..30, 30..40));

    val step: Float get() = stat?.step ?: 0.001f
    fun range(kind: ItemKind): IntRange = ranges[kind.ordinal.coerceIn(0, ranges.size - 1)]
    fun show(roll: Int): String = (stat ?: StatId.CRIT).show(roll * step)
}

data class PassiveGem(val id: String, val type: PassiveId, val kind: ItemKind, val roll: Int) {
    val value: Float get() = roll * type.step
    val perfect: Boolean get() = roll >= type.range(kind).last
    val icon: String get() = "pg_" + type.name.lowercase()
    val name: String get() = "${type.title} gem"
}

object PassiveGems {
    /** Loose ones he can carry. When there is no room the poorest melts by itself, and he gets the shards. */
    const val MAX_LOOSE = 40
    /** Two lie in every zone, and sometimes a third. */
    const val EXTRA_CHANCE = 0.4f
    val TOP = ItemKind.LIVING

    /** The places on the body. Dash takes no supports, but passive gems fit there. */
    val PLACES: List<String> = SkillGemId.entries.map { it.name } + "DASH"

    fun fits(place: String, type: PassiveId): Boolean =
        place in PLACES && (type != PassiveId.COOLDOWN || SkillGemId.entries.firstOrNull { it.name == place }?.let { GemTag.SPELL in it.tags } == true)

    fun sockets(place: String, level: Int): Int = if (place != "DASH") GemRules.supportSockets(level) else if (level >= 12) 2 else if (level >= 4) 1 else 0

    /** The places there are now. Dash lies in the cuirass until a fourth ability takes it. */
    fun open(g: GemLoadout): List<String> = g.skills.map { it.name } + if (g.skills.size < GemRules.MAX_SKILL_SLOTS) listOf("DASH") else emptyList()

    fun melt(kind: ItemKind): Int = kind.melt / 2 + 1

    /** Legendary and unique gems belong to the endgame and are not built yet. */
    fun grade(act: Int, random: Random = Random): ItemKind = LootRules.grade(act, good = false, random).let { if (it > TOP) TOP else it }

    fun roll(act: Int, random: Random = Random): PassiveGem = roll(PassiveId.entries.random(random), grade(act, random), random)

    fun roll(type: PassiveId, kind: ItemKind, random: Random = Random): PassiveGem {
        val r = type.range(kind)
        return PassiveGem(ItemRules.newId(), type, kind, if (random.nextFloat() < StatRules.PERFECT_CHANCE) r.last else r.first + random.nextInt(r.last - r.first))
    }

    /** What all placed gems give the hero. */
    fun stats(g: GemLoadout): HeroStats {
        val on = g.placed.values.flatten().toSet()
        val gems = g.passives.filter { it.id in on }
        fun sum(s: StatId) = gems.filter { it.type.stat == s }.sumOf { it.roll } * s.step
        return HeroStats(sum(StatId.STRENGTH), sum(StatId.FOCUS), sum(StatId.STAMINA), sum(StatId.RESISTANCE), sum(StatId.LEECH), sum(StatId.CRIT), sum(StatId.HEAT))
    }

    fun loose(g: GemLoadout): List<PassiveGem> = g.placed.values.flatten().toSet().let { on -> g.passives.filter { it.id !in on } }

    /** Puts a gem in a place, or takes it out. It moves from where it lay. */
    fun toggle(g: GemLoadout, place: String, id: String, level: Int): GemLoadout {
        val gem = g.passives.firstOrNull { it.id == id } ?: return g
        val here = g.placed[place].orEmpty()
        if (id in here) return g.copy(placed = g.placed + (place to here - id))
        if (place !in open(g) || !fits(place, gem.type) || used(g, place) >= sockets(place, level)) return g
        val moved = g.placed.mapValues { it.value - id }
        return g.copy(placed = moved + (place to moved[place].orEmpty() + id))
    }

    fun used(g: GemLoadout, place: String): Int =
        g.placed[place].orEmpty().size + (SkillGemId.entries.firstOrNull { it.name == place }?.let { g.supportsOf(it).size } ?: 0)

    /** New gems into the pouch. Returns the shards for those there was no room for. */
    fun add(g: GemLoadout, found: List<PassiveGem>): Pair<GemLoadout, Int> {
        val all = found + g.passives
        val gone = loose(g.copy(passives = all)).sortedWith(compareByDescending<PassiveGem> { it.kind }.thenByDescending { it.roll.toFloat() / it.type.range(it.kind).last }).drop(MAX_LOOSE)
        return g.copy(passives = all - gone.toSet()) to gone.sumOf { melt(it.kind) }
    }

    /** Only places that exist, with gems that fit and room beside the supports. */
    fun clean(start: GemLoadout, level: Int): GemLoadout {
        // A fourth ability in the cuirass takes over what lay with Dash
        val fourth = start.skills.getOrNull(GemRules.MAX_SKILL_SLOTS - 1)?.name
        val g = if (fourth == null || start.placed["DASH"].isNullOrEmpty()) start
            else start.copy(placed = start.placed - "DASH" + (fourth to start.placed[fourth].orEmpty() + start.placed["DASH"].orEmpty()))
        val here = open(g)
        val seen = mutableSetOf<String>()
        val placed = PLACES.filter { it in here }.associateWith { place ->
            val room = sockets(place, level) - used(g.copy(placed = emptyMap()), place)
            g.placed[place].orEmpty().filter { id -> g.passives.any { it.id == id && fits(place, it.type) } && seen.add(id) }.take(room.coerceAtLeast(0))
        }.filterValues { it.isNotEmpty() }
        return g.copy(passives = g.passives.distinctBy { it.id }, placed = placed)
    }
}

/** What a better copy of a support gem does. The first number is what every gem did before there were grades. */
object SupportGrades {
    private val table: Map<SupportGemId, List<Float>> = mapOf(
        SupportGemId.KINDLE to listOf(0.60f, 0.66f, 0.72f, 0.80f),
        SupportGemId.SPLIT to listOf(0.75f, 0.77f, 0.79f, 0.82f),
        SupportGemId.ECHO to listOf(0.45f, 0.48f, 0.52f, 0.56f),
        SupportGemId.WIDEN to listOf(1.35f, 1.38f, 1.41f, 1.45f),
        SupportGemId.CHAIN to listOf(0.60f, 0.63f, 0.66f, 0.70f),
        SupportGemId.BACKDRAFT to listOf(0.60f, 0.66f, 0.72f, 0.80f),
        SupportGemId.HOMEWARD to listOf(0.60f, 0.64f, 0.68f, 0.74f),
        SupportGemId.AFTERGLOW to listOf(0.45f, 0.48f, 0.52f, 0.56f),
        SupportGemId.COLD_CORE to listOf(1.50f, 1.55f, 1.60f, 1.70f),
        SupportGemId.FORCE to listOf(1.30f, 1.26f, 1.22f, 1.16f),
        SupportGemId.SWIFT to listOf(1.25f, 1.21f, 1.17f, 1.12f),
        SupportGemId.CHILL to listOf(2.0f, 2.3f, 2.6f, 3.0f)
    )

    fun value(gem: SupportGemId, kind: ItemKind): Float = table.getValue(gem).let { it[kind.ordinal.coerceIn(0, it.size - 1)] }

    private fun pc(v: Float): String = "${kotlin.math.round(v * 100f).toInt()}%"

    fun text(gem: SupportGemId, kind: ItemKind): String {
        val v = value(gem, kind)
        return when (gem) {
            SupportGemId.KINDLE -> "Hits set enemies on fire for ${pc(v)} of the damage over 3 seconds."
            SupportGemId.SPLIT -> "Fires 2 more projectiles. Each deals ${pc(1f - v)} less damage."
            SupportGemId.ECHO -> "The skill repeats once by itself for ${pc(v)} of the damage."
            SupportGemId.WIDEN -> "${pc(v - 1f)} larger area."
            SupportGemId.CHAIN -> "Jumps to 2 more enemies. Each jump deals ${pc(1f - v)} less damage."
            SupportGemId.BACKDRAFT -> "Also strikes behind you for ${pc(v)} of the damage."
            SupportGemId.HOMEWARD -> "Flies back to you and hits again for ${pc(v)} of the damage."
            SupportGemId.AFTERGLOW -> "Your quench repeats this skill for ${pc(v)} of the damage, if you used it last."
            SupportGemId.COLD_CORE -> "Always acts as if your blade is cold. Gives ${pc(v - 1f)} more heat, but never white."
            SupportGemId.FORCE -> "Its hits stop the blow of every enemy but the Warden. ${pc(v - 1f)} longer cooldown."
            SupportGemId.SWIFT -> "A kill makes the skill ready at once. Otherwise ${pc(v - 1f)} longer cooldown."
            SupportGemId.CHILL -> "Hits slow enemies for ${kotlin.math.round(v * 10f).toInt().let { if (it % 10 == 0) "${it / 10}" else "${it / 10}.${it % 10}" }} seconds."
        }
    }
}

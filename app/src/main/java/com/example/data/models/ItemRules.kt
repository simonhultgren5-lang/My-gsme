package com.example.data.models

import java.util.UUID
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The six grades, weakest first. The names are in every save, so they stay: PLAIN is shown as common, MARKED as rare, LIVING as epic.
 * Common and uncommon have only numbers. Rare has a trait, epic a stronger one, legendary two, and a unique has a rule nobody else has.
 */
enum class ItemKind(val label: String, val rarity: RarityTier, val more: Float, val melt: Int) {
    PLAIN("Common", RarityTier.COMMON, 1f, 3),
    FINE("Uncommon", RarityTier.MAGIC, 1f, 5),
    MARKED("Rare", RarityTier.RARE, 1f, 10),
    LIVING("Epic", RarityTier.UNIQUE, 1.05f, 25),
    LEGENDARY("Legendary", RarityTier.MYTHIC, 1.10f, 60),
    UNIQUE("Unique", RarityTier.MYTHIC, 1.05f, 60);

    /** Whether it carries a trait at all. */
    val marked: Boolean get() = this >= MARKED
}

/** One number, one trait and random stat lines. The number is never stored: it follows the hero's level, so an item never gets too old. */
data class Item(
    val id: String,
    val slot: EquipmentSlot,
    val kind: ItemKind = ItemKind.PLAIN,
    val trait: TraitId? = null,
    val quality: Int = 0,
    val look: Int = 1,
    val locked: Boolean = false,
    val lines: List<StatLine> = emptyList(),
    /** The second trait of a legendary item. */
    val also: TraitId? = null
) {
    /** Has the stronger form of its trait. */
    val living: Boolean get() = kind >= ItemKind.LIVING
    val icon: String get() = if (kind == ItemKind.UNIQUE && trait != null) trait.name.lowercase() else "${slot.name.lowercase()}_$look"
    val name: String
        get() {
            val base = ItemRules.looks.getValue(slot)[look - 1]
            return when {
                trait == null -> if (kind == ItemKind.FINE) "Tempered $base" else "Plain $base"
                kind == ItemKind.UNIQUE -> trait.title
                also != null -> "$base of ${trait.title} and ${also.title}"
                living -> "Living $base of ${trait.title}"
                else -> "$base of ${trait.title}"
            }
        }
}

/** A trait item waiting to be chosen. Items with the same pair number exclude each other. */
data class PendingChoice(val item: Item, val pair: Int)

object ItemRules {
    const val MAX_QUALITY = 3
    const val MELT_SHARDS = 10

    /** The pictures of each slot, in the order of the icon keys. The number is in every save, so new ones only come last. */
    val looks: Map<EquipmentSlot, List<String>> = mapOf(
        EquipmentSlot.WEAPON to listOf("Blade", "Axe", "Hammer", "Cleaver", "Broadaxe", "Sabre", "Twin Axe", "Maul", "Ember Blade"),
        EquipmentSlot.GLOVES to listOf("Wraps", "Grips", "Gauntlets", "Mitts", "Studded Grips", "Chain Gloves", "Ember Gauntlets"),
        EquipmentSlot.CUIRASS to listOf("Vest", "Mail", "Plate", "Apron", "Coat", "Jerkin", "Ember Plate"),
        EquipmentSlot.AMULET to listOf("Pendant", "Charm", "Locket", "Loop", "Seal", "Cog", "Glass", "Rune", "Ember Sun"),
        EquipmentSlot.BOOTS to listOf("Boots", "Ironshoes", "Low Boots", "Tall Boots", "Strapped Boots", "Chain Boots", "Greaves", "Ember Greaves"),
        EquipmentSlot.HELMET to listOf("Hood", "Visor", "Kettle Hat", "Smith's Mask", "Miner's Cap", "Rope Coif", "Bell Helm", "Ember Helm"),
        EquipmentSlot.RING to listOf("Nail Ring", "Seal Ring", "Rivet Band", "Chain Ring", "Salt Ring", "Square Nut", "Clapper Ring", "Ember Ring")
    )

    /** The one look of each place that glows. Only legendary items have it. */
    val glows: Map<EquipmentSlot, Int> = mapOf(EquipmentSlot.WEAPON to 9, EquipmentSlot.GLOVES to 7, EquipmentSlot.CUIRASS to 7, EquipmentSlot.AMULET to 9, EquipmentSlot.BOOTS to 8, EquipmentSlot.HELMET to 8, EquipmentSlot.RING to 8)

    /** What the hero is seen holding: 1 a blade, 2 an axe, 3 a hammer. */
    private val held = listOf(1, 2, 3, 1, 2, 1, 2, 3, 1)
    /** What he is seen wearing on his chest: one of the three figures there are. */
    private val dressed = listOf(1, 2, 3, 1, 1, 1, 3)
    fun arms(item: Item?): Int = item?.let { held.getOrNull(it.look - 1) } ?: 1
    fun body(item: Item?): Int = item?.let { dressed.getOrNull(it.look - 1) } ?: 1

    /** A picture for a new item. A sledge is always a hammer, and nothing else is one. */
    fun someLook(slot: EquipmentSlot, kind: ItemKind, trait: TraitId?, random: Random): Int {
        val plain = (1..looks.getValue(slot).size) - glows.getValue(slot)
        return when {
            trait == TraitId.SLEDGE_RHYTHM -> plain.filter { held[it - 1] == 3 }.random(random)
            kind == ItemKind.LEGENDARY -> glows.getValue(slot)
            slot == EquipmentSlot.WEAPON -> plain.filter { held[it - 1] != 3 }.random(random)
            else -> plain.random(random)
        }
    }

    fun newId(): String = UUID.randomUUID().toString()

    /** The first weapon is the same for everyone. */
    fun plainWeapon(): Item = Item(newId(), EquipmentSlot.WEAPON, lines = listOf(StatLine(StatId.STRENGTH, 1, 3)))

    /** Weapon: damage. Gloves: attack speed %. Cuirass: health. Amulet: quench power %. Boots: walking speed %, the same at every level. */
    fun number(slot: EquipmentSlot, quality: Int, level: Int): Int = when (slot) {
        EquipmentSlot.WEAPON -> 20.5f * LootBalanceConfig.weaponLevelScale(level) * (1f + 0.06f * quality)
        EquipmentSlot.GLOVES -> 8f + level * 0.5f + 2f * quality
        EquipmentSlot.CUIRASS -> (24f + 4f * (level - 1)) * (1f + 0.10f * quality)
        EquipmentSlot.AMULET -> 12f + level + 3f * quality
        EquipmentSlot.BOOTS -> 4f + quality
        EquipmentSlot.HELMET, EquipmentSlot.RING -> 3f + quality
    }.roundToInt()

    fun number(item: Item?, level: Int): Int = if (item == null) 0 else (number(item.slot, item.quality, level) * item.kind.more).roundToInt()

    fun label(slot: EquipmentSlot): String = when (slot) {
        EquipmentSlot.WEAPON -> "Damage"
        EquipmentSlot.GLOVES -> "Attack speed"
        EquipmentSlot.CUIRASS -> "Health"
        EquipmentSlot.AMULET -> "Quench power"
        EquipmentSlot.BOOTS -> "Walking speed"
        EquipmentSlot.HELMET -> "Resistance"
        EquipmentSlot.RING -> "All damage"
    }

    fun text(item: Item, level: Int): String = when (item.slot) {
        EquipmentSlot.WEAPON -> "${number(item, level)}"
        EquipmentSlot.CUIRASS -> "+${number(item, level)}"
        else -> "+${number(item, level)}%"
    }

    /** What is worn after putting this on, and what comes off. */
    fun wear(worn: Map<EquipmentSlot, Item>, item: Item): Pair<Map<EquipmentSlot, Item>, List<Item>> {
        val off = worn.values.filter { it.slot == item.slot }
        return (worn.filterValues { it !in off } + (item.slot to item)) to off
    }

    /** Unlocked items nobody would miss: plain steel no better than what is worn, and weaker copies of a trait. Legendary and unique ones are never among them. */
    fun spareCopies(worn: Collection<Item>, bag: List<Item>): List<Item> {
        val best = (worn + bag).filter { it.trait != null }.groupBy { it.trait }.mapValues { (_, same) ->
            // On a tie the worn one counts as the best, then a locked one
            same.sortedWith(compareByDescending<Item> { it.kind }.thenByDescending { it.quality }.thenByDescending { it in worn }.thenByDescending { it.locked }).first().id
        }
        val wearing = worn.associateBy { it.slot }
        return bag.filter { !it.locked && it.kind <= ItemKind.LIVING && if (it.trait != null) best[it.trait] != it.id else wearing[it.slot]?.let { w -> w.kind >= it.kind && w.quality >= it.quality } == true }
    }
}

package com.example.data.models

import kotlin.random.Random

/** One thing in Bram's pack. The price follows from the item, so it is never saved. */
data class StockItem(val item: Item, val special: Boolean = false) {
    val price: Int get() = ShopRules.price(item, special)
}

/**
 * Hilda's forge and Bram's shop. Everything is known before the player pays: nothing here can fail or be rolled again.
 * How much a zone pays, and why the prices are what they are, is written in docs/KNOWLEDGE.md, section 4c.
 */
object ShopRules {
    /** Found items go up to ItemRules.MAX_QUALITY. Only Hilda gets them further. */
    const val MAX_STEP = 5
    const val STEP_PRICE = 70
    const val STEP_PRICE_MORE = 35
    const val TRAIT_PRICE = 180
    const val GOODS_PRICE = 130
    const val GOODS_PRICE_MORE = 20
    const val SPECIAL_MORE = 60
    /** From this level on Bram's ordinary goods are one step better. */
    const val BETTER_GOODS_LEVEL = 6

    fun merchantOpen(act: ActOneProgress): Boolean = ActOneZone.ASHFORD_FIELDS in act.clearedZones
    fun forgeOpen(act: ActOneProgress): Boolean = ActOneZone.OLD_MINE in act.clearedZones

    // --- Hilda ---

    /** The price of the next step, or null when the item is as strong as it gets. */
    fun stepPrice(item: Item): Int? = if (item.quality >= MAX_STEP) null else STEP_PRICE + STEP_PRICE_MORE * item.quality

    fun stronger(item: Item): Item = item.copy(quality = (item.quality + 1).coerceAtMost(MAX_STEP))

    /** The traits this item could have instead. A Plain item can get either trait of its slot. */
    fun otherTraits(item: Item): List<TraitId> = if (item.kind == ItemKind.UNIQUE) emptyList() else TraitId.entries.filter { !it.unique && it.slot == item.slot && it != item.trait && it != item.also }

    /** The same item with another trait. Strength, lock and Living stay. */
    fun withTrait(item: Item, trait: TraitId): Item = StatRules.aged(item.copy(
        trait = trait,
        kind = if (!item.kind.marked) ItemKind.MARKED else item.kind,
        // A sledge is always a hammer, and no other weapon is
        look = if (trait == TraitId.SLEDGE_RHYTHM) (if (ItemRules.arms(item) == 3) item.look else 3) else if (trait.slot == EquipmentSlot.WEAPON && ItemRules.arms(item) == 3) 1 else item.look
    ))

    // --- Bram ---

    fun price(item: Item, special: Boolean): Int = GOODS_PRICE + GOODS_PRICE_MORE * item.quality + if (special) SPECIAL_MORE else 0

    /**
     * One item for each slot. The special one comes first: as strong as a find can be, with a trait that is new to the hero
     * while there are any. The others avoid the trait he already wears there. Living items only come from the Warden.
     */
    fun stock(level: Int, found: Set<TraitId>, worn: Map<EquipmentSlot, Item>, random: Random = Random, act: Int = 1): List<StockItem> {
        val wearing = worn.values.mapNotNull { it.trait }.toSet()
        val tier = LootRules.tier(act)
        // What belongs to later acts must be found there first
        val sold = TraitId.entries.filter { !it.unique && (it.act == 1 || it in found) }
        val star = (TraitId.common - found).ifEmpty { sold - wearing }.ifEmpty { sold }.random(random)
        val better = if (level >= BETTER_GOODS_LEVEL) 1 else 0
        val rest = (EquipmentSlot.entries - star.slot).filter { slot -> sold.any { it.slot == slot } }.map { slot ->
            // Act 1 has one trait for each place, so there the choice is between two finds of the same kind
            val trait = sold.filter { it.slot == slot }.let { all -> (all - wearing).ifEmpty { all } }.random(random)
            StockItem(LootRules.roll(trait, random = random, tier = tier).copy(quality = better + random.nextInt(2)))
        }
        return listOf(StockItem(LootRules.roll(star, random = random, tier = tier).copy(quality = ItemRules.MAX_QUALITY), special = true)) + rest
    }
}

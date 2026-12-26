package com.example.data.models

/** The vault in Ashford: four shelves that only the hero touches. Nothing in it is ever melted or sold by a shortcut. */
object VaultRules {
    const val SHELVES = 4
    const val PLACES = 40
    /** What the bag holds. The rest goes home to the vault by itself, so nothing is ever lost. */
    const val BAG = 40

    fun shelves(v: List<List<Item>>): List<List<Item>> = List(SHELVES) { v.getOrElse(it) { emptyList() } }

    fun store(s: ArenaState, id: String, shelf: Int): ArenaState {
        val item = s.backpack.firstOrNull { it.id == id } ?: return s
        val v = shelves(s.vault)
        if (shelf !in v.indices || v[shelf].size >= PLACES) return s
        return s.copy(backpack = s.backpack - item, vault = v.mapIndexed { i, l -> if (i == shelf) listOf(item) + l else l })
    }

    fun fetch(s: ArenaState, id: String): ArenaState {
        val v = shelves(s.vault)
        val item = v.flatten().firstOrNull { it.id == id } ?: return s
        if (s.backpack.size >= BAG) return s
        return s.copy(backpack = listOf(item) + s.backpack, vault = v.map { it - item })
    }

    /** Moves one item to another shelf. */
    fun move(s: ArenaState, id: String, shelf: Int): ArenaState {
        val v = shelves(s.vault)
        val item = v.flatten().firstOrNull { it.id == id } ?: return s
        if (shelf !in v.indices || item in v[shelf] || v[shelf].size >= PLACES) return s
        return s.copy(vault = v.mapIndexed { i, l -> if (i == shelf) listOf(item) + l else l - item })
    }

    fun storeAll(s: ArenaState, shelf: Int): ArenaState = s.backpack.map { it.id }.fold(s) { q, id -> store(q, id, shelf) }

    /** Best kind first, then by slot, then the strongest. */
    fun sorted(items: List<Item>): List<Item> =
        items.sortedWith(compareByDescending<Item> { it.kind.rarity.ordinal }.thenBy { it.slot.ordinal }.thenByDescending { it.quality }.thenBy { it.trait?.ordinal ?: -1 })

    fun sort(s: ArenaState, shelf: Int): ArenaState = s.copy(vault = shelves(s.vault).mapIndexed { i, l -> if (i == shelf) sorted(l) else l })

    /** A bag that is too full sends its oldest things home. If the vault is full too, they stay in the bag. */
    fun settle(bag: List<Item>, vault: List<List<Item>>): Pair<List<Item>, List<List<Item>>> {
        if (bag.size <= BAG) return bag to vault
        val v = shelves(vault).map { it.toMutableList() }
        val left = bag.take(BAG).toMutableList()
        for (item in bag.drop(BAG)) (v.firstOrNull { it.size < PLACES } ?: left).add(item)
        return left to v
    }
}

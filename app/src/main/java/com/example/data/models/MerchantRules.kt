package com.example.data.models

import com.example.data.repository.GrindSimulatorEngine

/** The merchant sells basic gear for shards. New goods arrive after every zone. */
object MerchantRules {
    const val STOCK_SIZE = 4

    fun price(item: LootItem): Int = 20 + item.itemLevel * 4 + if (item.rarity >= RarityTier.MAGIC) 25 else 0

    fun stock(heroLevel: Int): List<LootItem> =
        EquipmentSlot.entries.shuffled().take(STOCK_SIZE).mapIndexed { i, slot ->
            GrindSimulatorEngine.rollSpecific(if (i < 2) RarityTier.MAGIC else RarityTier.COMMON, slot, heroLevel)
        }
}

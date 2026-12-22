package com.example.data.models

import com.example.data.repository.GrindSimulatorEngine
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * M8: Three dark-fantasy dungeons with distinct visual themes, scaling modifiers,
 * and favored Legendary drop tables.
 */
enum class ArenaDungeon(
    val displayName: String,
    val shortName: String,
    val description: String,
    val floorHex: Long,
    val floorCenterHex: Long,
    val accentHex: Long,
    val secondaryHex: Long,
    val enemyHpMult: Float,
    val magicFindBonus: Float,
    val shardMult: Float,
    val favoredLegendaries: List<LegendaryId>
) {
    MOLTEN_FOUNDRY(
        displayName = "Molten Foundry",
        shortName = "Foundry",
        description = "Balanced molten arena. Favors Magma Reaver drops.",
        floorHex = 0xFF181C2A,
        floorCenterHex = 0xFF282230,
        accentHex = 0xFFFF8A2B,
        secondaryHex = 0xFFFFB347,
        enemyHpMult = 1.0f,
        magicFindBonus = 0f,
        shardMult = 1.0f,
        favoredLegendaries = listOf(LegendaryId.MAGMA_REAVER)
    ),
    FROSTSPIRE_SANCTUM(
        displayName = "Frostspire Sanctum",
        shortName = "Frostspire",
        description = "Chilled stronghold (+20% Magic Find). Favors Frostbound Heart & Stormkeeper.",
        floorHex = 0xFF131D2C,
        floorCenterHex = 0xFF1B3046,
        accentHex = 0xFF4CC9FF,
        secondaryHex = 0xFF2CE5F5,
        enemyHpMult = 1.18f,
        magicFindBonus = 20f,
        shardMult = 1.25f,
        favoredLegendaries = listOf(LegendaryId.FROSTBOUND_HEART, LegendaryId.STORMKEEPER)
    ),
    ABYSSAL_CRYPT(
        displayName = "Abyssal Crypt",
        shortName = "Crypt",
        description = "Dangerous void vault (+40% Magic Find, +50% Shards). Favors Voidcaller & Bloodforged Crown.",
        floorHex = 0xFF171326,
        floorCenterHex = 0xFF2A1D42,
        accentHex = 0xFFA77BFF,
        secondaryHex = 0xFFFF4B62,
        enemyHpMult = 1.38f,
        magicFindBonus = 40f,
        shardMult = 1.5f,
        favoredLegendaries = listOf(LegendaryId.VOIDCALLER, LegendaryId.BLOODFORGED_CROWN)
    )
}

/**
 * M8: Centralized crafting costs & deterministic item transformation rules.
 */
object ForgeCrafting {
    const val COST_REFORGE_STATS = 20
    const val COST_TEMPER_LEVEL = 15
    const val COST_UPGRADE_RARITY = 35
    const val COST_CRAFT_SLOT = 40

    /**
     * Re-rolls an item's randomized stats and weapon damage range while preserving
     * rarity, item level, slot, and Legendary identity.
     */
    fun reforge(item: LootItem): LootItem {
        val leg = LegendaryId.fromId(item.legendaryId)
        val rerolled = if (leg != null) {
            GrindSimulatorEngine.rollLegendary(leg, item.itemLevel)
        } else {
            GrindSimulatorEngine.rollSpecific(item.rarity, item.slotType, item.itemLevel)
        }
        return rerolled.copy(
            id = item.id,
            itemLevel = item.itemLevel,
            designNote = "Reforged at anvil. ${rerolled.designNote}"
        )
    }

    /**
     * Tempers an item +3 Item Levels (max 100), scaling its weapon damage range and stats.
     */
    fun temper(item: LootItem): LootItem {
        val newLvl = (item.itemLevel + 3).coerceAtMost(100)
        if (newLvl == item.itemLevel) return item
        val ratio = LootBalanceConfig.weaponLevelScale(newLvl) / LootBalanceConfig.weaponLevelScale(item.itemLevel)
        val statRatio = LootBalanceConfig.primaryStatBase(newLvl) / LootBalanceConfig.primaryStatBase(item.itemLevel)

        val newMin = if (item.isWeapon) (item.weaponMinDamage * ratio).roundToInt().coerceAtLeast(item.weaponMinDamage + 1) else 0
        val newMax = if (item.isWeapon) (item.weaponMaxDamage * ratio).roundToInt().coerceAtLeast(newMin + 4) else 0
        val newStats = CharacterAttributes(
            strength = if (item.stats.strength > 0) (item.stats.strength * statRatio).roundToInt().coerceAtLeast(item.stats.strength + 1) else 0,
            intelligence = if (item.stats.intelligence > 0) (item.stats.intelligence * statRatio).roundToInt().coerceAtLeast(item.stats.intelligence + 1) else 0,
            dexterity = if (item.stats.dexterity > 0) (item.stats.dexterity * statRatio).roundToInt().coerceAtLeast(item.stats.dexterity + 1) else 0,
            vitality = if (item.stats.vitality > 0) (item.stats.vitality * statRatio).roundToInt().coerceAtLeast(item.stats.vitality + 1) else 0,
            haste = if (item.stats.haste > 0) (item.stats.haste * statRatio).roundToInt().coerceAtLeast(item.stats.haste + 1) else 0
        )
        val baseStat = when (item.slotType) {
            EquipmentSlot.WEAPON -> "Damage: $newMin–$newMax"
            else -> item.baseStat
        }
        val powerBoost = ((newLvl - item.itemLevel) * 3) + (if (item.isWeapon) ((newMax - item.weaponMaxDamage) / 2) else 0)
        return item.copy(
            itemLevel = newLvl,
            weaponMinDamage = newMin,
            weaponMaxDamage = newMax,
            stats = newStats,
            baseStat = baseStat,
            itemPower = item.itemPower + powerBoost.coerceAtLeast(2),
            designNote = "Tempered to iLvl $newLvl. ${item.designNote}"
        )
    }

    /**
     * Upgrades item rarity one step up (Common -> Uncommon -> Rare -> Epic).
     * Legendaries remain exclusive to drops/boss rewards.
     */
    fun upgradeRarity(item: LootItem): LootItem? {
        val nextRarity = when (item.rarity) {
            RarityTier.COMMON -> RarityTier.MAGIC
            RarityTier.MAGIC -> RarityTier.RARE
            RarityTier.RARE -> RarityTier.UNIQUE
            RarityTier.UNIQUE, RarityTier.MYTHIC -> return null
        }
        return GrindSimulatorEngine.rollSpecific(nextRarity, item.slotType, item.itemLevel).copy(
            id = item.id,
            designNote = "Upgraded to ${nextRarity.label} at anvil."
        )
    }

    /**
     * Crafts a fresh targeted item for the selected slot (guaranteed Uncommon..Epic).
     */
    fun craftForSlot(slot: EquipmentSlot, playerLevel: Int): LootItem {
        val roll = Random.nextFloat()
        val rarity = when {
            playerLevel <= 10 -> RarityTier.MAGIC
            roll < 0.16f -> RarityTier.UNIQUE
            roll < 0.56f -> RarityTier.RARE
            else -> RarityTier.MAGIC
        }
        return GrindSimulatorEngine.rollSpecific(rarity, slot, playerLevel)
    }
}

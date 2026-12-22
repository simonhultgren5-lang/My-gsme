package com.example.data.models

import kotlin.math.roundToInt

/**
 * Shared equipment slots used across Loot generation, Inventory, Equipment,
 * Save/Load, and Admin tooling.
 */
enum class EquipmentSlot(val label: String, val shortLabel: String) {
    WEAPON("Weapon", "WPN"),
    HELM("Helm", "HLM"),
    CUIRASS("Cuirass", "CHT"),
    GLOVES("Gloves", "GLV"),
    RING("Ring", "RNG"),
    AMULET("Amulet", "AMU");

    companion object {
        fun fromLabel(raw: String): EquipmentSlot = entries.firstOrNull {
            it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
        } ?: WEAPON
    }
}

/**
 * Five core character attributes defined in Shared Gameplay Requirements.
 * - Strength -> Attack Power
 * - Intelligence -> Spellpower
 * - Dexterity -> Critical specialization
 * - Vitality -> Health
 * - Haste -> Attack & cast speed
 */
data class CharacterAttributes(
    val strength: Int = 0,
    val intelligence: Int = 0,
    val dexterity: Int = 0,
    val vitality: Int = 0,
    val haste: Int = 0
) {
    operator fun plus(other: CharacterAttributes): CharacterAttributes = CharacterAttributes(
        strength = strength + other.strength,
        intelligence = intelligence + other.intelligence,
        dexterity = dexterity + other.dexterity,
        vitality = vitality + other.vitality,
        haste = haste + other.haste
    )

    operator fun minus(other: CharacterAttributes): CharacterAttributes = CharacterAttributes(
        strength = strength - other.strength,
        intelligence = intelligence - other.intelligence,
        dexterity = dexterity - other.dexterity,
        vitality = vitality - other.vitality,
        haste = haste - other.haste
    )

    fun isEmpty(): Boolean =
        strength == 0 && intelligence == 0 && dexterity == 0 && vitality == 0 && haste == 0
}

/**
 * Derived combat stats computed directly from base hero stats, level,
 * equipped items, and active Arena boons.
 */
data class ComputedHeroStats(
    val attributes: CharacterAttributes,
    val weaponMinDamage: Int,
    val weaponMaxDamage: Int,
    val attackPower: Float,
    val spellPower: Float,
    val critChance: Float,
    val critMultiplier: Float,
    val maxHp: Float,
    val attackSpeedMultiplier: Float,
    val activeLegendaries: Set<LegendaryId>
) {
    val weaponDamageText: String get() = "$weaponMinDamage–$weaponMaxDamage"
    val averageWeaponDamage: Float get() = (weaponMinDamage + weaponMaxDamage) * 0.5f
    val hastePercent: Int get() = ((attackSpeedMultiplier - 1f) * 100f).roundToInt()
}

/**
 * Shared Legendary identifiers agreed across gameplay, VFX, and save/load.
 */
enum class LegendaryId(
    val displayName: String,
    val slot: EquipmentSlot,
    val itemSubType: String,
    val effectName: String,
    val effectDescription: String,
    val procChance: Float,
    val accentHex: Long,
    val themeTag: String
) {
    MAGMA_REAVER(
        displayName = "Magma Reaver",
        slot = EquipmentSlot.WEAPON,
        itemSubType = "Two-Handed Magma Axe",
        effectName = "Bladestorm",
        effectDescription = "18% chance on hit to spin for 2.0s, slashing all nearby foes with guaranteed critical hits.",
        procChance = 0.18f,
        accentHex = 0xFFFF6A1A,
        themeTag = "MAGMA"
    ),
    FROSTBOUND_HEART(
        displayName = "Frostbound Heart",
        slot = EquipmentSlot.AMULET,
        itemSubType = "Glacial Relic Amulet",
        effectName = "Glacial Nova",
        effectDescription = "Arcane Bolts chill foes (-45% speed). Every 3rd cast erupts a Frost Nova around you for Spellpower damage.",
        procChance = 1.0f,
        accentHex = 0xFF4CC9FF,
        themeTag = "FROST"
    ),
    VOIDCALLER(
        displayName = "Voidcaller",
        slot = EquipmentSlot.WEAPON,
        itemSubType = "Abyssal Void Runestaff",
        effectName = "Rift Singularity",
        effectDescription = "22% chance on hit to open a Void Rift that pulls nearby enemies inward and deals Spellpower shadow damage.",
        procChance = 0.22f,
        accentHex = 0xFFA77BFF,
        themeTag = "VOID"
    ),
    STORMKEEPER(
        displayName = "Stormkeeper",
        slot = EquipmentSlot.GLOVES,
        itemSubType = "Tempest Conduit Gauntlets",
        effectName = "Chain Tempest",
        effectDescription = "Critical hits chain crackling lightning to up to 3 nearby enemies for 65% hybrid Attack/Spell damage.",
        procChance = 1.0f,
        accentHex = 0xFF2CE5F5,
        themeTag = "STORM"
    ),
    BLOODFORGED_CROWN(
        displayName = "Bloodforged Crown",
        slot = EquipmentSlot.HELM,
        itemSubType = "Crimson War Greathelm",
        effectName = "Crimson Tithe",
        effectDescription = "Restore 4% max HP on crit and 10% on kill. Gain +25% Attack Power while below 55% Health.",
        procChance = 1.0f,
        accentHex = 0xFFFF4B62,
        themeTag = "BLOOD"
    );

    companion object {
        fun fromId(raw: String?): LegendaryId? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }
    }
}

/**
 * Centralized balance constants for loot generation, scaling, and combat formulas.
 * Avoid scattering tuning numbers across screens or engines.
 */
object LootBalanceConfig {
    const val INVENTORY_CAPACITY = 36

    // Attribute -> combat conversion formulas
    const val BASE_STR = 10
    const val BASE_INT = 10
    const val BASE_DEX = 10
    const val BASE_VIT = 12
    const val BASE_HASTE = 8

    const val UNARMED_MIN_DMG = 12
    const val UNARMED_MAX_DMG = 20

    const val ATK_PER_STR = 1.6f
    const val SPELL_PER_INT = 2.4f
    const val BASE_CRIT_CHANCE = 0.08f
    const val CRIT_PER_DEX = 0.0045f
    const val MAX_CRIT_CHANCE = 0.75f
    const val BASE_CRIT_MULT = 1.65f
    const val CRIT_MULT_PER_DEX = 0.012f
    const val BASE_HP = 70f
    const val HP_PER_VIT = 8f
    const val HASTE_PCT_PER_POINT = 0.018f
    const val MAX_ATTACK_SPEED_MULT = 2.6f

    // Rarity stat budgets
    fun rarityBudgetMultiplier(rarity: RarityTier): Float = when (rarity) {
        RarityTier.COMMON -> 0.72f
        RarityTier.MAGIC -> 1.00f
        RarityTier.RARE -> 1.32f
        RarityTier.UNIQUE -> 1.68f
        RarityTier.MYTHIC -> 2.15f
    }

    fun weaponLevelScale(itemLevel: Int): Float = 1f + (itemLevel - 1).coerceAtLeast(0) * 0.068f

    fun primaryStatBase(itemLevel: Int): Float = 3.0f + (itemLevel - 1).coerceAtLeast(0) * 0.58f

    // Legendary combat tuning
    const val BLADESTORM_DURATION_SEC = 2.0f
    const val BLADESTORM_TICK_INTERVAL = 0.22f
    const val BLADESTORM_RADIUS = 0.52f
    const val BLADESTORM_DAMAGE_MULT = 0.92f

    const val FROST_CHILL_DURATION = 2.6f
    const val FROST_CHILL_SLOW_MULT = 0.52f
    const val FROST_NOVA_RADIUS = 0.54f
    const val FROST_NOVA_SPELL_MULT = 1.45f

    const val VOID_RIFT_RADIUS = 0.58f
    const val VOID_RIFT_SPELL_MULT = 1.15f
    const val VOID_RIFT_PULL_SPEED = 0.95f

    const val STORM_CHAIN_RANGE = 0.58f
    const val STORM_CHAIN_MAX_TARGETS = 3
    const val STORM_CHAIN_DMG_MULT = 0.65f

    // Triggered effects need a cooldown, or Bladestorm + chain lightning + crit healing feed each other.
    const val BLADESTORM_COOLDOWN = 6f // counted from the start of the spin
    const val STORM_CHAIN_COOLDOWN = 0.25f
    const val BLOOD_CRIT_HEAL_COOLDOWN = 0.25f
    const val BLOOD_CRIT_HEAL_PCT = 0.04f
    const val BLOOD_KILL_HEAL_PCT = 0.10f
    const val BLOOD_LOW_HP_THRESHOLD = 0.55f
    const val BLOOD_LOW_HP_ATK_MULT = 1.25f

    fun computeHeroStats(
        heroLevel: Int,
        equipped: Map<EquipmentSlot, LootItem>,
        bonusStr: Int = 0,
        bonusInt: Int = 0,
        bonusDex: Int = 0,
        bonusVit: Int = 0,
        bonusHaste: Int = 0,
        bonusCritChance: Float = 0f,
        bonusCritMult: Float = 0f,
        bonusHp: Float = 0f,
        bonusAtkMult: Float = 1f,
        boonCooldownScale: Float = 1f
    ): ComputedHeroStats {
        var totalAttrs = CharacterAttributes(
            strength = BASE_STR + (heroLevel - 1) * 2 + bonusStr,
            intelligence = BASE_INT + (heroLevel - 1) * 2 + bonusInt,
            dexterity = BASE_DEX + (heroLevel - 1) * 2 + bonusDex,
            vitality = BASE_VIT + (heroLevel - 1) * 2 + bonusVit,
            haste = BASE_HASTE + bonusHaste
        )

        val legendaries = mutableSetOf<LegendaryId>()
        equipped.values.forEach { item ->
            totalAttrs += item.stats
            LegendaryId.fromId(item.legendaryId)?.let { legendaries.add(it) }
        }

        val weapon = equipped[EquipmentSlot.WEAPON]
        val wMin = if (weapon != null && weapon.weaponMinDamage > 0) weapon.weaponMinDamage else UNARMED_MIN_DMG + heroLevel
        val wMax = if (weapon != null && weapon.weaponMaxDamage >= wMin) weapon.weaponMaxDamage else UNARMED_MAX_DMG + heroLevel * 2
        val wAvg = (wMin + wMax) * 0.5f

        val rawAtk = (wAvg + totalAttrs.strength * ATK_PER_STR) * bonusAtkMult
        val spellPower = 14f + totalAttrs.intelligence * SPELL_PER_INT
        val critChance = (BASE_CRIT_CHANCE + totalAttrs.dexterity * CRIT_PER_DEX + bonusCritChance).coerceIn(0.05f, MAX_CRIT_CHANCE)
        val critMult = BASE_CRIT_MULT + totalAttrs.dexterity * CRIT_MULT_PER_DEX + bonusCritMult
        val maxHp = BASE_HP + totalAttrs.vitality * HP_PER_VIT + bonusHp
        val hasteSpeed = (1f + totalAttrs.haste * HASTE_PCT_PER_POINT).coerceIn(1f, MAX_ATTACK_SPEED_MULT)
        val effectiveSpeed = (hasteSpeed / boonCooldownScale.coerceAtLeast(0.45f)).coerceIn(1f, 3.0f)

        return ComputedHeroStats(
            attributes = totalAttrs,
            weaponMinDamage = wMin,
            weaponMaxDamage = wMax,
            attackPower = rawAtk,
            spellPower = spellPower,
            critChance = critChance,
            critMultiplier = critMult,
            maxHp = maxHp,
            attackSpeedMultiplier = effectiveSpeed,
            activeLegendaries = legendaries
        )
    }

    private fun expectedHit(level: Int): Float {
        val str = BASE_STR + (level - 1) * 2
        val dex = BASE_DEX + (level - 1) * 2
        val crit = (BASE_CRIT_CHANCE + dex * CRIT_PER_DEX).coerceIn(0.05f, MAX_CRIT_CHANCE)
        val critMult = BASE_CRIT_MULT + dex * CRIT_MULT_PER_DEX
        return (20.48f * weaponLevelScale(level) + str * ATK_PER_STR) * (1f + crit * (critMult - 1f))
    }

    /** Enemy health follows the hero's expected hit, with extra toughness early. */
    fun enemyHpScale(level: Int): Float {
        val l = level.coerceIn(1, 100)
        val early = (1f - (l - 1) / 29f).coerceIn(0f, 1f)
        return expectedHit(l) / expectedHit(1) * (1f + 1.8f * early)
    }

    fun enemyDamageScale(level: Int): Float = (166f + 16f * (level.coerceIn(1, 100) - 1)) / 166f

    fun extraEnemiesPerWave(level: Int): Int = ((level - 1) / 2).coerceIn(0, 30)

    fun spawnDelay(level: Int): Float = (0.72f - level * 0.012f).coerceAtLeast(0.15f)
}

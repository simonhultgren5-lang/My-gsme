package com.example.data.models

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Shared equipment slots used across Loot generation, Inventory, Equipment,
 * Save/Load, and Admin tooling.
 */
enum class EquipmentSlot(val label: String, val shortLabel: String) {
    WEAPON("Weapon", "WPN"),
    GLOVES("Gloves", "GLV"),
    CUIRASS("Cuirass", "CHT"),
    AMULET("Amulet", "AMU"),
    /** From Act 2 on. */
    BOOTS("Boots", "BTS"),
    /** Both from Act 3 on. */
    HELMET("Helmet", "HLM"),
    RING("Ring", "RNG");

    companion object {
        fun fromLabel(raw: String): EquipmentSlot = entries.firstOrNull {
            it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
        } ?: WEAPON
    }
}

/**
 * The five attributes of the old item generator. The game no longer uses them: see ItemRules.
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

/** What the hero's level and the four worn items add up to. */
data class ComputedHeroStats(
    val weaponMinDamage: Int,
    val weaponMaxDamage: Int,
    /** Damage from the hero's own level, added to every weapon roll. */
    val heroDamage: Float,
    val spellPower: Float,
    val critChance: Float,
    val critMultiplier: Float,
    val maxHp: Float,
    val attackSpeedMultiplier: Float,
    /** Increased quench damage, 0.12 for 12%. */
    val quenchBonus: Float,
    /** Walking speed from the boots, 0.05 for 5%. */
    val pace: Float = 0f,
    /** Resistance from the helmet and more damage of every kind from the ring, 0.05 for 5%. */
    val guard: Float = 0f,
    val might: Float = 0f
) {
    val attackPower: Float get() = (weaponMinDamage + weaponMaxDamage) * 0.5f + heroDamage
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
        slot = EquipmentSlot.CUIRASS,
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
    const val UNARMED_DAMAGE = 14f
    const val WEAPON_SPREAD = 0.18f

    /** The hero's own part of the damage, health and speed. Everything else comes from the four items. */
    fun heroDamage(level: Int): Float = 17.5f + 4f * (level - 1)
    fun heroSpell(level: Int): Float = 40f + 5.4f * (level - 1)
    fun heroHealth(level: Int): Float = 174f + 18f * (level - 1)
    const val HERO_SPEED = 1.144f
    const val CRIT_CHANCE = 0.15f
    const val CRIT_MULT = 1.8f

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

    fun computeHeroStats(heroLevel: Int, equipped: Map<EquipmentSlot, Item>): ComputedHeroStats {
        fun number(slot: EquipmentSlot) = ItemRules.number(equipped[slot], heroLevel).toFloat()
        val weapon = if (EquipmentSlot.WEAPON in equipped) number(EquipmentSlot.WEAPON) else UNARMED_DAMAGE
        return ComputedHeroStats(
            weaponMinDamage = (weapon * (1f - WEAPON_SPREAD)).roundToInt(),
            weaponMaxDamage = (weapon * (1f + WEAPON_SPREAD)).roundToInt(),
            heroDamage = heroDamage(heroLevel),
            spellPower = heroSpell(heroLevel),
            critChance = CRIT_CHANCE,
            critMultiplier = CRIT_MULT,
            maxHp = heroHealth(heroLevel) + number(EquipmentSlot.CUIRASS),
            attackSpeedMultiplier = HERO_SPEED + number(EquipmentSlot.GLOVES) / 100f,
            quenchBonus = number(EquipmentSlot.AMULET) / 100f,
            pace = number(EquipmentSlot.BOOTS) / 100f,
            guard = number(EquipmentSlot.HELMET) / 100f,
            might = number(EquipmentSlot.RING) / 100f
        )
    }

    /** The hit that enemy health is measured against. The hero grows slightly faster than this. */
    private fun expectedHit(level: Int): Float = 20.5f * weaponLevelScale(level) + 16f + 3.2f * (level - 1)

    /** Enemy health follows the hero's expected hit, with extra toughness early. */
    fun enemyHpScale(level: Int): Float {
        // After level 10 the early toughness would fade faster than the hero grows, so a steady rise takes over
        if (level > 10) return enemyHpScale(10) * LATE_LIFE.pow(minOf(level, 100) - 10)
        val l = level.coerceAtLeast(1)
        val early = (1f - (l - 1) / 29f).coerceIn(0f, 1f)
        return expectedHit(l) / expectedHit(1) * (1f + 1.8f * early)
    }

    private const val LATE_LIFE = 1.06f

    fun enemyDamageScale(level: Int): Float = (166f + 16f * (level.coerceIn(1, 100) - 1)) / 166f
}

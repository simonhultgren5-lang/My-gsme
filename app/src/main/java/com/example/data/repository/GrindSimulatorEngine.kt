package com.example.data.repository

import com.example.data.models.CharacterAttributes
import com.example.data.models.EquipmentSlot
import com.example.data.models.GrindSimParams
import com.example.data.models.GrindSimPoint
import com.example.data.models.GrindSimResult
import com.example.data.models.LegendaryId
import com.example.data.models.LootAffix
import com.example.data.models.LootBalanceConfig
import com.example.data.models.LootItem
import com.example.data.models.RarityTier
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object GrindSimulatorEngine {

    fun simulate(params: GrindSimParams): GrindSimResult {
        val p = (params.baseDropRatePercent / 100f).coerceIn(0.005f, 0.90f)
        val pityCap = params.pityThresholdRuns
        val expectedPure = 1f / p
        val maxRun = when {
            pityCap > 0 -> (maxOf(pityCap, ceil(expectedPure * 1.4f).toInt())).coerceIn(10, 60)
            else -> ceil(expectedPure * 2.2f).toInt().coerceIn(12, 60)
        }

        val points = mutableListOf<GrindSimPoint>()
        var survPure = 1.0
        var survPity = 1.0
        var expectedPity = 0.0

        for (run in 1..maxRun) {
            val prevSurvPity = survPity
            survPure *= (1.0 - p)
            val cumulativePure = (1.0 - survPure).toFloat().coerceIn(0f, 1f)

            val effectiveP = when {
                pityCap <= 0 -> p.toDouble()
                run >= pityCap -> 1.0
                run > pityCap * 0.65 -> {
                    val progress = (run - pityCap * 0.65) / (pityCap * 0.35)
                    (p + (1.0 - p) * progress.pow(1.8)).coerceIn(0.0, 1.0)
                }
                else -> p.toDouble()
            }
            survPity *= (1.0 - effectiveP)
            val dropMass = prevSurvPity - survPity
            expectedPity += run * dropMass

            val cumulativePity = (1.0 - survPity).toFloat().coerceIn(0f, 1f)
            points.add(GrindSimPoint(run, cumulativePure, cumulativePity))
        }
        if (survPity > 0.0) {
            expectedPity += (maxRun + expectedPure) * survPity
        }

        val expectedRunsFinal = expectedPity.toFloat().coerceAtLeast(1f)
        val expectedHours = (expectedRunsFinal * params.avgRunMinutes) / 60f
        val runsPerSession = (params.sessionMinutes / params.avgRunMinutes).coerceAtLeast(0.5f)
        val rewardsPerSession = (runsPerSession / expectedRunsFinal).coerceAtLeast(0.05f)

        // Compute Burnout / Fatigue Risk Index (0..100)
        val drySpellPenalty = ((expectedRunsFinal - 6f) * 3.1f).coerceIn(0f, 45f)
        val lengthPenalty = ((params.avgRunMinutes - 5f) * 2.4f).coerceIn(0f, 24f)
        val lowPowerPenalty = ((22f - params.targetPowerGainPercent) * 1.15f).coerceIn(0f, 20f)
        val pityRelief = if (pityCap in 1..25) -14f else if (pityCap == 0) 14f else -5f
        val fatigueScore = (22f + drySpellPenalty + lengthPenalty + lowPowerPenalty + pityRelief)
            .roundToInt()
            .coerceIn(5, 98)

        val flowState = when {
            fatigueScore <= 30 -> "High Flow · Crisp Reward Loop"
            fatigueScore <= 55 -> "Balanced · Healthy Chase Tension"
            fatigueScore <= 75 -> "Grindy · Add Shards or Shorter Runs"
            else -> "Burnout Risk · Rebalance Drop Economy"
        }

        val recommendation = when {
            pityCap == 0 && expectedPure > 12f ->
                "Add a soft-pity ramp or deterministic shard currency around run ${(expectedPure * 0.8f).roundToInt()} to cap frustrating dry streaks without flattening jackpot highs."
            params.avgRunMinutes > 11f ->
                "Runs exceed ideal pick-up pacing (${params.avgRunMinutes.roundToInt()}m). Split zones into 5–8m checkpoints with an intermediate mini-boss chest."
            params.targetPowerGainPercent < 12f && expectedRunsFinal > 10f ->
                "Low perceived power delta (+${params.targetPowerGainPercent.roundToInt()}%) for ${expectedRunsFinal.roundToInt()} runs feels flat. Pair vertical stats with a visual or mechanical affix twist."
            fatigueScore <= 30 && params.baseDropRatePercent > 20f ->
                "Very generous drop rate risks exhausting chase goals quickly. Layer a rarer Mythic/Relic affix tier above to sustain endgame aspiration."
            else ->
                "Sweet-spot ARPG pacing: players average ~${String.format("%.1f", rewardsPerSession)} key drops per session with fair tail protection and meaningful upgrade stakes."
        }

        return GrindSimResult(
            expectedRunsPure = expectedPure,
            expectedRunsWithPity = expectedRunsFinal,
            expectedHoursWithPity = expectedHours,
            rewardsPerSession = rewardsPerSession,
            fatigueRiskScore = fatigueScore,
            flowStateLabel = flowState,
            recommendation = recommendation,
            curvePoints = points
        )
    }

    private val slots = EquipmentSlot.entries
    private val baseNames = mapOf(
        EquipmentSlot.WEAPON to listOf("Emberblade", "War Axe", "Runestaff", "Sunhammer", "Reaver"),
        EquipmentSlot.HELM to listOf("Cinderhelm", "Spirecrown", "Vanguard Visor", "Greathelm"),
        EquipmentSlot.CUIRASS to listOf("Forgeplate", "Rune Mantle", "Iron Brigandine", "Starweave"),
        EquipmentSlot.GLOVES to listOf("Anvil Grips", "Arcane Wraps", "Tempest Gauntlets", "Gilded Mitts"),
        EquipmentSlot.RING to listOf("Signet", "Ember Band", "Void Loop", "Opal Coil"),
        EquipmentSlot.AMULET to listOf("Talisman", "Core Pendant", "Solar Locket", "Shard Choker")
    )
    private val epicNames = listOf(
        "Cinderwake Oath",
        "Aetheris Sparkband",
        "Bellringer's Shard",
        "Torchbearer's Lantern",
        "Valkyr's Mantle",
        "Riftforged Crest"
    )

    fun rollLoot(
        magicFindPercent: Float,
        pityStacks: Int,
        smartLootEnabled: Boolean,
        playerLevel: Int = 55
    ): LootItem {
        val clampedLevel = playerLevel.coerceIn(1, 100)
        val mfFactor = 1f + (magicFindPercent / 100f)
        val pityBonus = (pityStacks * 0.65f).coerceAtMost(20f)

        val weightedLegendary = (RarityTier.MYTHIC.dropWeight * mfFactor) + (pityBonus * 0.30f)
        val weightedEpic = (RarityTier.UNIQUE.dropWeight * mfFactor) + (pityBonus * 0.70f)
        val weightedRare = RarityTier.RARE.dropWeight * (1f + magicFindPercent / 200f)
        val weightedUncommon = RarityTier.MAGIC.dropWeight
        val weightedCommon = (RarityTier.COMMON.dropWeight - pityBonus).coerceAtLeast(10f)

        val total = weightedLegendary + weightedEpic + weightedRare + weightedUncommon + weightedCommon
        val roll = Random.nextFloat() * total
        val rolledRarity = when {
            roll < weightedLegendary -> RarityTier.MYTHIC
            roll < weightedLegendary + weightedEpic -> RarityTier.UNIQUE
            roll < weightedLegendary + weightedEpic + weightedRare -> RarityTier.RARE
            roll < weightedLegendary + weightedEpic + weightedRare + weightedUncommon -> RarityTier.MAGIC
            else -> RarityTier.COMMON
        }
        // Nothing endgame early: levels 1-10 give only Common and Magic.
        val rarity = if (clampedLevel <= 10 && rolledRarity.ordinal > RarityTier.MAGIC.ordinal) {
            if (Random.nextFloat() < 0.25f) RarityTier.MAGIC else RarityTier.COMMON
        } else rolledRarity

        if (rarity == RarityTier.MYTHIC) {
            return rollLegendary(LegendaryId.entries.random(), clampedLevel, smartLootEnabled)
        }
        return rollSpecific(rarity, slots.random(), clampedLevel, smartLootEnabled)
    }

    fun rollLegendary(
        legendaryId: LegendaryId,
        playerLevel: Int,
        smartLootEnabled: Boolean = true
    ): LootItem {
        val clampedLevel = playerLevel.coerceIn(1, 100)
        val itemLevel = (clampedLevel + Random.nextInt(0, 3)).coerceIn(1, 100)
        val tierBand = ArpgCodexRepository.activeAffixTierForLevel(itemLevel)
        val budget = LootBalanceConfig.rarityBudgetMultiplier(RarityTier.MYTHIC)
        val baseStatVal = LootBalanceConfig.primaryStatBase(itemLevel) * budget

        val (wMin, wMax) = when (legendaryId) {
            LegendaryId.MAGMA_REAVER -> computeWeaponRange(itemLevel, RarityTier.MYTHIC, twoHanded = true)
            LegendaryId.VOIDCALLER -> computeWeaponRange(itemLevel, RarityTier.MYTHIC, twoHanded = true)
            else -> 0 to 0
        }

        // Randomized stat rolls so two copies of the same Legendary always differ
        fun rollStat(weight: Float): Int =
            (baseStatVal * weight * (0.82f + Random.nextFloat() * 0.36f)).roundToInt().coerceAtLeast(2)

        val stats = when (legendaryId) {
            LegendaryId.MAGMA_REAVER -> CharacterAttributes(
                strength = rollStat(1.35f),
                vitality = rollStat(0.95f),
                dexterity = rollStat(0.65f),
                haste = rollStat(0.60f)
            )
            LegendaryId.FROSTBOUND_HEART -> CharacterAttributes(
                intelligence = rollStat(1.35f),
                vitality = rollStat(0.85f),
                haste = rollStat(0.85f),
                dexterity = rollStat(0.55f)
            )
            LegendaryId.VOIDCALLER -> CharacterAttributes(
                intelligence = rollStat(1.45f),
                haste = rollStat(0.75f),
                dexterity = rollStat(0.70f),
                vitality = rollStat(0.60f)
            )
            LegendaryId.STORMKEEPER -> CharacterAttributes(
                dexterity = rollStat(1.25f),
                haste = rollStat(1.05f),
                strength = rollStat(0.65f),
                intelligence = rollStat(0.70f)
            )
            LegendaryId.BLOODFORGED_CROWN -> CharacterAttributes(
                strength = rollStat(1.15f),
                vitality = rollStat(1.30f),
                dexterity = rollStat(0.60f),
                haste = rollStat(0.55f)
            )
        }

        val affixes = buildAffixesFromStats(stats, tierBand.tierCode).toMutableList()
        affixes.add(
            LootAffix(
                isPrefix = false,
                statText = "${legendaryId.effectName}: ${legendaryId.effectDescription}",
                tierLabel = "LEG"
            )
        )

        val baseStat = when (legendaryId.slot) {
            EquipmentSlot.WEAPON -> "Damage: $wMin–$wMax"
            EquipmentSlot.CUIRASS -> "Armor: ${((55f * LootBalanceConfig.weaponLevelScale(itemLevel)) * 1.4f).roundToInt()}"
            EquipmentSlot.HELM, EquipmentSlot.GLOVES -> "Ward: ${((28f * LootBalanceConfig.weaponLevelScale(itemLevel)) * 1.35f).roundToInt()}"
            else -> "Implicit: +${(6 + itemLevel / 6)}% All Resist"
        }
        val itemPower = computeItemPower(itemLevel, RarityTier.MYTHIC, wMin, wMax, stats)
        val chaseScore = (86 + (itemLevel / 9) + Random.nextInt(-3, 5)).coerceIn(80, 100)
        val smartNote = if (smartLootEnabled) "Smart-rolled for Hero." else "Unfiltered roll."

        return LootItem(
            id = UUID.randomUUID().toString(),
            name = legendaryId.displayName,
            slot = legendaryId.slot.label,
            rarity = RarityTier.MYTHIC,
            itemLevel = itemLevel,
            baseStat = baseStat,
            affixes = affixes,
            chaseScore = chaseScore,
            designNote = "${legendaryId.itemSubType} · iLvl $itemLevel (${tierBand.tierCode}). ${legendaryId.effectName}: ${legendaryId.effectDescription} $smartNote",
            slotType = legendaryId.slot,
            weaponMinDamage = wMin,
            weaponMaxDamage = wMax,
            stats = stats,
            legendaryId = legendaryId.name,
            legendaryEffectName = legendaryId.effectName,
            legendaryEffectDesc = legendaryId.effectDescription,
            itemPower = itemPower
        )
    }

    fun rollSpecific(
        rarity: RarityTier,
        slot: EquipmentSlot,
        playerLevel: Int,
        smartLootEnabled: Boolean = true
    ): LootItem {
        if (rarity == RarityTier.MYTHIC) {
            val matching = LegendaryId.entries.filter { it.slot == slot }
            val pick = if (matching.isNotEmpty()) matching.random() else LegendaryId.entries.random()
            return rollLegendary(pick, playerLevel, smartLootEnabled)
        }
        val clampedLevel = playerLevel.coerceIn(1, 100)
        val itemLevel = (clampedLevel + Random.nextInt(-1, 3)).coerceIn(1, 100)
        val tierBand = ArpgCodexRepository.activeAffixTierForLevel(itemLevel)
        val budget = LootBalanceConfig.rarityBudgetMultiplier(rarity)
        val baseItem = baseNames[slot]?.random() ?: "Relic"
        val itemName = when (rarity) {
            RarityTier.UNIQUE -> epicNames.random()
            RarityTier.RARE -> "Radiant $baseItem"
            RarityTier.MAGIC -> "Runed $baseItem"
            RarityTier.COMMON -> "Weathered $baseItem"
            RarityTier.MYTHIC -> baseItem
        }

        val (wMin, wMax) = if (slot == EquipmentSlot.WEAPON) {
            computeWeaponRange(itemLevel, rarity, twoHanded = false)
        } else 0 to 0

        // Distribute attribute budget across 1..4 stats based on rarity
        val statCount = when (rarity) {
            RarityTier.COMMON -> 0
            RarityTier.MAGIC -> 2
            RarityTier.RARE -> 3
            RarityTier.UNIQUE -> 4
            RarityTier.MYTHIC -> 5
        }
        val statBase = LootBalanceConfig.primaryStatBase(itemLevel) * budget
        val pool = listOf("str", "int", "dex", "vit", "haste").shuffled().take(statCount)
        fun rollFor(key: String): Int =
            if (key in pool) (statBase * (0.52f + Random.nextFloat() * 0.45f)).roundToInt().coerceAtLeast(1) else 0

        val stats = CharacterAttributes(
            strength = rollFor("str"),
            intelligence = rollFor("int"),
            dexterity = rollFor("dex"),
            vitality = rollFor("vit"),
            haste = rollFor("haste")
        )

        val affixes = if (stats.isEmpty()) {
            emptyList()
        } else {
            buildAffixesFromStats(stats, if (rarity == RarityTier.COMMON) "Base" else tierBand.tierCode)
        }

        val baseStat = when (slot) {
            EquipmentSlot.WEAPON -> "Damage: $wMin–$wMax"
            EquipmentSlot.CUIRASS -> "Armor: ${((48f * LootBalanceConfig.weaponLevelScale(itemLevel)) * budget).roundToInt()}"
            EquipmentSlot.HELM, EquipmentSlot.GLOVES -> "Ward: ${((22f * LootBalanceConfig.weaponLevelScale(itemLevel)) * budget).roundToInt()}"
            else -> "Implicit: +${(2 + itemLevel / 10 + rarity.ordinal * 2)}% All Resist"
        }

        val itemPower = computeItemPower(itemLevel, rarity, wMin, wMax, stats)
        val chaseScore = (15 + rarity.ordinal * 17 + (itemLevel / 5) + Random.nextInt(-4, 6)).coerceIn(5, 92)
        val smartNote = if (smartLootEnabled) "Class-matched smart-loot." else "Unfiltered cross-class drop."
        val designNote = when (rarity) {
            RarityTier.UNIQUE -> "Epic iLvl $itemLevel (${tierBand.tierCode}) powerhouse with high stat budget. $smartNote"
            RarityTier.RARE -> "Rare iLvl $itemLevel (${tierBand.tierCode}) upgrade candidate. $smartNote"
            RarityTier.MAGIC -> "Focused Uncommon iLvl $itemLevel (${tierBand.tierCode}) roll. $smartNote"
            RarityTier.COMMON -> "Baseline Common iLvl $itemLevel item. $smartNote"
            RarityTier.MYTHIC -> "Legendary drop."
        }

        return LootItem(
            id = UUID.randomUUID().toString(),
            name = itemName,
            slot = slot.label,
            rarity = rarity,
            itemLevel = itemLevel,
            baseStat = baseStat,
            affixes = affixes,
            chaseScore = chaseScore,
            designNote = designNote,
            slotType = slot,
            weaponMinDamage = wMin,
            weaponMaxDamage = wMax,
            stats = stats,
            itemPower = itemPower
        )
    }

    private fun computeWeaponRange(
        itemLevel: Int,
        rarity: RarityTier,
        twoHanded: Boolean
    ): Pair<Int, Int> {
        val lvlScale = LootBalanceConfig.weaponLevelScale(itemLevel)
        val rarityScale = LootBalanceConfig.rarityBudgetMultiplier(rarity)
        val handScale = if (twoHanded) 1.24f else 1.0f
        val variance = 0.88f + Random.nextFloat() * 0.24f
        val minBase = 16f * lvlScale * rarityScale * handScale * variance
        val spread = (1.42f + Random.nextFloat() * 0.28f)
        val minDmg = minBase.roundToInt().coerceAtLeast(4)
        val maxDmg = (minBase * spread).roundToInt().coerceAtLeast(minDmg + 4)
        return minDmg to maxDmg
    }

    private fun buildAffixesFromStats(
        stats: CharacterAttributes,
        tierTag: String
    ): List<LootAffix> {
        val list = mutableListOf<LootAffix>()
        if (stats.strength > 0) list.add(LootAffix(true, "+${stats.strength} Strength (Attack Power)", tierTag))
        if (stats.intelligence > 0) list.add(LootAffix(true, "+${stats.intelligence} Intelligence (Spellpower)", tierTag))
        if (stats.dexterity > 0) list.add(LootAffix(false, "+${stats.dexterity} Dexterity (Critical)", tierTag))
        if (stats.vitality > 0) list.add(LootAffix(true, "+${stats.vitality} Vitality (Health)", tierTag))
        if (stats.haste > 0) list.add(LootAffix(false, "+${stats.haste} Haste (Attack & Cast Speed)", tierTag))
        return list
    }

    private fun computeItemPower(
        itemLevel: Int,
        rarity: RarityTier,
        wMin: Int,
        wMax: Int,
        stats: CharacterAttributes
    ): Int {
        val statSum = stats.strength + stats.intelligence + stats.dexterity + stats.vitality + stats.haste
        val weaponScore = (wMin + wMax) / 2
        return (itemLevel * 2 + rarity.ordinal * 28 + statSum * 2 + weaponScore).coerceAtLeast(10)
    }
}

package com.example.data.repository

import com.example.data.models.GrindSimParams
import com.example.data.models.GrindSimPoint
import com.example.data.models.GrindSimResult
import com.example.data.models.LootAffix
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

    private val slots = listOf("Weapon", "Helm", "Cuirass", "Gloves", "Ring", "Amulet")
    private val baseNames = mapOf(
        "Weapon" to listOf("Emberblade", "Stormhalberd", "Runescepter", "Sunhammer"),
        "Helm" to listOf("Cinderhelm", "Spirecrown", "Vanguard Visor", "Astral Hood"),
        "Cuirass" to listOf("Forgeplate", "Rune Mantle", "Iron Brigandine", "Starweave"),
        "Gloves" to listOf("Anvil Grips", "Arcane Wraps", "Tempest Gauntlets", "Gilded Mitts"),
        "Ring" to listOf("Signet", "Ember Band", "Void Loop", "Opal Coil"),
        "Amulet" to listOf("Talisman", "Core Pendant", "Solar Locket", "Shard Choker")
    )
    private val uniqueNames = listOf(
        "Cinderwake, the Smelted Oath",
        "Aetheris, Compass of Sparks",
        "Bellringer's Shattered Core",
        "Torchbearer's Last Lantern",
        "Valkyr's Prismatic Spindle",
        "Riftcaller's Molten Seal"
    )
    private val prefixPool = listOf(
        "+%d%% Fire & Ember Damage",
        "+%d Maximum Life",
        "Adds %d–%d Arcane Lightning Damage",
        "+%d%% Armor & Ward Rating",
        "+%d%% Skill Area of Effect",
        "Recover %d%% Mana on Crit"
    )
    private val suffixPool = listOf(
        "+%d%% Attack & Cast Speed",
        "+%d%% Elemental Resistance",
        "+%d%% Critical Strike Chance",
        "+%d%% Movement Speed",
        "Skills chain +%d additional time",
        "+%d%% Chance to drop extra Shards"
    )

    fun rollLoot(
        magicFindPercent: Float,
        pityStacks: Int,
        smartLootEnabled: Boolean,
        playerLevel: Int = 55
    ): LootItem {
        val clampedLevel = playerLevel.coerceIn(1, 100)
        val tierBand = ArpgCodexRepository.activeAffixTierForLevel(clampedLevel)
        val mfFactor = 1f + (magicFindPercent / 100f)
        val pityBonus = (pityStacks * 0.6f).coerceAtMost(18f)

        val weightedMythic = (RarityTier.MYTHIC.dropWeight * mfFactor) + (pityBonus * 0.25f)
        val weightedUnique = (RarityTier.UNIQUE.dropWeight * mfFactor) + (pityBonus * 0.75f)
        val weightedRare = RarityTier.RARE.dropWeight * (1f + magicFindPercent / 200f)
        val weightedMagic = RarityTier.MAGIC.dropWeight
        val weightedCommon = (RarityTier.COMMON.dropWeight - pityBonus).coerceAtLeast(10f)

        val total = weightedMythic + weightedUnique + weightedRare + weightedMagic + weightedCommon
        val roll = Random.nextFloat() * total
        val rarity = when {
            roll < weightedMythic -> RarityTier.MYTHIC
            roll < weightedMythic + weightedUnique -> RarityTier.UNIQUE
            roll < weightedMythic + weightedUnique + weightedRare -> RarityTier.RARE
            roll < weightedMythic + weightedUnique + weightedRare + weightedMagic -> RarityTier.MAGIC
            else -> RarityTier.COMMON
        }

        val itemLevel = (clampedLevel + Random.nextInt(-1, 4)).coerceIn(1, 100)
        val slot = slots.random()
        val baseItem = baseNames[slot]?.random() ?: "Relic"
        val itemName = when (rarity) {
            RarityTier.MYTHIC, RarityTier.UNIQUE -> uniqueNames.random()
            RarityTier.RARE -> "Radiant $baseItem"
            RarityTier.MAGIC -> "Runed $baseItem"
            RarityTier.COMMON -> "Weathered $baseItem"
        }

        val affixes = mutableListOf<LootAffix>()
        val maxPrefixAllowed = when (rarity) {
            RarityTier.COMMON -> 0
            RarityTier.MAGIC -> 1
            else -> tierBand.maxPrefixes
        }
        val maxSuffixAllowed = when (rarity) {
            RarityTier.COMMON -> 0
            RarityTier.MAGIC -> 1
            else -> tierBand.maxSuffixes
        }

        val chosenPrefixes = prefixPool.shuffled().take(maxPrefixAllowed)
        val chosenSuffixes = suffixPool.shuffled().take(maxSuffixAllowed)
        val tierTag = if (rarity == RarityTier.COMMON) "Base" else tierBand.tierCode
        val levelScale = 1f + (itemLevel * 0.032f)

        chosenPrefixes.forEach { template ->
            val rawBase = when (rarity) {
                RarityTier.MYTHIC -> Random.nextInt(14, 24)
                RarityTier.UNIQUE -> Random.nextInt(10, 18)
                else -> Random.nextInt(5, 13)
            }
            val scaledVal = (rawBase * tierBand.rollMultiplier * 0.55f).roundToInt().coerceAtLeast(3)
            val text = if (template.contains("%d–%d")) {
                val flatLo = (rawBase * levelScale).roundToInt()
                template.format(flatLo, flatLo + Random.nextInt(6, 16) + itemLevel / 5)
            } else if (template.contains("Maximum Life")) {
                template.format((scaledVal * 4.5f).roundToInt())
            } else {
                template.format(scaledVal)
            }
            affixes.add(LootAffix(isPrefix = true, statText = text, tierLabel = tierTag))
        }
        chosenSuffixes.forEach { template ->
            val scaled = if (template.contains("additional time")) {
                if (itemLevel >= 85 || rarity == RarityTier.MYTHIC) 2 else 1
            } else {
                val rawBase = when (rarity) {
                    RarityTier.MYTHIC -> Random.nextInt(9, 15)
                    RarityTier.UNIQUE -> Random.nextInt(6, 12)
                    else -> Random.nextInt(4, 9)
                }
                (rawBase * tierBand.rollMultiplier * 0.42f).roundToInt().coerceAtLeast(3)
            }
            affixes.add(LootAffix(isPrefix = false, statText = template.format(scaled), tierLabel = tierTag))
        }

        val rarityMult = 1f + rarity.ordinal * 0.35f
        val baseStat = when (slot) {
            "Weapon" -> "Base DPS: ${(28 * levelScale * rarityMult).roundToInt()}"
            "Cuirass" -> "Armor: ${(52 * levelScale * rarityMult).roundToInt()}"
            "Helm", "Gloves" -> "Ward: ${(24 * levelScale * rarityMult).roundToInt()}"
            else -> "Implicit: +${(2 + itemLevel / 10 + rarity.ordinal * 2)}% All Elemental Res"
        }

        val chaseScore = (15 + rarity.ordinal * 16 + (itemLevel / 5) + Random.nextInt(-4, 6)).coerceIn(5, 100)
        val smartNote = if (smartLootEnabled) "Class-matched via 70/30 smart-loot." else "Unfiltered cross-class drop."
        val designNote = when (rarity) {
            RarityTier.MYTHIC -> "Pinnacle iLvl $itemLevel (${tierBand.tierCode}) spike! Violet beacon & double haptic reward. $smartNote"
            RarityTier.UNIQUE -> "Rule-breaking build anchor at iLvl $itemLevel (${tierBand.tierCode}). $smartNote"
            RarityTier.RARE -> "Mid/endgame workhorse (${tierBand.tierCode} · ${maxPrefixAllowed}P/${maxSuffixAllowed}S). Salvage extras into shards. $smartNote"
            RarityTier.MAGIC -> "Focused crafting base (${tierBand.tierCode}) with low affix noise. $smartNote"
            RarityTier.COMMON -> "Low noise filler that makes rare pillar flares contrast sharply. $smartNote"
        }

        return LootItem(
            id = UUID.randomUUID().toString(),
            name = itemName,
            slot = slot,
            rarity = rarity,
            itemLevel = itemLevel,
            baseStat = baseStat,
            affixes = affixes,
            chaseScore = chaseScore,
            designNote = designNote
        )
    }
}

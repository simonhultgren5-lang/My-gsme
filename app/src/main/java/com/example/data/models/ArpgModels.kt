package com.example.data.models

enum class ProgressionStage(val label: String, val levelRange: String) {
    EARLY("Early Game", "Lv 1–25"),
    MID("Mid Game", "Lv 26–65"),
    ENDGAME("Endgame", "Lv 66+")
}

data class ScalingPoint(
    val normalizedLevel: Float, // 0f..1f
    val xpRequirement: Float,   // 0f..1f normalized
    val playerPower: Float,     // 0f..1f normalized
    val enemyThreat: Float      // 0f..1f normalized
)

data class ProgressionPhaseInfo(
    val stage: ProgressionStage,
    val title: String,
    val durationTarget: String,
    val pacingFormula: String,
    val difficultySummary: String,
    val primaryMotivators: List<String>,
    val designPillars: List<String>,
    val commonPitfalls: List<String>,
    val poeExample: String,
    val diabloExample: String,
    val torchlightExample: String
)

data class GameBenchmark(
    val system: String,
    val poeScore: Int,
    val diabloScore: Int,
    val torchlightScore: Int,
    val poeNote: String,
    val diabloNote: String,
    val torchlightNote: String,
    val takeaway: String
)

enum class MechanicCategory(val label: String) {
    COMBAT("Combat"),
    SKILL_TREES("Skill Trees"),
    LOOT("Loot"),
    CUSTOMIZATION("Customization"),
    PATHWAYS("Pathways")
}

data class MechanicGuide(
    val id: String,
    val category: MechanicCategory,
    val title: String,
    val tagline: String,
    val coreMechanics: List<String>,
    val balanceFormula: String,
    val retentionWhy: String,
    val referenceCompare: String
)

enum class SkillArchetype(val label: String, val gameRef: String) {
    SPRAWLING_WEB("Sprawling Web", "Path of Exile"),
    BRANCHING_CLUSTERS("Branching Clusters", "Diablo IV"),
    TIERED_CHARGE("Tiered Charge", "Torchlight")
}

data class SkillNode(
    val id: String,
    val label: String,
    val nx: Float, // 0f..1f normalized canvas coordinate
    val ny: Float,
    val tier: Int, // 0 root, 1 minor, 2 notable, 3 keystone
    val statSummary: String,
    val synergyTag: String,
    val connections: List<String>
)

enum class RarityTier(
    val label: String,
    val dropWeight: Float,
    val affixCount: Int,
    val pillarIntensity: Float,
    val hitStopMs: Long,
    val feedbackCue: String
) {
    COMMON("Common", 50f, 0, 0.25f, 0L, "Muted parchment label, soft clink"),
    MAGIC("Uncommon", 27f, 2, 0.48f, 20L, "Emerald glint, light chime"),
    RARE("Rare", 14.5f, 3, 0.72f, 38L, "Sapphire pillar, crisp chord"),
    UNIQUE("Epic", 6.2f, 4, 0.88f, 65L, "Runic violet flare, anvil gong, mini-shake"),
    MYTHIC("Legendary", 2.3f, 5, 1.00f, 95L, "Molten amber pillar, radiant ring, heavy haptic")
}

data class FeedbackLoopTier(
    val tierName: String,
    val timescale: String,
    val trigger: String,
    val action: String,
    val reward: String,
    val escalation: String,
    val juiceChecklist: List<String>
)

data class FrameworkGuideline(
    val id: String,
    val pillar: String,
    val title: String,
    val detail: String,
    val targetMetric: String
)

// --- Grind Lab Simulation Models ---

data class GrindSimParams(
    val baseDropRatePercent: Float = 8f,    // 1%..40%
    val pityThresholdRuns: Int = 18,        // 0 = disabled, 5..60
    val avgRunMinutes: Float = 6f,          // 2..20
    val sessionMinutes: Float = 45f,        // 15..120
    val targetPowerGainPercent: Float = 18f // 5..60
)

data class GrindSimPoint(
    val runIndex: Int,
    val pureRngCumulative: Float,
    val pityCumulative: Float
)

data class GrindSimResult(
    val expectedRunsPure: Float,
    val expectedRunsWithPity: Float,
    val expectedHoursWithPity: Float,
    val rewardsPerSession: Float,
    val fatigueRiskScore: Int, // 0..100
    val flowStateLabel: String,
    val recommendation: String,
    val curvePoints: List<GrindSimPoint>
)

data class AffixTierBand(
    val tierCode: String,
    val label: String,
    val minLevel: Int,
    val maxLevel: Int,
    val rollMultiplier: Float,
    val maxPrefixes: Int,
    val maxSuffixes: Int,
    val craftingNote: String
)

data class ArchetypeUnique(
    val id: String,
    val name: String,
    val slot: String,
    val rarity: RarityTier,
    val baseArchetype: String,
    val mutatedArchetype: String,
    val keystoneRule: String,
    val downsideTension: String,
    val synergyTags: List<String>,
    val dropSource: String
)

data class LootAffix(
    val isPrefix: Boolean,
    val statText: String,
    val tierLabel: String
)

data class LootItem(
    val id: String,
    val name: String,
    val slot: String,
    val rarity: RarityTier,
    val itemLevel: Int,
    val baseStat: String,
    val affixes: List<LootAffix>,
    val chaseScore: Int,
    val designNote: String,
    val slotType: EquipmentSlot = EquipmentSlot.fromLabel(slot),
    val weaponMinDamage: Int = 0,
    val weaponMaxDamage: Int = 0,
    val stats: CharacterAttributes = CharacterAttributes(),
    val legendaryId: String? = null,
    val legendaryEffectName: String? = null,
    val legendaryEffectDesc: String? = null,
    val itemPower: Int = chaseScore * 2
) {
    val isWeapon: Boolean get() = slotType == EquipmentSlot.WEAPON && weaponMaxDamage > 0
    val isLegendary: Boolean get() = legendaryId != null || rarity == RarityTier.MYTHIC
    val damageRangeText: String? get() = if (isWeapon) "$weaponMinDamage–$weaponMaxDamage" else null
}

// --- AI Analyst Models ---

enum class AiMode(val label: String, val shortHint: String) {
    CHAT("Critique Chat", "Ask anything about 2.5D ARPG systems"),
    SPEC("Mechanic Spec", "Generate a structured feature spec (JSON)"),
    UNIQUE_ITEM("Unique Item", "Architect a build-defining item (JSON)"),
    AUDIT("Benchmark Audit", "Score an idea vs PoE, Diablo & Torchlight")
}

data class AnalystMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val mode: AiMode
)

data class DesignSpecOutput(
    val title: String,
    val phase: String,
    val category: String,
    val coreLoop: String,
    val scalingFormula: String,
    val feedbackMechanisms: List<String>,
    val fatigueRisks: List<String>,
    val balanceTargets: List<String>,
    val summary: String
)

data class UniqueItemOutput(
    val itemName: String,
    val slot: String,
    val rarity: String,
    val buildIdentity: String,
    val keyAffixes: List<String>,
    val downsideOrTension: String,
    val dropSource: String,
    val chaseRationale: String
)

data class BenchmarkAuditOutput(
    val conceptTitle: String,
    val poeAlignmentScore: Int,
    val diabloAlignmentScore: Int,
    val torchlightAlignmentScore: Int,
    val strengths: List<String>,
    val blindSpots: List<String>,
    val recommendedIterations: List<String>,
    val verdict: String
)

data class VaultDraft(
    val title: String,
    val phase: KnowledgePhase,
    val category: KnowledgeCategory,
    val promptText: String,
    val content: String,
    val inspirationTags: List<String>,
    val sourceType: KnowledgeSource
)

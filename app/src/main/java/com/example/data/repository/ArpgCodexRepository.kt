package com.example.data.repository

import com.example.data.models.AffixTierBand
import com.example.data.models.ArchetypeUnique
import com.example.data.models.FeedbackLoopTier
import com.example.data.models.FrameworkGuideline
import com.example.data.models.GameBenchmark
import com.example.data.models.KnowledgeCategory
import com.example.data.models.KnowledgePhase
import com.example.data.models.KnowledgeSource
import com.example.data.models.MechanicCategory
import com.example.data.models.MechanicGuide
import com.example.data.models.ProgressionPhaseInfo
import com.example.data.models.ProgressionStage
import com.example.data.models.RarityTier
import com.example.data.models.ScalingPoint
import com.example.data.models.SkillArchetype
import com.example.data.models.SkillNode
import com.example.data.models.VaultDraft

object ArpgCodexRepository {

    val scalingCurve: List<ScalingPoint> = listOf(
        ScalingPoint(0.00f, 0.04f, 0.08f, 0.06f),
        ScalingPoint(0.10f, 0.08f, 0.16f, 0.12f),
        ScalingPoint(0.22f, 0.15f, 0.28f, 0.22f),
        ScalingPoint(0.35f, 0.26f, 0.36f, 0.33f),
        ScalingPoint(0.48f, 0.40f, 0.48f, 0.46f),
        ScalingPoint(0.60f, 0.54f, 0.62f, 0.60f),
        ScalingPoint(0.72f, 0.69f, 0.71f, 0.73f),
        ScalingPoint(0.84f, 0.83f, 0.80f, 0.86f),
        ScalingPoint(0.93f, 0.93f, 0.89f, 0.95f),
        ScalingPoint(1.00f, 1.00f, 0.96f, 1.00f)
    )

    val progressionPhases: List<ProgressionPhaseInfo> = listOf(
        ProgressionPhaseInfo(
            stage = ProgressionStage.EARLY,
            title = "Onboarding & Core Combat Rhythm",
            durationTarget = "2–4 hours to first build spark",
            pacingFormula = "XP(L) = 120 * L^1.85  |  Enemy EHP = 1.0x → 3.4x",
            difficultySummary = "Generous power-to-threat margin (player leads by ~25%). First boss tests dodge telegraphing and potion/recovery cadence rather than gear checks.",
            primaryMotivators = listOf(
                "Immediate tactile combat feel within 30 seconds",
                "Frequent level-up fireworks every 4–8 minutes",
                "First Rare/Unique weapon drop creating a noticeable DPS spike",
                "Curiosity about class identity and skill modifiers"
            ),
            designPillars = listOf(
                "Give a mobility skill before level 5 to establish 2.5D momentum",
                "Unlock one visible synergy pair (generator + detonator) by level 10",
                "Keep inventory friction near zero with auto-pickup currency/gold",
                "Anchor zone length to 6–10 minutes with a guaranteed mini-boss chest"
            ),
            commonPitfalls = listOf(
                "Front-loading walls of lore or dense passive tooltips before first kill",
                "Dropping unusable off-class loot that slows early equipping joy",
                "Over-punishing deaths before players learn telegraphed hitboxes"
            ),
            poeExample = "Brutus & Act 1 skill gem choices introduce support-link multiplication early while teaching strict flask management.",
            diabloExample = "Strong class fantasies and generous early legendaries accelerate dopamine while teaching resource spender rhythms.",
            torchlightExample = "Bright readable enemy silhouettes, loyal pet errand loop, and explosive Ember skills hook players instantly."
        ),
        ProgressionPhaseInfo(
            stage = ProgressionStage.MID,
            title = "Build Identity & System Convergence",
            durationTarget = "8–20 hours to cohesive engine",
            pacingFormula = "XP(L) = 120 * L^2.25  |  Enemy EHP = 3.4x → 24x",
            difficultySummary = "Threat curve catches up to raw base stats. Elemental resistances, defensive layers, and synergy multipliers replace flat gear swaps.",
            primaryMotivators = listOf(
                "Unlocking ascendancy/specialization pivots that redefine a skill",
                "Solving defensive puzzles (armor vs evasion vs ward vs leech)",
                "Deterministic crafting milestones that bridge unlucky RNG drops",
                "Clear speed leaps after linking synergistic affixes"
            ),
            designPillars = listOf(
                "Introduce targeted crafting mats that let players salvage bad drops",
                "Offer low-cost respec windows so players experiment boldly",
                "Gate boss arenas behind readable multi-phase mechanic patterns",
                "Pair linear story beats with optional risk-reward side dungeons"
            ),
            commonPitfalls = listOf(
                "Sudden invisible resistance walls that kill momentum without warning",
                "Loot bloat forcing 5 minutes in town per 10 minutes of combat",
                "Replacing interesting mechanic affixes with dull +3% stat ticks"
            ),
            poeExample = "Acts 5–10 resistance penalties force gear audits while 4-link to 5-link transitions dramatically widen pack clearing.",
            diabloExample = "Paragon/Codex aspects transform standard skills into loop engines; World Tier transitions test survivability gates.",
            torchlightExample = "Phase Beasts, Ember enchantment sockets, and tiered Charge bars reward aggressive melee/caster hybrid play."
        ),
        ProgressionPhaseInfo(
            stage = ProgressionStage.ENDGAME,
            title = "Aspirational Mastery & Infinite Scaling",
            durationTarget = "40–300+ hours seasonal loop",
            pacingFormula = "XP(L) = 120 * L^2.75  |  Tier EHP = Base * 1.18^Tier",
            difficultySummary = "Non-linear difficulty ladders where player agency sets risk/reward via map affixes, boss invitations, and juiced modifiers.",
            primaryMotivators = listOf(
                "Agency to shape favorite farm content via meta-progression trees",
                "Ultra-rare chase uniques enabling entirely new alt builds",
                "Benchmarking DPS & survivability against pinnacle boss phases",
                "Economic mastery, crafting perfection, and seasonal rankings"
            ),
            designPillars = listOf(
                "Decouple item power progression from raw character level after Lv 80",
                "Let players opt into harder modifiers for multiplied loot currency",
                "Provide pity/shard currencies so every session moves an account bar",
                "Support built-in loot filtering and fast stash tab auto-sorting"
            ),
            commonPitfalls = listOf(
                "Off-screen one-shots with insufficient ground telegraph readability",
                "Flat HP sponge scaling that inflates kill time without adding tactics",
                "Single optimal farm loop starving build and content variety"
            ),
            poeExample = "The Atlas passive tree turns mapping itself into a customizable RPG, letting players specialize in preferred mechanics.",
            diabloExample = "Nightmare/Pit tiers plus Uber boss ladders establish crisp gear checkpoints alongside seasonal mechanic twists.",
            torchlightExample = "Mapworks scrolls & Netherrealm stages deliver snackable customizable runs with instant boss-rush satisfaction."
        )
    )

    val benchmarks: List<GameBenchmark> = listOf(
        GameBenchmark(
            system = "Combat Kinesthetics",
            poeScore = 7,
            diabloScore = 9,
            torchlightScore = 9,
            poeNote = "Blistering clear speed & chain explosions; animation weight can feel secondary at extreme attack rates.",
            diabloNote = "Best-in-class hit weight, animation blending, ragdoll physics, and grounded directional audio.",
            torchlightNote = "Snappy arcade responsiveness, crisp knockback arcs, and expressive Charge-meter surges.",
            takeaway = "Fuse Diablo's weighted impact timing with Torchlight's snappy cancel windows for elite 2.5D feel."
        ),
        GameBenchmark(
            system = "Skill Architecture",
            poeScore = 10,
            diabloScore = 7,
            torchlightScore = 8,
            poeNote = "Skill gems + support gems + massive passive web create unmatched combinatorial freedom.",
            diabloNote = "Readable branching trees and aspect swaps lower cognitive load while limiting wild edge builds.",
            torchlightNote = "Compact 3-branch trees with milestone Charge bonuses make every point feel tangible fast.",
            takeaway = "Expose 3 crisp skill-tree branches early, then add socketable modifier runes for PoE-lite depth."
        ),
        GameBenchmark(
            system = "Loot & Crafting",
            poeScore = 9,
            diabloScore = 8,
            torchlightScore = 8,
            poeNote = "Currency-as-crafting gives every orb inherent value; relies heavily on filters and trade mastery.",
            diabloNote = "Smart-loot targeting respects time and cuts town clutter; crafting can feel constrained late-game.",
            torchlightNote = "Generous enchanting, pet auto-sell, and Ember sockets keep dungeon uptime remarkably high.",
            takeaway = "Combine Torchlight's pet/auto-salvage uptime with PoE-style deterministic modifier currency."
        ),
        GameBenchmark(
            system = "Grind Sustainability",
            poeScore = 10,
            diabloScore = 8,
            torchlightScore = 8,
            poeNote = "Player-configurable Atlas lets each player chase a distinct economy and boss progression goal.",
            diabloNote = "Tight seasonal loops & clear milestones prevent aimlessness; late RNG drying can curb retention.",
            torchlightNote = "Fast map scroll runs and high drop visibility create effortless 15-minute pick-up sessions.",
            takeaway = "Pair snackable 6-minute runs with a customizable meta-tree and soft-pity shard progress."
        ),
        GameBenchmark(
            system = "Feedback & Readability",
            poeScore = 7,
            diabloScore = 9,
            torchlightScore = 9,
            poeNote = "Iconic customizable loot filter sounds; endgame screen clutter can mask lethal ground effects.",
            diabloNote = "Disciplined contrast palette highlights hostile telegraphs cleanly inside crowded encounters.",
            torchlightNote = "Vibrant cel-shaded outlines and color-coded damage arcs make chaos effortless to parse.",
            takeaway = "Reserve highest luminance exclusively for enemy lethal telegraphs and rare loot pillars."
        )
    )

    val mechanicGuides: List<MechanicGuide> = listOf(
        MechanicGuide(
            id = "combat_feel",
            category = MechanicCategory.COMBAT,
            title = "Impact Physics, Cancel Windows & Telegraphing",
            tagline = "How every frame of a 2.5D swing feels earned",
            coreMechanics = listOf(
                "3-Phase Animation Curve: Anticipation (telegraph) → Active (hit frame) → Recovery (dash-cancelable).",
                "Hit-Stop Micro-Freezes: 20–45ms local target pause on heavy crits to sell mass without halting the camera.",
                "120ms Input Buffering: Queues dodge rolls or follow-up casts fired just before recovery completes.",
                "Directional Knockback & Stagger Bars: Elite enemies telegraph vulnerability windows for finisher combos."
            ),
            balanceFormula = "Effective DPS = Base × (1 + CritChance × CritMult) × HitUptime(0.65–0.92)",
            retentionWhy = "Responsive controls turn repetitive dungeon grinding into kinesthetic flow—players fight for the feel of pressing buttons, not merely for spreadsheets.",
            referenceCompare = "Aim closer to Torchlight's crisp cancel timing with Diablo IV's weightier hit audio."
        ),
        MechanicGuide(
            id = "skill_synergy",
            category = MechanicCategory.SKILL_TREES,
            title = "Readable Depth via Layered Modifier Graphs",
            tagline = "Simple first click, infinite endgame theorycraft",
            coreMechanics = listOf(
                "Core Active Skills (4–6 hotbar slots) define animation shape and movement tempo.",
                "Support Runes alter behavior geometrically (split projectile, frost nova on crit, chain bounce).",
                "Milestone Thresholds (e.g., 5 / 15 / 30 pts) grant transformational passives, not tiny +% filler.",
                "Keystone Trade-offs convert rules radically (e.g., +40% spell damage, spend HP instead of mana)."
            ),
            balanceFormula = "Build Power = AdditiveSum × Π(1 + MoreMultiplier_i)",
            retentionWhy = "Multiplicative interactions give designers endless 'aha!' moments that fuel community guides and repeat character rerolls.",
            referenceCompare = "Blend Torchlight's milestone tiers with a streamlined 3-slot version of PoE's support links."
        ),
        MechanicGuide(
            id = "loot_economy",
            category = MechanicCategory.LOOT,
            title = "Affix Budgets, Smart-Loot & Deterministic Craft",
            tagline = "Making every drop either exciting or useful fuel",
            coreMechanics = listOf(
                "Explicit Rarity Roles: Common = craft base, Magic = targeted high-roll, Rare = core stat stick, Unique = rule breaker.",
                "Affix Pool Weighting: Separate prefix (offense/flat) and suffix (defense/utility) buckets prevent impossible bloat.",
                "Smart-Loot Bias (~70% class-weighted): Preserves excitement while keeping 30% cross-class drops for alt inspiration.",
                "Salvage-to-Currency Loop: Disenchant unwanted rares into crafting shards so dead streaks still build toward an upgrade."
            ),
            balanceFormula = "UpgradeChance ≈ P(Tier >= Target) × P(Compatible Affixes >= 3)",
            retentionWhy = "When garbage drops convert into measurable crafting equity, zero runs feel completely wasted.",
            referenceCompare = "Use Diablo's 70/30 smart-loot split paired with PoE's currency-as-crafting philosophy."
        ),
        MechanicGuide(
            id = "character_customization",
            category = MechanicCategory.CUSTOMIZATION,
            title = "Visual Silhouette & Identity Progression",
            tagline = "From humble apprentice to glowing mythic force",
            coreMechanics = listOf(
                "Ascendancy / Subclass Pivot around hour 3–5 cements playstyle identity permanently or with meaningful cost.",
                "Gear-Driven Skill Evolutions change VFX color, projectile count, and cast animation silhouette.",
                "Respec Curve: Free before mid-game, modest currency cost at endgame to honor choices without locking experimentation.",
                "Dye & Transmog Slots decoupled from power let players refine aesthetic pride in town hubs."
            ),
            balanceFormula = "Respec Cost = BaseFee × (Level / 50)^1.6 capped below 2 run yields",
            retentionWhy = "Visible character evolution anchors emotional investment; players remember how their build looked when it clicked.",
            referenceCompare = "Mirror Torchlight's vivid armor silhouettes with Diablo IV's frictionless wardrobe transmog."
        ),
        MechanicGuide(
            id = "progression_pathways",
            category = MechanicCategory.PATHWAYS,
            title = "Dual-Track Vertical & Horizontal Progression",
            tagline = "Avoiding pure spreadsheet treadmill fatigue",
            coreMechanics = listOf(
                "Vertical Track: Character levels, item tiers, socket ranks, and boss scaling keys.",
                "Horizontal Track: Unlocks new farm biomes, crafting recipes, NPC vendors, and pet/mount utilities.",
                "Account-Wide Meta Echo: Shared stash, codex unlocks, and alt catch-up buffs lower reroll friction.",
                "Seasonal Reset Hooks: Introduce one high-risk league mechanic per cycle to keep veteran metas electric."
            ),
            balanceFormula = "Pacing Cadence = 1 Vertical Ding / 15m  +  1 Horizontal Unlock / 45m",
            retentionWhy = "Horizontal unlocks break up pure numeric grinds by handing players fresh verbs and goals every hour.",
            referenceCompare = "Adopt PoE's Atlas meta-specialization combined with Torchlight's accessible scroll modifiers."
        )
    )

    fun skillTreeFor(archetype: SkillArchetype): List<SkillNode> = when (archetype) {
        SkillArchetype.SPRAWLING_WEB -> listOf(
            SkillNode("w_root", "Core", 0.50f, 0.50f, 0, "Class Origin (+10 All Stats)", "Origin", listOf("w_n1", "w_n2", "w_n3", "w_n4")),
            SkillNode("w_n1", "Ember", 0.30f, 0.35f, 1, "+14% Fire Damage", "Fire", listOf("w_n5", "w_n6")),
            SkillNode("w_n2", "Volt", 0.70f, 0.35f, 1, "+12% Cast Speed", "Lightning", listOf("w_n6", "w_n7")),
            SkillNode("w_n3", "Iron", 0.30f, 0.68f, 1, "+18% Armor & Block", "Defense", listOf("w_n8")),
            SkillNode("w_n4", "Wind", 0.70f, 0.68f, 1, "+8% Move & Evasion", "Mobility", listOf("w_n7", "w_n8")),
            SkillNode("w_n5", "Pyre", 0.16f, 0.20f, 2, "Ignite proliferates 3m", "Fire", listOf("w_k1")),
            SkillNode("w_n6", "Prism", 0.50f, 0.20f, 2, "Convert 50% Fire → Volt", "Hybrid", listOf("w_k1", "w_k2")),
            SkillNode("w_n7", "Arc", 0.84f, 0.22f, 2, "+2 Projectile Chains", "Lightning", listOf("w_k2")),
            SkillNode("w_n8", "Aegis", 0.50f, 0.84f, 3, "KEYSTONE: Hit damage hits Ward first", "Defense", emptyList()),
            SkillNode("w_k1", "Nova", 0.28f, 0.08f, 3, "KEYSTONE: Crits detonate embers", "Fire", emptyList()),
            SkillNode("w_k2", "Tempest", 0.72f, 0.08f, 3, "KEYSTONE: Dash leaves lightning trail", "Lightning", emptyList())
        )
        SkillArchetype.BRANCHING_CLUSTERS -> listOf(
            SkillNode("b_root", "Strike", 0.50f, 0.12f, 0, "Generator: Build 18 Fury", "Core", listOf("b_1", "b_2")),
            SkillNode("b_1", "Cleave", 0.32f, 0.30f, 1, "Wide 140° arc + bleed", "Bleed", listOf("b_3", "b_4")),
            SkillNode("b_2", "Flurry", 0.68f, 0.30f, 1, "Fast 3-hit combo + vuln", "Crit", listOf("b_4", "b_5")),
            SkillNode("b_3", "Rupture", 0.18f, 0.52f, 2, "Execute bleeding < 20% HP", "Bleed", listOf("b_6")),
            SkillNode("b_4", "Vault", 0.50f, 0.50f, 2, "Leap slam refunds 25 Fury", "Mobility", listOf("b_6", "b_7")),
            SkillNode("b_5", "Spark", 0.82f, 0.52f, 2, "Crit strikes grant Haste", "Crit", listOf("b_7")),
            SkillNode("b_6", "Blood", 0.33f, 0.78f, 3, "KEYSTONE: Overkill heals 8%", "Sustain", emptyList()),
            SkillNode("b_7", "Apex", 0.67f, 0.78f, 3, "KEYSTONE: +45% Crit Multi vs Vuln", "Crit", emptyList())
        )
        SkillArchetype.TIERED_CHARGE -> listOf(
            SkillNode("t_0", "Spark", 0.20f, 0.20f, 0, "Tier I: Ember Bolt", "Ember", listOf("t_1")),
            SkillNode("t_1", "Focus", 0.50f, 0.20f, 1, "Tier II: +20% Charge Gain", "Charge", listOf("t_2")),
            SkillNode("t_2", "Burst", 0.80f, 0.20f, 2, "Tier III: Twin Projectiles", "Ember", listOf("t_3")),
            SkillNode("t_3", "Surge", 0.20f, 0.52f, 1, "Bonus: 0 Mana while Charged", "Charge", listOf("t_4")),
            SkillNode("t_4", "Lance", 0.50f, 0.52f, 2, "Piercing Beam at 50% Charge", "Beam", listOf("t_5")),
            SkillNode("t_5", "Overdrive", 0.80f, 0.52f, 3, "KEYSTONE: Full Charge = Supernova", "Mastery", listOf("t_6")),
            SkillNode("t_6", "Forge", 0.50f, 0.82f, 3, "Pet inherits 40% Ember Aura", "Companion", emptyList())
        )
    }

    val feedbackLoops: List<FeedbackLoopTier> = listOf(
        FeedbackLoopTier(
            tierName = "Micro Loop (Moment-to-Moment)",
            timescale = "0.5s – 12s",
            trigger = "Pack silhouette enters camera ring + telegraph cone appears",
            action = "Dash through hazard, chain generator into AoE detonator",
            reward = "Hit-stop pop, crits burst, gold auto-sweeps, Charge meter climbs",
            escalation = "Combo multiplier triggers elite spawn or frenzy orb",
            juiceChecklist = listOf(
                "Crisp 25–45ms local hit-stop on heavy crits",
                "Floating damage colors: white (hit), amber (crit), cyan (dot)",
                "Distinct audio pitch climb across consecutive kills",
                "Micro camera shake capped under 4px to preserve readability"
            )
        ),
        FeedbackLoopTier(
            tierName = "Meso Loop (Run / Dungeon Cycle)",
            timescale = "4m – 18m",
            trigger = "Enter map scroll / rift with chosen risk-reward modifiers",
            action = "Clear shrines, slay packs, dodge boss phase patterns",
            reward = "Boss loot fountain, XP ding, crafting shard cache, pet town run",
            escalation = "Higher-tier key drops unlocked for next risk step",
            juiceChecklist = listOf(
                "Guarantee at least 1 meaningful currency/rare chest per boss",
                "Stagger loot fountain drop cadence (0.12s apart) for anticipation",
                "Celebrate level-ups with shockwave knockback that saves players",
                "Keep town vendor reset + stash dump under 45 seconds"
            )
        ),
        FeedbackLoopTier(
            tierName = "Macro Loop (Build & Season Arc)",
            timescale = "5h – 120h+",
            trigger = "Build plateaus against next boss tier or Pinnacle invitation",
            action = "Target-farm region, craft missing affix, unlock Meta Tree node",
            reward = "Breakpoint power jump, new visual aura, ladder milestone",
            escalation = "Inspires alt character using cross-class Unique drop",
            juiceChecklist = listOf(
                "Track visual mastery bars for boss progress & pity shards",
                "Offer permanent codex/stash trophies celebrating season milestones",
                "Surface clear 'Next Upgrade' pointers inside character sheet",
                "Highlight chase Unique silhouette previews in faction vendors"
            )
        )
    )

    val frameworkGuidelines: List<FrameworkGuideline> = listOf(
        FrameworkGuideline(
            id = "camera_angle",
            pillar = "2.5D Perspective",
            title = "38°–42° Isometric Camera & Safe Sightlines",
            detail = "Set pitch near 40° with slight vertical FOV compression so players read depth while aiming south-west just as cleanly as north-east. Fade overhead arches and pillars smoothly when obstructing the hero capsule.",
            targetMetric = "Min 75% screen legibility"
        ),
        FrameworkGuideline(
            id = "value_separation",
            pillar = "Visual Clarity",
            title = "Luminance Budgeting for Heavy Particle Combat",
            detail = "Desaturate floor tiles to 20–35% value so hero silhouettes, enemy attack telegraphs (crimson/amber rims), and dropped rarity pillars immediately pop without eye fatigue during 1-hour mapping sessions.",
            targetMetric = "≥ 4.5:1 telegraph contrast"
        ),
        FrameworkGuideline(
            id = "verticality_illusion",
            pillar = "Environmental Storytelling",
            title = "Multi-Tier Parallax & Ground Decal Layering",
            detail = "Use recessed pits, raised bridges, lantern rim-lighting, and grounded blob/directional shadows beneath floating crystals and jumping enemies to sell 2.5D spatial height unambiguously.",
            targetMetric = "Zero ambiguous hit-height"
        ),
        FrameworkGuideline(
            id = "loot_pillar_grammar",
            pillar = "Reward Semiotics",
            title = "Instant Peripheral Loot Filter Grammar",
            detail = "Communicate item tier before reading text: pillar height, ground rune ring, chime harmonic pitch, and mobile haptic impulse scale strictly from Common (silent) to Mythic (screen-anchored beacon).",
            targetMetric = "< 300ms tier recognition"
        ),
        FrameworkGuideline(
            id = "session_architecture",
            pillar = "Mobile / Pick-Up Ergonomics",
            title = "Bite-Sized 6-Minute Dungeons + Auto-Pause",
            detail = "Design dungeon slices to complete in 5–8 minutes with instant portal save points so both handheld sessions and deep desktop grind marathons hit satisfying closure checkpoints.",
            targetMetric = "4–8 min core run length"
        ),
        FrameworkGuideline(
            id = "knowledge_ops",
            pillar = "Dynamic Knowledge Base",
            title = "Prompt-to-Iteration Traceability Loop",
            detail = "Log every system prompt, AI analysis, playtest note, and numerical curve tweak with a Progression Phase tag, Inspiration tag, and incremented version number—turning design research into a living production spec.",
            targetMetric = "100% versioned decisions"
        )
    )

    val affixTierBands: List<AffixTierBand> = listOf(
        AffixTierBand(
            tierCode = "T5",
            label = "Initiate",
            minLevel = 1,
            maxLevel = 19,
            rollMultiplier = 1.0f,
            maxPrefixes = 1,
            maxSuffixes = 1,
            craftingNote = "Linear flat bonuses teach slot upgrades quickly without overwhelming text."
        ),
        AffixTierBand(
            tierCode = "T4",
            label = "Tempered",
            minLevel = 20,
            maxLevel = 39,
            rollMultiplier = 1.65f,
            maxPrefixes = 2,
            maxSuffixes = 1,
            craftingNote = "Introduces elemental % scaling and early utility suffixes (speed, leech)."
        ),
        AffixTierBand(
            tierCode = "T3",
            label = "Runeforged",
            minLevel = 40,
            maxLevel = 64,
            rollMultiplier = 2.45f,
            maxPrefixes = 2,
            maxSuffixes = 2,
            craftingNote = "Resistances, crit multipliers, and socket-ready Magic bases unlock build crafting."
        ),
        AffixTierBand(
            tierCode = "T2",
            label = "Masterwork",
            minLevel = 65,
            maxLevel = 84,
            rollMultiplier = 3.50f,
            maxPrefixes = 3,
            maxSuffixes = 2,
            craftingNote = "Full Rare affix density. Unlocks deterministic prefix/suffix lock crafting."
        ),
        AffixTierBand(
            tierCode = "T1",
            label = "Ascendant",
            minLevel = 85,
            maxLevel = 94,
            rollMultiplier = 4.65f,
            maxPrefixes = 3,
            maxSuffixes = 3,
            craftingNote = "Peak standard rolls; supports high-risk corruption / sanctify rerolls."
        ),
        AffixTierBand(
            tierCode = "T1+",
            label = "Pinnacle Relic",
            minLevel = 95,
            maxLevel = 100,
            rollMultiplier = 5.80f,
            maxPrefixes = 3,
            maxSuffixes = 3,
            craftingNote = "Boss-exclusive elevated mods (e.g., +Chain, +Socket Ranks) creating chase economy."
        )
    )

    fun activeAffixTierForLevel(level: Int): AffixTierBand {
        val clamped = level.coerceIn(1, 100)
        return affixTierBands.firstOrNull { clamped in it.minLevel..it.maxLevel }
            ?: affixTierBands.last()
    }

    val archetypeUniques: List<ArchetypeUnique> = listOf(
        ArchetypeUnique(
            id = "u_iron_thunder",
            name = "Aegis of the Static Storm",
            slot = "Cuirass",
            rarity = RarityTier.UNIQUE,
            baseArchetype = "Slow Tank Juggernaut",
            mutatedArchetype = "Armor-Stacking Lightning Crit Caster",
            keystoneRule = "Every 450 Armor grants +1% Spell Crit Chance and converts 40% of Physical hits taken into Lightning bolts radiating around you.",
            downsideTension = "Base Evasion is locked to 0 and movement dash cooldown increases by 20%—forcing deliberate positioning.",
            synergyTags = listOf("Conversion", "Armor Stack", "Thorns-Crit"),
            dropSource = "Iron Sanctum Warden · 6% drop + 12-run shard pity"
        ),
        ArchetypeUnique(
            id = "u_ember_stride",
            name = "Cinderstep Greaves",
            slot = "Boots",
            rarity = RarityTier.UNIQUE,
            baseArchetype = "Stationary Artillery Mage",
            mutatedArchetype = "High-Tempo Dash Detonator",
            keystoneRule = "Your movement dash detonates nearby ignited enemies for 180% weapon damage and refreshes 1 charge on triple kill.",
            downsideTension = "Standing still for more than 1.2s drains 5% Ward per second, forbidding passive turret play.",
            synergyTags = listOf("Mobility", "Ignite", "Reset Loop"),
            dropSource = "Ashen Rift Bosses · 4.5% drop + Ember Shard vendor"
        ),
        ArchetypeUnique(
            id = "u_ward_blood",
            name = "Valkyr's Hollow Chalice",
            slot = "Amulet",
            rarity = RarityTier.MYTHIC,
            baseArchetype = "Standard Mana-Spending Spender Build",
            mutatedArchetype = "Immortal Ward-Burn Berserker",
            keystoneRule = "Maximum Mana becomes 0. All skill costs draw from Ward instead, and spending Ward boosts damage by +3% per 100 Ward consumed recently.",
            downsideTension = "Healing flasks no longer restore Life above 65%; survival hinges entirely on aggressive Ward leech.",
            synergyTags = listOf("Resource Swap", "Low-Life", "Risk/Reward"),
            dropSource = "Pinnacle Astral Citadel · 1.5% drop + deterministic Relic seal"
        ),
        ArchetypeUnique(
            id = "u_pet_echo",
            name = "Bellringer's Spirit Whistle",
            slot = "Ring",
            rarity = RarityTier.UNIQUE,
            baseArchetype = "Solo Crit Assassin",
            mutatedArchetype = "Companion Echo Commander",
            keystoneRule = "Your pet/summon inherits 65% of your Critical Strike Multiplier and mimics your latest mobility finisher at 50% size.",
            downsideTension = "Reduces your direct hit damage by 25%, shifting power budget onto positioning and companion synergy.",
            synergyTags = listOf("Companion", "Crit Mirror", "Hybrid"),
            dropSource = "Torchlight Vault Chests · 5% drop + smart-loot eligible"
        )
    )

    val starterVaultTemplates: List<VaultDraft> = listOf(
        VaultDraft(
            title = "Comprehensive Loot & Affix Scaling Spec",
            phase = KnowledgePhase.MID,
            category = KnowledgeCategory.LOOT,
            promptText = "Define item rarities, level-based affix scaling (T5–T1+), and archetype-bending Unique rules for our 2.5D ARPG.",
            content = "Rarities: Common (craft base), Magic (2 high-roll affixes), Rare (4–6 affix backbone), Unique (rule-breaking archetype pivot), Mythic (pinnacle chase + violet beacon).\nScaling: iLvl = zoneLv + bonus; Roll(L) = Base × (1 + 0.048·L) × TierMult. Unlocks T5 (1–19) → T4 (20–39) → T3 (40–64) → T2 (65–84) → T1 (85–94) → T1+ (95–100).\nUniques alter mechanics (e.g., Armor→Crit, Dash→Detonate, Mana→Ward) with explicit downsides to preserve build diversity.",
            inspirationTags = listOf("PoE", "Diablo", "Torchlight"),
            sourceType = KnowledgeSource.MANUAL
        ),
        VaultDraft(
            title = "Early Game First 15-Minute Hook",
            phase = KnowledgePhase.EARLY,
            category = KnowledgeCategory.COMBAT,
            promptText = "Define the onboarding combat & reward beat sheet from level 1 to the first mini-boss in a 2.5D ARPG.",
            content = "Minutes 0–2: Basic generator + punchy melee hit-stop on 3-hit pack.\nMinutes 2–5: Unlock mobility dash before first corridor trap.\nMinutes 5–9: First skill modifier rune transforms AoE arc; guaranteed Magic weapon.\nMinutes 10–15: Mini-boss teaches 38° isometric cone telegraphing and drops first Rare with glowing beam.",
            inspirationTags = listOf("Torchlight", "Diablo"),
            sourceType = KnowledgeSource.MANUAL
        ),
        VaultDraft(
            title = "Soft-Pity Shard Loop for Chase Drops",
            phase = KnowledgePhase.ENDGAME,
            category = KnowledgeCategory.GRIND,
            promptText = "Balance pure RNG excitement with anti-burnout protection for 1% drop-rate Pinnacle Uniques.",
            content = "Each failed Pinnacle clear awards 10% progress in Ember Shards toward a targeted cache. Pure RNG stays thrilling (jackpot spike!), while worst-case dry streaks hard-cap at 1.8x expected runs—eliminating hopeless grind fatigue.",
            inspirationTags = listOf("PoE", "Original"),
            sourceType = KnowledgeSource.MANUAL
        ),
        VaultDraft(
            title = "2.5D Loot Beam & Haptic Hierarchy",
            phase = KnowledgePhase.MID,
            category = KnowledgeCategory.FEEDBACK,
            promptText = "Specify visual, audio, and tactile differentiation across Common through Mythic ground drops.",
            content = "Common: auto-filtered dim tag.\nMagic: cyan pulse, soft glass tap.\nRare: gold short pillar, crisp chime, light haptic.\nUnique: amber tall pillar, forge anvil ring, medium buzz.\nMythic: violet radiant pillar, persistent minimap star, double haptic thump.",
            inspirationTags = listOf("Diablo", "Torchlight"),
            sourceType = KnowledgeSource.MANUAL
        )
    )
}

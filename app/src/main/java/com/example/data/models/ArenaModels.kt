package com.example.data.models

import kotlin.math.pow

import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import kotlin.random.Random

enum class ArenaPhase {
    PLAYING,
    LEVEL_UP,
    VICTORY,
    DEFEAT
}

enum class ArenaEnemyType(
    val displayName: String,
    val baseHp: Float,
    val baseDamage: Float,
    val speed: Float,
    val radius: Float,
    val xpReward: Float
) {
    IMP("Cinder Imp", 42f, 8f, 0.56f, 0.065f, 10f),
    BRUTE("Obsidian Brute", 105f, 16f, 0.34f, 0.095f, 34f),
    WARLOCK("Rift Warlock", 68f, 14f, 0.30f, 0.075f, 28f),
    BOSS("Forge Warden", 540f, 26f, 0.28f, 0.145f, 140f),
    /** Blocks from the front. Walk around it, or quench. */
    SHIELDBEARER("Shieldbearer", 88f, 13f, 0.36f, 0.085f, 24f),
    /** Heals the others. Any blow stops it. */
    MENDER("Mender", 58f, 8f, 0.36f, 0.070f, 24f)
}

enum class ArenaBoon(
    val title: String,
    val description: String,
    val shortTag: String
) {
    WIDE_CLEAVE("Smelted Arc", "+30% Cleave reach & +6 Strength", "STR"),
    TWIN_BOLT("Split Conduit", "+1 Arcane Bolt & +8 Intelligence", "INT"),
    DASH_NOVA("Cinder Wake", "Dash erupts in fire & +6 Haste", "HASTE"),
    CRIT_EDGE("Tempered Edge", "+10 Dexterity & +10% Crit chance", "DEX"),
    VITAL_CORE("Molten Heart", "+10 Vitality & restore 45% health", "VIT"),
    HASTE_FORGE("Quenched Tempo", "+12 Haste & +12% move speed", "HASTE")
}

data class ArenaPlayer(
    val x: Float = 0f,
    val y: Float = 0.25f,
    val facingX: Float = 0.707f,
    val facingY: Float = -0.707f,
    val hp: Float = 166f,
    val maxHp: Float = 166f,
    val xp: Float = 0f,
    val xpToNext: Float = 75f,
    val level: Int = 1,
    val weaponMinDamage: Int = 12,
    val weaponMaxDamage: Int = 20,
    val attackPower: Float = 32f,
    val spellPower: Float = 38f,
    val critChance: Float = 0.16f,
    val critMultiplier: Float = 1.77f,
    val attackSpeedMult: Float = 1.14f,
    val attributes: CharacterAttributes = CharacterAttributes(10, 10, 10, 12, 8),
    val bonusStr: Int = 0,
    val bonusInt: Int = 0,
    val bonusDex: Int = 0,
    val bonusVit: Int = 0,
    val bonusHaste: Int = 0,
    val bonusCritChance: Float = 0f,
    val moveSpeed: Float = 0.78f,
    val cleaveRange: Float = 0.44f,
    val boltCount: Int = 1,
    val boltCastCounter: Int = 0,
    val cooldownScale: Float = 1f,
    val dashNova: Boolean = false,
    val invulnTimer: Float = 0f,
    val dashTimer: Float = 0f,
    val dashDirX: Float = 0f,
    val dashDirY: Float = 0f,
    val cleaveCd: Float = 0f,
    val cleaveMaxCd: Float = 0.46f,
    val boltCd: Float = 0f,
    val boltMaxCd: Float = 1.35f,
    val flameCd: Float = 0f,
    val flameMaxCd: Float = 3.2f,
    val chainCd: Float = 0f,
    val critHealCd: Float = 0f,
    val bladestormCd: Float = 0f,
    val dashCd: Float = 0f,
    val dashMaxCd: Float = 2.3f,
    val hurtFlash: Float = 0f,
    // White Heat
    val heat: Float = 0f,
    val heatIdle: Float = 0f,
    val whiteTimer: Float = 0f,
    val folds: Int = 0,
    val lastFolds: Int = 0,
    val foldsLost: Int = 0,
    val quenchCd: Float = 0f,
    val quenches: Int = 0,
    val lastQuench: HeatStage = HeatStage.COLD,
    // Legendary active states
    val bladestormTimer: Float = 0f,
    val bladestormTickCd: Float = 0f,
    val spinAngleRad: Float = 0f,
    val crimsonPulseTimer: Float = 0f,
    val activeLegendaries: Set<LegendaryId> = emptySet()
)

data class ArenaEnemy(
    val id: Long,
    val type: ArenaEnemyType,
    val x: Float,
    val y: Float,
    val hp: Float,
    val maxHp: Float,
    val damage: Float,
    val speed: Float,
    val attackCd: Float = 0.8f,
    val hitFlash: Float = 0f,
    val chillTimer: Float = 0f,
    val knockVx: Float = 0f,
    val knockVy: Float = 0f,
    val telegraphTimer: Float = 0f,
    val telegraphDuration: Float = 1.1f,
    val telegraphRadius: Float = 0.38f,
    val enraged: Boolean = false,
    val burnTimer: Float = 0f,
    val burnPerSecond: Float = 0f,
    val burnTickCd: Float = 0f,
    // On a map, a pack sleeps until the hero comes near or hits it
    val awake: Boolean = true,
    val room: Int = -1,
    val pack: Int = -1,
    // Knocked out of its move, and how long before a swing can do that again
    val staggerTimer: Float = 0f,
    val staggerGuard: Float = 0f,
    val shell: Boolean = type == ArenaEnemyType.BRUTE,
    // Rank and powers (MobRules). lootWeight: how much it should drop, 1 for an ordinary enemy
    val rank: MobRank = if (type == ArenaEnemyType.BOSS) MobRank.BOSS else MobRank.NORMAL,
    val title: String? = null,
    val powers: List<MobPower> = emptyList(),
    val size: Float = 1f,
    val lootWeight: Float = rank.loot,
    /** How much of a hit gets through right now: wards, shields and openings. */
    val takes: Float = 1f,
    // The move it is making (EnemyMoves). telegraphTimer is the warning, moveTimer the travel, restTimer the opening after
    val move: MobMove = MobMove.NONE,
    val moveTimer: Float = 0f,
    val restTimer: Float = 0f,
    val telX: Float = 0f,
    val telY: Float = 0f,
    val telA: Float = 0f,
    val telLen: Float = 0f,
    val telWide: Float = 0f,
    val face: Float = 0f,
    val mood: MobMood = MobMood.CHASE,
    val mind: MobMind = MobMind(homeX = x, homeY = y, lastX = x, lastY = y, side = if (id % 2 == 0L) 1f else -1f)
)

/** How the hero has been moving. Brutes watch this. */
data class HeroTrack(val vx: Float = 0f, val vy: Float = 0f, val still: Float = 0f, val straight: Float = 0f)

data class ArenaChest(val x: Float, val y: Float, val opened: Boolean = false)

data class ArenaProjectile(
    val id: Long,
    val fromPlayer: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val life: Float,
    val radius: Float,
    val hitIds: Set<Long> = emptySet(),
    val burnFraction: Float = 0f,
    val chill: Boolean = false
)

/** Visual for Flame Wave; the damage is dealt when it is cast. */
data class ArenaFlameWave(
    val id: Long,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val range: Float,
    val life: Float = 0.35f,
    val maxLife: Float = 0.35f
)

/** A repeat waiting to happen. Echoes never create new echoes. */
data class PendingEcho(val skill: SkillGemId, val timer: Float)

data class ArenaSlashArc(
    val id: Long,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val range: Float,
    val life: Float,
    val maxLife: Float,
    val isNova: Boolean = false,
    val colorKey: ParticleColor = ParticleColor.EMBER
)

data class ArenaLightningArc(
    val id: Long,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val life: Float,
    val maxLife: Float
)

data class ArenaVoidRift(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val life: Float,
    val maxLife: Float,
    val tickCd: Float = 0f
)

data class ArenaGroundLoot(
    val id: Long,
    val x: Float,
    val y: Float,
    val item: LootItem,
    val age: Float = 0f
)

data class ArenaFloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean,
    val isHeal: Boolean = false,
    val isLoot: Boolean = false,
    val isLegendaryProc: Boolean = false,
    val lootRarity: RarityTier? = null,
    val life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

data class ArenaParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val sizeDp: Float,
    val colorKey: ParticleColor
)

enum class ParticleColor {
    EMBER, CYAN, VIOLET, GOLD, DANGER, FROST, CRIMSON
}

data class ArenaSoundEvent(
    val id: Long,
    val rarity: RarityTier,
    val combatSfx: com.example.core.CombatSfx? = null
)

data class ArenaState(
    val phase: ArenaPhase = ArenaPhase.PLAYING,
    val player: ArenaPlayer = ArenaPlayer(),
    val enemies: List<ArenaEnemy> = emptyList(),
    val projectiles: List<ArenaProjectile> = emptyList(),
    val slashArcs: List<ArenaSlashArc> = emptyList(),
    val lightningArcs: List<ArenaLightningArc> = emptyList(),
    val voidRifts: List<ArenaVoidRift> = emptyList(),
    val flameWaves: List<ArenaFlameWave> = emptyList(),
    val gems: GemLoadout = GemLoadout(),
    val pendingEchoes: List<PendingEcho> = emptyList(),
    /** Act progress that is saved, and the zone being played now (null in the free arena). */
    val act: ActOneProgress = ActOneProgress(),
    val actRun: ActOneRun? = null,
    val map: ActMap? = null,
    val chests: List<ArenaChest> = emptyList(),
    val clearedRooms: Set<Int> = emptySet(),
    /** Danger on the floor and lines between enemies (MobBrain). */
    val hazards: List<MobHazard> = emptyList(),
    val links: List<MobLink> = emptyList(),
    val floorBurnCd: Float = 0f,
    val heroTrack: HeroTrack = HeroTrack(),
    /** Time until another enemy may start a blow, so they take turns. */
    val attackGap: Float = 0f,
    val actReward: ActReward? = null,
    val groundLoot: List<ArenaGroundLoot> = emptyList(),
    val floatingTexts: List<ArenaFloatingText> = emptyList(),
    val particles: List<ArenaParticle> = emptyList(),
    val boonChoices: List<ArenaBoon> = emptyList(),
    val collectedLoot: List<LootItem> = emptyList(),
    val backpack: List<LootItem> = emptyList(),
    val equipped: Map<EquipmentSlot, LootItem> = emptyMap(),
    val shards: Int = 25,
    val mightLevel: Int = 0,
    val arcanaLevel: Int = 0,
    val fortuneLevel: Int = 0,
    val bestScore: Int = 0,
    val comboCount: Int = 0,
    val comboTimer: Float = 0f,
    val dungeon: ArenaDungeon = ArenaDungeon.MOLTEN_FOUNDRY,
    val wave: Int = 1,
    val maxWaves: Int = 3,
    val waveBannerTimer: Float = 1.6f,
    val spawnQueue: Int = 0,
    val spawnTimer: Float = 0.25f,
    val kills: Int = 0,
    val score: Int = 0,
    val elapsedSeconds: Float = 0f,
    val lootItemLevel: Int = 55,
    val magicFindPercent: Float = 35f,
    val hitStopRemaining: Float = 0f,
    val shakeMagnitude: Float = 0f,
    val soundEvent: ArenaSoundEvent? = null,
    val nextId: Long = 1L,
    val latestPickup: LootItem? = null,
    val pickupBannerTimer: Float = 0f,
    val activeBannerText: String? = null,
    val activeBannerTimer: Float = 0f
) {
    val bestDrop: LootItem?
        get() = collectedLoot.maxWithOrNull(
            compareBy<LootItem> { it.rarity.ordinal }.thenBy { it.itemPower }
        )

    val comboMultiplier: Float
        get() = if (comboCount <= 1) 1f else (1f + (comboCount - 1) * 0.1f).coerceAtMost(2.5f)

    fun toLoadout(): HeroLoadout = HeroLoadout(
        backpack = backpack,
        equipped = equipped,
        heroLevel = player.level,
        shards = shards,
        mightLevel = mightLevel,
        arcanaLevel = arcanaLevel,
        fortuneLevel = fortuneLevel,
        bestScore = maxOf(bestScore, score),
        gems = gems,
        xp = player.xp,
        act = act
    )

    companion object {
        const val MAX_MASTERY_LEVEL = 5

        fun xpForNext(level: Int): Float = 75f * 1.32f.pow(level - 1)

        fun masteryCost(currentLevel: Int): Int = 25 + currentLevel * 20

        fun initial(
            playerLevel: Int,
            magicFindPercent: Float,
            loadout: HeroLoadout = InventoryRepository.defaultStarterLoadout(),
            dungeon: ArenaDungeon = ArenaDungeon.MOLTEN_FOUNDRY
        ): ArenaState {
            val scaledLevel = playerLevel.coerceIn(1, 100)
            val baseId = Random.nextLong(1, 1000)
            val levelMult = LootBalanceConfig.enemyHpScale(scaledLevel) * dungeon.enemyHpMult
            val impHp = ArenaEnemyType.IMP.baseHp * levelMult
            val starterEnemies = listOf(
                ArenaEnemy(
                    id = baseId,
                    type = ArenaEnemyType.IMP,
                    x = -0.52f,
                    y = -0.45f,
                    hp = impHp,
                    maxHp = impHp,
                    damage = ArenaEnemyType.IMP.baseDamage * LootBalanceConfig.enemyDamageScale(scaledLevel),
                    speed = ArenaEnemyType.IMP.speed
                ),
                ArenaEnemy(
                    id = baseId + 1L,
                    type = ArenaEnemyType.IMP,
                    x = 0.56f,
                    y = -0.38f,
                    hp = impHp,
                    maxHp = impHp,
                    damage = ArenaEnemyType.IMP.baseDamage * LootBalanceConfig.enemyDamageScale(scaledLevel),
                    speed = ArenaEnemyType.IMP.speed
                )
            )
            val computed = LootBalanceConfig.computeHeroStats(
                heroLevel = loadout.heroLevel,
                equipped = loadout.equipped,
                bonusAtkMult = 1f + loadout.mightLevel * 0.04f
            )
            return ArenaState(
                player = ArenaPlayer(
                    level = loadout.heroLevel,
                    xpToNext = xpForNext(loadout.heroLevel),
                    xp = loadout.xp.coerceIn(0f, xpForNext(loadout.heroLevel) - 1f),
                    weaponMinDamage = computed.weaponMinDamage,
                    weaponMaxDamage = computed.weaponMaxDamage,
                    attackPower = computed.attackPower,
                    spellPower = computed.spellPower * (1f + loadout.arcanaLevel * 0.05f),
                    critChance = computed.critChance,
                    critMultiplier = computed.critMultiplier,
                    attackSpeedMult = computed.attackSpeedMultiplier,
                    attributes = computed.attributes,
                    maxHp = computed.maxHp,
                    hp = computed.maxHp,
                    activeLegendaries = computed.activeLegendaries
                ),
                enemies = starterEnemies,
                backpack = loadout.backpack,
                equipped = loadout.equipped,
                shards = loadout.shards,
                mightLevel = loadout.mightLevel,
                arcanaLevel = loadout.arcanaLevel,
                fortuneLevel = loadout.fortuneLevel,
                bestScore = loadout.bestScore,
                gems = GemRules.normalize(loadout.gems, loadout.heroLevel),
                act = loadout.act,
                dungeon = dungeon,
                wave = 1,
                spawnQueue = 4 + LootBalanceConfig.extraEnemiesPerWave(scaledLevel),
                spawnTimer = 0.9f,
                lootItemLevel = scaledLevel,
                magicFindPercent = magicFindPercent,
                waveBannerTimer = 1.6f,
                nextId = baseId + 2L
            )
        }
    }
}

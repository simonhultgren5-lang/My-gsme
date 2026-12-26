package com.example.data.models

import kotlin.math.pow
import kotlin.math.roundToInt

import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository

enum class ArenaPhase {
    PLAYING,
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
    MENDER("Mender", 58f, 8f, 0.36f, 0.070f, 24f),
    /** Throws its rope tongue and reels the hero in. The rope does no harm, but the pack is waiting. */
    TUGMUSSEL("Tugmussel", 74f, 10f, 0.30f, 0.080f, 28f),
    /** Swims under the surface, where no blade reaches it, and leaps up under the hero. Any quench throws it up. */
    UNDERWING("Underwing", 66f, 9f, 0.52f, 0.085f, 30f),
    /** Clings to the hero and drinks the heat out of the blade. Felled, it gives back what it took. White steel burns it. */
    LEECH("Salt Leech", 30f, 6f, 0.60f, 0.055f, 9f),
    /** Strikes the bell he wears on his head: the bronze runs, and those who hear it go wild. Any blow stops his arm. */
    BELL_RINGER("Bell Ringer", 64f, 11f, 0.32f, 0.075f, 30f)
}

/** A rope between the hero and whoever threw it. */
data class Pull(val by: Long, val x: Float, val y: Float, val left: Float) {
    companion object { const val SECONDS = 0.7f; const val SPEED = 1.9f; const val STOPS = 0.2f }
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
    val heroDamage: Float = 16f,
    val quenchBonus: Float = 0f,
    /** More damage of every kind, from the ring. */
    val might: Float = 0f,
    /** What the passive tree gives. */
    val tree: TreeGain = TreeGain(),
    val stats: HeroStats = HeroStats(),
    /** How much resistance the place takes away. */
    val pressure: Float = 0f,
    /** Leech works while this runs. */
    val leechTimer: Float = 0f,
    val moveSpeed: Float = 0.78f,
    /** What the great forge does to the hero this time. */
    val flaws: Set<FiringFlaw> = emptySet(),
    val cleaveRange: Float = 0.44f,
    val boltCastCounter: Int = 0,
    val invulnTimer: Float = 0f,
    val dashTimer: Float = 0f,
    val dashDirX: Float = 0f,
    val dashDirY: Float = 0f,
    /** The colour of the blade when the dash began, and who it has touched. */
    val dashStage: HeatStage = HeatStage.COLD,
    val dashHits: Set<Long> = emptySet(),
    val afterglowCd: Float = 0f,
    /** What the passive gems he has placed give. */
    val gemStats: HeroStats = HeroStats(),
    val cleaveCd: Float = 0f,
    val cleaveMaxCd: Float = 0.46f,
    val boltCd: Float = 0f,
    val boltMaxCd: Float = 0.55f,
    val flameCd: Float = 0f,
    val flameMaxCd: Float = 1.0f,
    val shockCd: Float = 0f,
    val shockMaxCd: Float = 1.2f,
    val hookCd: Float = 0f,
    val hookMaxCd: Float = 1.1f,
    val chainCd: Float = 0f,
    val critHealCd: Float = 0f,
    val bladestormCd: Float = 0f,
    val dashCd: Float = 0f,
    val dashMaxCd: Float = 2.3f,
    val hurtFlash: Float = 0f,
    // White Heat
    val heat: Float = 0f,
    val heatIdle: Float = 0f,
    /** How deep the mire has him, 0 to 1. */
    val sunk: Float = 0f,
    val whiteTimer: Float = 0f,
    val folds: Int = 0,
    val lastFolds: Int = 0,
    val foldsLost: Int = 0,
    val quenchCd: Float = 0f,
    val quenches: Int = 0,
    val lastQuench: HeatStage = HeatStage.COLD,
    /** Caught on a rope: where it leads and how long it still pulls. */
    val pull: Pull? = null,
    /** Bladestorm, while it whirls. */
    val storm: Storm? = null,
    /** Seconds until he can quench again after a Bladestorm. Not the same as [quenchCd], which others read as "just quenched". */
    val stormRest: Float = 0f,
    // Item traits: which are worn (true for the Living one), and what they count
    val traits: Map<TraitId, Boolean> = emptyMap(),
    val coldBlows: Int = 0,
    /** Kilnfist: the next Cleave that lands gives triple heat. */
    val kilnReady: Boolean = false,
    val redQuenches: Int = 0,
    val flintCd: Float = 0f,
    /** Last Step: the rest before it can happen again, and how often it has. */
    val stepCd: Float = 0f,
    val steps: Int = 0,
    /** Anvil-Heel: seconds stood still, whether the next Dash must wait for a stop, and how often he has slammed. */
    val stillFor: Float = 0f,
    val needStop: Boolean = false,
    val slams: Int = 0,
    /** Backdraft: how often the Dash has leapt back and fired a wave. */
    val drafts: Int = 0,
    // Helmets and rings
    /** Seconds since a blow hurt him, and since somebody fell. */
    val sinceHurt: Float = 99f,
    val sinceKill: Float = 99f,
    /** Next Temper: how many abilities still act one colour hotter. */
    val temper: Int = 0,
    /** The Third-Blow Band: blows in a row that landed. */
    val studs: Int = 0,
    /** White Hold: what waiting at white has added to the next quench, 0.2 for 20%. */
    val hold: Float = 0f,
    /** Steady Lid: the next blow does nothing. */
    val lid: Boolean = false,
    // Legendary active states. No item gives them in Act 1.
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
    /** Glows, and drops the two beams. */
    val carrier: Boolean = false,
    /** Hides one extra item. The player is not told. */
    val surprise: Boolean = false,
    /** Carries ordinary steel of any grade. */
    val steel: Boolean = false,
    val gem: SupportGemId? = null,
    /** The grade of the support it carries. */
    val gemKind: ItemKind = ItemKind.PLAIN,
    /** A passive gem it carries. */
    val stone: PassiveGem? = null,
    /** Heat a leech has drunk. */
    val drunk: Float = 0f,
    /** An ability he has not found before. */
    val ability: SkillGemId? = null,
    // Rank and powers (MobRules). lootWeight: how much it should drop, 1 for an ordinary enemy
    val rank: MobRank = if (type == ArenaEnemyType.BOSS) MobRank.BOSS else MobRank.NORMAL,
    val title: String? = null,
    val powers: List<MobPower> = emptyList(),
    val size: Float = 1f,
    val lootWeight: Float = rank.loot,
    /** Experience for the kill, as a share. The extra bodies of a horde are worth less. */
    val worth: Float = 1f,
    /** Killed by a burst: how many bursts came before it. */
    val fuse: Int = 0,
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
) {
    /** Below the surface: only a quench reaches it. */
    val under: Boolean get() = type == ArenaEnemyType.UNDERWING && mind.up <= 0f
}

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
    /** Heat for the first enemy it hits. */
    val toll: Float = 0f,
    val chill: Float = 0f,
    // How it flies on after a hit (ShotRules)
    val stage: HeatStage = HeatStage.COLD,
    val pierce: Boolean = false,
    val fork: Boolean = false,
    val jumps: Int = 0,
    val comesBack: Boolean = false,
    val returning: Boolean = false,
    val piece: Boolean = false,
    val splash: Float = 0f,
    /** Heat for each enemy it hits. */
    val heat: Float = 0f,
    val folds: Boolean = false,
    val crushes: Boolean = false,
    val readies: Boolean = false,
    /** 0, or how much more heat a Cold Core gives. */
    val coldHeat: Float = 0f,
    val chainKeeps: Float = GemRules.CHAIN_LESS,
    val homePower: Float = GemRules.HOMEWARD_LESS,
    /** Crusts of salt it has already struck. */
    val salted: Set<Int> = emptySet()
)

/** Visual for Flame Wave; the damage is dealt when it is cast. */
data class ArenaFlameWave(
    val id: Long,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val range: Float,
    val life: Float = 0.35f,
    val maxLife: Float = 0.35f,
    val stage: HeatStage = HeatStage.COLD,
    val halfAngle: Float = GemRules.FLAME_WAVE_HALF_ANGLE,
    /** Burning enemies that burst. */
    val pops: List<Pair<Float, Float>> = emptyList()
)

/** A repeat waiting to happen, as hot as the blade was. Repeats never create new ones and give no heat. */
data class PendingEcho(val skill: SkillGemId, val timer: Float, val stage: HeatStage? = null, val power: Float = GemRules.ECHO_POWER)

data class ArenaSlashArc(
    val id: Long,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val range: Float,
    val life: Float,
    val maxLife: Float,
    val isNova: Boolean = false,
    val colorKey: ParticleColor = ParticleColor.EMBER,
    val stage: HeatStage = HeatStage.COLD,
    val full: Boolean = false,
    /** A repeat, drawn the other way. */
    val again: Boolean = false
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

/**
 * Something on the floor: an item, a support gem or a pile of shards.
 * With a pair number it is a beam: the hero takes one of the pair and the other melts.
 */
data class ArenaGroundLoot(
    val id: Long,
    val x: Float,
    val y: Float,
    val item: Item? = null,
    val gem: SupportGemId? = null,
    val gemKind: ItemKind = ItemKind.PLAIN,
    val stone: PassiveGem? = null,
    val ability: SkillGemId? = null,
    val shards: Int = 0,
    val age: Float = 0f,
    val pair: Int = 0
) {
    val beam: Boolean get() = pair > 0
    val name: String get() = item?.name ?: gem?.title ?: stone?.name ?: ability?.title ?: "$shards shards"
    val rarity: RarityTier get() = item?.kind?.rarity ?: stone?.kind?.rarity ?: if (ability != null) RarityTier.MYTHIC else if (gem != null) gemKind.rarity else RarityTier.COMMON
}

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
    val maxLife: Float = 0.85f,
    /** 0 plain, 1 red, 2 orange, 3 white, 4 a quench. */
    val style: Int = 0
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
    /** Nodes taken in the passive tree. */
    val passives: Set<String> = emptySet(),
    val gems: GemLoadout = GemLoadout(),
    val pendingEchoes: List<PendingEcho> = emptyList(),
    val lastSkill: SkillGemId? = null,
    /** Act progress that is saved, and the zone being played now (null in the village). */
    val act: ActOneProgress = ActOneProgress(),
    val actRun: ActOneRun? = null,
    /** What the neighbours asked for, counted on this visit. */
    val favour: FavourCount = FavourCount(),
    val map: ActMap? = null,
    val chests: List<ArenaChest> = emptyList(),
    val clearedRooms: Set<Int> = emptySet(),
    /** The Salt Stair: lumps that hide something, and water that a quench sets off. */
    val crusts: List<SaltCrust> = emptyList(),
    val hotPools: List<HotPool> = emptyList(),
    val mires: List<Mire> = emptyList(),
    val poles: List<WayPole> = emptyList(),
    /** The Empty Sluice: wheels, stone mouths, and how high the water stands in each room, 0 to 1. */
    val wheels: List<SluiceWheel> = emptyList(),
    val mouths: List<WaterMouth> = emptyList(),
    /** The Bell Foundry: channels in the floor that bronze runs through. */
    val pours: List<BronzePour> = emptyList(),
    /** The Chain Walk: moulds that fall or stand, and how long until the crane lets go of the next. */
    val moulds: List<FallingMould> = emptyList(),
    val mouldIn: Float = ChainRules.FIRST,
    val water: Map<Int, Float> = emptyMap(),
    /** Old Hinge has let the water loose. */
    val walls: BrineWalls? = null,
    /** The Bellmother has struck her own bell. */
    val bellRings: BellRings? = null,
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
    val collectedLoot: List<Item> = emptyList(),
    val backpack: List<Item> = emptyList(),
    val vault: List<List<Item>> = emptyList(),
    val equipped: Map<EquipmentSlot, Item> = emptyMap(),
    /** Traits the hero has owned, whether each boss has given his Living item, and beams left when a zone ended. */
    val foundTraits: Set<TraitId> = emptySet(),
    val livingGiven: Boolean = false,
    /** Old Hinge has given his one epic. */
    val hingeGiven: Boolean = false,
    /** And the Bellmother hers. */
    val bellGiven: Boolean = false,
    /** Zones cleared since the last sure pair of great finds. */
    val dry: Int = LootRules.FIRST_GREAT,
    val choice: List<PendingChoice> = emptyList(),
    /** What Bram has in his pack. New after every cleared zone. */
    val stock: List<StockItem> = emptyList(),
    val firing: FiringProgress = FiringProgress(),
    val pools: List<HeroPool> = emptyList(),
    /** True while the hero walks in Ashford. */
    val village: Boolean = false,
    /** Those the hero has caught in this dash. */
    val dragged: Set<Long> = emptySet(),
    val shocks: List<Shock> = emptyList(),
    val hooks: List<Hook> = emptyList(),
    val levelUps: Int = 0,
    val pickups: Int = 0,
    val shards: Int = 25,
    val whetstones: Int = 0,
    val marks: Int = 0,
    val markOffer: MarkOffer? = null,
    val bestScore: Int = 0,
    val comboCount: Int = 0,
    val comboTimer: Float = 0f,
    val dungeon: ArenaDungeon = ArenaDungeon.MOLTEN_FOUNDRY,
    val wave: Int = 1,
    val maxWaves: Int = 3,
    val waveBannerTimer: Float = 1.6f,
    val kills: Int = 0,
    val score: Int = 0,
    val elapsedSeconds: Float = 0f,
    val enemyLevel: Int = 1,
    val hitStopRemaining: Float = 0f,
    val shakeMagnitude: Float = 0f,
    val soundEvent: ArenaSoundEvent? = null,
    val nextId: Long = 1L,
    val latestPickup: Item? = null,
    val pickupBannerTimer: Float = 0f,
    val activeBannerText: String? = null,
    val activeBannerTimer: Float = 0f
) {
    val comboMultiplier: Float
        get() = if (comboCount <= 1) 1f else (1f + (comboCount - 1) * 0.1f).coerceAtMost(2.5f)

    /** Loose loot on the floor counts as picked up, and beams wait, so leaving a zone never loses any. */
    fun toLoadout(): HeroLoadout = LootRules.pickUp(this, groundLoot.filter { !it.beam }).asLoadout()

    private fun asLoadout(): HeroLoadout = HeroLoadout(
        backpack = backpack,
        vault = vault,
        equipped = equipped,
        heroLevel = player.level,
        shards = shards,
        whetstones = whetstones,
        marks = marks,
        markOffer = markOffer,
        bestScore = maxOf(bestScore, score),
        foundTraits = foundTraits,
        livingGiven = livingGiven,
        hingeGiven = hingeGiven,
        bellGiven = bellGiven,
        dry = dry,
        choice = choice + LootRules.beams(groundLoot),
        gems = gems,
        xp = player.xp,
        act = act,
        passives = passives,
        stock = stock,
        firing = firing
    )

    companion object {
        /** Steep through the act, gentler after it, so that levels keep coming at the great forge. */
        fun xpForNext(level: Int): Float = 75f * 1.32f.pow(minOf(level, 10) - 1) * 1.12f.pow((level - 10).coerceAtLeast(0))

        /** A rested hero with nobody around. ArenaEngine.startZone adds the map and the enemies. */
        fun initial(
            loadout: HeroLoadout = InventoryRepository.defaultStarterLoadout(),
            dungeon: ArenaDungeon = ArenaDungeon.MOLTEN_FOUNDRY
        ): ArenaState {
            val level = loadout.heroLevel
            val gems = GemRules.normalize(loadout.gems, level, GemRules.formSockets(loadout.act))
            val player = ArenaPlayer(
                level = level,
                tree = PassiveTree.totals(loadout.passives),
                gemStats = PassiveGems.stats(gems),
                xpToNext = xpForNext(level),
                xp = loadout.xp.coerceIn(0f, xpForNext(level) - 1f)
            ).withGear(loadout.equipped)
            return ArenaState(
                player = player.copy(hp = player.maxHp),
                backpack = VaultRules.settle(loadout.backpack, loadout.vault).first,
                vault = VaultRules.settle(loadout.backpack, loadout.vault).second,
                equipped = loadout.equipped,
                foundTraits = loadout.foundTraits,
                livingGiven = loadout.livingGiven,
                hingeGiven = loadout.hingeGiven,
                bellGiven = loadout.bellGiven,
                dry = loadout.dry,
                choice = loadout.choice,
                stock = loadout.stock,
                firing = FiringRules.ready(loadout.firing, loadout.act),
                passives = loadout.passives,
                shards = loadout.shards,
                whetstones = loadout.whetstones,
                marks = loadout.marks,
                markOffer = loadout.markOffer,
                bestScore = loadout.bestScore,
                gems = gems,
                act = loadout.act,
                dungeon = dungeon,
                enemyLevel = level
            )
        }
    }
}

/** The numbers and traits that follow from the hero's level and what is worn. Health stays as it is. */
fun ArenaPlayer.withGear(equipped: Map<EquipmentSlot, Item>): ArenaPlayer {
    val c = LootBalanceConfig.computeHeroStats(level, equipped)
    val stats = StatRules.ofLevel(level) + StatRules.ofGear(equipped.values) + StatRules.ofTree(tree) + gemStats + HeroStats(resistance = c.guard)
    val blows = StatRules.blows(stats)
    val traits = TraitRules.worn(equipped.values)
    return copy(
        stats = stats,
        weaponMinDamage = (c.weaponMinDamage * blows).roundToInt(),
        weaponMaxDamage = (c.weaponMaxDamage * blows).roundToInt(),
        heroDamage = c.heroDamage * blows,
        attackPower = c.attackPower * blows,
        spellPower = c.spellPower * StatRules.spells(stats),
        critChance = StatRules.crit(c.critChance, stats),
        moveSpeed = ArenaPlayer().moveSpeed * (1f + tree.move + c.pace),
        critMultiplier = c.critMultiplier,
        attackSpeedMult = c.attackSpeedMultiplier + tree.speed,
        quenchBonus = c.quenchBonus + tree.quench,
        might = c.might,
        maxHp = c.maxHp * StatRules.life(stats),
        traits = traits,
        // A charge does not outlive the item that gave it
        coldBlows = if (TraitId.COLD_BITE in traits) coldBlows else 0,
        redQuenches = if (TraitId.THREE_STRIKES in traits) redQuenches else 0,
        stillFor = if (TraitId.ANVIL_HEEL in traits) stillFor else 0f,
        needStop = TraitId.ANVIL_HEEL in traits && needStop,
        temper = if (TraitId.NEXT_TEMPER in traits) temper else 0,
        studs = if (TraitId.THIRD_BLOW in traits) studs else 0,
        hold = if (TraitId.WHITE_HOLD in traits) hold else 0f,
        lid = TraitId.STEADY_LID in traits && lid
    )
}

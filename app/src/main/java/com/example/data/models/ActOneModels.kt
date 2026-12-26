package com.example.data.models

/** One pack of enemies. The next pack comes when every enemy in this one is dead. */
data class ActWave(val enemies: Map<ArenaEnemyType, Int>, val kind: PackKind = PackKind.PACK) {
    val total: Int get() = enemies.values.sum()

    /** The order to spawn in: types are mixed evenly and a boss always comes last. */
    fun spawnOrder(): List<ArenaEnemyType> {
        val normal = enemies.filterKeys { it != ArenaEnemyType.BOSS }
        val mixed = normal.flatMap { (type, count) -> List(count) { i -> (i + 0.5f) / count to type } }
            .sortedBy { it.first }
            .map { it.second }
        return mixed + List(enemies[ArenaEnemyType.BOSS] ?: 0) { ArenaEnemyType.BOSS }
    }
}

private fun wave(
    imps: Int = 0, brutes: Int = 0, warlocks: Int = 0, boss: Int = 0, shields: Int = 0, menders: Int = 0, kind: PackKind = PackKind.PACK
) = ActWave(
    mapOf(
        ArenaEnemyType.IMP to imps,
        ArenaEnemyType.BRUTE to brutes,
        ArenaEnemyType.WARLOCK to warlocks,
        ArenaEnemyType.SHIELDBEARER to shields,
        ArenaEnemyType.MENDER to menders,
        ArenaEnemyType.BOSS to boss
    ).filterValues { it > 0 },
    kind
)

/** The creatures of the Salt Stair. Shoats run like imps, the panback charges like a brute and the needlewife shoots like a warlock, so they share their rules. */
private fun salt(shoats: Int, panbacks: Int = 0, needles: Int = 0, mussels: Int = 0, rays: Int = 0, leeches: Int = 0, kind: PackKind = PackKind.PACK) = ActWave(
    mapOf(ArenaEnemyType.IMP to shoats, ArenaEnemyType.BRUTE to panbacks, ArenaEnemyType.WARLOCK to needles, ArenaEnemyType.TUGMUSSEL to mussels, ArenaEnemyType.UNDERWING to rays, ArenaEnemyType.LEECH to leeches).filterValues { it > 0 }, kind
)

/** The same for the Bell Foundry: Slag Hounds, Bellows Brutes, the Ash Choir and Bell Ringers. */
private fun bronze(hounds: Int, brutes: Int = 0, choirs: Int = 0, ringers: Int = 0, shields: Int = 0, kind: PackKind = PackKind.PACK) = ActWave(
    mapOf(ArenaEnemyType.SHIELDBEARER to shields, ArenaEnemyType.IMP to hounds, ArenaEnemyType.BRUTE to brutes, ArenaEnemyType.WARLOCK to choirs, ArenaEnemyType.BELL_RINGER to ringers).filterValues { it > 0 }, kind
)

private fun swarm(imps: Int, warlocks: Int = 0) = wave(imps = imps, warlocks = warlocks, kind = PackKind.SWARM)
private fun horde(imps: Int, brutes: Int = 1) = wave(imps = imps, brutes = brutes, kind = PackKind.HORDE)
private fun ambush(imps: Int, warlocks: Int = 0, brutes: Int = 0) = wave(imps = imps, brutes = brutes, warlocks = warlocks, kind = PackKind.AMBUSH)
private fun guard(shields: Int, warlocks: Int = 0, menders: Int = 0, imps: Int = 0, brutes: Int = 0) =
    wave(imps, brutes, warlocks, shields = shields, menders = menders, kind = PackKind.GUARD)

data class ActReward(val shards: Int = 0, val xp: Int = 0)

enum class ActGoalType { CLEAR, RESCUE, BOSS }

/** Things in the village that open during the act. */
enum class VillageService(val title: String) {
    MERCHANT("Merchant"),
    FORGE("Forge")
}

/**
 * The zones of Act 1 in the order they are played. The name is the id in the save file, so do not rename.
 * The reward is the chest at the end and is given for the first clear only.
 */
enum class ActOneZone(
    val title: String,
    val levels: IntRange,
    val theme: ArenaDungeon,
    val goalType: ActGoalType,
    val goalText: String,
    val waves: List<ActWave>,
    val firstClearReward: ActReward
) {
    ASHFORD_FIELDS(
        title = "Ashford Fields",
        levels = 1..3,
        theme = ArenaDungeon.MOLTEN_FOUNDRY,
        goalType = ActGoalType.CLEAR,
        goalText = "Drive the imps out of the fields.",
        waves = listOf(
            wave(imps = 3), wave(imps = 4), swarm(8),
            wave(imps = 5), swarm(8), wave(imps = 5),
            ambush(6), swarm(9), wave(imps = 6),
            swarm(10), wave(imps = 6), ambush(8),
            swarm(10), wave(imps = 6), wave(imps = 8)
        ),
        firstClearReward = ActReward(shards = 40)
    ),
    OLD_MINE(
        title = "Old Mine",
        levels = 4..6,
        theme = ArenaDungeon.FROSTSPIRE_SANCTUM,
        goalType = ActGoalType.RESCUE,
        goalText = "Break through and free the blacksmith.",
        waves = listOf(
            swarm(8), wave(imps = 5, brutes = 1), swarm(9),
            guard(shields = 2, imps = 5), swarm(11), horde(10),
            ambush(8), guard(shields = 1, imps = 5, brutes = 1), swarm(11),
            wave(imps = 5, brutes = 2), swarm(9), guard(shields = 2, imps = 6),
            horde(10), ambush(8, brutes = 1), guard(shields = 2, imps = 7, brutes = 2)
        ),
        firstClearReward = ActReward(shards = 50)
    ),
    BURNED_VILLAGE(
        title = "Burned Village",
        levels = 7..8,
        theme = ArenaDungeon.ABYSSAL_CRYPT,
        goalType = ActGoalType.CLEAR,
        goalText = "Silence the warlocks in the ruins.",
        waves = listOf(
            swarm(9, warlocks = 1), swarm(11), guard(shields = 2, warlocks = 2, imps = 6),
            wave(imps = 8, brutes = 1, menders = 1), swarm(13), guard(shields = 2, warlocks = 2, imps = 4),
            horde(11), ambush(8, warlocks = 2), swarm(13),
            wave(imps = 7, brutes = 1, warlocks = 1, menders = 1), swarm(10, warlocks = 2), guard(shields = 2, warlocks = 1, menders = 1, imps = 5),
            swarm(12), horde(9, brutes = 2), guard(shields = 1, warlocks = 2, menders = 1, imps = 7, brutes = 1)
        ),
        firstClearReward = ActReward(shards = 60)
    ),
    FORGE_DEPTHS(
        title = "Forge Depths",
        levels = 9..10,
        theme = ArenaDungeon.MOLTEN_FOUNDRY,
        goalType = ActGoalType.BOSS,
        goalText = "Reach the great forge and slay the Forge Warden.",
        waves = listOf(
            wave(imps = 8, brutes = 2), swarm(11, warlocks = 2), guard(shields = 1, imps = 7, brutes = 2),
            swarm(13), guard(shields = 2, warlocks = 2, menders = 1, imps = 6), ambush(8, warlocks = 2),
            horde(12, brutes = 2), swarm(12, warlocks = 1), guard(shields = 2, warlocks = 2, imps = 7),
            wave(imps = 8, brutes = 2, warlocks = 1, menders = 1), swarm(14),
            guard(shields = 2, warlocks = 2, menders = 1, imps = 7, brutes = 1), wave(imps = 4, boss = 1)
        ),
        firstClearReward = ActReward(shards = 85)
    ),

    // --- Act 2, the Salt Stair ---
    WHITE_FORD(
        title = "The White Ford",
        levels = 10..13,
        theme = ArenaDungeon.FROSTSPIRE_SANCTUM,
        goalType = ActGoalType.CLEAR,
        goalText = "Follow the prints upstream.",
        waves = listOf(
            salt(9), salt(7, mussels = 1), salt(12, needles = 1, kind = PackKind.SWARM),
            salt(8, panbacks = 1), salt(9, mussels = 2), salt(13, needles = 1, kind = PackKind.SWARM),
            salt(8, needles = 2, mussels = 1), salt(11, panbacks = 1, mussels = 1, kind = PackKind.HORDE), salt(9, mussels = 3, kind = PackKind.AMBUSH),
            salt(8, panbacks = 1, needles = 2), salt(14, mussels = 1, kind = PackKind.SWARM), salt(9, needles = 2, mussels = 2),
            salt(12, panbacks = 2, needles = 1, kind = PackKind.HORDE), salt(9, panbacks = 1, needles = 2, mussels = 3)
        ),
        firstClearReward = ActReward(shards = 95)
    ),
    MIRROR_PANS(
        title = "The Mirror Pans",
        levels = 11..14,
        theme = ArenaDungeon.FROSTSPIRE_SANCTUM,
        goalType = ActGoalType.CLEAR,
        goalText = "Cross the pans. Watch the reflections.",
        // The third room from the end looks empty
        waves = listOf(
            salt(7, rays = 1), salt(9, kind = PackKind.SWARM), salt(6, rays = 2),
            salt(8, needles = 1, rays = 1), salt(7, mussels = 1, rays = 2), salt(12, rays = 1, kind = PackKind.SWARM),
            salt(6, needles = 2, rays = 2), salt(9, panbacks = 1, rays = 2), salt(8, mussels = 1, needles = 1, rays = 1),
            salt(0, rays = 4, kind = PackKind.AMBUSH), salt(12, needles = 2, kind = PackKind.SWARM), salt(8, panbacks = 1, mussels = 1, rays = 2),
            salt(9, needles = 1, rays = 3, kind = PackKind.HORDE), salt(8, panbacks = 1, needles = 2, mussels = 1, rays = 3)
        ),
        firstClearReward = ActReward(shards = 100)
    ),
    ROPE_MILE(
        title = "The Rope Mile",
        levels = 12..16,
        theme = ArenaDungeon.FROSTSPIRE_SANCTUM,
        goalType = ActGoalType.CLEAR,
        goalText = "Follow the yellow cloth. Not all of it.",
        waves = listOf(
            salt(7, leeches = 1), salt(7, mussels = 2), salt(11, leeches = 3, kind = PackKind.SWARM),
            salt(8, needles = 2, mussels = 1), salt(10, panbacks = 2, kind = PackKind.HORDE), salt(5, leeches = 5, kind = PackKind.AMBUSH),
            salt(12, needles = 2, leeches = 2, kind = PackKind.SWARM), salt(9, panbacks = 1, needles = 1, mussels = 2), salt(7, needles = 3, mussels = 1, leeches = 2),
            salt(12, leeches = 4, kind = PackKind.SWARM), salt(9, panbacks = 2, mussels = 2), salt(12, panbacks = 1, needles = 2, leeches = 2, kind = PackKind.HORDE),
            salt(6, needles = 2, mussels = 3, leeches = 3, kind = PackKind.AMBUSH), salt(10, panbacks = 2, needles = 3, mussels = 2, leeches = 3)
        ),
        firstClearReward = ActReward(shards = 110)
    ),
    EMPTY_SLUICE(
        title = "The Empty Sluice",
        levels = 13..17,
        theme = ArenaDungeon.FROSTSPIRE_SANCTUM,
        goalType = ActGoalType.BOSS,
        goalText = "Find what walks in the gate.",
        // Light ones in numbers, so that the drain has somebody to drag
        waves = listOf(
            salt(9), salt(8, panbacks = 1), salt(13, needles = 1, kind = PackKind.SWARM),
            salt(8, mussels = 2), salt(12, leeches = 2, kind = PackKind.SWARM), salt(8, panbacks = 2, needles = 1),
            salt(9, needles = 3, kind = PackKind.AMBUSH), salt(14, mussels = 1, kind = PackKind.HORDE), salt(8, panbacks = 1, mussels = 1, leeches = 2),
            salt(13, needles = 2, kind = PackKind.SWARM), salt(9, panbacks = 2, leeches = 2), salt(9, needles = 2, mussels = 2),
            salt(14, panbacks = 1, leeches = 3, kind = PackKind.HORDE), ActWave(mapOf(ArenaEnemyType.IMP to 5, ArenaEnemyType.BOSS to 1))
        ),
        firstClearReward = ActReward(shards = 140)
    ),

    // --- Act 3, the Hanging Furnace ---
    BELL_FOUNDRY(
        title = "The Bell Foundry",
        levels = 14..18,
        theme = ArenaDungeon.MOLTEN_FOUNDRY,
        goalType = ActGoalType.CLEAR,
        goalText = "Follow the ringing. Stop the ringers.",
        waves = listOf(
            bronze(9), bronze(8, ringers = 1), bronze(13, choirs = 1, kind = PackKind.SWARM),
            bronze(8, brutes = 1, ringers = 1), bronze(9, choirs = 2, ringers = 1), bronze(14, ringers = 2, kind = PackKind.SWARM),
            bronze(8, brutes = 2, choirs = 1), bronze(10, choirs = 2, ringers = 1, kind = PackKind.AMBUSH), bronze(13, brutes = 1, ringers = 2, kind = PackKind.HORDE),
            bronze(8, brutes = 1, choirs = 2, ringers = 1), bronze(15, ringers = 2, kind = PackKind.SWARM), bronze(9, brutes = 2, choirs = 1, ringers = 1),
            bronze(14, brutes = 1, choirs = 2, ringers = 1, kind = PackKind.HORDE), bronze(10, brutes = 2, choirs = 2, ringers = 2)
        ),
        firstClearReward = ActReward(shards = 150)
    ),
    CHAIN_WALK(
        title = "The Chain Walk",
        levels = 15..19,
        theme = ArenaDungeon.MOLTEN_FOUNDRY,
        goalType = ActGoalType.CLEAR,
        goalText = "Cross the hanging walks. Watch the cranes.",
        // Tight groups, so that a mould has something to fall on
        waves = listOf(
            bronze(10), bronze(9, shields = 2), bronze(15, kind = PackKind.SWARM),
            bronze(9, choirs = 2, shields = 1), bronze(9, brutes = 1, ringers = 1), bronze(15, choirs = 1, ringers = 1, kind = PackKind.SWARM),
            bronze(9, brutes = 2, shields = 2), bronze(11, choirs = 3, kind = PackKind.AMBUSH), bronze(14, brutes = 1, ringers = 1, shields = 2, kind = PackKind.HORDE),
            bronze(9, choirs = 2, ringers = 2), bronze(16, brutes = 1, ringers = 1, kind = PackKind.SWARM), bronze(9, brutes = 2, choirs = 1, shields = 2),
            bronze(15, choirs = 2, ringers = 1, shields = 1, kind = PackKind.HORDE), bronze(11, brutes = 2, choirs = 2, ringers = 1, shields = 2)
        ),
        firstClearReward = ActReward(shards = 160)
    ),
    BLACK_BELFRY(
        title = "The Black Belfry",
        levels = 16..20,
        theme = ArenaDungeon.MOLTEN_FOUNDRY,
        goalType = ActGoalType.BOSS,
        goalText = "Climb down to the last bell. Make her stop.",
        // Everything the act has taught, one room of each, and then both at once with her
        waves = listOf(
            bronze(10), bronze(9, ringers = 1), bronze(14, choirs = 1, kind = PackKind.SWARM),
            bronze(9, choirs = 1, shields = 1), bronze(13, ringers = 1, kind = PackKind.SWARM), bronze(8, brutes = 1, choirs = 1, shields = 1),
            bronze(10, choirs = 2, ringers = 1, kind = PackKind.AMBUSH), bronze(14, brutes = 1, ringers = 1, kind = PackKind.HORDE), bronze(8, brutes = 1, choirs = 1, ringers = 1),
            bronze(14, choirs = 1, shields = 2, kind = PackKind.SWARM), bronze(9, brutes = 1, choirs = 2, ringers = 1), bronze(9, brutes = 1, choirs = 1, shields = 2),
            bronze(14, brutes = 1, choirs = 1, ringers = 1, kind = PackKind.HORDE), ActWave(mapOf(ArenaEnemyType.IMP to 5, ArenaEnemyType.BOSS to 1))
        ),
        firstClearReward = ActReward(shards = 180)
    );

    /** Which act the zone belongs to. */
    val act: Int get() = if (ordinal <= FORGE_DEPTHS.ordinal) 1 else if (ordinal <= EMPTY_SLUICE.ordinal) 2 else 3

    val totalEnemies: Int get() = waves.sumOf { it.total }

    /** Enemy and loot level here. Follows the hero, but never leaves the zone's own range. */
    fun enemyLevel(heroLevel: Int): Int = heroLevel.coerceIn(levels)

    companion object {
        fun fromId(raw: String?): ActOneZone? = entries.firstOrNull { it.name == raw }
    }
}

/** A quest is done by clearing its zone. The name is the id in the save file, so do not rename. */
enum class ActOneQuest(
    val title: String,
    val giver: String,
    val text: String,
    val zone: ActOneZone,
    val reward: ActReward,
    val unlocks: VillageService? = null
) {
    IMPS_IN_THE_FIELDS(
        title = "Imps in the Fields",
        giver = "Elder Edric",
        text = "Imps are burning our fields. Drive them out, so the merchant dares to come back.",
        zone = ActOneZone.ASHFORD_FIELDS,
        reward = ActReward(shards = 20, xp = 60),
        unlocks = VillageService.MERCHANT
    ),
    THE_MISSING_SMITH(
        title = "The Missing Smith",
        giver = "Elder Edric",
        text = "Our blacksmith went into the old mine and never came back. Bring Hilda home.",
        zone = ActOneZone.OLD_MINE,
        reward = ActReward(shards = 40, xp = 150),
        unlocks = VillageService.FORGE
    ),
    ASHES_OF_HOME(
        title = "Ashes of Home",
        giver = "Hilda the Smith",
        text = "Warlocks burned the village where I was born. Silence them, and my savings are yours.",
        zone = ActOneZone.BURNED_VILLAGE,
        reward = ActReward(shards = 80, xp = 320)
    ),
    THE_FORGE_WARDEN(
        title = "The Forge Warden",
        giver = "Hilda the Smith",
        text = "The imps crawl out of the great forge below. Slay the Warden that keeps it burning.",
        zone = ActOneZone.FORGE_DEPTHS,
        reward = ActReward(shards = 100, xp = 250)
    ),
    SALT_IN_THE_WELL(
        title = "Salt in the Well",
        giver = "Hilda the Smith",
        text = "There is salt in the well, and the stream tastes of the sea. Something has walked off with the sluice gate up on the white mountain. Its prints have eight legs. Follow them.",
        zone = ActOneZone.WHITE_FORD,
        reward = ActReward(shards = 110, xp = 420)
    ),
    TWO_SKIES(
        title = "Two Skies",
        giver = "Hilda the Smith",
        text = "Above the ford the pans lie so still that you walk between two skies. Count the birds in both. If there is one more under your boots, step aside. And bring your blade hot. The water up there is waiting to boil.",
        zone = ActOneZone.MIRROR_PANS,
        reward = ActReward(shards = 120, xp = 460)
    ),
    YELLOW_CLOTH(
        title = "Yellow Cloth",
        giver = "Hilda the Smith",
        text = "Salt cutters marked the way over the Rope Mile with yellow cloth, and for sixty years nobody sank. This spring four did. Somebody moves the poles. A true cloth dances in the wind. If one hangs still, hit it before you trust it.",
        zone = ActOneZone.ROPE_MILE,
        reward = ActReward(shards = 130, xp = 520)
    ),
    THE_MISSING_GATE(
        title = "The Missing Gate",
        giver = "Nell the Sluice Keeper",
        text = "I kept that gate for forty years, and one night it stood up and left. The water has no master now. It climbs when you stand still. There is a wheel in every chamber: strike it until it turns, and the floor drinks. Go up and see where my gate has gone.",
        zone = ActOneZone.EMPTY_SLUICE,
        reward = ActReward(shards = 140, xp = 580)
    ),
    THE_BELL_BELOW(
        title = "The Bell Below",
        giver = "Nell the Sluice Keeper",
        text = "The basin ran dry, and there are chains at the bottom. They go down into the dark, and it is warm there, and something is ringing. Nobody casts bells under a mountain for people. Mind the channels in the floor when it rings. That is no water.",
        zone = ActOneZone.BELL_FOUNDRY,
        reward = ActReward(shards = 150, xp = 640)
    ),
    WHAT_HOLDS_IT_UP(
        title = "What Holds It Up",
        giver = "Hilda the Smith",
        text = "Past the foundry there is no ground at all, only iron walks in chains as thick as you are. The cranes above still work, and nobody is holding the levers. When a shadow grows around your boots, move. Better yet, let something else stand there. And strike the moulds before they cool. Good bronze should not go to waste.",
        zone = ActOneZone.CHAIN_WALK,
        reward = ActReward(shards = 160, xp = 700)
    ),
    THE_LAST_BELL(
        title = "The Last Bell",
        giver = "Nell the Sluice Keeper",
        text = "They cast bells for every town that burned, and when nobody was left to ring them, one of the smiths climbed into the last. She has worn it ever since. Quench it and it cracks. Or stand still until a crane takes aim, and then let her have the place. When she strikes herself, look for the gap in the sound.",
        zone = ActOneZone.BLACK_BELFRY,
        reward = ActReward(shards = 180, xp = 780)
    );

    companion object {
        fun fromId(raw: String?): ActOneQuest? = entries.firstOrNull { it.name == raw }
    }
}

/** What is saved about Act 1. The default is a new game. Save the enum names. */
data class ActOneProgress(
    val clearedZones: Set<ActOneZone> = emptySet(),
    val acceptedQuests: Set<ActOneQuest> = emptySet(),
    val doneQuests: Set<ActOneQuest> = emptySet(),
    val services: Set<VillageService> = emptySet(),
    val favours: Map<Favour, FavourState> = emptyMap()
) {
    val isComplete: Boolean get() = ActOneZone.entries.all { it.act > 1 || it in clearedZones }

    companion object {
        /** For a save made before Act 1 existed: the act starts from the beginning, but crafting stays open. */
        fun forOldSave(): ActOneProgress = ActOneProgress(services = setOf(VillageService.FORGE))

        /** Reads saved names. Unknown names and impossible combinations are dropped, never an error. */
        fun fromSaved(
            clearedZones: Collection<String>,
            acceptedQuests: Collection<String>,
            doneQuests: Collection<String>,
            services: Collection<String>
        ): ActOneProgress {
            val cleared = ActOneZone.entries.takeWhile { it.name in clearedZones }.toSet()
            val done = ActOneQuest.entries.filter { it.name in doneQuests && it.zone in cleared }.toSet()
            val accepted = ActOneQuest.entries.filter {
                it.name in acceptedQuests && it !in done && ActOneRules.isOpen(cleared, it.zone)
            }.toSet()
            val open = VillageService.entries.filter { it.name in services } + done.mapNotNull { it.unlocks }
            return ActOneProgress(cleared, accepted, done, open.toSet())
        }
    }
}

/** One visit to a zone. It is not saved: leaving or dying starts the zone again. */
data class ActOneRun(
    val zone: ActOneZone,
    val waveIndex: Int = 0,
    val killed: Map<ArenaEnemyType, Int> = emptyMap(),
    /** Set when the zone is played hotter, after the act. */
    val firing: Firing? = null
) {
    val isCleared: Boolean get() = waveIndex >= zone.waves.size
    val wave: ActWave? get() = zone.waves.getOrNull(waveIndex)
}

/** The new progress, and the reward to give now. The reward is null when there is nothing to give. */
data class ActOneResult(val progress: ActOneProgress, val reward: ActReward? = null)

/** What the game should point the player at. */
sealed interface ActOneStep {
    val hint: String

    data class HandIn(val quest: ActOneQuest) : ActOneStep {
        override val hint get() = "Return to ${quest.giver}"
    }

    data class Accept(val quest: ActOneQuest) : ActOneStep {
        override val hint get() = "Speak with ${quest.giver}"
    }

    data class Play(val zone: ActOneZone) : ActOneStep {
        override val hint get() = "Go to ${zone.title}"
    }

    data object ActComplete : ActOneStep {
        override val hint get() = "The bells are silent. Something deeper down has noticed"
    }
}

object ActOneRules {
    /** A zone has many more kills than an old arena run, so each kill gives less. */
    const val KILL_XP_MULT = 0.35f

    /** The Warden ends the act, so the fight has to last longer than in the old arena. */
    const val BOSS_HP_MULT = 11f
    const val BOSS_DAMAGE_MULT = 1.25f

    /** Enemies take turns on the maps, so each of them hits harder than in the arena. Their life is in MobRules. */
    const val ENEMY_DAMAGE_MULT = 2.4f

    /**
     * The first zone teaches, the others ask for more each time: how hard enemies hit and how much they take.
     * Imps only hit harder, because a horde should still fall like grass.
     */
    val HARDER_HITS = listOf(1f, 1.65f, 2.2f, 2.35f, 2.8f, 2.9f, 3.0f, 3.1f, 3.2f, 3.3f, 3.3f)
    /** Resistance that each zone takes away. */
    val PRESSURE = listOf(0f, 0.05f, 0.10f, 0.15f, 0.20f, 0.22f, 0.25f, 0.27f, 0.29f, 0.31f, 0.32f)
    val MORE_LIFE = listOf(1f, 1.2f, 1.4f, 1.55f, 2.3f, 2.4f, 2.5f, 2.6f, 2.75f, 2.9f, 2.9f)
    const val BOSS_HARDER = 1.2f
    const val BOSS_LONGER = 1.5f
    const val FORGE_HARDER = 2.2f
    const val FORGE_LONGER = 1.25f

    fun pressure(zone: ActOneZone, firing: Firing?): Float =
        if (firing != null) FiringRules.PRESSURE + FiringRules.PRESSURE_PER_STEP * firing.step else PRESSURE[zone.ordinal]

    fun hardened(e: ArenaEnemy, zone: ActOneZone, forge: Boolean): ArenaEnemy {
        val boss = e.type == ArenaEnemyType.BOSS
        val hits = if (forge) FORGE_HARDER else if (boss) BOSS_HARDER else HARDER_HITS[zone.ordinal]
        val life = if (e.type == ArenaEnemyType.IMP) 1f else if (forge) FORGE_LONGER else if (boss) BOSS_LONGER else MORE_LIFE[zone.ordinal]
        return e.copy(damage = e.damage * hits, hp = e.hp * life, maxHp = e.maxHp * life)
    }

    internal fun isOpen(cleared: Set<ActOneZone>, zone: ActOneZone): Boolean =
        ActOneZone.entries.take(zone.ordinal).all { it in cleared }

    /** Cleared zones stay open and can be played again. */
    fun openZones(progress: ActOneProgress): List<ActOneZone> =
        ActOneZone.entries.filter { isOpen(progress.clearedZones, it) }

    /** Null when the zone is still locked. A quest is not needed, so nobody can get stuck. */
    fun startZone(progress: ActOneProgress, zone: ActOneZone): ActOneRun? =
        if (isOpen(progress.clearedZones, zone)) ActOneRun(zone) else null

    /** Counts a kill and moves to the next wave when the pack is dead. Kills that do not belong are ignored. */
    fun recordKill(run: ActOneRun, type: ArenaEnemyType): ActOneRun {
        val wave = run.wave ?: return run
        val count = (run.killed[type] ?: 0) + 1
        if (count > (wave.enemies[type] ?: 0)) return run
        val killed = run.killed + (type to count)
        return if (killed.values.sum() >= wave.total) run.copy(waveIndex = run.waveIndex + 1, killed = emptyMap())
        else run.copy(killed = killed)
    }

    /** A new try after dying. The Warden can be fought again at once; other waves start the zone over. */
    fun retry(run: ActOneRun): ActOneRun {
        val atBoss = run.wave?.enemies?.containsKey(ArenaEnemyType.BOSS) == true
        return ActOneRun(run.zone, if (atBoss) run.waveIndex else 0)
    }

    /** Saves a finished run. The chest is given the first time only. */
    fun recordZoneClear(progress: ActOneProgress, run: ActOneRun): ActOneResult {
        if (!run.isCleared || run.zone in progress.clearedZones || !isOpen(progress.clearedZones, run.zone)) {
            return ActOneResult(progress)
        }
        return ActOneResult(progress.copy(clearedZones = progress.clearedZones + run.zone), run.zone.firstClearReward)
    }

    /** Quests that can be accepted now: their zone is open and they are not taken yet. */
    fun availableQuests(progress: ActOneProgress): List<ActOneQuest> = ActOneQuest.entries.filter {
        it !in progress.acceptedQuests && it !in progress.doneQuests && isOpen(progress.clearedZones, it.zone)
    }

    fun acceptQuest(progress: ActOneProgress, quest: ActOneQuest): ActOneProgress =
        if (quest in availableQuests(progress)) progress.copy(acceptedQuests = progress.acceptedQuests + quest)
        else progress

    fun canHandIn(progress: ActOneProgress, quest: ActOneQuest): Boolean =
        quest in progress.acceptedQuests && quest !in progress.doneQuests && quest.zone in progress.clearedZones

    fun handInQuest(progress: ActOneProgress, quest: ActOneQuest): ActOneResult {
        if (!canHandIn(progress, quest)) return ActOneResult(progress)
        return ActOneResult(
            progress.copy(
                acceptedQuests = progress.acceptedQuests - quest,
                doneQuests = progress.doneQuests + quest,
                services = progress.services + setOfNotNull(quest.unlocks)
            ),
            quest.reward
        )
    }

    /** Hand in first, then take new quests, then play the first zone that is not cleared. */
    fun nextStep(progress: ActOneProgress): ActOneStep {
        ActOneQuest.entries.firstOrNull { canHandIn(progress, it) }?.let { return ActOneStep.HandIn(it) }
        availableQuests(progress).firstOrNull()?.let { return ActOneStep.Accept(it) }
        return ActOneZone.entries.firstOrNull { it !in progress.clearedZones }
            ?.let { ActOneStep.Play(it) } ?: ActOneStep.ActComplete
    }
}

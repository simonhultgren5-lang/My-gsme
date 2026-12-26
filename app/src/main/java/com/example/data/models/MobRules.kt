package com.example.data.models

import kotlin.random.Random

enum class MobRank(val life: Float, val damage: Float, val speed: Float, val size: Float, val loot: Float) {
    NORMAL(1f, 1f, 1f, 1f, 1f),
    EMPOWERED(1.35f, 1.1f, 1.05f, 1.1f, 2f),
    ELITE(7f, 1.15f, 0.88f, 1.4f, 10f),
    BOSS(1f, 1f, 1f, 1f, 25f)
}

enum class MobMood { IDLE, ALARM, CHASE, CIRCLE, FLEE, RAGE, STUNNED }

/** How a pack is made up and where it stands. */
enum class PackKind { PACK, SWARM, GUARD, AMBUSH, HORDE }

/**
 * What makes an enemy special. [moves] means the answer is to step away; an enemy never has two of those.
 * [pack] powers can be shared by a whole pack. [from] is the first zone it is met in.
 */
enum class MobPower(val title: String, val text: String, val from: Int, val moves: Boolean = false, val pack: Boolean = false, private val wet: String? = null) {
    CINDER_STEPS("Cinder Steps", "Leaves burning ground behind it.", 0, moves = true, wet = "Scalding Steps"),
    LAST_EMBER("Last Ember", "Bursts a moment after it dies.", 0, moves = true, pack = true, wet = "Last Breath"),
    BLOOD_RUSH("Blood Rush", "Gets faster as it bleeds.", 0, pack = true),
    HEAT_THIEF("Heat Thief", "Its blows steal your heat.", 1, pack = true),
    SLAG_SKIN("Slag Skin", "Hard shell. Quench at orange or white to break it.", 1, wet = "Salt Skin"),
    OATH("Oath", "Its guards take less damage while it lives.", 1),
    CINDER_CALL("Cinder Call", "Calls imps when it is hurt.", 1, wet = "Herd Call"),
    COLD_IRON("Cold Iron", "Cools your blade when you stand near.", 1, pack = true),
    WHITE_HUNGER("White Hunger", "Feeds on white heat. Any quench cracks it open.", 2, pack = true),
    ASH_STEP("Ash Step", "Marks the ground behind you, then appears there.", 2, moves = true, wet = "Mist Step"),
    TWICE_CAST("Twice Cast", "Splits in two when it dies.", 2, wet = "Twice Born"),
    CHAIN_GANG("Chain Gang", "Burning chains bind it to its guards.", 2, moves = true, wet = "Rope Gang");

    /** The same power has another name among the creatures of the salt. */
    fun called(act: Int): String = if (act == 2) wet ?: title else title
}

/** What an enemy is thinking. Decisions are made a few times each second; the feet move every step. */
data class MobMind(
    val homeX: Float = 0f, val homeY: Float = 0f,
    val thinkIn: Float = 0f,
    /** Where to stand: relative to the hero when [track], else a point on the floor. */
    val goalX: Float = 0f, val goalY: Float = 0f, val track: Boolean = true, val pace: Float = 1f,
    val alarm: Float = 0f, val flee: Float = 0f, val fleeCd: Float = 0f, val rage: Float = 0f,
    val moveCd: Float = 0f, val powerCd: Float = 1.5f, val open: Float = 0f, val trailCd: Float = 0f,
    val lastX: Float = 0f, val lastY: Float = 0f, val stuck: Int = 0, val detour: Float = 0f, val side: Float = 1f,
    val lost: Float = 0f, val combo: Int = 0, val calls: Int = 0, val phase: Int = 0,
    val shaken: Boolean = false, val lastMove: MobMove = MobMove.NONE,
    val ambush: Boolean = false, val called: Boolean = false, val patient: Long = 0L,
    /** An Underwing: how long it still lies above the surface. */
    val up: Float = 0f,
    /** Seconds he has been ready to strike without getting his turn. */
    val waited: Float = 0f
)

object MobRules {
    /** Life of ordinary zone enemies, of imps, and of the weak imps in swarms and hordes. Tune the length of zones here. */
    const val LIFE = 2.2f
    const val IMP_LIFE = 1.3f
    const val WEAK_LIFE = 0.45f
    const val WEAK_DAMAGE = 0.7f
    const val WEAK_SIZE = 0.85f
    const val WARD_TAKES = 0.45f
    const val OPEN_TAKES = 1.6f
    const val OPEN_SECONDS = 4f
    const val THIEF_STEALS = 35f
    const val COLD_REACH = 0.42f
    const val COLD_PER_SECOND = 10f
    const val HUNGER_REACH = 0.8f

    /** How many enemies may attack at the same time. */
    fun maxAttackers(level: Int): Int = when {
        level < 5 -> 2
        level < 10 -> 3
        level < 20 -> 4
        else -> 5
    }

    /** No two blows of ordinary enemies reach the hero closer than this, so that each can be seen and answered.
     * 340 ms is what is wanted. The hero walks while they leap and shoot, which moves the blow a little, so a little more is booked. */
    const val LANDING_GAP = 0.38f
    /** How much one second of waiting is worth in the line, against how close he stands. */
    const val WAIT_WORTH = 0.65f

    /** Seconds between two attacks starting. */
    fun attackGap(level: Int): Float = if (level < 5) 0.35f else if (level < 10) 0.28f else 0.2f

    private val forbidden: List<Set<MobPower>> = listOf(
        // Without heat there is no answer to these
        setOf(MobPower.COLD_IRON, MobPower.SLAG_SKIN),
        setOf(MobPower.COLD_IRON, MobPower.WHITE_HUNGER),
        setOf(MobPower.COLD_IRON, MobPower.HEAT_THIEF),
        setOf(MobPower.HEAT_THIEF, MobPower.SLAG_SKIN),
        // Too fast, too many bodies, or too long
        setOf(MobPower.BLOOD_RUSH, MobPower.ASH_STEP),
        setOf(MobPower.CINDER_CALL, MobPower.TWICE_CAST),
        setOf(MobPower.OATH, MobPower.CHAIN_GANG),
        setOf(MobPower.OATH, MobPower.SLAG_SKIN)
    )

    fun fair(powers: Collection<MobPower>): Boolean =
        powers.count { it.moves } <= 1 && powers.toSet().size == powers.size && forbidden.none { powers.containsAll(it) }

    fun fits(type: ArenaEnemyType, power: MobPower): Boolean = if (type == ArenaEnemyType.UNDERWING || type == ArenaEnemyType.LEECH) power in deep else when (power) {
        MobPower.SLAG_SKIN -> type == ArenaEnemyType.IMP || type == ArenaEnemyType.WARLOCK
        MobPower.CINDER_STEPS -> type != ArenaEnemyType.WARLOCK
        else -> true
    }

    /** What makes sense for somebody who is mostly under water. */
    private val deep = setOf(MobPower.LAST_EMBER, MobPower.BLOOD_RUSH, MobPower.HEAT_THIEF, MobPower.OATH, MobPower.TWICE_CAST)

    fun rollPowers(type: ArenaEnemyType, zone: Int, count: Int, dice: Random, pack: Boolean = false): List<MobPower> {
        val picked = mutableListOf<MobPower>()
        for (p in MobPower.entries.filter { it.from <= zone && fits(type, it) && (!pack || it.pack) }.shuffled(dice)) {
            if (picked.size < count && fair(picked + p)) picked += p
        }
        return picked
    }

    private val first = listOf("Kiln", "Slag", "Soot", "Cinder", "Rust", "Char", "Ember", "Grate", "Tallow", "Clinker", "Smoke", "Anvil")
    private val second = listOf("Maw", "Knuckle", "Tongue", "Hook", "Widow", "Gnasher", "Crown", "Splinter", "Hound", "Grin", "Tooth", "Lantern")
    private val salt = listOf("Brine", "Salt", "Tide", "Silt", "Shell", "Rope", "Pale", "Winch", "Reed", "Kelp", "Drown", "Ebb")
    private val bronze = listOf("Knell", "Bronze", "Dross", "Clapper", "Crucible", "Vesper", "Mould", "Chime", "Tin", "Requiem", "Cope", "Sexton")
    fun name(dice: Random, act: Int = 1): String = (when (act) { 2 -> salt; 3 -> bronze; else -> first }).random(dice) + " " + second.random(dice)

    /** Swings cannot stop these. */
    fun standsFirm(e: ArenaEnemy): Boolean =
        e.shell || e.under || e.type == ArenaEnemyType.BOSS || e.rank == MobRank.ELITE || (e.type == ArenaEnemyType.SHIELDBEARER && e.takes < 0.5f)

    /** Any quench that lands cracks a White Hunger open. */
    fun quenched(e: ArenaEnemy): ArenaEnemy =
        if (MobPower.WHITE_HUNGER in e.powers) e.copy(mind = e.mind.copy(open = OPEN_SECONDS)) else e

    /** Thrown up on the surface by a quench: whatever it was about to do is over. */
    fun risen(e: ArenaEnemy): ArenaEnemy = if (!e.under) e else e.copy(
        telegraphTimer = 0f, move = MobMove.NONE, restTimer = 0f, mind = e.mind.copy(up = MobMove.THROWN_UP, moveCd = 1.5f)
    )

    fun hasShell(type: ArenaEnemyType, powers: List<MobPower>): Boolean = type == ArenaEnemyType.BRUTE || MobPower.SLAG_SKIN in powers

    /** An elite or the Warden keeps part of its wounds when the hero dies, so every try counts. */
    private const val WOUNDS_KEPT = 0.6f

    /** Calm at its own place again, after the hero has died. */
    fun asleep(e: ArenaEnemy): ArenaEnemy = e.copy(
        x = e.mind.homeX, y = e.mind.homeY,
        hp = if (e.rank == MobRank.ELITE || e.rank == MobRank.BOSS) e.maxHp - (e.maxHp - e.hp) * WOUNDS_KEPT else e.maxHp,
        awake = false, telegraphTimer = 0f, burnTimer = 0f, staggerTimer = 0f,
        shell = hasShell(e.type, e.powers) || Hinge.isIt(e) || Mother.isIt(e), knockVx = 0f, knockVy = 0f, move = MobMove.NONE, moveTimer = 0f, restTimer = 0f,
        mood = MobMood.IDLE, takes = 1f, enraged = false, speed = e.type.speed * e.rank.speed,
        mind = MobMind(homeX = e.mind.homeX, homeY = e.mind.homeY, ambush = e.mind.ambush, side = e.mind.side)
    )

    /** Turns the plan of a zone into enemies. Enemy number i in the map gets the id i + 1. */
    fun muster(zone: ActOneZone, map: ActMap, level: Int, dice: Random = Random): List<ArenaEnemy> {
        val byPack = map.spawns.groupBy { it.pack }
        val firstRoom = map.fightRooms.first()
        val open = byPack.filter { (_, s) -> s[0].room != firstRoom && s.none { it.type == ArenaEnemyType.BOSS } }
        val rooms = map.fightRooms.filter { r -> open.values.any { it[0].room == r } }
        val hasBoss = map.spawns.any { it.type == ArenaEnemyType.BOSS }

        // An elite waits in the last room, or before the boss. From the second zone there is one more halfway.
        val eliteRooms = if (zone.ordinal == 0) listOf(rooms.last()) else listOf(rooms.last(), rooms[rooms.size / 2 - 1])
        val leaders = mutableMapOf<Int, Triple<Int, List<MobPower>, String>>()
        eliteRooms.forEachIndexed { n, room ->
            val pack = open.filter { it.value[0].room == room }.maxBy { it.value.size }.key
            val at = map.spawns.indices.filter { map.spawns[it].pack == pack && map.spawns[it].type != ArenaEnemyType.MENDER }
            val type = at.map { map.spawns[it].type }.distinct().random(dice)
            val count = if (zone.ordinal == 0) 1 else if (hasBoss && n == 0) 3 else 2
            leaders[at.first { map.spawns[it].type == type }] = Triple(pack, rollPowers(type, zone.ordinal, count, dice), name(dice, zone.act))
        }
        // About one room in three has a pack that shares a power
        val shared = rooms.filter { it !in eliteRooms }.shuffled(dice).take((map.fightRooms.size / 3).coerceAtLeast(1)).associate { room ->
            val pack = open.filter { it.value[0].room == room }.keys.random(dice)
            pack to rollPowers(ArenaEnemyType.IMP, zone.ordinal, 1, dice, pack = true)
        }

        return map.spawns.mapIndexed { i, s ->
            val leader = leaders[i]
            val rank = when {
                s.type == ArenaEnemyType.BOSS -> MobRank.BOSS
                leader != null -> MobRank.ELITE
                s.pack in shared -> MobRank.EMPOWERED
                else -> MobRank.NORMAL
            }
            val powers = leader?.second ?: shared[s.pack].orEmpty()
            val kind = zone.waves[s.pack].kind
            val weak = rank != MobRank.ELITE && s.type == ArenaEnemyType.IMP && (kind == PackKind.SWARM || kind == PackKind.HORDE)
            make(
                i + 1L, s.type, s.x, s.y, level, rank, powers, leader?.third, weak,
                // Already heavy bodies grow less
                more = if (rank == MobRank.ELITE && s.type == ArenaEnemyType.BRUTE) 0.75f else 1f
            ).let {
                it.copy(
                    awake = false, room = s.room, pack = s.pack,
                    mind = it.mind.copy(ambush = kind == PackKind.AMBUSH, thinkIn = dice.nextFloat())
                )
            }
        }
    }

    fun make(
        id: Long, type: ArenaEnemyType, x: Float, y: Float, level: Int, rank: MobRank = MobRank.NORMAL,
        powers: List<MobPower> = emptyList(), title: String? = null, weak: Boolean = false, more: Float = 1f
    ): ArenaEnemy {
        val boss = type == ArenaEnemyType.BOSS
        val hp = type.baseHp * LootBalanceConfig.enemyHpScale(level) * more * rank.life *
            (if (boss) ActOneRules.BOSS_HP_MULT else if (type == ArenaEnemyType.IMP) IMP_LIFE else LIFE) * if (weak) WEAK_LIFE else 1f
        return ArenaEnemy(
            id = id, type = type, x = x, y = y, hp = hp, maxHp = hp,
            damage = type.baseDamage * LootBalanceConfig.enemyDamageScale(level) * rank.damage *
                (if (boss) ActOneRules.BOSS_DAMAGE_MULT else ActOneRules.ENEMY_DAMAGE_MULT) * if (weak) WEAK_DAMAGE else 1f,
            speed = type.speed * rank.speed,
            shell = hasShell(type, powers),
            rank = rank, title = title, powers = powers,
            size = rank.size * if (weak) WEAK_SIZE else 1f,
            lootWeight = if (weak) 0.5f * rank.loot else rank.loot,
            mind = MobMind(homeX = x, homeY = y, lastX = x, lastY = y, side = if (id % 2 == 0L) 1f else -1f)
        )
    }
}

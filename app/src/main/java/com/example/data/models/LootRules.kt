package com.example.data.models

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** What drops, from whom, and when it may be taken. */
object LootRules {
    /** Two enemies in each zone may hide an item, so one zone gives about one. */
    const val SURPRISE_CHANCE = 0.5f
    const val SECOND_GEM_CHANCE = 0.5f
    const val CHEST_SHARDS = 20
    /** One kill in four drops a pile. With 3 to 5 shards that is one shard for each kill, as before. */
    const val PILE_CHANCE = 0.25f
    const val WARDEN_PILE = 12
    const val ELITE_PILE = 8
    /** Everything lies on the floor for a moment, so a drop is seen before it is picked up. */
    const val PICK_UP_AFTER = 0.3f
    const val PICK_UP_RANGE = 0.14f
    /** How close to a beam the hero must stand, and how far away awake enemies must be. */
    const val TAKE_RANGE = 0.34f
    const val SAFE_RANGE = 1.0f

    /** The first two traits a hero ever sees ask the game's own question: let go often, or hold on? */
    val FIRST_PAIR = listOf(TraitId.BOIL_OVER, TraitId.COLD_BITE)

    fun roll(trait: TraitId, kind: ItemKind = ItemKind.MARKED, random: Random = Random, tier: Int = 1): Item = StatRules.filled(Item(
        id = ItemRules.newId(),
        slot = trait.slot,
        kind = kind,
        trait = trait,
        quality = if (kind == ItemKind.LIVING) 2 + random.nextInt(2) else when (random.nextFloat()) {
            in 0f..0.30f -> 0
            in 0.30f..0.70f -> 1
            in 0.70f..0.92f -> 2
            else -> ItemRules.MAX_QUALITY
        },
        // A sledge is always a hammer
        look = if (trait == TraitId.SLEDGE_RHYTHM) 3 else 1 + random.nextInt(if (trait.slot == EquipmentSlot.WEAPON) 2 else 3)
    ), tier, random)

    /**
     * How far the hero has come: 1 is Act 1, 4 is the endgame. Acts 2 and 3 are not built yet, so the great forge stands in for them,
     * and what belongs there is found on its steps.
     */
    fun act(firing: Firing?): Int = if (firing == null) 1 else act(firing.step)
    /** What a zone may give: its own act, or the step of the great forge. */
    fun act(run: ActOneRun?): Int = if (run?.firing != null) act(run.firing) else run?.zone?.act ?: 1
    fun act(step: Int): Int = if (step <= 0) 1 else if (step < 5) 2 else if (step < 9) 3 else 4

    /** The great forge gives better stats than the act, and later acts will come in between. */
    fun tier(forge: Boolean): Int = if (forge) 2 else 1

    /** Two different traits. The first one is new to the hero as long as there are new ones. */
    fun pair(found: Set<TraitId>, living: Boolean = false, random: Random = Random, act: Int = 1, tier: Int = 1): List<Item> {
        if (found.isEmpty() && !living) return FIRST_PAIR.map { roll(it, random = random, tier = tier) }
        val pool = TraitId.pool(act)
        val first = (pool - found).ifEmpty { pool }.random(random)
        val second = (pool - first).random(random)
        return listOf(roll(first, if (living) ItemKind.LIVING else ItemKind.MARKED, random, tier), roll(second, random = random, tier = tier))
    }

    fun surprise(random: Random = Random, act: Int = 1, tier: Int = 1): Item = roll(TraitId.pool(act).random(random), random = random, tier = tier)

    /** Stronger enemies drop more. Enemies that a power called in drop nothing. */
    fun pile(e: ArenaEnemy, random: Random = Random): Int = when {
        e.type == ArenaEnemyType.BOSS -> WARDEN_PILE
        e.rank == MobRank.ELITE -> ELITE_PILE
        random.nextFloat() < PILE_CHANCE * e.lootWeight.coerceAtMost(2f) -> 3 + random.nextInt(3)
        else -> 0
    }

    /** One or two supports the hero lacks. Kindle is always the first, and the others come roughly in order. */
    fun zoneGems(owned: Set<SupportGemId>, random: Random = Random, act: Int = 1): List<SupportGemId> {
        val missing = (SupportGemId.entries.filter { it.act <= act } - owned).sortedWith(compareBy({ it.act }, { it.level }))
        val next = missing.take(1).filter { it == SupportGemId.KINDLE } + missing.filter { it != SupportGemId.KINDLE }.take(3).shuffled(random)
        return next.take(if (random.nextFloat() < SECOND_GEM_CHANCE) 2 else 1)
    }

    /** Who drops what in this zone: the carrier in a middle room, the support gems, and the hidden items. */
    fun giveLoot(
        enemies: List<ArenaEnemy>,
        map: ActMap,
        found: Set<TraitId>,
        owned: Set<SupportGemId>,
        random: Random = Random,
        act: Int = 1
    ): List<ArenaEnemy> {
        val middle = map.fightRooms.drop(1).dropLast(1)
        // Leaders carry a hidden item instead, so the beams come from someone else
        val normal = enemies.filter { it.type != ArenaEnemyType.BOSS && it.rank != MobRank.ELITE }
        val room = middle[middle.size / 3 + random.nextInt(maxOf(1, middle.size / 3))]
        val carrier = normal.filter { it.room == room }.random(random)
        val others = (normal - carrier).shuffled(random)
        val gems = others.filter { it.room != map.fightRooms.first() }.zip(zoneGems(owned, random, act)).associate { (e, gem) -> e.id to gem }
        val rest = others.filter { it.id !in gems }
        // Nothing may come before the very first choice, so then the hidden item is further in
        val surprises = if (found.isEmpty()) rest.filter { it.room > carrier.room }.take(1)
        else rest.take(2).filter { random.nextFloat() < SURPRISE_CHANCE }
        val leaders = enemies.filter { it.rank == MobRank.ELITE && (found.isNotEmpty() || it.room > carrier.room) }.map { it.id }.toSet()
        return enemies.map { it.copy(carrier = it.id == carrier.id, surprise = if (leaders.isNotEmpty()) it.id in leaders else it in surprises, gem = gems[it.id]) }
    }

    fun beams(ground: List<ArenaGroundLoot>): List<PendingChoice> =
        ground.mapNotNull { g -> g.item?.takeIf { g.beam }?.let { PendingChoice(it, g.pair) } }

    /** Moves loose loot from the floor to the hero. */
    fun pickUp(s: ArenaState, drops: List<ArenaGroundLoot>): ArenaState {
        if (drops.isEmpty()) return s
        val items = drops.mapNotNull { it.item }
        val (bag, vault) = VaultRules.settle(items + s.backpack, s.vault)
        return s.copy(
            groundLoot = s.groundLoot - drops.toSet(),
            backpack = bag,
            vault = vault,
            collectedLoot = s.collectedLoot + items,
            foundTraits = s.foundTraits + items.mapNotNull { it.trait },
            gems = s.gems.copy(owned = s.gems.owned + drops.mapNotNull { it.gem }),
            shards = s.shards + drops.sumOf { it.shards },
            pickups = s.pickups + drops.size
        )
    }

    /** Two places on the floor around a point, as far from each other as the room allows. */
    fun beamSpots(x: Float, y: Float, walk: (Float, Float) -> Pair<Float, Float>): List<Pair<Float, Float>> {
        val spots = (0 until 8).map { i ->
            val a = i * PI.toFloat() / 4f
            walk(x + cos(a) * 0.24f, y + sin(a) * 0.24f)
        }
        return spots.flatMap { a -> spots.map { b -> listOf(a, b) } }
            .maxByOrNull { (a, b) -> hypot(a.first - b.first, a.second - b.second) }!!
    }

    /** The beam the hero stands at, if it is quiet enough to choose. */
    fun beamInReach(s: ArenaState): ArenaGroundLoot? {
        val p = s.player
        if (s.phase != ArenaPhase.PLAYING) return null
        if (s.enemies.any { it.awake && it.hp > 0f && hypot(it.x - p.x, it.y - p.y) < SAFE_RANGE }) return null
        return s.groundLoot.filter { it.beam }.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            ?.takeIf { hypot(it.x - p.x, it.y - p.y) <= TAKE_RANGE }
    }
}

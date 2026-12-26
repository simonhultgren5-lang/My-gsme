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

    /** Every so many cleared zones from Act 2 on, two great finds lie at the end and the hero takes one. The first time comes at once. */
    const val GREAT_EVERY = 3
    const val FIRST_GREAT = 2
    /** Enemies in a zone that carry ordinary steel, besides those that always did. */
    const val STEEL = 5
    /** Of a hundred finds, how many are of each grade: common, uncommon, rare, epic, legendary, unique. One row for each act, 4 is the endgame. Act 1 has nothing above rare. */
    val ODDS = listOf(
        listOf(46f, 36f, 18f, 0f, 0f, 0f), listOf(28f, 37f, 27f, 6.5f, 0.9f, 0.6f),
        listOf(16f, 34f, 34f, 13f, 1.8f, 1.2f), listOf(8f, 26f, 39f, 20f, 4f, 3f)
    )
    /** Two traits that would cancel each other never share an item. */
    private val apart = listOf(setOf(TraitId.BOIL_OVER, TraitId.HELD_BREATH))

    /** [good] is a leader, a chest of salt or another find that is never plain steel. */
    fun grade(act: Int, good: Boolean, random: Random = Random): ItemKind {
        val row = ODDS[(act - 1).coerceIn(0, ODDS.size - 1)].mapIndexed { i, v -> if (good && i < ItemKind.MARKED.ordinal) 0f else v }
        var at = random.nextFloat() * row.sum()
        for ((i, v) in row.withIndex()) { if (at < v) return ItemKind.entries[i]; at -= v }
        return ItemKind.MARKED
    }

    fun find(act: Int, good: Boolean, random: Random = Random): Item = made(grade(act, good, random), act, random)

    fun made(kind: ItemKind, act: Int, random: Random = Random): Item = when {
        kind == ItemKind.UNIQUE -> roll(TraitId.uniques(act).random(random), kind, random, tier(act))
        kind == ItemKind.LEGENDARY -> {
            val first = TraitId.pool(act).random(random)
            // The second may come from the act after, or some places would only have one kind
            val second = TraitId.pool(act + 1).filter { it.slot == first.slot && it != first && setOf(it, first) !in apart }.ifEmpty { TraitId.pool(4).filter { it.slot == first.slot && it != first && setOf(it, first) !in apart } }.random(random)
            roll(first, kind, random, tier(act)).copy(also = second).let { if (second == TraitId.SLEDGE_RHYTHM && ItemRules.arms(it) != 3) it.copy(look = 3) else it }
        }
        kind.marked -> roll(TraitId.pool(act).random(random), kind, random, tier(act))
        else -> steel(kind, places(act).random(random), random, tier(act))
    }

    /** Where things from this act go. Nobody finds boots in Act 1, or helmets and rings before Act 3. */
    fun places(act: Int): List<EquipmentSlot> = EquipmentSlot.entries.filter { act >= when (it) { EquipmentSlot.BOOTS -> 2; EquipmentSlot.HELMET, EquipmentSlot.RING -> 3; else -> 1 } }

    /** Ordinary steel from an enemy. A place he has nothing for comes first, so that it does not stand empty for long. */
    fun steelDrop(s: ArenaState, onFloor: List<ArenaGroundLoot> = emptyList(), random: Random = Random): Item {
        val act = act(s.actRun, s.act)
        val has = (s.equipped.values + s.backpack + s.vault.flatten() + onFloor.mapNotNull { it.item }).map { it.slot }.toSet()
        val lacks = listOf(EquipmentSlot.BOOTS, EquipmentSlot.HELMET, EquipmentSlot.RING).firstOrNull { it in places(act) && it !in has }
        return if (lacks != null) steel(ItemKind.FINE, lacks, random, tier(act)) else find(act, good = false, random)
    }

    private fun steel(kind: ItemKind, slot: EquipmentSlot, random: Random, tier: Int): Item = StatRules.filled(
        Item(ItemRules.newId(), slot, kind, quality = random.nextInt(if (kind == ItemKind.PLAIN) 2 else 3), look = ItemRules.someLook(slot, kind, null, random)), tier, random
    )

    /** One legendary and one unique to choose between. New uniques first. */
    fun greatPair(found: Set<TraitId>, act: Int, pair: Int, random: Random = Random): List<PendingChoice> = listOf(
        PendingChoice(roll((TraitId.uniques(act) - found).ifEmpty { TraitId.uniques(act) }.random(random), ItemKind.UNIQUE, random, tier(act)), pair),
        PendingChoice(made(ItemKind.LEGENDARY, act, random), pair)
    )

    fun roll(trait: TraitId, kind: ItemKind = ItemKind.MARKED, random: Random = Random, tier: Int = 1): Item = StatRules.filled(Item(
        id = ItemRules.newId(),
        slot = trait.slot,
        kind = kind,
        trait = trait,
        quality = if (kind >= ItemKind.LIVING) 2 + random.nextInt(2) else when (random.nextFloat()) {
            in 0f..0.30f -> 0
            in 0.30f..0.70f -> 1
            in 0.70f..0.92f -> 2
            else -> ItemRules.MAX_QUALITY
        },
        look = ItemRules.someLook(trait.slot, kind, trait, random)
    ), tier, random)

    /**
     * How far the hero has come: 1 is Act 1, 4 is the endgame. The steps of the great forge count as the acts that they are as hard as.
     */
    /** What a zone may give: its own act. The great forge gives by the step, but never less than the act he has reached. */
    fun act(run: ActOneRun?, progress: ActOneProgress): Int = if (run?.firing != null) FiringRules.far(run.firing.step, progress) else run?.zone?.act ?: 1
    fun act(step: Int): Int = if (step <= 0) 1 else if (step < 5) 2 else if (step < 9) 3 else 4

    /** The act the hero is in: 1 until Act 1 is done, 2 until the Salt Stair is, then 3. */
    fun campaign(progress: ActOneProgress): Int = if (!progress.isComplete) 1 else if (ActOneZone.entries.all { it.act != 2 || it in progress.clearedZones }) 3 else 2

    /** Stat lines: 1 in Act 1, 2 after that, and the best lines from the endgame on, which is great-forge steps 9 to 12. */
    fun tier(act: Int): Int = if (act >= 4) StatRules.TOP_TIER else if (act > 1) 2 else 1

    /** Two different traits. The first one is new to the hero as long as there are new ones. */
    fun pair(found: Set<TraitId>, living: Boolean = false, random: Random = Random, act: Int = 1, tier: Int = 1): List<Item> {
        if (found.isEmpty() && !living) return FIRST_PAIR.map { roll(it, random = random, tier = tier) }
        val pool = TraitId.pool(act)
        val first = (pool - found).ifEmpty { pool }.random(random)
        val second = (pool - first).random(random)
        return listOf(roll(first, if (living) ItemKind.LIVING else ItemKind.MARKED, random, tier), roll(second, random = random, tier = tier))
    }

    fun surprise(random: Random = Random, act: Int = 1, tier: Int = 1): Item = grade(act, good = true, random).let { if (it == ItemKind.MARKED) roll(TraitId.pool(act).random(random), random = random, tier = tier) else made(it, act, random) }

    /** Stronger enemies drop more. Enemies that a power called in drop nothing. */
    fun pile(e: ArenaEnemy, random: Random = Random): Int = when {
        e.type == ArenaEnemyType.BOSS -> WARDEN_PILE
        e.rank == MobRank.ELITE -> ELITE_PILE
        random.nextFloat() < PILE_CHANCE * e.lootWeight.coerceAtMost(2f) -> 3 + random.nextInt(3)
        else -> 0
    }

    /** One or two supports the hero lacks. Kindle is always the first, and the others come roughly in order. */
    /** What the zone's supports are: ones he lacks, each with a grade, and when there are none left better copies of those he has. */
    fun gradedGems(owned: Set<SupportGemId>, grades: Map<SupportGemId, ItemKind>, random: Random = Random, act: Int = 1): List<Pair<SupportGemId, ItemKind>> {
        val new = zoneGems(owned, random, act).map { it to PassiveGems.grade(act, random) }
        if (new.isNotEmpty()) return new
        val kind = PassiveGems.grade(act, random)
        return listOfNotNull(owned.filter { (grades[it] ?: ItemKind.PLAIN) < kind }.ifEmpty { null }?.random(random)?.let { it to kind })
    }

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
        act: Int = 1,
        grades: Map<SupportGemId, ItemKind> = emptyMap(),
        ability: SkillGemId? = null
    ): List<ArenaEnemy> {
        val middle = map.fightRooms.drop(1).dropLast(1)
        // Leaders carry a hidden item instead, so the beams come from someone else
        val normal = enemies.filter { it.type != ArenaEnemyType.BOSS && it.rank != MobRank.ELITE }
        val room = middle[middle.size / 3 + random.nextInt(maxOf(1, middle.size / 3))]
        val carrier = normal.filter { it.room == room }.random(random)
        val others = (normal - carrier).shuffled(random)
        val gems = others.filter { it.room != map.fightRooms.first() }.zip(gradedGems(owned, grades, random, act)).associate { (e, gem) -> e.id to gem }
        val rest = others.filter { it.id !in gems }
        // Nothing may come before the very first choice, so then the hidden item is further in
        val surprises = if (found.isEmpty()) rest.filter { it.room > carrier.room }.take(1)
        else rest.take(2).filter { random.nextFloat() < SURPRISE_CHANCE }
        val leaders = enemies.filter { it.rank == MobRank.ELITE && (found.isNotEmpty() || it.room > carrier.room) }.map { it.id }.toSet()
        // Ordinary steel, once he has seen what a trait is
        val steel = if (found.isEmpty()) emptySet() else rest.drop(2).take(STEEL).map { it.id }.toSet()
        // Passive gems too, from the second zone on
        val stones = if (found.isEmpty()) emptyMap() else rest.drop(2 + STEEL).take(if (random.nextFloat() < PassiveGems.EXTRA_CHANCE) 3 else 2).associate { it.id to PassiveGems.roll(act, random) }
        // A new ability lies with someone in the first half of the zone, so there is time to try it
        val herald = if (ability == null) null else (rest.filter { it.id !in stones && it.id !in steel && it.room in 1..middle[middle.size / 2] }.ifEmpty { rest }).random(random).id
        return enemies.map { it.copy(ability = ability.takeIf { _ -> it.id == herald }, carrier = it.id == carrier.id, steel = it.id in steel, surprise = if (leaders.isNotEmpty()) it.id in leaders else it in surprises, gem = gems[it.id]?.first, gemKind = gems[it.id]?.second ?: ItemKind.PLAIN, stone = stones[it.id]) }
    }

    fun beams(ground: List<ArenaGroundLoot>): List<PendingChoice> =
        ground.mapNotNull { g -> g.item?.takeIf { g.beam }?.let { PendingChoice(it, g.pair) } }

    /** Moves loose loot from the floor to the hero. */
    fun pickUp(s: ArenaState, drops: List<ArenaGroundLoot>): ArenaState {
        if (drops.isEmpty()) return s
        val items = drops.mapNotNull { it.item }
        val (bag, vault) = VaultRules.settle(items + s.backpack, s.vault)
        val (pouch, melted) = PassiveGems.add(drops.fold(s.gems) { g, d -> if (d.gem != null) g.found(d.gem, d.gemKind) else g }, drops.mapNotNull { it.stone })
        // It goes straight into a free place
        val learnt = drops.mapNotNull { it.ability }.fold(pouch) { g, a -> GemRules.toggleSkill(g.copy(abilities = g.abilities + a), a, s.player.level).let { n -> if (a in g.skills) g else n } }
        return s.copy(
            groundLoot = s.groundLoot - drops.toSet(),
            backpack = bag,
            vault = vault,
            collectedLoot = s.collectedLoot + items,
            foundTraits = s.foundTraits + items.flatMap { listOfNotNull(it.trait, it.also) },
            gems = learnt,
            shards = s.shards + drops.sumOf { it.shards } + melted,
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

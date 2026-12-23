package com.example.data.models

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** What drops, from whom, and when it may be taken. */
object LootRules {
    const val SURPRISE_CHANCE = 1f / 3f
    const val CHEST_SHARDS = 20
    /** How close to a beam the hero must stand, and how far away awake enemies must be. */
    const val TAKE_RANGE = 0.34f
    const val SAFE_RANGE = 1.0f

    /** The first two traits a hero ever sees ask the game's own question: let go often, or hold on? */
    val FIRST_PAIR = listOf(TraitId.BOIL_OVER, TraitId.COLD_BITE)

    fun roll(trait: TraitId, kind: ItemKind = ItemKind.MARKED, random: Random = Random): Item = Item(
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
    )

    /** Two different traits. The first one is new to the hero as long as there are new ones. */
    fun pair(found: Set<TraitId>, living: Boolean = false, random: Random = Random): List<Item> {
        if (found.isEmpty() && !living) return FIRST_PAIR.map { roll(it, random = random) }
        val first = (TraitId.entries - found).ifEmpty { TraitId.entries }.random(random)
        val second = (TraitId.entries - first).random(random)
        return listOf(roll(first, if (living) ItemKind.LIVING else ItemKind.MARKED, random), roll(second, random = random))
    }

    fun surprise(random: Random = Random): Item = roll(TraitId.entries.random(random), random = random)

    /** One enemy in a middle room carries the choice. Sometimes another one hides an item. */
    fun giveLoot(enemies: List<ArenaEnemy>, map: ActMap, found: Set<TraitId>, random: Random = Random): List<ArenaEnemy> {
        val middle = map.fightRooms.drop(1).dropLast(1)
        val normal = enemies.filter { it.type != ArenaEnemyType.BOSS }
        val carrier = normal.filter { it.room == middle[middle.size / 3 + random.nextInt(maxOf(1, middle.size / 3))] }.random(random)
        // Nothing may disturb the first choice
        val surprise = if (found.isEmpty() || random.nextFloat() >= SURPRISE_CHANCE) null else (normal - carrier).random(random)
        return enemies.map { it.copy(carrier = it.id == carrier.id, surprise = it.id == surprise?.id) }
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

package com.example.data.models

import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** What is wrong with the fire this time. Each one changes how the hero has to fight, never only the numbers. */
enum class FiringFlaw(val title: String, val text: String) {
    SLAG_CRUST("Slag Crust", "One pack in three wears a hard shell. Orange cracks it."),
    BRITTLE_STEEL("Brittle Steel", "Any hit shakes out every fold."),
    COLD_DRAUGHT("Cold Draught", "Your blade cools almost at once. Keep striking."),
    FULL_KILN("Full Kiln", "Many more imps."),
    HUNGRY_DARK("Hungry Dark", "Two packs feed on white heat. Any quench cracks them open."),
    TWO_CROWNS("Two Crowns", "One more leader walks here.")
}

/** What the fire gives on top of the shards. */
enum class FiringPrize(val title: String, val text: String) {
    PURSE("Heavy purse", "Twice the shards."),
    FINE_STEEL("Fine steel", "The two beams are as strong as a find can be."),
    HIDDEN("Hidden finds", "Two more enemies carry an item."),
    LIVING("Living steel", "Choose one of two Living items at the end.")
}

data class Firing(val step: Int, val zone: ActOneZone, val flaws: Set<FiringFlaw>, val prize: FiringPrize)

/** [done] is the highest step that was won. [cards] are the three ways on, saved so that loading again cannot change them. */
data class FiringProgress(val done: Int = 0, val cards: List<Firing> = emptyList())

/**
 * After the Warden: Hilda relights the great forge, and the four zones burn hotter. Twelve steps, and then it is over.
 * No timers and nothing lost by staying away. Losing costs nothing but the walk.
 */
object FiringRules {
    const val STEPS = 12
    /** Everyone here is at least as strong as in the Forge Depths, whatever the zone was before. */
    const val LEVEL = 10
    const val LIFE_PER_STEP = 1.12f
    const val DAMAGE_PER_STEP = 1.07f
    const val DRAUGHT_COOL_AFTER = 0.8f
    const val MORE_IMPS = 0.4f
    const val PRIZE_PAIR = 3

    fun isOpen(act: ActOneProgress): Boolean = act.isComplete
    fun flawCount(step: Int): Int = if (step < 5) 1 else if (step < 9) 2 else 3
    fun shards(f: Firing): Int = (60 + 15 * f.step) * if (f.prize == FiringPrize.PURSE) 2 else 1

    /** The draught takes the heat that the shells ask for, so they never meet. */
    fun fair(flaws: Set<FiringFlaw>): Boolean = !flaws.containsAll(setOf(FiringFlaw.COLD_DRAUGHT, FiringFlaw.SLAG_CRUST))

    /** Three different ways to take the next step. Every third step gives Living steel, and the last one leads to the Warden. */
    fun cards(done: Int, random: Random = Random): List<Firing> {
        val step = (done + 1).coerceAtMost(STEPS)
        val zones = if (step == STEPS) List(3) { ActOneZone.FORGE_DEPTHS } else ActOneZone.entries.shuffled(random).take(3)
        val prizes = if (step % 3 == 0) List(3) { FiringPrize.LIVING } else (FiringPrize.entries - FiringPrize.LIVING).shuffled(random)
        val seen = mutableSetOf<Set<FiringFlaw>>()
        return zones.mapIndexed { i, zone ->
            var flaws: Set<FiringFlaw>
            do flaws = FiringFlaw.entries.shuffled(random).take(flawCount(step)).toSet() while (!fair(flaws) || flaws in seen)
            seen += flaws
            Firing(step, zone, flaws, prizes[i])
        }
    }

    /** Gives a finished act its first cards, and drops cards that do not belong to the next step. */
    fun ready(p: FiringProgress, act: ActOneProgress, random: Random = Random): FiringProgress {
        if (!isOpen(act)) return p.copy(cards = emptyList())
        val step = (p.done + 1).coerceAtMost(STEPS)
        return if (p.cards.size == 3 && p.cards.all { it.step == step }) p else p.copy(cards = cards(p.done, random))
    }

    fun won(p: FiringProgress, f: Firing, random: Random = Random): FiringProgress {
        val done = maxOf(p.done, f.step)
        return FiringProgress(done, cards(done, random))
    }

    /** More imps are put into the plan before anybody is made, so that a retry finds them again. */
    fun fill(map: ActMap, f: Firing, dice: Random = Random): ActMap {
        if (FiringFlaw.FULL_KILN !in f.flaws) return map
        val imps = map.spawns.filter { it.type == ArenaEnemyType.IMP && it.room != map.fightRooms.first() }
        val more = imps.shuffled(dice).take((imps.size * MORE_IMPS).roundToInt()).map { s ->
            val r = map.rooms[s.room].rect
            s.copy(
                x = (s.x + dice.nextFloat() * 0.3f - 0.15f).coerceIn(r.x0 + 0.14f, r.x1 - 0.14f),
                y = (s.y + dice.nextFloat() * 0.3f - 0.15f).coerceIn(r.y0 + 0.14f, r.y1 - 0.14f)
            )
        }
        return map.copy(spawns = map.spawns + more)
    }

    /** The heat of the step, and the flaws that sit in the enemies. */
    fun temper(enemies: List<ArenaEnemy>, map: ActMap, f: Firing, dice: Random = Random): List<ArenaEnemy> {
        val life = LIFE_PER_STEP.pow(f.step)
        val harm = DAMAGE_PER_STEP.pow(f.step)
        var out = enemies
        val free = { out.filter { it.rank == MobRank.NORMAL && it.powers.isEmpty() && it.room != map.fightRooms.first() }.groupBy { it.pack } }
        fun give(packs: Collection<Int>, power: MobPower, rank: MobRank) {
            out = out.map {
                if (it.pack in packs && it.rank == MobRank.NORMAL && MobRules.fits(it.type, power))
                    it.copy(powers = it.powers + power, rank = rank, shell = MobRules.hasShell(it.type, it.powers + power)) else it
            }
        }
        if (FiringFlaw.TWO_CROWNS in f.flaws) {
            val taken = out.filter { it.rank == MobRank.ELITE }.map { it.room }.toSet()
            free().values.flatten().filter { it.room !in taken && it.type != ArenaEnemyType.MENDER }.randomOrNull(dice)?.let { e ->
                val made = MobRules.make(e.id, e.type, e.x, e.y, LEVEL, MobRank.ELITE, MobRules.rollPowers(e.type, f.zone.ordinal, 2, dice), MobRules.name(dice))
                out = out.map { if (it.id == e.id) made.copy(awake = false, room = e.room, pack = e.pack, mind = e.mind) else it }
            }
        }
        if (FiringFlaw.HUNGRY_DARK in f.flaws) give(free().keys.shuffled(dice).take(2), MobPower.WHITE_HUNGER, MobRank.EMPOWERED)
        if (FiringFlaw.SLAG_CRUST in f.flaws) {
            val packs = free().filterValues { p -> p.any { MobRules.fits(it.type, MobPower.SLAG_SKIN) } }.keys
            give(packs.shuffled(dice).take((map.fightRooms.size / 3).coerceAtLeast(2)), MobPower.SLAG_SKIN, MobRank.NORMAL)
        }
        return out.map { it.copy(hp = it.hp * life, maxHp = it.maxHp * life, damage = it.damage * harm) }
    }

    /** Two more finds, on ordinary enemies that carry nothing yet. */
    fun hide(enemies: List<ArenaEnemy>, f: Firing, dice: Random = Random): List<ArenaEnemy> {
        if (f.prize != FiringPrize.HIDDEN) return enemies
        val extra = enemies.filter { !it.carrier && !it.surprise && it.gem == null && it.type != ArenaEnemyType.BOSS }.shuffled(dice).take(2).map { it.id }
        return enemies.map { if (it.id in extra) it.copy(surprise = true) else it }
    }

    /** Living steel at the end: two different ones, new traits first. */
    fun livingPair(found: Set<TraitId>, dice: Random = Random): List<PendingChoice> =
        LootRules.pair(found, living = true, random = dice).map { PendingChoice(it.copy(kind = ItemKind.LIVING, quality = maxOf(it.quality, 2)), PRIZE_PAIR) }
}

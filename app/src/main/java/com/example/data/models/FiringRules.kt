package com.example.data.models

import kotlin.math.pow
import kotlin.random.Random

/** What is wrong with the fire this time. Each one changes how the hero has to fight, never only the numbers. */
enum class FiringFlaw(val title: String, val text: String, /** The first step that can have it. */ val from: Int = 1) {
    SLAG_CRUST("Slag Crust", "One pack in three wears a hard shell. Orange cracks it."),
    BRITTLE_STEEL("Brittle Steel", "Any hit shakes out every fold."),
    COLD_DRAUGHT("Cold Draught", "Your blade cools almost at once. Keep striking.", 9),
    FULL_KILN("Full Kiln", "Many more imps."),
    HUNGRY_DARK("Hungry Dark", "Two packs feed on white heat. Any quench cracks them open.", 5),
    TWO_CROWNS("Two Crowns", "One more leader walks here.", 9)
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
 * After the Warden: Hilda relights the great forge, and the zones he has already walked burn hotter. Twelve steps, and then it is over.
 * No timers and nothing lost by staying away. Losing costs nothing but the walk. The later acts join once each of their zones is cleared.
 */
object FiringRules {
    const val STEPS = 12
    /** Everyone here is at least as strong as in the Forge Depths, whatever the zone was before. */
    const val LEVEL = 10
    /** The forge keeps up with him: how high its enemies go once the Salt Stair is behind him, and once the Hanging Furnace is. */
    const val LEVEL_ACT_3 = 14
    const val LEVEL_AFTER = 17
    /** When Act 3 is done, every step gives like the one this much further on. */
    const val AHEAD = 4
    const val LIFE_PER_STEP = 1.12f
    const val CROWD_LIFE_PER_STEP = 1.05f
    const val DAMAGE_PER_STEP = 1.055f
    /** Resistance that the great forge takes away: the first part at once, the rest step by step. */
    const val PRESSURE = 0.15f
    const val PRESSURE_PER_STEP = 0.025f
    const val DRAUGHT_COOL_AFTER = 0.8f
    const val MORE_IMPS = 0.4f
    const val PRIZE_PAIR = 3

    fun isOpen(act: ActOneProgress): Boolean = act.isComplete
    private fun pastAct3(act: ActOneProgress): Boolean = ActOneZone.entries.all { it.act != 3 || it in act.clearedZones }

    /** Which act the finds of [step] come from, 4 is the best there is. A hero in Act 3 must not carry home less than from his own road. */
    fun far(step: Int, act: ActOneProgress): Int = maxOf(LootRules.act(if (pastAct3(act)) step + AHEAD else step), LootRules.campaign(act))
    /** Follows the hero, between the Forge Depths and the act he has reached. The steps bring heat of their own, so the lift fades towards the last. */
    fun level(hero: Int, act: ActOneProgress, step: Int): Int {
        val top = if (pastAct3(act)) LEVEL_AFTER else if (LootRules.campaign(act) >= 3) LEVEL_ACT_3 else LEVEL
        return hero.coerceIn(LEVEL, LEVEL + kotlin.math.round((top - LEVEL) * (STEPS - step) / (STEPS - 1f)).toInt())
    }
    /** The next step whose finds are better than those of [step], if there is one. */
    fun better(step: Int, act: ActOneProgress): Int? = (step + 1..STEPS).firstOrNull { far(it, act) > far(step, act) }
    fun flawCount(step: Int): Int = if (step < 5) 1 else if (step < 9) 2 else 3
    fun shards(f: Firing): Int = (60 + 15 * f.step) * if (f.prize == FiringPrize.PURSE) 2 else 1
    /** Act 1 always, and each later zone once he has cleared it. */
    fun roads(act: ActOneProgress): List<ActOneZone> = ActOneZone.entries.filter { it.act == 1 || it in act.clearedZones }

    /** The draught takes the heat that the shells ask for, so they never meet. */
    fun fair(flaws: Set<FiringFlaw>): Boolean = !flaws.containsAll(setOf(FiringFlaw.COLD_DRAUGHT, FiringFlaw.SLAG_CRUST))

    /** Three different ways to take the next step. Every third step gives Living steel, and the last one leads to the Warden. */
    fun cards(done: Int, random: Random = Random, act: ActOneProgress = ActOneProgress(clearedZones = ActOneZone.entries.filter { it.act == 1 }.toSet())): List<Firing> {
        val step = (done + 1).coerceAtMost(STEPS)
        val zones = if (step == STEPS) List(3) { ActOneZone.FORGE_DEPTHS } else roads(act).shuffled(random).take(3)
        val prizes = if (step % 3 == 0) List(3) { FiringPrize.LIVING } else (FiringPrize.entries - FiringPrize.LIVING).shuffled(random)
        val seen = mutableSetOf<Set<FiringFlaw>>()
        return zones.mapIndexed { i, zone ->
            var flaws: Set<FiringFlaw>
            do flaws = FiringFlaw.entries.filter { it.from <= step }.shuffled(random).take(flawCount(step)).toSet() while (!fair(flaws) || flaws in seen)
            seen += flaws
            Firing(step, zone, flaws, prizes[i])
        }
    }

    /** Gives a finished act its first cards, and drops cards that do not belong to the next step. */
    fun ready(p: FiringProgress, act: ActOneProgress, random: Random = Random): FiringProgress {
        if (!isOpen(act)) return p.copy(cards = emptyList())
        val step = (p.done + 1).coerceAtMost(STEPS)
        return if (p.cards.size == 3 && p.cards.all { it.step == step }) p else p.copy(cards = cards(p.done, random, act))
    }

    fun won(p: FiringProgress, f: Firing, act: ActOneProgress, random: Random = Random): FiringProgress {
        val done = maxOf(p.done, f.step)
        return FiringProgress(done, cards(done, random, act))
    }

    /** The heat of the step, and the flaws that sit in the enemies. */
    fun temper(enemies: List<ArenaEnemy>, map: ActMap, f: Firing, level: Int, dice: Random = Random): List<ArenaEnemy> {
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
                val made = MobRules.make(e.id, e.type, e.x, e.y, level, MobRank.ELITE, MobRules.rollPowers(e.type, f.zone.ordinal, 2, dice), MobRules.name(dice))
                out = out.map { if (it.id == e.id) made.copy(awake = false, room = e.room, pack = e.pack, mind = e.mind) else it }
            }
        }
        if (FiringFlaw.HUNGRY_DARK in f.flaws) give(free().keys.shuffled(dice).take(2), MobPower.WHITE_HUNGER, MobRank.EMPOWERED)
        if (FiringFlaw.SLAG_CRUST in f.flaws) {
            val packs = free().filterValues { p -> p.any { MobRules.fits(it.type, MobPower.SLAG_SKIN) } }.keys
            give(packs.shuffled(dice).take((map.fightRooms.size / 3).coerceAtLeast(2)), MobPower.SLAG_SKIN, MobRank.NORMAL)
        }
        // The crowd grows in number instead of in life, so that it can still be blown apart
        return out.map { val l = if (it.rank == MobRank.NORMAL && it.type == ArenaEnemyType.IMP) CROWD_LIFE_PER_STEP.pow(f.step) else life
            it.copy(hp = it.hp * l, maxHp = it.maxHp * l, damage = it.damage * harm) }
    }

    /** Two more finds, on ordinary enemies that carry nothing yet. */
    fun hide(enemies: List<ArenaEnemy>, f: Firing, dice: Random = Random): List<ArenaEnemy> {
        if (f.prize != FiringPrize.HIDDEN) return enemies
        val extra = enemies.filter { !it.carrier && !it.surprise && it.gem == null && it.stone == null && it.ability == null && it.type != ArenaEnemyType.BOSS }.shuffled(dice).take(2).map { it.id }
        return enemies.map { if (it.id in extra) it.copy(surprise = true) else it }
    }

    /** Living steel at the end: two different ones, new traits first. */
    fun livingPair(found: Set<TraitId>, act: Int, dice: Random = Random): List<PendingChoice> =
        LootRules.pair(found, living = true, random = dice, act = act, tier = LootRules.tier(act)).map { PendingChoice(it.copy(kind = ItemKind.LIVING, quality = maxOf(it.quality, 2)), PRIZE_PAIR) }
}

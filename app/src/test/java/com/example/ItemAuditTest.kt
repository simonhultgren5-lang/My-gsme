package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/**
 * The watch over every item, gem and drop. It goes through all there are, so a new one is checked the day it is written:
 * can it be found, can it be worn, sold, saved and read, does it have a place in a way to play?
 * What is known to be missing stands in [KNOWN]. When it is mended the test fails until the line is taken away, so the list is never old.
 * The pictures are checked by web/audit.js, which the build runs.
 */
class ItemAuditTest {
    private val all = ActOneZone.entries.toSet()
    private fun hero(level: Int, found: Set<TraitId> = setOf(TraitId.COLD_BITE)) = ArenaState.initial(HeroLoadout(heroLevel = level, act = ActOneProgress(clearedZones = all, acceptedQuests = ActOneQuest.entries.toSet()), foundTraits = found))
    private fun wrong(what: List<String>) = assertTrue("\n" + what.joinToString("\n"), what.isEmpty())

    /** Things the owner has not decided on yet, or that wait for pictures. */
    private val KNOWN = setOf("no unique for BOOTS", "Old Hinge gives nothing of his own", "the best stat lines never drop", "Bram's stat lines stay at Act 1")

    private fun gaps(): Set<String> {
        val r = Random(1); val out = mutableSetOf<String>()
        for (s in EquipmentSlot.entries) if (TraitId.uniques.none { it.slot == s }) out += "no unique for $s"
        if ((1..4).all { LootRules.tier(it > 1) < StatRules.TOP_TIER }) out += "the best stat lines never drop"
        if ((0 until 60).all { ShopRules.stock(14, TraitId.pool(2).toSet(), emptyMap(), Random(it)).all { g -> g.item.lines.all { l -> l.tier == 1 } } }) out += "Bram's stat lines stay at Act 1"
        // The boss falls once, and nothing better than rare lies there although the hero never met him before
        val z = ArenaEngine.startZone(hero(14).copy(livingGiven = true, dry = 0), ActOneZone.EMPTY_SLUICE)
        val boss = z.enemies.first { it.type == ArenaEnemyType.BOSS }.copy(awake = true, hp = 1f, shell = false)
        var s = z.copy(enemies = listOf(boss, z.enemies.first { it.id != boss.id }), player = z.player.copy(x = boss.x, y = boss.y + 0.1f, heat = 100f))
        s = ArenaEngine.triggerQuench(s); repeat(60) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }
        val beams = s.groundLoot.filter { it.beam }.mapNotNull { it.item } + s.choice.map { it.item }
        assertTrue("the boss dies in this test: ${s.enemies.map { it.type to it.hp }} ${s.phase}", beams.isNotEmpty())
        if (beams.none { it.kind > ItemKind.MARKED }) out += "Old Hinge gives nothing of his own"
        return out
    }
    @Test fun theListOfKnownGapsIsTrue() = assertEquals(KNOWN, gaps())

    @Test fun everythingCanBeFound() {
        val r = Random(5); val bad = mutableListOf<String>()
        for (act in 1..4) {
            val got = List(12000) { LootRules.find(act, it % 3 == 0, r) }
            val traits = got.flatMap { listOfNotNull(it.trait, it.also) }.toSet()
            for (t in TraitId.pool(act)) if (t !in traits) bad += "act $act never drops ${t.title}"
            if (act > 1) for (t in TraitId.uniques) if (t !in traits) bad += "act $act never drops the unique ${t.title}"
            for (s in LootRules.places(act)) for (k in ItemKind.entries) if (LootRules.ODDS[act - 1][k.ordinal] > 0f && !(k == ItemKind.UNIQUE && s == EquipmentSlot.BOOTS) && got.none { it.slot == s && it.kind == k }) bad += "act $act has no $k for $s"
            if (act == 1 && got.any { it.kind > ItemKind.MARKED || it.slot == EquipmentSlot.BOOTS }) bad += "act 1 drops what belongs to act 2"
            // What is not a legendary may never carry something from a later act
            got.filter { it.kind != ItemKind.UNIQUE }.forEach { if ((it.trait?.act ?: 0) > act) bad += "act $act drops ${it.trait}" }
        }
        for (g in SupportGemId.entries) if ((1..400).none { g in LootRules.zoneGems(SupportGemId.entries.filter { it != g }.toSet(), r, g.act) }) bad += "support ${g.title} cannot be found"
        for (act in 1..4) { val p = List(4000) { PassiveGems.roll(act, r) }; for (t in PassiveId.entries) if (p.none { it.type == t }) bad += "act $act never drops ${t.title} gems" }
        wrong(bad.distinct())
    }

    @Test fun everyKindOfItemCanBeWornReadSoldAndSaved() {
        val r = Random(9); val bad = mutableListOf<String>(); val made = mutableListOf<Item>()
        for (t in TraitId.entries) for (k in if (t.unique) listOf(ItemKind.UNIQUE) else listOf(ItemKind.MARKED, ItemKind.LIVING)) repeat(12) { made += LootRules.roll(t, k, r, 2) }
        repeat(1500) { made += LootRules.find(1 + it % 4, false, r) }
        for (i in made) {
            val n = "${i.name} (${i.kind} ${i.slot})"
            if (i.look !in 1..ItemRules.looks.getValue(i.slot).size) bad += "$n has no picture"
            if (i.lines.size != StatRules.linesFor(i.kind)) bad += "$n has ${i.lines.size} stats"
            if (i.lines.map { it.stat }.toSet().size != i.lines.size) bad += "$n has a stat twice"
            for (l in i.lines) { if (l.stat !in StatRules.pools.getValue(i.slot)) bad += "$n: ${l.stat} does not belong there"; if (l.roll !in l.stat.range(l.tier)) bad += "$n: ${l.stat} ${l.roll}" }
            if ((i.look == ItemRules.glows.getValue(i.slot)) && i.kind != ItemKind.LEGENDARY) bad += "$n glows but is not legendary"
            if ((i.trait == TraitId.SLEDGE_RHYTHM || i.also == TraitId.SLEDGE_RHYTHM) != (i.slot == EquipmentSlot.WEAPON && ItemRules.arms(i) == 3) && i.kind != ItemKind.UNIQUE) bad += "$n: the picture and the sledge do not agree"
        }
        for (i in made.distinctBy { Triple(it.slot, it.kind, it.trait) }) {
            val s = hero(12).copy(actRun = null, backpack = listOf(i), shards = 500)
            val on = ArenaEngine.wearItem(s, i.id)
            if (on.equipped[i.slot]?.id != i.id) bad += "${i.name} cannot be worn"
            if (ItemRules.number(i, 12) <= 0) bad += "${i.name} gives nothing"
            if (ArenaEngine.sellItem(s, i.id).shards != 500 + i.kind.melt) bad += "${i.name}: Bram pays something else than he says"
            val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout())).backpack.singleOrNull()
            if (back != i) bad += "${i.name} is not the same after saving: $back"
        }
        for ((a, b) in ItemKind.entries.zipWithNext()) if (a.melt > b.melt) bad += "$a melts for more than $b"
        wrong(bad.distinct())
    }

    /** Every zone, many times: each hands out what it promises, and only what belongs to its act. */
    @Test fun everyZoneGivesWhatItShould() {
        val bad = mutableListOf<String>(); val seen = mutableListOf<String>()
        for (zone in ActOneZone.entries) {
            val h = hero(zone.levels.first).copy(backpack = listOf(Item("b", EquipmentSlot.BOOTS))); val kinds = IntArray(6); var steel = 0; var gems = 0; var stones = 0; var hidden = 0; val runs = 60
            repeat(runs) { n ->
                val z = ArenaEngine.startZone(h, zone)
                if (z.enemies.count { it.carrier } != 1) bad += "$zone: not one carrier"
                steel += z.enemies.count { it.steel }; gems += z.enemies.count { it.gem != null }; stones += z.enemies.count { it.stone != null }; hidden += z.enemies.count { it.surprise }
                val r = Random(n)
                z.enemies.filter { it.steel }.forEach { _ -> kinds[LootRules.steelDrop(z, random = r).kind.ordinal]++ }
                z.enemies.filter { it.surprise }.forEach { _ -> kinds[LootRules.surprise(r, zone.act).kind.ordinal]++ }
                for (e in z.enemies) if (listOf(e.carrier, e.steel, e.surprise, e.gem != null, e.stone != null, e.ability != null).count { it } > 1 && e.rank != MobRank.ELITE) bad += "$zone: ${e.type} carries two things"
            }
            seen += "$zone (act ${zone.act}): each visit " + "%.1f steel, %.1f hidden, %.1f supports, %.1f passives. ".format(steel / 60f, hidden / 60f, gems / 60f, stones / 60f) + ItemKind.entries.joinToString { "${it.label} %.2f".format(kinds[it.ordinal] / runs.toFloat()) }
            if (steel < runs * LootRules.STEEL * 0.9f) bad += "$zone gives too little steel"
            if (zone.act == 1 && kinds.drop(3).sum() > 0) bad += "$zone gives something above rare"
        }
        seen.forEach { println("AUDIT $it") }
        wrong(bad.distinct())
    }

    /** A thing nobody recommends is a thing nobody understands. */
    @Test fun everythingHasAPlaceInAWayToPlay() {
        val ways = PassiveTree.builds
        val worn = ways.flatMap { it.gear + it.unique }.toSet(); val gems = ways.flatMap { w -> w.skills.flatMap { it.second } + w.quenchGem }.toSet()
        // Of the endgame, and three uniques that wait for the ways after the next change of ways
        val waits = setOf(TraitId.SLAG_EDGE, TraitId.TONGS_GRIP, TraitId.RUNNING_FIRE)
        val gemsWait = setOf(SupportGemId.AFTERGLOW, SupportGemId.COLD_CORE)
        assertEquals("traits without a way", waits, TraitId.entries.toSet() - worn - if (TraitId.NIGHT_LEDGER in worn) emptySet() else setOf(TraitId.NIGHT_LEDGER))
        assertEquals("supports without a way", gemsWait, SupportGemId.entries.toSet() - gems)
    }
    @Test fun wordsAreThereAndDoNotRepeat() {
        val bad = mutableListOf<String>()
        for (t in TraitId.entries) { if (t.text.length !in 12..90) bad += "${t.title}: ${t.text.length} letters"; if (!t.unique && t.text == t.livingText) bad += "${t.title} is no better as an epic" }
        val names = TraitId.entries.map { it.title } + SupportGemId.entries.map { it.title } + SkillGemId.entries.map { it.title } + PassiveTree.nodes.filter { it.size != NodeSize.SMALL }.map { it.title }
        names.groupBy { it }.filter { it.value.size > 1 }.keys.forEach { bad += "two things are called $it" }
        wrong(bad)
    }
}

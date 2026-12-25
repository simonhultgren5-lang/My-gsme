package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

/**
 * Whoever adds something to the game must join it to everything else. This test knows what "everything else" is.
 * It goes through all abilities, places on the body, zones, keystones, forms and stats there are, so a new one is asked the same questions as the old.
 * How to add each kind of thing: docs/ADD_A_THING.md. Items and drops have their own watch in ItemAuditTest, pictures in tools/check/page_audit.js.
 *
 * [KNOWN] holds what is missing and is meant to be. It must be exactly true: when something is mended, or something new is missing, the test fails.
 */
class WholeGameTest {
    private val KNOWN = setOf(
        "zone WHITE_FORD is not in the great forge", "zone MIRROR_PANS is not in the great forge",
        "zone ROPE_MILE is not in the great forge", "zone EMPTY_SLUICE is not in the great forge"
    )

    private fun missing(): Set<String> {
        val out = sortedSetOf<String>()
        fun need(ok: Boolean, what: () -> String) { if (!ok) out += what() }
        val ways = PassiveTree.builds

        for (k in SkillGemId.entries) {
            need(HeatStage.entries.map { SkillHeat.move(k, it).text }.toSet().size == HeatStage.entries.size) { "ability $k is the same at two colours" }
            need(SkillHeat.move(k, HeatStage.WHITE).fold || k == SkillGemId.CLEAVE) { "ability $k does not fold at white" }
            need(SupportGemId.entries.count { GemRules.fits(k, it) } >= GemRules.MAX_SUPPORTS + 2) { "ability $k has too few supports to choose from" }
            need(ways.any { w -> w.skills.any { it.first == k } }) { "ability $k is in no way to play" }
            need(k.act == 0 || k in AbilityRules.found) { "ability $k cannot be found" }
            // It hurts, and the stats that should help it do
            fun hurt(stats: Boolean): Float {
                val tree = if (stats) setOf("b_s1", "b_s2", "b_s3", "f_s1", "f_s2", "f_s3") else emptySet()
                val s = ArenaState.initial(HeroLoadout(heroLevel = 12, passives = tree, gems = GemLoadout(listOf(k), abilities = AbilityRules.found.toSet()))).let { it.copy(player = it.player.copy(x = 0f, y = 0f, critChance = 0f, weaponMinDamage = it.player.weaponMaxDamage), enemies = listOf(ArenaEnemy(1L, ArenaEnemyType.BRUTE, 0.2f, 0f, 1e6f, 1e6f, 0f, 0f, awake = true, attackCd = 99f))) }
                var t = ArenaEngine.castSkill(s, k); repeat(30) { t = ArenaEngine.step(t, 0.02f, 0f, 0f) }
                return 1e6f - (t.enemies.firstOrNull()?.hp ?: 0f)
            }
            need(hurt(false) > 0f) { "ability $k hurts nobody" }
            need(hurt(true) > hurt(false)) { "ability $k is not helped by Strength or Focus" }
        }
        for (s in EquipmentSlot.entries) {
            need((StatRules.pools[s]?.size ?: 0) >= 4) { "place $s has too few stats" }
            need((ItemRules.looks[s]?.size ?: 0) >= 5 && ItemRules.glows[s] != null) { "place $s has too few pictures" }
            need(ItemRules.number(s, 1, 12) > ItemRules.number(s, 0, 12)) { "place $s gains nothing at Hilda's" }
            need(ways.all { w -> w.gear.any { it.slot == s } }) { "place $s is not in every way to play" }
            need(TraitId.pool(4).count { it.slot == s } >= 3) { "place $s has fewer than three traits" }
        }
        for (s in StatId.entries) {
            need(StatRules.pools.values.any { s in it }) { "stat $s is on no gear" }
            need(PassiveId.entries.any { it.stat == s }) { "stat $s has no passive gem" }
        }
        val forge = (1..FiringRules.STEPS).flatMap { step -> (0 until 40).flatMap { FiringRules.cards(step - 1, kotlin.random.Random(it)).map { c -> c.zone } } }.toSet()
        val s0 = ArenaState.initial(HeroLoadout(heroLevel = 17, act = ActOneProgress(clearedZones = ActOneZone.entries.toSet()), foundTraits = setOf(TraitId.COLD_BITE)))
        for (z in ActOneZone.entries) {
            need(Favour.entries.any { it.zone == z } || z == ActOneZone.FORGE_DEPTHS) { "zone $z has no side quest" }
            need(ActOneQuest.entries.any { it.zone == z }) { "zone $z has no quest" }
            need(z in forge) { "zone $z is not in the great forge" }
            need(ArenaEngine.startZone(s0, z).enemies.size > 20) { "zone $z is empty" }
            need(z.levels.first <= z.levels.last) { "zone $z has no levels" }
        }
        // The hero may never meet a hole in the levels between one zone and the next
        ActOneZone.entries.zipWithNext().forEach { (a, b) -> need(b.levels.first <= a.levels.last + 1 && b.levels.first >= a.levels.first) { "a hole in the levels between $a and $b" } }
        for (k in Keystone.entries) {
            need(PassiveTree.nodes.count { k in it.gain.keystones } == 1) { "keystone $k is not on the tree" }
            need(ways.any { k in PassiveTree.totals(it.ids.toSet()).keystones }) { "keystone $k is in no way to play" }
        }
        for (t in TreeSkill.entries) need(PassiveTree.nodes.count { t in it.gain.skills } == 1) { "strong node $t is not on the tree" }
        for (f in QuenchForm.entries) {
            need(ways.any { it.form == f }) { "form $f is in no way to play" }
            need(HeatStage.entries.map { StormRules.heats(f, it).text }.toSet().size == HeatStage.entries.size) { "form $f is the same at two colours" }
        }
        for (f in Favour.entries) need(f.gem != null || f.zone.act == 1) { "side quest $f pays with a point for the tree after Act 1" }
        need(LootRules.ODDS.size == 4 && LootRules.ODDS.all { it.size == ItemKind.entries.size && kotlin.math.abs(it.sum() - 100f) < 0.01f }) { "the odds do not come to a hundred" }
        return out
    }

    @Test fun nothingStandsAlone() = assertEquals("See docs/ADD_A_THING.md", KNOWN.toSortedSet(), missing())
}

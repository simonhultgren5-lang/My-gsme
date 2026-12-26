package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GradeTest {
    private val actOne = ActOneZone.entries.filter { it.act == 1 }.toSet()
    private fun hero(t: TraitId, kind: ItemKind = ItemKind.UNIQUE, heat: Float = 0f): ArenaState {
        val item = LootRules.roll(t, kind)
        val s = ArenaEngine.wearItem(ArenaState.initial().copy(backpack = listOf(item)), item.id)
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, hp = 60f, critChance = 0f))
    }
    private fun foe(id: Long, x: Float, y: Float = 0f) = ArenaEnemy(id, ArenaEnemyType.IMP, x, y, 90000f, 90000f, 1f, 0f, awake = true)
    private fun hurt(s: ArenaState, i: Int = 0) = 90000f - s.enemies[i].hp

    @Test fun actOneGivesNothingAboveRareAndLaterActsGiveEverything() {
        val r = Random(1)
        val one = List(20000) { LootRules.find(1, false, r).kind }.toSet()
        assertEquals(setOf(ItemKind.PLAIN, ItemKind.FINE, ItemKind.MARKED), one)
        val two = List(20000) { LootRules.find(2, false, r) }
        assertEquals(ItemKind.entries.toSet(), two.map { it.kind }.toSet())
        assertTrue("legendary and unique stay rare", two.count { it.kind >= ItemKind.LEGENDARY } in 200..420)
        assertTrue(List(3000) { LootRules.find(2, true, r) }.all { it.kind.marked })
        for (i in two) {
            assertEquals(i.name, i.kind == ItemKind.UNIQUE, i.trait?.unique == true)
            assertEquals(i.name, i.kind == ItemKind.LEGENDARY, i.also != null)
            assertEquals(StatRules.linesFor(i.kind), i.lines.size)
            if (i.also != null) assertTrue(i.also!!.slot == i.slot && i.also != i.trait)
        }
    }

    @Test fun aLegendaryHasBothItsRules() {
        val i = List(400) { LootRules.made(ItemKind.LEGENDARY, 2, Random(it)) }.first { it.trait == TraitId.FLINT_STEP }
        val s = ArenaEngine.wearItem(ArenaState.initial().copy(backpack = listOf(i)), i.id)
        assertEquals(setOf(i.trait, i.also), s.player.traits.keys)
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(HeroLoadout(backpack = listOf(i), equipped = s.equipped)))
        assertEquals(i, back.backpack[0])
    }

    @Test fun theFirstZoneOfActTwoGivesASureChoiceAndThenEveryThird() {
        var s = ArenaState.initial().copy(act = ActOneProgress(actOne), foundTraits = TraitId.pool(4).toSet())
        val great = (1..7).map {
            s = ArenaEngine.startZone(s, ActOneZone.WHITE_FORD)
            s = ArenaEngine.step(s.copy(enemies = emptyList(), player = s.player.copy(invulnTimer = 9f)), 0.02f, 0f, 0f)
            assertEquals(ArenaPhase.VICTORY, s.phase)
            s.choice.map { c -> c.item.kind }.toSet().containsAll(setOf(ItemKind.UNIQUE, ItemKind.LEGENDARY))
        }
        assertEquals(listOf(true, false, false, true, false, false, true), great)
    }

    @Test fun rimehookPullsAndTheOthersDoNot() {
        val s = hero(TraitId.RIMEHOOK, heat = 30f).copy(enemies = listOf(foe(1, 0.35f)))
        assertTrue(ArenaEngine.triggerQuench(s).enemies[0].knockVx < 0f)
        assertTrue(ArenaEngine.triggerQuench(hero(TraitId.COLD_BITE, ItemKind.MARKED, 30f).copy(enemies = listOf(foe(1, 0.35f)))).enemies[0].knockVx > 0f)
    }

    @Test fun theLastRationBitesTwiceOnlyWhenSomebodyIsAlone() {
        val s = hero(TraitId.LAST_RATION)
        fun mean(n: Int) = (1..300).map { hurt(ArenaEngine.triggerCleave(s.copy(enemies = (1..n).map { foe(it.toLong(), 0.2f, it * 0.02f) }))) }.average()
        assertEquals(1.6, mean(1) / mean(2), 0.08)
    }

    @Test fun kilnfistAndKiteTalonsFeedTheBlade() {
        val s = hero(TraitId.KILNFIST, heat = 30f).copy(enemies = listOf(foe(1, 0.2f)))
        val dipped = ArenaEngine.triggerQuench(s).let { it.copy(player = it.player.copy(cleaveCd = 0f, heat = 0f), enemies = listOf(foe(1, 0.2f))) }
        val first = ArenaEngine.triggerCleave(dipped)
        val plain = ArenaEngine.triggerCleave(dipped.copy(player = dipped.player.copy(kilnReady = false)))
        assertEquals(plain.player.heat * 3f, first.player.heat, 0.5f)
        assertFalse(first.player.kilnReady)
        fun folds(t: TraitId, n: Int) = ArenaEngine.triggerCleave(hero(t, heat = 100f).copy(enemies = (1..n).map { foe(it.toLong(), 0.2f, it * 0.02f) })).player.folds
        assertEquals(folds(TraitId.KILNFIST, 4) + 1, folds(TraitId.KITE_TALONS, 4))
        assertEquals(folds(TraitId.KILNFIST, 3), folds(TraitId.KITE_TALONS, 3))
    }

    @Test fun lamplighterBankedCoalAndNightLedger() {
        val lit = hero(TraitId.LAMPLIGHTER).let { it.copy(groundLoot = listOf(ArenaGroundLoot(5L, 0f, 0f, shards = 3, age = 1f))) }
        assertTrue(ArenaEngine.step(lit, 0.02f, 0f, 0f).player.hp > 60f)
        assertEquals(TraitRules.BANKED_HEAT, ArenaEngine.triggerQuench(hero(TraitId.BANKED_COAL, heat = 100f)).player.heat, 0.01f)
        assertEquals(0f, ArenaEngine.triggerQuench(hero(TraitId.BANKED_COAL, heat = 60f)).player.heat, 0.01f)
        val s = hero(TraitId.NIGHT_LEDGER, heat = 100f)
        fun mean(n: Int) = (1..300).map { hurt(ArenaEngine.triggerQuench(s.copy(enemies = (1..n).map { foe(it.toLong(), 0.2f, it * 0.05f) }))) }.average()
        assertEquals(1.35, mean(1) / mean(2), 0.07)
    }

    @Test fun gatekeeperKeepsFoldsButDashesShorter() {
        val hit = { s: ArenaState -> ArenaEngine.step(s.copy(player = s.player.copy(folds = 3, hp = 160f, maxHp = 200f), projectiles = listOf(ArenaProjectile(9L, false, 0.02f, 0f, 0f, 0f, 5f, 1f, 0.05f))), 0.02f, 0f, 0f).player.folds }
        assertEquals(3, hit(hero(TraitId.GATEKEEPER, heat = 100f)))
        assertEquals(2, hit(hero(TraitId.LAMPLIGHTER, heat = 100f)))
        fun far(t: TraitId): Float { var s = ArenaEngine.triggerDash(hero(t), 1f, 0f); repeat(9) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }; return s.player.x }
        assertEquals(0.75f, far(TraitId.GATEKEEPER) / far(TraitId.LAMPLIGHTER), 0.02f)
    }

    @Test fun salvagePaysByGradeAndNeverTakesAGreatFindByItself() {
        val bag = ItemKind.entries.map { LootRules.made(it, 2, Random(3)) }
        val s = ArenaState.initial().copy(backpack = bag, shards = 0)
        assertEquals(bag.sumOf { it.kind.melt }, bag.fold(s) { a, i -> ArenaEngine.meltItem(a, i.id) }.shards)
        val twice = s.copy(backpack = bag + bag.map { it.copy(id = it.id + "b") })
        assertTrue(ArenaEngine.meltSpareCopies(twice).backpack.count { it.kind >= ItemKind.LEGENDARY } == 4)
    }
}

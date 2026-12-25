package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class AbilityTest {
    private val learnt = SkillGemId.entries.filter { it.act == 0 }
    private fun gems(vararg s: SkillGemId) = GemLoadout(s.toList(), abilities = AbilityRules.found.toSet(), owned = SupportGemId.entries.toSet())
    private fun arena(heat: Float, g: GemLoadout, vararg at: Pair<Float, Float>, type: ArenaEnemyType = ArenaEnemyType.IMP): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 12, gems = g))
        return s.copy(player = s.player.copy(heat = heat, x = 0f, y = 0f, facingX = 1f, facingY = 0f, critChance = 0f, invulnTimer = 99f),
            enemies = at.mapIndexed { i, (x, y) -> ArenaEnemy(100L + i, type, x, y, 1e6f, 1e6f, 0f, 0f, awake = true) })
    }
    private fun ArenaState.run(t: Float): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f) }; return s }
    private fun ArenaState.lost(i: Int) = 1e6f - enemies.first { it.id == 100L + i }.hp

    @Test fun theWaveReachesTheNearFirstAndOnlyThoseInItsWay() {
        val s = ArenaEngine.castSkill(arena(0f, gems(SkillGemId.SHOCKWAVE), 0.3f to 0f, 0.8f to 0f, 0.4f to 0.5f), SkillGemId.SHOCKWAVE)
        assertEquals("Nothing before it has rolled there", 0f, s.lost(0), 0f)
        val early = s.run(0.2f)
        assertTrue(early.lost(0) > 0f && early.lost(1) == 0f)
        val late = early.run(0.4f)
        assertTrue(late.lost(1) > 0f)
        assertEquals("Beside the wave", 0f, late.lost(2), 0f)
        assertEquals("Hit once", early.lost(0), late.lost(0), 0f)
        assertTrue(late.shocks.isEmpty() && late.player.heat > 0f)
    }

    @Test fun whiteSendsThreeAndNobodyIsHitTwice() {
        val g = gems(SkillGemId.SHOCKWAVE)
        val s = ArenaEngine.castSkill(arena(100f, g, 0.2f to 0f, 0.7f to 0.32f), SkillGemId.SHOCKWAVE)
        assertEquals(3, s.shocks.size)
        assertTrue("It costs heat and folds", s.player.heat < 100f && s.player.folds == 1)
        val done = s.run(0.6f)
        assertTrue("The side waves reach further out", done.lost(1) > 0f)
        assertTrue("Not three times", done.lost(0) < done.lost(1) * 1.7f)
    }

    @Test fun orangeBurnsAndRedThrowsAside() {
        val hot = ArenaEngine.castSkill(arena(70f, gems(SkillGemId.SHOCKWAVE), 0.3f to 0f), SkillGemId.SHOCKWAVE).run(0.3f)
        assertTrue(hot.enemies[0].burnTimer > 0f)
        val red = ArenaEngine.castSkill(arena(35f, gems(SkillGemId.SHOCKWAVE), 0.3f to 0.05f), SkillGemId.SHOCKWAVE).run(0.5f)
        assertTrue("To the side it stood on", red.enemies[0].y > 0.12f)
    }

    @Test fun theHookDragsTheLightAndNotTheHeavy() {
        val s = ArenaEngine.castSkill(arena(0f, gems(SkillGemId.BRINEHOOK), 0.8f to 0f), SkillGemId.BRINEHOOK).run(0.6f)
        assertTrue("At his feet: ${s.enemies[0].x}", s.enemies[0].x in 0.08f..0.36f)
        assertTrue(s.lost(0) > 0f)
        val heavy = arena(0f, gems(SkillGemId.BRINEHOOK), 0.8f to 0f).let { it.copy(enemies = it.enemies.map { e -> e.copy(rank = MobRank.ELITE) }) }
        val h = ArenaEngine.castSkill(heavy, SkillGemId.BRINEHOOK).run(0.5f)
        assertTrue(h.enemies[0].x > 0.7f && h.lost(0) > 0f)
    }

    @Test fun theWhiteHookBurstsThePile() {
        val cast = ArenaEngine.castSkill(arena(100f, gems(SkillGemId.BRINEHOOK), 0.8f to 0f), SkillGemId.BRINEHOOK)
        val bitten = cast.lost(0)
        val flying = cast.run(0.3f)
        assertEquals("Only the bite so far", bitten, flying.lost(0), 0f)
        assertTrue("Then the pile bursts", flying.run(0.3f).lost(0) > bitten * 1.3f)
    }

    @Test fun abilitiesAreFoundInActTwoAndNeverInActOne() {
        val r = Random(5)
        assertNull(AbilityRules.drop(emptySet(), 1, r))
        assertEquals("The first comes for certain", SkillGemId.SHOCKWAVE, AbilityRules.drop(emptySet(), 2, r))
        val next = List(400) { AbilityRules.drop(setOf(SkillGemId.SHOCKWAVE), 2, r) }
        assertTrue(next.count { it == SkillGemId.BRINEHOOK } in 110..210 && next.all { it == null || it == SkillGemId.BRINEHOOK })
        assertNull(AbilityRules.drop(AbilityRules.found.toSet(), 4, r))
        repeat(20) {
            val s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 11, act = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet()), foundTraits = setOf(TraitId.COLD_BITE))), ActOneZone.WHITE_FORD)
            assertEquals(1, s.enemies.count { it.ability == SkillGemId.SHOCKWAVE })
        }
    }

    @Test fun aFoundAbilityTakesAFreePlaceAndCanChangePlaces() {
        val base = ArenaState.initial(HeroLoadout(heroLevel = 12, gems = GemLoadout(learnt, passives = listOf(PassiveGem("a", PassiveId.STAMINA, ItemKind.MARKED, 8)), placed = mapOf("DASH" to listOf("a")))))
        val got = LootRules.pickUp(base, listOf(ArenaGroundLoot(1, 0f, 0f, ability = SkillGemId.SHOCKWAVE)))
        assertEquals(learnt + SkillGemId.SHOCKWAVE, got.gems.skills)
        assertEquals("What lay with Dash stays with Dash", listOf("a"), got.gems.placed["DASH"])
        assertTrue(got.gems.placed["SHOCKWAVE"].isNullOrEmpty())
        val more = LootRules.pickUp(got, listOf(ArenaGroundLoot(2, 0f, 0f, ability = SkillGemId.BRINEHOOK)))
        assertEquals("No fifth place", got.gems.skills, more.gems.skills)
        val sat = ArenaEngine.seatSkill(more, SkillGemId.BRINEHOOK, 0)
        assertEquals(SkillGemId.BRINEHOOK, sat.gems.skills[0])
        assertFalse(SkillGemId.CLEAVE in sat.gems.skills)
        val swapped = ArenaEngine.seatSkill(sat, SkillGemId.SHOCKWAVE, 0)
        assertEquals(listOf(SkillGemId.SHOCKWAVE, SkillGemId.BRINEHOOK), listOf(swapped.gems.skills[0], swapped.gems.skills[3]))
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(swapped.toLoadout())).gems
        assertEquals(swapped.gems.skills, back.skills)
        assertEquals(swapped.gems.abilities, back.abilities)
        assertEquals(swapped.gems.placed.filterValues { it.isNotEmpty() }, back.placed)
    }

    @Test fun supportsFollowWhenTheyFit() {
        val g = gems(SkillGemId.CLEAVE, SkillGemId.BOLT).copy(supports = mapOf(SkillGemId.BOLT to listOf(SupportGemId.SPLIT, SupportGemId.KINDLE)))
        val n = GemRules.seat(g, SkillGemId.SHOCKWAVE, 1, 12)
        assertEquals("Split needs a shot", listOf(SupportGemId.KINDLE), n.supportsOf(SkillGemId.SHOCKWAVE))
        assertTrue(n.supportsOf(SkillGemId.BOLT).isEmpty())
    }
}

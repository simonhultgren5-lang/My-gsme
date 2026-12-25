package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PassiveGemTest {
    private fun gem(id: String, type: PassiveId, kind: ItemKind = ItemKind.MARKED, roll: Int = type.range(kind).last) = PassiveGem(id, type, kind, roll)
    private fun state(level: Int = 12, vararg g: PassiveGem, owned: Set<SupportGemId> = emptySet()) =
        ArenaState.initial(HeroLoadout(heroLevel = level, gems = GemLoadout(SkillGemId.entries.filter { it.act == 0 }, owned = owned, passives = g.toList())))

    @Test fun aPlacedGemGivesItsStatAndTakingItOutTakesItBack() {
        val s = state(12, gem("a", PassiveId.STAMINA), gem("b", PassiveId.STRENGTH))
        val on = ArenaEngine.togglePassiveGem(ArenaEngine.togglePassiveGem(s, "DASH", "a"), "CLEAVE", "b")
        assertEquals(s.player.stats.stamina + 10f, on.player.stats.stamina, 0.01f)
        assertTrue(on.player.maxHp > s.player.maxHp && on.player.weaponMaxDamage > s.player.weaponMaxDamage)
        val off = ArenaEngine.togglePassiveGem(on, "DASH", "a")
        assertEquals(s.player.maxHp, off.player.maxHp, 0.01f)
        assertEquals("It moves, it is never in two places", 1, ArenaEngine.togglePassiveGem(on, "BOLT", "a").gems.placed.values.count { "a" in it })
    }

    @Test fun gemsAndSupportsShareThePlaces() {
        var s = state(6, gem("a", PassiveId.STAMINA), gem("b", PassiveId.STRENGTH), gem("c", PassiveId.CRIT), owned = setOf(SupportGemId.KINDLE))
        s = ArenaEngine.togglePassiveGem(ArenaEngine.togglePassiveGem(s, "CLEAVE", "a"), "CLEAVE", "b")
        assertTrue("Two places at level 6", ArenaEngine.toggleSupportGem(s, SkillGemId.CLEAVE, SupportGemId.KINDLE).gems.supportsOf(SkillGemId.CLEAVE).isEmpty())
        assertEquals(s, ArenaEngine.togglePassiveGem(s, "CLEAVE", "c"))
    }

    @Test fun cooldownWorksOnlyWhereItLiesAndNeverOnCleaveOrDash() {
        val s = state(12, gem("a", PassiveId.COOLDOWN))
        assertTrue(ArenaEngine.togglePassiveGem(s, "CLEAVE", "a").gems.placed.values.flatten().isEmpty())
        assertTrue(ArenaEngine.togglePassiveGem(s, "DASH", "a").gems.placed.values.flatten().isEmpty())
        val on = ArenaEngine.togglePassiveGem(s, "BOLT", "a")
        assertEquals(0.03f, on.gems.modsFor(SkillGemId.BOLT).cooled, 0.0001f)
        assertEquals(0f, on.gems.modsFor(SkillGemId.FLAME_WAVE).cooled, 0f)
        assertTrue(ArenaEngine.triggerBolt(on).player.boltCd < ArenaEngine.triggerBolt(s).player.boltCd)
        assertEquals("Never more than a quarter", StatRules.MAX_COOLDOWN, StatRules.cooldownCut(HeroStats(focus = 160f), 0.5f), 0f)
    }

    @Test fun dashKeepsItsPlacesWithFourAbilities() {
        val s = state(12, gem("a", PassiveId.STAMINA), gem("b", PassiveId.HEAT), gem("c", PassiveId.CRIT)).let { it.copy(gems = it.gems.copy(skills = SkillGemId.entries.take(4), abilities = AbilityRules.found.toSet())) }
        val on = listOf("a", "b", "c").fold(s) { t, id -> ArenaEngine.togglePassiveGem(t, "DASH", id) }
        assertEquals("Two places and no third", listOf("a", "b"), on.gems.placed["DASH"])
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(on.toLoadout())).gems
        assertEquals(4, back.skills.size)
        assertEquals(listOf("a", "b"), back.placed["DASH"])
    }

    @Test fun theSaveKeepsGemsPlacesAndGrades() {
        var s = state(12, gem("a", PassiveId.HEAT, ItemKind.LIVING), gem("b", PassiveId.CRIT), owned = setOf(SupportGemId.KINDLE))
        s = ArenaEngine.togglePassiveGem(s, "DASH", "a").let { it.copy(gems = it.gems.found(SupportGemId.KINDLE, ItemKind.MARKED)) }
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout()))
        assertEquals(s.gems.passives, back.gems.passives)
        assertEquals(s.gems.placed.filterValues { it.isNotEmpty() }, back.gems.placed)
        assertEquals(ItemKind.MARKED, back.gems.grade(SupportGemId.KINDLE))
        assertEquals(s.player.stats.heat, ArenaState.initial(back).player.stats.heat, 0.0001f)
    }

    @Test fun aBetterSupportReplacesTheOldAndAPoorerNeverDoes() {
        val g = GemLoadout().found(SupportGemId.KINDLE, ItemKind.MARKED).found(SupportGemId.KINDLE, ItemKind.PLAIN)
        assertEquals(ItemKind.MARKED, g.grade(SupportGemId.KINDLE))
        val on = g.copy(supports = mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.KINDLE)))
        assertEquals(0.72f, on.modsFor(SkillGemId.CLEAVE).burnFraction, 0.001f)
        for (u in SupportGemId.entries) assertEquals("A common one is as it always was: $u", u.description, SupportGrades.text(u, ItemKind.PLAIN))
        for (u in SupportGemId.entries) assertEquals("Each grade reads differently: $u", 4, ItemKind.entries.take(4).map { SupportGrades.text(u, it) }.toSet().size)
    }

    @Test fun everyZoneGivesSomethingForThePlaces() {
        val r = Random(3)
        val mine = SupportGemId.entries.filter { it.act == 1 }.toSet()
        val got = (1..400).flatMap { LootRules.gradedGems(mine, emptyMap(), r, 1) }
        assertTrue("Better copies come when all are owned", got.size > 120 && got.all { it.second > ItemKind.PLAIN && it.second <= ItemKind.MARKED })
        assertTrue(LootRules.gradedGems(SupportGemId.entries.toSet(), SupportGemId.entries.associateWith { ItemKind.LIVING }, r, 4).isEmpty())
        val rolled = List(3000) { PassiveGems.roll(1, r) }
        assertEquals(PassiveId.entries.toSet(), rolled.map { it.type }.toSet())
        assertTrue("No epic in Act 1", rolled.none { it.kind > ItemKind.MARKED })
        assertTrue(rolled.all { it.roll in it.type.range(it.kind) })
        assertTrue(List(3000) { PassiveGems.roll(4, r) }.any { it.kind == ItemKind.LIVING })
    }

    @Test fun aFullPouchMeltsThePoorest() {
        val many = List(PassiveGems.MAX_LOOSE) { gem("g$it", PassiveId.CRIT) }
        val (g, shards) = PassiveGems.add(GemLoadout(passives = many), listOf(gem("poor", PassiveId.CRIT, ItemKind.PLAIN)))
        assertEquals(many.size, g.passives.size)
        assertTrue(g.passives.none { it.id == "poor" } && shards == PassiveGems.melt(ItemKind.PLAIN))
    }
}

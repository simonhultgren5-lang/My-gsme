package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FiringTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet())
    private fun hero(p: FiringProgress = FiringProgress()) = ArenaState.initial(HeroLoadout(heroLevel = 10, act = done, livingGiven = true, foundTraits = setOf(TraitId.COLD_BITE), firing = p))
    private fun lit(vararg flaws: FiringFlaw, step: Int = 1, zone: ActOneZone = ActOneZone.OLD_MINE, prize: FiringPrize = FiringPrize.PURSE): ArenaState {
        val f = Firing(step, zone, flaws.toSet(), prize)
        return ArenaEngine.startFiring(hero(FiringProgress(step - 1, listOf(f, f, f))), 0)
    }
    /** Kills everybody and steps until the end screen. */
    private fun ArenaState.win(): ArenaState {
        var s = copy(enemies = enemies.map { it.copy(hp = 0f) })
        repeat(400) { if (s.phase == ArenaPhase.PLAYING) s = ArenaEngine.step(s, 0.02f, 0f, 0f) }
        return s
    }

    @Test fun theForgeIsClosedUntilTheWardenIsDead() {
        val early = ArenaState.initial(HeroLoadout(act = ActOneProgress(clearedZones = setOf(ActOneZone.ASHFORD_FIELDS))))
        assertTrue(early.firing.cards.isEmpty())
        assertSame(early, ArenaEngine.startFiring(early, 0))
        assertEquals(3, hero().firing.cards.size)
    }

    @Test fun threeFairAndDifferentCardsAtEveryStep() {
        for (d in 0..FiringRules.STEPS) repeat(60) { seed ->
            val c = FiringRules.cards(d, Random(seed))
            val step = (d + 1).coerceAtMost(FiringRules.STEPS)
            assertEquals(3, c.map { it.flaws }.toSet().size)
            assertTrue(c.all { it.step == step && it.flaws.size == FiringRules.flawCount(step) && FiringRules.fair(it.flaws) })
            if (step < FiringRules.STEPS) assertEquals(3, c.map { it.zone }.toSet().size) else assertTrue(c.all { it.zone == ActOneZone.FORGE_DEPTHS })
            assertEquals(step % 3 == 0, c.all { it.prize == FiringPrize.LIVING })
        }
    }

    @Test fun eachStepIsHotterAndTheFlawsAreThere() {
        fun boss(step: Int) = lit(step = step, zone = ActOneZone.FORGE_DEPTHS).enemies.first { it.type == ArenaEnemyType.BOSS }
        assertEquals(1.12f * 1.12f, boss(3).maxHp / boss(1).maxHp, 0.01f)
        assertEquals(FiringRules.DAMAGE_PER_STEP * FiringRules.DAMAGE_PER_STEP, boss(3).damage / boss(1).damage, 0.01f)
        val plain = lit()
        assertTrue(lit(FiringFlaw.FULL_KILN).enemies.size > plain.enemies.size * 1.12f)
        assertTrue("Fuller with every step", lit(step = 10).enemies.size > plain.enemies.size * 1.2f)
        assertTrue(lit(FiringFlaw.SLAG_CRUST).enemies.count { it.shell && it.type == ArenaEnemyType.IMP } > 8)
        assertTrue(lit(FiringFlaw.HUNGRY_DARK).enemies.filter { MobPower.WHITE_HUNGER in it.powers }.map { it.pack }.toSet().size >= 2)
        assertEquals(plain.enemies.count { it.rank == MobRank.ELITE } + 1, lit(FiringFlaw.TWO_CROWNS).enemies.count { it.rank == MobRank.ELITE })
        // Nobody from the first zone is weak here
        assertEquals(FiringRules.LEVEL, lit(zone = ActOneZone.ASHFORD_FIELDS).enemyLevel)
    }

    @Test fun theFlawsReachTheHeroAndLeaveWithHim() {
        val hot = ArenaPlayer(heat = 50f, heatIdle = 1f)
        assertEquals(50f, HeatRules.cooled(hot, 0.1f).heat, 0f)
        assertTrue(HeatRules.cooled(hot.copy(flaws = setOf(FiringFlaw.COLD_DRAUGHT)), 0.1f).heat < 50f)
        val s = lit(FiringFlaw.BRITTLE_STEEL)
        assertEquals(setOf(FiringFlaw.BRITTLE_STEEL), s.player.flaws)
        assertTrue(ArenaState.initial(s.toLoadout()).player.flaws.isEmpty())
    }

    @Test fun winningGivesThePrizeAndTheNextStep() {
        val s = lit(step = 1)
        val end = s.win()
        assertEquals(ArenaPhase.VICTORY, end.phase)
        assertEquals(1, end.firing.done)
        assertTrue(end.firing.cards.all { it.step == 2 })
        assertEquals((60 + 15) * 2, end.actReward?.shards)
        assertEquals("The act itself does not change", s.act, end.act)
        val living = lit(step = 3, prize = FiringPrize.LIVING).win().choice.filter { it.pair == FiringRules.PRIZE_PAIR }
        assertEquals(2, living.map { it.item.trait }.toSet().size)
        assertTrue(living.all { it.item.kind == ItemKind.LIVING })
        assertEquals("The end stays the end", FiringRules.STEPS, lit(step = 12, zone = ActOneZone.FORGE_DEPTHS).win().firing.done)
    }

    @Test fun cardsAreSavedAndOldSavesGetSome() {
        val s = hero(FiringProgress(4))
        val again = ArenaState.initial(InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout())))
        assertEquals(s.firing, again.firing)
        val old = org.json.JSONObject(InventoryRepository.encodeLoadout(s.toLoadout())).apply { remove("firing") }.toString()
        assertEquals(3, ArenaState.initial(InventoryRepository.decodeLoadout(old)).firing.cards.size)
    }

    @Test fun aRetryFindsTheSameEnemies() {
        val s = lit(FiringFlaw.FULL_KILN, FiringFlaw.SLAG_CRUST, step = 9)
        val again = ArenaEngine.retryZone(s)
        assertEquals(s.enemies.map { it.id }.toSet(), again.enemies.map { it.id }.toSet())
        assertEquals(s.enemies.count { it.shell }, again.enemies.count { it.shell })
        assertEquals(s.player.flaws, again.player.flaws)
    }
}

package com.example

import com.example.data.models.*
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class StormTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet())
    private fun state(heat: Float, vararg types: ArenaEnemyType, form: QuenchForm = QuenchForm.BLADESTORM, gems: List<SupportGemId> = emptyList(), at: Float = 0.25f): ArenaState {
        val s = ArenaState.initial()
        return s.copy(
            act = done, gems = s.gems.copy(form = form, formGems = gems, owned = gems.toSet()),
            player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, hp = 1e6f, maxHp = 1e6f),
            enemies = types.mapIndexed { i, t -> ArenaEnemy(i + 1L, t, at, 0.02f * i, 1e6f, 1e6f, 0f, 0f) }
        )
    }
    private fun ArenaState.lost(i: Int = 0) = enemies[i].maxHp - enemies[i].hp
    private fun ArenaState.run(seconds: Float, each: (ArenaState) -> ArenaState = { it }): ArenaState { var s = this; var t = 0f; while (t < seconds) { s = each(ArenaEngine.step(s, 0.02f, 0f, 0f)); t += 0.02f }; return s }
    private fun held(s: ArenaState, x: Float = 0.25f) = s.copy(enemies = s.enemies.map { it.copy(x = x, y = 0f, knockVx = 0f, knockVy = 0f) })

    @Test fun theStormSpendsTheHeatOverTimeAndThenEnds() {
        var s = ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP))
        assertNotNull(s.player.storm); assertEquals(1, s.player.quenches)
        s = s.run(1.3f)
        assertTrue("half burned: ${s.player.heat}", s.player.heat in 35f..60f)
        s = s.run(1.5f)
        assertNull(s.player.storm); assertEquals(0f, s.player.heat, 0f)
    }

    @Test fun whoeverStandsInItTakesMoreThanFromABurstButNotTwiceAsMuch() {
        for ((heat, stage) in listOf(30f to HeatStage.RED, 70f to HeatStage.ORANGE, 95f to HeatStage.WHITE)) {
            val n = 40
            val storm = (1..n).map { ArenaEngine.triggerQuench(state(heat, ArenaEnemyType.IMP)).run(3f) { held(it) }.lost() }.average()
            val burst = (1..n).map { ArenaEngine.triggerQuench(state(heat, ArenaEnemyType.IMP, form = QuenchForm.PLAIN)).run(3f) { held(it) }.lost() }.average()
            assertTrue("$stage storm $storm burst $burst", storm > burst * 1.45 && storm < burst * 1.95)
        }
    }

    @Test fun noDashAndNoBlowsWhileItWhirls() {
        val s = ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP))
        assertEquals(0f, ArenaEngine.triggerDash(s, 1f, 0f).player.dashTimer, 0f)
        assertSame(s, ArenaEngine.castSkill(s, SkillGemId.CLEAVE))
    }

    @Test fun theSecondPressKeepsTheHeatThatIsLeft() {
        val s = ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP))
        assertNotNull("not at once", ArenaEngine.triggerQuench(s).player.storm)
        val half = ArenaEngine.triggerQuench(s.run(1.3f))
        assertNull(half.player.storm); assertTrue(half.player.heat > 30f)
        assertNull("then it has to wait", ArenaEngine.triggerQuench(half).player.storm)
    }

    @Test fun startingAndStoppingIsNeverBetterThanLettingItRun() {
        fun total(stopEarly: Boolean): Double = (1..30).map {
            var s = ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP))
            s = s.run(4f) { q -> held(if (stopEarly || q.player.storm == null) ArenaEngine.triggerQuench(q) else q) }
            s.lost()
        }.average()
        assertTrue(total(true) < total(false))
    }

    @Test fun colorsKeepTheirJobs() {
        val shell = state(70f, ArenaEnemyType.BRUTE).let { s -> s.copy(enemies = s.enemies.map { it.copy(shell = true) }) }
        assertFalse(ArenaEngine.triggerQuench(shell).enemies[0].shell)
        val red = state(30f, ArenaEnemyType.IMP).let { it.copy(projectiles = listOf(ArenaProjectile(99, false, 0.2f, 0f, 0f, 0f, 5f, 2f, 0.03f))) }
        val s = ArenaEngine.triggerQuench(red.copy(player = red.player.copy(dashCd = 2f)))
        assertTrue(s.projectiles.isEmpty())
        assertTrue("shoved", s.enemies[0].knockVx > 0f)
        assertEquals(0f, s.run(1.4f).player.dashCd, 0f)
    }

    @Test fun gemsInQuenchWorkInBothForms() {
        for (form in QuenchForm.entries) {
            assertTrue(form.name, ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, form = form, gems = listOf(SupportGemId.CHILL))).enemies[0].chillTimer > 0f)
            assertTrue(form.name, ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, form = form, gems = listOf(SupportGemId.KINDLE))).enemies[0].burnTimer > 0f)
            val far = 0.85f
            assertEquals(form.name, 0f, ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, form = form, at = far)).lost(), 0f)
            assertTrue(form.name, ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, form = form, gems = listOf(SupportGemId.WIDEN), at = far)).lost() > 0f)
        }
        val plain = (1..30).map { ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP)).run(7f) { held(it) }.lost() }.average()
        val burning = (1..30).map { ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, gems = listOf(SupportGemId.KINDLE))).run(7f) { held(it) }.lost() }.average()
        assertTrue("kindle gives ${burning / plain}", burning / plain in 1.45..1.75)
    }

    @Test fun formsOpenWhenTheActIsDoneAndAreSaved() {
        val early = ArenaState.initial()
        assertEquals(QuenchForm.PLAIN, ArenaEngine.setForm(early, QuenchForm.BLADESTORM).gems.form)
        var s = early.copy(act = done, gems = early.gems.copy(owned = setOf(SupportGemId.WIDEN), supports = mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN))))
        s = ArenaEngine.toggleFormGem(ArenaEngine.setForm(s, QuenchForm.BLADESTORM), SupportGemId.WIDEN)
        assertNull("one copy, so it moved", s.gems.ownerOf(SupportGemId.WIDEN))
        val back = ArenaState.initial(InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout())))
        assertEquals(QuenchForm.BLADESTORM, back.gems.form)
        assertEquals(listOf(SupportGemId.WIDEN), back.gems.formGems)
        val home = ArenaEngine.toggleSupportGem(back.copy(player = back.player.copy(level = 6)), SkillGemId.CLEAVE, SupportGemId.WIDEN)
        assertTrue(home.gems.formGems.isEmpty())
    }

    @Test fun aThrownStormStaysWhereItLanded() {
        val s = state(95f, ArenaEnemyType.IMP, at = 0.8f).let { it.copy(player = it.player.copy(facingX = 1f, facingY = 0f, traits = mapOf(TraitId.FAR_QUENCH to false))) }
        val storm = ArenaEngine.triggerQuench(s).player.storm!!
        assertEquals(0.8f, storm.x!!, 0.01f)
    }

    @Test fun theBladesCatchPartOfEveryBlow() {
        val p = state(95f, ArenaEnemyType.IMP)
        assertEquals(TreeRules.takes(p.player) * StormRules.TAKES, TreeRules.takes(ArenaEngine.triggerQuench(p).player), 0.001f)
    }

    @Test fun enemiesTakeNothingFromAStormThatHasNoHeat() {
        assertNull(ArenaEngine.triggerQuench(state(10f, ArenaEnemyType.IMP)).player.storm)
    }

    @Test fun theBladeRestsAfterAStorm() {
        for (heat in listOf(30f, 70f, 95f)) {
            val time = StormRules.seconds(HeatRules.stage(heat))
            val over = ArenaEngine.triggerQuench(state(heat, ArenaEnemyType.IMP)).run(time + 0.1f)
            assertNull(over.player.storm)
            val hot = over.copy(player = over.player.copy(heat = 95f, quenchCd = 0f))
            assertNull("Too soon", ArenaEngine.triggerQuench(hot).player.storm)
            assertNotNull("Rested", ArenaEngine.triggerQuench(hot.run(time * StormRules.REST + 0.1f) { it.copy(player = it.player.copy(heat = 95f, whiteTimer = 0f)) }).player.storm)
        }
        // Stopped early it rests less, and a plain quench never has to
        val stopped = ArenaEngine.triggerQuench(ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP)).run(0.6f))
        assertTrue(stopped.player.stormRest in 0.7f..1.1f)
        assertEquals(0f, ArenaEngine.triggerQuench(state(95f, ArenaEnemyType.IMP, form = QuenchForm.PLAIN)).player.stormRest, 0f)
    }

    @Test fun theStormNeverRunsMoreThanTwoFifthsOfTheTime() {
        var s = state(30f, ArenaEnemyType.IMP); var on = 0
        repeat(3000) {
            if (s.player.storm == null) s = ArenaEngine.triggerQuench(s.copy(player = s.player.copy(heat = 30f)))
            if (s.player.storm != null) on++
            s = held(ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f))
        }
        assertTrue("$on of 3000", on in 900..1230)
    }
}

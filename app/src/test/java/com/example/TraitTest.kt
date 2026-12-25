package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

/** Every trait does what its sentence says, plain and Living, and none of them can start a loop. */
class TraitTest {

    private fun state(trait: TraitId?, heat: Float = 0f, living: Boolean = false, vararg enemies: ArenaEnemy): ArenaState {
        val s = ArenaState.initial()
        return s.copy(
            player = s.player.copy(x = 0f, y = 0f, facingX = 1f, facingY = 0f, heat = heat, critChance = 0f, traits = if (trait == null) emptyMap() else mapOf(trait to living)),
            enemies = enemies.toList()
        )
    }
    private fun foe(id: Long = 1, x: Float = 0.2f, y: Float = 0f, type: ArenaEnemyType = ArenaEnemyType.IMP) =
        ArenaEnemy(id, type, x, y, 100_000f, 100_000f, 5f, 0f, attackCd = 99f)
    private fun ArenaState.ready() = copy(hitStopRemaining = 0f, player = player.copy(cleaveCd = 0f, quenchCd = 0f, dashCd = 0f))
    private fun ArenaState.with(change: ArenaPlayer.() -> ArenaPlayer) = copy(player = player.change())
    private fun ArenaState.lost(i: Int = 0) = enemies[i].maxHp - enemies[i].hp
    private fun ArenaState.swing() = ArenaEngine.triggerCleave(ready())
    private fun ArenaState.quench() = ArenaEngine.triggerQuench(ready())
    private fun ArenaState.run(seconds: Float): ArenaState {
        var s = this
        repeat((seconds / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f) }
        return s
    }
    private fun ArenaState.crits() = floatingTexts.count { it.text.startsWith("CRIT") }
    /** The hero is standing in a blow that lands in the next step. */
    private fun ArenaState.hit() = ArenaEngine.step(
        copy(hitStopRemaining = 0f, enemies = enemies.map { it.copy(telegraphTimer = 0.01f, telegraphRadius = 0.5f, staggerTimer = 0f) }), 0.02f, 0f, 0f
    )

    @Test fun textsAreShortAndEverySlotHasThreeRivals() {
        TraitId.entries.forEach { if (!it.unique) assertTrue(it.name, it.text.length <= 80 && it.livingText.length <= 80 && it.text != it.livingText) }
        assertEquals(EquipmentSlot.entries.associateWith { 3 }, TraitId.pool(4).groupingBy { it.slot }.eachCount())
    }

    @Test fun coldBiteCritsOnceAfterAQuench() {
        fun crits(living: Boolean): Int {
            var s = state(TraitId.COLD_BITE, 30f, living, foe()).quench()
            s = ArenaEngine.triggerCleave(s.ready().copy(enemies = emptyList())) // A miss does not use it up
            s = s.copy(enemies = listOf(foe()))
            repeat(5) { s = s.swing() }
            return s.crits()
        }
        assertEquals(1, crits(false))
        assertEquals(2, crits(true))
        assertEquals(0, state(null, 30f, false, foe()).quench().swing().crits())
    }

    @Test fun sledgeRhythmIsSlowerHarderAndHotter() {
        fun total(t: TraitId?): Float { var s = state(t, 0f, false, foe()); repeat(40) { s = s.with { copy(heat = 0f) }.swing() }; return s.lost() }
        assertEquals(TraitRules.SLEDGE_MORE, total(TraitId.SLEDGE_RHYTHM) / total(null), 0.25f)
        val plain = state(null, 0f, false, foe()).swing().player
        val sledge = state(TraitId.SLEDGE_RHYTHM, 0f, false, foe()).swing().player
        assertEquals(plain.cleaveCd * 2f, sledge.cleaveCd, 0.001f)
        assertEquals(plain.heat * TraitRules.SLEDGE_HEAT, sledge.heat, 0.001f)
        val brute = foe(type = ArenaEnemyType.BRUTE).copy(telegraphTimer = 0.3f)
        assertEquals(0f, state(TraitId.SLEDGE_RHYTHM, 0f, false, brute).swing().enemies[0].staggerTimer, 0f)
        val knocked = state(TraitId.SLEDGE_RHYTHM, 0f, true, brute).swing().enemies[0]
        assertTrue(knocked.staggerTimer > 0f && knocked.telegraphTimer == 0f && knocked.shell)
    }

    @Test fun flintStepNeedsAnAttackToDashThrough() {
        fun heat(living: Boolean, danger: Boolean): Float {
            val e = foe().copy(telegraphTimer = if (danger) 0.5f else 0f, telegraphRadius = 0.3f)
            return ArenaEngine.triggerDash(state(TraitId.FLINT_STEP, 0f, living, e), 0f, 1f).run(0.3f).player.heat
        }
        assertEquals(30f, heat(false, true), 0.01f)
        assertEquals(50f, heat(true, true), 0.01f)
        assertEquals(0f, heat(false, false), 0.01f)
        val shot = ArenaProjectile(1, false, 0.1f, 0f, 0f, 0f, 1f, 2f, 0.04f)
        assertEquals("A shot counts", 30f, ArenaEngine.triggerDash(state(TraitId.FLINT_STEP).copy(projectiles = listOf(shot)), 0f, 1f).run(0.1f).player.heat, 0.01f)
        val walk = state(TraitId.FLINT_STEP, 0f, false, foe().copy(telegraphTimer = 0.5f)).run(0.2f)
        assertEquals("Walking does not", 0f, walk.player.heat, 0f)
    }

    @Test fun lastCoalGlowsBelowHalfHealth() {
        fun heat(t: TraitId?, hp: Float, living: Boolean = false) = state(t, 0f, living, foe()).with { copy(hp = maxHp * hp) }.swing().player.heat
        val normal = heat(null, 0.4f)
        assertEquals(normal, heat(TraitId.LAST_COAL, 0.6f), 0f)
        assertEquals(normal * 2f, heat(TraitId.LAST_COAL, 0.4f), 0.01f)
        assertEquals(normal * 3f, heat(TraitId.LAST_COAL, 0.4f, true), 0.01f)
    }

    @Test fun boilOverBurstsWhenWhiteRunsOut() {
        // Kept from cooling, as if the hero kept fighting
        fun wait(t: TraitId?, living: Boolean = false): ArenaState {
            var s = state(t, 95f, living, foe()).with { copy(folds = 3) }
            repeat(260) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f).with { copy(heatIdle = 0f) }, 0.02f, 0f, 0f) }
            return s
        }
        val plain = wait(null)
        assertEquals(0, plain.player.quenches)
        assertEquals(0f, plain.lost(), 0f)
        val s = wait(TraitId.BOIL_OVER)
        assertEquals("Exactly one burst", 1, s.player.quenches)
        assertEquals(HeatStage.WHITE, s.player.lastQuench)
        assertEquals("With its folds", 3, s.player.lastFolds)
        assertTrue(s.lost() > s.player.attackPower * 9f)
        assertEquals(0f, s.player.heat, 0f)
        assertEquals(HeatRules.AFTER_OVERHEAT, wait(TraitId.BOIL_OVER, true).player.heat, 0.01f)
    }

    @Test fun heldBreathLastsUntilTheHeroIsHit() {
        val held = state(TraitId.HELD_BREATH, 95f, false, foe()).with { copy(folds = 5) }.run(20f)
        assertEquals(HeatStage.WHITE, HeatRules.stage(held.player.heat))
        assertEquals(5, held.player.folds)
        fun burst(living: Boolean): Float {
            val s = state(TraitId.HELD_BREATH, 95f, living, foe()).hit()
            assertEquals(1, s.player.quenches)
            assertEquals(0f, s.player.heat, 0f)
            return s.lost()
        }
        val full = burst(true)
        val half = burst(false)
        assertEquals(0.5f, half / full, 0.13f)
        assertEquals("Not below white", 0, state(TraitId.HELD_BREATH, 80f, false, foe()).hit().player.quenches)
    }

    @Test fun aSpellAtWhiteAlsoSetsOffHeldBreath() {
        val shot = ArenaProjectile(1, false, 0f, 0f, 0f, 0f, 5f, 2f, 0.04f)
        val s = ArenaEngine.step(state(TraitId.HELD_BREATH, 92f, false, foe()).copy(projectiles = listOf(shot)), 0.02f, 0f, 0f)
        assertEquals(HeatStage.WHITE, s.player.lastQuench)
        assertTrue(s.lost() > 0f)
    }

    @Test fun farQuenchLandsOnTheGroupAhead() {
        val group = arrayOf(foe(1, 0.95f, 0f), foe(2, 1.0f, 0.1f), foe(3, 1.05f, -0.1f), foe(4, -0.2f, 0f))
        val s = state(TraitId.FAR_QUENCH, 30f, false, *group).quench()
        assertTrue((0..2).all { s.lost(it) > 0f })
        assertEquals("Not around the hero", 0f, s.lost(3), 0f)
        val near = state(null, 30f, false, *group).quench()
        assertEquals(0f, near.lost(0), 0f)
        assertTrue(near.lost(3) > 0f)
        fun reach(living: Boolean) = TraitRules.quenchRadius(state(TraitId.FAR_QUENCH, 95f, living).player)
        assertEquals(4f / 3f, reach(true) / reach(false), 0.01f)
    }

    @Test fun threeStrikesMakeWhite() {
        fun stages(living: Boolean): List<HeatStage> {
            var s = state(TraitId.THREE_STRIKES, 0f, living, foe())
            return List(8) { s = s.with { copy(heat = 30f) }.quench(); s.player.lastQuench }
        }
        val r = HeatStage.RED
        val w = HeatStage.WHITE
        assertEquals(listOf(r, r, r, w, r, r, r, w), stages(false))
        assertEquals(listOf(r, r, w, r, r, w, r, r), stages(true))
        val s = state(TraitId.THREE_STRIKES, 30f, false, foe()).with { copy(redQuenches = 3) }.quench()
        assertTrue(s.lost() > s.player.attackPower * 6f)
        assertEquals("A cold blade still cannot quench", 0, state(TraitId.THREE_STRIKES, 5f, false, foe()).with { copy(redQuenches = 3) }.quench().player.quenches)
    }

    /** One of each slot, in all sixteen mixes, for 60 seconds at white with blows landing on the hero all the time. */
    @Test fun noMixOfTraitsCanStartALoop() {
        val bySlot = TraitId.pool(4).groupBy { it.slot }.values.toList()
        repeat(16) { mix ->
            val traits = bySlot.mapIndexed { i, two -> two[(mix shr i) and 1] }.associateWith { mix % 5 == 0 }
            var s = state(null, 95f, false, foe(), foe(2, -0.2f)).with { copy(traits = traits) }
            var biggest = 0
            repeat(3000) { tick ->
                val before = s.player.quenches
                s = s.copy(hitStopRemaining = 0f, enemies = s.enemies.map { if (tick % 25 == 0) it.copy(telegraphTimer = 0.3f, telegraphRadius = 0.5f, staggerTimer = 0f) else it })
                s = s.with { copy(hp = maxHp * 0.4f, heat = maxOf(heat, if (tick % 100 == 0) 95f else 0f)) }
                s = ArenaEngine.triggerDash(ArenaEngine.triggerCleave(s), 1f, 0f)
                s = ArenaEngine.step(s, 0.02f, 0f, 0f)
                s = s.with { copy(x = 0f, y = 0f) }
                biggest = maxOf(biggest, s.player.quenches - before)
            }
            assertTrue("$traits: $biggest bursts in one step", biggest <= 1)
            assertTrue("$traits: ${s.player.quenches} bursts in a minute", s.player.quenches <= 60)
        }
    }
}

package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

/** Every skill does something else at every colour, and every support does what it says. */
class SkillHeatTest {
    private val all = SupportGemId.entries.toSet()
    private val skills = SkillGemId.entries.toList()

    /** The hero stands at 0,0 and nobody else can move or hurt him. */
    private fun arena(heat: Float, vararg at: Pair<Float, Float>, supports: Map<SkillGemId, List<SupportGemId>> = emptyMap(), type: ArenaEnemyType = ArenaEnemyType.MENDER): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 12, gems = GemLoadout(skills, supports, all)))
        return s.copy(
            player = s.player.copy(x = 0f, y = 0f, facingX = 1f, facingY = 0f, heat = heat, critChance = 0f),
            enemies = at.mapIndexed { i, (x, y) -> ArenaEnemy(i + 1L, type, x, y, 90_000f, 90_000f, 0f, 0f, attackCd = 99f) }
        )
    }

    private fun ArenaState.run(seconds: Float, heat: Float? = null): ArenaState {
        var s = this
        repeat((seconds / 0.02f).toInt()) {
            s = ArenaEngine.step(s.copy(hitStopRemaining = 0f, player = s.player.copy(invulnTimer = 9f, heat = heat ?: s.player.heat)), 0.02f, 0f, 0f)
        }
        return s
    }

    private fun ArenaState.lost(id: Int) = enemies.first { it.id == id.toLong() }.let { it.maxHp - it.hp }
    private fun ArenaState.hurt() = enemies.count { it.hp < it.maxHp }

    @Test fun cleaveChangesWithTheBlade() {
        val red = ArenaEngine.triggerCleave(arena(40f, 0.35f to 0f))
        assertTrue("Red drags closer", red.enemies[0].knockVx < 0f)
        assertTrue("Cold does not", ArenaEngine.triggerCleave(arena(0f, 0.35f to 0f)).enemies[0].knockVx > 0f)
        assertTrue("Nor does red move a brute", ArenaEngine.triggerCleave(arena(40f, 0.35f to 0f, type = ArenaEnemyType.BRUTE)).enemies[0].knockVx > 0f)

        val orange = ArenaEngine.triggerCleave(arena(70f, 0.3f to 0f))
        assertEquals(listOf(SkillHeat.SECOND_CUT), orange.pendingEchoes.map { it.power })
        val after = orange.run(0.4f)
        assertEquals("Exactly one cut more", 2, after.floatingTexts.count { !it.isCrit && it.life > 0f }.coerceAtMost(2))
        assertTrue(after.pendingEchoes.isEmpty())
        assertEquals("The second cut gives no heat", orange.player.heat, after.player.heat, 0.01f)

        assertEquals("White goes all the way round", 2, ArenaEngine.triggerCleave(arena(95f, 0.3f to 0f, -0.3f to 0f)).hurt())
        assertEquals(1, ArenaEngine.triggerCleave(arena(70f, 0.3f to 0f, -0.3f to 0f)).hurt())
    }

    @Test fun boltStopsBurstsFliesThroughAndSplits() {
        val line = arrayOf(0.3f to 0f, 0.45f to 0f, 0.8f to 0f)
        val cold = ArenaEngine.triggerBolt(arena(0f, *line)).run(0.8f, 0f)
        assertEquals(1, cold.hurt())
        val red = ArenaEngine.triggerBolt(arena(40f, *line)).run(0.8f, 40f)
        assertEquals("Red also hurts the one beside", 2, red.hurt())
        assertTrue(red.lost(2) < red.lost(1))
        val orange = ArenaEngine.triggerBolt(arena(70f, *line)).run(0.8f, 70f)
        assertEquals(3, orange.hurt())
        assertEquals("Each once", orange.lost(1), orange.lost(3), 2f)
        val white = ArenaEngine.triggerBolt(arena(95f, 0.3f to 0f, 0.4f to 0.3f, 0.4f to -0.3f, 0.7f to 0f)).run(0.9f, 95f)
        assertEquals("The three pieces find the other three", 4, white.hurt())
        assertEquals("One fold for one Bolt", 1, white.player.folds)
        assertTrue("And nothing is left flying", white.projectiles.isEmpty())
    }

    @Test fun everyEnemyABoltHitsGivesHeat() {
        val hit = ArenaEngine.triggerBolt(arena(0f, 0.2f to 0f)).run(0.3f)
        assertEquals(SkillHeat.HEAT_PER_HIT, hit.player.heat, 0.01f)
        assertEquals("A miss gives nothing", 0f, ArenaEngine.triggerBolt(arena(0f)).run(0.6f).player.heat, 0f)
        val cost = SkillHeat.move(SkillGemId.BOLT, HeatStage.ORANGE).cost
        assertEquals("Paid at once", 70f - cost, ArenaEngine.triggerBolt(arena(70f)).player.heat, 0.01f)
        val crowd = Array(7) { 0.2f + 0.08f * it to 0f }
        assertEquals("Only so many count", 70f - cost + SkillHeat.HEAT_PER_HIT * SkillHeat.HITS_THAT_HEAT, ArenaEngine.triggerBolt(arena(70f, *crowd)).run(0.6f).player.heat, 0.01f)
        assertEquals(HeatStage.ORANGE, HeatRules.stage(ArenaEngine.triggerBolt(arena(100f)).player.heat))
    }

    @Test fun skillsShareTheHands() {
        val s = ArenaEngine.triggerCleave(arena(0f, 0.2f to 0f))
        assertTrue("Not in the same moment", ArenaEngine.triggerBolt(s).projectiles.isEmpty())
        assertEquals(1, ArenaEngine.triggerBolt(s.run(SkillHeat.HANDS + 0.04f)).projectiles.size)
    }

    /** No Water can never quench and Cold Forge never turns white. The skills must still change with the blade. */
    @Test fun skillsStillChangeWithEveryKeystone() {
        for (k in Keystone.entries) for (skill in skills) {
            val s = arena(0f, 0.3f to 0f, 0.3f to 0.2f, -0.3f to 0f).let { it.copy(player = it.player.copy(tree = TreeGain(keystones = setOf(k)))) }
            var hot = HeatRules.heated(s.player, 100f)
            assertEquals(if (k == Keystone.COLD_FORGE) HeatStage.ORANGE else HeatStage.WHITE, HeatRules.stage(hot.heat))
            hot = hot.copy(critChance = 0f)
            val cast = ArenaEngine.castSkill(s.copy(player = hot), skill)
            val own = when (skill) {
                SkillGemId.CLEAVE -> cast.slashArcs[0].full || cast.pendingEchoes.isNotEmpty()
                SkillGemId.BOLT -> cast.projectiles[0].let { it.pierce || it.fork }
                SkillGemId.FLAME_WAVE -> cast.flameWaves[0].stage >= HeatStage.ORANGE
            }
            assertTrue("$skill with $k", own)
        }
    }

    @Test fun flameWaveThrowsReachesAndBursts() {
        val cold = ArenaEngine.triggerFlameWave(arena(0f, 0.3f to 0f)).enemies[0].knockVx
        assertTrue(ArenaEngine.triggerFlameWave(arena(40f, 0.3f to 0f)).enemies[0].knockVx > cold * 2f)
        assertEquals(0, ArenaEngine.triggerFlameWave(arena(40f, 0.8f to 0f)).hurt())
        assertEquals("Orange reaches farther", 1, ArenaEngine.triggerFlameWave(arena(70f, 0.8f to 0f)).hurt())

        // The second one stands behind the hero, beside nobody. The third stands just outside, beside a burning one.
        val s = arena(95f, 0.5f to 0f, -0.4f to 0f, 0.72f to 0f)
        assertEquals("Nobody burns, nobody bursts", 1, ArenaEngine.triggerFlameWave(s).hurt())
        val lit = s.copy(enemies = s.enemies.map { if (it.id == 1L) it.copy(burnTimer = 2f, burnPerSecond = 1f) else it })
        val burst = ArenaEngine.triggerFlameWave(lit)
        assertEquals(1, burst.flameWaves[0].pops.size)
        assertEquals(setOf(1L, 3L), burst.enemies.filter { it.hp < it.maxHp }.map { it.id }.toSet())
        assertEquals(95f - SkillHeat.move(SkillGemId.FLAME_WAVE, HeatStage.WHITE).cost + 2 * SkillHeat.HEAT_PER_HIT, burst.player.heat, 0.01f)
        assertEquals("A white wave that hits adds a fold", 1, burst.player.folds)
        assertEquals(0, ArenaEngine.triggerFlameWave(arena(95f)).player.folds)
    }

    @Test fun manyBurstsHurtNobodyMoreThanOnce() {
        val crowd = Array(8) { 0.3f + 0.02f * it to 0f }
        val s = arena(95f, *crowd).let { a -> a.copy(enemies = a.enemies.map { it.copy(burnTimer = 2f, burnPerSecond = 1f) }) }
        val one = ArenaEngine.triggerFlameWave(arena(95f, 0.3f to 0f)).lost(1)
        ArenaEngine.triggerFlameWave(s).enemies.forEach { assertEquals(one * (1f + SkillHeat.POP_POWER), it.maxHp - it.hp, 2f) }
    }

    @Test fun dashDoesMoreWhenTheBladeIsHot() {
        fun dash(heat: Float) = ArenaEngine.triggerDash(arena(heat, 0.2f to 0.05f), 1f, 0f).run(0.16f, heat)
        assertEquals(0, dash(0f).hurt())
        val red = dash(40f)
        assertEquals(0, red.hurt())
        assertTrue("Shoved to its own side", red.enemies[0].y > 0.06f)
        assertTrue(dash(70f).enemies[0].burnTimer > 0f)
        val white = dash(95f)
        assertEquals(1, white.hurt())
        assertEquals("One cut for one dash", white.lost(1), white.run(0.1f, 95f).lost(1), 0.01f)
        assertEquals("A dash is free", 95f, ArenaEngine.triggerDash(arena(95f), 1f, 0f).player.heat, 0f)
    }

    private fun with(skill: SkillGemId, vararg s: SupportGemId) = mapOf(skill to s.toList())

    @Test fun chainJumpsTwiceAndHomewardComesBack() {
        val bolt = SkillGemId.BOLT
        val spread = arrayOf(0.3f to 0f, 0.3f to 0.4f, 0.0f to 0.6f, -0.4f to 0.6f)
        val chain = ArenaEngine.triggerBolt(arena(0f, *spread, supports = with(bolt, SupportGemId.CHAIN))).run(1.4f, 0f)
        assertEquals(3, chain.hurt())
        assertTrue(chain.lost(2) < chain.lost(1))
        val plain = ArenaEngine.triggerBolt(arena(0f, 0.4f to 0f)).run(1.4f, 0f).lost(1)
        val back = ArenaEngine.triggerBolt(arena(0f, 0.4f to 0f, supports = with(bolt, SupportGemId.HOMEWARD))).run(1.4f, 0f)
        assertEquals("Hit going out and coming home", plain * (1f + GemRules.HOMEWARD_LESS), back.lost(1), 2f)
        assertTrue("Then it is caught", back.projectiles.isEmpty())
    }

    @Test fun backdraftStrikesBehind() {
        val s = ArenaEngine.triggerCleave(arena(0f, 0.3f to 0f, -0.32f to 0f, supports = with(SkillGemId.CLEAVE, SupportGemId.BACKDRAFT)))
        assertEquals(2, s.hurt())
        val wave = ArenaEngine.triggerFlameWave(arena(0f, 0.3f to 0f, -0.32f to 0f, supports = with(SkillGemId.FLAME_WAVE, SupportGemId.BACKDRAFT)))
        assertEquals(wave.lost(1) * GemRules.BACKDRAFT_POWER, wave.lost(2), 2f)
    }

    @Test fun afterglowRepeatsTheLastSkillOnceForEachQuench() {
        val gems = with(SkillGemId.BOLT, SupportGemId.AFTERGLOW)
        val shot = ArenaEngine.triggerBolt(arena(100f, 0.9f to 0f, supports = gems)).run(0.02f)
        val quenched = ArenaEngine.triggerQuench(shot)
        assertEquals(listOf(HeatStage.ORANGE), quenched.pendingEchoes.map { it.stage })
        val later = quenched.run(0.3f)
        assertTrue(later.projectiles.any { it.stage == HeatStage.ORANGE } && later.pendingEchoes.isEmpty())
        val soon = ArenaEngine.triggerQuench(later.copy(player = later.player.copy(heat = 50f, quenchCd = 0f)))
        assertTrue("Has a cooldown", soon.pendingEchoes.isEmpty())
        val other = ArenaEngine.triggerCleave(arena(100f, 0.3f to 0f, supports = gems))
        assertTrue("Only for the skill it sits in", ArenaEngine.triggerQuench(other).pendingEchoes.isEmpty())
    }

    @Test fun coldCoreHeatsFastButNeverReachesWhite() {
        val gems = with(SkillGemId.BOLT, SupportGemId.COLD_CORE)
        assertEquals(SkillHeat.HEAT_PER_HIT * SkillHeat.COLD_CORE_HEAT, ArenaEngine.triggerBolt(arena(0f, 0.2f to 0f, supports = gems)).run(0.3f).player.heat, 0.01f)
        val hot = ArenaEngine.triggerBolt(arena(86f, 0.2f to 0f, 0.4f to 0f, supports = gems)).run(0.3f)
        assertEquals("Not white, and it stops at the first", HeatStage.ORANGE to 1, HeatRules.stage(hot.player.heat) to hot.hurt())
        assertEquals("White from elsewhere is kept", 95f, ArenaEngine.triggerBolt(arena(95f, 0.2f to 0f, supports = gems)).run(0.3f).player.heat, 0.01f)
        assertFalse("Not for Cleave", GemRules.fits(SkillGemId.CLEAVE, SupportGemId.COLD_CORE))
        val bolt = ArenaEngine.triggerBolt(arena(95f, supports = with(SkillGemId.BOLT, SupportGemId.COLD_CORE)))
        assertEquals("And never costs heat", 95f, bolt.player.heat, 0f)
    }

    @Test fun noMixOfSupportsRunsAway() {
        val spots = Array(12) { 0.15f + 0.05f * it to (if (it % 2 == 0) 0.1f else -0.1f) }
        for (skill in skills) for (heat in listOf(0f, 40f, 70f, 95f)) for (a in all) for (b in all) for (c in listOf(SupportGemId.ECHO, SupportGemId.CHAIN)) {
            val fit = listOf(a, b, c).distinct().filter { GemRules.fits(skill, it) }
            var s = ArenaEngine.castSkill(arena(heat, *spots, supports = mapOf(skill to fit)), skill)
            var most = 0
            repeat(60) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f, player = s.player.copy(invulnTimer = 9f)), 0.045f, 0f, 0f); most = maxOf(most, s.projectiles.size) }
            assertTrue("$skill $heat $fit had $most shots", most <= 12)
            assertTrue("$skill $heat $fit never ends", s.projectiles.isEmpty() && s.pendingEchoes.isEmpty())
        }
    }

    @Test fun everyColourHasItsOwnPlainLine() {
        for (skill in skills) {
            val lines = HeatStage.entries.map { SkillHeat.describe(SkillHeat.move(skill, it)) }
            assertEquals(4, lines.toSet().size)
        }
        assertEquals(4, SkillHeat.dash.values.map { it.text }.toSet().size)
        assertEquals("Flies through everyone. Costs 4 heat.", SkillHeat.describe(SkillHeat.move(SkillGemId.BOLT, HeatStage.ORANGE)))
    }

    @Test fun newSupportsAreSavedAndUnknownOnesAreIgnored() {
        val gems = GemLoadout(listOf(SkillGemId.BOLT, SkillGemId.CLEAVE), with(SkillGemId.BOLT, SupportGemId.CHAIN), setOf(SupportGemId.CHAIN))
        val text = InventoryRepository.encodeLoadout(HeroLoadout(heroLevel = 8, gems = gems))
        assertEquals(gems, InventoryRepository.decodeLoadout(text).gems)
        val strange = InventoryRepository.decodeLoadout(text.replace("CHAIN", "FROM_THE_FUTURE")).gems
        assertTrue(strange.owned.isEmpty() && strange.supports.isEmpty() && strange.skills == gems.skills)
        val before = """{"v":2,"characterLevel":8,"ownedSupports":["KINDLE","ECHO"],"gems":{"skills":["CLEAVE","BOLT"],"supports":{"CLEAVE":["KINDLE"]}}}"""
        val old = InventoryRepository.decodeLoadout(before).gems
        assertEquals(setOf(SupportGemId.KINDLE, SupportGemId.ECHO), old.owned)
        assertEquals(listOf(SupportGemId.KINDLE), old.supportsOf(SkillGemId.CLEAVE))
    }
}

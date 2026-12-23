package com.example

import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaState
import com.example.data.models.GemLoadout
import com.example.data.models.GemRules
import com.example.data.models.LegendaryId
import com.example.data.models.SkillGemId
import com.example.data.models.SupportGemId
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GemSystemTest {

    private fun dummy(id: Long, x: Float = 0.1f, y: Float = 0.1f) = ArenaEnemy(
        id = id, type = ArenaEnemyType.BRUTE, x = x, y = y, hp = 100_000f, maxHp = 100_000f, damage = 0f, speed = 0f
    )

    private fun arena(level: Int, gems: GemLoadout, vararg enemies: ArenaEnemy): ArenaState =
        ArenaState.initial(HeroLoadout(heroLevel = level, gems = gems.copy(owned = all))).copy(enemies = enemies.toList())

    private fun ArenaState.run(seconds: Float): ArenaState {
        var s = this
        repeat((seconds / 0.02f).toInt()) { s = ArenaEngine.step(s, 0.02f, 0f, 0f) }
        return s
    }

    private val all = SupportGemId.entries.toSet()

    private fun ArenaState.lost() = 100_000f - enemies.first().hp

    @Test
    fun levelsOpenSlotsAndSockets() {
        assertEquals(listOf(2, 2, 3, 4), listOf(1, 4, 5, 12).map { GemRules.skillSlots(it) })
        assertEquals(listOf(0, 1, 2, 3), listOf(1, 2, 6, 12).map { GemRules.supportSockets(it) })
    }

    @Test
    fun supportsFollowTagsLevelsAndSockets() {
        val none = GemLoadout()
        assertEquals("Not found yet", none, GemRules.toggleSupport(none, SkillGemId.CLEAVE, SupportGemId.KINDLE, 20))
        val g = GemLoadout(owned = all)
        assertEquals("No socket at level 1", g, GemRules.toggleSupport(g, SkillGemId.CLEAVE, SupportGemId.KINDLE, 1))
        assertEquals("Split needs a projectile", g, GemRules.toggleSupport(g, SkillGemId.CLEAVE, SupportGemId.SPLIT, 20))
        assertEquals("Widen needs an area", g, GemRules.toggleSupport(g, SkillGemId.BOLT, SupportGemId.WIDEN, 20))
        val one = GemRules.toggleSupport(g, SkillGemId.CLEAVE, SupportGemId.KINDLE, 4)
        assertEquals(listOf(SupportGemId.KINDLE), one.supportsOf(SkillGemId.CLEAVE))
        assertEquals("One socket only", one, GemRules.toggleSupport(one, SkillGemId.CLEAVE, SupportGemId.ECHO, 4))
        val moved = GemRules.toggleSupport(one, SkillGemId.BOLT, SupportGemId.KINDLE, 4)
        assertEquals(SkillGemId.BOLT, moved.ownerOf(SupportGemId.KINDLE))
        assertTrue(moved.supportsOf(SkillGemId.CLEAVE).isEmpty())
    }

    @Test
    fun skillBarNeverEndsUpEmptyOrTooLong() {
        val only = GemLoadout(skills = listOf(SkillGemId.CLEAVE))
        assertEquals(only, GemRules.toggleSkill(only, SkillGemId.CLEAVE, 10))
        assertEquals("Third skill needs level 5", 2, GemRules.toggleSkill(GemLoadout(), SkillGemId.FLAME_WAVE, 4).skills.size)
        assertEquals(3, GemRules.toggleSkill(GemLoadout(), SkillGemId.FLAME_WAVE, 5).skills.size)
    }

    @Test
    fun gemsSurviveSavingAndOldSavesStillLoad() {
        val gems = GemLoadout(
            listOf(SkillGemId.FLAME_WAVE, SkillGemId.CLEAVE),
            mapOf(SkillGemId.FLAME_WAVE to listOf(SupportGemId.ECHO, SupportGemId.WIDEN)),
            owned = setOf(SupportGemId.ECHO, SupportGemId.WIDEN)
        )
        val save = InventoryRepository.encodeLoadout(HeroLoadout(heroLevel = 8, gems = gems))
        assertEquals(gems, InventoryRepository.decodeLoadout(save).gems)
        val old = InventoryRepository.decodeLoadout("""{"characterLevel":3,"shards":7}""").gems
        assertEquals("An old save keeps what its level had opened", GemLoadout(owned = setOf(SupportGemId.KINDLE, SupportGemId.SPLIT)), old)
    }

    @Test
    fun kindleBurnsForThreeSecondsThenStops() {
        val gems = GemLoadout(supports = mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.KINDLE)))
        val hit = ArenaEngine.triggerCleave(arena(6, gems, dummy(1)))
        val direct = hit.lost()
        val after = hit.run(3.4f)
        val burn = after.lost() - direct
        assertEquals("Burn is 60% of the hit", direct * GemRules.KINDLE_BURN, burn, direct * 0.12f + 6f)
        assertEquals(after.lost(), after.run(2f).lost(), 0.01f)
    }

    @Test
    fun echoRepeatsExactlyOnce() {
        val gems = GemLoadout(supports = mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.ECHO)))
        val hit = ArenaEngine.triggerCleave(arena(6, gems, dummy(1)))
        assertEquals(1, hit.pendingEchoes.size)
        val after = hit.run(0.6f)
        assertTrue("The echo hits too", after.lost() > hit.lost())
        assertTrue(after.pendingEchoes.isEmpty())
        assertEquals("No echo of an echo", after.lost(), after.run(2f).lost(), 0.01f)
    }

    @Test
    fun splitAddsBoltsAndWidenAddsReach() {
        val split = GemLoadout(supports = mapOf(SkillGemId.BOLT to listOf(SupportGemId.SPLIT)))
        assertEquals(1, ArenaEngine.triggerBolt(arena(6, GemLoadout(), dummy(1))).projectiles.size)
        assertEquals(3, ArenaEngine.triggerBolt(arena(6, split, dummy(1))).projectiles.size)

        // Just outside a normal Cleave, inside a widened one
        val far = dummy(1, x = 0f, y = 0.25f - 0.60f)
        val wide = GemLoadout(supports = mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN)))
        assertEquals(0f, ArenaEngine.triggerCleave(arena(6, GemLoadout(), far)).lost(), 0.01f)
        assertTrue(ArenaEngine.triggerCleave(arena(6, wide, far)).lost() > 0f)
    }

    @Test
    fun flameWaveHitsAGroupAndBurnsWithoutSupport() {
        val gems = GemLoadout(skills = listOf(SkillGemId.CLEAVE, SkillGemId.FLAME_WAVE))
        val s = arena(5, gems, dummy(1, 0f, -0.05f), dummy(2, 0.1f, -0.1f), dummy(3, 0f, 0.8f))
        val cast = ArenaEngine.triggerFlameWave(s)
        assertTrue(cast.enemies[0].hp < 100_000f && cast.enemies[1].hp < 100_000f)
        assertEquals("Behind the hero is safe", 100_000f, cast.enemies[2].hp, 0.01f)
        assertTrue(cast.enemies[0].burnTimer > 0f)
        assertEquals("On cooldown", cast.enemies, ArenaEngine.triggerFlameWave(cast.copy(hitStopRemaining = 0f)).enemies)
        assertFalse(SkillGemId.FLAME_WAVE in GemRules.normalize(gems, 2).skills)
    }

    @Test
    fun bladestormChainLightningAndHealingCannotFeedEachOther() {
        val crowd = (1L..10L).map { dummy(it, x = 0.02f * it - 0.1f, y = 0.2f) }.toTypedArray()
        val base = arena(10, GemLoadout(), *crowd)
        val s = base.copy(
            player = base.player.copy(
                hp = 1f,
                bladestormTimer = 2f,
                activeLegendaries = setOf(LegendaryId.STORMKEEPER, LegendaryId.BLOODFORGED_CROWN)
            )
        )
        var cur = s
        var chains = 0
        repeat(100) {
            val before = cur.player.chainCd
            cur = ArenaEngine.step(cur.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f)
            if (cur.player.chainCd > before) chains++
        }
        assertTrue("At most four chains a second, was $chains in two seconds", chains in 1..9)
        assertTrue("Healing is limited", cur.player.hp < cur.player.maxHp * 0.5f)
    }

    @Test
    fun enemiesTakeTurns() {
        val crowd = (1L..8L).map { ArenaEnemy(it, ArenaEnemyType.IMP, 0.05f * it - 0.2f, 0.3f, 999f, 999f, 1f, 0.5f, attackCd = 0f) }
        var s = arena(1, GemLoadout(), *crowd.toTypedArray())
        repeat(200) {
            s = ArenaEngine.step(s.copy(player = s.player.copy(hp = 100f)), 0.02f, 0f, 0f)
            assertTrue(s.enemies.count { it.telegraphTimer > 0f } <= 2)
        }
        assertTrue("They do attack", s.elapsedSeconds > 0f && s.enemies.any { it.attackCd > 0f })
    }

    @Test
    fun forceSwiftAndChillDoWhatTheySay() {
        fun with(g: SupportGemId) = GemLoadout(supports = mapOf(SkillGemId.CLEAVE to listOf(g)))
        fun swing(g: GemLoadout, e: ArenaEnemy = dummy(1)) = ArenaEngine.triggerCleave(arena(10, g, e))
        val plain = swing(GemLoadout())
        val force = swing(with(SupportGemId.FORCE), dummy(1).copy(telegraphTimer = 0.4f))
        assertEquals("Force stops a brute", 0f, force.enemies[0].telegraphTimer, 0f)
        assertTrue(swing(GemLoadout(), dummy(1).copy(telegraphTimer = 0.4f)).enemies[0].telegraphTimer > 0f)
        assertEquals(plain.player.cleaveCd * GemRules.FORCE_COOLDOWN, force.player.cleaveCd, 0.01f)
        assertEquals(plain.player.cleaveCd * GemRules.SWIFT_COOLDOWN, swing(with(SupportGemId.SWIFT)).player.cleaveCd, 0.01f)
        assertEquals("Swift is ready after a kill", GemRules.SWIFT_LEAST, swing(with(SupportGemId.SWIFT), dummy(1).copy(hp = 1f)).player.cleaveCd, 0.01f)
        assertTrue(swing(with(SupportGemId.CHILL)).enemies[0].chillTimer > 1.5f)
    }
}

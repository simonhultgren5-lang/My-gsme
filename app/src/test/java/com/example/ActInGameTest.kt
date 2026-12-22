package com.example

import com.example.data.models.ActOneProgress
import com.example.data.models.ActOneQuest
import com.example.data.models.ActOneZone
import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.data.models.VillageService
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ActInGameTest {

    /** Plays a zone by removing every enemy as soon as it appears. */
    private fun clear(start: ArenaState, seen: MutableMap<ArenaEnemyType, Int> = mutableMapOf()): ArenaState {
        var s = start
        val ids = mutableSetOf<Long>()
        repeat(20_000) {
            if (s.phase == ArenaPhase.LEVEL_UP) s = ArenaEngine.chooseBoon(s, s.boonChoices.first())
            if (s.phase != ArenaPhase.PLAYING) return s
            s.enemies.filter { ids.add(it.id) }.forEach { seen[it.type] = (seen[it.type] ?: 0) + 1 }
            s = ArenaEngine.step(s.copy(enemies = s.enemies.map { it.copy(hp = 0f) }, hitStopRemaining = 0f), 0.04f, 0f, 0f)
        }
        return s
    }

    private fun fresh() = ArenaState.initial(1, 0f, HeroLoadout())

    @Test
    fun aZoneSpawnsItsOwnPacksAndGivesItsChestOnce() {
        val seen = mutableMapOf<ArenaEnemyType, Int>()
        val won = clear(ArenaEngine.startZone(fresh(), ActOneZone.ASHFORD_FIELDS), seen)
        assertEquals(ArenaPhase.VICTORY, won.phase)
        assertEquals(mapOf(ArenaEnemyType.IMP to ActOneZone.ASHFORD_FIELDS.totalEnemies), seen)
        assertTrue(ActOneZone.ASHFORD_FIELDS in won.act.clearedZones)
        assertNotNull(won.actReward)
        assertNull(clear(ArenaEngine.startZone(won, ActOneZone.ASHFORD_FIELDS)).actReward)
    }

    @Test
    fun lockedZonesStayShutAndQuestsOpenTheVillage() {
        var s = fresh()
        assertNull(ArenaEngine.startZone(s, ActOneZone.OLD_MINE).actRun)
        s = ArenaEngine.acceptQuest(s, ActOneQuest.IMPS_IN_THE_FIELDS)
        s = clear(ArenaEngine.startZone(s, ActOneZone.ASHFORD_FIELDS))
        val shards = s.shards
        s = ArenaEngine.handInQuest(s, ActOneQuest.IMPS_IN_THE_FIELDS)
        assertTrue(VillageService.MERCHANT in s.act.services)
        assertTrue(s.shards > shards)
        assertEquals("Only once", s, ArenaEngine.handInQuest(s, ActOneQuest.IMPS_IN_THE_FIELDS))
        assertNotNull(ArenaEngine.startZone(s, ActOneZone.OLD_MINE).actRun)
    }

    @Test
    fun theWholeActCanBePlayedToTheEnd() {
        var s = fresh()
        ActOneZone.entries.forEach { zone ->
            s = clear(ArenaEngine.startZone(s, zone))
            assertEquals(zone.name, ArenaPhase.VICTORY, s.phase)
        }
        assertTrue(s.act.isComplete)
    }

    @Test
    fun experienceAndActProgressAreSaved() {
        val s = clear(ArenaEngine.startZone(fresh(), ActOneZone.ASHFORD_FIELDS))
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout()))
        assertEquals(s.act, back.act)
        assertEquals(s.player.xp, ArenaState.initial(back.heroLevel, 0f, back).player.xp, 1f)
        assertEquals(ActOneProgress.forOldSave(), InventoryRepository.decodeLoadout("""{"characterLevel":9}""").act)
    }

    @Test
    fun impBlowMissesWhenYouStepAwayInTime() {
        val base = fresh().copy(spawnQueue = 0)
        val imp = ArenaEnemy(1, ArenaEnemyType.IMP, base.player.x + 0.1f, base.player.y, 999f, 999f, 10f, 0f, attackCd = 0f)
        var s = ArenaEngine.step(base.copy(enemies = listOf(imp)), 0.02f, 0f, 0f)
        assertTrue("A warning comes first", s.enemies[0].telegraphTimer > 0f)
        assertEquals(base.player.hp, s.player.hp, 0.01f)
        var stay = s
        repeat(25) { stay = ArenaEngine.step(stay, 0.02f, 0f, 0f) }
        assertTrue("Standing still hurts", stay.player.hp < base.player.hp)
        repeat(18) { s = ArenaEngine.step(s, 0.02f, -1f, 0f) }
        assertEquals("Walking away is safe", base.player.hp, s.player.hp, 0.01f)
    }
}

package com.example

import com.example.data.models.ActOneProgress
import com.example.data.models.ActOneQuest
import com.example.data.models.ActOneRules
import com.example.data.models.ActOneRun
import com.example.data.models.ActOneStep
import com.example.data.models.ActOneZone
import com.example.data.models.ArenaEnemyType
import com.example.data.models.EquipmentSlot
import com.example.data.models.RarityTier
import com.example.data.models.VillageService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ActOneTest {

    /** Kills every enemy of the zone in spawn order. */
    private fun play(start: ActOneRun): ActOneRun {
        var run = start
        while (!run.isCleared) run.wave!!.spawnOrder().forEach { run = ActOneRules.recordKill(run, it) }
        return run
    }

    private fun clear(progress: ActOneProgress, zone: ActOneZone): ActOneProgress =
        ActOneRules.recordZoneClear(progress, play(ActOneRules.startZone(progress, zone)!!)).progress

    /** Same curve as ArenaState: 75 XP for level 2, then 32% more per level. */
    private fun levelAt(xp: Float): Int {
        var level = 1
        var left = xp
        while (left >= 75f * 1.32f.pow(level - 1)) left -= 75f * 1.32f.pow(level++ - 1)
        return level
    }

    @Test
    fun followingTheHintsLeadsFromANewGameToTheWarden() {
        var progress = ActOneProgress()
        val steps = mutableListOf<ActOneStep>()
        while (true) {
            val step = ActOneRules.nextStep(progress)
            if (step == ActOneStep.ActComplete) break
            assertTrue("The act must not loop", steps.size < 50)
            steps.add(step)
            progress = when (step) {
                is ActOneStep.Accept -> ActOneRules.acceptQuest(progress, step.quest)
                is ActOneStep.Play -> clear(progress, step.zone)
                is ActOneStep.HandIn -> ActOneRules.handInQuest(progress, step.quest).progress
                ActOneStep.ActComplete -> progress
            }
        }
        val expected = ActOneQuest.entries.flatMap {
            listOf(ActOneStep.Accept(it), ActOneStep.Play(it.zone), ActOneStep.HandIn(it))
        }
        assertEquals(expected, steps)
        assertTrue(progress.isComplete)
        assertEquals(ActOneQuest.entries.toSet(), progress.doneQuests)
        assertEquals(VillageService.entries.toSet(), progress.services)
    }

    @Test
    fun zonesCannotBeSkipped() {
        val fresh = ActOneProgress()
        assertEquals(listOf(ActOneZone.ASHFORD_FIELDS), ActOneRules.openZones(fresh))
        assertNull(ActOneRules.startZone(fresh, ActOneZone.OLD_MINE))
        assertNull(ActOneRules.startZone(fresh, ActOneZone.FORGE_DEPTHS))

        // Even a finished run of a locked zone gives nothing.
        val forged = ActOneRules.recordZoneClear(fresh, play(ActOneRun(ActOneZone.FORGE_DEPTHS)))
        assertEquals(fresh, forged.progress)
        assertNull(forged.reward)

        // A run that is not finished does not count.
        val early = ActOneRules.recordZoneClear(fresh, ActOneRun(ActOneZone.ASHFORD_FIELDS))
        assertEquals(fresh, early.progress)
        assertNull(early.reward)

        val afterFields = clear(fresh, ActOneZone.ASHFORD_FIELDS)
        assertEquals(listOf(ActOneZone.ASHFORD_FIELDS, ActOneZone.OLD_MINE), ActOneRules.openZones(afterFields))
    }

    @Test
    fun killsMoveThroughTheWavesAndExtraKillsAreIgnored() {
        val start = ActOneRules.startZone(ActOneProgress(), ActOneZone.ASHFORD_FIELDS)!!
        assertEquals(start, ActOneRules.recordKill(start, ArenaEnemyType.BRUTE))
        var run = start
        repeat(start.wave!!.total - 1) { run = ActOneRules.recordKill(run, ArenaEnemyType.IMP) }
        assertEquals(0, run.waveIndex)
        run = ActOneRules.recordKill(run, ArenaEnemyType.IMP)
        assertEquals(1, run.waveIndex)
        assertTrue(run.killed.isEmpty())

        val done = play(start)
        assertTrue(done.isCleared)
        assertEquals(done, ActOneRules.recordKill(done, ArenaEnemyType.IMP))
    }

    @Test
    fun rewardsAreGivenOnceOnly() {
        val zone = ActOneZone.ASHFORD_FIELDS
        val quest = ActOneQuest.IMPS_IN_THE_FIELDS
        var progress = ActOneRules.acceptQuest(ActOneProgress(), quest)
        assertNull("Not done yet", ActOneRules.handInQuest(progress, quest).reward)

        val first = ActOneRules.recordZoneClear(progress, play(ActOneRun(zone)))
        assertEquals(zone.firstClearReward, first.reward)
        progress = first.progress
        assertNotNull("Cleared zones can be replayed", ActOneRules.startZone(progress, zone))
        val second = ActOneRules.recordZoneClear(progress, play(ActOneRun(zone)))
        assertNull(second.reward)
        assertEquals(progress, second.progress)

        val handIn = ActOneRules.handInQuest(progress, quest)
        assertEquals(quest.reward, handIn.reward)
        val again = ActOneRules.handInQuest(handIn.progress, quest)
        assertNull(again.reward)
        assertEquals(handIn.progress, again.progress)
        assertEquals(handIn.progress, ActOneRules.acceptQuest(handIn.progress, quest))
    }

    @Test
    fun questsFollowTheZonesAndCanBeTakenAfterTheClear() {
        val fresh = ActOneProgress()
        assertEquals(listOf(ActOneQuest.IMPS_IN_THE_FIELDS), ActOneRules.availableQuests(fresh))
        assertEquals(fresh, ActOneRules.acceptQuest(fresh, ActOneQuest.THE_FORGE_WARDEN))

        val cleared = clear(fresh, ActOneZone.ASHFORD_FIELDS)
        assertNull("Must be accepted first", ActOneRules.handInQuest(cleared, ActOneQuest.IMPS_IN_THE_FIELDS).reward)
        val accepted = ActOneRules.acceptQuest(cleared, ActOneQuest.IMPS_IN_THE_FIELDS)
        assertNotNull(ActOneRules.handInQuest(accepted, ActOneQuest.IMPS_IN_THE_FIELDS).reward)
    }

    @Test
    fun rescuingTheBlacksmithOpensTheForge() {
        var progress = clear(ActOneProgress(), ActOneZone.ASHFORD_FIELDS)
        progress = ActOneRules.acceptQuest(progress, ActOneQuest.THE_MISSING_SMITH)
        progress = clear(progress, ActOneZone.OLD_MINE)
        assertFalse(VillageService.FORGE in progress.services)
        progress = ActOneRules.handInQuest(progress, ActOneQuest.THE_MISSING_SMITH).progress
        assertTrue(VillageService.FORGE in progress.services)
    }

    @Test
    fun missingOrBrokenSaveDataIsSafe() {
        assertEquals(ActOneProgress(), ActOneProgress.fromSaved(emptyList(), emptyList(), emptyList(), emptyList()))

        // Players from before the act start at the beginning but do not lose crafting.
        val old = ActOneProgress.forOldSave()
        assertEquals(listOf(ActOneZone.ASHFORD_FIELDS), ActOneRules.openZones(old))
        assertTrue(VillageService.FORGE in old.services)

        // A hole in the zones, an unknown name and a quest that cannot be done yet.
        val broken = ActOneProgress.fromSaved(
            clearedZones = listOf("ASHFORD_FIELDS", "FORGE_DEPTHS", "MOON"),
            acceptedQuests = listOf("THE_MISSING_SMITH", "THE_FORGE_WARDEN", "?"),
            doneQuests = listOf("IMPS_IN_THE_FIELDS", "ASHES_OF_HOME"),
            services = listOf("CASINO")
        )
        assertEquals(setOf(ActOneZone.ASHFORD_FIELDS), broken.clearedZones)
        assertEquals(setOf(ActOneQuest.THE_MISSING_SMITH), broken.acceptedQuests)
        assertEquals(setOf(ActOneQuest.IMPS_IN_THE_FIELDS), broken.doneQuests)
        assertEquals("A done quest brings its unlock back", setOf(VillageService.MERCHANT), broken.services)
    }

    @Test
    fun savedNamesGiveTheSameProgressBack() {
        var progress = ActOneRules.acceptQuest(ActOneProgress(), ActOneQuest.IMPS_IN_THE_FIELDS)
        progress = clear(progress, ActOneZone.ASHFORD_FIELDS)
        progress = ActOneRules.handInQuest(progress, ActOneQuest.IMPS_IN_THE_FIELDS).progress
        progress = ActOneRules.acceptQuest(progress, ActOneQuest.THE_MISSING_SMITH)
        val loaded = ActOneProgress.fromSaved(
            progress.clearedZones.map { it.name },
            progress.acceptedQuests.map { it.name },
            progress.doneQuests.map { it.name },
            progress.services.map { it.name }
        )
        assertEquals(progress, loaded)
    }

    @Test
    fun onlyTheLastWaveOfTheActHasTheWarden() {
        val allWaves = ActOneZone.entries.flatMap { it.waves }
        assertEquals(1, allWaves.count { ArenaEnemyType.BOSS in it.enemies })
        assertEquals(1, allWaves.last().enemies[ArenaEnemyType.BOSS])
        assertEquals(ArenaEnemyType.BOSS, allWaves.last().spawnOrder().last())
        allWaves.forEach { assertEquals(it.enemies, it.spawnOrder().groupingBy { t -> t }.eachCount()) }

        assertTrue("Early packs are small", ActOneZone.ASHFORD_FIELDS.waves.take(4).all { it.total <= 4 })
        assertTrue(ActOneZone.ASHFORD_FIELDS.waves.all { it.enemies.keys == setOf(ArenaEnemyType.IMP) })
        assertEquals((1..10).toList(), ActOneZone.entries.flatMap { it.levels })
    }

    @Test
    fun dyingAtTheWardenDoesNotRestartTheWholeZone() {
        val zone = ActOneZone.FORGE_DEPTHS
        val lastWave = zone.waves.lastIndex
        val hurt = ActOneRules.recordKill(ActOneRun(zone, lastWave), ArenaEnemyType.IMP)
        assertEquals(ActOneRun(zone, lastWave), ActOneRules.retry(hurt))
        assertEquals(ActOneRun(zone), ActOneRules.retry(ActOneRun(zone, 3)))
    }

    @Test
    fun oneTimeThroughGivesTheRightLevelForEveryZone() {
        var xp = 0f
        ActOneQuest.entries.forEach { quest ->
            assertEquals("Level when entering ${quest.zone}", quest.zone.levels.first, levelAt(xp))
            xp += quest.zone.waves.flatMap { it.spawnOrder() }
                .sumOf { it.xpReward.toDouble() }.toFloat() * ActOneRules.KILL_XP_MULT
            xp += quest.zone.firstClearReward.xp + quest.reward.xp
        }
        assertEquals(10, levelAt(xp))
    }

    @Test
    fun zoneEnemiesStayInsideTheZoneLevels() {
        assertEquals(1, ActOneZone.ASHFORD_FIELDS.enemyLevel(1))
        assertEquals(3, ActOneZone.ASHFORD_FIELDS.enemyLevel(40))
        assertEquals(9, ActOneZone.FORGE_DEPTHS.enemyLevel(5))
    }

    @Test
    fun itemRewardsAreMagicAndFillDifferentSlots() {
        val items = ActOneZone.entries.mapNotNull { it.firstClearReward.item } +
            ActOneQuest.entries.mapNotNull { it.reward.item }
        assertEquals(items.size, items.map { it.slot }.toSet().size)
        assertTrue(items.any { it.slot == EquipmentSlot.WEAPON })
        items.forEach {
            val rolled = it.roll(heroLevel = 5)
            assertEquals(it.slot, rolled.slotType)
            assertEquals(RarityTier.MAGIC, rolled.rarity)
            assertNull("Legendaries begin in Act 2", rolled.legendaryId)
        }
    }
}

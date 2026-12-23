package com.example

import com.example.data.models.ArenaDungeon
import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaState
import com.example.data.models.EquipmentSlot
import com.example.data.models.GemLoadout
import com.example.data.models.GemRules
import com.example.data.models.LegendaryId
import com.example.data.models.LootBalanceConfig
import com.example.data.models.RarityTier
import com.example.data.models.SkillGemId
import com.example.data.models.SupportGemId
import com.example.data.repository.GrindSimulatorEngine
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Simulated fights with wide limits: they catch explosions, dead ends and lost items, not small balance changes.
 * The full simulator is tools/sim/ArenaSim.kt. Ignored tests describe known bugs; remove @Ignore with the fix.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CombatBalanceTest {

    private val dt = 1f / 30f
    private val endless = 1_000_000f

    private fun crowd(n: Int, type: ArenaEnemyType = ArenaEnemyType.BRUTE, hp: Float = endless) = (0 until n).map {
        val a = it * 2.4f
        val r = 0.12f + it * 0.012f
        ArenaEnemy(1000L + it, type, cos(a) * r, sin(a) * r, hp, hp, damage = 0f, speed = type.speed)
    }

    private fun arena(hero: HeroLoadout, gems: GemLoadout, enemies: List<ArenaEnemy>): ArenaState {
        val s = ArenaState.initial(hero.heroLevel, 0f, hero)
        return s.copy(player = s.player.copy(x = 0f, y = 0f), gems = gems, enemies = enemies, spawnQueue = 0)
    }

    private fun castAll(state: ArenaState): ArenaState =
        state.gems.skills.fold(state) { s, skill -> ArenaEngine.castSkill(s, skill) }

    /** Damage per second against enemies whose health is refilled after every step. */
    private fun dps(start: ArenaState, seconds: Int = 20): Float {
        var s = start
        var total = 0.0
        repeat(seconds * 30) {
            s = ArenaEngine.step(castAll(s), dt, 0f, 0f)
            total += s.enemies.sumOf { (endless - it.hp).toDouble() }
            s = s.copy(enemies = s.enemies.map { it.copy(hp = endless) })
        }
        return (total / seconds).toFloat()
    }

    /**
     * A hero wearing the best of three drops from every level on the way, with all gem slots in use.
     * Both matter: with the starting gems alone this simple player loses most runs at level 6.
     */
    private fun geared(level: Int): HeroLoadout {
        var s = ArenaState.initial(1, 0f)
        for (l in 1 until level) {
            s = s.copy(backpack = List(3) { GrindSimulatorEngine.rollLoot(140f, 22, true, l) })
            s = ArenaEngine.equipBestGear(s).copy(backpack = emptyList())
        }
        var gems = GemRules.toggleSkill(GemLoadout(), SkillGemId.FLAME_WAVE, level)
        listOf(
            SkillGemId.BOLT to SupportGemId.SPLIT, SkillGemId.BOLT to SupportGemId.ECHO, SkillGemId.CLEAVE to SupportGemId.KINDLE
        ).forEach { (skill, support) -> gems = GemRules.toggleSupport(gems, skill, support, level) }
        return s.toLoadout().copy(heroLevel = level, gems = gems)
    }

    private fun playRun(level: Int): ArenaState {
        var s = ArenaState.initial(level, 25f, geared(level))
        var t = 0f
        while (t < 240f && (s.phase == ArenaPhase.PLAYING || s.phase == ArenaPhase.LEVEL_UP)) {
            if (s.phase == ArenaPhase.LEVEL_UP) s = ArenaEngine.chooseBoon(s, s.boonChoices.random())
            val p = s.player
            val near = s.enemies.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            var mx = 0f
            var my = 0f
            if (near != null) {
                val d = hypot(near.x - p.x, near.y - p.y).coerceAtLeast(0.01f)
                val slam = near.telegraphTimer in 0.001f..0.8f && d < near.telegraphRadius + 0.05f
                val dir = if (slam) -1f else if (d > p.cleaveRange * 0.75f) 1f else 0f
                mx = (near.x - p.x) / d * dir
                my = (near.y - p.y) / d * dir
                if (slam) s = ArenaEngine.triggerDash(s, mx, my)
                if (d < 0.8f) s = castAll(s)
            }
            s = ArenaEngine.step(s, dt, mx, my)
            t += dt
        }
        return s
    }

    @Test
    fun basicEnemiesTakeAFewHitsAtTheStart() {
        val hits = (1..200).map {
            val hero = InventoryRepository.defaultStarterLoadout()
            val hp = ArenaEnemyType.IMP.baseHp * LootBalanceConfig.enemyHpScale(1)
            var s = arena(hero, GemLoadout(), crowd(1, ArenaEnemyType.IMP, hp))
            var n = 0
            while (s.enemies[0].hp > 0f && n < 100) {
                s = ArenaEngine.triggerCleave(s.copy(player = s.player.copy(cleaveCd = 0f)))
                n++
            }
            n
        }.average()
        assertTrue("About three hits per Imp, was $hits", hits in 2.2..4.8)
    }

    @Test
    fun carefulPlayersCanWinEarlyRunsAndEveryRunEnds() {
        for (level in listOf(1, 6)) {
            val runs = List(20) { playRun(level) }
            assertTrue("A run never ended", runs.all { it.phase == ArenaPhase.VICTORY || it.phase == ArenaPhase.DEFEAT })
            val won = runs.count { it.phase == ArenaPhase.VICTORY }
            assertTrue("Only $won of 20 runs won at level $level", won >= 8)
            assertTrue("Winning gives loot", runs.filter { it.phase == ArenaPhase.VICTORY }.all { it.collectedLoot.size >= 2 })
        }
    }

    @Test
    fun noSkillOrSupportRunsAway() {
        val hero = HeroLoadout(heroLevel = 12)
        for (targets in listOf(1, 10)) {
            val base = dps(arena(hero, GemLoadout(listOf(SkillGemId.CLEAVE)), crowd(targets)))
            for (skill in SkillGemId.entries) {
                val plain = dps(arena(hero, GemLoadout(listOf(skill)), crowd(targets)))
                assertTrue("$skill does almost nothing: ${plain / base}", plain > base * 0.08f)
                for (support in SupportGemId.entries.filter { GemRules.fits(skill, it) }) {
                    val with = dps(arena(hero, GemLoadout(listOf(skill), mapOf(skill to listOf(support))), crowd(targets)))
                    assertTrue("$support on $skill against $targets: x${with / plain}", with / plain in 0.6f..3.2f)
                }
                val all = SupportGemId.entries.filter { GemRules.fits(skill, it) }
                val full = dps(arena(hero, GemLoadout(listOf(skill), mapOf(skill to all)), crowd(targets)))
                assertTrue("$skill with everything against $targets: x${full / base} Cleave", full / base < 4f)
            }
        }
    }

    @Test
    fun allLegendariesAndSupportsAgainstFortyEnemiesStayWithinLimits() {
        val gems = GemLoadout(
            SkillGemId.entries,
            mapOf(
                SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN, SupportGemId.ECHO, SupportGemId.KINDLE),
                SkillGemId.BOLT to listOf(SupportGemId.SPLIT)
            )
        )
        for (weapon in listOf(LegendaryId.MAGMA_REAVER, LegendaryId.VOIDCALLER)) {
            val worn = listOf(weapon, LegendaryId.FROSTBOUND_HEART, LegendaryId.STORMKEEPER, LegendaryId.BLOODFORGED_CROWN)
                .map { GrindSimulatorEngine.rollLegendary(it, 40) }
            var s = arena(HeroLoadout(heroLevel = 40, equipped = worn.associateBy { it.slotType }), gems, crowd(40))
            s = ArenaEngine.recalculateStats(
                s.copy(player = s.player.copy(bonusHaste = 300, bonusCritChance = 0.4f, boltCount = 5, cleaveRange = 1.2f))
            )
            val most = intArrayOf(0, 0)
            var healed = 0f
            val seconds = 30
            repeat(seconds * 30) { i ->
                s = s.copy(
                    enemies = s.enemies.map { it.copy(hp = endless) },
                    player = s.player.copy(hp = s.player.maxHp * 0.3f)
                )
                s = ArenaEngine.step(castAll(s), dt, 0f, 0f)
                healed += s.player.hp / s.player.maxHp - 0.3f
                assertTrue("Broken numbers", s.enemies.all { it.hp.isFinite() && it.x.isFinite() && it.y.isFinite() } && s.player.hp.isFinite())
                val half = if (i < seconds * 15) 0 else 1
                most[half] = maxOf(most[half], s.floatingTexts.size + s.particles.size + s.projectiles.size + s.slashArcs.size + s.lightningArcs.size + s.pendingEchoes.size)
                val hit = s.enemies.maxOf { endless - it.hp }
                assertTrue("One step took $hit from one enemy", hit < 100_000f)
            }
            assertEquals("Haste stays at its cap", LootBalanceConfig.MAX_ATTACK_SPEED_MULT, s.player.attackSpeedMult, 0.01f)
            assertTrue("$weapon: ${most.toList()} objects alive at once", most.max() < 5000)
            assertTrue("$weapon: objects keep growing ${most.toList()}", most[1] < most[0] * 1.8f)
            assertTrue("$weapon: heals ${healed / seconds} of full health a second without kills", healed / seconds < 0.25f)

            // Everything goes away when the fight is over
            s = s.copy(enemies = listOf(crowd(1)[0].copy(x = 0.9f, y = 0.9f, speed = 0f)))
            repeat(120) { s = ArenaEngine.step(s, dt, 0f, 0f) }
            assertEquals(0, s.floatingTexts.size + s.projectiles.size + s.pendingEchoes.size + s.lightningArcs.size + s.voidRifts.size)
        }
    }

    @Test
    fun earlyLootIsPlainAndDropsAreNeitherMissingNorFlooding() {
        repeat(3000) {
            val item = GrindSimulatorEngine.rollLoot(140f, 22, true, 1 + it % 10)
            assertTrue("${item.rarity} at level ${1 + it % 10}", item.rarity <= RarityTier.MAGIC && item.legendaryId == null)
        }
        val drops = List(20) { playRun(5) }.filter { it.phase == ArenaPhase.VICTORY }.map { it.collectedLoot.size }
        assertTrue("Average drops ${drops.average()}", drops.isEmpty() || drops.average() in 2.0..8.0)
    }

    @Test
    fun randomHeroesSurviveSaving() {
        repeat(150) {
            val level = Random.nextInt(1, 101)
            var gems = GemLoadout()
            repeat(25) {
                gems = if (Random.nextBoolean()) GemRules.toggleSkill(gems, SkillGemId.entries.random(), level)
                else GemRules.toggleSupport(gems, SkillGemId.entries.random(), SupportGemId.entries.random(), level)
            }
            fun item(slot: EquipmentSlot) = GrindSimulatorEngine.rollSpecific(RarityTier.entries.random(), slot, level)
            val hero = HeroLoadout(
                backpack = List(Random.nextInt(0, LootBalanceConfig.INVENTORY_CAPACITY + 1)) { item(EquipmentSlot.entries.random()) },
                equipped = EquipmentSlot.entries.filter { Random.nextBoolean() }.map { item(it) }.associateBy { it.slotType },
                heroLevel = level, shards = Random.nextInt(0, 10_000), mightLevel = Random.nextInt(0, 6),
                arcanaLevel = Random.nextInt(0, 6), fortuneLevel = Random.nextInt(0, 6), bestScore = Random.nextInt(0, 100_000),
                gems = gems.copy(supports = gems.supports.filterValues { it.isNotEmpty() })
            )
            assertEquals(hero, InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(hero)))
        }
    }

    @Test
    fun oldAndOddSavesKeepWhatTheyCan() {
        val old = InventoryRepository.decodeLoadout("""{"shards":7,"backpack":[{"id":"a","name":"Old Axe","slot":"Weapon","rarity":"RARE"}]}""")
        assertEquals(1, old.heroLevel)
        assertEquals("Old Axe", old.backpack.single().name)
        assertEquals(EquipmentSlot.WEAPON, old.backpack.single().slotType)

        val odd = InventoryRepository.decodeLoadout(
            """{"characterLevel":20,"backpack":[null,3,{"id":"b","slotType":"HELM","rarity":"DIVINE","name":"Helm","stats":[]}],
              "equipped":[],"gems":{"skills":["METEOR","BOLT","BOLT"],"supports":{"BOLT":["ECHO","ECHO","WIDEN","NOVA"]}}}"""
        )
        assertEquals("Broken entries go, the readable one stays", "Helm", odd.backpack.single().name)
        assertEquals(listOf(SkillGemId.BOLT), odd.gems.skills)
        assertEquals(listOf(SupportGemId.ECHO), odd.gems.supportsOf(SkillGemId.BOLT))
        assertEquals(GemLoadout(), InventoryRepository.decodeLoadout("""{"characterLevel":"x","backpack":{},"gems":[]}""").gems)
    }

    // --- Known bugs, 22 December 2026 ---

    @Ignore("Known bug: only the two starting enemies get the dungeon's extra health")
    @Test
    fun dungeonHealthCountsForEveryEnemy() {
        var s = ArenaState.initial(10, 0f, HeroLoadout(heroLevel = 10), ArenaDungeon.ABYSSAL_CRYPT)
        val first = s.enemies.map { it.id }
        repeat(300) { s = ArenaEngine.step(s.copy(player = s.player.copy(hp = s.player.maxHp)), dt, 0f, 0f) }
        val later = s.enemies.first { it.id !in first }
        assertEquals(later.type.baseHp * LootBalanceConfig.enemyHpScale(10) * ArenaDungeon.ABYSSAL_CRYPT.enemyHpMult, later.maxHp, 0.5f)
    }

    @Ignore("Known bug: Might raises the shown attack power, but Cleave does not use it")
    @Test
    fun mightMakesCleaveStronger() {
        fun cleave(might: Int) = dps(arena(HeroLoadout(heroLevel = 10, mightLevel = might), GemLoadout(listOf(SkillGemId.CLEAVE)), crowd(1)), 200)
        val gain = cleave(5) / cleave(0)
        assertTrue("Five levels of Might should give 20%, gave x$gain", abs(gain - 1.2f) < 0.08f)
    }

    @Ignore("Known bug: the forge has no level limit")
    @Test
    fun forgeCannotMakeEndgameGearEarly() {
        var s = ArenaState.initial(1, 0f).copy(shards = 10_000)
        val id = s.equipped.getValue(EquipmentSlot.WEAPON).id
        s = ArenaEngine.unequipSlot(s, EquipmentSlot.WEAPON)
        repeat(2) { s = ArenaEngine.upgradeItemRarity(s, id) }
        repeat(40) { s = ArenaEngine.temperItem(s, id) }
        val item = s.backpack.first { it.id == id }
        assertTrue("Item level ${item.itemLevel} for a level 1 hero", item.itemLevel <= 10)
        assertTrue("${item.rarity} for a level 1 hero", item.rarity <= RarityTier.MAGIC)
    }

    @Ignore("Known bug: an enemy at zero health still attacks in the step that removes it")
    @Test
    fun deadEnemiesDoNotHurt() {
        val dead = ArenaEnemy(1, ArenaEnemyType.IMP, 0.05f, 0f, hp = 0f, maxHp = 42f, damage = 8f, speed = 0.5f, attackCd = 0f)
        val far = crowd(1)[0].copy(id = 2, x = 0.9f, y = 0.9f)
        val s = ArenaEngine.step(arena(HeroLoadout(), GemLoadout(), listOf(dead, far)), dt, 0f, 0f)
        assertFalse(s.enemies.any { it.id == 1L })
        assertEquals(s.player.maxHp, s.player.hp, 0.01f)
    }
}

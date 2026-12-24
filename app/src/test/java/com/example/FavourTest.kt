package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

/** The favours the neighbours in Ashford ask for. */
class FavourTest {
    private fun asked(f: Favour, heat: Float, vararg foes: ArenaEnemy, row: Int = 0): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 9, act = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), favours = mapOf(f to FavourState.TAKEN))))
        return s.copy(actRun = ActOneRun(f.zone), enemies = foes.toList(), comboCount = row, comboTimer = if (row > 0) 3f else 0f,
            player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, weaponMinDamage = 900, weaponMaxDamage = 900))
    }
    private fun foe(id: Int, type: ArenaEnemyType, x: Float, hp: Float = 10f, shell: Boolean = false) = ArenaEnemy(id.toLong(), type, x, 0f, hp, hp, 0f, 0f, attackCd = 99f, shell = shell)
    private fun ArenaState.count(f: Favour) = favour.counts[f] ?: 0

    @Test fun eachNeighbourAsksOnceAndPaysWithAPoint() {
        val fresh = ActOneProgress()
        assertEquals("Only the fields are open at first", setOf(ActOneZone.ASHFORD_FIELDS), FavourRules.open(fresh).map { it.zone }.toSet())
        val taken = FavourRules.accept(fresh, Favour.TOBYS_BET)
        assertEquals(FavourState.TAKEN, taken.favours[Favour.TOBYS_BET])
        assertEquals("Not open yet", taken, FavourRules.accept(taken, Favour.GOOD_STONE))
        assertNull("Not done yet", FavourRules.handIn(taken, Favour.TOBYS_BET))
        val s = ArenaState.initial(HeroLoadout(heroLevel = 3, act = taken.copy(favours = mapOf(Favour.TOBYS_BET to FavourState.MET))))
        val paid = ArenaEngine.handInFavour(s, Favour.TOBYS_BET)
        assertEquals(1, FavourRules.points(paid.act))
        assertEquals(s.shards + 25, paid.shards)
        assertEquals("Only once", paid, ArenaEngine.handInFavour(paid, Favour.TOBYS_BET))
        assertEquals(5, PassiveTree.points(3, emptySet(), FavourRules.points(paid.act)))
        assertEquals("The tree still ends at 35", 35, PassiveTree.points(60, emptySet(), 6))
    }
    @Test fun favoursAreSaved() {
        val act = ActOneProgress(clearedZones = setOf(ActOneZone.ASHFORD_FIELDS), favours = mapOf(Favour.TOBYS_BET to FavourState.DONE, Favour.GOOD_STONE to FavourState.TAKEN))
        assertEquals(act.favours, InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(HeroLoadout(act = act))).act.favours)
    }
    @Test fun aRowIsCounted() {
        val f = Favour.TOBYS_BET
        assertEquals(39, ArenaEngine.step(asked(f, 0f, foe(1, ArenaEnemyType.IMP, 3f), row = 39), .02f, 0f, 0f).count(f))
        assertEquals(FavourState.MET, ArenaEngine.step(asked(f, 0f, foe(1, ArenaEnemyType.IMP, 3f), row = 40), .02f, 0f, 0f).act.favours[f])
    }
    @Test fun onlyAnOrangeReleaseBreaksGoodStone() {
        val f = Favour.GOOD_STONE
        val a = arrayOf(foe(1, ArenaEnemyType.BRUTE, .15f, 9e6f, true), foe(2, ArenaEnemyType.BRUTE, -.15f, 9e6f, true))
        assertEquals(2, ArenaEngine.triggerQuench(asked(f, 70f, *a)).count(f))
        assertEquals(0, ArenaEngine.triggerQuench(asked(f, 40f, *a)).count(f))
        assertEquals(0, ArenaEngine.triggerQuench(asked(f, 95f, *a)).count(f))
    }
    @Test fun oneSplashMustFellThemAllAtOnce() {
        val f = Favour.ONE_SPLASH
        val ten = (1..10).map { foe(it, ArenaEnemyType.IMP, .02f * it) }.toTypedArray()
        assertEquals(FavourState.MET, ArenaEngine.triggerQuench(asked(f, 95f, *ten)).act.favours[f])
        assertEquals(5, ArenaEngine.triggerQuench(asked(f, 95f, *ten.take(5).toTypedArray())).count(f))
    }
    @Test fun theMenderMustFallWhileOthersStand() {
        val f = Favour.HEALERS_FIRST
        val others = (2..6).map { foe(it, ArenaEnemyType.BRUTE, .1f, 9e6f) }
        assertEquals(1, ArenaEngine.triggerQuench(asked(f, 95f, foe(1, ArenaEnemyType.MENDER, .1f), *others.toTypedArray())).count(f))
        assertEquals(0, ArenaEngine.triggerQuench(asked(f, 95f, foe(1, ArenaEnemyType.MENDER, .1f), others[0])).count(f))
    }
    @Test fun aDashCountsOnceForEachAttack() {
        val f = Favour.BRITTAS_GAME
        var s = asked(f, 0f, foe(1, ArenaEnemyType.IMP, 3f)).let { it.copy(player = it.player.copy(dashTimer = .15f, invulnTimer = 1f), projectiles = listOf(ArenaProjectile(99L, false, .05f, 0f, 0f, 0f, 5f, 2f, .05f))) }
        repeat(5) { s = ArenaEngine.step(s, .02f, 0f, 0f) }
        assertEquals(1, s.count(f))
    }
    @Test fun aPlaceWithoutAScratch() {
        val f = Favour.DRY_LINEN
        val s = asked(f, 0f)
        val clear = FavourRules.watch(s, s.copy(clearedRooms = setOf(1)))
        assertEquals(1, clear.count(f))
        val hurt = FavourRules.watch(clear, clear.copy(player = clear.player.copy(hp = clear.player.hp - 9f)))
        val second = FavourRules.watch(hurt, hurt.copy(clearedRooms = setOf(1, 2)))
        assertEquals("Was hurt there", 1, second.count(f))
        assertEquals("And starts afresh", 2, FavourRules.watch(second, second.copy(clearedRooms = setOf(1, 2, 3))).count(f))
    }
}

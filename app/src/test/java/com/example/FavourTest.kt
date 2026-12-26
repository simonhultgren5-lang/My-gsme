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
        assertEquals(3, PassiveTree.points(3, emptySet(), FavourRules.points(paid.act)))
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
    @Test fun actTwoPaysWithARareGemAndNotWithAPoint() {
        for (f in Favour.entries.filter { it.zone.act > 1 }) {
            val s = asked(f, 0f).let { it.copy(actRun = null, act = it.act.copy(favours = mapOf(f to FavourState.MET))) }
            val paid = ArenaEngine.handInFavour(s, f)
            assertEquals(0, FavourRules.points(paid.act))
            assertEquals(listOf(f.gem to ItemKind.MARKED), paid.gems.passives.filter { it !in s.gems.passives }.map { it.type to it.kind })
        }
        assertEquals("At least one for each zone", ActOneZone.entries.filter { it.act > 1 }.toSet(), Favour.entries.filter { it.gem != null }.map { it.zone }.toSet())
    }
    @Test fun onlyAQuenchSnapsTobysRope() {
        val f = Favour.KEEP_YOUR_FEET
        val s = asked(f, 40f, foe(1, ArenaEnemyType.TUGMUSSEL, .5f, 9e6f))
        val held = s.copy(player = s.player.copy(pull = Pull(1L, .5f, 0f, .5f)))
        assertEquals(1, ArenaEngine.triggerQuench(held).count(f))
        assertEquals("No rope", 0, ArenaEngine.triggerQuench(s).count(f))
        assertEquals("A dash does not count", 0, ArenaEngine.step(ArenaEngine.triggerDash(held, -1f, 0f), .02f, 0f, 0f).count(f))
    }
    @Test fun onlyWhiteHeatBoilsMarensPools() {
        val f = Favour.PROPER_BOIL
        fun at(heat: Float) = asked(f, heat).copy(hotPools = listOf(HotPool(1, .1f, 0f, .15f), HotPool(2, 3f, 0f, .15f)))
        assertEquals(1, ArenaEngine.triggerQuench(at(95f)).count(f))
        assertEquals(0, ArenaEngine.triggerQuench(at(70f)).count(f))
    }
    @Test fun theMileInThreeDashes() {
        val f = Favour.CART_PACE
        fun after(n: Int): ArenaState { var s = asked(f, 0f, foe(1, ArenaEnemyType.IMP, 3f, 9e6f)); repeat(n) { s = ArenaEngine.triggerDash(s.copy(player = s.player.copy(dashCd = 0f)), 1f, 0f); repeat(20) { s = ArenaEngine.step(s, .02f, 0f, 0f) } }; return s }
        assertEquals("Each dash once", 3, after(3).count(f))
        assertEquals("Not before he is across", FavourState.TAKEN, after(3).act.favours[f])
        assertEquals(FavourState.MET, FavourRules.arrived(after(3), after(3).act).favours[f])
        assertEquals(FavourState.TAKEN, FavourRules.arrived(after(4), after(4).act).favours[f])
        assertEquals("Cart Pace: too many dashes", FavourRules.title(after(5), f))
    }
    @Test fun oldHingeIsStruckInDeepWater() {
        val f = Favour.HIGH_WATER_STRIKE
        val z = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 14, act = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), favours = mapOf(f to FavourState.TAKEN)))), ActOneZone.EMPTY_SLUICE)
        val room = z.map!!.finalRoom; val r = z.map!!.rooms[room].rect
        val boss = z.enemies.first { it.type == ArenaEnemyType.BOSS }.copy(x = r.cx + .1f, y = r.cy, awake = true)
        fun at(deep: Float) = z.copy(enemies = listOf(boss), water = mapOf(room to deep), player = z.player.copy(x = r.cx, y = r.cy, heat = 70f))
        assertEquals(1, ArenaEngine.triggerQuench(at(1f)).count(f))
        assertEquals(0, ArenaEngine.triggerQuench(at(.1f)).count(f))
    }

    @Test fun signeWantsHimToStandStillWithSomebodyNear() {
        val f = Favour.CLEAR_REFLECTION
        fun wait(s: ArenaState, t: Float, x: Float = 0f): ArenaState { var q = s; repeat((t / .05f).toInt() + 1) { q = FavourRules.watch(q, q.copy(elapsedSeconds = q.elapsedSeconds + .05f, player = q.player.copy(x = q.player.x + x))) }; return q }
        fun quench(s: ArenaState) = FavourRules.watch(s, s.copy(player = s.player.copy(quenches = s.player.quenches + 1))).count(f)
        val s = asked(f, 65f, foe(1, ArenaEnemyType.IMP, .3f))
        assertEquals(1, quench(wait(s, 2.1f)))
        assertEquals("Too soon", 0, quench(wait(s, 1.5f)))
        assertEquals("He walks", 0, quench(wait(s, 2.5f, .01f)))
        assertEquals("Nobody near", 0, quench(wait(s.copy(enemies = listOf(foe(1, ArenaEnemyType.IMP, 2f))), 2.5f)))
    }

    @Test fun knutCountsStepsIntoTheMire() {
        val f = Favour.STEADY_LINE
        fun after(n: Int): ArenaState { var s = asked(f, 0f); repeat(n) { val wet = s.copy(player = s.player.copy(sunk = .1f)); s = FavourRules.watch(s, wet); s = FavourRules.watch(s, s.copy(player = s.player.copy(sunk = 0f))) }; return s }
        assertEquals(FavourState.TAKEN, after(3).act.favours[f])
        assertEquals(FavourState.MET, FavourRules.arrived(after(3), after(3).act).favours[f])
        assertEquals(FavourState.TAKEN, FavourRules.arrived(after(4), after(4).act).favours[f])
        assertEquals("Steady Line: 1 step left", FavourRules.title(after(2), f))
        assertEquals("Steady Line: too many steps", FavourRules.title(after(5), f))
    }
}

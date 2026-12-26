package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test

class ChainTest {
    private val done = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet())
    private val room = MapRoom(MapRect(-1f, -1f, 1f, 1f), RoomKind.FIGHT)
    private val map = ActMap(listOf(MapRoom(MapRect(5f, 5f, 6f, 6f), RoomKind.FIGHT), room), emptyList(), emptyList(), emptyList(), emptyList())
    private fun foe(id: Long, x: Float, y: Float, hp: Float = 1e5f, type: ArenaEnemyType = ArenaEnemyType.IMP) = ArenaEnemy(id, type, x, y, hp, hp, 0f, 0.0001f, awake = true, room = 1)
    private fun field(moulds: List<FallingMould> = emptyList(), heat: Float = 0f, vararg foes: ArenaEnemy = arrayOf(foe(9, -0.9f, -0.9f))): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 18, act = done))
        return s.copy(player = s.player.copy(x = 0f, y = 0f, heat = heat, critChance = 0f, facingX = 1f, facingY = 0f), map = map, moulds = moulds, mouldIn = 99f, enemies = foes.toList(), actRun = ActOneRun(ActOneZone.CHAIN_WALK), nextId = 100)
    }
    private fun ArenaState.run(t: Float): ArenaState { var s = this; repeat((t / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f) }; return s }
    private fun up(x: Float, y: Float, t: Float = 0f) = FallingMould(1, x, y, 1, t)

    @Test fun theShadowWarnsAndThenItHurts() {
        val s = field(listOf(up(0f, 0f)))
        assertEquals(s.player.hp, s.run(ChainRules.WARN - 0.1f).player.hp, 0.01f)
        assertEquals(s.player.hp * (1 - ChainRules.HITS_HIM), s.run(ChainRules.WARN + 0.1f).player.hp, s.player.maxHp * 0.02f)
        assertEquals("One step aside is enough", s.player.hp, field(listOf(up(0.3f, 0f))).run(2f).player.hp, 0.01f)
        assertTrue("It never takes his last life", s.copy(player = s.player.copy(hp = 2f)).run(ChainRules.WARN + 0.04f).player.hp in 1f..20f)
    }

    @Test fun whoStandsUnderItIsCrushedAndMayDie() {
        val s = field(listOf(up(0.6f, 0f)), foes = arrayOf(foe(1, 0.6f, 0f), foe(2, 0.6f, 0.1f).copy(rank = MobRank.ELITE), foe(3, 0.6f, 0.7f), foe(4, 0.55f, 0f).copy(hp = 100f))).run(ChainRules.WARN + 0.2f)
        fun lost(id: Long) = 1f - s.enemies.first { it.id == id }.hp / 1e5f
        assertEquals(ChainRules.CRUSHES, lost(1), 0.02f)
        assertTrue(lost(2) in 0.01f..0.08f)
        assertEquals(0f, lost(3), 0f)
        assertTrue("The dead are taken away and count", s.enemies.none { it.id == 4L && it.hp > 0f } && s.run(0.5f).enemies.none { it.id == 4L })
        assertTrue(s.run(0.5f).kills > 0)
    }

    @Test fun aBlowBurstsItAndWarmsTheBlade() {
        val s = field(listOf(up(0.2f, 0f, ChainRules.WARN + 0.5f)), foes = arrayOf(foe(1, 0.55f, 0.1f), foe(2, -0.7f, 0f)))
        val hit = ArenaEngine.castSkill(s, SkillGemId.CLEAVE).run(0.3f)
        assertTrue(hit.moulds.isEmpty())
        assertTrue(hit.player.heat > ArenaEngine.castSkill(s.copy(moulds = emptyList()), SkillGemId.CLEAVE).run(0.3f).player.heat)
        assertTrue(hit.enemies.first { it.id == 1L }.hp < 1e5f * (1 - ChainRules.BURST_EACH) + 1f)
        assertEquals(1e5f, hit.enemies.first { it.id == 2L }.hp, 0f)
        val hot = ArenaEngine.triggerQuench(s.copy(player = s.player.copy(heat = 100f)))
        assertTrue("A white quench bursts it harder", hot.moulds.isEmpty() && hot.enemies.first { it.id == 1L }.hp < hit.enemies.first { it.id == 1L }.hp)
        assertEquals("One in the air cannot be struck", 1, ArenaEngine.castSkill(field(listOf(up(0.2f, 0f))), SkillGemId.CLEAVE).moulds.size)
    }

    @Test fun theCraneWorksOnlyWhileTheyFight() {
        val s = field().copy(mouldIn = 0.1f).run(0.3f)
        assertEquals(1, s.moulds.size)
        assertEquals(0f, s.moulds[0].x, 0.05f)
        assertTrue(field(foes = emptyArray()).copy(mouldIn = 0.1f).run(1f).moulds.isEmpty())
        assertTrue("Gone when cold", field(listOf(up(0.5f, 0.5f, ChainRules.WARN + ChainRules.STANDS - 0.1f))).run(0.3f).moulds.isEmpty())
        assertTrue("Only in this zone", ArenaEngine.step(field().copy(mouldIn = 0f, actRun = ActOneRun(ActOneZone.BELL_FOUNDRY)), 0.02f, 0f, 0f).moulds.isEmpty())
    }

    @Test fun theBellDropsThreeInsideTheRoom() {
        val s = ChainRules.tolled(field(), listOf(0.6f to 0f))
        assertEquals(3, s.moulds.size)
        assertEquals(3, s.moulds.map { it.id }.toSet().size)
        assertTrue(s.moulds.all { it.x in -1f..1f && it.y in -1f..1f })
        assertTrue(ChainRules.tolled(field().copy(actRun = ActOneRun(ActOneZone.BELL_FOUNDRY)), listOf(0.6f to 0f)).moulds.isEmpty())
    }

    @Test fun heavyHelpCountsWhoWasUnderIt() {
        var s = field(listOf(up(0.6f, 0f)), foes = arrayOf(foe(1, 0.6f, 0f), foe(2, 0.6f, 0.1f), foe(3, -0.6f, 0f))).let { it.copy(act = it.act.copy(favours = mapOf(Favour.HEAVY_HELP to FavourState.TAKEN))) }
        repeat(70) { val n = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, 0f, 0f); s = if (n.favour == s.favour) FavourRules.watch(s, n) else n }
        assertEquals(2, s.favour.counts[Favour.HEAVY_HELP])
    }
}

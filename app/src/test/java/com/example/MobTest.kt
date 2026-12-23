package com.example

import com.example.data.models.*
import com.example.ui.viewmodels.ArenaEngine
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

/** Small scenes with a seeded dice: every power, move and habit of the enemies. */
class MobTest {
    @Before fun seed() { MobBrain.dice = Random(7) }
    @After fun back() { MobBrain.dice = Random.Default }

    // A hall leads from the big room (1) to a second one (2). Room 0 is far away.
    private fun map(vararg pillars: MapPillar) = ActMap(
        rooms = listOf(
            MapRoom(MapRect(9f, 9f, 10f, 10f), RoomKind.START),
            MapRoom(MapRect(-1.5f, -1.5f, 1.5f, 1.5f), RoomKind.FIGHT),
            MapRoom(MapRect(-4f, -1f, -2f, 1f), RoomKind.FIGHT)
        ),
        halls = listOf(MapRect(-2.14f, -0.17f, -1.36f, 0.17f)), pillars = pillars.toList(), spawns = emptyList(), chests = emptyList()
    )

    private fun mob(id: Long, type: ArenaEnemyType, x: Float, y: Float, rank: MobRank = MobRank.NORMAL, vararg powers: MobPower) =
        MobRules.make(id, type, x, y, 5, rank, powers.toList()).let { it.copy(room = 1, pack = 1, attackCd = 9f, damage = 10f, hp = 5000f, maxHp = 5000f, mind = it.mind.copy(powerCd = 0f)) }

    private fun scene(vararg foes: ArenaEnemy, map: ActMap = map()): ArenaState {
        val s = ArenaState.initial(com.example.data.repository.HeroLoadout(heroLevel = 5))
        return s.copy(
            player = s.player.copy(x = 0f, y = 0f, hp = 9999f, maxHp = 9999f, critChance = 0f, facingX = 1f, facingY = 0f), enemies = foes.toList(), map = map,
            clearedRooms = setOf(0, 2), enemyLevel = 5
        )
    }

    private fun ArenaState.run(seconds: Float, mx: Float = 0f, my: Float = 0f, watch: (ArenaState) -> Unit = {}): ArenaState {
        var s = this
        repeat((seconds / 0.02f).toInt()) { s = ArenaEngine.step(s.copy(hitStopRemaining = 0f), 0.02f, mx, my); watch(s) }
        return s
    }
    private fun ArenaState.foe(id: Long) = enemies.first { it.id == id }
    private fun ArenaState.edit(id: Long, f: (ArenaEnemy) -> ArenaEnemy) = copy(enemies = enemies.map { if (it.id == id) f(it) else it })
    private fun ArenaState.at(x: Float, y: Float) = copy(player = player.copy(x = x, y = y))
    private fun ArenaState.heat(h: Float) = copy(player = player.copy(heat = h))
    private fun ArenaState.gap(id: Long) = foe(id).let { hypot(it.x - player.x, it.y - player.y) }
    private val lostHp: (ArenaState) -> Float = { it.player.maxHp - it.player.hp }

    // --- Ranks ---

    @Test fun ranksAreSpreadFairlyOverEveryZone() {
        repeat(120) { seed ->
            ActOneZone.entries.forEach { zone ->
                val dice = Random(seed)
                val m = ActMap.build(zone, dice)
                val all = MobRules.muster(zone, m, zone.levels.first, dice)
                val name = "$zone seed $seed"
                assertEquals(name, m.spawns.size, all.size)
                assertTrue("$name: first room is plain", all.filter { it.room == m.fightRooms.first() }.all { it.rank == MobRank.NORMAL && it.powers.isEmpty() })
                val elites = all.filter { it.rank == MobRank.ELITE }
                assertEquals(name, if (zone == ActOneZone.ASHFORD_FIELDS) 1 else 2, elites.size)
                elites.forEach { e ->
                    assertTrue("$name ${e.powers}", MobRules.fair(e.powers) && e.powers.size in 1..3)
                    assertEquals(2, e.title!!.split(" ").size)
                    assertTrue("$name has guards", all.count { it.pack == e.pack } >= 4)
                    assertTrue(all.filter { it.pack == e.pack && it.id != e.id }.all { it.rank == MobRank.NORMAL })
                }
                if (zone == ActOneZone.ASHFORD_FIELDS) assertTrue(elites[0].powers.size == 1 && elites[0].powers[0].from == 0)
                val packs = all.filter { it.rank == MobRank.EMPOWERED }.groupBy { it.pack }
                assertTrue("$name packs ${packs.size}", packs.size in 2..4)
                packs.values.forEach { p -> assertEquals("One shared power", 1, p.map { it.powers }.toSet().size); assertEquals(1, p[0].powers.size) }
                assertTrue("Better enemies drop more", elites.all { it.lootWeight > 5f })
            }
        }
    }

    @Test fun unfairPowersNeverMeet() {
        assertFalse(MobRules.fair(listOf(MobPower.LAST_EMBER, MobPower.ASH_STEP)))
        assertFalse(MobRules.fair(listOf(MobPower.COLD_IRON, MobPower.SLAG_SKIN)))
        assertTrue(MobRules.fair(listOf(MobPower.HEAT_THIEF, MobPower.CINDER_STEPS)))
        repeat(500) { assertTrue(MobRules.fair(MobRules.rollPowers(ArenaEnemyType.IMP, 3, 3, Random(it)))) }
    }

    // --- Powers ---

    @Test fun cinderStepsLeaveBurningGround() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 1.2f, 0f, MobRank.ELITE, MobPower.CINDER_STEPS)).run(0.8f)
        val h = s.hazards.first { it.kind == HazardKind.CINDERS }
        val still = s.copy(enemies = emptyList(), clearedRooms = setOf(0, 1), hazards = listOf(h))
        assertTrue(lostHp(still.at(h.x, h.y).run(0.8f)) > 0f)
        assertEquals(0f, lostHp(still.at(h.x + 0.2f, h.y).run(0.8f)), 0f)
    }

    @Test fun lastEmberWarnsAndThenBursts() {
        val e = mob(1, ArenaEnemyType.IMP, 0.15f, 0f, MobRank.ELITE, MobPower.LAST_EMBER).copy(hp = 0f)
        val s = scene(e, mob(2, ArenaEnemyType.IMP, 1.4f, 1.4f).copy(speed = 0f)).run(0.04f)
        val h = s.hazards.single()
        assertTrue(!h.armed && h.waitMax >= 1f)
        assertEquals(0f, lostHp(s.run(0.9f)), 0f)
        assertTrue(lostHp(s.run(1.5f)) > 0f)
        assertEquals("One second is enough to walk away", 0f, lostHp(s.run(1.5f, -1f, 0f)), 0f)
    }

    @Test fun bloodRushIsFasterWhenHurt() {
        fun walked(life: Float) = scene(mob(1, ArenaEnemyType.IMP, 1.3f, 0f, MobRank.ELITE, MobPower.BLOOD_RUSH).let { it.copy(hp = it.maxHp * life, mind = it.mind.copy(shaken = true)) }).run(0.5f).let { 1.3f - it.foe(1).x }
        assertTrue(walked(0.2f) > walked(1f) * 1.3f)
    }

    @Test fun heatThiefStealsOnlyWhenItHits() {
        fun heat(vararg p: MobPower) = scene(mob(1, ArenaEnemyType.IMP, 0.14f, 0f, MobRank.EMPOWERED, *p).copy(attackCd = 0f)).heat(80f).run(0.7f).player.heat
        assertTrue(heat(MobPower.HEAT_THIEF) <= 80f - MobRules.THIEF_STEALS)
        assertEquals(80f, heat(), 0.1f)
    }

    @Test fun slagSkinNeedsAnOrangeQuench() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.2f, 0f, MobRank.ELITE, MobPower.SLAG_SKIN))
        assertTrue(s.foe(1).shell)
        assertTrue(ArenaEngine.triggerQuench(s.heat(30f)).foe(1).shell)
        assertFalse(ArenaEngine.triggerQuench(s.heat(65f)).foe(1).shell)
    }

    @Test fun oathShieldsTheGuardsWhileTheLeaderLives() {
        val s = scene(mob(1, ArenaEnemyType.BRUTE, 0.6f, 0f, MobRank.ELITE, MobPower.OATH), mob(2, ArenaEnemyType.IMP, 0.3f, 0.3f)).run(0.1f)
        assertEquals(MobRules.WARD_TAKES, s.foe(2).takes, 0.01f)
        assertEquals(1f, s.edit(1) { it.copy(hp = 0f) }.run(0.1f).foe(2).takes, 0.01f)
    }

    @Test fun cinderCallBringsImpsTwiceAndTheyDropNothing() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.8f, 0f, MobRank.ELITE, MobPower.CINDER_CALL).let { it.copy(hp = it.maxHp * 0.6f) }).run(1f)
        assertEquals(4, s.enemies.size)
        assertTrue(s.enemies.drop(1).all { it.lootWeight == 0f && it.room == 1 })
        assertEquals(7, s.edit(1) { it.copy(hp = it.maxHp * 0.1f) }.run(1f).enemies.size)
    }

    @Test fun coldIronCoolsTheBladeOnlyUpClose() {
        fun heat(x: Float) = scene(mob(1, ArenaEnemyType.IMP, x, 0f, MobRank.ELITE, MobPower.COLD_IRON).copy(speed = 0f)).heat(50f).run(1f).player.heat
        assertTrue(heat(0.3f) < 42f)
        assertEquals(50f, heat(1f), 0.1f)
    }

    @Test fun whiteHungerFeedsUntilAQuenchCracksIt() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.4f, 0f, MobRank.ELITE, MobPower.WHITE_HUNGER).let { it.copy(hp = it.maxHp / 2) }).heat(100f)
        assertTrue(s.run(1f).foe(1).hp > s.foe(1).hp)
        assertEquals("Not when the blade is only orange", s.foe(1).hp, s.heat(70f).run(1f).foe(1).hp, 0.1f)
        assertEquals(MobRules.OPEN_TAKES, ArenaEngine.triggerQuench(s.heat(30f)).run(0.1f).foe(1).takes, 0.01f)
    }

    @Test fun ashStepMarksTheGroundBehindTheHeroFirst() {
        var s = scene(mob(1, ArenaEnemyType.IMP, 0.7f, 0f, MobRank.ELITE, MobPower.ASH_STEP).copy(attackCd = 0f)).run(0.04f)
        val e = s.foe(1)
        assertEquals(MobMove.ASH_STEP, e.move)
        assertTrue(e.telX < -0.1f && e.telegraphTimer > 0.8f)
        assertEquals("Walking on is safe", 0f, lostHp(s.run(1.1f, 1f, 0f)), 0f)
        s = s.run(1.1f)
        assertTrue(lostHp(s) > 0f && s.foe(1).x < 0f)
    }

    @Test fun twiceCastSplitsOnce() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.6f, 0f, MobRank.ELITE, MobPower.TWICE_CAST).copy(hp = 0f)).run(0.04f)
        assertEquals(2, s.enemies.size)
        assertTrue(s.enemies.all { it.maxHp in 1400f..1600f && it.powers.isEmpty() && it.rank == MobRank.NORMAL })
        assertFalse("The room is not clear yet", 1 in s.clearedRooms)
        assertEquals(0, s.copy(enemies = s.enemies.map { it.copy(hp = 0f) }).run(0.04f).enemies.size)
    }

    @Test fun chainGangBurnsOnTheLine() {
        val s = scene(
            mob(1, ArenaEnemyType.BRUTE, 0.35f, 0f, MobRank.ELITE, MobPower.CHAIN_GANG).copy(speed = 0f),
            mob(2, ArenaEnemyType.BRUTE, -0.35f, 0f).copy(speed = 0f)
        )
        val hit = s.run(0.1f)
        assertEquals("CHAIN", hit.links.single().kind)
        assertTrue(lostHp(hit) > 0f)
        assertFalse("Dark for a while after a bite", hit.links.single().armed)
        assertEquals(0f, lostHp(s.at(0f, 0.2f).run(0.1f)), 0f)
    }

    // --- Moves ---

    @Test fun anImpLeapsInALineAndASideStepIsSafe() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.4f, 0f).copy(attackCd = 0f)).run(0.04f)
        assertEquals(MobMove.LEAP, s.foe(1).move)
        assertTrue(lostHp(s.run(0.8f)) > 0f)
        assertEquals("After a normal reaction time", 0f, lostHp(s.run(0.25f).run(0.6f, 0f, 1f)), 0f)
    }

    @Test fun aBruteSmashOnlyHitsInFront() {
        val s = scene(mob(1, ArenaEnemyType.BRUTE, 0.2f, 0f).copy(attackCd = 0f)).run(0.04f)
        assertEquals(MobMove.SMASH, s.foe(1).move)
        assertTrue(lostHp(s.run(0.9f)) > 0f)
        assertEquals(0f, lostHp(s.at(0.45f, 0f).run(0.9f)), 0f)
    }

    @Test fun aBruteLinesUpWhenTheHeroStandsStillAndRunsIntoTheWall() {
        var s = scene(mob(1, ArenaEnemyType.BRUTE, 0.5f, 0f).copy(attackCd = 0f)).at(1.3f, 0f)
        var charged = false
        s = s.run(1.2f) { if (it.foe(1).move == MobMove.CHARGE) charged = true }
        assertTrue(charged)
        var down = 0f
        s.at(1.3f, 0.5f).run(1.2f) { down = maxOf(down, it.foe(1).staggerTimer) }
        assertTrue("Stunned by the wall", down > 1.2f)
    }

    @Test fun aWarlockAimsFirstAndTheCircleComesLate() {
        val shot = scene(mob(1, ArenaEnemyType.WARLOCK, 1.05f, 0f).copy(attackCd = 0f, speed = 0f)).run(0.04f)
        assertEquals(MobMove.SHOT, shot.foe(1).move)
        assertTrue(shot.projectiles.none { !it.fromPlayer })
        assertTrue(shot.run(0.75f).projectiles.any { !it.fromPlayer })
        val base = scene(mob(1, ArenaEnemyType.WARLOCK, 0.7f, 0f).copy(speed = 0f))
        val cast = base.edit(1) { MobAttacks.begin(it, MobMove.PIT, 0f, MobMove.PIT.reach, 0f, 0f) }.run(0.6f)
        assertEquals(HazardKind.PIT, cast.hazards.single().kind)
        assertTrue(lostHp(cast.run(1f)) > 0f)
        assertEquals(0f, lostHp(cast.run(1f, 0f, 1f)), 0f)
    }

    @Test fun aShieldBlocksInFrontAndTurnsSlowly() {
        val s = scene(mob(1, ArenaEnemyType.SHIELDBEARER, 0.3f, 0f).copy(face = Math.PI.toFloat())).run(0.1f)
        assertEquals(MobMove.SHIELD_TAKES, s.foe(1).takes, 0.01f)
        assertEquals("From behind it is open", 1f, s.at(0.6f, 0f).run(0.06f).foe(1).takes, 0.01f)
        assertEquals("A quench opens it too", 1f, ArenaEngine.triggerQuench(s.heat(95f)).run(0.1f).foe(1).takes, 0.01f)
        assertTrue("It needs over a second to turn round", s.at(0.6f, 0f).edit(1) { it.copy(speed = 0f) }.run(0.4f).foe(1).takes == 1f)
    }

    @Test fun aMenderHealsUnlessItIsStruck() {
        val s = scene(mob(1, ArenaEnemyType.MENDER, 0.35f, 0f).copy(attackCd = 0f, speed = 0f), mob(2, ArenaEnemyType.BRUTE, 0.7f, 0.2f).let { it.copy(speed = 0f, hp = it.maxHp * 0.3f) }).run(0.1f)
        assertEquals(MobMove.MEND, s.foe(1).move)
        assertEquals("MEND", s.links.single().kind)
        assertTrue(s.run(2f).foe(2).hp > s.foe(2).hp)
        val struck = ArenaEngine.triggerCleave(s.copy(player = s.player.copy(cleaveCd = 0f)))
        val hurt = struck.foe(2).hp
        assertTrue(struck.run(2f).foe(2).hp <= hurt)
    }

    // --- Habits ---

    @Test fun nobodyStandsInsideAnotherOrInTheHero() {
        var s = scene(*Array(24) { mob(it + 1L, if (it % 5 == 0) ArenaEnemyType.BRUTE else ArenaEnemyType.IMP, 0.5f + (it % 5) * 0.02f, (it / 5) * 0.02f) }).run(2f)
        var worst = 9f
        s = s.run(1f) { st ->
            for (a in st.enemies) {
                worst = minOf(worst, hypot(a.x - st.player.x, a.y - st.player.y) / (MobFeet.body(a) + MobFeet.HERO_ROOM))
                for (b in st.enemies) if (a.id < b.id) worst = minOf(worst, hypot(a.x - b.x, a.y - b.y) / (MobFeet.body(a) + MobFeet.body(b)))
            }
        }
        assertTrue("closest $worst", worst > 0.75f)
    }

    @Test fun aPackSpreadsAroundTheHero() {
        val s = scene(*Array(8) { mob(it + 1L, ArenaEnemyType.IMP, 0.7f, -0.35f + it * 0.1f) }).run(3f)
        val angles = s.enemies.map { atan2(it.y, it.x) }.sorted()
        val hole = angles.indices.maxOf { i -> if (i == 0) angles[0] + 6.283f - angles.last() else angles[i] - angles[i - 1] }
        assertTrue("largest hole $hole", hole < 2.6f)
    }

    @Test fun theyFindTheWayThroughTheHallAndAroundPillars() {
        val far = scene(mob(1, ArenaEnemyType.IMP, -0.8f, 0.9f)).at(-2.7f, 0.7f).run(6f)
        assertTrue("through the hall, ${far.foe(1).x} ${far.foe(1).y}", far.gap(1) < 0.7f)
        val pillar = scene(mob(1, ArenaEnemyType.BRUTE, 0.9f, 0f), map = map(MapPillar(0.45f, 0f))).run(4f)
        assertTrue(pillar.gap(1) < 0.35f)
    }

    @Test fun impsComeCloserToAHotBladeAndScatterFromAWhiteQuench() {
        fun ring(h: Float) = scene(*Array(6) { mob(it + 1L, ArenaEnemyType.IMP, 0.6f, -0.3f + it * 0.12f) }).run(2.5f, watch = {}).let { s ->
            var t = s
            repeat(100) { t = ArenaEngine.step(t.heat(h), 0.02f, 0f, 0f) }
            t.enemies.map { t.gap(it.id) }.average()
        }
        assertTrue(ring(95f) < ring(0f) - 0.05)
        val s = scene(mob(1, ArenaEnemyType.IMP, 0.9f, 0f)).heat(95f).run(0.1f)
        val after = ArenaEngine.triggerQuench(s).run(0.5f)
        assertEquals(MobMood.FLEE, after.foe(1).mood)
        assertTrue(after.gap(1) > s.gap(1))
    }

    @Test fun aWarlockKeepsItsDistanceAndMovesAfterAShot() {
        val s = scene(mob(1, ArenaEnemyType.WARLOCK, 0.25f, 0f)).run(0.4f)
        assertEquals(MobMood.FLEE, s.foe(1).mood)
        assertTrue(s.run(3f).gap(1) in 0.55f..0.95f)
        val shot = scene(mob(1, ArenaEnemyType.WARLOCK, 0.72f, 0f).copy(attackCd = 2f)).run(1f).foe(1)
        assertTrue("moved ${shot.y}", abs(shot.y) > 0.1f)
    }

    @Test fun aShieldbearerStandsBetweenTheHeroAndItsShooter() {
        val s = scene(mob(1, ArenaEnemyType.WARLOCK, 0.9f, 0.3f).copy(speed = 0f), mob(2, ArenaEnemyType.SHIELDBEARER, 0.9f, -0.5f)).run(4f)
        assertTrue("off the line by ${Shapes.toLine(s.foe(2).x, s.foe(2).y, 0f, 0f, 0.9f, 0.3f)}", Shapes.toLine(s.foe(2).x, s.foe(2).y, 0f, 0f, 0.9f, 0.3f) < 0.1f)
    }

    @Test fun aMenderRunsToTheHurtAndPanicsAlone() {
        val s = scene(
            mob(1, ArenaEnemyType.MENDER, 1.2f, -1.2f).let { it.copy(mind = it.mind.copy(moveCd = 9f)) },
            mob(2, ArenaEnemyType.BRUTE, 0.5f, 1f).copy(speed = 0f), mob(3, ArenaEnemyType.BRUTE, 1.2f, 0.9f).let { it.copy(speed = 0f, hp = it.maxHp * 0.3f) }
        ).run(5f)
        assertTrue(hypot(s.foe(1).x - 1.2f, s.foe(1).y - 0.9f) < 0.4f)
        assertEquals(MobMood.FLEE, scene(mob(1, ArenaEnemyType.MENDER, 0.5f, 0f)).run(0.3f).foe(1).mood)
    }

    @Test fun guardsReactWhenTheirLeaderIsHurtOrFalls() {
        val s = scene(mob(1, ArenaEnemyType.WARLOCK, 0.8f, 0f, MobRank.ELITE), mob(2, ArenaEnemyType.IMP, 0.5f, 0.4f), mob(3, ArenaEnemyType.BRUTE, 0.5f, -0.4f)).run(0.1f)
        val hurt = s.edit(1) { it.copy(hp = it.maxHp * 0.3f) }.run(0.1f)
        assertEquals(MobMood.RAGE, hurt.foe(2).mood)
        val dead = s.edit(1) { it.copy(hp = 0f) }.run(0.1f)
        assertEquals("The small ones run", MobMood.FLEE, dead.foe(2).mood)
        assertEquals("The big ones do not", MobMood.RAGE, dead.foe(3).mood)
    }

    private fun ArenaEnemy.asleep(pack: Int = 1) = copy(awake = false, pack = pack, mood = MobMood.IDLE)

    @Test fun aPackLivesThenLooksUpThenComes() {
        var s = scene(mob(1, ArenaEnemyType.IMP, 1.2f, 1.2f).asleep(), mob(2, ArenaEnemyType.IMP, 1.35f, 1.1f).asleep()).at(-1f, -1f)
        var walked = 0f
        s = s.run(8f) { walked = maxOf(walked, abs(it.foe(1).x - 1.2f) + abs(it.foe(1).y - 1.2f)) }
        assertTrue("wanders a little, $walked", walked in 0.02f..0.4f)
        assertTrue(s.enemies.none { it.awake })
        s = s.at(0.7f, 0.8f).run(0.1f)
        assertTrue("The whole pack wakes", s.enemies.all { it.awake && it.mood == MobMood.ALARM })
        assertTrue(s.run(1.2f).enemies.none { it.mood == MobMood.ALARM })
    }

    @Test fun aLeaderCallsThePackNextToIt() {
        fun woken(rank: MobRank) = scene(mob(1, ArenaEnemyType.IMP, 0.7f, 0f, rank).asleep(1), mob(2, ArenaEnemyType.IMP, 1.3f, 0f).asleep(2)).run(0.1f).foe(2).awake
        assertTrue(woken(MobRank.ELITE))
        assertFalse(woken(MobRank.NORMAL))
    }

    @Test fun anAmbushWaitsUntilTheHeroIsInTheMiddle() {
        val e = mob(1, ArenaEnemyType.IMP, 0.7f, -0.7f).asleep().let { it.copy(mind = it.mind.copy(ambush = true)) }
        assertFalse(scene(e).at(1.2f, -0.1f).run(0.1f).foe(1).awake)
        assertTrue(scene(e).at(0.2f, 0f).run(0.1f).foe(1).awake)
    }

    @Test fun theyGiveUpAndGoHome() {
        val s = scene(mob(1, ArenaEnemyType.IMP, 1.2f, 1.2f), mob(2, ArenaEnemyType.IMP, 1.2f, 1f).asleep(2)).at(9.5f, 9.5f).run(12f)
        assertFalse(s.foe(1).awake)
        assertTrue(hypot(s.foe(1).x - 1.2f, s.foe(1).y - 1.2f) < 0.45f)
    }

    @Test fun onlyAFewAttackAtTheSameTime() {
        var most = 0
        scene(*Array(16) { mob(it + 1L, ArenaEnemyType.IMP, 0.5f, -0.6f + it * 0.08f).copy(attackCd = 0f) }).copy(enemyLevel = 4).run(8f) { s ->
            most = maxOf(most, s.enemies.count { it.telegraphTimer > 0f || it.moveTimer > 0f })
        }
        assertEquals(2, most)
    }

    // --- The Forge Warden ---

    private fun warden(life: Float = 1f, x: Float = 0.3f) = mob(1, ArenaEnemyType.BOSS, x, 0f, MobRank.BOSS).let { it.copy(hp = it.maxHp * life, attackCd = 0f) }

    @Test fun theWardenStrikesThreeTimesAndHisHammerSticks() {
        var s = scene(warden())
        val blows = mutableSetOf<Int>()
        var open = 0f
        var shortest = 9f
        s = s.run(40f) { st ->
            val e = st.foe(1)
            if (e.telegraphTimer > 0f && e.move != MobMove.RAIN) shortest = minOf(shortest, e.telegraphDuration)
            if (e.telegraphTimer > 0f && e.move == MobMove.COMBO) blows += e.mind.combo
            if (e.move == MobMove.SLAM) open = maxOf(open, e.restTimer)
        }
        assertEquals(setOf(0, 1, 2), blows)
        assertTrue(open > 1.7f)
        assertTrue("shortest warning $shortest", shortest >= 0.65f)
    }

    @Test fun aHeavyBlowTakesEveryFoldAndASweepTakesOne() {
        fun hit(move: MobMove): Int {
            val s = scene(warden()).edit(1) { MobAttacks.begin(it, move, atan2(-it.y, -it.x)) }.at(0.2f, 0f).heat(95f)
            var left = 3
            s.copy(player = s.player.copy(folds = 3)).run(1.3f) { if (it.player.foldsLost > 0) left = minOf(left, it.player.folds) }
            return left
        }
        assertEquals(0, hit(MobMove.SLAM))
        assertEquals(2, hit(MobMove.COMBO))
    }

    @Test fun theWardenCanBeLuredIntoAPillar() {
        val s = scene(warden(x = 1f), map = map(MapPillar(-0.6f, 0f))).edit(1) { MobAttacks.lane(MobTurnFor(it), it, MobMove.RUSH, Math.PI.toFloat(), 0.6f)!! }
        var down = 0f
        s.at(0f, 0.6f).run(2.2f) { down = maxOf(down, it.foe(1).staggerTimer) }
        assertTrue("down $down", down > 2f)
    }
    private fun MobTurnFor(e: ArenaEnemy) = scene(e, map = map(MapPillar(-0.6f, 0f))).let {
        MobTurn(it, it.player, it.enemies.toMutableList(), mutableListOf(), mutableListOf(), mutableListOf(), mutableListOf(), 1L, 0f, Random(1))
    }

    @Test fun theWardenFightsInTheDoorwayButHealsWhenTheHeroHidesFarAway() {
        val s = scene(warden(0.9f, x = -1.3f).copy(attackCd = 0.5f)).at(-1.75f, 0f)
        var struck = false
        s.run(4f) { if (it.foe(1).telegraphTimer > 0f) struck = true }
        assertTrue("fights beside the door", struck)
        val away = s.at(-3.5f, 0.5f).run(3f)
        assertTrue(away.foe(1).hp > s.foe(1).hp && away.foe(1).telegraphTimer == 0f)
    }

    @Test fun emberRainAt60AndBurningFloorAt25() {
        val rain = scene(warden(0.55f)).run(1f)
        assertEquals(MobMove.RAIN, rain.foe(1).move)
        assertTrue(rain.hazards.count { it.kind == HazardKind.EMBER_RAIN } >= 5)
        var s = scene(warden(0.2f)).edit(1) { it.copy(mind = it.mind.copy(phase = 1)) }.run(1.2f)
        val strips = s.hazards.filter { it.kind == HazardKind.FLOOR }
        assertEquals(4, strips.size)
        assertTrue("There is clean floor", (-14..14).any { a -> strips.none { it.holds(a * 0.1f, a * 0.1f) } })
        assertTrue(strips.all { !it.armed && it.waitMax >= 1.2f })
        s = s.run(1.5f)
        assertTrue(s.hazards.any { it.kind == HazardKind.FLOOR && it.armed })
    }

    @Test fun aNewTryKeepsPartOfTheWoundsOfALeader() {
        val elite = mob(1, ArenaEnemyType.IMP, 0.5f, 0f, MobRank.ELITE, MobPower.SLAG_SKIN).let { it.copy(hp = it.maxHp * 0.5f, shell = false, telegraphTimer = 1f) }
        val back = MobRules.asleep(elite)
        assertTrue(back.hp in elite.maxHp * 0.65f..elite.maxHp * 0.75f)
        assertTrue(back.shell && !back.awake && back.telegraphTimer == 0f)
        assertEquals(5000f, MobRules.asleep(mob(2, ArenaEnemyType.IMP, 0f, 0f).copy(hp = 5f)).hp, 0f)
    }
}

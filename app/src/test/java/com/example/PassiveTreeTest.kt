package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** The Five Arms: the shape of the tree, and that every big node and keystone does what its text says. */
class PassiveTreeTest {
    private val none = TreeGain()
    private fun tree(vararg s: TreeSkill, key: Keystone? = null) = TreeGain(skills = s.toSet(), keystones = setOfNotNull(key))

    private fun arena(heat: Float, tree: TreeGain, vararg at: Pair<Float, Float>, type: ArenaEnemyType = ArenaEnemyType.MENDER, row: Int = 0): ArenaState {
        val s = ArenaState.initial(HeroLoadout(heroLevel = 12, gems = GemLoadout(SkillGemId.entries.filter { it.act == 0 }, emptyMap(), emptySet())))
        return s.copy(
            player = s.player.copy(x = 0f, y = 0f, facingX = 1f, facingY = 0f, heat = heat, critChance = 0f, tree = tree, weaponMinDamage = 100, weaponMaxDamage = 100),
            enemies = at.mapIndexed { i, (x, y) -> ArenaEnemy(i + 1L, type, x, y, 90_000f, 90_000f, 0f, 0f, attackCd = 99f) },
            comboCount = row, comboTimer = if (row > 0) 3f else 0f
        )
    }
    private fun ArenaState.run(seconds: Float, heat: Float? = null, safe: Boolean = true): ArenaState {
        var s = this
        repeat((seconds / 0.02f).toInt()) {
            s = ArenaEngine.step(s.copy(hitStopRemaining = 0f, player = s.player.copy(invulnTimer = if (safe) 9f else s.player.invulnTimer, heat = heat ?: s.player.heat)), 0.02f, 0f, 0f)
        }
        return s
    }
    private fun ArenaState.lost(id: Int = 1) = enemies.first { it.id == id.toLong() }.let { it.maxHp - it.hp }
    private fun ratio(a: Float, b: Float, want: Float) = assertEquals("$a against $b", want, a / b, want * 0.08f)

    // --- The shape ---

    @Test fun everyNodeCanBeReachedAndDoesSomething() {
        val all = PassiveTree.nodes.map { it.id }
        assertEquals(89, all.toSet().size)
        assertEquals(88, PassiveTree.clean(all.toSet()).size)
        PassiveTree.nodes.filter { it.id != PassiveTree.START }.forEach { assertNotEquals(it.id, none, it.gain) }
        assertEquals("Each big node once", TreeSkill.entries.toSet(), PassiveTree.nodes.flatMap { it.gain.skills }.toSet())
        assertEquals("Each keystone once", Keystone.entries.toSet(), PassiveTree.nodes.flatMap { it.gain.keystones }.toSet())
        assertTrue(PassiveTree.nodes.all { it.x in 0..PassiveTree.WIDTH && it.y in 0..PassiveTree.HEIGHT })
    }
    @Test fun onePointForEachLevelUntilTheyRunOut() {
        assertEquals(0, PassiveTree.points(1, emptySet()))
        assertEquals(1, PassiveTree.points(2, emptySet()))
        assertEquals("Act 1 ends with less than half the tree", 15, PassiveTree.points(10, emptySet(), Favour.entries.count { it.gem == null }))
        assertEquals(PassiveTree.MAX_POINTS, PassiveTree.points(60, emptySet()))
        assertFalse(PassiveTree.canTake(1, emptySet(), "b_s1"))
        assertFalse("Not next to anything taken", PassiveTree.canTake(20, emptySet(), "b_s9"))
        assertTrue(PassiveTree.canTake(2, emptySet(), "b_s1"))
    }
    @Test fun keystonesComeAfterActOne() {
        val way = PassiveTree.builds.first().ids
        val key = way.first { id -> PassiveTree.nodes.first { it.id == id }.size == NodeSize.KEY }
        val before = way.takeWhile { it != key }.toSet()
        assertFalse(PassiveTree.canTake(PassiveTree.KEY_LEVEL - 1, before, key, 6))
        assertTrue(PassiveTree.canTake(PassiveTree.KEY_LEVEL, before, key, 6))
        assertEquals("One that is already held stays", 11, PassiveTree.clean(before + key).size)
    }
    @Test fun givingBackNeverCutsAPath() {
        val t = PassiveTree.take(9, PassiveTree.take(9, emptySet(), "b_s1"), "b_s2")
        assertEquals(setOf("b_s1", "b_s2"), t)
        assertFalse(PassiveTree.canGiveBack(t, "b_s1"))
        assertTrue(PassiveTree.canGiveBack(t, "b_s2"))
    }
    /** Every build on the list can be bought node by node in the order it is written, and has one keystone. */
    @Test fun theBuildsCanBeFollowed() {
        assertEquals(10, PassiveTree.builds.size)
        for (b in PassiveTree.builds) {
            var t = emptySet<String>()
            for (id in b.ids) { assertTrue("${b.name}: $id", PassiveTree.canTake(60, t, id)); t = t + id }
            assertEquals(b.name, 35, t.size)
            assertEquals(b.name, 1, PassiveTree.totals(t).keystones.size)
        }
        assertEquals("Every keystone has a way", Keystone.entries.size, PassiveTree.builds.map { PassiveTree.totals(it.ids.toSet()).keystones.first() }.toSet().size)
    }
    /** A way that names something that cannot be done is worse than no way. */
    @Test fun theBuildsUseEverythingAndNothingTwice() {
        for (b in PassiveTree.builds) {
            assertEquals(b.name, GemRules.MAX_SKILL_SLOTS, b.skills.map { it.first }.toSet().size)
            for ((k, l) in b.skills) { assertTrue(b.name, l.size <= GemRules.MAX_SUPPORTS); for (u in l) assertTrue("${b.name}: $k $u", GemRules.fits(k, u)) }
            val all = b.skills.flatMap { it.second } + b.quenchGem
            assertEquals("${b.name}: one support lies in one place", all.size, all.toSet().size)
            assertTrue(b.name, b.quenchGem in GemRules.FORM_FITS)
            assertEquals("${b.name}: one trait for each place on the body", EquipmentSlot.entries.toSet(), b.gear.map { it.slot }.toSet())
            assertEquals(EquipmentSlot.entries.size, b.gear.size)
            assertTrue(b.name, b.unique.unique && b.gear.none { it.unique } && b.dash.all { PassiveGems.fits("DASH", it) })
        }
        assertEquals("Every ability has a way", SkillGemId.entries.toSet(), PassiveTree.builds.flatMap { b -> b.skills.map { it.first } }.toSet())
        assertEquals("So has every pair of boots", TraitId.pool(4).filter { it.slot == EquipmentSlot.BOOTS }.toSet(), PassiveTree.builds.flatMap { it.gear }.filter { it.slot == EquipmentSlot.BOOTS }.toSet())
        assertTrue(PassiveTree.builds.any { it.form == QuenchForm.BLADESTORM })
    }
    @Test fun oneKeystoneAtATime() {
        val dice = Random(3)
        repeat(200) {
            var t = emptySet<String>()
            while (true) { t = t + (PassiveTree.nodes.map { it.id }.filter { PassiveTree.canTake(60, t, it) }.randomOrNull(dice) ?: break) }
            assertEquals(35, t.size)
            assertTrue(PassiveTree.totals(t).keystones.size <= 1)
        }
    }
    @Test fun anOldTreeGivesAllItsPointsBack() {
        val old = InventoryRepository.encodeLoadout(HeroLoadout(heroLevel = 9, passives = setOf("e1", "e6", "a1", "k2")))
        val back = InventoryRepository.decodeLoadout(old)
        assertEquals(emptySet<String>(), back.passives)
        assertEquals(8, PassiveTree.points(9, back.passives))
        val new = HeroLoadout(heroLevel = 9, passives = setOf("e_s1", "e_s2"))
        assertEquals(new.passives, InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(new)).passives)
        assertTrue(ArenaState.initial(new).player.maxHp > ArenaState.initial(HeroLoadout(heroLevel = 9)).player.maxHp)
    }

    // --- Blows ---

    @Test fun blows() {
        fun heat(t: TreeGain, vararg at: Pair<Float, Float>) = ArenaEngine.triggerCleave(arena(0f, t, *at)).player.heat
        assertEquals(TreeRules.ANVIL_HEAT, heat(tree(TreeSkill.BARE_ANVIL), .2f to 0f) - heat(none, .2f to 0f), .01f)
        assertEquals(0f, heat(tree(TreeSkill.BARE_ANVIL), .2f to 0f, .2f to .05f) - heat(none, .2f to 0f, .2f to .05f), .01f)

        val three = arrayOf(.3f to 0f, .3f to .05f, .3f to -.05f)
        assertTrue(ArenaEngine.triggerCleave(arena(0f, tree(TreeSkill.HOOKED_HEEL), *three)).enemies.all { it.knockVx < 0f })
        assertTrue(ArenaEngine.triggerCleave(arena(0f, tree(TreeSkill.HOOKED_HEEL), .3f to 0f)).enemies.all { it.knockVx > 0f })

        assertEquals(2, ArenaEngine.triggerCleave(arena(95f, tree(TreeSkill.TWICE_TURNED), .2f to 0f)).player.folds)
        assertEquals(1, ArenaEngine.triggerCleave(arena(95f, tree(TreeSkill.TWICE_TURNED), .2f to 0f, -.2f to 0f)).player.folds)

        fun white(t: TreeGain, x: Float) = ArenaEngine.triggerCleave(arena(95f, t, x to 0f)).lost()
        ratio(white(tree(TreeSkill.BACK_TEETH), .15f), white(none, .15f), TreeRules.TEETH_MORE)
        ratio(white(tree(TreeSkill.BACK_TEETH), .35f), white(none, .35f), 1f)
    }
    @Test fun millOfBlades() {
        val s = ArenaEngine.triggerCleave(arena(0f, tree(key = Keystone.MILL_OF_BLADES), .18f to 0f, -.18f to 0f, .38f to 0f))
        assertTrue(s.lost(1) > 0f && s.lost(2) > 0f)
        assertEquals("Too far for the short blades", 0f, s.lost(3), 0f)
        ratio(s.lost(1), ArenaEngine.triggerCleave(arena(0f, none, .18f to 0f)).lost(), TreeRules.MILL_POWER)
    }

    // --- Fire and Bolts ---

    @Test fun fireAndBolts() {
        fun bolt(t: TreeGain, heat: Float) = ArenaEngine.triggerBolt(arena(heat, t, .3f to 0f, .6f to 0f)).run(.7f)
        assertEquals(TreeRules.TOLL_HEAT, bolt(tree(TreeSkill.SPARK_TOLL), 0f).player.heat - bolt(none, 0f).player.heat, .01f)
        ratio(bolt(tree(TreeSkill.COPPER_TIPS), 70f).lost(1), bolt(none, 70f).lost(1), TreeRules.TIPS_MORE)
        ratio(bolt(tree(TreeSkill.COPPER_TIPS), 70f).lost(2), bolt(none, 70f).lost(2), 1f)

        fun wave(t: TreeGain, burning: Boolean) = ArenaEngine.triggerFlameWave(arena(0f, t, .3f to 0f).let { s -> if (!burning) s else s.copy(enemies = s.enemies.map { it.copy(burnTimer = 2f) }) }).player.heat
        assertEquals(TreeRules.KINDLING_HEAT, wave(tree(TreeSkill.DRY_KINDLING), true) - wave(none, true), .01f)
        assertEquals(0f, wave(tree(TreeSkill.DRY_KINDLING), false) - wave(none, false), .01f)

        fun side(t: TreeGain) = ArenaEngine.triggerFlameWave(arena(70f, t, .2f to 0f, .1f to .35f)).lost(2)
        assertEquals(0f, side(none), 0f)
        assertTrue(side(tree(TreeSkill.WIDE_FLUE)) > 0f)
    }
    @Test fun scatterRivetsAndSlowRoast() {
        val t = tree(key = Keystone.SCATTER_RIVETS)
        assertEquals(1 + TreeRules.RIVETS, ArenaEngine.triggerBolt(arena(0f, t, .3f to 0f)).projectiles.size)
        assertEquals("Stops at the first", 0f, ArenaEngine.triggerBolt(arena(70f, t, .3f to 0f, .6f to 0f)).run(.8f).lost(2), 0f)

        fun wave(x: TreeGain) = ArenaEngine.triggerFlameWave(arena(0f, x, .3f to 0f))
        val roast = wave(tree(key = Keystone.SLOW_ROAST))
        assertEquals(0f, roast.lost(), 0f)
        ratio(roast.enemies[0].burnPerSecond, wave(none).enemies[0].burnPerSecond, TreeRules.ROAST_BURN)
        assertTrue(roast.run(2f).lost() > 0f)
    }

    // --- Quench ---

    @Test fun quench() {
        val cooling = arena(40f, tree(TreeSkill.QUICK_DIP), .2f to 0f).let { it.copy(player = it.player.copy(cleaveCd = .5f, boltCd = .5f, flameCd = 2f)) }
        ArenaEngine.triggerQuench(cooling).player.let { assertEquals(0f, it.cleaveCd + it.boltCd + it.flameCd, 0f) }

        fun shell(t: TreeGain) = ArenaEngine.triggerQuench(arena(70f, t, .2f to 0f, type = ArenaEnemyType.BRUTE).let { s -> s.copy(enemies = s.enemies.map { it.copy(shell = true) }) })
        assertEquals(TreeRules.REBATE_HEAT, shell(tree(TreeSkill.HEAT_REBATE)).player.heat, .01f)
        assertEquals(0f, shell(none).player.heat, .01f)
        ratio(shell(tree(TreeSkill.CRACK_LINE)).lost(), shell(none).lost(), TreeRules.CRACK_MORE)

        val ladle = arena(95f, tree(TreeSkill.EMPTY_LADLE)).player
        ratio(TraitRules.quenchRadius(ladle), TraitRules.quenchRadius(ladle.copy(tree = none)), TreeRules.LADLE_WIDE)
        assertEquals(TraitRules.quenchRadius(ladle.copy(tree = none)), TraitRules.quenchRadius(ladle.copy(folds = 2)), .001f)
    }
    @Test fun quenchKeystones() {
        fun hit(k: Keystone?, heat: Float, vararg at: Pair<Float, Float>) = ArenaEngine.triggerQuench(arena(heat, tree(key = k), *at))
        ratio(hit(Keystone.ONE_GOOD_NAIL, 95f, .2f to 0f).lost(), hit(null, 95f, .2f to 0f).lost(), TreeRules.NAIL_ALONE)
        ratio(hit(Keystone.ONE_GOOD_NAIL, 95f, .2f to 0f, 0f to .2f).lost(), hit(null, 95f, .2f to 0f).lost(), TreeRules.NAIL_MORE_THAN_ONE)

        val trough = hit(Keystone.UNDERTOW_TROUGH, 70f, .3f to 0f)
        assertTrue(trough.enemies[0].knockVx < 0f)
        ratio(trough.lost(), hit(null, 70f, .3f to 0f).lost(), TreeRules.TROUGH_POWER)
        assertTrue(hit(Keystone.UNDERTOW_TROUGH, 95f, .3f to 0f).lost() <= 1f)

        assertEquals(TreeRules.BUCKET_HEAT, hit(Keystone.SHALLOW_BUCKET, 40f, .3f to 0f).player.heat, .01f)
        assertEquals(0, ArenaEngine.triggerCleave(arena(95f, tree(key = Keystone.SHALLOW_BUCKET), .2f to 0f)).player.folds)
    }
    @Test fun shutTheValve() {
        val s = arena(95f, tree(TreeSkill.STEAM_JACKET, key = Keystone.SHUT_THE_VALVE), .3f to 0f).let { it.copy(player = it.player.copy(hp = it.player.maxHp / 2)) }
        assertFalse(HeatRules.canQuench(s.player))
        assertEquals("Skills are free", 95f, ArenaEngine.triggerBolt(arena(95f, tree(key = Keystone.SHUT_THE_VALVE), .9f to 0f)).player.heat, .01f)
        assertEquals("Nothing yet", 0f, s.run(TreeRules.VALVE_SECONDS - .3f).lost(), 0f)
        val after = s.run(TreeRules.VALVE_SECONDS + .3f)
        ratio(after.lost(), ArenaEngine.triggerQuench(arena(95f, none, .3f to 0f)).lost(), TreeRules.VALVE_POWER)
        assertTrue("Steam Jacket heals", after.player.hp > s.player.hp + s.player.maxHp * .07f)
    }

    // --- Endurance ---

    @Test fun endurance() {
        val shot = ArenaProjectile(99L, false, .3f, 0f, -1f, 0f, 40f, 2f, .05f)
        fun shotAt(t: TreeGain, change: (ArenaPlayer) -> ArenaPlayer) = arena(50f, t, 3f to 3f).let { it.copy(player = change(it.player.copy(invulnTimer = 0f)), projectiles = listOf(shot)) }.let { s -> s.player.hp - s.run(.5f, safe = false).player.hp to s.run(.5f, safe = false).player.heat }
        val wait = { p: ArenaPlayer -> p.copy(dashCd = 3f) }
        ratio(shotAt(tree(TreeSkill.BRACED_BOOTS), wait).first, shotAt(none, wait).first, TreeRules.BOOTS_TAKES)
        val low = { p: ArenaPlayer -> p.copy(hp = p.maxHp * .45f) }
        assertEquals(50f, shotAt(tree(TreeSkill.LOW_APRON), low).second, .5f)
        assertEquals(50f - HeatRules.STOLEN_BY_SPELL, shotAt(none, low).second, .5f)
        assertEquals(1, TreeRules.foldsAfterHeavy(ArenaPlayer(folds = 4, tree = tree(TreeSkill.LAST_CREASE))))
        assertEquals(0, TreeRules.foldsAfterHeavy(ArenaPlayer(folds = 2, tree = tree(TreeSkill.LAST_CREASE))))
        assertEquals(0, TreeRules.foldsAfterHeavy(ArenaPlayer(folds = 4)))
    }

    // --- Speed and hordes ---

    @Test fun speedAndHordes() {
        fun walked(t: TreeGain, row: Int) = ArenaEngine.step(arena(0f, t, 3f to 3f, row = row), .04f, 1f, 0f).player.x
        ratio(walked(tree(TreeSkill.MARKET_FEET), 12), walked(none, 12), TreeRules.FEET_PACE)
        ratio(walked(tree(TreeSkill.MARKET_FEET), 3), walked(none, 3), 1f)

        val dash = arena(0f, tree(TreeSkill.HOT_CROSSING), 3f to 3f).let { it.copy(player = it.player.copy(dashTimer = .1f, invulnTimer = .3f), projectiles = listOf(ArenaProjectile(99L, false, .1f, 0f, 0f, 0f, 5f, 2f, .05f))) }
        assertEquals(TreeRules.CROSSING_HEAT, ArenaEngine.step(dash, .02f, 0f, 0f).player.heat, .5f)

        fun tenth(t: TreeGain, row: Int) = arena(0f, t, .3f to 0f, 3f to 3f, row = row).let { s -> s.copy(player = s.player.copy(dashCd = 2f), enemies = s.enemies.map { if (it.id == 1L) it.copy(hp = 0f) else it }) }.run(.04f).player.dashCd
        assertEquals(0f, tenth(tree(TreeSkill.OPEN_ROAD), 9), 0f)
        assertTrue(tenth(tree(TreeSkill.OPEN_ROAD), 5) > 1f)

        fun far(row: Int) = ArenaEngine.triggerCleave(arena(0f, tree(TreeSkill.BELL_RUNNER), .5f to 0f, row = row)).slashArcs[0].range
        ratio(far(10), far(0), TreeRules.BELL_REACH)

        fun kiln(row: Int) = ArenaEngine.triggerCleave(arena(0f, tree(key = Keystone.RUNNING_THE_KILN), .2f to 0f, row = row)).lost()
        val plain = ArenaEngine.triggerCleave(arena(0f, none, .2f to 0f)).lost()
        ratio(kiln(10), plain, TreeRules.KILN_RUNNING); ratio(kiln(0), plain, TreeRules.KILN_STILL)
    }
}

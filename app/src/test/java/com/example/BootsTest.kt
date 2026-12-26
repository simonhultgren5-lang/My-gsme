package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

/** Boots: the fifth place on the body, from Act 2 on. */
class BootsTest {
    private fun boots(t: TraitId? = null, kind: ItemKind = if (t == null) ItemKind.FINE else ItemKind.MARKED, q: Int = 0) = Item("b", EquipmentSlot.BOOTS, kind, t, q)
    private fun hero(vararg i: Item, enemies: List<ArenaEnemy> = emptyList()): ArenaState = ArenaState.initial(HeroLoadout(heroLevel = 12, equipped = i.associateBy { it.slot })).let { it.copy(enemies = enemies, player = it.player.copy(x = 0f, y = 0f)) }
    private fun foe(x: Float, y: Float) = ArenaEnemy(id = 7, type = ArenaEnemyType.BRUTE, x = x, y = y, hp = 1e6f, maxHp = 1e6f, damage = 10f, speed = 0f, awake = true)

    @Test fun nobody_finds_boots_in_act_one_and_everybody_does_later() {
        val r = Random(4)
        repeat(4000) { assertNotEquals(EquipmentSlot.BOOTS, LootRules.find(1, it % 2 == 0, r).slot) }
        assertTrue((0 until 400).count { LootRules.find(2, false, r).slot == EquipmentSlot.BOOTS } > 30)
        assertTrue(TraitId.pool(1).none { it.slot == EquipmentSlot.BOOTS })
    }

    @Test fun the_first_steel_of_act_two_is_a_pair_of_boots() {
        val z = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = 11, act = ActOneProgress(clearedZones = ActOneZone.entries.toSet()), foundTraits = TraitId.entries.toSet())), ActOneZone.WHITE_FORD)
        repeat(20) { assertEquals(EquipmentSlot.BOOTS, LootRules.steelDrop(z).slot) }
        val has = z.copy(backpack = listOf(boots()))
        assertTrue((0 until 60).any { LootRules.steelDrop(has).slot != EquipmentSlot.BOOTS })
        assertTrue((0 until 60).any { LootRules.steelDrop(z.copy(vault = listOf(listOf(boots())))).slot != EquipmentSlot.BOOTS })
    }

    @Test fun bram_sells_none_before_he_has_seen_some() {
        repeat(200) { n -> assertTrue(ShopRules.stock(9, TraitId.common.toSet(), emptyMap(), Random(n)).none { it.item.slot == EquipmentSlot.BOOTS }) }
        assertTrue((0 until 50).all { n -> ShopRules.stock(13, TraitId.pool(2).toSet(), emptyMap(), Random(n)).any { it.item.slot == EquipmentSlot.BOOTS } })
    }

    @Test fun better_boots_walk_faster_and_the_level_does_not_matter() {
        fun walked(s: ArenaState): Float { var t = s; repeat(60) { t = ArenaEngine.step(t, 1 / 60f, 1f, 0f) }; return t.player.x }
        assertEquals(1.04f, hero(boots()).player.moveSpeed / hero().player.moveSpeed, 0.001f)
        assertEquals(1.07f, hero(boots(q = 3)).player.moveSpeed / hero().player.moveSpeed, 0.001f)
        assertEquals(ItemRules.number(boots(), 1), ItemRules.number(boots(), 30))
        assertTrue(walked(hero(boots(q = 3))) > walked(hero()) * 1.04f)
    }

    @Test fun wet_soles_do_not_mind_mud_water_or_blows() {
        val plain = hero(boots()).copy(mires = listOf(Mire(1, 0f, 0f, 0.3f)))
        val wet = hero(boots(TraitId.WET_SOLES)).copy(mires = plain.mires)
        assertEquals(MireRules.SLOW, MireRules.pace(plain), 0f)
        assertEquals(1f, MireRules.pace(wet), 0f)
        fun striking(s: ArenaState): Float { val a = ArenaEngine.castSkill(s.copy(mires = emptyList()), SkillGemId.CLEAVE); return ArenaEngine.step(a, 1 / 60f, 1f, 0f).player.x }
        assertEquals(1f / 0.7f, striking(wet) / striking(plain), 0.02f)
    }

    @Test fun what_makes_fire_stronger_works_on_the_floor_too() {
        fun lost(more: Float): Float {
            var s = hero(enemies = listOf(foe(0.3f, 0f))).copy(pools = listOf(HeroPool(0.3f, 0f, 0.1f, 9f, 100f)))
            s = s.copy(player = s.player.copy(tree = s.player.tree.copy(burn = more)))
            return 1e6f - ArenaEngine.step(s, 0.5f, 0f, 0f).enemies.first().hp
        }
        assertTrue(lost(0f) > 0f)
        assertEquals(1.28f, lost(0.28f) / lost(0f), 0.03f)
    }

    @Test fun coal_walker_burns_whom_he_leaves_behind_and_not_himself() {
        var s = ArenaEngine.triggerDash(hero(boots(TraitId.COAL_WALKER), enemies = listOf(foe(0.1f, 0.05f))), 1f, 0f)
        repeat(20) { s = ArenaEngine.step(s, 1 / 60f, 0f, 0f) }
        assertTrue("${s.pools}", s.pools.size in 2..5 && s.pools.all { it.trail })
        val hp = s.player.hp
        repeat(60) { s = ArenaEngine.step(s, 1 / 60f, 0f, 0f) }
        assertTrue("${s.enemies.map { it.x to it.y to it.hp }} ${s.pools}", s.enemies.first().hp < 1e6f)
        repeat(160) { s = ArenaEngine.step(s, 1 / 60f, 0f, 0f) }
        assertTrue(s.pools.isEmpty())
        assertTrue(ArenaEngine.step(ArenaEngine.triggerDash(hero(boots()), 1f, 0f), 1 / 60f, 0f, 0f).pools.isEmpty())
        assertTrue(hp > 0f)
    }

    @Test fun last_step_only_answers_a_blow_that_is_about_to_land() {
        fun dash(tel: Float, heat: Float, living: Boolean = false, x: Float = 0.1f): ArenaPlayer {
            val e = foe(x, 0f).copy(telegraphTimer = tel, telegraphRadius = 0.3f)
            val s = hero(boots(TraitId.LAST_STEP, if (living) ItemKind.LIVING else ItemKind.MARKED), enemies = listOf(e))
            return ArenaEngine.triggerDash(s.copy(player = s.player.copy(heat = heat)), -1f, 0f).player
        }
        assertEquals("cold to red", HeatStage.RED, HeatRules.stage(dash(0.2f, 0f).heat))
        assertEquals("red to orange", HeatStage.ORANGE, HeatRules.stage(dash(0.2f, 30f).heat))
        assertEquals("orange to white", HeatStage.WHITE, HeatRules.stage(dash(0.2f, 65f).heat))
        assertEquals("white folds", 1, dash(0.2f, 95f).folds)
        assertEquals("too early", 0f, dash(0.8f, 0f).heat, 0f)
        assertEquals("out of reach", 0f, dash(0.2f, 0f, x = 0.6f).heat, 0f)
        assertTrue(dash(0.2f, 0f).dashCd > 0f)
        assertEquals("the living one is ready again", 0f, dash(0.2f, 0f, true).dashCd, 0f)
        val p = dash(0.2f, 0f)
        assertEquals(TraitRules.STEP_COOLDOWN, p.stepCd, 0f)
        assertFalse(TraitRules.atLastMoment(p, listOf(foe(0f, 0f).copy(telegraphTimer = 0.2f, telegraphRadius = 0.3f)), emptyList(), emptyList()))
    }

    @Test fun a_shot_that_flies_away_is_no_last_moment() {
        fun shot(vx: Float) = ArenaProjectile(3, false, -0.2f, 0f, vx, 0f, 5f, 2f, 0.05f)
        val p = hero(boots(TraitId.LAST_STEP)).player
        assertTrue(TraitRules.atLastMoment(p, emptyList(), listOf(shot(1f)), emptyList()))
        assertFalse(TraitRules.atLastMoment(p, emptyList(), listOf(shot(-1f)), emptyList()))
    }

    @Test fun every_look_has_a_name_and_only_legends_glow() {
        val r = Random(9)
        for (slot in EquipmentSlot.entries) assertTrue(ItemRules.looks.getValue(slot).size >= ItemRules.glows.getValue(slot))
        repeat(3000) {
            val i = LootRules.made(ItemKind.entries[it % 6], 3, r)
            assertTrue(i.name, i.name.isNotBlank())
            assertEquals(i.name, i.kind == ItemKind.LEGENDARY && i.trait != TraitId.SLEDGE_RHYTHM && i.also != TraitId.SLEDGE_RHYTHM, i.look == ItemRules.glows.getValue(i.slot))
            assertEquals(i.name, i.trait == TraitId.SLEDGE_RHYTHM || i.also == TraitId.SLEDGE_RHYTHM, i.slot == EquipmentSlot.WEAPON && ItemRules.arms(i) == 3)
        }
        for (slot in EquipmentSlot.entries) for (n in 1..ItemRules.looks.getValue(slot).size) assertTrue(java.io.File(System.getProperty("icons") ?: return, "${slot.name.lowercase()}_$n.webp").exists())
    }

    @Test fun boots_and_new_looks_survive_a_save() {
        val worn = listOf(boots(TraitId.COAL_WALKER).copy(look = 7), Item("w", EquipmentSlot.WEAPON, look = 9)).associateBy { it.slot }
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(hero().toLoadout().copy(equipped = worn)))
        assertEquals(worn.mapValues { (_, i) -> Triple(i.look, i.trait, i.name) }, back.equipped.mapValues { (_, i) -> Triple(i.look, i.trait, i.name) })
    }

    private fun uniqueBoots() = Item("u", EquipmentSlot.BOOTS, ItemKind.UNIQUE, TraitId.ANVIL_HEEL, 2)
    private fun stood(s: ArenaState, seconds: Float): ArenaState {
        var t = s
        repeat((seconds * 60f).toInt()) { t = ArenaEngine.step(t, 1 / 60f, 0f, 0f) }
        return t
    }

    @Test fun anvil_heel_slams_on_the_spot_after_standing_still_and_breaks_shells() {
        val brute = foe(0.2f, 0f).copy(shell = true)
        var s = stood(hero(uniqueBoots(), enemies = listOf(brute)), 1.05f)
        assertTrue(s.player.stillFor >= TraitRules.STILL_NEED)
        val x = s.player.x
        s = ArenaEngine.triggerDash(s, 1f, 0f)
        assertEquals("stays on the spot", x, s.player.x, 0.001f)
        assertEquals(0f, s.player.dashTimer, 0f)
        assertEquals(1, s.player.slams)
        assertFalse(s.enemies.first().shell)
        assertTrue(s.enemies.first().hp < 1e6f)
        s = ArenaEngine.step(s, 1 / 60f, 0f, 0f)
        assertEquals("the slam does not carry him", x, s.player.x, 0.001f)
    }

    @Test fun anvil_heel_does_not_slam_before_the_second_is_full_and_walking_clears_the_charge() {
        var s = stood(hero(uniqueBoots(), enemies = listOf(foe(0.2f, 0f).copy(shell = true))), 0.7f)
        s = ArenaEngine.triggerDash(s, 1f, 0f)
        assertEquals(0, s.player.slams)
        assertTrue(s.player.dashTimer > 0f)
        assertTrue(s.enemies.first().shell)
        s = stood(hero(uniqueBoots()), 1.05f)
        s = ArenaEngine.step(s, 1 / 60f, 1f, 0f)
        assertTrue(s.player.stillFor < TraitRules.STILL_NEED)
        s = ArenaEngine.triggerDash(s.copy(player = s.player.copy(dashCd = 0f, needStop = false)), 1f, 0f)
        assertEquals(0, s.player.slams)
        assertTrue(s.player.dashTimer > 0f)
    }

    @Test fun anvil_heel_cannot_dash_twice_without_stopping() {
        var s = ArenaEngine.triggerDash(hero(uniqueBoots()), 1f, 0f)
        repeat(20) { s = ArenaEngine.step(s, 1 / 60f, 1f, 0f) }
        s = s.copy(player = s.player.copy(dashCd = 0f))
        val again = ArenaEngine.triggerDash(s, 1f, 0f)
        assertEquals("still running", s.player.x, again.player.x, 0.001f)
        assertEquals(0f, again.player.dashTimer, 0f)
        s = stood(s, 0.25f)
        assertFalse(s.player.needStop)
        s = ArenaEngine.triggerDash(s, 1f, 0f)
        assertTrue(s.player.dashTimer > 0f)
    }

    private fun draftBoots() = Item("d", EquipmentSlot.BOOTS, ItemKind.UNIQUE, TraitId.BACKDRAFT_SABATONS, 2)

    @Test fun backdraft_leaps_back_and_fires_a_shockwave_from_where_he_stood() {
        val brute = foe(0.28f, 0f)
        var s = hero(draftBoots(), enemies = listOf(brute)).copy(player = hero(draftBoots()).player.copy(x = 0f, y = 0f, facingX = 1f, facingY = 0f, heat = 30f, critChance = 0f))
        s = s.copy(enemies = listOf(brute))
        s = ArenaEngine.triggerDash(s, 1f, 0f)
        assertEquals(1, s.player.drafts)
        assertTrue(s.player.dashDirX < 0f)
        assertEquals(1f, s.player.facingX, 0.001f)
        assertTrue(s.shocks.isNotEmpty())
        assertEquals(0f, s.shocks.first().x, 0.001f)
        assertEquals(0f, s.shocks.first().y, 0.001f)
        assertTrue(s.shocks.first().angle in -0.05f..0.05f)
        repeat(30) { s = ArenaEngine.step(s, 1 / 60f, 0f, 0f) }
        assertTrue("leapt back: ${s.player.x}", s.player.x < -0.2f)
        assertTrue("wave hit the brute: ${s.enemies.first().hp}", s.enemies.first().hp < 1e6f)
        assertEquals("the boots do not start the Shockwave wait", 0f, s.player.shockCd, 0f)
    }

    @Test fun backdraft_cannot_pass_through_an_enemy() {
        val wall = foe(-0.22f, 0f)
        var held = hero(draftBoots(), enemies = listOf(wall))
        held = ArenaEngine.triggerDash(held, 1f, 0f)
        repeat(20) { held = ArenaEngine.step(held, 1 / 60f, 0f, 0f) }
        assertTrue("stays on the near side: hero ${held.player.x} enemy ${held.enemies.first().x}", held.player.x > held.enemies.first().x)
        assertTrue("does not stand inside: ${hypot(held.player.x - held.enemies.first().x, held.player.y - held.enemies.first().y)}", hypot(held.player.x - held.enemies.first().x, held.player.y - held.enemies.first().y) >= TraitRules.bodyReach(held.enemies.first()) - 0.01f)
        var plain = hero(boots(), enemies = listOf(wall))
        plain = ArenaEngine.triggerDash(plain, -1f, 0f)
        repeat(20) { plain = ArenaEngine.step(plain, 1 / 60f, 0f, 0f) }
        assertTrue("plain Dash still passes: ${plain.player.x}", plain.player.x < -0.3f)
    }

    @Test fun backdraft_survives_a_save_and_an_old_save_still_opens() {
        val worn = mapOf(EquipmentSlot.BOOTS to draftBoots())
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(hero().toLoadout().copy(equipped = worn)))
        assertEquals(TraitId.BACKDRAFT_SABATONS, back.equipped.getValue(EquipmentSlot.BOOTS).trait)
        assertEquals(ItemKind.UNIQUE, back.equipped.getValue(EquipmentSlot.BOOTS).kind)
        assertNotNull(InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":12,"equipped":{"BOOTS":{"slot":"BOOTS","kind":"MARKED","trait":"COAL_WALKER"}}}""").equipped[EquipmentSlot.BOOTS])
    }

    @Test fun anvil_heel_survives_a_save_and_an_old_save_still_opens() {
        val worn = mapOf(EquipmentSlot.BOOTS to uniqueBoots())
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(hero().toLoadout().copy(equipped = worn)))
        assertEquals(TraitId.ANVIL_HEEL, back.equipped.getValue(EquipmentSlot.BOOTS).trait)
        assertEquals(ItemKind.UNIQUE, back.equipped.getValue(EquipmentSlot.BOOTS).kind)
        assertNotNull(InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":12,"equipped":{"BOOTS":{"slot":"BOOTS","kind":"MARKED","trait":"COAL_WALKER"}}}""").equipped[EquipmentSlot.BOOTS])
    }
}

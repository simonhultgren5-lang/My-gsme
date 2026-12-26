package com.example

import com.example.data.models.*
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class StatTest {
    private fun hero(level: Int = 10, vararg items: Item, tree: TreeGain = TreeGain()) =
        ArenaPlayer(level = level, tree = tree).withGear(items.associateBy { it.slot })

    private fun best(slot: EquipmentSlot, tier: Int, vararg want: StatId) =
        Item("$slot", slot, ItemKind.LIVING, TraitId.entries.first { it.slot == slot }, 3, lines = want.map { StatLine(it, tier, it.range(tier).last) })

    @Test
    fun `lines stay in their range, fit the slot and never repeat a stat`() {
        val dice = Random(4)
        repeat(4000) { n ->
            val kind = if (n % 3 == 0) ItemKind.LIVING else ItemKind.MARKED
            val item = LootRules.roll(TraitId.entries.random(dice), kind, dice, 1 + n % 3)
            assertEquals(StatRules.linesFor(kind), item.lines.size)
            assertEquals(item.lines.size, item.lines.map { it.stat }.toSet().size)
            item.lines.forEach { assertTrue(it.roll in it.stat.range(it.tier)); assertTrue(it.stat in StatRules.pools.getValue(item.slot)) }
        }
    }

    @Test
    fun `a perfect line is rare in every range`() {
        val dice = Random(9)
        for (stat in StatId.entries) for (tier in 1..3) {
            val share = (1..20_000).count { StatRules.rollLine(stat, tier, dice).perfect } / 20_000f
            assertTrue("$stat $tier: $share", share in 0.022f..0.038f)
        }
    }

    @Test
    fun `lines survive saving, and items from before stats get the same lines each time`() {
        val worn = LootRules.roll(TraitId.COLD_BITE, ItemKind.LIVING, Random(1), 2)
        val s = ArenaState.initial().copy(equipped = mapOf(EquipmentSlot.WEAPON to worn), backpack = listOf(LootRules.roll(TraitId.BOIL_OVER)))
        val raw = InventoryRepository.encodeLoadout(s.toLoadout())
        val back = InventoryRepository.decodeLoadout(raw)
        assertEquals(worn, back.equipped[EquipmentSlot.WEAPON])
        assertEquals(s.backpack, back.backpack)
        val old = raw.replace("\"lines\"", "\"gone\"")
        val one = InventoryRepository.decodeLoadout(old).equipped.getValue(EquipmentSlot.WEAPON)
        assertEquals(3, one.lines.size)
        assertEquals(one, InventoryRepository.decodeLoadout(old).equipped[EquipmentSlot.WEAPON])
    }

    @Test
    fun `Hilda keeps the lines`() {
        val item = LootRules.roll(TraitId.COLD_BITE, random = Random(2))
        assertEquals(item.lines, ShopRules.stronger(item).lines)
        assertEquals(item.lines, ShopRules.withTrait(item, ShopRules.otherTraits(item).first()).lines)
        val plain = ItemRules.plainWeapon()
        val marked = ShopRules.withTrait(plain, TraitId.COLD_BITE)
        assertEquals("A marked item has two lines", 2, marked.lines.size)
        assertEquals(plain.lines.first(), marked.lines.first())
    }

    @Test
    fun `each stat does what it says`() {
        val none = hero()
        val strong = hero(10, best(EquipmentSlot.WEAPON, 1, StatId.STRENGTH, StatId.FOCUS, StatId.CRIT))
        val bare = hero(10, best(EquipmentSlot.WEAPON, 1))
        assertTrue(strong.heroDamage > bare.heroDamage && strong.spellPower > bare.spellPower && strong.critChance > bare.critChance)
        val tough = none.copy(stats = none.stats.copy(resistance = 0.2f))
        assertEquals(0.8f, TreeRules.takes(tough), 0.001f)
        assertEquals("The place takes some away", 0.9f, TreeRules.takes(tough.copy(pressure = 0.1f)), 0.001f)
        assertEquals("Below zero it hurts more", 1.3f, TreeRules.takes(none.copy(pressure = 0.3f)), 0.001f)
        assertEquals(1f - StatRules.MAX_RESISTANCE, TreeRules.takes(none.copy(stats = none.stats.copy(resistance = 5f))), 0.001f)
        assertEquals(StatRules.MAX_COOLDOWN, StatRules.cooldownCut(HeroStats(focus = 9999f)), 0.001f)
    }

    @Test
    fun `leech heals only while blows land`() {
        val foe = ArenaEnemy(1, ArenaEnemyType.BRUTE, 0.9f, 0.9f, 9999f, 9999f, 0f, 0f, attackCd = 99f)
        val base = ArenaState.initial().let { s -> s.copy(enemies = listOf(foe), player = s.player.copy(hp = 50f, stats = s.player.stats.copy(leech = 0.01f))) }
        fun after(hot: Boolean): Float {
            var s = if (hot) base.copy(player = base.player.copy(leechTimer = 1f)) else base
            repeat(20) { s = ArenaEngine.step(s, 0.05f, 0f, 0f) }
            return s.player.hp
        }
        assertEquals(50f, after(false), 0.01f)
        assertEquals(50f + base.player.maxHp * 0.01f, after(true), base.player.maxHp * 0.0012f)
    }

    @Test
    fun `the best gear helps but does not break the game`() {
        val gear = arrayOf(best(EquipmentSlot.WEAPON, 2, StatId.STRENGTH, StatId.CRIT, StatId.HEAT), best(EquipmentSlot.GLOVES, 2, StatId.STRENGTH, StatId.CRIT, StatId.LEECH),
            best(EquipmentSlot.CUIRASS, 2, StatId.STRENGTH, StatId.STAMINA, StatId.RESISTANCE), best(EquipmentSlot.AMULET, 2, StatId.HEAT, StatId.STAMINA, StatId.RESISTANCE))
        fun power(p: ArenaPlayer) = (p.heroDamage + p.weaponMaxDamage) * (1f + p.critChance * (p.critMultiplier - 1f))
        val more = power(hero(10, *gear)) / power(hero(10, *gear.map { it.copy(lines = emptyList()) }.toTypedArray()))
        assertTrue("$more", more in 1.1f..1.3f)
    }

    @Test
    fun `enemies never get weaker with their level`() {
        for (l in 1..99) {
            assertTrue("life $l", LootBalanceConfig.enemyHpScale(l + 1) > LootBalanceConfig.enemyHpScale(l))
            assertTrue("blows $l", LootBalanceConfig.enemyDamageScale(l + 1) > LootBalanceConfig.enemyDamageScale(l))
        }
    }

    @Test
    fun theBestLinesDropOnTheLastForgeStepsAndBramSellsTheActHeIsIn() {
        assertEquals(1, LootRules.tier(1))
        assertEquals(2, LootRules.tier(2))
        assertEquals(2, LootRules.tier(LootRules.act(8)))
        assertEquals(StatRules.TOP_TIER, LootRules.tier(LootRules.act(9)))
        assertEquals(StatRules.TOP_TIER, LootRules.tier(LootRules.act(12)))
        val act1 = ActOneProgress(clearedZones = setOf(ActOneZone.ASHFORD_FIELDS))
        val act2 = ActOneProgress(clearedZones = ActOneZone.entries.filter { it.act == 1 }.toSet())
        assertEquals(1, LootRules.campaign(act1))
        assertEquals(2, LootRules.campaign(act2))
        repeat(40) { n ->
            assertTrue(ShopRules.stock(9, TraitId.common.toSet(), emptyMap(), Random(n), LootRules.campaign(act1)).all { g -> g.item.lines.all { it.tier == 1 } })
            assertTrue(ShopRules.stock(14, TraitId.pool(2).toSet(), emptyMap(), Random(n), LootRules.campaign(act2)).all { g -> g.item.lines.all { it.tier == 2 } })
            assertTrue(LootRules.find(1, true, Random(n)).lines.all { it.tier == 1 })
            assertTrue(LootRules.find(2, true, Random(n)).lines.all { it.tier == 2 })
            assertTrue(LootRules.find(LootRules.act(8), true, Random(n)).lines.all { it.tier == 2 })
            assertTrue(LootRules.find(LootRules.act(9), true, Random(n)).lines.all { it.tier == StatRules.TOP_TIER })
            assertTrue(LootRules.greatPair(emptySet(), LootRules.act(12), 9, Random(n)).all { c -> c.item.lines.all { it.tier == StatRules.TOP_TIER } })
            assertTrue(FiringRules.livingPair(emptySet(), LootRules.act(9), Random(n)).all { c -> c.item.lines.all { it.tier == StatRules.TOP_TIER } })
            assertTrue(FiringRules.livingPair(emptySet(), LootRules.act(8), Random(n)).all { c -> c.item.lines.all { it.tier == 2 } })
        }
        assertFalse(InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":13}""").hingeGiven)
    }

    @Test
    fun `every zone asks for more resistance, and the forge for the most`() {
        val zones = ActOneZone.entries.map { ActOneRules.pressure(it, null) }
        assertEquals(zones.sorted(), zones)
        fun step(n: Int) = ActOneRules.pressure(ActOneZone.OLD_MINE, Firing(n, ActOneZone.OLD_MINE, emptySet(), FiringPrize.entries.first()))
        assertTrue(step(1) > ActOneRules.pressure(ActOneZone.FORGE_DEPTHS, null) && step(12) > step(1) && step(12) <= 0.5f)
    }
}

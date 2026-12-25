package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShopTest {

    private val blade = StatRules.aged(Item("blade", EquipmentSlot.WEAPON, ItemKind.MARKED, TraitId.COLD_BITE, 1, 2))
    private val vest = StatRules.aged(Item("vest", EquipmentSlot.CUIRASS, ItemKind.LIVING, TraitId.BOIL_OVER, 3, 1, locked = true))

    private fun village(shards: Int = 1000, zones: Int = 2): ArenaState = ArenaState.initial(
        HeroLoadout(
            backpack = listOf(vest), equipped = mapOf(EquipmentSlot.WEAPON to blade), heroLevel = 6, shards = shards,
            act = ActOneProgress(clearedZones = ActOneZone.entries.take(zones).toSet()),
            foundTraits = setOf(TraitId.COLD_BITE, TraitId.BOIL_OVER),
            stock = ShopRules.stock(6, setOf(TraitId.COLD_BITE, TraitId.BOIL_OVER), mapOf(EquipmentSlot.WEAPON to blade), Random(1))
        )
    )

    private fun reload(s: ArenaState) = ArenaState.initial(InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout())))

    @Test
    fun theStockHasOneThingForEachSlotAndOneSpecial() {
        repeat(300) { seed ->
            val r = Random(seed)
            val found = TraitId.common.filter { r.nextBoolean() }.toSet()
            val worn = found.groupBy { it.slot }.mapValues { LootRules.roll(it.value.random(r), random = r) }
            val level = 1 + r.nextInt(10)
            val stock = ShopRules.stock(level, found, worn, r)
            assertEquals(EquipmentSlot.entries.toSet() - EquipmentSlot.BOOTS, stock.map { it.item.slot }.toSet())
            assertEquals(4, stock.size)
            val star = stock.single { it.special }
            assertEquals(ItemRules.MAX_QUALITY, star.item.quality)
            if (found.size < TraitId.common.size) assertFalse(star.item.trait in found)
            assertTrue(stock.none { it.item.living })
            // Another trait than the one he wears, when there is one
            assertTrue(stock.filter { !it.special && it.item.trait in worn.values.map { w -> w.trait } }.all { g -> TraitId.common.count { it.slot == g.item.slot } == 1 })
            assertTrue(stock.filter { !it.special }.all { it.item.quality in (if (level < 6) 0..1 else 1..2) && it.price < star.price })
        }
    }

    @Test
    fun buyingTakesTheShardsAndTheItemOnce() {
        val s = village()
        val goods = s.stock[1]
        val got = ArenaEngine.buyItem(s, goods.item.id)
        assertEquals(s.shards - goods.price, got.shards)
        assertEquals(listOf(goods.item, vest), got.backpack)
        assertEquals(s.stock - goods, got.stock)
        assertTrue(goods.item.trait in got.foundTraits)
        assertSame("A second tap", got, ArenaEngine.buyItem(got, goods.item.id))
        // Closing the page right after brings back neither the shards nor the goods
        val back = reload(got)
        assertEquals(got.toLoadout(), back.toLoadout())
        assertSame(back, ArenaEngine.buyItem(back, goods.item.id))
    }

    @Test
    fun sellingPaysTheMeltValueAndNeverALockedItem() {
        val s = village()
        assertSame("Locked", s, ArenaEngine.sellItem(s, "vest"))
        assertSame("Worn", s, ArenaEngine.sellItem(s, "blade"))
        val sold = ArenaEngine.sellItem(ArenaEngine.toggleLock(s, "vest"), "vest")
        assertTrue(sold.backpack.isEmpty())
        assertEquals(s.shards + s.backpack.single().kind.melt, sold.shards)
        assertSame("A second tap", sold, ArenaEngine.sellItem(sold, "vest"))
        assertTrue("Buying to sell never pays", s.stock.all { it.price > ItemRules.MELT_SHARDS })
    }

    @Test
    fun hildaRaisesStrengthOneStepAtATimeUpToTheCap() {
        var s = village(shards = 100_000)
        val before = s.player.weaponMaxDamage
        for (step in 2..ShopRules.MAX_STEP) {
            val price = ShopRules.stepPrice(s.equipped.getValue(EquipmentSlot.WEAPON))!!
            val next = ArenaEngine.strengthenItem(s, "blade", step)
            assertEquals(s.shards - price, next.shards)
            assertEquals(blade.copy(quality = step), next.equipped[EquipmentSlot.WEAPON])
            assertTrue(ItemRules.number(next.equipped[EquipmentSlot.WEAPON], 6) > ItemRules.number(s.equipped[EquipmentSlot.WEAPON], 6))
            assertSame("A second tap", next, ArenaEngine.strengthenItem(next, "blade", step))
            s = next
        }
        assertNull(ShopRules.stepPrice(s.equipped.getValue(EquipmentSlot.WEAPON)))
        assertSame(s, ArenaEngine.strengthenItem(s, "blade", ShopRules.MAX_STEP + 1))
        assertTrue("The worn weapon counts at once", s.player.weaponMaxDamage > before)
        assertEquals("The cap survives a save", s.toLoadout(), reload(s).toLoadout())
    }

    @Test
    fun hildaChangesATraitAndKeepsTheRest() {
        val s = village().copy(foundTraits = TraitId.entries.toSet())
        val sledge = ArenaEngine.changeTrait(s, "blade", TraitId.SLEDGE_RHYTHM)
        assertEquals(blade.copy(trait = TraitId.SLEDGE_RHYTHM, look = 3), sledge.equipped[EquipmentSlot.WEAPON])
        assertEquals(s.shards - ShopRules.TRAIT_PRICE, sledge.shards)
        assertEquals(setOf(TraitId.SLEDGE_RHYTHM), sledge.player.traits.keys)
        assertTrue(TraitId.SLEDGE_RHYTHM in sledge.foundTraits)
        assertSame("A second tap", sledge, ArenaEngine.changeTrait(sledge, "blade", TraitId.SLEDGE_RHYTHM))
        val unseen = village().copy(foundTraits = setOf(TraitId.COLD_BITE))
        assertSame("Never found", unseen, ArenaEngine.changeTrait(unseen, "blade", TraitId.SLEDGE_RHYTHM))
        assertSame("Wrong slot", s, ArenaEngine.changeTrait(s, "blade", TraitId.FLINT_STEP))
        // In the bag, Living and locked: all of it stays
        val bag = ArenaEngine.changeTrait(s, "vest", TraitId.HELD_BREATH)
        assertEquals(listOf(vest.copy(trait = TraitId.HELD_BREATH)), bag.backpack)
        // A Plain item may get either trait of its slot
        val plain = ItemRules.plainWeapon()
        assertEquals(listOf(TraitId.COLD_BITE, TraitId.SLEDGE_RHYTHM, TraitId.SLAG_EDGE), ShopRules.otherTraits(plain))
        assertEquals(ItemKind.MARKED, ShopRules.withTrait(plain, TraitId.COLD_BITE).kind)
        assertEquals(bag.toLoadout(), reload(bag).toLoadout())
    }

    @Test
    fun nothingHappensWithoutEnoughShardsOrOutsideTheVillage() {
        val s = village().copy(foundTraits = TraitId.entries.toSet())
        fun tries(at: ArenaState) = listOf(
            ArenaEngine.buyItem(at, at.stock[0].item.id),
            ArenaEngine.strengthenItem(at, "blade", 2),
            ArenaEngine.changeTrait(at, "blade", TraitId.SLEDGE_RHYTHM)
        )
        val step = ShopRules.stepPrice(blade)!!
        tries(s.copy(shards = 0)).forEach { assertEquals(0, it.shards) }
        val short = s.copy(shards = step - 1)
        tries(short).forEach { assertSame(short, it) }
        val exact = s.copy(shards = step)
        assertEquals(0, ArenaEngine.strengthenItem(exact, "blade", 2).shards)
        // Hilda is still in the mine, or Bram has not come back
        village(zones = 1).let { assertSame(it, ArenaEngine.strengthenItem(it, "blade", 2)) }
        village(zones = 0).let { assertSame(it, ArenaEngine.buyItem(it, it.stock[0].item.id)) }
        // In a zone
        val out = ArenaEngine.startZone(s, ActOneZone.OLD_MINE)
        assertEquals("The stock comes along", s.stock, out.stock)
        (tries(out) + ArenaEngine.sellItem(ArenaEngine.toggleLock(out, "vest"), "vest").let { it.copy(backpack = out.backpack) })
            .forEach { assertEquals(out.shards, it.shards) }
    }

    @Test
    fun aClearedZoneBringsNewGoodsAndLeavingOneDoesNot() {
        val s = village()
        val left = ArenaEngine.startZone(s, ActOneZone.OLD_MINE)
        assertEquals(s.stock, ArenaState.initial(left.toLoadout()).stock)
        val won = ArenaEngine.step(left.copy(enemies = left.enemies.map { it.copy(hp = 0f) }), 0.02f, 0f, 0f)
        assertEquals(ArenaPhase.VICTORY, won.phase)
        assertEquals(4, won.stock.size)
        assertTrue(won.stock.none { it.item.id in s.stock.map { g -> g.item.id } })
    }

    @Test
    fun aSaveFromBeforeTheShopOpensAndLoadingAgainShowsTheSameGoods() {
        val old = """{"v":2,"characterLevel":4,"shards":77,"found":["COLD_BITE"],"equipped":{"WEAPON":{"id":"w","slot":"WEAPON","kind":"MARKED","trait":"COLD_BITE","quality":3,"look":1}},"act1":{"zones":["ASHFORD_FIELDS"],"accepted":[],"done":[],"services":[]}}"""
        fun goods() = InventoryRepository.decodeLoadout(old).stock.map { Triple(it.item.trait, it.item.quality, it.special) }
        assertEquals(4, goods().size)
        assertEquals(goods(), goods())
        val s = InventoryRepository.decodeLoadout(old)
        assertEquals(77, s.shards)
        assertEquals(3, s.equipped.getValue(EquipmentSlot.WEAPON).quality)
        // Sold out stays sold out
        assertTrue(reload(ArenaState.initial(s.copy(stock = emptyList()))).stock.isEmpty())
        // A hero who has not cleared the first zone has no shop
        assertTrue(InventoryRepository.decodeLoadout("{}").stock.isEmpty())
        // Goods this version cannot read are left out, and pay nothing
        val broken = InventoryRepository.decodeLoadout("""{"v":2,"shards":5,"stock":[{"slot":"BOOTS","kind":"MARKED","special":true}],"act1":{"zones":["ASHFORD_FIELDS"]}}""")
        assertTrue(broken.stock.isEmpty() && broken.shards == 5)
    }

    /** What a zone holds on average: piles, side chests and the one or two items that melt. */
    private fun income(zone: ActOneZone): Double = List(40) {
        val act = ActOneProgress(clearedZones = ActOneZone.entries.toSet())
        val s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = zone.levels.last, act = act, foundTraits = TraitId.entries.toSet())), zone)
        s.enemies.sumOf { LootRules.pile(it) } + s.chests.size * LootRules.CHEST_SHARDS + ItemRules.MELT_SHARDS
    }.average()

    @Test
    fun aZonePaysForAboutOneMeaningfulThing() {
        val dear = listOf(ShopRules.TRAIT_PRICE, ShopRules.price(blade, false), ShopRules.stepPrice(blade.copy(quality = 3))!!)
        ActOneZone.entries.forEach { zone ->
            val again = income(zone)
            val quest = ActOneQuest.entries.first { it.zone == zone }
            val first = again + zone.firstClearReward.shards + quest.reward.shards
            println("INCOME ${zone.name} again ${again.toInt()} first ${first.toInt()}")
            assertTrue("$zone again $again", dear.all { it <= again * 1.5 && it * 2.2 >= again })
            assertTrue("$zone first $first", dear.all { it <= first })
        }
    }
}

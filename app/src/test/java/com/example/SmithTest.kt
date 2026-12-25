package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SmithTest {
    private val mine = ActOneProgress(setOf(ActOneZone.ASHFORD_FIELDS, ActOneZone.OLD_MINE))
    private val late = ActOneProgress(mine.clearedZones + ActOneZone.BURNED_VILLAGE)
    private fun plain() = Item("p", EquipmentSlot.WEAPON, ItemKind.PLAIN, lines = listOf(StatLine(StatId.STRENGTH, 1, 4)))
    private fun hero(act: ActOneProgress, stones: Int = 1, marks: Int = 1) =
        ArenaState.initial(HeroLoadout(heroLevel = 6, act = act, backpack = listOf(plain()), whetstones = stones, marks = marks))

    @Test fun aWhetstoneGivesACommonItemOneMoreStat() {
        val s = hero(mine)
        val made = ArenaEngine.useWhetstone(s, "p")
        val item = made.backpack.single()
        assertEquals(ItemKind.FINE, item.kind)
        assertEquals(2, item.lines.size)
        assertEquals(StatLine(StatId.STRENGTH, 1, 4), item.lines.first())
        assertEquals(0, made.whetstones)
        assertEquals(made, ArenaEngine.useWhetstone(made, "p"))
    }

    @Test fun aMarkNeverRollsTheHighestAndTheHeroMayKeepTheOldLine() {
        MobBrain.dice = Random(3)
        val s = hero(late)
        val offered = ArenaEngine.offerMark(s, "p", 0)
        val offer = offered.markOffer!!
        assertEquals(0, offered.marks)
        assertTrue(offer.roll < StatId.STRENGTH.range(1).last)
        assertEquals(4, offered.backpack.single().lines.single().roll)
        val kept = ArenaEngine.chooseMark(offered, false)
        assertEquals(4, kept.backpack.single().lines.single().roll)
        assertNull(kept.markOffer)
        val taken = ArenaEngine.chooseMark(offered, true)
        assertEquals(offer.roll, taken.backpack.single().lines.single().roll)
        MobBrain.dice = Random.Default
    }

    @Test fun anOldSaveHasNoStonesAndKeepsThemWhenTheyAreSaved() {
        assertEquals(0, InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":6}""").whetstones)
        assertEquals(0, InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":6}""").marks)
        val s = hero(late, 2, 3).copy(markOffer = MarkOffer("p", 0, 5))
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout()))
        assertEquals(2, back.whetstones)
        assertEquals(3, back.marks)
        assertEquals(MarkOffer("p", 0, 5), back.markOffer)
    }

    @Test fun meltingCanLeaveAWhetstoneAndTheFirstMineGivesOne() {
        MobBrain.dice = Random(1)
        var stones = 0
        repeat(400) {
            val s = hero(mine, 0, 0)
            stones += ArenaEngine.meltItem(s, "p").whetstones
        }
        assertTrue("melts left $stones whetstones", stones in 10..60)
        MobBrain.dice = Random.Default
        assertFalse(SmithRules.markOpen(mine))
        assertTrue(SmithRules.markOpen(late))
        assertNull(SmithRules.whetted(plain().copy(kind = ItemKind.FINE, lines = plain().lines + StatLine(StatId.FOCUS, 1, 4))))
    }

    @Test fun theNumbersOfTheTwoStones() {
        MobBrain.dice = Random(11)
        var stones = 0
        var marks = 0
        repeat(1000) {
            val lateMelt = ArenaEngine.meltItem(hero(late, 0, 0), "p")
            stones += lateMelt.whetstones
            marks += lateMelt.marks
        }
        var better = 0
        var worse = 0
        var same = 0
        repeat(400) {
            val line = StatLine(StatId.STRENGTH, 1, 5)
            val roll = SmithRules.rolled(line, Random(it)).roll
            if (roll > line.roll) better++ else if (roll < line.roll) worse++ else same++
            assertTrue(roll < StatId.STRENGTH.range(1).last)
        }
        val worn = mapOf(
            EquipmentSlot.WEAPON to Item("w", EquipmentSlot.WEAPON, lines = listOf(StatLine(StatId.STRENGTH, 1, 5))),
            EquipmentSlot.GLOVES to Item("g", EquipmentSlot.GLOVES, lines = listOf(StatLine(StatId.STRENGTH, 1, 5))),
            EquipmentSlot.CUIRASS to Item("c", EquipmentSlot.CUIRASS, lines = listOf(StatLine(StatId.STAMINA, 1, 5))),
            EquipmentSlot.AMULET to Item("a", EquipmentSlot.AMULET, lines = listOf(StatLine(StatId.FOCUS, 1, 5)))
        )
        var s = ArenaState.initial(HeroLoadout(heroLevel = 6, act = mine, equipped = worn, whetstones = 4))
        val life0 = s.player.maxHp
        val str0 = s.player.stats.strength
        val foc0 = s.player.stats.focus
        for (id in listOf("w", "g", "c", "a")) s = ArenaEngine.useWhetstone(s, id)
        println("SMITH melts 1000: whetstones $stones, marks $marks. Mark on Strength 5: better $better, worse $worse, same $same. Four commons whetted: life ${life0.toInt()} to ${s.player.maxHp.toInt()}, Strength ${str0.toInt()} to ${s.player.stats.strength.toInt()}, Focus ${foc0.toInt()} to ${s.player.stats.focus.toInt()}")
        assertEquals(0, s.whetstones)
        assertTrue(s.equipped.values.all { it.kind == ItemKind.FINE && it.lines.size == 2 })
        MobBrain.dice = Random.Default
    }

    /** Found when the work was read: an offer on an item that was sold locked both stones for good. */
    @Test fun anOfferDiesWithItsItem() {
        val offered = ArenaEngine.offerMark(hero(late, 1, 2), "p", 0)
        val other = plain().copy(id = "q")
        val gone = offered.copy(backpack = listOf(other))
        assertNull(ArenaEngine.openOffer(gone))
        assertEquals(2, ArenaEngine.useWhetstone(gone, "q").backpack.single().lines.size)
        assertEquals("q", ArenaEngine.offerMark(gone, "q", 0).markOffer!!.itemId)
        assertEquals("While it waits, nothing else is started", offered, ArenaEngine.offerMark(offered, "p", 0))
    }

    @Test fun whoWalkedThereBeforeGetsTheSameTwoGifts() {
        fun saved(s: ArenaState) = org.json.JSONObject(InventoryRepository.encodeLoadout(s.toLoadout())).also { it.remove("whetstones"); it.remove("marks") }.toString()
        val old = InventoryRepository.decodeLoadout(saved(hero(late, 0, 0)))
        assertEquals(1 to 1, old.whetstones to old.marks)
        val used = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(hero(late, 0, 0).toLoadout()))
        assertEquals("Only once", 0 to 0, used.whetstones to used.marks)
    }
}

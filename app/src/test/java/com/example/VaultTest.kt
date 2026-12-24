package com.example

import com.example.data.models.*
import com.example.data.repository.InventoryRepository
import org.junit.Assert.*
import org.junit.Test

class VaultTest {
    private fun things(n: Int, from: Int = 0) = List(n) { Item("t${it + from}", EquipmentSlot.GLOVES, ItemKind.PLAIN, null, 1, 1) }
    private fun state(n: Int) = ArenaState.initial().copy(backpack = things(n))

    @Test fun thingsGoToTheShelfAndBack() {
        var s = VaultRules.store(state(3), "t1", 2)
        assertEquals(listOf("t0", "t2"), s.backpack.map { it.id }); assertEquals(listOf("t1"), s.vault[2].map { it.id })
        s = VaultRules.move(s, "t1", 0); assertEquals(1, s.vault[0].size); assertEquals(0, s.vault[2].size)
        s = VaultRules.fetch(s, "t1"); assertEquals(3, s.backpack.size); assertEquals(0, s.vault.flatten().size)
        assertSame(s, VaultRules.store(s, "nothing", 0)); assertSame(s, VaultRules.store(s, "t1", 9))
    }

    @Test fun aFullShelfOrBagTakesNoMore() {
        val s = VaultRules.storeAll(state(40), 1).copy(backpack = things(40, 100))
        assertEquals(40, s.vault[1].size)
        assertSame(s, VaultRules.store(s, "t100", 1)); assertSame(s, VaultRules.fetch(s, "t3"))
        assertEquals(40, VaultRules.storeAll(s, 1).backpack.size)
    }

    @Test fun nothingIsEverLostWhenTheBagIsFull() {
        for (n in listOf(39, 41, 90, 300)) {
            val (bag, vault) = VaultRules.settle(things(n), emptyList())
            assertEquals(n, bag.size + vault.flatten().size); assertEquals(n, (bag + vault.flatten()).map { it.id }.toSet().size)
            assertTrue(vault.all { it.size <= VaultRules.PLACES })
        }
    }

    @Test fun theVaultIsSavedAndOldSavesOpen() {
        val s = VaultRules.store(state(45), "t0", 3)
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout()))
        assertEquals(listOf("t0"), back.vault[3].map { it.id })
        val home = ArenaState.initial(back)
        assertEquals(VaultRules.BAG, home.backpack.size); assertEquals(45, home.backpack.size + home.vault.flatten().size)
        val old = InventoryRepository.encodeLoadout(state(2).toLoadout()).replace(Regex("\"vault\":\\[[^\\]]*\\],?"), "")
        assertEquals(2, InventoryRepository.decodeLoadout(old).backpack.size)
    }
}

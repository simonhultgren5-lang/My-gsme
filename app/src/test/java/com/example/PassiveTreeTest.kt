package com.example

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.example.data.models.*
import org.junit.Assert.*
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PassiveTreeTest {
    @Test fun everyNodeCanBeReached() {
        assertEquals(PassiveTree.nodes.size - 1, PassiveTree.clean(PassiveTree.nodes.map { it.id }.toSet()).size)
        assertEquals(PassiveTree.nodes.size, PassiveTree.nodes.map { it.id }.toSet().size)
    }
    @Test fun onePointPerLevelAndOnlyNextToATakenNode() {
        assertEquals(0, PassiveTree.points(1, emptySet()))
        assertFalse(PassiveTree.canTake(1, emptySet(), "e1"))
        assertFalse(PassiveTree.canTake(5, emptySet(), "e9"))
        val t = PassiveTree.take(2, emptySet(), "e1")
        assertEquals(setOf("e1"), t)
        assertFalse(PassiveTree.canTake(2, t, "e2"))
        assertTrue(PassiveTree.canTake(3, t, "e2"))
    }
    @Test fun givingBackNeverCutsAPath() {
        val t = setOf("e1", "e2")
        assertFalse(PassiveTree.canGiveBack(t, "e1"))
        assertTrue(PassiveTree.canGiveBack(t, "e2"))
    }
    @Test fun gainsAddUpAndKeystonesThatClashAreRefused() {
        val t = setOf("e1", "e6", "e8", "e9", "k2")
        val g = PassiveTree.totals(t)
        assertEquals(.18f, g.damage, .001f)
        assertTrue(Keystone.NO_WATER in g.keystones)
        assertFalse(PassiveTree.canTake(40, t + setOf("a1", "a2", "a5", "a8"), "k3"))
    }
    @Test fun everyNodeDoesSomething() {
        PassiveTree.nodes.filter { it.id != PassiveTree.START }.forEach { assertNotEquals(it.id, TreeGain(), it.gain) }
    }

    @Test fun theTreeChangesTheHeroAndIsSaved() {
        val hero = com.example.data.repository.HeroLoadout(heroLevel = 9, passives = setOf("e1", "e6", "a1"))
        val back = com.example.data.repository.InventoryRepository.decodeLoadout(com.example.data.repository.InventoryRepository.encodeLoadout(hero))
        assertEquals(hero.passives, back.passives)
        val plain = ArenaState.initial(hero.copy(passives = emptySet())).player
        val p = ArenaState.initial(hero).player
        assertTrue(p.maxHp > plain.maxHp && p.weaponMaxDamage > plain.weaponMaxDamage)
        assertEquals(6f, HeatRules.whiteSeconds(p), 0.01f)
    }
    @Test fun keystonesChangeRules() {
        val white = ArenaPlayer(heat = 95f, folds = 5)
        assertFalse(HeatRules.canQuench(white.copy(tree = TreeGain(keystones = setOf(Keystone.NO_WATER)))))
        assertTrue(HeatRules.quenchPower(white.copy(tree = TreeGain(keystones = setOf(Keystone.GLASS_EDGE)))) > HeatRules.quenchPower(white))
        assertEquals(HeatStage.ORANGE, HeatRules.stage(HeatRules.heated(ArenaPlayer(heat = 88f, tree = TreeGain(keystones = setOf(Keystone.COLD_FORGE))), 30f).heat))
    }
}

package com.example

import com.example.data.models.*
import org.junit.Assert.*
import org.junit.Test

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
}

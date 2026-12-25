package com.example

import com.example.data.models.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Act 1 is small on purpose. Everything else waits further on. */
class SpreadTest {
    @Test fun `Act 1 has one trait for each place and four supports`() {
        assertEquals(EquipmentSlot.entries.toSet() - EquipmentSlot.BOOTS, TraitId.pool(1).map { it.slot }.toSet())
        assertEquals(4, TraitId.pool(1).size)
        assertEquals(setOf(SupportGemId.KINDLE, SupportGemId.SPLIT, SupportGemId.WIDEN, SupportGemId.CHILL), SupportGemId.entries.filter { it.act == 1 }.toSet())
        assertEquals(TraitId.entries.filter { !it.unique }.toSet(), TraitId.pool(4).toSet())
        repeat(200) { seed ->
            val r = Random(seed)
            assertTrue(LootRules.zoneGems(emptySet(), r).all { it.act == 1 })
            assertTrue((LootRules.pair(TraitId.pool(1).toSet(), random = r) + LootRules.surprise(r)).all { it.trait!!.act == 1 })
        }
        assertTrue("Nothing more to find in Act 1", LootRules.zoneGems(SupportGemId.entries.filter { it.act == 1 }.toSet(), Random(1)).isEmpty())
    }

    @Test fun `the great forge gives the later acts step by step`() {
        assertEquals(listOf(1, 2, 2, 3, 3, 4, 4), listOf(0, 1, 4, 5, 8, 9, 12).map { LootRules.act(it) })
        repeat(300) { seed ->
            val step = seed % 12 + 1
            for (c in FiringRules.cards(step - 1, Random(seed))) assertTrue(c.flaws.all { it.from <= step })
            assertTrue(FiringRules.livingPair(emptySet(), step, Random(seed)).all { it.item.trait!!.act <= LootRules.act(step) })
        }
    }

    @Test fun `the outer tree waits for its level but is never taken back`() {
        val way = listOf("b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s9", "b_s10")
        assertFalse(PassiveTree.canTake(10, way.toSet(), "twice_turned", 6))
        assertTrue(PassiveTree.canTake(11, way.toSet(), "twice_turned", 6))
        assertTrue(TreeSkill.TWICE_TURNED in PassiveTree.totals((way + "twice_turned").toSet()))
        assertTrue(PassiveTree.nodes.filter { it.size == NodeSize.KEY }.all { PassiveTree.opensAt(it) >= PassiveTree.KEY_LEVEL })
        assertEquals("One keystone for each way to play, and all can be reached", 8, PassiveTree.nodes.count { it.size == NodeSize.KEY })
    }

    @Test fun `the quench takes the stronger of Strength and Focus`() {
        val smith = HeroStats(strength = 80f, focus = 10f)
        val caster = HeroStats(strength = 10f, focus = 80f)
        assertEquals(1f, StatRules.quenchEdge(smith), 0.0001f)
        assertEquals(StatRules.quench(smith), StatRules.blows(caster) * StatRules.quenchEdge(caster), 0.0001f)
        assertEquals(StatRules.blows(HeroStats(strength = 160f)), StatRules.blows(HeroStats(strength = 500f)), 0f)
    }

    @Test fun `bursts fade and then stop`() {
        fun imp(id: Int, x: Float, hp: Float, fuse: Int = 0) = ArenaEnemy(id.toLong(), ArenaEnemyType.IMP, x, 0f, hp, 100f, 1f, 1f, awake = true).copy(fuse = fuse)
        var dead = listOf(imp(0, 0f, 0f))
        var alive = (1..9).map { imp(it, it * 0.2f, 25f) }
        val hits = mutableListOf<Int>()
        repeat(9) {
            val after = HordeRules.chain(alive, dead)
            dead = after.filter { it.hp <= 0f }
            alive = after.filter { it.hp > 0f }
            hits += dead.size
        }
        assertEquals("three bursts, then it is over", 3, hits.sum())
    }
}

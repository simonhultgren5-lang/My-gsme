package com.example.data.models

/** What a node gives. Shares are parts of one: 0.08 is 8%. */
data class TreeGain(
    val damage: Float = 0f, val speed: Float = 0f, val crit: Float = 0f, val life: Float = 0f, val heat: Float = 0f,
    val quench: Float = 0f, val quenchArea: Float = 0f, val burn: Float = 0f, val spell: Float = 0f, val move: Float = 0f,
    val white: Float = 0f, val slowCool: Float = 0f, val folds: Int = 0, val armour: Float = 0f, val shards: Float = 0f,
    val keystones: Set<Keystone> = emptySet()
) {
    operator fun plus(o: TreeGain) = TreeGain(
        damage + o.damage, speed + o.speed, crit + o.crit, life + o.life, heat + o.heat, quench + o.quench, quenchArea + o.quenchArea,
        burn + o.burn, spell + o.spell, move + o.move, white + o.white, slowCool + o.slowCool, folds + o.folds, armour + o.armour, shards + o.shards,
        keystones + o.keystones
    )
}

/** Three nodes that change a rule. Each gives a lot and takes something away. */
enum class Keystone(val title: String, val text: String) {
    NO_WATER("No Water", "You cannot quench. Hot swings deal 60% more damage and white heat never runs out."),
    GLASS_EDGE("Glass Edge", "Folds are worth twice as much. You have 30% less life."),
    COLD_FORGE("Cold Forge", "Your blade never passes orange. An orange quench deals 70% more damage and gives back your dash.")
}

enum class NodeSize { SMALL, BIG, KEY }

/** x and y are places on a 358 by 760 sheet. */
data class TreeNode(val id: String, val title: String, val text: String, val x: Int, val y: Int, val gain: TreeGain, val size: NodeSize = NodeSize.SMALL)

/** One point per level. A node opens when a node next to it is taken. The start is free. */
object PassiveTree {
    const val START = "start"

    val nodes: List<TreeNode> = listOf(
        TreeNode(START, "Ember", "Where every path begins.", 179, 380, TreeGain(), NodeSize.BIG),
        // Up: the blade. Damage, crits and white heat.
        TreeNode("e1", "Heavy Hand", "8% more damage", 179, 300, TreeGain(damage = .08f)),
        TreeNode("e2", "Keen Eye", "4% crit chance", 110, 258, TreeGain(crit = .04f)),
        TreeNode("e3", "Quick Wrist", "6% faster attacks", 248, 258, TreeGain(speed = .06f)),
        TreeNode("e4", "Cruel Edge", "8% crit chance and 8% more damage", 66, 196, TreeGain(crit = .08f, damage = .08f), NodeSize.BIG),
        TreeNode("e5", "Hammer Song", "10% faster attacks. Blows give 15% more heat", 292, 196, TreeGain(speed = .10f, heat = .15f), NodeSize.BIG),
        TreeNode("e6", "Long Glow", "White heat lasts 1 second longer", 179, 206, TreeGain(white = 1f)),
        TreeNode("e7", "Layered Steel", "You can hold 1 more fold", 128, 150, TreeGain(folds = 1)),
        TreeNode("e8", "Broad Swing", "10% more damage", 230, 150, TreeGain(damage = .10f)),
        TreeNode("e9", "White Patience", "White heat lasts 1.5 seconds longer. 1 more fold", 179, 102, TreeGain(white = 1.5f, folds = 1), NodeSize.BIG),
        TreeNode("k1", Keystone.GLASS_EDGE.title, Keystone.GLASS_EDGE.text, 82, 60, TreeGain(life = -.30f, keystones = setOf(Keystone.GLASS_EDGE)), NodeSize.KEY),
        TreeNode("k2", Keystone.NO_WATER.title, Keystone.NO_WATER.text, 276, 60, TreeGain(keystones = setOf(Keystone.NO_WATER)), NodeSize.KEY),
        // Down left: fire. Burning, spells and heat.
        TreeNode("f1", "Warm Hands", "Blows give 10% more heat", 112, 430, TreeGain(heat = .10f)),
        TreeNode("f2", "Fed Flame", "Burning deals 20% more", 58, 486, TreeGain(burn = .20f)),
        TreeNode("f3", "Spark Craft", "10% more spell damage", 130, 506, TreeGain(spell = .10f)),
        TreeNode("f4", "Slow Coals", "Your blade cools 30% slower", 40, 556, TreeGain(slowCool = .30f)),
        TreeNode("f5", "Wildfire", "Burning deals 40% more", 96, 572, TreeGain(burn = .40f), NodeSize.BIG),
        TreeNode("f6", "Ash Lungs", "10% more spell damage", 152, 590, TreeGain(spell = .10f)),
        TreeNode("f7", "Hot Blood", "Blows give 15% more heat", 48, 640, TreeGain(heat = .15f)),
        TreeNode("f8", "Furnace Mind", "20% more spell damage. Burning deals 20% more", 122, 668, TreeGain(spell = .20f, burn = .20f), NodeSize.BIG),
        // Down right: ash. Life, armour and the quench.
        TreeNode("a1", "Thick Skin", "8% more life", 246, 430, TreeGain(life = .08f)),
        TreeNode("a2", "Iron Ribs", "Take 6% less damage", 300, 486, TreeGain(armour = .06f)),
        TreeNode("a3", "Cold Water", "Your quench deals 10% more", 228, 506, TreeGain(quench = .10f)),
        TreeNode("a4", "Light Feet", "Move 5% faster", 318, 556, TreeGain(move = .05f)),
        TreeNode("a5", "Unbroken", "15% more life. Take 5% less damage", 262, 572, TreeGain(life = .15f, armour = .05f), NodeSize.BIG),
        TreeNode("a6", "Wide Splash", "Your quench reaches 12% further", 206, 590, TreeGain(quenchArea = .12f)),
        TreeNode("a7", "Scavenger", "Find 25% more shards", 310, 640, TreeGain(shards = .25f)),
        TreeNode("a8", "Deep Trough", "Your quench deals 20% more and reaches 10% further", 236, 668, TreeGain(quench = .20f, quenchArea = .10f), NodeSize.BIG),
        TreeNode("k3", Keystone.COLD_FORGE.title, Keystone.COLD_FORGE.text, 179, 716, TreeGain(keystones = setOf(Keystone.COLD_FORGE)), NodeSize.KEY)
    )

    val links: List<Pair<String, String>> = listOf(
        START to "e1", "e1" to "e2", "e1" to "e3", "e1" to "e6", "e2" to "e4", "e3" to "e5", "e6" to "e7", "e6" to "e8", "e4" to "e7", "e5" to "e8", "e7" to "e9", "e8" to "e9", "e9" to "k1", "e9" to "k2",
        START to "f1", "f1" to "f2", "f1" to "f3", "f2" to "f4", "f2" to "f5", "f3" to "f5", "f3" to "f6", "f4" to "f7", "f5" to "f8", "f7" to "f8", "f6" to "f8",
        START to "a1", "a1" to "a2", "a1" to "a3", "a2" to "a4", "a2" to "a5", "a3" to "a5", "a3" to "a6", "a4" to "a7", "a5" to "a8", "a7" to "a8", "a6" to "a8",
        "f8" to "k3", "a8" to "k3", "f3" to "a3"
    )

    private val byId = nodes.associateBy { it.id }
    private fun near(id: String): List<String> = links.mapNotNull { (a, b) -> if (a == id) b else if (b == id) a else null }

    fun points(level: Int, taken: Set<String>): Int = (level - 1 - clean(taken).size).coerceAtLeast(0)

    /** Drops unknown nodes and nodes that no longer hang together with the start. */
    fun clean(taken: Set<String>): Set<String> {
        val seen = mutableSetOf(START)
        val todo = ArrayDeque(listOf(START))
        while (todo.isNotEmpty()) for (n in near(todo.removeFirst())) if (n in taken && seen.add(n)) todo.add(n)
        return seen - START
    }

    fun canTake(level: Int, taken: Set<String>, id: String): Boolean {
        val node = byId[id] ?: return false
        if (id == START || id in taken || points(level, taken) < 1) return false
        // Quenching is what Cold Forge is about, so the two cannot be mixed
        val held = totals(taken).keystones
        if (Keystone.COLD_FORGE in node.gain.keystones && Keystone.NO_WATER in held) return false
        if (Keystone.NO_WATER in node.gain.keystones && Keystone.COLD_FORGE in held) return false
        return near(id).any { it == START || it in taken }
    }

    fun take(level: Int, taken: Set<String>, id: String): Set<String> = if (canTake(level, taken, id)) taken + id else taken

    /** A node can be given back when everything else still hangs together. */
    fun canGiveBack(taken: Set<String>, id: String): Boolean = id in taken && clean(taken - id).size == taken.size - 1

    fun totals(taken: Set<String>): TreeGain = clean(taken).mapNotNull { byId[it]?.gain }.fold(TreeGain()) { a, b -> a + b }
}

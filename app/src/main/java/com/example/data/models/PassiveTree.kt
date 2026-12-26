package com.example.data.models

/** What a node gives. Shares are parts of one: 0.08 is 8%. */
data class TreeGain(
    val strength: Int = 0, val speed: Float = 0f, val crit: Float = 0f, val stamina: Int = 0, val heat: Float = 0f,
    val quench: Float = 0f, val quenchArea: Float = 0f, val burn: Float = 0f, val focus: Int = 0, val move: Float = 0f,
    val white: Float = 0f, val slowCool: Float = 0f, val folds: Int = 0, val resistance: Float = 0f, val shards: Float = 0f,
    val keystones: Set<Keystone> = emptySet(), val skills: Set<TreeSkill> = emptySet()
) {
    operator fun plus(o: TreeGain) = TreeGain(
        strength + o.strength, speed + o.speed, crit + o.crit, stamina + o.stamina, heat + o.heat, quench + o.quench, quenchArea + o.quenchArea,
        burn + o.burn, focus + o.focus, move + o.move, white + o.white, slowCool + o.slowCool, folds + o.folds, resistance + o.resistance, shards + o.shards,
        keystones + o.keystones, skills + o.skills
    )
    operator fun contains(k: Keystone): Boolean = k in keystones
    operator fun contains(k: TreeSkill): Boolean = k in skills
}

/** The outer ends of the tree. Each gives something huge and takes something away, and only one can be held. */
enum class Keystone { ONE_GOOD_NAIL, MILL_OF_BLADES, SCATTER_RIVETS, SLOW_ROAST, SHALLOW_BUCKET, UNDERTOW_TROUGH, SHUT_THE_VALVE, RUNNING_THE_KILN }

/** The big nodes. Each changes one rule. */
enum class TreeSkill {
    BARE_ANVIL, HOOKED_HEEL, TWICE_TURNED, BACK_TEETH, SPARK_TOLL, DRY_KINDLING, COPPER_TIPS, WIDE_FLUE,
    QUICK_DIP, HEAT_REBATE, EMPTY_LADLE, CRACK_LINE, BRACED_BOOTS, LOW_APRON, LAST_CREASE, STEAM_JACKET, MARKET_FEET, HOT_CROSSING, OPEN_ROAD, BELL_RUNNER
}

enum class NodeSize { SMALL, BIG, KEY }
enum class TreeArm(val title: String) { NONE(""), BLOWS("Blows"), FIRE("Fire and Bolts"), QUENCH("Quench"), ENDURANCE("Endurance"), SPEED("Speed and hordes") }

/** x and y are places on a sheet of [PassiveTree.WIDTH] by [PassiveTree.HEIGHT]. */
data class TreeNode(val id: String, val title: String, val text: String, val x: Int, val y: Int, val gain: TreeGain, val size: NodeSize = NodeSize.SMALL, val arm: TreeArm = TreeArm.NONE)

/** A whole way to play that can be followed node by node. The keystone comes first, because it is what makes the way. */
data class TreeBuild(
    val name: String, val play: String, val ids: List<String>,
    /** The bar in order (weapon, gloves, amulet, cuirass), each with its supports. A support lies in one place only. */
    val skills: List<Pair<SkillGemId, List<SupportGemId>>>,
    /** One trait for each place on the body, boots too. */
    val gear: List<TraitId>,
    /** The support in Quench. */
    val quenchGem: SupportGemId,
    /** Passive gems for Dash, and for any place that is left over. */
    val dash: List<PassiveId>,
    /** The unique that lifts this way the most. It takes the place of the trait on the same part of the body. */
    val unique: TraitId,
    val form: QuenchForm = QuenchForm.PLAIN
)

/**
 * Five arms, designed with ChatGPT (docs/from_chatgpt/tree). One point per level up to [MAX_POINTS], and 88 nodes to choose from,
 * so nobody can have everything. A node opens when a node next to it is taken. The start is free.
 */
object PassiveTree {
    const val START = "start"
    const val MAX_POINTS = 35
    const val PER_LEVEL = 1
    /** Keystones belong to what comes after Act 1. Whoever already has one keeps it. */
    const val KEY_LEVEL = 11
    /** The strong nodes far out in each arm wait for Act 2, and so does the first half of the keystones. */
    const val OUTER_LEVEL = 11
    private val outer = setOf("twice_turned", "back_teeth", "copper_tips", "wide_flue", "empty_ladle", "crack_line", "last_crease", "steam_jacket", "open_road", "bell_runner")
    private val lateKeys = mapOf("undertow_trough" to 14, "slow_roast" to 14, "shut_the_valve" to 14, "running_the_kiln" to 17)

    /** The level where a node can be taken. Whoever already has it keeps it. */
    fun opensAt(node: TreeNode): Int = when {
        node.size == NodeSize.KEY -> lateKeys[node.id] ?: KEY_LEVEL
        node.id in outer -> OUTER_LEVEL
        else -> 1
    }
    const val WIDTH = 1386
    const val HEIGHT = 1397
    /** This many kills in a row wake the nodes that speak of a row. */
    const val ROW = 10

    val nodes: List<TreeNode> = listOf(
        TreeNode(START, "Ember", "Where every road begins.", 656, 716, TreeGain(), NodeSize.BIG),
        TreeNode("b_s1", "Heavier Blows", "+10 Strength", 656, 653, TreeGain(strength = 10), arm = TreeArm.BLOWS),
        TreeNode("b_s2", "Quick Hands", "5% faster attacks", 656, 598, TreeGain(speed = 0.05f), arm = TreeArm.BLOWS),
        TreeNode("b_s7", "Heavier Blows", "+10 Strength", 656, 378, TreeGain(strength = 10), arm = TreeArm.BLOWS),
        TreeNode("b_s8", "Keen Eye", "3% crit chance", 656, 323, TreeGain(crit = 0.03f), arm = TreeArm.BLOWS),
        TreeNode("b_s3", "Heavier Blows", "+10 Strength", 620, 548, TreeGain(strength = 10), arm = TreeArm.BLOWS),
        TreeNode("b_s4", "Keen Eye", "3% crit chance", 597, 497, TreeGain(crit = 0.03f), arm = TreeArm.BLOWS),
        TreeNode("bare_anvil", "Bare Anvil", "Cleave gives 6 more heat when it hits just 1 enemy.", 607, 436, TreeGain(skills = setOf(TreeSkill.BARE_ANVIL)), NodeSize.BIG, TreeArm.BLOWS),
        TreeNode("b_s5", "Quick Hands", "5% faster attacks", 692, 548, TreeGain(speed = 0.05f), arm = TreeArm.BLOWS),
        TreeNode("b_s6", "Warm Grip", "Hits give 7% more heat", 715, 497, TreeGain(heat = 0.07f), arm = TreeArm.BLOWS),
        TreeNode("hooked_heel", "Hooked Heel", "Cleave drags enemies closer when it hits 3 or more.", 705, 436, TreeGain(skills = setOf(TreeSkill.HOOKED_HEEL)), NodeSize.BIG, TreeArm.BLOWS),
        TreeNode("b_s9", "Quick Hands", "5% faster attacks", 601, 269, TreeGain(speed = 0.05f), arm = TreeArm.BLOWS),
        TreeNode("b_s10", "Heavier Blows", "+10 Strength", 568, 217, TreeGain(strength = 10), arm = TreeArm.BLOWS),
        TreeNode("twice_turned", "Twice Turned", "A white Cleave that hits just 1 enemy adds 2 folds.", 528, 163, TreeGain(skills = setOf(TreeSkill.TWICE_TURNED)), NodeSize.BIG, TreeArm.BLOWS),
        TreeNode("one_good_nail", "One Good Nail", "Your white quench deals 60% more to a lone enemy, but 75% less when it hits more.", 500, 39, TreeGain(keystones = setOf(Keystone.ONE_GOOD_NAIL)), NodeSize.KEY, TreeArm.BLOWS),
        TreeNode("b_s11", "Heavier Blows", "+10 Strength", 711, 269, TreeGain(strength = 10), arm = TreeArm.BLOWS),
        TreeNode("b_s12", "Quick Hands", "5% faster attacks", 744, 217, TreeGain(speed = 0.05f), arm = TreeArm.BLOWS),
        TreeNode("back_teeth", "Back Teeth", "At white heat, Cleave deals 50% more to enemies close to you.", 784, 163, TreeGain(skills = setOf(TreeSkill.BACK_TEETH)), NodeSize.BIG, TreeArm.BLOWS),
        TreeNode("mill_of_blades", "Mill of Blades", "Cleave always goes all the way around and deals 35% more, but reaches 35% less.", 812, 39, TreeGain(keystones = setOf(Keystone.MILL_OF_BLADES)), NodeSize.KEY, TreeArm.BLOWS),
        TreeNode("f_s1", "Spark Craft", "+10 Focus", 716, 697, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("f_s2", "Warm Grip", "Hits give 7% more heat", 768, 680, TreeGain(heat = 0.07f), arm = TreeArm.FIRE),
        TreeNode("f_s7", "Spark Craft", "+10 Focus", 977, 612, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("f_s8", "Warm Grip", "Hits give 7% more heat", 1030, 595, TreeGain(heat = 0.07f), arm = TreeArm.FIRE),
        TreeNode("f_s3", "Spark Craft", "+10 Focus", 805, 630, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("f_s4", "Quick Hands", "5% faster attacks", 846, 592, TreeGain(speed = 0.05f), arm = TreeArm.FIRE),
        TreeNode("spark_toll", "Spark Toll", "The first enemy each Bolt hits gives 8 more heat.", 907, 583, TreeGain(skills = setOf(TreeSkill.SPARK_TOLL)), NodeSize.BIG, TreeArm.FIRE),
        TreeNode("f_s5", "Fed Flame", "Burning deals 14% more", 827, 698, TreeGain(burn = 0.14f), arm = TreeArm.FIRE),
        TreeNode("f_s6", "Spark Craft", "+10 Focus", 883, 704, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("dry_kindling", "Dry Kindling", "Flame Wave gives 10 more heat if it hits a burning enemy.", 937, 676, TreeGain(skills = setOf(TreeSkill.DRY_KINDLING)), NodeSize.BIG, TreeArm.FIRE),
        TreeNode("f_s9", "Spark Craft", "+10 Focus", 1064, 526, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("f_s10", "Keen Eye", "3% crit chance", 1104, 478, TreeGain(crit = 0.03f), arm = TreeArm.FIRE),
        TreeNode("copper_tips", "Copper Tips", "Orange and white Bolts deal 35% more to the first enemy they hit.", 1143, 423, TreeGain(skills = setOf(TreeSkill.COPPER_TIPS)), NodeSize.BIG, TreeArm.FIRE),
        TreeNode("scatter_rivets", "Scatter Rivets", "Bolt fires 2 more shots, but every shot stops at the first enemy.", 1251, 358, TreeGain(keystones = setOf(Keystone.SCATTER_RIVETS)), NodeSize.KEY, TreeArm.FIRE),
        TreeNode("f_s11", "Fed Flame", "Burning deals 14% more", 1098, 630, TreeGain(burn = 0.14f), arm = TreeArm.FIRE),
        TreeNode("f_s12", "Spark Craft", "+10 Focus", 1158, 645, TreeGain(focus = 10), arm = TreeArm.FIRE),
        TreeNode("wide_flue", "Wide Flue", "Orange and white Flame Waves cover half a circle.", 1222, 666, TreeGain(skills = setOf(TreeSkill.WIDE_FLUE)), NodeSize.BIG, TreeArm.FIRE),
        TreeNode("slow_roast", "Slow Roast", "Flame Wave burns three times as hard, but deals no damage when it hits.", 1348, 655, TreeGain(keystones = setOf(Keystone.SLOW_ROAST)), NodeSize.KEY, TreeArm.FIRE),
        TreeNode("q_s1", "Cold Water", "Your quench deals 7% more", 693, 767, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s2", "Warm Grip", "Hits give 7% more heat", 725, 811, TreeGain(heat = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s7", "Cold Water", "Your quench deals 7% more", 855, 989, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s8", "Warm Grip", "Hits give 7% more heat", 887, 1034, TreeGain(heat = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s3", "Quick Hands", "5% faster attacks", 784, 831, TreeGain(speed = 0.05f), arm = TreeArm.QUENCH),
        TreeNode("q_s4", "Cold Water", "Your quench deals 7% more", 832, 859, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("quick_dip", "Quick Dip", "A red quench makes all your skills ready.", 860, 913, TreeGain(skills = setOf(TreeSkill.QUICK_DIP)), NodeSize.BIG, TreeArm.QUENCH),
        TreeNode("q_s5", "Cold Water", "Your quench deals 7% more", 726, 873, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s6", "Wide Splash", "Your quench reaches 5% further", 737, 928, TreeGain(quenchArea = 0.05f), arm = TreeArm.QUENCH),
        TreeNode("heat_rebate", "Heat Rebate", "An orange quench leaves 15 heat if it breaks a shell.", 780, 971, TreeGain(skills = setOf(TreeSkill.HEAT_REBATE)), NodeSize.BIG, TreeArm.QUENCH),
        TreeNode("q_s9", "Wide Splash", "Your quench reaches 5% further", 963, 1045, TreeGain(quenchArea = 0.05f), arm = TreeArm.QUENCH),
        TreeNode("q_s10", "Cold Water", "Your quench deals 7% more", 1021, 1068, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("empty_ladle", "Empty Ladle", "A white quench without folds reaches 35% further.", 1085, 1089, TreeGain(skills = setOf(TreeSkill.EMPTY_LADLE)), NodeSize.BIG, TreeArm.QUENCH),
        TreeNode("shallow_bucket", "Shallow Bucket", "A red quench leaves 10 heat, but you can never hold folds.", 1180, 1171, TreeGain(keystones = setOf(Keystone.SHALLOW_BUCKET)), NodeSize.KEY, TreeArm.QUENCH),
        TreeNode("q_s11", "Cold Water", "Your quench deals 7% more", 874, 1110, TreeGain(quench = 0.07f), arm = TreeArm.QUENCH),
        TreeNode("q_s12", "Wide Splash", "Your quench reaches 5% further", 878, 1172, TreeGain(quenchArea = 0.05f), arm = TreeArm.QUENCH),
        TreeNode("crack_line", "Crack Line", "An orange quench deals 60% more to enemies whose shell it breaks.", 878, 1239, TreeGain(skills = setOf(TreeSkill.CRACK_LINE)), NodeSize.BIG, TreeArm.QUENCH),
        TreeNode("undertow_trough", "Undertow Trough", "An orange quench pulls enemies in and deals 25% more, but a white quench deals nothing.", 927, 1355, TreeGain(keystones = setOf(Keystone.UNDERTOW_TROUGH)), NodeSize.KEY, TreeArm.QUENCH),
        TreeNode("e_s1", "Thick Skin", "+14 Stamina", 619, 767, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("e_s2", "Iron Ribs", "+3% Resistance", 587, 811, TreeGain(resistance = 0.03f), arm = TreeArm.ENDURANCE),
        TreeNode("e_s7", "Thick Skin", "+14 Stamina", 457, 989, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("e_s8", "Iron Ribs", "+3% Resistance", 425, 1034, TreeGain(resistance = 0.03f), arm = TreeArm.ENDURANCE),
        TreeNode("e_s3", "Thick Skin", "+14 Stamina", 586, 873, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("e_s4", "Iron Ribs", "+3% Resistance", 575, 928, TreeGain(resistance = 0.03f), arm = TreeArm.ENDURANCE),
        TreeNode("braced_boots", "Braced Boots", "Take 15% less damage while your dash is not ready.", 532, 971, TreeGain(skills = setOf(TreeSkill.BRACED_BOOTS)), NodeSize.BIG, TreeArm.ENDURANCE),
        TreeNode("e_s5", "Thick Skin", "+14 Stamina", 528, 831, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("e_s6", "Slow Coals", "Your blade cools 10% slower", 480, 859, TreeGain(slowCool = 0.1f), arm = TreeArm.ENDURANCE),
        TreeNode("low_apron", "Low Apron", "Below half life, nothing can steal your heat.", 452, 913, TreeGain(skills = setOf(TreeSkill.LOW_APRON)), NodeSize.BIG, TreeArm.ENDURANCE),
        TreeNode("e_s9", "Iron Ribs", "+3% Resistance", 438, 1110, TreeGain(resistance = 0.03f), arm = TreeArm.ENDURANCE),
        TreeNode("e_s10", "Thick Skin", "+14 Stamina", 434, 1172, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("last_crease", "Last Crease", "A heavy blow leaves you 1 fold if you had 3 or more.", 434, 1239, TreeGain(skills = setOf(TreeSkill.LAST_CREASE)), NodeSize.BIG, TreeArm.ENDURANCE),
        TreeNode("e_s11", "Thick Skin", "+14 Stamina", 349, 1045, TreeGain(stamina = 14), arm = TreeArm.ENDURANCE),
        TreeNode("e_s12", "Slow Coals", "Your blade cools 10% slower", 291, 1068, TreeGain(slowCool = 0.1f), arm = TreeArm.ENDURANCE),
        TreeNode("steam_jacket", "Steam Jacket", "When white heat runs out by itself, you heal 8% of your life.", 227, 1089, TreeGain(skills = setOf(TreeSkill.STEAM_JACKET)), NodeSize.BIG, TreeArm.ENDURANCE),
        TreeNode("shut_the_valve", "Shut the Valve", "Skills cost no heat, and white heat bursts by itself after 3 seconds. The burst is 20% weaker, and you cannot quench.", 132, 1171, TreeGain(keystones = setOf(Keystone.SHUT_THE_VALVE)), NodeSize.KEY, TreeArm.ENDURANCE),
        TreeNode("s_s1", "Light Feet", "Move 5% faster", 596, 697, TreeGain(move = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s2", "Quick Hands", "5% faster attacks", 544, 680, TreeGain(speed = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s7", "Quick Hands", "5% faster attacks", 335, 612, TreeGain(speed = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s8", "Light Feet", "Move 5% faster", 282, 595, TreeGain(move = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s3", "Light Feet", "Move 5% faster", 485, 698, TreeGain(move = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s4", "Quick Hands", "5% faster attacks", 429, 704, TreeGain(speed = 0.05f), arm = TreeArm.SPEED),
        TreeNode("market_feet", "Market Feet", "Move 20% faster with 10 or more kills in a row.", 375, 676, TreeGain(skills = setOf(TreeSkill.MARKET_FEET)), NodeSize.BIG, TreeArm.SPEED),
        TreeNode("s_s5", "Warm Grip", "Hits give 7% more heat", 507, 630, TreeGain(heat = 0.07f), arm = TreeArm.SPEED),
        TreeNode("s_s6", "Light Feet", "Move 5% faster", 466, 592, TreeGain(move = 0.05f), arm = TreeArm.SPEED),
        TreeNode("hot_crossing", "Hot Crossing", "Dash through an attack to gain 12 heat.", 405, 583, TreeGain(skills = setOf(TreeSkill.HOT_CROSSING)), NodeSize.BIG, TreeArm.SPEED),
        TreeNode("s_s9", "Light Feet", "Move 5% faster", 214, 630, TreeGain(move = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s10", "Quick Hands", "5% faster attacks", 154, 645, TreeGain(speed = 0.05f), arm = TreeArm.SPEED),
        TreeNode("open_road", "Open Road", "Every tenth kill in a row makes your dash ready.", 90, 666, TreeGain(skills = setOf(TreeSkill.OPEN_ROAD)), NodeSize.BIG, TreeArm.SPEED),
        TreeNode("s_s11", "Quick Hands", "5% faster attacks", 248, 526, TreeGain(speed = 0.05f), arm = TreeArm.SPEED),
        TreeNode("s_s12", "Heavier Blows", "+10 Strength", 208, 478, TreeGain(strength = 10), arm = TreeArm.SPEED),
        TreeNode("bell_runner", "Bell Runner", "With 10 or more kills in a row, every ability but Bolt reaches 30% further.", 169, 423, TreeGain(skills = setOf(TreeSkill.BELL_RUNNER)), NodeSize.BIG, TreeArm.SPEED),
        TreeNode("running_the_kiln", "Running the Kiln", "With 10 or more kills in a row you deal 60% more. Otherwise 15% less.", 61, 358, TreeGain(keystones = setOf(Keystone.RUNNING_THE_KILN)), NodeSize.KEY, TreeArm.SPEED)
    )

    val links: List<Pair<String, String>> = listOf(
        "start" to "b_s1", "b_s1" to "b_s2", "b_s7" to "b_s8", "b_s8" to "f_s8", "b_s2" to "b_s3",
        "b_s3" to "b_s4", "b_s4" to "bare_anvil", "bare_anvil" to "b_s7", "b_s2" to "b_s5", "b_s5" to "b_s6",
        "b_s6" to "hooked_heel", "hooked_heel" to "b_s7", "b_s8" to "b_s9", "b_s9" to "b_s10", "b_s10" to "twice_turned",
        "twice_turned" to "one_good_nail", "b_s8" to "b_s11", "b_s11" to "b_s12", "b_s12" to "back_teeth", "back_teeth" to "mill_of_blades",
        "start" to "f_s1", "f_s1" to "f_s2", "f_s7" to "f_s8", "f_s8" to "q_s8", "f_s2" to "f_s3",
        "f_s3" to "f_s4", "f_s4" to "spark_toll", "spark_toll" to "f_s7", "f_s2" to "f_s5", "f_s5" to "f_s6",
        "f_s6" to "dry_kindling", "dry_kindling" to "f_s7", "f_s8" to "f_s9", "f_s9" to "f_s10", "f_s10" to "copper_tips",
        "copper_tips" to "scatter_rivets", "f_s8" to "f_s11", "f_s11" to "f_s12", "f_s12" to "wide_flue", "wide_flue" to "slow_roast",
        "start" to "q_s1", "q_s1" to "q_s2", "q_s7" to "q_s8", "q_s8" to "e_s8", "q_s2" to "q_s3",
        "q_s3" to "q_s4", "q_s4" to "quick_dip", "quick_dip" to "q_s7", "q_s2" to "q_s5", "q_s5" to "q_s6",
        "q_s6" to "heat_rebate", "heat_rebate" to "q_s7", "q_s8" to "q_s9", "q_s9" to "q_s10", "q_s10" to "empty_ladle",
        "empty_ladle" to "shallow_bucket", "q_s8" to "q_s11", "q_s11" to "q_s12", "q_s12" to "crack_line", "crack_line" to "undertow_trough",
        "start" to "e_s1", "e_s1" to "e_s2", "e_s7" to "e_s8", "e_s8" to "s_s8", "e_s2" to "e_s3",
        "e_s3" to "e_s4", "e_s4" to "braced_boots", "braced_boots" to "e_s7", "e_s2" to "e_s5", "e_s5" to "e_s6",
        "e_s6" to "low_apron", "low_apron" to "e_s7", "e_s8" to "e_s9", "e_s9" to "e_s10", "e_s10" to "last_crease",
        "e_s8" to "e_s11", "e_s11" to "e_s12", "e_s12" to "steam_jacket", "steam_jacket" to "shut_the_valve", "start" to "s_s1",
        "s_s1" to "s_s2", "s_s7" to "s_s8", "s_s8" to "b_s8", "s_s2" to "s_s3", "s_s3" to "s_s4",
        "s_s4" to "market_feet", "market_feet" to "s_s7", "s_s2" to "s_s5", "s_s5" to "s_s6", "s_s6" to "hot_crossing",
        "hot_crossing" to "s_s7", "s_s8" to "s_s9", "s_s9" to "s_s10", "s_s10" to "open_road", "s_s8" to "s_s11",
        "s_s11" to "s_s12", "s_s12" to "bell_runner", "bell_runner" to "running_the_kiln"
    )

    val builds: List<TreeBuild> = listOf(
        TreeBuild("The Last Nail", "Clear the small fry first: a red Shockwave throws them aside and leaves the big one alone. Stand so the white circle catches only the boss. Hold Cleave for 3 white swings, then tap Quench before the next heavy hit.",
            listOf("b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s9", "b_s10", "twice_turned", "one_good_nail", "b_s5", "b_s6", "hooked_heel", "e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s5", "e_s6", "low_apron", "e_s7", "e_s8", "e_s9", "e_s10", "last_crease", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.FORCE, SupportGemId.CHILL), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT, SupportGemId.HOMEWARD), SkillGemId.FLAME_WAVE to listOf(SupportGemId.WIDEN, SupportGemId.ECHO), SkillGemId.SHOCKWAVE to listOf(SupportGemId.BACKDRAFT)),
            listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.BOIL_OVER, TraitId.FAR_QUENCH, TraitId.LAST_STEP, TraitId.NEAR_COAL, TraitId.NEXT_TEMPER), SupportGemId.KINDLE, listOf(PassiveId.STRENGTH, PassiveId.CRIT), TraitId.LAST_RATION),
        TreeBuild("Inside the Wheel", "Throw Brinehook to drag them to your feet, or dash through a warning into the middle. Hold Cleave without turning. Stay close for Back Teeth and tap white Quench before a big hit.",
            listOf("b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s11", "b_s12", "back_teeth", "mill_of_blades", "b_s5", "b_s6", "hooked_heel", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s11", "s_s12", "bell_runner", "e_s8", "e_s7", "braced_boots", "e_s4", "e_s3", "e_s11", "e_s12", "steam_jacket"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN, SupportGemId.SWIFT, SupportGemId.KINDLE), SkillGemId.BRINEHOOK to listOf(SupportGemId.ECHO, SupportGemId.FORCE), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT, SupportGemId.HOMEWARD), SkillGemId.FLAME_WAVE to listOf(SupportGemId.BACKDRAFT)),
            listOf(TraitId.SLEDGE_RHYTHM, TraitId.FLINT_STEP, TraitId.BOIL_OVER, TraitId.THREE_STRIKES, TraitId.COAL_WALKER, TraitId.CROWD_STRIKE, TraitId.NEXT_TEMPER), SupportGemId.CHILL, listOf(PassiveId.STRENGTH, PassiveId.CRIT), TraitId.KITE_TALONS),
        TreeBuild("Five Hot Nails", "Walk sideways to spread the five shots. Use Flame Wave to slow the front rank. Step close to a large enemy at orange so several shots land, then dash back and fire a white Quench over the front row.",
            listOf("f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s7", "f_s8", "f_s9", "f_s10", "copper_tips", "scatter_rivets", "f_s5", "f_s6", "dry_kindling", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s9", "s_s10", "open_road", "q_s8", "q_s7", "quick_dip", "q_s4", "q_s3", "q_s9", "q_s10", "empty_ladle"),
            listOf(SkillGemId.BOLT to listOf(SupportGemId.SPLIT, SupportGemId.FORCE, SupportGemId.SWIFT), SkillGemId.FLAME_WAVE to listOf(SupportGemId.CHILL, SupportGemId.BACKDRAFT), SkillGemId.CLEAVE to listOf(SupportGemId.ECHO, SupportGemId.KINDLE), SkillGemId.SHOCKWAVE to emptyList()),
            listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.BOIL_OVER, TraitId.FAR_QUENCH, TraitId.WET_SOLES, TraitId.NEAR_COAL, TraitId.NEXT_TEMPER), SupportGemId.WIDEN, listOf(PassiveId.FOCUS, PassiveId.CRIT), TraitId.BACKDRAFT_SABATONS),
        TreeBuild("The Long Bake", "Run a half circle, line them up with Bolt, then sweep the pack with Flame Wave. Leave them burning while you circle, and dash across their path so Coal Walker burns whoever follows. Refresh with a hotter wave.",
            listOf("f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s7", "f_s8", "f_s11", "f_s12", "wide_flue", "slow_roast", "f_s5", "f_s6", "dry_kindling", "e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s5", "e_s6", "low_apron", "e_s7", "e_s8", "e_s11", "e_s12", "steam_jacket", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"),
            listOf(SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.WIDEN, SupportGemId.FORCE), SkillGemId.BOLT to listOf(SupportGemId.SWIFT, SupportGemId.CHAIN, SupportGemId.SPLIT), SkillGemId.CLEAVE to listOf(SupportGemId.ECHO, SupportGemId.BACKDRAFT), SkillGemId.SHOCKWAVE to emptyList()),
            listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.BOIL_OVER, TraitId.FAR_QUENCH, TraitId.COAL_WALKER, TraitId.NEAR_COAL, TraitId.NEXT_TEMPER), SupportGemId.CHILL, listOf(PassiveId.FOCUS, PassiveId.STAMINA), TraitId.LAMPLIGHTER),
        TreeBuild("Three Quick Dips", "Hold Cleave to red. Tap Quench, strike once, then tap again when ready. Dash between packs. After 3 red releases, step into the biggest group for the promoted white one.",
            listOf("q_s1", "q_s2", "q_s3", "q_s4", "quick_dip", "q_s7", "q_s8", "q_s9", "q_s10", "empty_ladle", "shallow_bucket", "q_s5", "q_s6", "heat_rebate", "s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "s_s9", "s_s10", "open_road", "b_s8", "b_s7", "bare_anvil", "b_s4", "b_s3", "hooked_heel", "b_s6", "b_s5"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.FORCE), SkillGemId.BOLT to listOf(SupportGemId.CHILL, SupportGemId.CHAIN, SupportGemId.SPLIT), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.ECHO, SupportGemId.BACKDRAFT), SkillGemId.BRINEHOOK to emptyList()),
            listOf(TraitId.COLD_BITE, TraitId.LAST_COAL, TraitId.BOIL_OVER, TraitId.THREE_STRIKES, TraitId.LAST_STEP, TraitId.REBOUND_QUENCH, TraitId.RED_CHAIN), SupportGemId.WIDEN, listOf(PassiveId.STRENGTH, PassiveId.HEAT), TraitId.RIMEHOOK),
        TreeBuild("The Shell Yard", "Drag the pack together with Brinehook and use a slow Cleave to reach orange. Stop swinging. Face the shell, tap Quench to pull everyone in, then send Flame Wave through the pile.",
            listOf("q_s1", "q_s2", "q_s3", "q_s4", "quick_dip", "q_s7", "q_s8", "q_s11", "q_s12", "crack_line", "undertow_trough", "q_s5", "q_s6", "heat_rebate", "f_s1", "f_s2", "f_s3", "f_s4", "spark_toll", "f_s5", "f_s6", "dry_kindling", "f_s7", "f_s8", "f_s11", "f_s12", "wide_flue", "b_s8", "b_s7", "bare_anvil", "b_s4", "b_s3", "hooked_heel", "b_s6", "b_s5"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN, SupportGemId.BACKDRAFT), SkillGemId.BOLT to listOf(SupportGemId.SWIFT, SupportGemId.CHILL, SupportGemId.CHAIN), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.ECHO), SkillGemId.BRINEHOOK to emptyList()),
            listOf(TraitId.SLEDGE_RHYTHM, TraitId.LAST_COAL, TraitId.BELLOWS_PLATE, TraitId.FAR_QUENCH, TraitId.WET_SOLES, TraitId.REBOUND_QUENCH, TraitId.RED_CHAIN), SupportGemId.FORCE, listOf(PassiveId.STRENGTH, PassiveId.RESISTANCE), TraitId.ANVIL_HEEL),
        TreeBuild("The Walking Kiln", "Build white on the front line. Keep swinging for folds, then steer toward the next group and face its centre as white expires. Save your right thumb for dash.",
            listOf("e_s1", "e_s2", "e_s3", "e_s4", "braced_boots", "e_s7", "e_s8", "e_s11", "e_s12", "steam_jacket", "shut_the_valve", "e_s9", "e_s10", "last_crease", "b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s7", "b_s8", "b_s9", "b_s10", "twice_turned", "b_s11", "b_s12", "back_teeth", "s_s8", "s_s7", "market_feet", "s_s4", "s_s3", "hot_crossing", "s_s6", "s_s5"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.FORCE), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT, SupportGemId.HOMEWARD), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.ECHO, SupportGemId.BACKDRAFT), SkillGemId.SHOCKWAVE to listOf(SupportGemId.CHILL)),
            listOf(TraitId.SLEDGE_RHYTHM, TraitId.FLINT_STEP, TraitId.BELLOWS_PLATE, TraitId.FAR_QUENCH, TraitId.WET_SOLES, TraitId.CROWD_STRIKE, TraitId.WHITE_HOLD), SupportGemId.WIDEN, listOf(PassiveId.STAMINA, PassiveId.STRENGTH), TraitId.GATEKEEPER),
        TreeBuild("The Fifth Body", "Circle the weakest enemies and open with Flame Wave. From the tenth kill in a row you deal far more, so never let the row break: dash to the next group before you are done with this one. Save a white Quench for the leader.",
            listOf("s_s1", "s_s2", "s_s3", "s_s4", "market_feet", "s_s7", "s_s8", "s_s11", "s_s12", "bell_runner", "running_the_kiln", "s_s9", "s_s10", "open_road", "b_s1", "b_s2", "b_s3", "b_s4", "bare_anvil", "b_s5", "b_s6", "hooked_heel", "b_s7", "b_s8", "b_s11", "b_s12", "back_teeth", "f_s8", "f_s7", "dry_kindling", "f_s6", "f_s5", "f_s11", "f_s12", "wide_flue"),
            listOf(SkillGemId.FLAME_WAVE to listOf(SupportGemId.WIDEN, SupportGemId.KINDLE), SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.FORCE, SupportGemId.ECHO), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT, SupportGemId.HOMEWARD), SkillGemId.SHOCKWAVE to listOf(SupportGemId.BACKDRAFT)),
            listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.HELD_BREATH, TraitId.THREE_STRIKES, TraitId.COAL_WALKER, TraitId.CROWD_STRIKE, TraitId.NEXT_TEMPER), SupportGemId.CHILL, listOf(PassiveId.STRENGTH, PassiveId.FOCUS), TraitId.BANKED_COAL),
        TreeBuild("The Burning Road", "Wait for the warning, then dash through the blow: every one you cross heats the blade. At white you have three seconds. Dash into the thick of them and let it burst by itself, then on to the next pack. You never press Quench.",
            listOf("s_s1", "s_s2", "s_s5", "s_s6", "hot_crossing", "s_s7", "s_s8", "e_s8", "e_s11", "e_s12", "steam_jacket", "shut_the_valve", "s_s9", "s_s10", "open_road", "market_feet", "s_s4", "s_s3", "e_s7", "braced_boots", "e_s4", "e_s3", "e_s9", "e_s10", "last_crease", "s_s11", "s_s12", "bell_runner", "b_s8", "b_s11", "b_s12", "back_teeth", "b_s7", "bare_anvil", "b_s4"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.WIDEN), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.ECHO), SkillGemId.SHOCKWAVE to listOf(SupportGemId.BACKDRAFT, SupportGemId.CHILL), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT)),
            listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.BELLOWS_PLATE, TraitId.FAR_QUENCH, TraitId.LAST_STEP, TraitId.NEAR_COAL, TraitId.WHITE_HOLD), SupportGemId.FORCE, listOf(PassiveId.STAMINA, PassiveId.HEAT), TraitId.GATEKEEPER),
        TreeBuild("The Millrace", "Set Quench to Bladestorm. Drag them close with Brinehook and strike in the middle until the blade is white. Keep swinging for 3 to 5 folds, then let it go and walk through them while the blades whirl. Press again to stop and save the heat that is left.",
            listOf("q_s1", "q_s2", "q_s5", "q_s6", "heat_rebate", "q_s7", "q_s8", "f_s8", "b_s8", "b_s11", "b_s12", "back_teeth", "mill_of_blades", "q_s3", "q_s4", "quick_dip", "e_s8", "e_s7", "braced_boots", "e_s4", "e_s3", "b_s7", "bare_anvil", "b_s4", "b_s3", "hooked_heel", "b_s6", "b_s5", "q_s11", "q_s12", "q_s9", "s_s8", "s_s7", "market_feet", "s_s4"),
            listOf(SkillGemId.CLEAVE to listOf(SupportGemId.SWIFT, SupportGemId.FORCE), SkillGemId.BRINEHOOK to listOf(SupportGemId.ECHO), SkillGemId.BOLT to listOf(SupportGemId.CHAIN, SupportGemId.SPLIT, SupportGemId.HOMEWARD), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE, SupportGemId.CHILL, SupportGemId.BACKDRAFT)),
            listOf(TraitId.SLEDGE_RHYTHM, TraitId.FLINT_STEP, TraitId.BELLOWS_PLATE, TraitId.THREE_STRIKES, TraitId.WET_SOLES, TraitId.REBOUND_QUENCH, TraitId.WHITE_HOLD), SupportGemId.WIDEN, listOf(PassiveId.STRENGTH, PassiveId.RESISTANCE), TraitId.KILNFIST, QuenchForm.BLADESTORM)
    )

    private val byId = nodes.associateBy { it.id }
    private fun near(id: String): List<String> = links.mapNotNull { (a, b) -> if (a == id) b else if (b == id) a else null }

    /** [extra]: points the neighbours gave for their favours. */
    fun points(level: Int, taken: Set<String>, extra: Int = 0): Int = (minOf((level - 1) * PER_LEVEL + extra, MAX_POINTS) - clean(taken).size).coerceAtLeast(0)

    /** Drops unknown nodes and nodes that no longer hang together with the start. */
    fun clean(taken: Set<String>): Set<String> {
        val seen = mutableSetOf(START)
        val todo = ArrayDeque(listOf(START))
        while (todo.isNotEmpty()) for (n in near(todo.removeFirst())) if (n in taken && seen.add(n)) todo.add(n)
        return seen - START
    }

    fun canTake(level: Int, taken: Set<String>, id: String, extra: Int = 0): Boolean {
        val node = byId[id] ?: return false
        if (id == START || id in taken || points(level, taken, extra) < 1) return false
        if (level < opensAt(node)) return false
        // One keystone at a time: each of them is a way to play
        if (node.size == NodeSize.KEY && totals(taken).keystones.isNotEmpty()) return false
        return near(id).any { it == START || it in taken }
    }

    fun take(level: Int, taken: Set<String>, id: String): Set<String> = if (canTake(level, taken, id)) taken + id else taken

    /** A node can be given back when everything else still hangs together. */
    fun canGiveBack(taken: Set<String>, id: String): Boolean = id in taken && clean(taken - id).size == taken.size - 1

    fun totals(taken: Set<String>): TreeGain = clean(taken).mapNotNull { byId[it]?.gain }.fold(TreeGain()) { a, b -> a + b }
}

package com.example.data.models

/** What a favour counts. All of them are counted within one visit to the zone. */
enum class FavourKind { ROW, UNHURT, CRACK, BIG_QUENCH, MENDER_FIRST, DASH_THROUGH, ROPE_SNAP, POOL_WHITE, FEW_DASHES, DEEP_BOSS, STOPPED_BELL, UNDER_MOULD, BOSS_MOULD, LIDDED_BELL, FEW_SINKS, STILL_QUENCH;

    /** Something he must not do too often. It can only be judged when the zone is behind him. */
    val limit: Boolean get() = this == FEW_DASHES || this == FEW_SINKS
}

/**
 * Small things the neighbours in Ashford ask for. Each one makes the next visit to a zone play differently, and pays with a point for the tree in Act 1,
 * and with a rare passive gem after that, so that the tree does not run ahead of the levels.
 * The name is the id in the save file, so do not rename.
 */
enum class Favour(val title: String, val giver: String, val zone: ActOneZone, val kind: FavourKind, val need: Int, val ask: String, val goal: String, val thanks: String, val gem: PassiveId? = null) {
    TOBYS_BET("Toby's Bet", "Toby", ActOneZone.ASHFORD_FIELDS, FavourKind.ROW, 40,
        "I bet Edric my supper that you can drop forty imps without stopping to breathe. Please breathe later.",
        "Get 40 kills in a row", "I win two suppers! Edric says I cheated. I only believed."),
    DRY_LINEN("Clean Linen", "Maren", ActOneZone.ASHFORD_FIELDS, FavourKind.UNHURT, 5,
        "I have washed blood out of that cloak twice. Come home from the fields once without adding more.",
        "Win 5 fights without being hurt", "Not a stain. I had soap ready and everything."),
    GOOD_STONE("Good Stone", "Knut", ActOneZone.OLD_MINE, FavourKind.CRACK, 5,
        "Those slag shells are fine building stone. Do not chip at them. One orange quench and they open like eggs.",
        "Break 5 shells with an orange quench", "Look at that edge. Finest wall this town will ever lean on."),
    ONE_SPLASH("One Splash", "Orvar", ActOneZone.OLD_MINE, FavourKind.BIG_QUENCH, 8,
        "A good cooper wastes no water. Gather them round you, then let go once. Once!",
        "Fell 8 enemies with one quench", "Eight in one splash. I have barrels that leak more than that."),
    HEALERS_FIRST("Healers First", "Signe", ActOneZone.BURNED_VILLAGE, FavourKind.MENDER_FIRST, 2,
        "Their menders keep the others on their feet. I know the trade. Take the healer first, while the rest still stand.",
        "Fell 2 menders while 4 others stand", "I do not like it. But I sleep better, and so will you."),
    BRITTAS_GAME("Britta's Game", "Britta", ActOneZone.BURNED_VILLAGE, FavourKind.DASH_THROUGH, 6,
        "She drops a burnt stick at your feet, bows low, and jumps straight through the smoke. Your turn.",
        "Dash through 6 attacks", "Britta spins twice and sits on your foot. High praise."),

    // Act 2, written by Grok
    KEEP_YOUR_FEET("Keep Your Feet", "Toby", ActOneZone.WHITE_FORD, FavourKind.ROPE_SNAP, 4,
        "Anyone can run from a mussel. Bet you can't burn four ropes off with that hot steel, instead of hopping away like a wet cat.",
        "Snap 4 Tugmussel ropes with a quench", "Well. Didn't think you'd hold your ground. Keep the stone. My boots stay dry either way.", PassiveId.HEAT),
    PROPER_BOIL("Proper Boil", "Maren", ActOneZone.MIRROR_PANS, FavourKind.POOL_WHITE, 3,
        "Half-warm steam only makes the salt stick worse. Get your iron white-hot before you blow three pools, or don't come back smelling of pond weed.",
        "Boil 3 hot pools with a white quench", "Now that's a wash day. You can almost see the cloth under the grime.", PassiveId.STAMINA),
    CART_PACE("Cart Pace", "Orvar", ActOneZone.ROPE_MILE, FavourKind.FEW_DASHES, 3,
        "My barrel carts can't leap over mud, so neither should you. Read the real ropes, dodge the fake stakes, and cross the mile in three dashes at most.",
        "Clear the mile with 3 dashes at most", "See? The road's fine if you use your eyes instead of your ankles.", PassiveId.RESISTANCE),
    HIGH_WATER_STRIKE("High-Water Strike", "Nell", ActOneZone.EMPTY_SLUICE, FavourKind.DEEP_BOSS, 3,
        "Old Hinge stiffens up when the sluice fills. Save your big burst for the deep water, and crack him three times while his joints are wet.",
        "Hit Old Hinge with 3 quenches in deep water", "Heard that ring from the gatehouse. Maybe the old bolt will stay shut this week.", PassiveId.STRENGTH),

    // Act 3
    QUIET_HOURS("Quiet Hours", "Signe", ActOneZone.BELL_FOUNDRY, FavourKind.STOPPED_BELL, 5,
        "Nobody in this house has slept since the ringing began. He lifts his arm before every stroke. That is when you hit him.",
        "Stop 5 Bell Ringers before they strike", "I heard the silence from here. Three of my patients are snoring.", PassiveId.FOCUS),
    HEAVY_HELP("Heavy Help", "Knut", ActOneZone.CHAIN_WALK, FavourKind.UNDER_MOULD, 12,
        "Forty years I lifted stone, and not once did I think of dropping it on somebody. The cranes up there do the lifting for you. Stand in the right place, then stop standing there.",
        "Let falling moulds hit 12 enemies", "Twelve! And your back is fine. I should have been a crane.", PassiveId.CRIT),
    RING_HER_BELL("Ring Her Bell", "Toby", ActOneZone.BLACK_BELFRY, FavourKind.BOSS_MOULD, 2,
        "Everybody hits a bell with a hammer. Bet you two suppers you can hit one with a whole crane. While somebody is wearing it.",
        "Crack her bell with 2 falling moulds", "I heard it in my teeth! Twice! Edric says I owe you supper for a year.", PassiveId.LEECH),
    FIRST_LID("First Lid", "Edric", ActOneZone.BELL_FOUNDRY, FavourKind.LIDDED_BELL, 3,
        "My father kept his helmet on a nail by the door, and that is where it was when he needed it. If you find one down there, put it on. Then go and make somebody stop ringing.",
        "Wear a helmet and stop 3 Bell Ringers", "It has a dent already. Good. That one was meant for you.", PassiveId.RESISTANCE),

    // A second one for two zones of Act 2, from Grok's text of 26 December
    CLEAR_REFLECTION("Clear Reflection", "Signe", ActOneZone.MIRROR_PANS, FavourKind.STILL_QUENCH, 3,
        "The pans show what is not there. Stand until your reflection stops moving, even if something is running at you, and then quench. I need to know if the water lies.",
        "Stand still 2 seconds near an enemy, then quench, 3 times", "It held. Good. Now I can sleep.", PassiveId.FOCUS),
    STEADY_LINE("Steady Line", "Knut", ActOneZone.ROPE_MILE, FavourKind.FEW_SINKS, 3,
        "The yellow cloth marks the firm ground, and somebody has moved some of it. Walk the whole mile and keep your boots out of the mire. I lay stone. I know what soft ground does to a man.",
        "Clear the mile and step into the mire 3 times at most", "Dry to the ankles. You read the ground like a mason.", PassiveId.STAMINA);

    val reward: ActReward get() = ActReward(shards = 25, xp = 40 + 60 * zone.ordinal)
    companion object { fun fromId(raw: String?): Favour? = entries.firstOrNull { it.name == raw } }
}

enum class FavourState { TAKEN, MET, DONE }

/** What has been counted on this visit. [hurt] is since the last cleared place, [dashed] is the dash that already counted. */
data class FavourCount(val counts: Map<Favour, Int> = emptyMap(), val hurt: Boolean = false, val dashed: Boolean = false, /** He was in the middle of a dash. */ val dashing: Boolean = false, /** Seconds he has stood on the same spot. */ val still: Float = 0f)

object FavourRules {
    const val MENDER_OTHERS = 4
    const val STILL = 2f
    const val STILL_NEAR = 0.6f
    /** Points for the tree. */
    const val POINTS = 1

    fun points(act: ActOneProgress): Int = act.favours.count { (f, st) -> st == FavourState.DONE && f.gem == null } * POINTS
    fun open(act: ActOneProgress): List<Favour> = Favour.entries.filter { it !in act.favours && ActOneRules.isOpen(act.clearedZones, it.zone) }
    fun accept(act: ActOneProgress, f: Favour): ActOneProgress = if (f in open(act)) act.copy(favours = act.favours + (f to FavourState.TAKEN)) else act

    /** Null when it is not ready to be handed in. */
    fun handIn(act: ActOneProgress, f: Favour): ActOneProgress? = if (act.favours[f] == FavourState.MET) act.copy(favours = act.favours + (f to FavourState.DONE)) else null

    /** The favour that can be done here and now. */
    fun here(s: ArenaState): List<Favour> = s.actRun?.let { run -> Favour.entries.filter { it.zone == run.zone && s.act.favours[it] == FavourState.TAKEN } }.orEmpty()

    /** What can only be judged when the zone is behind him: that he did not do something too often. */
    fun arrived(s: ArenaState, act: ActOneProgress): ActOneProgress =
        here(s).filter { it.kind.limit && (s.favour.counts[it] ?: 0) <= it.need }.fold(act) { a, f -> a.copy(favours = a.favours + (f to FavourState.MET)) }

    /** What the fight shows: the name, and for a limit how much is left of it. */
    fun title(s: ArenaState, f: Favour): String {
        if (!f.kind.limit) return f.title
        val left = f.need - (s.favour.counts[f] ?: 0)
        val (one, many) = if (f.kind == FavourKind.FEW_DASHES) "dash" to "dashes" else "step" to "steps"
        return if (left < 0) "${f.title}: too many $many" else "${f.title}: $left ${if (left == 1) one else many} left"
    }

    /** Compares the fight before and after one step or one release, and counts what the neighbours asked for. */
    fun watch(was: ArenaState, now: ArenaState): ArenaState {
        val asked = here(now)
        if (asked.isEmpty() || was.actRun == null) return now
        val old = now.favour
        val left = now.enemies.associateBy { it.id }
        fun fell(e: ArenaEnemy) = e.hp > 0f && (left[e.id]?.hp ?: 0f) <= 0f
        val released = now.player.quenches > was.player.quenches
        val storm = now.player.storm
        val hurt = old.hurt || now.player.hp < was.player.hp - 0.5f
        val cleared = now.clearedRooms.size - was.clearedRooms.size
        val dashing = now.player.dashTimer > 0f
        // A shot is gone the moment it meets him, so what counts is what was there just before
        val through = dashing && !old.dashed && TraitRules.crosses(now.player, was.enemies, was.projectiles, was.hazards)
        val stands = kotlin.math.hypot(now.player.x - was.player.x, now.player.y - was.player.y) < 0.0005f && !dashing
        val still = if (!stands || released) 0f else old.still + (now.elapsedSeconds - was.elapsedSeconds).coerceAtLeast(0f)
        val counts = old.counts.toMutableMap()
        for (f in asked) {
            val before = counts[f] ?: 0
            counts[f] = when (f.kind) {
                FavourKind.ROW -> maxOf(before, TreeRules.row(now))
                FavourKind.UNHURT -> if (cleared > 0 && !hurt) before + 1 else before
                FavourKind.CRACK -> if ((released || storm != null) && now.player.lastQuench == HeatStage.ORANGE) before + was.enemies.count { it.shell && left[it.id]?.shell != true } else before
                FavourKind.BIG_QUENCH -> if (storm != null) maxOf(before, storm.felled) else if (released) maxOf(before, was.enemies.count(::fell)) else before
                FavourKind.MENDER_FIRST -> before + was.enemies.count { m -> m.type == ArenaEnemyType.MENDER && m.awake && fell(m) && now.enemies.count { it.awake && it.hp > 0f && it.room == m.room } >= MENDER_OTHERS }
                // One rope at a time holds him, and any quench snaps it
                FavourKind.ROPE_SNAP -> if (released && was.player.pull != null) before + 1 else before
                FavourKind.POOL_WHITE -> if ((released || storm != null) && now.player.lastQuench == HeatStage.WHITE) before + was.hotPools.count { q -> q.dry <= 0f && now.hotPools.any { it.id == q.id && it.dry > 0f } } else before
                FavourKind.FEW_SINKS -> if (was.player.sunk <= 0f && now.player.sunk > 0f) before + 1 else before
                FavourKind.STILL_QUENCH -> if (released && old.still >= STILL && was.enemies.any { it.awake && it.hp > 0f && kotlin.math.hypot(it.x - was.player.x, it.y - was.player.y) <= STILL_NEAR }) before + 1 else before
                FavourKind.FEW_DASHES -> if (dashing && !old.dashing) before + 1 else before
                FavourKind.DEEP_BOSS -> if (released && FloodRules.deep(was) && was.enemies.any { it.type == ArenaEnemyType.BOSS && it.awake && (left[it.id]?.hp ?: 0f) < it.hp }) before + 1 else before
                FavourKind.STOPPED_BELL -> before + was.enemies.count { r -> r.move == MobMove.TOLL && r.telegraphTimer > 0.05f && left[r.id].let { it == null || it.hp <= 0f || it.move != MobMove.TOLL } }
                FavourKind.LIDDED_BELL -> if (EquipmentSlot.HELMET !in now.equipped) before else before + was.enemies.count { r -> r.move == MobMove.TOLL && r.telegraphTimer > 0.05f && left[r.id].let { it == null || it.hp <= 0f || it.move != MobMove.TOLL } }
                FavourKind.UNDER_MOULD -> before + now.moulds.filter { m -> m.landed && was.moulds.any { it.id == m.id && !it.landed } }.sumOf { m -> was.enemies.count { e -> e.awake && e.hp > 0f && kotlin.math.hypot(e.x - m.x, e.y - m.y) <= ChainRules.R + e.type.radius * 0.4f } }
                FavourKind.BOSS_MOULD -> before + now.moulds.count { m -> m.landed && was.moulds.any { it.id == m.id && !it.landed } && was.enemies.any { e -> Mother.isIt(e) && e.shell && left[e.id]?.shell == false && kotlin.math.hypot(e.x - m.x, e.y - m.y) <= ChainRules.R + e.type.radius * 0.4f } }
                FavourKind.DASH_THROUGH -> if (through) before + 1 else before
            }.coerceAtMost(if (f.kind.limit) f.need + 1 else f.need)
        }
        val met = asked.filter { !it.kind.limit && (counts[it] ?: 0) >= it.need }
        val next = now.copy(favour = FavourCount(counts, if (cleared > 0) false else hurt, dashing && (old.dashed || through), dashing, still))
        return if (met.isEmpty()) next else next.copy(
            act = next.act.copy(favours = next.act.favours + met.associateWith { FavourState.MET }),
            activeBannerText = met.first().title.uppercase() + ": DONE", activeBannerTimer = 2f
        )
    }
}

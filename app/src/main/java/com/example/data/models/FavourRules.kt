package com.example.data.models

/** What a favour counts. All of them are counted within one visit to the zone. */
enum class FavourKind { ROW, UNHURT, CRACK, BIG_QUENCH, MENDER_FIRST, DASH_THROUGH }

/**
 * Small things the neighbours in Ashford ask for. Each one makes the next visit to a zone play differently, and pays with a point for the tree.
 * The name is the id in the save file, so do not rename.
 */
enum class Favour(val title: String, val giver: String, val zone: ActOneZone, val kind: FavourKind, val need: Int, val ask: String, val goal: String, val thanks: String) {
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
        "Dash through 6 attacks", "Britta spins twice and sits on your foot. High praise.");

    val reward: ActReward get() = ActReward(shards = 25, xp = 40 + 60 * zone.ordinal)
    companion object { fun fromId(raw: String?): Favour? = entries.firstOrNull { it.name == raw } }
}

enum class FavourState { TAKEN, MET, DONE }

/** What has been counted on this visit. [hurt] is since the last cleared place, [dashed] is the dash that already counted. */
data class FavourCount(val counts: Map<Favour, Int> = emptyMap(), val hurt: Boolean = false, val dashed: Boolean = false)

object FavourRules {
    const val MENDER_OTHERS = 4
    /** Points for the tree. */
    const val POINTS = 1

    fun points(act: ActOneProgress): Int = act.favours.values.count { it == FavourState.DONE } * POINTS
    fun open(act: ActOneProgress): List<Favour> = Favour.entries.filter { it !in act.favours && ActOneRules.isOpen(act.clearedZones, it.zone) }
    fun accept(act: ActOneProgress, f: Favour): ActOneProgress = if (f in open(act)) act.copy(favours = act.favours + (f to FavourState.TAKEN)) else act

    /** Null when it is not ready to be handed in. */
    fun handIn(act: ActOneProgress, f: Favour): ActOneProgress? = if (act.favours[f] == FavourState.MET) act.copy(favours = act.favours + (f to FavourState.DONE)) else null

    /** The favour that can be done here and now. */
    fun here(s: ArenaState): List<Favour> = s.actRun?.let { run -> Favour.entries.filter { it.zone == run.zone && s.act.favours[it] == FavourState.TAKEN } }.orEmpty()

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
        val counts = old.counts.toMutableMap()
        for (f in asked) {
            val before = counts[f] ?: 0
            counts[f] = when (f.kind) {
                FavourKind.ROW -> maxOf(before, TreeRules.row(now))
                FavourKind.UNHURT -> if (cleared > 0 && !hurt) before + 1 else before
                FavourKind.CRACK -> if ((released || storm != null) && now.player.lastQuench == HeatStage.ORANGE) before + was.enemies.count { it.shell && left[it.id]?.shell != true } else before
                FavourKind.BIG_QUENCH -> if (storm != null) maxOf(before, storm.felled) else if (released) maxOf(before, was.enemies.count(::fell)) else before
                FavourKind.MENDER_FIRST -> before + was.enemies.count { m -> m.type == ArenaEnemyType.MENDER && m.awake && fell(m) && now.enemies.count { it.awake && it.hp > 0f && it.room == m.room } >= MENDER_OTHERS }
                FavourKind.DASH_THROUGH -> if (through) before + 1 else before
            }.coerceAtMost(f.need)
        }
        val met = asked.filter { (counts[it] ?: 0) >= it.need }
        val next = now.copy(favour = FavourCount(counts, if (cleared > 0) false else hurt, dashing && (old.dashed || through)))
        return if (met.isEmpty()) next else next.copy(
            act = next.act.copy(favours = next.act.favours + met.associateWith { FavourState.MET }),
            activeBannerText = met.first().title.uppercase() + ": DONE", activeBannerTimer = 2f
        )
    }
}

package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Test

/**
 * Which of the ways to play live through a fight, when the hero can be hurt. It changes nothing and fails nothing: it prints.
 * Run with -Dsurvival=12 (points in the tree; 12 is what a hero has in The Rope Mile, and up to there he only has gems and traits of Act 2).
 * [survival] is five fights with full life. [zones] is a whole zone from the gate to the last room, which is what the game is.
 * The player here sees a warning after a moment,
 * overlooks some of them, walks or dashes out, and lets a red quench go when he is cornered. He is still a program.
 */
class SurvivalReportTest {
    private val points = Integer.getInteger("survival", 0)
    private val c = SkillGemId.CLEAVE; private val b = SkillGemId.BOLT; private val f = SkillGemId.FLAME_WAVE
    private val all = listOf(c, b, f)
    private val zone = ActOneZone.ROPE_MILE
    /** What can have been found by now. */
    private val actNow = if (points <= 9) 1 else 2

    /** For trying another version of one way without building again: -Dsurvival.only=The Millrace, with .gear, .bar, .quench, .form and .ids in the words of the code. */
    private val tried: List<TreeBuild> by lazy {
        fun said(k: String) = System.getProperty("survival.$k")
        PassiveTree.builds.filter { said("only") == null || it.name == said("only") }.map { b -> b.copy(
            gear = said("gear")?.split(",")?.map { TraitId.valueOf(it) } ?: b.gear, ids = said("ids")?.split(",") ?: b.ids,
            skills = said("bar")?.split(" ")?.map { w -> w.split(":").let { (k, l) -> SkillGemId.valueOf(k) to l.split(",").filter { it.isNotEmpty() }.map { SupportGemId.valueOf(it) } } } ?: b.skills,
            quenchGem = said("quench")?.let { SupportGemId.valueOf(it) } ?: b.quenchGem, form = said("form")?.let { QuenchForm.valueOf(it) } ?: b.form) }
    }

    private enum class Way { NEVER, RED, ORANGE, WHITE, FOLDS3, FOLDS5 }
    /** [react]: seconds before he answers a warning. [miss]: the share he never sees. */
    private class Player(val react: Float, val miss: Float)
    private val ordinary = Player(0.35f, 0.20f)
    private val clumsy = Player(0.50f, 0.45f)
    private class Result(val won: Boolean, val t: Float, val lost: Float, val back: Float, val hits: Int, val quenches: IntArray, val deaths: Int = 0)

    private fun gear(traits: List<TraitId>, tier: Int): Map<EquipmentSlot, Item> {
        val armed = (if (traits.none { it.slot == EquipmentSlot.WEAPON }) traits + TraitId.COLD_BITE else traits)
            .mapNotNull { if (points > 12 || it.act <= actNow) it else TraitId.entries.firstOrNull { o -> o.slot == it.slot && o.act == 1 } }
        // -Dsurvival.boots=COAL_WALKER: the same hero with boots. PLAIN is boots without a trait
        val boots = System.getProperty("survival.boots")
        val feet = if (boots == "PLAIN") mapOf(EquipmentSlot.BOOTS to Item("b", EquipmentSlot.BOOTS, ItemKind.FINE, null, 2, 1, lines = StatRules.pools.getValue(EquipmentSlot.BOOTS).take(2).map { s -> StatLine(s, tier, (s.range(tier).first + s.range(tier).last) / 2) })) else emptyMap()
        val all = if (boots == null) armed else armed.filter { it.slot != EquipmentSlot.BOOTS } + if (boots == "PLAIN" || boots == "NONE") emptyList() else listOf(TraitId.valueOf(boots))
        return feet + all.associate { t ->
            val lines = StatRules.pools.getValue(t.slot).take(2).map { s -> StatLine(s, tier, (s.range(tier).first + s.range(tier).last) / 2) }
            t.slot to Item("w$t", t.slot, if (t.unique) ItemKind.UNIQUE else ItemKind.MARKED, t, 2, 1, lines = lines)
        }
    }
    private fun gems(bd: TreeBuild): Map<SkillGemId, List<SupportGemId>> = bd.skills.associate { (k, l) -> k to l.filter { points > 12 || it.act <= actNow } }
    /** -Dsurvival.dash=1: two rare passive gems of the kinds the way asks for, with middling rolls, lie with Dash. */
    private val withDash = Integer.getInteger("survival.dash", 0) > 0
    private fun dashGems(bd: TreeBuild): List<PassiveGem> = if (!withDash) emptyList() else bd.dash.take(2).mapIndexed { i, t -> PassiveGem("dash$i", t, ItemKind.MARKED, t.range(ItemKind.MARKED).let { (it.first + it.last) / 2 }) }
    /** The cards of the builds name from three to six gems. With -Dbalance.fill=1 everybody gets every place filled in the same way, from what is left. */
    private fun filled(g: Map<SkillGemId, List<SupportGemId>>, act: Int): Map<SkillGemId, List<SupportGemId>> {
        if (Integer.getInteger("balance.fill", 0) == 0) return g
        val out = g.mapValues { it.value.toMutableList() }.toMutableMap(); val used = g.values.flatten().toMutableSet()
        val wants = mapOf(b to listOf("CHAIN", "SPLIT", "HOMEWARD", "KINDLE", "CHILL"), c to listOf("ECHO", "KINDLE", "WIDEN", "BACKDRAFT", "FORCE"), f to listOf("KINDLE", "WIDEN", "ECHO", "BACKDRAFT", "CHILL"))
        repeat(3) { for (k in listOf(c, b, f)) { val l = out.getOrPut(k) { mutableListOf() }; if (l.size < 3) wants.getValue(k).map { SupportGemId.valueOf(it) }.firstOrNull { it.act <= act && it !in used && GemRules.fits(k, it) }?.let { l += it; used += it } } }
        return out
    }
    private fun hero(bd: TreeBuild, tree: Boolean = true): ArenaState {
        val tier = if (points <= 9) 1 else if (points <= 12) 2 else 3
        val s = ArenaState.initial(HeroLoadout(heroLevel = points + 1, equipped = gear(bd.gear, tier), act = ActOneProgress(clearedZones = ActOneZone.entries.toSet()),
            passives = if (tree) bd.ids.take(points).toSet() else emptySet(), gems = GemLoadout(bd.skills.map { it.first }, if (points > 12) gems(bd) else filled(gems(bd), actNow), SupportGemId.entries.toSet(), bd.form, listOf(bd.quenchGem), abilities = AbilityRules.found.toSet(), passives = dashGems(bd), placed = mapOf("DASH" to dashGems(bd).map { it.id }))))
        return s.copy(enemyLevel = points + 1, player = s.player.copy(x = 0f, y = 0.3f, pressure = ActOneRules.pressure(zone, null)))
    }

    private fun e(id: Long, t: ArenaEnemyType, x: Float, y: Float, rank: MobRank = MobRank.NORMAL, powers: List<MobPower> = emptyList()) =
        ActOneRules.hardened(MobRules.make(id, t, x, y, points + 1, rank, powers), zone, false).copy(awake = true)
    private fun pack(r: Random, vararg types: Pair<ArenaEnemyType, Int>): List<ArenaEnemy> =
        types.flatMap { (t, n) -> List(n) { t } }.mapIndexed { i, t -> e(i + 1L, t, -0.6f + r.nextFloat() * 1.2f, -0.8f + r.nextFloat() * 0.6f) }
    private val meets: List<Pair<String, (Random) -> List<ArenaEnemy>>> = listOf(
        "imps" to { r -> pack(r, ArenaEnemyType.IMP to 12) },
        "mixed" to { r -> pack(r, ArenaEnemyType.IMP to 7, ArenaEnemyType.WARLOCK to 2, ArenaEnemyType.BRUTE to 1, ArenaEnemyType.SHIELDBEARER to 1, ArenaEnemyType.TUGMUSSEL to 1) },
        "shooters" to { r -> pack(r, ArenaEnemyType.WARLOCK to 5) },
        "elite" to { r -> pack(r, ArenaEnemyType.IMP to 4) + e(9, ArenaEnemyType.BRUTE, 0f, -0.5f, MobRank.ELITE, listOf(MobPower.BLOOD_RUSH)) },
        "Warden" to { _ -> listOf(e(1, ArenaEnemyType.BOSS, 0f, -0.4f)) },
        "Hinge" to { _ -> listOf(Hinge.dressed(e(1, ArenaEnemyType.BOSS, 0f, -0.4f), ActOneZone.EMPTY_SLUICE)) }
    )

    private fun fight(start: ArenaState, foes: List<ArenaEnemy>?, way: Way, range: Float, who: Player, seed: Int): Result {
        MobBrain.dice = Random(seed); val dice = Random(seed + 77)
        val dt = 0.02f; var t = 0f; var lost = 0f; var back = 0f; var hits = 0; val q = IntArray(4)
        val seen = mutableMapOf<String, Boolean>(); var ox = 0f; var oy = 0f; var oTill = 0f
        var s = if (foes != null) start.copy(enemies = foes) else start; val map = s.map; var deaths = 0; val limit = if (map == null) 180f else 900f; var stand = 0f; var lx = 0f; var ly = 0f; var nudge = 0f
        while (t < limit && s.phase != ArenaPhase.VICTORY && (map != null || s.phase == ArenaPhase.PLAYING && s.player.hp > 0f && s.enemies.any { it.hp > 0f })) {
            if (s.phase == ArenaPhase.DEFEAT) { deaths++; if (deaths > 8) break; s = ArenaEngine.retryZone(s); t += 3f; continue }
            val p = s.player
            fun sees(key: String, age: Float) = age >= who.react && !seen.getOrPut(key) { dice.nextFloat() < who.miss }
            // Everything he has seen that will hurt a place, and how soon
            val danger = mutableListOf<Pair<Float, (Float, Float) -> Boolean>>()
            for (m in s.enemies) if (m.hp > 0f && (m.telegraphTimer > 0f || m.moveTimer > 0f) && m.move != MobMove.MEND && m.move != MobMove.PIT) m.move.shape?.let { sh ->
                if (sees("${m.id}/${m.move}/${(t - (m.telegraphDuration - m.telegraphTimer)).times(5).toInt()}", if (m.moveTimer > 0f) 9f else m.telegraphDuration - m.telegraphTimer))
                    danger += m.telegraphTimer to { x: Float, y: Float -> Shapes.holds(sh, m.telX, m.telY, m.telA, m.telLen + 0.05f, m.telWide + if (sh == TelShape.LANE) 0.06f else 0.1f, x, y) }
            }
            for (h in s.hazards) if (sees("h${h.id}", h.waitMax - h.wait)) danger += h.wait to { x: Float, y: Float -> h.holds(x, y) }
            for (o in s.projectiles) if (!o.fromPlayer && sees("p${o.id}", 1.8f - o.life + 0.2f)) danger += (hypot(o.x - p.x, o.y - p.y) / MobAttacks.SHOT_SPEED) to { x: Float, y: Float ->
                val v = hypot(o.vx, o.vy).coerceAtLeast(0.01f); val dx = x - o.x; val dy = y - o.y; val on = (dx * o.vx + dy * o.vy) / v
                on > -0.05f && on < 0.8f && kotlin.math.abs(dx * o.vy - dy * o.vx) / v < 0.13f }
            // The three walls: soon one rolls over this place, and the gap is elsewhere
            s.walls?.let { w -> if (sees("w${w.x}/${w.gaps[0]}", w.t)) for (n in 0..2) {
                fun along(x: Float, y: Float) = ((x - w.x) * cos(w.a) + (y - w.y) * sin(w.a)) / w.scale
                val here = Hinge.WALL_WARN + n * Hinge.WALL_APART + (along(p.x, p.y) + 1.1f) / 2.2f * Hinge.WALL_ROLL - w.t
                if (here > -0.05f && here < 0.75f) danger += here to { x: Float, y: Float -> kotlin.math.abs((-(x - w.x) * sin(w.a) + (y - w.y) * cos(w.a)) / w.scale - w.gaps[n]) > Hinge.WALL_GAP - 0.03f }
            } }
            fun hot(x: Float, y: Float) = danger.any { it.second(x, y) }
            // On a map: those who are awake and close, else on to the next room that is not cleared, and there to whoever still sleeps
            val live = s.enemies.filter { it.hp > 0f && !it.under && (map == null || it.awake && hypot(it.x - p.x, it.y - p.y) < 1.6f && map.nav.clear(p.x, p.y, it.x, it.y)) }
            val foe = live.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            val room = if (map == null || foe != null) -1 else map.fightRooms.firstOrNull { it !in s.clearedRooms } ?: map.finalRoom
            val asleep = if (room < 0) null else s.enemies.filter { it.hp > 0f && it.room == room }.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            val (gx, gy) = if (map == null) (foe ?: s.enemies.first { it.hp > 0f }).let { it.x to it.y } else if (foe != null) foe.x to foe.y
                else map.nav.toward(p.x, p.y, asleep?.x ?: map.rooms[room].rect.cx, asleep?.y ?: map.rooms[room].rect.cy)
            val d = hypot(gx - p.x, gy - p.y).coerceAtLeast(0.01f); val fighting = foe != null || map == null
            fun wall(x: Float, y: Float) = if (map == null) kotlin.math.abs(x) > 0.88f || kotlin.math.abs(y) > 0.88f else map.blocksShot(x, y) || map.blocksShot(p.x + (x - p.x) * 0.5f, p.y + (y - p.y) * 0.5f)
            var mx = 0f; var my = 0f
            if (d > if (fighting) range else 0.03f) { mx = (gx - p.x) / d; my = (gy - p.y) / d } else if (fighting && range > 0.3f && d < range * 0.7f) { mx = -(gx - p.x) / d; my = -(gy - p.y) / d; if (wall(p.x + mx * 0.15f, p.y + my * 0.15f)) { val k = mx; mx = -my; my = k } }
            // Caught behind a pillar: go round it for a moment
            if (!fighting || d > range) { if (hypot(p.x - lx, p.y - ly) > 0.05f) { lx = p.x; ly = p.y; stand = 0f } else stand += dt } else stand = 0f
            if (stand > 0.6f) { stand = 0f; nudge = if (nudge <= 0f) 0.4f else -0.4f }
            if (nudge != 0f) { val k = mx; if (nudge > 0f) { mx = -my; my = k; nudge = (nudge - dt).coerceAtLeast(0f) } else { mx = my; my = -k; nudge = (nudge + dt).coerceAtMost(0f) } }
            if (hot(p.x, p.y)) {
                if (t >= oTill) {
                    // The nearest place that is safe
                    var best = 9f
                    for (r in listOf(0.12f, 0.22f, 0.34f, 0.48f)) if (best > 8f) for (i in 0 until 16) { val a = i * PI.toFloat() / 8f; val x = p.x + cos(a) * r; val y = p.y + sin(a) * r
                        if (wall(x, y) || hot(x, y)) continue
                        val crowd = s.enemies.count { it.hp > 0f && hypot(it.x - x, it.y - y) < 0.2f } * 0.02f; if (r + crowd < best) { best = r + crowd; ox = cos(a); oy = sin(a) } }
                    oTill = t + 0.12f
                    val soon = danger.filter { it.second(p.x, p.y) }.minOf { it.first }
                    if (best > 8f || best / p.moveSpeed > soon) {
                        val before = p.dashCd
                        s = ArenaEngine.triggerDash(s, ox, oy)
                        // Cornered and the dash is spent: a red quench is the way out
                        if (before > 0f && HeatRules.stage(p.heat) == HeatStage.RED && p.storm == null && d < 0.45f) { val n = ArenaEngine.triggerQuench(s); if (n.player.quenches > p.quenches) q[1]++; s = n }
                    }
                }
                mx = ox; my = oy
            } else if ((mx != 0f || my != 0f) && hot(p.x + mx * 0.07f, p.y + my * 0.07f)) { mx = 0f; my = 0f }
            if (d < 0.7f && fighting) for (k in s.gems.skills) s = ArenaEngine.castSkill(s, k)
            val n = s.player; val st = HeatRules.stage(n.heat)
            val go = fighting && d < 0.5f && n.storm == null && when (way) {
                Way.NEVER -> false; Way.RED -> st >= HeatStage.RED; Way.ORANGE -> st >= HeatStage.ORANGE; Way.WHITE -> st == HeatStage.WHITE
                Way.FOLDS3 -> st == HeatStage.WHITE && (n.folds >= 3 || n.whiteTimer > 4f); Way.FOLDS5 -> st == HeatStage.WHITE && (n.folds >= 5 || n.whiteTimer > 4.4f)
            }
            if (go) { val x = ArenaEngine.triggerQuench(s); if (x.player.quenches > n.quenches) q[st.ordinal]++; s = x }
            val hp = s.player.hp; s = ArenaEngine.step(s, dt, mx, my); val now = s.player.hp
            if (now < hp - 0.5f) { hits++; lost += (hp - now) / p.maxHp } else if (now > hp) back += (now - hp) / p.maxHp
            t += dt
        }
        MobBrain.dice = Random.Default
        return Result(if (map != null) s.phase == ArenaPhase.VICTORY else s.player.hp > 0f && s.enemies.none { it.hp > 0f }, t, lost, back, hits, q, deaths)
    }
    private fun mid(v: List<Float>) = if (v.isEmpty()) 0f else v.sorted().let { (it[it.size / 2] + it[(it.size - 1) / 2]) / 2 }
    private fun won(l: List<Result>) = l.count { it.won } * 100 / l.size

    @Test fun survival() {
        if (points == 0 || System.getProperty("survival.zones") != null) return
        val n = Integer.getInteger("survival.runs", 20)
        val shares = IntArray(4)
        println("SURVIVE $points points, level ${points + 1}, $zone. Won by an ordinary / a clumsy player, median seconds, life lost / won back in a fight")
        val times = mutableMapOf<String, MutableMap<String, Float>>()
        for (bd in tried) {
            val h = hero(bd)
            val out = meets.map { (name, make) ->
                // First he finds out how the build is played here, then the fights that count, with other dice
                val ways = Way.entries.flatMap { w -> listOf(0.22f, 0.45f).map { w to it } }
                val how = ways.maxByOrNull { (w, r) -> (0 until 6).map { fight(h, make(Random(it)), w, r, ordinary, it) }.let { l -> l.count { it.won } * 1000f - l.map { it.t }.average().toFloat() - l.map { it.lost }.average().toFloat() * 20f } }!!
                val a = (100 until 100 + n).map { fight(h, make(Random(it)), how.first, how.second, ordinary, it) }
                val z = (300 until 300 + n).map { fight(h, make(Random(it)), how.first, how.second, clumsy, it) }
                for (r in a) for (i in 1..3) shares[i] += r.quenches[i]
                val t = mid(a.filter { it.won }.map { it.t }); times.getOrPut(name) { mutableMapOf() }[bd.name] = if (a.any { it.won }) t else 999f
                "$name ${won(a)}/${won(z)}%% ${how.first}${if (how.second > 0.3f) " far" else ""} %.0f s -%.0f%%/+%.0f%%".format(t, a.map { it.lost }.average() * 100, a.map { it.back }.average() * 100).replace("%%", "%")
            }
            println("SURVIVE %-18s ".format(bd.name) + out.joinToString(" | "))
        }
        val sum = shares.sum().coerceAtLeast(1); println("SURVIVE quenches red ${shares[1] * 100 / sum}% orange ${shares[2] * 100 / sum}% white ${shares[3] * 100 / sum}% of $sum")
        for ((name, by) in times) println("SURVIVE time $name, median %.1f s: ".format(mid(by.values.toList())) + by.entries.joinToString { "${it.key} %+.0f%%".format((it.value / mid(by.values.toList()) - 1) * 100) })
    }

    /** Is red at once, for ever, a way never to be hurt? */
    @Test fun redForEver() {
        if (System.getProperty("survival.only") != null || points == 0 || System.getProperty("survival.zones") != null) return
        val n = Integer.getInteger("survival.runs", 20); val dips = PassiveTree.builds[4]
        for ((name, h) in listOf("no tree" to hero(dips, tree = false), "The quick dips" to hero(dips))) for ((m, make) in meets) {
            val by = Way.entries.map { w -> w to (100 until 100 + n).map { fight(h, make(Random(it)), w, 0.22f, ordinary, it) } }
            println("RED $name, $m: " + by.joinToString { (w, l) -> "$w ${won(l)}%% %.0f s, lost %.1f of his life a minute".format(mid(l.map { it.t }), l.sumOf { it.lost.toDouble() } / l.sumOf { it.t.toDouble() } * 60) })
        }
    }

    /** A whole zone, with real packs, halls, mires and nobody who gives life back. */
    @Test fun zones() {
        val ids = System.getProperty("survival.zones") ?: return
        if (points == 0) return
        val n = Integer.getInteger("survival.runs", 10)
        for (zone in ids.split(",").map { ActOneZone.valueOf(it) }) {
            println("ZONE $zone, $points points: deaths in a whole zone, minutes, share without a death")
            for (bd in tried) {
                val h = hero(bd)
                fun run(w: Way, r: Float, who: Player, seed: Int): Result { MobBrain.dice = Random(seed); return fight(ArenaEngine.startZone(h, zone), null, w, r, who, seed) }
                val how = (listOf(Way.RED, Way.ORANGE, Way.WHITE, Way.FOLDS3) + if (Keystone.SHUT_THE_VALVE in h.player.tree) listOf(Way.NEVER) else emptyList()).flatMap { w -> listOf(0.22f, 0.45f).map { w to it } }
                    .map { (w, r) -> (w to r) to (0 until 4).map { run(w, r, ordinary, it) } }.sortedBy { (_, l) -> l.sumOf { it.deaths + it.t / 300.0 } }
                val (w, r) = how[0].first
                fun show(who: Player, from: Int): String { val l = (from until from + n).map { run(w, r, who, it) }; return "%.1f deaths, %.1f min, ${l.count { it.deaths == 0 && it.won } * 100 / n}%% clean, ${l.count { !it.won }} never got through, life lost %.1f".format(l.map { it.deaths }.average(), mid(l.map { it.t }) / 60, l.map { it.lost }.average()) }
                println("ZONE %-18s $w${if (r > 0.3f) " far" else ""} | ordinary: ".format(bd.name) + show(ordinary, 100) + " | clumsy: " + show(clumsy, 300))
            }
        }
    }
}

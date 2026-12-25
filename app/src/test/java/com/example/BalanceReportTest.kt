package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Test

/**
 * Measures the game against docs/balance/targets_chatgpt.md. It changes nothing and fails nothing: it prints.
 * Run with -Dbalance.report=1. Bots only: a player walks, dodges and misses, so real fights take longer.
 */
class BalanceReportTest {
    private val c = SkillGemId.CLEAVE; private val b = SkillGemId.BOLT; private val f = SkillGemId.FLAME_WAVE
    private val all = listOf(c, b, f)
    private val runs = maxOf(Integer.getInteger("balance.report", 0), Integer.getInteger("balance.risks", 0), if (Integer.getInteger("balance.builds", 0) > 0) 5 else 0)

    private fun gear(tier: Int): Map<EquipmentSlot, Item> = listOf(TraitId.COLD_BITE, TraitId.FLINT_STEP, TraitId.BOIL_OVER, TraitId.THREE_STRIKES).associate { t ->
        val lines = StatRules.pools.getValue(t.slot).take(2).map { s -> StatLine(s, tier, (s.range(tier).first + s.range(tier).last) / 2) }
        t.slot to Item("r$t", t.slot, ItemKind.MARKED, t, 2, 1, lines = lines)
    }
    private fun hero(level: Int, skills: List<SkillGemId>, tree: Set<String> = emptySet(), form: QuenchForm = QuenchForm.PLAIN, supports: Map<SkillGemId, List<SupportGemId>> = emptyMap()): ArenaState {
        val act = ActOneProgress(clearedZones = ActOneZone.entries.toSet())
        val s = ArenaState.initial(HeroLoadout(heroLevel = level, equipped = gear(if (level > 10) 2 else 1), act = act, passives = tree, gems = GemLoadout(skills, supports, SupportGemId.entries.toSet(), form, abilities = AbilityRules.found.toSet())))
        return s.copy(player = s.player.copy(x = 0f, y = 0.4f))
    }
    private fun foe(id: Long, t: ArenaEnemyType, x: Float, y: Float, zone: ActOneZone, rank: MobRank = MobRank.NORMAL, still: Boolean = false, life: Float? = null): ArenaEnemy {
        val e = ActOneRules.hardened(MobRules.make(id, t, x, y, zone.levels.first, rank), zone, false)
        return e.copy(awake = true, damage = 0f, hp = life ?: e.hp, maxHp = life ?: e.maxHp, speed = if (still) 0.0001f else e.speed)
    }

    private class Log { var t = 0f; val at = FloatArray(4); val quenches = IntArray(4); var folds = 0; var storm = 0f; var dealt = 0f; var red = -1f; var orange = -1f; var white = -1f; var five = -1f; var burst = 0f; val last = ArrayDeque<Pair<Float, Float>>() }
    private enum class Way { NEVER, RED, ORANGE, WHITE, FOLDS3, FOLDS5 }

    /** [skills] are pressed whenever they are ready, the quench as [way] says. Stops when all are dead or at [limit]. */
    private fun fight(start: ArenaState, foes: List<ArenaEnemy>, skills: List<SkillGemId>, way: Way, limit: Float, dice: Int, endless: Boolean = false, moving: Boolean = false): Log {
        MobBrain.dice = Random(dice)
        val dt = 0.02f; val log = Log()
        var s = start.copy(enemies = foes)
        val pins = foes.filter { it.speed <= 0.001f }.associate { it.id to (it.x to it.y) }
        while (log.t < limit && s.enemies.any { it.hp > 0f }) {
            s = s.copy(player = s.player.copy(invulnTimer = 9f, hp = s.player.maxHp))
            // Counted from before the hands move: Cleave and Quench hurt at once, the rest in the step
            val before = s.enemies.sumOf { it.hp.toDouble() }
            for (k in skills) s = ArenaEngine.castSkill(s, k)
            val p = s.player; val st = HeatRules.stage(p.heat)
            val near = s.enemies.any { it.hp > 0f && hypot(it.x - p.x, it.y - p.y) < 0.5f }
            val go = near && p.storm == null && when (way) {
                Way.NEVER -> false; Way.RED -> st >= HeatStage.RED; Way.ORANGE -> st >= HeatStage.ORANGE; Way.WHITE -> st == HeatStage.WHITE
                Way.FOLDS3 -> st == HeatStage.WHITE && (p.folds >= 3 || p.whiteTimer > 4f); Way.FOLDS5 -> st == HeatStage.WHITE && (p.folds >= 5 || p.whiteTimer > 4.4f)
            }
            if (go) { val q = ArenaEngine.triggerQuench(s); if (q.player.quenches > p.quenches || q.player.storm != null) { log.quenches[st.ordinal]++; log.folds += p.folds }; s = q }
            if (log.red < 0f && p.heat >= HeatStage.RED.from) log.red = log.t
            if (log.orange < 0f && p.heat >= HeatStage.ORANGE.from) log.orange = log.t
            if (log.white < 0f && p.heat >= HeatStage.WHITE.from) log.white = log.t
            if (log.five < 0f && p.folds >= 5) log.five = log.t
            log.at[st.ordinal] += dt; if (p.storm != null) log.storm += dt
            val e = s.enemies.filter { it.hp > 0f }.minByOrNull { hypot(it.x - p.x, it.y - p.y) } ?: break
            val d = hypot(e.x - p.x, e.y - p.y); val reach = if (c in skills || p.heat > 60f) 0.24f else 0.4f; val go2 = if (d > reach) 1f / d else 0f
            // The same steps for everybody: out for a second in every four, as if something heavy was about to land
            val away = moving && log.t % 4f > 3f
            s = if (away) ArenaEngine.step(s, dt, -(e.x - p.x) / d.coerceAtLeast(0.01f), -(e.y - p.y) / d.coerceAtLeast(0.01f) + 0.01f) else ArenaEngine.step(s, dt, (e.x - p.x) * go2, (e.y - p.y) * go2)
            val lost = (before - s.enemies.sumOf { it.hp.coerceAtLeast(0f).toDouble() }).toFloat()
            log.dealt += lost.coerceAtLeast(0f); log.last.addLast(log.t to lost); while (log.last.first().first < log.t - 2f) log.last.removeFirst(); log.burst = maxOf(log.burst, log.last.map { it.second }.sum())
            // A target that stands still stays where it was put. Pushed away, it would only measure how far the hero has to walk
            if (pins.isNotEmpty()) s = s.copy(enemies = s.enemies.map { q -> pins[q.id]?.let { q.copy(x = it.first, y = it.second, knockVx = 0f, knockVy = 0f) } ?: q })
            if (endless) s = s.copy(enemies = s.enemies.map { it.copy(hp = it.maxHp) })
            log.t += dt
        }
        MobBrain.dice = Random.Default
        return log
    }
    private fun mean(n: Int = runs, one: (Int) -> Float): Float = (0 until n).map(one).average().toFloat()
    private fun row(name: String, v: String) = println("REPORT %-46s %s".format(name, v))

    @Test fun report() {
        // Only the eight builds, for trying a change on a copy: -Dbalance.builds=35, and -Dbalance.nokey=1 takes their keystones away
        Integer.getInteger("balance.builds", 0).let { if (it > 0) { builds(it); return } }
        if (Integer.getInteger("balance.report", 0) == 0) return
        if (runs == 0) return
        val z1 = ActOneZone.OLD_MINE; val z2 = ActOneZone.WHITE_FORD
        fun dummies(n: Int, z: ActOneZone) = List(n) { foe(it + 1L, ArenaEnemyType.IMP, -0.2f + 0.13f * (it % 4), -0.05f - 0.13f * (it / 4), z, still = true, life = 1e6f) }
        for ((lvl, z) in listOf(5 to z1, 12 to z2)) for ((n, sk) in listOf("Cleave" to listOf(c), "All three" to all)) for (count in listOf(1, 5)) {
            val l = (0 until runs).map { fight(hero(lvl, sk), dummies(count, z), sk, Way.NEVER, 14f, it) }
            fun a(g: (Log) -> Float) = l.map(g).filter { it >= 0f }.let { if (it.isEmpty()) -1f else it.average().toFloat() }
            row("Heat, level $lvl, $n, $count enemies", "red %.1f orange %.1f white %.1f five folds %.1f s".format(a { it.red }, a { it.orange }, a { it.white }, a { it.five }))
        }
        // One quench of each colour on one enemy and on eight, no crits
        for (lvl in listOf(5, 12)) for (count in listOf(1, 8)) {
            val v = listOf(30f to 0, 65f to 0, 95f to 0, 95f to 5).map { (h, fo) -> mean(40) { val s = hero(lvl, all).let { it.copy(player = it.player.copy(heat = h, folds = fo, critChance = 0f, y = 0.1f), enemies = dummies(count, z2)) }; val q = ArenaEngine.triggerQuench(s); q.enemies.sumOf { (1e6 - it.hp).toDouble() }.toFloat() } }
            row("Quench, level $lvl, $count enemies", "red 100%%, orange %.0f%%, white %.0f%%, white and 5 folds %.0f%% (red = %.0f)".format(v[1] / v[0] * 100, v[2] / v[0] * 100, v[3] / v[0] * 100, v[0]))
        }
        row("Caps", "leech %.1f%% life a second, resistance %.0f%%, crit %.0f%%, folds %d, cooldown %.0f%%".format(StatRules.MAX_LEECH * 100, StatRules.MAX_RESISTANCE * 100, StatRules.MAX_CRIT * 100, HeatRules.MAX_FOLDS, StatRules.MAX_COOLDOWN * 100))
        for (w in listOf(Way.RED, Way.WHITE, Way.FOLDS5)) for (count in listOf(1, 8)) row("Bladestorm uptime over 60 s, $w, $count", "%.0f%%".format(mean { fight(hero(12, all, form = QuenchForm.BLADESTORM), dummies(count, z2), all, w, 60f, it, true).storm } / 60f * 100))
        // How long things live, by the way he quenches
        fun group(n: Int, z: ActOneZone, r: Random) = List(n) { i -> foe(i + 1L, if (i % 7 == 5) ArenaEnemyType.BRUTE else if (i % 7 == 6) ArenaEnemyType.WARLOCK else ArenaEnemyType.IMP, -0.4f + r.nextFloat() * 0.8f, -0.7f + r.nextFloat() * 0.6f, z) }
        val meets = listOf<Triple<String, Pair<Int, ActOneZone>, (Random) -> List<ArenaEnemy>>>(
            Triple("One imp, Act 1", 5 to z1) { listOf(foe(1, ArenaEnemyType.IMP, 0f, -0.2f, z1)) }, Triple("One imp, Act 2", 12 to z2) { listOf(foe(1, ArenaEnemyType.IMP, 0f, -0.2f, z2)) },
            Triple("One brute, Act 2", 12 to z2) { listOf(foe(1, ArenaEnemyType.BRUTE, 0f, -0.2f, z2)) }, Triple("One warlock, Act 2", 12 to z2) { listOf(foe(1, ArenaEnemyType.WARLOCK, 0f, -0.2f, z2)) },
            Triple("5 enemies, Act 1", 5 to z1) { group(5, z1, it) }, Triple("12 enemies, Act 1", 5 to z1) { group(12, z1, it) }, Triple("5 enemies, Act 2", 12 to z2) { group(5, z2, it) }, Triple("12 enemies, Act 2", 12 to z2) { group(12, z2, it) },
            Triple("Elite imp, Act 2", 12 to z2) { listOf(foe(1, ArenaEnemyType.IMP, 0f, -0.2f, z2, MobRank.ELITE)) }, Triple("Elite brute, Act 2", 12 to z2) { listOf(foe(1, ArenaEnemyType.BRUTE, 0f, -0.2f, z2, MobRank.ELITE)) },
            Triple("Forge Warden", 10 to ActOneZone.FORGE_DEPTHS) { listOf(foe(1, ArenaEnemyType.BOSS, 0f, -0.2f, ActOneZone.FORGE_DEPTHS)) }
        )
        for ((n, at, make) in meets) {
            val (lvl, _) = at
            val t = Way.entries.associateWith { w -> mean { fight(hero(lvl, all), make(Random(it)), all, w, 240f, it).t } }
            row(n, t.entries.joinToString { "${it.key} %.1f".format(it.value) } + " | best " + t.minByOrNull { it.value }!!.key)
        }
        for (n in listOf(10, 20, 35)) builds(n)
        crown()
        // Supports one at a time on a lasting enemy: is one of them a must?
        for (k in all) {
            fun d(u: SupportGemId?) = mean { fight(hero(12, all, supports = if (u == null) emptyMap() else mapOf(k to listOf(u))), dummies(3, z2), all, Way.FOLDS3, 40f, it, true).dealt }
            val none = d(null); row("Supports on $k", SupportGemId.entries.filter { GemRules.fits(k, it) }.joinToString { "$it %+.0f%%".format((d(it) / none - 1) * 100) })
        }
    }

    // --- docs/balance/viability_chatgpt.md: the eight ready-made roads, same level, gear and gems ---
    private fun worn(bd: TreeBuild, tier: Int): Map<EquipmentSlot, Item> = bd.gear.split(" / ").map { t -> TraitId.entries.first { it.title == t.trim() } }.let { g ->
        // The fire roads name no weapon. Everybody gets one, or they would be measured with bare hands
        val armed = if (g.none { it.slot == EquipmentSlot.WEAPON }) g + TraitId.COLD_BITE else g
        if (Integer.getInteger("balance.nosledge", 0) > 0) armed.map { if (it == TraitId.SLEDGE_RHYTHM) TraitId.COLD_BITE else it } else armed
    }.associate { t ->
        val lines = StatRules.pools.getValue(t.slot).take(2).map { s -> StatLine(s, tier, (s.range(tier).first + s.range(tier).last) / 2) }
        t.slot to Item("w$t", t.slot, ItemKind.MARKED, t, 2, 1, lines = lines)
    }
    private fun gems(bd: TreeBuild): Map<SkillGemId, List<SupportGemId>> = bd.skills.split(". ").associate { part ->
        val (k, g) = part.trim(' ', '.').split(": ")
        val skill = when (k) { "Cleave" -> c; "Bolt" -> b; else -> f }
        skill to g.split(", ").map { t -> SupportGemId.entries.first { it.title == t.trim() } }.filter { GemRules.fits(skill, it) }
    }
    /** The cards of the builds name from three to six gems. With -Dbalance.fill=1 everybody gets every place filled in the same way, from what is left. */
    private fun filled(g: Map<SkillGemId, List<SupportGemId>>, act: Int): Map<SkillGemId, List<SupportGemId>> {
        if (Integer.getInteger("balance.fill", 0) == 0) return g
        val out = g.mapValues { it.value.toMutableList() }.toMutableMap(); val used = g.values.flatten().toMutableSet()
        val wants = mapOf(b to listOf("CHAIN", "SPLIT", "HOMEWARD", "KINDLE", "CHILL"), c to listOf("ECHO", "KINDLE", "WIDEN", "BACKDRAFT", "FORCE"), f to listOf("KINDLE", "WIDEN", "ECHO", "BACKDRAFT", "CHILL"))
        repeat(3) { for (k in listOf(c, b, f)) { val l = out.getOrPut(k) { mutableListOf() }; if (l.size < 3) wants.getValue(k).map { SupportGemId.valueOf(it) }.firstOrNull { it.act <= act && it !in used && GemRules.fits(k, it) }?.let { l += it; used += it } } }
        return out
    }
    private fun mid(v: List<Float>) = v.sorted().let { (it[it.size / 2] + it[(it.size - 1) / 2]) / 2 }
    private fun builds(points: Int) {
        val lvl = points + 1; val tier = if (points <= 10) 1 else if (points <= 20) 2 else 3; val z = ActOneZone.WHITE_FORD
        fun e(id: Long, t: ArenaEnemyType, x: Float, y: Float, rank: MobRank = MobRank.NORMAL) = ActOneRules.hardened(MobRules.make(id, t, x, y, lvl, rank), z, false).copy(awake = true, damage = 0f)
        fun mix(n: Int, r: Random) = List(n) { i -> e(i + 1L, if (i % 7 == 5) ArenaEnemyType.BRUTE else if (i % 7 == 6) ArenaEnemyType.WARLOCK else ArenaEnemyType.IMP, -0.4f + r.nextFloat() * 0.8f, -0.7f + r.nextFloat() * 0.6f) }
        val meets = listOf<Pair<String, (Random) -> List<ArenaEnemy>>>(
            "lone" to { r -> listOf(e(1, ArenaEnemyType.WARLOCK, r.nextFloat() * 0.2f, -0.4f)) }, "five" to { mix(5, it) }, "twelve" to { mix(12, it) },
            "scattered" to { r -> List(6) { i -> e(i + 1L, ArenaEnemyType.WARLOCK, -0.9f + 0.36f * i, -0.7f + r.nextFloat() * 1.2f) } },
            "elite" to { r -> listOf(e(1, ArenaEnemyType.BRUTE, r.nextFloat() * 0.2f, -0.4f, MobRank.ELITE)) }, "boss" to { r -> listOf(e(1, ArenaEnemyType.BOSS, r.nextFloat() * 0.2f, -0.4f)) }
        )
        val best = PassiveTree.builds.associateWith { bd ->
            val act = ActOneProgress(clearedZones = ActOneZone.entries.toSet())
            val g = GemLoadout(all, filled(gems(bd), 3), SupportGemId.entries.toSet(), abilities = AbilityRules.found.toSet())
            val h = ArenaState.initial(HeroLoadout(heroLevel = lvl, equipped = worn(bd, tier), act = act, passives = bd.ids.take(points).filter { id -> Integer.getInteger("balance.nokey", 0) == 0 || PassiveTree.nodes.first { it.id == id }.size != NodeSize.KEY }.toSet(), gems = g)).let { it.copy(player = it.player.copy(x = 0f, y = 0.2f)) }
            val still = List(1) { ActOneRules.hardened(MobRules.make(1, ArenaEnemyType.WARLOCK, 0f, -0.1f, lvl), z, false).copy(awake = true, damage = 0f, speed = 0.0001f, hp = 1e6f, maxHp = 1e6f) }
            fun test(moving: Boolean) = Way.entries.map { w -> w to (0 until runs).map { fight(h, still, all, w, 60f, it, true, moving) } }.maxByOrNull { (_, l) -> mid(l.map { it.dealt }) }!!
            listOf(test(false), test(true)) to meets.map { (_, make) ->
                Way.entries.map { w -> w to (0 until runs).map { fight(h, make(Random(it)), all, w, 240f, it) } }.minByOrNull { (_, l) -> mid(l.map { it.t }) }!!
            }
        }
        val dmid = (0..1).map { k -> mid(best.values.map { v -> mid(v.first[k].second.map { it.dealt / 60f }) }) }
        val tmid = meets.indices.map { m -> mid(best.values.map { v -> mid(v.second[m].second.map { it.t }) }) }
        row("BUILDS $points points, median", meets.indices.joinToString { "${meets[it].first} %.1f s".format(tmid[it]) } + ", dps standing %.0f moving %.0f".format(dmid[0], dmid[1]))
        val shares = IntArray(4)
        for ((bd, v) in best) {
            row("${bd.name} ($points of ${bd.ids.size})", (0..1).joinToString { k -> val (w, l) = v.first[k]; (if (k == 0) "standing" else "moving") + " %+.0f%% $w burst %.0f".format((mid(l.map { it.dealt / 60f }) / dmid[k] - 1) * 100, l.maxOf { it.burst } / 2) } + " | " +
                meets.indices.joinToString { m -> val (w, l) = v.second[m]; "${meets[m].first} %+.0f%% $w x%.2f".format((mid(l.map { it.t }) / tmid[m] - 1) * 100, l.maxOf { it.t } / l.minOf { it.t }) })
            v.second.forEach { (_, l) -> l.forEach { x -> for (i in 1..3) shares[i] += x.quenches[i] } }
        }
        val sum = shares.sum().coerceAtLeast(1)
        row("Quenches when each build plays its best ($points)", "red %.0f%%, orange %.0f%%, white %.0f%% of $sum".format(shares[1] * 100f / sum, shares[2] * 100f / sum, shares[3] * 100f / sum))
    }

    /** The most life a second that can be won back. */
    private fun crown() {
        for ((name, on) in listOf("leech at its cap" to false, "leech at its cap and Bloodforged Crown" to true)) for (n in listOf(1, 5)) {
            var s = hero(12, all).let { it.copy(player = it.player.copy(critChance = StatRules.MAX_CRIT, y = 0.1f, stats = it.player.stats.copy(leech = 1f), activeLegendaries = if (on) setOf(LegendaryId.BLOODFORGED_CROWN) else emptySet())) }
            s = s.copy(enemies = List(n) { foe(it + 1L, ArenaEnemyType.IMP, -0.1f + 0.06f * it, -0.05f, ActOneZone.WHITE_FORD, still = true, life = 1e6f) })
            var won = 0f
            repeat(1000) {
                s = s.copy(player = s.player.copy(hp = s.player.maxHp * 0.3f, invulnTimer = 9f))
                val was = s.player.hp
                for (k in all) s = ArenaEngine.castSkill(s, k)
                s = ArenaEngine.step(s, 0.02f, 0f, 0f); won += (s.player.hp - was) / s.player.maxHp
            }
            row("Healing, $name, $n enemies", "%.1f%% of life a second".format(won / 20f * 100))
        }
    }

    /** The five risks of docs/balance/checklist.md that the main report does not cover. */
    @Test fun risks() {
        if (runs == 0 || Integer.getInteger("balance.builds", 0) > 0) return
        val z = ActOneZone.WHITE_FORD
        fun still(n: Int) = List(n) { foe(it + 1L, ArenaEnemyType.WARLOCK, -0.1f + 0.1f * it, -0.05f, z, still = true, life = 1e6f) }
        // The same 60 points in Strength or in Focus
        for ((name, sk) in listOf("Cleave" to listOf(c), "Bolt" to listOf(b), "Flame Wave" to listOf(f), "All three" to all, "Shockwave" to listOf(SkillGemId.SHOCKWAVE), "Brinehook" to listOf(SkillGemId.BRINEHOOK))) for (w in listOf(Way.NEVER, Way.WHITE)) {
            fun d(st: Float, fo: Float) = mid((0 until runs).map { i -> fight(hero(20, sk).let { it.copy(player = it.player.copy(gemStats = HeroStats(strength = st, focus = fo)).withGear(it.equipped)) }, still(2), sk, w, 60f, i, true).dealt / 60f })
            val none = d(0f, 0f); row("60 points, $name, $w", "bare %.0f dps, Strength %+.0f%%, Focus %+.0f%%".format(none, (d(60f, 0f) / none - 1) * 100, (d(0f, 60f) / none - 1) * 100))
        }
        // Red as often as it goes
        for ((name, tree) in listOf("no tree" to emptySet(), "The quick dips" to PassiveTree.builds[4].ids.toSet())) for (n in listOf(1, 5)) for (heat in listOf(0f, StatRules.MAX_HEAT)) {
            val l = fight(hero(36, all, tree).let { it.copy(player = it.player.copy(gemStats = HeroStats(heat = heat)).withGear(it.equipped)) }, still(n), all, Way.RED, 60f, 1, true)
            row("Red at once, $name, $n enemies, heat gain +%.0f%%".format(heat * 100), "${l.quenches.sum()} quenches a minute, one every %.1f s".format(60f / l.quenches.sum().coerceAtLeast(1)))
        }
        // Crits
        for (cr in listOf(0f, 0.25f, 0.5f)) { val l = (0 until runs).map { i -> fight(hero(20, all).let { it.copy(player = it.player.copy(critChance = cr)) }, still(2), all, Way.FOLDS5, 60f, i, true) }; row("Crit chance %.0f%%".format(cr * 100), "%.0f dps, burst %.0f".format(mid(l.map { it.dealt / 60f }), l.maxOf { it.burst } / 2)) }
    }
}

package com.example

import com.example.data.models.*
import com.example.data.repository.HeroLoadout
import com.example.ui.viewmodels.ArenaEngine
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.assertTrue
import org.junit.Test

/** A small measurement: how long a hero that cannot be hurt needs for one pack. Bots only, so it says nothing about fun. */
class SkillBalanceTest {
    private fun pack(dice: Random): List<ArenaEnemy> = List(12) { i ->
        val type = if (i < 9) ArenaEnemyType.IMP else if (i < 11) ArenaEnemyType.SHIELDBEARER else ArenaEnemyType.BRUTE
        // Mixed health, or one quench that just kills an imp would decide everything
        val hp = type.baseHp * (2f + dice.nextFloat() * 3f)
        ArenaEnemy(i + 1L, type, -0.35f + dice.nextFloat() * 0.7f, -0.75f + dice.nextFloat() * 0.5f, hp, hp, 0f, type.speed)
    }

    /** Seconds until the pack is gone. [use] picks what to press. [pin] holds the blade at one heat. */
    private fun big(dice: Random) = listOf(ArenaEnemy(1L, ArenaEnemyType.MENDER, dice.nextFloat() * 0.2f, -0.4f, 1800f, 1800f, 0f, 0.2f))

    /** Few and far between, and they keep their distance. */
    private fun spread(dice: Random) = List(6) { i ->
        ArenaEnemy(i + 1L, ArenaEnemyType.WARLOCK, -0.9f + 0.36f * i, -0.7f + dice.nextFloat() * 1.2f, 160f, 160f, 0f, 0.3f)
    }

    private fun clear(skills: List<SkillGemId>, supports: Map<SkillGemId, List<SupportGemId>>, pin: Float?, foes: (Random) -> List<ArenaEnemy> = ::pack, use: (ArenaState) -> ArenaState): Float {
        var total = 0f
        val runs = Integer.getInteger("balance.runs", 4)
        repeat(runs) { n ->
            val dice = Random(n)
            MobBrain.dice = Random(n + 100)
            var s = ArenaState.initial(HeroLoadout(heroLevel = 12, gems = GemLoadout(skills, supports, SupportGemId.entries.toSet(), abilities = AbilityRules.found.toSet())))
            s = s.copy(player = s.player.copy(x = 0f, y = 0.4f, heat = pin ?: 0f), enemies = foes(dice))
            var t = 0f
            while (s.enemies.isNotEmpty() && t < 90f) {
                s = s.copy(player = s.player.copy(invulnTimer = 9f, hp = s.player.maxHp, heat = pin ?: s.player.heat, whiteTimer = if (pin != null) 0f else s.player.whiteTimer))
                val e = s.enemies.minByOrNull { hypot(it.x - s.player.x, it.y - s.player.y) }!!
                val d = hypot(e.x - s.player.x, e.y - s.player.y)
                s = use(s)
                val go = if (d > 0.28f) 1f / d else 0f
                s = ArenaEngine.step(s, 0.025f, (e.x - s.player.x) * go, (e.y - s.player.y) * go)
                t += 0.025f
            }
            total += t
        }
        MobBrain.dice = Random.Default
        return total / runs
    }

    private fun near(s: ArenaState, r: Float) = s.enemies.count { hypot(it.x - s.player.x, it.y - s.player.y) < r }
    private fun press(vararg k: SkillGemId): (ArenaState) -> ArenaState = { s -> k.fold(s) { a, b -> ArenaEngine.castSkill(a, b) } }
    private fun atWhite(folds: Int): (ArenaState) -> ArenaState = { s ->
        val p = s.player
        if (HeatRules.stage(p.heat) == HeatStage.WHITE && (p.folds >= folds || p.whiteTimer > 4f) && near(s, 0.7f) > 0) ArenaEngine.triggerQuench(s) else s
    }

    private fun atOrange(s: ArenaState) = if (s.player.heat >= 85f && near(s, 0.5f) > 0) ArenaEngine.triggerQuench(s) else s

    @Test fun skillsAtEachHeat() {
        val heats = listOf("cold" to 10f, "red" to 40f, "orange" to 75f, "white" to 95f)
        println("BALANCE one skill alone, seconds for a pack of 12")
        for (k in SkillGemId.entries) println("BALANCE $k " + heats.joinToString { (n, h) -> "$n %.1f".format(clear(listOf(k), emptyMap(), h, use = press(k))) })
        val (bolt, flame) = SkillGemId.entries.filter { it.act == 0 }.drop(1).map { k ->
            heats.map { (_, h) -> clear(listOf(SkillGemId.CLEAVE, k), emptyMap(), h, use = press(SkillGemId.CLEAVE, k)) }
                .also { t -> println("BALANCE CLEAVE and $k " + heats.indices.joinToString { "${heats[it].first} %.1f".format(t[it]) }) }
        }
        // Loose on purpose: few runs and real dice. With 40 runs the two are within about a fourth of each other
        for (i in heats.indices) assertTrue("${heats[i].first}: ${bolt[i]} against ${flame[i]}", bolt[i] / flame[i] in 0.6f..1.6f)
    }

    @Test fun waysToPlay() {
        val (c, b, f) = SkillGemId.entries
        val ways = mapOf<String, Pair<List<SkillGemId>, (ArenaState) -> ArenaState>>(
            "Cleave, never quench" to (listOf(c) to press(c)),
            "Cleave, quench at 3 folds" to (listOf(c) to { s -> atWhite(3)(press(c)(s)) }),
            "Cleave, quench at 85 heat" to (listOf(c) to { s -> atOrange(press(c)(s)) }),
            "Cleave and Bolt at once" to (listOf(c, b) to { s -> atWhite(3)(press(c, b)(s)) }),
            "Cleave and Bolt, only to feed" to (listOf(c, b) to { s -> atWhite(3)(if (s.player.heat < 60f) press(c, b)(s) else press(c)(s)) }),
            "Cleave and Flame at once" to (listOf(c, f) to { s -> atWhite(3)(press(c, f)(s)) }),
            "Cleave and Flame, only to feed" to (listOf(c, f) to { s -> atWhite(3)(if (s.player.heat < 60f) press(c, f)(s) else press(c)(s)) }),
            "Cleave, Bolt and Flame, never quench" to (listOf(c, b, f) to press(c, b, f)),
            "All three and quench at 85 heat" to (listOf(c, b, f) to { s -> atOrange(press(c, b, f)(s)) }),
            "All three, only to feed, 3 folds" to (listOf(c, b, f) to { s -> atWhite(3)(if (s.player.heat < 60f) press(c, b, f)(s) else press(c)(s)) }),
            "All three, kept at white, 3 folds" to (listOf(c, b, f) to { s -> atWhite(3)(if (s.player.heat < 90f) press(c, b, f)(s) else press(c)(s)) }),
            "All three and quench as soon as white" to (listOf(c, b, f) to { s -> atWhite(0)(press(c, b, f)(s)) }),
            "All three and quench at 5 folds" to (listOf(c, b, f) to { s -> atWhite(5)(press(c, b, f)(s)) }),
            "All three and quench at 3 folds" to (listOf(c, b, f) to { s -> atWhite(3)(press(c, b, f)(s)) })
        )
        for ((n, w) in ways) println("BALANCE way %-38s pack %.1f, one big %.1f, spread %.1f".format(n, clear(w.first, emptyMap(), null, use = w.second), clear(w.first, emptyMap(), null, ::big, w.second), clear(w.first, emptyMap(), null, ::spread, w.second)))
    }

    @Test fun supportsOneByOne() {
        val (c, b, f) = SkillGemId.entries
        for (k in listOf(c, b, f)) {
            val times = (listOf<SupportGemId?>(null) + SupportGemId.entries.filter { GemRules.fits(k, it) }).associateWith { u ->
                clear(listOf(c, b, f), mapOf(k to listOfNotNull(u)), null) { s ->
                    atWhite(3)(press(c, b, f)(s))
                }
            }
            println("BALANCE supports on $k: " + times.entries.joinToString { "${it.key ?: "none"} %.1f".format(it.value) })
            val plain = times.getValue(null)
            for ((u, t) in times) assertTrue("$u on $k: $t against $plain", t > plain * 0.6f && t < plain * 1.6f)
        }
    }

    /** Shells only give way to an orange or white quench. */
    private fun crack(s: ArenaState) =
        if (s.player.heat >= 60f && s.enemies.any { it.shell && it.awake && hypot(it.x - s.player.x, it.y - s.player.y) < 0.5f }) ArenaEngine.triggerQuench(s) else s

    /** A whole zone for a hero that walks to the nearest enemy, quenches at white and is never hurt.
     *  With Cleave he waits for three folds. A hot spell leaves white, so without Cleave he quenches at once. */
    private fun zone(skills: List<SkillGemId>, supports: Map<SkillGemId, List<SupportGemId>> = emptyMap(), level: Int = 6, zone: ActOneZone = ActOneZone.OLD_MINE, least: Int = 1): Float {
        var total = 0f
        val runs = maxOf(least, Integer.getInteger("balance.zones", 1))
        repeat(runs) { n ->
            MobBrain.dice = Random(n)
            val act = ActOneProgress(clearedZones = ActOneZone.entries.toSet(), acceptedQuests = ActOneQuest.entries.toSet())
            var s = ArenaEngine.startZone(ArenaState.initial(HeroLoadout(heroLevel = level, act = act, gems = GemLoadout(skills, supports, SupportGemId.entries.toSet(), abilities = AbilityRules.found.toSet()))), zone)
            val nav = MapNav(s.map!!)
            var t = 0f
            var fight = 0f
            val stages = FloatArray(4)
            while (s.phase == ArenaPhase.PLAYING && t < 400f) {
                val p = s.player
                s = s.copy(player = p.copy(invulnTimer = 9f, hp = p.maxHp))
                val e = s.enemies.minByOrNull { hypot(it.x - p.x, it.y - p.y) + if (nav.apart(p.x, p.y, it.x, it.y)) 1f else 0f }
                var mx = 0f
                var my = 0f
                if (e != null) {
                    val d = hypot(e.x - p.x, e.y - p.y)
                    val seen = nav.clear(p.x, p.y, e.x, e.y)
                    // A Bolt can be shot from afar, the others need to stand close
                    val reach = if (skills == listOf(SkillGemId.BOLT)) 0.5f else 0.3f
                    val use = if (skills == listOf(SkillGemId.FLAME_WAVE)) 0.5f else reach + 0.4f
                    if (e.awake) { fight += 0.03f; stages[HeatRules.stage(p.heat).ordinal] += 0.03f }
                    if (seen && e.awake && d < use) s = crack(atWhite(if (SkillGemId.CLEAVE in skills) 3 else 0)(press(*skills.toTypedArray())(s)))
                    if (d > reach || !seen || !e.awake) {
                        val (tx, ty) = nav.toward(p.x, p.y, e.x, e.y)
                        val q = hypot(tx - p.x, ty - p.y).coerceAtLeast(0.01f)
                        mx = (tx - p.x) / q
                        my = (ty - p.y) / q
                    }
                }
                s = ArenaEngine.step(s, 0.03f, mx, my)
                t += 0.03f
            }
            total += t
            if (System.getProperty("balance.zones") != null && level == 6) println("  $zone ${skills.map { it.name }} %.0f s, fighting %.0f, stages %s, quenches %d".format(t, fight, stages.joinToString("/") { "%.0f".format(it) }, s.player.quenches))
        }
        MobBrain.dice = Random.Default
        return total / runs
    }

    @Test fun oneSkillCarriesAZone() {
        for (z in listOf(ActOneZone.entries[1], ActOneZone.entries[2])) {
            val times = SkillGemId.entries.associateWith { zone(listOf(it), zone = z, least = 3) } // One run differs by half with the rooms it gets
            println("BALANCE zone $z alone: " + times.entries.joinToString { "${it.key} %.0f".format(it.value) } + ", all three %.0f".format(zone(SkillGemId.entries.filter { it.act == 0 }, zone = z)))
            val own = times.filterKeys { it.act == 0 }.values
            assertTrue("$times", own.max() < own.min() * 1.6f)
            // The found ones are helpers in a set of four: slower alone, never hopeless
            assertTrue("$times", times.values.max() < own.min() * 2f)
        }
    }

    @Test fun supportsOverAZone() {
        for (k in SkillGemId.entries) println("BALANCE zone $k alone with: none %.0f, ".format(zone(listOf(k), level = 12)) +
            SupportGemId.entries.filter { GemRules.fits(k, it) }.joinToString { "$it %.0f".format(zone(listOf(k), mapOf(k to listOf(it)), 12)) })
    }
}

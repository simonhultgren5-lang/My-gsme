/*
 * Simulated players for the arena rules. Not part of the app.
 *
 *   levels [runs]        win rate, time, hits per enemy, health lost, drops and levels gained per hero level
 *   gear                 average hit against Imp health per level
 *   chain [chains] [runs]  a new hero who keeps level, loot and gems from run to run
 *   skills               damage per second of every skill with every set of supports, one target and ten
 *   clear                seconds a walking hero needs to kill a spread-out group, per set of supports
 *   effects              what each legendary adds, and how many bolts of Split hit at each distance
 *   stress               all legendaries and supports against 40 enemies: damage, healing, objects alive, NaN
 *   saves                random and damaged saves
 *   checks               single rules that are easy to get wrong (dungeon health, Might, forge limits, dead enemies)
 *
 * SIM_NO_GEMS=1 plays with the starting gems only, SIM_FPS=60 with 60 steps a second.
 *
 * Compile together with the game rules (see tools/sim/README.md) and run: java -cp ... ArenaSimKt <mode>
 */
import com.example.data.models.*
import com.example.data.repository.GrindSimulatorEngine
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import kotlin.math.hypot
import kotlin.random.Random

/** 30 steps a second, or what SIM_FPS says. Freezes (hit stop) last whole frames, so check those at 60. */
val DT = 1f / (System.getenv("SIM_FPS")?.toFloat() ?: 30f)
const val MAGIC_FIND = 25f // what the app starts the arena with
const val TAP_GAP = 0.15f  // one thumb on the skill buttons: at most about 6-7 taps a second
const val REACTION = 0.25f // seconds before the careful bot reacts to a warning

enum class Bot { ATTACK, DODGE }

fun f(v: Double, d: Int = 1): String = String.format(java.util.Locale.US, "%.${d}f", v)
fun List<Double>.avg() = if (isEmpty()) 0.0 else average()
fun dist(ax: Float, ay: Float, bx: Float, by: Float) = hypot(ax - bx, ay - by)

// ---------------------------------------------------------------- hero setup

/** Fills every slot and socket the hero has, with a random fitting support in each socket. */
fun randomGems(level: Int, start: GemLoadout = GemLoadout()): GemLoadout {
    var g = GemRules.normalize(start, level)
    if (System.getenv("SIM_NO_GEMS") != null) return g // a player who never opens the gem screen
    SkillGemId.entries.forEach { if (it !in g.skills) g = GemRules.toggleSkill(g, it, level) }
    SupportGemId.entries.shuffled().forEach { s ->
        if (g.ownerOf(s) == null) g.skills.shuffled().firstOrNull {
            GemRules.fits(it, s) && g.supportsOf(it).size < GemRules.supportSockets(level)
        }?.let { g = GemRules.toggleSupport(g, it, s, level) }
    }
    return g
}

/** One run's worth of drops at a level, using the same rolls as the engine. */
fun dropsOfOneRun(level: Int): List<LootItem> {
    val out = mutableListOf<LootItem>()
    val signature = level > 10 && Random.nextFloat() < 0.08f
    out += if (signature) GrindSimulatorEngine.rollLegendary(LegendaryId.MAGMA_REAVER, level)
    else GrindSimulatorEngine.rollLoot(MAGIC_FIND + 115f, 22, true, level)
    out += GrindSimulatorEngine.rollLoot(MAGIC_FIND + 115f, 22, true, level)
    val kills = 19 + 3 * LootBalanceConfig.extraEnemiesPerWave(level)
    repeat(kills) {
        val chance = if (Random.nextFloat() < 0.3f) 0.127f else 0.03f
        if (Random.nextFloat() < chance) out += GrindSimulatorEngine.rollLoot(MAGIC_FIND, it % 14, true, level)
    }
    return out
}

/** Gear a hero of this level would have found on the way: one run per level, two after level 10. */
fun naturalHero(level: Int): HeroLoadout {
    var s = ArenaState.initial(1, MAGIC_FIND)
    for (l in 1 until level) repeat(if (l > 10) 2 else 1) {
        s = ArenaEngine.equipBestGear(s.copy(backpack = dropsOfOneRun(l))).copy(backpack = emptyList())
    }
    return HeroLoadout(equipped = s.equipped, heroLevel = level, gems = randomGems(level))
}

// ---------------------------------------------------------------- bots

class Pilot(val bot: Bot) {
    private var tapCd = 0f
    private var warnedFor = 0f

    private fun inReach(s: ArenaState, skill: SkillGemId, d: Float, r: Float): Boolean {
        val area = s.gems.modsFor(skill).areaMult
        return when (skill) {
            SkillGemId.CLEAVE -> d <= s.player.cleaveRange * area + r
            SkillGemId.FLAME_WAVE -> d <= GemRules.FLAME_WAVE_RANGE * area + r
            SkillGemId.BOLT -> true
        }
    }

    fun act(s0: ArenaState): ArenaState {
        var s = s0
        val p = s.player
        val near = s.enemies.minByOrNull { dist(it.x, it.y, p.x, p.y) }
        var mx = 0f
        var my = 0f
        if (near != null) {
            val d = dist(near.x, near.y, p.x, p.y)
            if (d > p.cleaveRange * 0.75f) { mx = (near.x - p.x) / d; my = (near.y - p.y) / d }
        } else s.groundLoot.minByOrNull { dist(it.x, it.y, p.x, p.y) }?.let {
            val d = dist(it.x, it.y, p.x, p.y).coerceAtLeast(0.01f)
            mx = (it.x - p.x) / d; my = (it.y - p.y) / d
        }

        if (bot == Bot.DODGE) {
            var wantDash = false
            val slam = s.enemies.firstOrNull { it.telegraphTimer > 0f && dist(it.x, it.y, p.x, p.y) < it.telegraphRadius + 0.05f }
            warnedFor = if (slam != null) warnedFor + DT else 0f
            if (slam != null && warnedFor > REACTION) {
                val d = dist(slam.x, slam.y, p.x, p.y).coerceAtLeast(0.01f)
                mx = (p.x - slam.x) / d; my = (p.y - slam.y) / d
                // Do not run into a wall
                if (p.x + mx * 0.3f !in -0.92f..0.92f) { mx = 0f; my = if (my >= 0f) 1f else -1f }
                if (p.y + my * 0.3f !in -0.92f..0.92f) { my = 0f; mx = if (mx >= 0f) 1f else -1f }
                wantDash = slam.telegraphRadius + 0.05f - d > p.moveSpeed * slam.telegraphTimer
            } else s.projectiles.filter { !it.fromPlayer && it.life < 2.2f - REACTION }.firstOrNull { b ->
                val rx = p.x - b.x; val ry = p.y - b.y
                val v2 = b.vx * b.vx + b.vy * b.vy
                val t = (rx * b.vx + ry * b.vy) / v2
                t in 0f..0.45f && dist(b.x + b.vx * t, b.y + b.vy * t, p.x, p.y) < 0.085f + b.radius + 0.03f
            }?.let { b ->
                val v = hypot(b.vx, b.vy)
                val side = if ((p.x - b.x) * -b.vy + (p.y - b.y) * b.vx >= 0f) 1f else -1f
                mx = -b.vy / v * side; my = b.vx / v * side
                wantDash = dist(b.x, b.y, p.x, p.y) < 0.22f
            } ?: run {
                val crowd = s.enemies.count { it.type != ArenaEnemyType.WARLOCK && dist(it.x, it.y, p.x, p.y) < 0.24f }
                if (crowd >= 3 || (crowd >= 1 && p.hp < p.maxHp * 0.35f)) {
                    // Break out through the emptiest side
                    val best = (0 until 8).map { it * Math.PI.toFloat() / 4f }.maxByOrNull { a ->
                        val tx = (p.x + kotlin.math.cos(a) * 0.45f); val ty = (p.y + kotlin.math.sin(a) * 0.45f)
                        if (tx !in -0.9f..0.9f || ty !in -0.9f..0.9f) -1f
                        else s.enemies.minOf { dist(it.x, it.y, tx, ty) }
                    }!!
                    mx = kotlin.math.cos(best); my = kotlin.math.sin(best); wantDash = true
                }
            }
            if (wantDash && p.dashCd <= 0f && p.invulnTimer <= 0f) s = ArenaEngine.triggerDash(s, mx, my)
        } else if (near != null && dist(near.x, near.y, p.x, p.y) > 0.8f && p.dashCd <= 0f) {
            s = ArenaEngine.triggerDash(s, mx, my) // only to close the distance
        }

        tapCd -= DT
        if (tapCd <= 0f && near != null) {
            val d = dist(near.x, near.y, p.x, p.y)
            // Longest cooldown first
            val ready = s.gems.skills.sortedByDescending { it.ordinal }.firstOrNull {
                inReach(s, it, d, near.type.radius) && when (it) {
                    SkillGemId.CLEAVE -> p.cleaveCd
                    SkillGemId.BOLT -> p.boltCd
                    SkillGemId.FLAME_WAVE -> p.flameCd
                } <= 0f
            }
            if (ready != null) { s = ArenaEngine.castSkill(s, ready); tapCd = TAP_GAP }
        }
        return ArenaEngine.step(s, DT, mx, my)
    }
}

class RunResult(
    val end: ArenaState, val won: Boolean, val seconds: Double, val lostPct: Double, val drops: List<LootItem>,
    val levels: Int, val xpEarned: Double, val frozenShare: Double, val swaps: Int, val timedOut: Boolean
)

fun playRun(start: ArenaState, bot: Bot, equipDrops: Boolean = false, boons: Boolean = true): RunResult {
    var s = start
    val pilot = Pilot(bot)
    val seen = HashMap<String, LootItem>()
    var real = 0.0; var frozen = 0.0; var lost = 0.0; var xp = 0.0; var swaps = 0
    while (real < 400.0) {
        val before = s
        s = pilot.act(s)
        real += DT
        if (before.hitStopRemaining > 0f) frozen += DT
        if (s.player.hp < before.player.hp) lost += (before.player.hp - s.player.hp) / before.player.maxHp
        xp += (s.player.xp - before.player.xp + if (s.player.level > before.player.level) before.player.xpToNext else 0f)
        s.groundLoot.forEach { seen[it.item.id] = it.item }
        s.collectedLoot.forEach { seen[it.id] = it }
        if (equipDrops && s.collectedLoot.size > before.collectedLoot.size) {
            val worn = s.equipped
            s = ArenaEngine.equipBestGear(s)
            swaps += s.equipped.count { worn[it.key]?.id != it.value.id }
        }
        if (s.phase == ArenaPhase.LEVEL_UP) {
            s = ArenaEngine.chooseBoon(s, s.boonChoices.random())
            s = s.copy(gems = randomGems(s.player.level, s.gems))
        }
        if (s.phase == ArenaPhase.VICTORY || s.phase == ArenaPhase.DEFEAT) break
    }
    return RunResult(s, s.phase == ArenaPhase.VICTORY, real, lost * 100, seen.values.toList(),
        s.player.level - start.player.level, xp, frozen / real, swaps, s.phase == ArenaPhase.PLAYING)
}

// ---------------------------------------------------------------- 1-2: levels

/** Cleaves needed for a fresh enemy of this type, with the hero's gear at the start of a run. */
fun cleavesToKill(hero: HeroLoadout, type: ArenaEnemyType, wave: Int): Int {
    val hp = type.baseHp * (1f + (wave - 1) * 0.28f) * LootBalanceConfig.enemyHpScale(hero.heroLevel)
    var s = ArenaState.initial(hero.heroLevel, 0f, hero.copy(gems = GemLoadout())).copy(spawnQueue = 0,
        enemies = listOf(ArenaEnemy(1, type, 0.1f, 0.2f, hp, hp, 0f, 0f)))
    var n = 0
    while (s.enemies.isNotEmpty() && s.enemies[0].hp > 0f && n < 500) {
        s = ArenaEngine.triggerCleave(s.copy(player = s.player.copy(cleaveCd = 0f), hitStopRemaining = 0f)); n++
    }
    return n
}

fun levels(runs: Int) {
    if (System.getenv("SIM_NO_GEMS") != null) println("(starting gems only: Cleave and Bolt, no supports)")
    println("bot level | win% time_s | cleaves per Imp w1/w3, Brute w1/w3 | hp lost % | drops | levels gained | xp per run / needed | hit-stop % | wave at death")
    for (bot in Bot.entries) for (level in listOf(1, 3, 5, 8, 10, 15, 20, 30, 40)) {
        val heroes = List(runs) { naturalHero(level) }
        val r = heroes.map { playRun(ArenaState.initial(level, MAGIC_FIND, it), bot) }
        fun cl(t: ArenaEnemyType, w: Int) = f(heroes.map { cleavesToKill(it, t, w).toDouble() }.avg())
        println("$bot $level | ${f(r.count { it.won } * 100.0 / runs, 0)} ${f(r.map { it.seconds }.avg(), 0)} | " +
            "${cl(ArenaEnemyType.IMP, 1)}/${cl(ArenaEnemyType.IMP, 3)}, ${cl(ArenaEnemyType.BRUTE, 1)}/${cl(ArenaEnemyType.BRUTE, 3)} | " +
            "${f(r.map { it.lostPct }.avg(), 0)} | ${f(r.map { it.drops.size.toDouble() }.avg())} | ${f(r.map { it.levels.toDouble() }.avg(), 2)} | " +
            "${f(r.map { it.xpEarned }.avg(), 0)} / ${f(75 * Math.pow(1.32, level - 1.0), 0)} | ${f(r.map { it.frozenShare * 100 }.avg())} | " +
            "${r.filter { !it.won }.groupingBy { it.end.wave }.eachCount().toSortedMap()}" +
            (if (r.any { it.timedOut }) " TIMEOUT ${r.count { it.timedOut }}" else ""))
    }
}

/** Average Cleave hit with natural gear next to Imp health, to see where gear outruns the enemies. */
fun gear() {
    println("level | average Cleave hit, without legendaries | Imp health | hits per Imp | attack speed | heroes with a legendary | haste for the cap is 89")
    for (level in listOf(1, 5, 8, 10, 11, 12, 13, 15, 20, 30, 40)) {
        val h = List(300) { naturalHero(level) }
        fun hit(e: Map<EquipmentSlot, LootItem>) = LootBalanceConfig.computeHeroStats(level, e).let { it.attackPower.toDouble() * (1 + it.critChance * (it.critMultiplier - 1)) }
        val a = h.map { hit(it.equipped) }.avg(); val hp = 42.0 * LootBalanceConfig.enemyHpScale(level)
        println("$level | ${f(a, 0)}, ${f(h.map { x -> hit(x.equipped.filterValues { it.legendaryId == null }) }.avg(), 0)} | ${f(hp, 0)} | ${f(hp / a, 2)} | " +
            "${f(h.map { LootBalanceConfig.computeHeroStats(level, it.equipped).attackSpeedMultiplier.toDouble() }.avg(), 2)} | ${h.count { x -> x.equipped.values.any { it.legendaryId != null } } * 100 / 300}%")
    }
    println("four legendaries at level 15: haste ${f(List(50) { legendaryHero(15, LegendaryId.MAGMA_REAVER, 0).player.attributes.haste.toDouble() }.avg(), 0)}")
}

// ---------------------------------------------------------------- chain of runs

/** carryXp simulates saving experience between runs, which the game does not do. */
fun chain(chains: Int, runs: Int, carryXp: Boolean) {
    for (bot in Bot.entries) {
        val levelAfter = Array(runs) { mutableListOf<Double>() }
        val wonAt = Array(runs) { mutableListOf<Double>() }
        val timeAt = Array(runs) { mutableListOf<Double>() }
        val runsTo10 = mutableListOf<Int>(); val minutesTo10 = mutableListOf<Double>()
        val lostXp = mutableListOf<Double>(); val swaps = mutableListOf<Double>(); val noDrop = mutableListOf<Double>()
        repeat(chains) {
            var load = InventoryRepository.defaultStarterLoadout()
            var xp = 0f; var minutes = 0.0; var reached = false; var sw = 0
            for (i in 0 until runs) {
                // Like the app: encode and decode between runs
                load = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(load.copy(gems = randomGems(load.heroLevel, load.gems))))
                var s = ArenaState.initial(load.heroLevel, MAGIC_FIND, load)
                if (carryXp) s = s.copy(player = s.player.copy(xp = xp))
                val r = playRun(s, bot, equipDrops = true)
                xp = r.end.player.xp; minutes += r.seconds / 60; sw += r.swaps
                if (i < 20) { lostXp += r.end.player.xp.toDouble() / r.xpEarned.coerceAtLeast(1.0) * 100; noDrop += if (r.drops.isEmpty()) 100.0 else 0.0 }
                load = r.end.toLoadout()
                levelAfter[i] += load.heroLevel.toDouble(); wonAt[i] += if (r.won) 100.0 else 0.0; timeAt[i] += r.seconds
                if (!reached && load.heroLevel >= 10) { reached = true; runsTo10 += i + 1; minutesTo10 += minutes }
            }
            swaps += sw.toDouble()
        }
        println("--- $bot, $chains chains of $runs runs, xp ${if (carryXp) "SAVED (not in the game)" else "lost between runs (as in the game)"}")
        for (i in (0 until runs).filter { it < 10 || it % 5 == 4 }) println("run ${i + 1}: level ${f(levelAfter[i].avg())} (min ${levelAfter[i].min().toInt()}, max ${levelAfter[i].max().toInt()}), win ${f(wonAt[i].avg(), 0)}%, ${f(timeAt[i].avg(), 0)} s")
        println("reached level 10: ${runsTo10.size}/$chains, runs needed avg ${f(runsTo10.map { it.toDouble() }.avg())}, median ${runsTo10.sorted().getOrNull(runsTo10.size / 2)}, play minutes ${f(minutesTo10.avg())}")
        println("xp thrown away at run end: ${f(lostXp.avg(), 0)}% of what was earned; upgrades equipped per chain ${f(swaps.avg())}; runs without any drop ${f(noDrop.avg(), 0)}%")
    }
}

// ---------------------------------------------------------------- 3: skills and supports

fun dummies(n: Int, type: ArenaEnemyType = ArenaEnemyType.BRUTE, hp: Float = 1_000_000f) = (0 until n).map {
    val a = it * 2.4f
    ArenaEnemy(1000L + it, type, kotlin.math.cos(a) * (0.12f + it * 0.012f), 0.05f + kotlin.math.sin(a) * (0.12f + it * 0.012f), hp, hp, 0f, type.speed)
}

class Meter(val dps: Double, val hps: Double, val texts: Int, val particles: Int, val shots: Int, val other: Int,
    val frozen: Double, val growth: Double, val bad: Boolean, val msPerStep: Double, val casts: Double, val procs: String)

/** Lets the hero stand and use every equipped skill as soon as it is ready. Health is refilled, so nothing dies. */
fun measure(start: ArenaState, seconds: Float, refill: Float = 1_000_000f, taps: Boolean = false): Meter {
    var s = start
    val n = (seconds / DT).toInt()
    var dmg = 0.0; var heal = 0.0; var t = 0; var pa = 0; var sh = 0; var o = 0; var frozen = 0; var bad = false; var casts = 0
    var firstHalf = 0; var secondHalf = 0; var tapCd = 0f; var spin = 0; var rift = 0
    val t0 = System.nanoTime()
    repeat(n) { i ->
        if (s.hitStopRemaining > 0f) frozen++
        tapCd -= DT
        s = s.copy(enemies = s.enemies.map { it.copy(hp = refill, enraged = false) }, player = s.player.copy(hp = s.player.maxHp * 0.3f))
        for (k in s.gems.skills.sortedByDescending { it.ordinal }) {
            val cd = when (k) { SkillGemId.CLEAVE -> s.player.cleaveCd; SkillGemId.BOLT -> s.player.boltCd; SkillGemId.FLAME_WAVE -> s.player.flameCd }
            if (cd <= 0f && (!taps || tapCd <= 0f)) { s = ArenaEngine.castSkill(s, k); casts++; tapCd = TAP_GAP }
        }
        s = ArenaEngine.step(s, DT, 0f, 0f)
        dmg += s.enemies.sumOf { (refill - it.hp).toDouble() }
        heal += (s.player.hp - s.player.maxHp * 0.3f).toDouble() / s.player.maxHp * 100
        if (s.player.bladestormTimer > 0f) spin++
        if (s.voidRifts.isNotEmpty()) rift++
        t = maxOf(t, s.floatingTexts.size); pa = maxOf(pa, s.particles.size); sh = maxOf(sh, s.projectiles.size)
        o = maxOf(o, s.slashArcs.size + s.lightningArcs.size + s.voidRifts.size + s.flameWaves.size + s.pendingEchoes.size)
        val objects = s.floatingTexts.size + s.particles.size + s.projectiles.size + s.slashArcs.size + s.lightningArcs.size + s.pendingEchoes.size
        if (i < n / 2) firstHalf = maxOf(firstHalf, objects) else secondHalf = maxOf(secondHalf, objects)
        if (s.player.hp.isNaN() || s.player.x.isNaN() || s.enemies.any { it.hp.isNaN() || it.x.isNaN() || it.y.isNaN() || it.hp.isInfinite() }) bad = true
        if (s.phase != ArenaPhase.PLAYING) s = s.copy(phase = ArenaPhase.PLAYING)
    }
    return Meter(dmg / seconds, heal / seconds, t, pa, sh, o, frozen * 100.0 / n, secondHalf.toDouble() / firstHalf.coerceAtLeast(1), bad,
        (System.nanoTime() - t0) / 1e6 / n, casts / seconds.toDouble(), "spin ${spin * 100 / n}% rift ${rift * 100 / n}%")
}

fun <T> subsets(l: List<T>): List<List<T>> = l.fold(listOf(emptyList())) { acc, x -> acc + acc.map { it + x } }

fun skills() {
    for (level in listOf(5, 12, 30)) {
        println("--- level $level, average of 24 heroes with natural gear (no legendaries), 25 s each")
        println("skill + supports | dps one target (x Cleave) | dps ten targets (x Cleave) | hit-stop %")
        val heroes = List(24) { naturalHero(level).let { h -> h.copy(equipped = h.equipped.filterValues { it.legendaryId == null }) } }
        var base1 = 0.0; var base10 = 0.0
        fun line(name: String, g: GemLoadout) {
            fun m(n: Int) = heroes.map { h ->
                measure(ArenaState.initial(30, 0f, h.copy(gems = g)).copy(gems = g, spawnQueue = 0, enemies = dummies(n))
                    .let { it.copy(player = it.player.copy(x = 0f, y = 0.05f)) }, 25f)
            }
            val a = m(1); val b = m(10)
            val one = a.map { it.dps }.avg(); val ten = b.map { it.dps }.avg()
            if (base1 == 0.0) { base1 = one; base10 = ten }
            println("$name | ${f(one, 0)} (${f(one / base1, 2)}) | ${f(ten, 0)} (${f(ten / base10, 2)}) | ${f(a.map { it.frozen }.avg(), 0)} / ${f(b.map { it.frozen }.avg(), 0)}")
        }
        for (k in SkillGemId.entries) subsets(SupportGemId.entries.filter { GemRules.fits(k, it) }).forEach { sup ->
            line("$k ${sup.joinToString("+").ifEmpty { "alone" }}", GemLoadout(listOf(k), mapOf(k to sup)))
        }
        line("all three skills, no supports", GemLoadout(SkillGemId.entries))
    }
}

/** Like skills, but the hero walks and the enemies are spread out, so reach and knockback count. */
fun clear() {
    println("12 Brutes in a ring, only one skill; average seconds of 150 fights (lower is better)")
    for (level in listOf(5, 12, 30)) for (k in SkillGemId.entries) {
        println("L$level $k: " + subsets(SupportGemId.entries.filter { GemRules.fits(k, it) }).filter { it.size < 2 || it.size == 3 }.joinToString(" | ") { sup ->
            "${sup.joinToString("+").ifEmpty { "alone" }} " + f(List(150) {
                val g = GemLoadout(listOf(k), mapOf(k to sup))
                val h = naturalHero(level).let { x -> x.copy(equipped = x.equipped.filterValues { it.legendaryId == null }) }
                val hp = 105f * LootBalanceConfig.enemyHpScale(level)
                var s = ArenaState.initial(level, 0f, h).copy(gems = g, spawnQueue = 0, wave = 3, enemies = (0 until 12).map {
                    val a = it * 0.5236f + Random.nextFloat() * 0.3f; val r = 0.45f + Random.nextFloat() * 0.4f
                    ArenaEnemy(1000L + it, ArenaEnemyType.BRUTE, kotlin.math.cos(a) * r, kotlin.math.sin(a) * r, hp, hp, 0f, 0.34f)
                })
                val pilot = Pilot(Bot.ATTACK); var t = 0.0
                while (s.enemies.isNotEmpty() && t < 200) { s = pilot.act(s); s = s.copy(phase = ArenaPhase.PLAYING, player = s.player.copy(xp = 0f)); t += DT }
                t
            }.avg())
        })
    }
}

fun effects() {
    println("same legendary hero, effects switched on one by one; 40 enemies and one enemy, damage per second")
    for (level in listOf(15, 40)) for (haste in listOf(0, 200)) {
        val sets = listOf(emptySet<LegendaryId>()) + LegendaryId.entries.map { setOf(it) } + listOf(
            setOf(LegendaryId.MAGMA_REAVER, LegendaryId.STORMKEEPER, LegendaryId.FROSTBOUND_HEART, LegendaryId.BLOODFORGED_CROWN),
            setOf(LegendaryId.VOIDCALLER, LegendaryId.STORMKEEPER, LegendaryId.FROSTBOUND_HEART, LegendaryId.BLOODFORGED_CROWN))
        for (set in sets) {
            val r = listOf(40, 1).map { n -> List(10) {
                val h = legendaryHero(level, LegendaryId.MAGMA_REAVER, haste)
                measure(h.copy(player = h.player.copy(activeLegendaries = set), gems = GemLoadout(SkillGemId.entries), spawnQueue = 0, enemies = dummies(n)), 30f).dps
            }.avg() }
            println("L$level ${if (haste > 0) "haste cap" else "own haste"} ${set.joinToString("+") { it.name.take(6) }.ifEmpty { "no effects" }}: ${f(r[0], 0)} / ${f(r[1], 0)}")
        }
    }
    val split = GemLoadout(listOf(SkillGemId.BOLT), mapOf(SkillGemId.BOLT to listOf(SupportGemId.SPLIT)))
    println("Split at a distance, damage compared with a plain bolt on one target:")
    for (t in listOf(ArenaEnemyType.IMP, ArenaEnemyType.BRUTE, ArenaEnemyType.BOSS)) println("  $t: " + listOf(0.15f, 0.3f, 0.45f, 0.6f, 0.8f, 1f).joinToString { d ->
        fun one(g: GemLoadout) = List(600) {
            var s = ArenaState.initial(10, 0f, HeroLoadout(heroLevel = 10)).copy(gems = g, spawnQueue = 0, enemies = listOf(ArenaEnemy(1, t, 0f, 0.6f - d, 1e6f, 1e6f, 0f, 0f)))
            s = ArenaEngine.triggerBolt(s.copy(player = s.player.copy(y = 0.6f)))
            repeat(40) { s = ArenaEngine.step(s, DT, 0f, 0f) }
            1e6 - s.enemies[0].hp
        }.avg()
        "$d x${f(one(split) / one(GemLoadout(listOf(SkillGemId.BOLT))), 2)}"
    })
}

// ---------------------------------------------------------------- 4: loops and explosions

fun legendaryHero(level: Int, weapon: LegendaryId, haste: Int): ArenaState {
    val worn = listOf(weapon, LegendaryId.FROSTBOUND_HEART, LegendaryId.STORMKEEPER, LegendaryId.BLOODFORGED_CROWN)
        .map { GrindSimulatorEngine.rollLegendary(it, level) } +
        listOf(EquipmentSlot.CUIRASS, EquipmentSlot.RING).map { GrindSimulatorEngine.rollSpecific(RarityTier.UNIQUE, it, level) }
    val s = ArenaState.initial(level, 0f, HeroLoadout(heroLevel = level, equipped = worn.associateBy { it.slotType }))
    return ArenaEngine.recalculateStats(s.copy(player = s.player.copy(bonusHaste = haste, x = 0f, y = 0f)))
}

fun stress() {
    val setups = listOf(
        "supports spread" to mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN), SkillGemId.BOLT to listOf(SupportGemId.SPLIT, SupportGemId.ECHO), SkillGemId.FLAME_WAVE to listOf(SupportGemId.KINDLE)),
        "Cleave gets three" to mapOf(SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN, SupportGemId.ECHO, SupportGemId.KINDLE), SkillGemId.BOLT to listOf(SupportGemId.SPLIT)),
        "Bolt gets three" to mapOf(SkillGemId.BOLT to listOf(SupportGemId.SPLIT, SupportGemId.ECHO, SupportGemId.KINDLE), SkillGemId.CLEAVE to listOf(SupportGemId.WIDEN))
    )
    println("40 enemies that never die, haste at the cap, 60 s. 'boons' = 4 Smelted Arc, 5 bolts, 3 Tempered Edge")
    println("setup | dps, x Imp health of that level per second | heal %/s | most texts / particles / shots / other | hit-stop % | 2nd half / 1st half objects | NaN | ms per step | procs")
    for (level in listOf(15, 40, 100)) for (weapon in listOf(LegendaryId.MAGMA_REAVER, LegendaryId.VOIDCALLER)) for ((name, sup) in setups) for (boons in listOf(false, true)) {
        if (level != 40 && name != "Cleave gets three") continue
        var s = legendaryHero(level, weapon, 200)
        if (boons) s = ArenaEngine.recalculateStats(s.copy(player = s.player.copy(cleaveRange = 0.44f * 1.3f * 1.3f * 1.3f * 1.3f, boltCount = 5, bonusCritChance = 0.3f, bonusDex = 30)))
        s = s.copy(gems = GemLoadout(SkillGemId.entries, sup), spawnQueue = 0, enemies = dummies(40))
        val m = measure(s, 60f)
        println("L$level $weapon, $name${if (boons) ", boons" else ""} | ${f(m.dps, 0)}, ${f(m.dps / (42f * LootBalanceConfig.enemyHpScale(level)))} | ${f(m.hps)} | ${m.texts} / ${m.particles} / ${m.shots} / ${m.other} | ${f(m.frozen, 0)} | ${f(m.growth, 2)} | ${m.bad} | ${f(m.msPerStep, 3)} | ${m.procs}")
    }
    println("--- same hero, real enemies that die and are replaced so that 40 are always alive, hero stands still, 60 s")
    for (level in listOf(15, 40)) for (crown in listOf(true, false)) for (weapon in listOf(LegendaryId.MAGMA_REAVER, LegendaryId.VOIDCALLER)) {
        var s = legendaryHero(level, weapon, 200).copy(gems = GemLoadout(SkillGemId.entries, setups[1].second), spawnQueue = 0, wave = 3)
        if (!crown) s = ArenaEngine.unequipSlot(s, EquipmentSlot.HELM)
        val hp = 1.56f * LootBalanceConfig.enemyHpScale(level); val dm = 1.28f * LootBalanceConfig.enemyDamageScale(level)
        var id = 100_000L; var heal = 0.0; var hurt = 0.0; var txt = 0; var par = 0; var low = 1f; var died = -1f
        val t0 = System.nanoTime()
        val steps = (60 / DT).toInt()
        for (i in 0 until steps) {
            while (s.enemies.size < 40) {
                val t = listOf(ArenaEnemyType.IMP, ArenaEnemyType.IMP, ArenaEnemyType.BRUTE, ArenaEnemyType.WARLOCK).random(); val a = Random.nextFloat() * 6.28f
                s = s.copy(enemies = s.enemies + ArenaEnemy(id++, t, kotlin.math.cos(a) * .86f, kotlin.math.sin(a) * .86f, t.baseHp * hp, t.baseHp * hp, t.baseDamage * dm, t.speed))
            }
            s.gems.skills.forEach { s = ArenaEngine.castSkill(s, it) }
            val b = s.player.hp
            s = ArenaEngine.step(s.copy(player = s.player.copy(xp = 0f)), DT, 0f, 0f)
            heal += (s.player.hp - b).coerceAtLeast(0f) / s.player.maxHp * 100; hurt += (b - s.player.hp).coerceAtLeast(0f) / s.player.maxHp * 100
            txt = maxOf(txt, s.floatingTexts.size); par = maxOf(par, s.particles.size); low = minOf(low, s.player.hp / s.player.maxHp)
            if (s.phase == ArenaPhase.DEFEAT) { died = i * DT; break }
            s = s.copy(phase = ArenaPhase.PLAYING)
        }
        val secs = if (died >= 0) died.toDouble() else 60.0
        println("L$level $weapon ${if (crown) "with" else "without"} Crown: ${if (died >= 0) "died after ${f(died.toDouble())} s" else "survived 60 s, lowest health ${f(low * 100.0, 0)}%"}, kills ${s.kills}, healed ${f(heal / secs)} %/s, lost ${f(hurt / secs)} %/s, most texts $txt, particles $par, ${f((System.nanoTime() - t0) / 1e6 / steps, 3)} ms per step")
    }
}

// ---------------------------------------------------------------- 5: saves

fun randomLoadout(): HeroLoadout {
    val level = Random.nextInt(1, 101)
    fun item(slot: EquipmentSlot) = GrindSimulatorEngine.rollSpecific(RarityTier.entries.random(), slot, level)
    var g = GemLoadout()
    repeat(30) {
        g = if (Random.nextBoolean()) GemRules.toggleSkill(g, SkillGemId.entries.random(), level)
        else GemRules.toggleSupport(g, SkillGemId.entries.random(), SupportGemId.entries.random(), level)
    }
    return HeroLoadout(
        List(Random.nextInt(0, 37)) { item(EquipmentSlot.entries.random()) },
        EquipmentSlot.entries.filter { Random.nextBoolean() }.map { item(it) }.associateBy { it.slotType },
        level, Random.nextInt(0, 100000), Random.nextInt(0, 6), Random.nextInt(0, 6), Random.nextInt(0, 6), Random.nextInt(0, 1_000_000), g
    )
}

fun HeroLoadout.tidy() = copy(gems = gems.copy(supports = gems.supports.filterValues { it.isNotEmpty() }))

fun saves() {
    var wrong = 0
    repeat(3000) {
        val l = randomLoadout()
        val d = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(l))
        if (d != l.tidy()) { if (wrong++ < 5) println("DIFFERENT after save: level ${l.heroLevel}\n  before ${l.tidy().gems}\n  after  ${d.gems} items same ${d.backpack == l.backpack && d.equipped == l.equipped}") }
    }
    println("round trips that changed something: $wrong of 3000")
    var cut = 0; var flips = 0; val kinds = HashMap<String, Int>()
    repeat(3000) {
        val raw = InventoryRepository.encodeLoadout(randomLoadout())
        try { InventoryRepository.decodeLoadout(raw.take(Random.nextInt(0, raw.length))) } catch (e: Exception) { cut++ }
        val c = raw.toCharArray(); repeat(3) { c[Random.nextInt(c.size)] = "{}[]\",:0x-".random() }
        try { InventoryRepository.decodeLoadout(String(c)) } catch (e: Exception) { flips++; kinds.merge(e.javaClass.simpleName, 1, Int::plus) } catch (e: Throwable) { println("NOT CAUGHT by load(): $e") }
    }
    println("cut-off saves that throw (load() then gives a NEW hero and the next autosave overwrites the old text): $cut of 3000; three changed characters: $flips of 3000 $kinds")
    fun show(name: String, json: String) = println("$name -> " + try {
        val l = InventoryRepository.decodeLoadout(json); "level ${l.heroLevel}, shards ${l.shards}, bag ${l.backpack.map { "${it.name}/${it.slotType}/${it.rarity}/${it.itemLevel}/${it.weaponMinDamage}-${it.weaponMaxDamage}/${it.stats.haste}" }}, worn ${l.equipped.mapValues { it.value.slotType }}, gems ${l.gems}"
    } catch (e: Exception) { "THROWS $e" })
    show("empty object", "{}")
    show("before gems, old level field", """{"heroLevel":24,"lootItemLevel":24,"shards":7,"backpack":[{"id":"a","name":"Old Axe","slot":"Weapon","rarity":"RARE"}]}""")
    show("wrong types", """{"characterLevel":"x","shards":"12","backpack":{},"equipped":[],"gems":[]}""")
    show("null and broken items", """{"characterLevel":5,"backpack":[null,3,"x",{},{"slotType":"BOOTS","name":"Boots","stats":[]},{"slotType":"HELM","rarity":"DIVINE","name":"Future helm"}]}""")
    show("helm worn as weapon", """{"characterLevel":5,"equipped":{"WEAPON":{"slotType":"HELM","name":"Helm"},"BOOTS":{"slotType":"BOOTS","name":"Boots"}}}""")
    show("absurd numbers", """{"characterLevel":999,"backpack":[{"slotType":"WEAPON","itemLevel":-5,"weaponMinDamage":-9,"weaponMaxDamage":2000000000,"stats":{"haste":-500}}]}""")
    show("unknown gems, too many", """{"characterLevel":20,"gems":{"skills":["METEOR","BOLT","BOLT",null],"supports":{"BOLT":["ECHO","ECHO","WIDEN","NOVA"],"CLEAVE":["ECHO"],"METEOR":["KINDLE"]}}}""")
    show("bag of 40", """{"characterLevel":20,"backpack":[${(1..40).joinToString(",") { """{"id":"$it","slotType":"RING"}""" }}]}""".also {
        println("bag of 40 keeps ${InventoryRepository.decodeLoadout(it).backpack.size} items") }.let { "{}" })
}

// ---------------------------------------------------------------- single rules

fun checks() {
    // Health of spawned enemies per dungeon
    for (d in ArenaDungeon.entries) {
        var s = ArenaState.initial(10, 0f, HeroLoadout(heroLevel = 10), d)
        val starter = s.enemies.first().maxHp
        while (s.enemies.none { it.type == ArenaEnemyType.IMP && it.id > s.enemies[1].id }) s = ArenaEngine.step(s.copy(player = s.player.copy(hp = 999f), spawnQueue = 9), DT, 0f, 0f)
        println("$d says x${d.enemyHpMult}: starting Imp ${f(starter.toDouble())} health, spawned Imp ${f(s.enemies.last { it.type == ArenaEnemyType.IMP }.maxHp.toDouble())}")
    }
    // Might and Arcana
    for ((m, a) in listOf(0 to 0, 5 to 0, 0 to 5)) {
        val h = HeroLoadout(heroLevel = 10, mightLevel = m, arcanaLevel = a)
        fun d(k: SkillGemId) = List(40) { measure(ArenaState.initial(10, 0f, h).copy(gems = GemLoadout(listOf(k)), spawnQueue = 0, enemies = dummies(1)), 20f).dps }.avg()
        println("Might $m, Arcana $a: shown attack power ${f(ArenaState.initial(10, 0f, h).player.attackPower.toDouble())}, Cleave dps ${f(d(SkillGemId.CLEAVE))}, Bolt dps ${f(d(SkillGemId.BOLT))}")
    }
    // The forge at hero level 1
    var s = ArenaState.initial(1, 0f).copy(shards = 100000)
    var spent = 0; val id0 = s.equipped.getValue(EquipmentSlot.WEAPON).id; val before = s.player
    s = ArenaEngine.unequipSlot(s, EquipmentSlot.WEAPON)
    repeat(2) { s = ArenaEngine.upgradeItemRarity(s, id0) }
    println("level 1 hero, starting weapon after 2 rarity upgrades (${100000 - s.shards} shards): ${s.backpack.first { it.id == id0 }.let { "${it.rarity} ${it.weaponMinDamage}-${it.weaponMaxDamage}, item level ${it.itemLevel}" }}")
    repeat(40) { s = ArenaEngine.temperItem(s, id0) }
    spent = 100000 - s.shards; s = ArenaEngine.equipItem(s, id0)
    println("then tempered to the end ($spent shards in total): ${s.equipped.getValue(EquipmentSlot.WEAPON).let { "${it.weaponMinDamage}-${it.weaponMaxDamage}, item level ${it.itemLevel}, ${it.stats}" }}; attack power ${f(before.attackPower.toDouble(), 0)} -> ${f(s.player.attackPower.toDouble(), 0)}")
    println("shards per run at level 1: ${f(List(40) { playRun(ArenaState.initial(1, MAGIC_FIND), Bot.DODGE).end.shards - 25.0 }.avg(), 0)}")
    // Hero who spends shards on tempering and upgrading the weapon only
    val chains = List(30) {
        var l = InventoryRepository.defaultStarterLoadout(); val wins = mutableListOf<Boolean>(); val lv = mutableListOf<Int>(); val time = mutableListOf<Double>()
        repeat(8) { _ ->
            var st = ArenaState.initial(l.heroLevel, MAGIC_FIND, l.copy(gems = randomGems(l.heroLevel, l.gems)))
            val w = st.equipped.getValue(EquipmentSlot.WEAPON).id
            st = ArenaEngine.unequipSlot(st.copy(backpack = emptyList()), EquipmentSlot.WEAPON)
            repeat(2) { st = ArenaEngine.upgradeItemRarity(st, w) }; repeat(40) { st = ArenaEngine.temperItem(st, w) }
            st = ArenaEngine.equipItem(st, w)
            val r = playRun(st.copy(player = st.player.copy(hp = st.player.maxHp)), Bot.ATTACK, equipDrops = true)
            wins += r.won; lv += st.equipped.getValue(EquipmentSlot.WEAPON).itemLevel; time += r.seconds; l = r.end.toLoadout()
        }
        Triple(wins, lv, time)
    }
    println("attack-only bot that puts all shards in its weapon, runs 1-8: win% ${(0 until 8).map { i -> chains.count { it.first[i] } * 100 / 30 }}, weapon item level ${(0 until 8).map { i -> f(chains.map { it.second[i].toDouble() }.avg(), 0) }}, seconds ${(0 until 8).map { i -> f(chains.map { it.third[i] }.avg(), 0) }}")
    // Enemies at zero health still attack
    val imp = ArenaEnemy(1, ArenaEnemyType.IMP, 0.05f, 0.25f, 0f, 42f, 8f, 0.56f, attackCd = 0f)
    val dead = ArenaEngine.step(ArenaState.initial(1, 0f).copy(enemies = listOf(imp, imp.copy(id = 2, x = -0.8f, y = -0.8f, hp = 42f)), spawnQueue = 0), DT, 0f, 0f)
    println("a killed Imp (0 health) next to the hero: hero lost ${f(dead.player.maxHp.toDouble() - dead.player.hp, 0)} health in the step that removes it")
    var deadHits = 0; var hits = 0
    repeat(200) {
        var a = ArenaState.initial(8, MAGIC_FIND, naturalHero(8)); val p = Pilot(Bot.ATTACK); var last: ArenaState
        do {
            last = a; a = p.act(a)
            if (a.floatingTexts.count { it.text.startsWith("-") && it.life > 0.84f } > last.floatingTexts.count { it.text.startsWith("-") && it.life > 0.84f }) {
                hits++; val gone = last.enemies.filter { e -> a.enemies.none { it.id == e.id } }
                if (last.enemies.any { it.hp <= 0f && dist(it.x, it.y, a.player.x, a.player.y) < it.type.radius + 0.12f && it.attackCd <= DT } && gone.isNotEmpty()) deadHits++
            }
            if (a.phase == ArenaPhase.LEVEL_UP) a = ArenaEngine.chooseBoon(a, a.boonChoices.random())
        } while (a.phase == ArenaPhase.PLAYING && a.elapsedSeconds < 300)
    }
    println("hits on the hero that may come from an enemy already at 0 health, level 8, 200 runs: $deadHits of $hits")
    // Legendary effects per skill
    println("effects per skill in 60 s with Stormkeeper + Crown + Voidcaller (level 20, 10 enemies):")
    for (k in SkillGemId.entries) {
        var a = legendaryHero(20, LegendaryId.VOIDCALLER, 0).copy(gems = GemLoadout(listOf(k)), spawnQueue = 0, enemies = dummies(10)); var chains2 = 0; var rifts = 0; var heals = 0
        repeat(1800) {
            val b = a; a = a.copy(enemies = a.enemies.map { it.copy(hp = 1_000_000f) }, player = a.player.copy(hp = 50f))
            a = ArenaEngine.castSkill(a, k); a = ArenaEngine.step(a, DT, 0f, 0f)
            if (a.player.chainCd > b.player.chainCd) chains2++; if (a.player.critHealCd > b.player.critHealCd) heals++; if (a.voidRifts.size > b.voidRifts.size) rifts++
        }
        println("  $k: chain lightning $chains2, crit heals $heals, rifts $rifts")
    }
    // Loot quality
    for (l in listOf(5, 11, 30)) {
        val runs = 20000; val all = List(runs) { dropsOfOneRun(l) }
        println("loot at level $l: ${f(all.map { it.size.toDouble() }.avg())} items per run; per run ${RarityTier.entries.map { r -> "$r ${f(all.sumOf { i -> i.count { it.rarity == r } }.toDouble() / runs, 2)}" }}; runs with a legendary ${f(all.count { i -> i.any { it.legendaryId != null } } * 100.0 / runs, 0)}%")
    }
    // A rift that opens on an enemy that stands still
    for (off in listOf(0f, 0.1f)) {
        var b = legendaryHero(20, LegendaryId.VOIDCALLER, 0).copy(spawnQueue = 0, voidRifts = listOf(ArenaVoidRift(9, 0.5f, 0.5f, LootBalanceConfig.VOID_RIFT_RADIUS, 1.25f, 1.25f)),
            enemies = listOf(ArenaEnemy(1, ArenaEnemyType.BOSS, 0.5f + off, 0.5f, 1e6f, 1e6f, 0f, 0f, telegraphTimer = 5f)))
        repeat(60) { b = ArenaEngine.step(b, DT, 0f, 0f) }
        println("rift opened $off from the centre of a boss that is winding up: ${f(1e6 - b.enemies[0].hp, 0)} damage (one tick is ${f(b.player.spellPower * 1.15 * 0.4, 0)})")
    }
    // Equipping at low health
    var low = ArenaState.initial(10, 0f, naturalHero(10)); low = low.copy(player = low.player.copy(hp = 1f), backpack = listOf(GrindSimulatorEngine.rollSpecific(RarityTier.COMMON, EquipmentSlot.RING, 1)))
    println("equipping a plain ring at 1 health gives ${f(ArenaEngine.equipItem(low, low.backpack[0].id).player.hp.toDouble(), 0)} health")
}

fun main(args: Array<String>) {
    fun n(i: Int, d: Int) = args.getOrNull(i)?.toInt() ?: d
    when (args.firstOrNull()) {
        "levels" -> levels(n(1, 60))
        "chain" -> { chain(n(1, 40), n(2, 20), false); if (args.getOrNull(3) == "xp") chain(n(1, 40), n(2, 20), true) }
        "skills" -> skills()
        "gear" -> gear()
        "clear" -> clear()
        "effects" -> effects()
        "stress" -> stress()
        "saves" -> saves()
        "checks" -> checks()
        else -> println("levels [runs] | chain [chains] [runs] [xp] | gear | skills | clear | effects | stress | saves | checks")
    }
}

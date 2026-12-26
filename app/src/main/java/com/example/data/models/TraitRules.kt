package com.example.data.models

import kotlin.math.hypot

/** One changed rule of heat. The name is the id in the save file and the icon key, so do not rename. [act] is where it starts to drop; 4 is the endgame. */
enum class TraitId(val title: String, val slot: EquipmentSlot, val text: String, val livingText: String, val act: Int = 1, val unique: Boolean = false) {
    COLD_BITE(
        "Cold Bite", EquipmentSlot.WEAPON,
        "Your first blow after a quench always crits.",
        "Your first two blows after a quench always crit."
    ),
    SLEDGE_RHYTHM(
        "Sledge Rhythm", EquipmentSlot.WEAPON,
        "You swing half as often. Each blow is huge and gives double heat.",
        "You swing half as often. Blows give double heat and knock brutes down.", act = 2
    ),
    FLINT_STEP(
        "Flint Step", EquipmentSlot.GLOVES,
        "Dash through an attack to gain 30 heat.",
        "Dash through an attack to gain 50 heat."
    ),
    LAST_COAL(
        "Last Coal", EquipmentSlot.GLOVES,
        "Below half health, your blows give double heat.",
        "Below half health, your blows give triple heat.", act = 2
    ),
    BOIL_OVER(
        "Boil Over", EquipmentSlot.CUIRASS,
        "When white heat runs out, it bursts by itself at full power.",
        "When white heat runs out, it bursts at full power and you keep 30 heat."
    ),
    HELD_BREATH(
        "Held Breath", EquipmentSlot.CUIRASS,
        "White heat lasts until you are hit. Then it bursts at half power.",
        "White heat lasts until you are hit. Then it bursts at full power.", act = 3
    ),
    FAR_QUENCH(
        "Far Quench", EquipmentSlot.AMULET,
        "Your quench lands where you aim, not around you.",
        "Your quench lands where you aim and reaches a third further.", act = 2
    ),
    THREE_STRIKES(
        "Three Strikes", EquipmentSlot.AMULET,
        "After three red quenches, the next quench counts as white.",
        "After two red quenches, the next quench counts as white."
    ),

    // Made for hordes.
    SLAG_EDGE(
        "Slag Edge", EquipmentSlot.WEAPON,
        "An orange or white quench leaves a pool of fire behind.",
        "An orange or white quench leaves a wide pool of fire behind.", act = 4
    ),
    TONGS_GRIP(
        "Tongs Grip", EquipmentSlot.GLOVES,
        "Your dash drags light enemies along.",
        "Your dash drags light enemies along and gives 5 heat for each.", act = 3
    ),
    BELLOWS_PLATE(
        "Bellows Plate", EquipmentSlot.CUIRASS,
        "Folds you lose to a hit burst out as a wave.",
        "Folds you lose to a hit burst out as a wave twice as strong.", act = 3
    ),
    RUNNING_FIRE(
        "Running Fire", EquipmentSlot.AMULET,
        "Enemies killed at orange heat burst too, not only at white.",
        "Enemies killed at orange heat burst too, and every burst reaches further.", act = 4
    ),

    // Boots, from Act 2 on. The page shows them with BOOTS_FX (web/boots.js).
    WET_SOLES(
        "Wet Soles", EquipmentSlot.BOOTS,
        "Nothing slows your feet: not water, not mud, not your own blows.",
        "Nothing slows your feet, and deep water does not cool your blade.", act = 2
    ),
    COAL_WALKER(
        "Coal Walker", EquipmentSlot.BOOTS,
        "Your dash leaves a trail of fire.",
        "Your dash leaves a wide trail of fire.", act = 2
    ),
    LAST_STEP(
        "Last Step", EquipmentSlot.BOOTS,
        "Dash just before a blow lands: your blade jumps to its next color.",
        "Dash just before a blow lands: next color, and the dash is ready again.", act = 2
    ),

    // Unique items. Each is one thing with its own name and picture, and no other item can have its rule. Designed by ChatGPT (items.json).
    RIMEHOOK("Rimehook", EquipmentSlot.WEAPON, "A red quench drags enemies to you instead of pushing them away."),
    LAST_RATION("The Last Ration", EquipmentSlot.WEAPON, "Cleave bites twice when it hits only one enemy. The second bite deals 60%."),
    KILNFIST("Kilnfist", EquipmentSlot.GLOVES, "Your first Cleave after a quench gives triple heat."),
    KITE_TALONS("Kite Talons", EquipmentSlot.GLOVES, "A white Cleave that hits 4 or more enemies gives one extra fold."),
    GATEKEEPER("Gatekeeper", EquipmentSlot.CUIRASS, "Being hit no longer costs you folds. Your dash is a quarter shorter."),
    LAMPLIGHTER("Lamplighter", EquipmentSlot.CUIRASS, "Every pile of shards you pick up heals 2% of your life."),
    BANKED_COAL("Banked Coal", EquipmentSlot.AMULET, "A white quench leaves your blade red instead of cold."),
    NIGHT_LEDGER("Night Ledger", EquipmentSlot.AMULET, "A white quench that hits only one enemy strikes it again for 35%."),
    ANVIL_HEEL("Anvil-Heel Greaves", EquipmentSlot.BOOTS, "Stand still 1s: next Dash slams and breaks shells. Stop before you Dash again."),
    BACKDRAFT_SABATONS("Backdraft Sabatons", EquipmentSlot.BOOTS, "Dash leaps back and fires a Shockwave from where you stood. Cannot pass enemies."),

    // Helmets and rings, from Act 3 on. Pictures and first ideas by Grok (docs/from_grok/head_and_hand). The page shows them with web/headhand.js.
    NEAR_COAL(
        "Near Coal", EquipmentSlot.HELMET,
        "Unhurt for three seconds, your blows give 40% more heat.",
        "Unhurt for two seconds, your blows give 80% more heat.", act = 3
    ),
    REBOUND_QUENCH(
        "Rebound", EquipmentSlot.HELMET,
        "A quench within 1.5 seconds of being hurt reaches 30% further.",
        "A quench within two seconds of being hurt reaches 50% further.", act = 3
    ),
    CROWD_STRIKE(
        "Crowd Strike", EquipmentSlot.HELMET,
        "With four or more enemies close, your abilities strike again for 25%.",
        "With three or more enemies close, your abilities strike again for 40%.", act = 3
    ),
    NEXT_TEMPER(
        "Next Temper", EquipmentSlot.RING,
        "The first ability after a dash acts one color hotter.",
        "The first two abilities after a dash act one color hotter.", act = 3
    ),
    RED_CHAIN(
        "Red Chain", EquipmentSlot.RING,
        "A red quench gives back 3 heat for each enemy it reaches, 15 at most.",
        "A red quench gives back 5 heat for each enemy it reaches, 24 at most.", act = 3
    ),
    WHITE_HOLD(
        "White Hold", EquipmentSlot.RING,
        "Each second at white without a blow adds 15% to the next quench. A hit takes it.",
        "Each second at white without a blow adds 25% to the next quench. A hit takes it.", act = 3
    ),
    TEMPER_CROWN("Temper-Crown Visor", EquipmentSlot.HELMET, "Two more folds, and they widen your quench. Any hit takes every fold.", 3),
    STEADY_LID("Steady Lid", EquipmentSlot.HELMET, "After an orange or white quench the next blow does nothing. White lasts 3 seconds.", 3),
    THIRD_BLOW("The Third-Blow Band", EquipmentSlot.RING, "Every third Cleave in a row that hits jumps one color. The first two give no heat.", 3),
    QUENCH_BELL("Quench-Bell Ring", EquipmentSlot.RING, "Within a second of a kill your quench reaches 50% further. Otherwise 30% less.", 3);

    constructor(title: String, slot: EquipmentSlot, rule: String, act: Int = 2) : this(title, slot, rule, rule, act, true)

    fun describe(living: Boolean): String = if (living) livingText else text

    companion object {
        /** What Act 1 and Bram's pack can hold: one for each place on the body. */
        val common: List<TraitId> get() = pool(1)
        fun pool(act: Int): List<TraitId> = entries.filter { !it.unique && it.act <= act }
        val uniques: List<TraitId> get() = entries.filter { it.unique }
        fun uniques(act: Int): List<TraitId> = uniques.filter { it.act <= act }
        fun fromId(raw: String?): TraitId? = entries.firstOrNull { it.name == raw }
    }
}

/** Fire that the hero left on the floor. Only enemies burn in it. */
data class HeroPool(val x: Float, val y: Float, val r: Float, val life: Float, val perSecond: Float, /** Left by a dash (Coal Walker). */ val trail: Boolean = false)

/** How a trait changes one swing. */
data class SwingRules(
    val more: Float = 1f,
    val cooldown: Float = 1f,
    val heat: Float = 1f,
    val alwaysCrits: Boolean = false,
    val knocksBrutes: Boolean = false
)

/**
 * Every trait lives here as a small hook that the engine calls at one moment. Two rules keep them from feeding each other:
 * a burst that a trait sets off can never set off another burst, and Flint Step has its own cooldown.
 */
object TraitRules {
    const val SLEDGE_MORE = 2.1f
    const val SLEDGE_COOLDOWN = 2f
    const val SLEDGE_HEAT = 2f
    const val SLEDGE_KNOCK = 0.8f
    const val LAST_COAL_BELOW = 0.5f
    const val FLINT_HEAT = 30f
    const val FLINT_HEAT_LIVING = 50f
    const val FLINT_COOLDOWN = 1f
    const val HELD_BREATH_POWER = 0.5f
    const val STRIKES_NEEDED = 3
    const val FAR_REACH = 1.1f
    const val FAR_WIDE = 4f / 3f

    /** The traits of what is worn, and whether each is the Living one. */
    fun worn(items: Collection<Item>): Map<TraitId, Boolean> =
        items.mapNotNull { i -> i.also?.let { it to false } }.toMap() + items.mapNotNull { i -> i.trait?.let { it to i.living } }

    private fun ArenaPlayer.has(t: TraitId) = t in traits

    // --- Unique items ---
    const val SECOND_BITE = 0.6f
    const val KILN_HEAT = 3f
    const val TALONS_NEED = 4
    const val SHORT_DASH = 0.75f
    const val SHARDS_HEAL = 0.02f
    const val BANKED_HEAT = 30f
    const val LEDGER = 0.35f
    const val HOOK_PULL = 2.0f
    fun hooks(p: ArenaPlayer) = p.has(TraitId.RIMEHOOK)
    fun bites(p: ArenaPlayer, hits: Int): Float = if (hits == 1 && p.has(TraitId.LAST_RATION)) 1f + SECOND_BITE else 1f
    fun keepsFolds(p: ArenaPlayer) = p.has(TraitId.GATEKEEPER)
    fun dashShare(p: ArenaPlayer): Float = if (p.has(TraitId.GATEKEEPER)) SHORT_DASH else 1f
    fun shardsHeal(p: ArenaPlayer, piles: Int): ArenaPlayer = if (piles == 0 || !p.has(TraitId.LAMPLIGHTER)) p else p.copy(hp = (p.hp + p.maxHp * SHARDS_HEAL * piles).coerceAtMost(p.maxHp))
    fun ledger(p: ArenaPlayer, stage: HeatStage, caught: Int): Float = if (stage == HeatStage.WHITE && caught == 1 && p.has(TraitId.NIGHT_LEDGER)) 1f + LEDGER else 1f
    fun talons(p: ArenaPlayer, stage: HeatStage, hits: Int): ArenaPlayer =
        if (stage == HeatStage.WHITE && hits >= TALONS_NEED && p.has(TraitId.KITE_TALONS)) p.copy(folds = (p.folds + 1).coerceAtMost(HeatRules.maxFolds(p))) else p
    private fun ArenaPlayer.living(t: TraitId) = traits[t] == true

    // --- A swing ---

    fun swing(p: ArenaPlayer): SwingRules {
        val sledge = p.has(TraitId.SLEDGE_RHYTHM)
        val coal = if (!coalGlows(p)) 1f else if (p.living(TraitId.LAST_COAL)) 3f else 2f
        return SwingRules(
            more = if (sledge) SLEDGE_MORE else 1f,
            cooldown = if (sledge) SLEDGE_COOLDOWN else 1f,
            heat = (if (sledge) SLEDGE_HEAT else 1f) * coal * nearCoal(p) * (if (p.kilnReady) KILN_HEAT else 1f) * if (p.has(TraitId.THIRD_BLOW) && p.studs < STUDS - 1) 0f else 1f,
            alwaysCrits = p.coldBlows > 0,
            knocksBrutes = p.living(TraitId.SLEDGE_RHYTHM)
        )
    }

    fun coalGlows(p: ArenaPlayer): Boolean = p.has(TraitId.LAST_COAL) && p.hp < p.maxHp * LAST_COAL_BELOW

    /** Cold Bite is only used up by a blow that hits something. */
    fun afterSwing(p: ArenaPlayer, hits: Int): ArenaPlayer =
        thirdBlow(if (hits > 0 && (p.coldBlows > 0 || p.kilnReady)) p.copy(coldBlows = (p.coldBlows - 1).coerceAtLeast(0), kilnReady = false) else p, hits)

    // --- Helmets and rings ---
    const val COAL_NEAR_AFTER = 3f
    const val COAL_NEAR_AFTER_LIVING = 2f
    const val REBOUND_TIME = 1.5f
    const val REBOUND_TIME_LIVING = 2f
    const val CROWD_REACH = 0.5f
    const val RED_CHAIN_MOST = 15f
    /** Below red, or the next red quench would be there at once. */
    const val RED_CHAIN_MOST_LIVING = 24f
    const val HOLD_AFTER = 0.35f
    const val HOLD_MOST = 0.75f
    const val CROWN_FOLDS = 2
    const val CROWN_WIDE = 0.12f
    const val LID_WHITE = 3f
    const val STUDS = 3
    const val BELL_FRESH = 1f
    const val BELL_WIDE = 1.5f
    const val BELL_NARROW = 0.7f

    fun nearCoal(p: ArenaPlayer): Float = when {
        !p.has(TraitId.NEAR_COAL) -> 1f
        p.living(TraitId.NEAR_COAL) -> if (p.sinceHurt >= COAL_NEAR_AFTER_LIVING) 1.8f else 1f
        else -> if (p.sinceHurt >= COAL_NEAR_AFTER) 1.4f else 1f
    }
    fun rebounds(p: ArenaPlayer): Boolean = p.has(TraitId.REBOUND_QUENCH) && p.sinceHurt <= if (p.living(TraitId.REBOUND_QUENCH)) REBOUND_TIME_LIVING else REBOUND_TIME
    fun crowned(p: ArenaPlayer): Boolean = p.has(TraitId.TEMPER_CROWN)
    fun moreFolds(p: ArenaPlayer): Int = if (crowned(p)) CROWN_FOLDS else 0
    fun lidded(p: ArenaPlayer): Boolean = p.has(TraitId.STEADY_LID)
    /** How the head and the hand change the reach of a quench. */
    private fun worn(p: ArenaPlayer): Float =
        (if (!rebounds(p)) 1f else if (p.living(TraitId.REBOUND_QUENCH)) 1.5f else 1.3f) *
            (if (crowned(p)) 1f + CROWN_WIDE * (p.folds - HeatRules.MAX_FOLDS).coerceAtLeast(0) else 1f) *
            (if (!p.has(TraitId.QUENCH_BELL)) 1f else if (p.sinceKill <= BELL_FRESH) BELL_WIDE else BELL_NARROW)
    /** The strength of the second strike, or 0 for none. */
    fun crowdStrike(p: ArenaPlayer, enemies: List<ArenaEnemy>): Float {
        if (!p.has(TraitId.CROWD_STRIKE)) return 0f
        val best = p.living(TraitId.CROWD_STRIKE)
        val near = enemies.count { it.awake && it.hp > 0f && !it.under && hypot(it.x - p.x, it.y - p.y) <= CROWD_REACH }
        return if (near < if (best) 3 else 4) 0f else if (best) 0.40f else 0.25f
    }
    fun hotter(p: ArenaPlayer, stage: HeatStage): HeatStage = if (p.temper <= 0) stage else HeatStage.entries[(stage.ordinal + 1).coerceAtMost(HeatStage.WHITE.ordinal)]
    fun afterDash(p: ArenaPlayer): ArenaPlayer = if (!p.has(TraitId.NEXT_TEMPER)) p else p.copy(temper = if (p.living(TraitId.NEXT_TEMPER)) 2 else 1)
    fun redBack(p: ArenaPlayer, stage: HeatStage, caught: Int): ArenaPlayer {
        if (stage != HeatStage.RED || caught == 0 || !p.has(TraitId.RED_CHAIN)) return p
        val best = p.living(TraitId.RED_CHAIN)
        return p.copy(heat = p.heat + (caught * if (best) 5f else 3f).coerceAtMost(if (best) RED_CHAIN_MOST_LIVING else RED_CHAIN_MOST))
    }
    private fun thirdBlow(p: ArenaPlayer, hits: Int): ArenaPlayer = when {
        !p.has(TraitId.THIRD_BLOW) -> p
        hits == 0 -> p.copy(studs = 0)
        p.studs < STUDS - 1 -> p.copy(studs = p.studs + 1)
        else -> p.copy(studs = 0, heat = maxOf(p.heat, HeatStage.entries[(HeatRules.stage(p.heat).ordinal + 1).coerceAtMost(HeatStage.WHITE.ordinal)].from))
    }
    /** Time passes for the head and the hand. [was] is how he stood before the step. */
    fun aging(p: ArenaPlayer, dt: Float): ArenaPlayer {
        val white = HeatRules.stage(p.heat) == HeatStage.WHITE && p.storm == null
        val hold = if (!p.has(TraitId.WHITE_HOLD) || !white) 0f else if (p.heatIdle < HOLD_AFTER) p.hold else (p.hold + dt * if (p.living(TraitId.WHITE_HOLD)) 0.25f else 0.15f).coerceAtMost(HOLD_MOST)
        return p.copy(sinceHurt = p.sinceHurt + dt, sinceKill = p.sinceKill + dt, hold = hold)
    }

    // --- White heat ---

    fun holdsWhite(p: ArenaPlayer): Boolean = p.has(TraitId.HELD_BREATH) && !TreeRules.valve(p)

    /** The power of the burst when white heat runs out, or 0 for none. */
    fun burstWhenWhiteEnds(p: ArenaPlayer): Float = if (TreeRules.valve(p)) TreeRules.VALVE_POWER else if (p.has(TraitId.BOIL_OVER)) 1f else 0f

    /** The power of the burst when the hero is hit at white, or 0 for none. */
    fun burstWhenHit(p: ArenaPlayer): Float = when {
        !p.has(TraitId.HELD_BREATH) || HeatRules.stage(p.heat) != HeatStage.WHITE -> 0f
        p.living(TraitId.HELD_BREATH) -> 1f
        else -> HELD_BREATH_POWER
    }

    // --- A quench ---

    /** What the next quench counts as. */
    fun quenchStage(p: ArenaPlayer): HeatStage {
        val stage = HeatRules.stage(p.heat)
        return if (stage != HeatStage.COLD && strikes(p) >= STRIKES_NEEDED) HeatStage.WHITE else stage
    }

    /** 0 to 3, where 3 means the next quench counts as white. The Living amulet starts one ahead. */
    fun strikes(p: ArenaPlayer): Int = when {
        !p.has(TraitId.THREE_STRIKES) -> 0
        p.living(TraitId.THREE_STRIKES) -> (p.redQuenches + 1).coerceAtMost(STRIKES_NEEDED)
        else -> p.redQuenches.coerceAtMost(STRIKES_NEEDED)
    }

    fun quenchRadius(p: ArenaPlayer): Float =
        quenchStage(p).quenchRadius * worn(p) * (1f + p.tree.quenchArea) * TreeRules.quenchReach(p, quenchStage(p)) * if (p.living(TraitId.FAR_QUENCH)) FAR_WIDE else 1f

    fun throwsQuench(p: ArenaPlayer): Boolean = p.has(TraitId.FAR_QUENCH)

    /** The middle of the burst. Far Quench picks the enemy ahead of the hero that has the most others around it. */
    fun quenchCenter(p: ArenaPlayer, enemies: List<ArenaEnemy>): Pair<Float, Float> {
        if (!p.has(TraitId.FAR_QUENCH)) return p.x to p.y
        val reach = quenchRadius(p)
        val near = enemies.filter { it.awake && it.hp > 0f && hypot(it.x - p.x, it.y - p.y) <= FAR_REACH }
        val ahead = near.filter { e ->
            val dx = e.x - p.x
            val dy = e.y - p.y
            dx * p.facingX + dy * p.facingY >= 0.3f * hypot(dx, dy)
        }
        val target = ahead.ifEmpty { near }.maxByOrNull { c ->
            near.count { hypot(it.x - c.x, it.y - c.y) <= reach } - 0.1f * hypot(c.x - p.x, c.y - p.y)
        }
        return if (target != null) target.x to target.y else p.x to p.y
    }

    /** [auto] is a burst that a trait set off. */
    fun afterQuench(p: ArenaPlayer, countedAs: HeatStage, auto: Boolean): ArenaPlayer = p.copy(
        coldBlows = if (!p.has(TraitId.COLD_BITE)) 0 else if (p.living(TraitId.COLD_BITE)) 2 else 1,
        redQuenches = when {
            !p.has(TraitId.THREE_STRIKES) -> 0
            auto -> p.redQuenches
            strikes(p) >= STRIKES_NEEDED -> 0
            countedAs == HeatStage.RED -> p.redQuenches + 1
            else -> p.redQuenches
        },
        kilnReady = p.has(TraitId.KILNFIST),
        hold = 0f,
        lid = p.lid || lidded(p) && countedAs >= HeatStage.ORANGE,
        heat = if (auto && p.living(TraitId.BOIL_OVER)) HeatRules.AFTER_OVERHEAT else if (countedAs == HeatStage.WHITE && p.has(TraitId.BANKED_COAL)) BANKED_HEAT else 0f
    )

    // --- The great forge ---

    const val POOL_REACH = 0.34f
    const val POOL_WIDE = 0.48f
    const val POOL_SECONDS = 3.5f
    /** Share of the weapon's damage for each second in the fire. */
    const val POOL_BURN = 0.9f
    const val TONGS_REACH = 0.17f
    const val TONGS_HEAT = 5f
    const val BELLOWS_REACH = 0.5f
    const val BELLOWS_POWER = 1.3f

    fun pool(p: ArenaPlayer, stage: HeatStage, x: Float, y: Float): HeroPool? =
        if (!p.has(TraitId.SLAG_EDGE) || stage < HeatStage.ORANGE) null
        else HeroPool(x, y, if (p.living(TraitId.SLAG_EDGE)) POOL_WIDE else POOL_REACH, POOL_SECONDS, p.heroDamage * POOL_BURN)

    fun drags(p: ArenaPlayer): Boolean = p.has(TraitId.TONGS_GRIP) && p.dashTimer > 0f
    fun dragHeat(p: ArenaPlayer): Float = if (p.living(TraitId.TONGS_GRIP)) TONGS_HEAT else 0f

    /** The power of the wave for each fold that a hit took. */
    fun bellows(p: ArenaPlayer): Float = if (!p.has(TraitId.BELLOWS_PLATE)) 0f else if (p.living(TraitId.BELLOWS_PLATE)) BELLOWS_POWER * 2f else BELLOWS_POWER

    fun burstsAtOrange(p: ArenaPlayer): Boolean = p.has(TraitId.RUNNING_FIRE)
    fun burstReach(p: ArenaPlayer): Float = HordeRules.BURST_REACH * if (p.living(TraitId.RUNNING_FIRE)) 1.35f else 1f

    // --- Unique boots ---

    const val STILL_NEED = 1f
    const val STOP_NEED = 0.2f
    const val SLAM_REACH = 0.38f
    const val SLAM_POWER = 1.5f
    const val SLAM_PUSH = 1.4f

    fun anvil(p: ArenaPlayer): Boolean = p.has(TraitId.ANVIL_HEEL)
    fun mustStop(p: ArenaPlayer): Boolean = anvil(p) && p.needStop
    fun slamReady(p: ArenaPlayer): Boolean = anvil(p) && p.stillFor >= STILL_NEED
    fun backdraft(p: ArenaPlayer): Boolean = p.has(TraitId.BACKDRAFT_SABATONS)

    fun bodyReach(e: ArenaEnemy): Float = MobFeet.body(e) + MobFeet.HERO_ROOM

    /** Backdraft: a Dash that would enter or cross a body stops at the near edge. */
    fun heldDash(ox: Float, oy: Float, nx: Float, ny: Float, enemies: List<ArenaEnemy>): Pair<Float, Float> {
        val dx = nx - ox
        val dy = ny - oy
        val span = dx * dx + dy * dy
        if (span < 1e-10f) return nx to ny
        var tHit = 1f
        for (e in enemies) {
            if (!e.awake || e.hp <= 0f || e.under) continue
            val r = bodyReach(e)
            val fx = ox - e.x
            val fy = oy - e.y
            val start = hypot(fx, fy)
            val end = hypot(nx - e.x, ny - e.y)
            if (start < r) {
                if (end < start) tHit = 0f
                continue
            }
            val b = 2f * (fx * dx + fy * dy)
            val c = fx * fx + fy * fy - r * r
            val disc = b * b - 4f * span * c
            if (disc < 0f) continue
            val t1 = (-b - kotlin.math.sqrt(disc)) / (2f * span)
            if (t1 in 0f..1f && t1 < tHit) tHit = t1
        }
        if (tHit >= 1f) return nx to ny
        val t = (tHit - 0.002f).coerceAtLeast(0f)
        return ox + dx * t to oy + dy * t
    }

    /** After bodies have been pushed apart, the Backdraft Dash still yields: he steps back out. */
    fun shutOut(x: Float, y: Float, enemies: List<ArenaEnemy>): Pair<Float, Float> {
        var hx = x
        var hy = y
        repeat(3) {
            for (e in enemies) {
                if (!e.awake || e.hp <= 0f || e.under) continue
                val dx = hx - e.x
                val dy = hy - e.y
                val d = hypot(dx, dy)
                val need = bodyReach(e)
                if (d >= need) continue
                if (d < 0.004f) { hx -= need; continue }
                val f = (need - d) / d
                hx += dx * f
                hy += dy * f
            }
        }
        return hx to hy
    }

    /** Standing still fills the slam. After a Dash he must stop before the next one. */
    fun afterFeet(p: ArenaPlayer, dt: Float, moving: Boolean): ArenaPlayer {
        if (!anvil(p)) return if (p.stillFor == 0f && !p.needStop) p else p.copy(stillFor = 0f, needStop = false)
        val still = if (moving) 0f else p.stillFor + dt
        val held = p.needStop && (moving || p.dashTimer > 0f || still < STOP_NEED)
        return p.copy(stillFor = still, needStop = held)
    }

    // --- Boots ---

    /** The fire of Coal Walker: small patches, so far apart that a standing enemy burns in one of them. */
    const val COAL_REACH = 0.12f
    const val COAL_WIDE = 0.20f
    const val COAL_APART = 1.5f
    const val COAL_SECONDS = 2.5f
    const val COAL_BURN = 0.6f
    /** A blow lands within this time, or a shot is this near. Then the dash was made at the last moment. */
    const val STEP_WINDOW = 0.35f
    const val STEP_SHOT = 0.30f
    const val STEP_COOLDOWN = 5f

    fun sureFooted(p: ArenaPlayer): Boolean = p.has(TraitId.WET_SOLES)
    fun dryBlade(p: ArenaPlayer): Boolean = p.living(TraitId.WET_SOLES)

    fun coal(p: ArenaPlayer, pools: List<HeroPool>): HeroPool? {
        if (!p.has(TraitId.COAL_WALKER) || p.dashTimer <= 0f) return null
        val r = if (p.living(TraitId.COAL_WALKER)) COAL_WIDE else COAL_REACH
        if (pools.any { it.trail && it.life > COAL_SECONDS - 0.25f && hypot(it.x - p.x, it.y - p.y) < r * COAL_APART }) return null
        return HeroPool(p.x, p.y, r, COAL_SECONDS, p.heroDamage * COAL_BURN, trail = true)
    }

    /** Whether something would have struck him where he stood. Asked in the moment he dashes. */
    fun atLastMoment(p: ArenaPlayer, enemies: List<ArenaEnemy>, shots: List<ArenaProjectile>, hazards: List<MobHazard>): Boolean {
        if (!p.has(TraitId.LAST_STEP) || p.stepCd > 0f) return false
        val near = shots.filter { s ->
            val dx = p.x - s.x
            val dy = p.y - s.y
            val d = hypot(dx, dy)
            !s.fromPlayer && d <= STEP_SHOT + s.radius && dx * s.vx + dy * s.vy > 0.6f * d * hypot(s.vx, s.vy)
        }
        return near.isNotEmpty() || crosses(p, enemies.filter { it.hp > 0f && it.telegraphTimer > 0f && it.telegraphTimer <= STEP_WINDOW }, emptyList(), hazards.filter { it.wait > 0f && it.wait <= STEP_WINDOW })
    }

    /** The blade takes the next color at once. White cannot get hotter, so there it counts as one more fold. */
    fun lastStep(p: ArenaPlayer): ArenaPlayer {
        val next = when (HeatRules.stage(p.heat)) { HeatStage.COLD -> HeatStage.RED; HeatStage.RED -> HeatStage.ORANGE; else -> HeatStage.WHITE }
        val hot = if (HeatRules.stage(p.heat) == HeatStage.WHITE) p.copy(folds = (p.folds + 1).coerceAtMost(HeatRules.maxFolds(p))) else p.copy(heat = maxOf(p.heat, next.from))
        return hot.copy(heatIdle = 0f, stepCd = STEP_COOLDOWN, steps = p.steps + 1, dashCd = if (p.living(TraitId.LAST_STEP)) 0f else p.dashCd)
    }

    // --- A dash ---

    /** Flint Step: the heat gained when the hero dashes inside a warning ring or past a shot. */
    fun dashHeat(p: ArenaPlayer, enemies: List<ArenaEnemy>, shots: List<ArenaProjectile>, hazards: List<MobHazard> = emptyList()): Float {
        val crossing = if (TreeSkill.HOT_CROSSING in p.tree) TreeRules.CROSSING_HEAT else 0f
        if ((!p.has(TraitId.FLINT_STEP) && crossing <= 0f) || p.dashTimer <= 0f || p.flintCd > 0f) return 0f
        return if (!crosses(p, enemies, shots, hazards)) 0f else crossing + if (!p.has(TraitId.FLINT_STEP)) 0f else if (p.living(TraitId.FLINT_STEP)) FLINT_HEAT_LIVING else FLINT_HEAT
    }

    /** The hero is inside somebody's warning or beside a shot. */
    fun crosses(p: ArenaPlayer, enemies: List<ArenaEnemy>, shots: List<ArenaProjectile>, hazards: List<MobHazard> = emptyList()): Boolean {
        val ring = enemies.any { e ->
            val shape = e.move.shape
            if (e.move == MobMove.NONE) e.telegraphTimer > 0f && hypot(e.x - p.x, e.y - p.y) <= e.telegraphRadius
            else shape != null && (e.telegraphTimer > 0f || e.moveTimer > 0f) && Shapes.holds(shape, e.telX, e.telY, e.telA, e.telLen, e.telWide, p.x, p.y)
        } || hazards.any { it.holds(p.x, p.y) }
        val shot = shots.any { !it.fromPlayer && hypot(it.x - p.x, it.y - p.y) <= 0.15f + it.radius }
        return ring || shot
    }
}

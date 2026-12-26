@file:OptIn(ExperimentalJsExport::class)
@file:Suppress("UnsafeCastFromDynamic", "NON_EXPORTABLE_TYPE")
package com.example.web

import com.example.data.models.*
import com.example.data.repository.Converted
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine

private fun obj(vararg p: Pair<String, Any?>): dynamic {
    val o: dynamic = js("({})")
    p.forEach { (k, v) -> o[k] = v }
    return o
}
private fun <T> List<T>.js(f: (T) -> dynamic): Array<dynamic> = map(f).toTypedArray()

/** The browser's door into the same rules the Android app uses. */
@JsExport
object Game {
    private var s: ArenaState = ArenaState.initial()
    private var converted: Converted? = null

    fun start(save: String?) {
        val loadout = try { save?.let { InventoryRepository.decodeLoadout(it) } } catch (_: Throwable) { null }
        // The page saves over the old text soon, so keep an old or unreadable save beside it
        if (save != null && loadout == null) keep("emberforge_save_unreadable", save)
        if (save != null && loadout?.converted != null) keep("emberforge_save_v1_backup", save)
        converted = loadout?.converted
        s = ArenaState.initial(loadout ?: InventoryRepository.defaultStarterLoadout())
    }
    @Suppress("UNUSED_PARAMETER")
    private fun keep(key: String, save: String) { try { js("localStorage.setItem(key, save)") } catch (_: Throwable) {} }

    fun zone(name: String) { s = ArenaEngine.startZone(s, ActOneZone.valueOf(name)) }
    fun fire(card: Int) { s = ArenaEngine.startFiring(s, card) }
    fun retry() { s = ArenaEngine.retryZone(s) }
    fun accept(name: String) { s = ArenaEngine.acceptQuest(s, ActOneQuest.valueOf(name)) }
    fun handIn(name: String) { s = ArenaEngine.handInQuest(s, ActOneQuest.valueOf(name)) }
    /** One step back in from the gate. */
    fun hop() { if (s.village) s = s.copy(player = s.player.copy(y = Village.START_Y)) }
    /** Back in the village, rested. */
    fun rest() { s = ArenaEngine.enterVillage(s) }
    fun save(): String = InventoryRepository.encodeLoadout(s.toLoadout())
    fun step(dt: Double, mx: Double, my: Double) { s = ArenaEngine.step(s, dt.toFloat(), mx.toFloat(), my.toFloat()) }
    fun cast(name: String) { SkillGemId.entries.firstOrNull { it.name == name }?.let { s = ArenaEngine.castSkill(s, it) } }
    fun dash(mx: Double, my: Double) { s = ArenaEngine.triggerDash(s, mx.toFloat(), my.toFloat()) }
    /** Every picture the rules can ask for. tools/check/page_audit.js looks for them on the built page. */
    fun pictures(): Array<String> = (TraitId.entries.map { it.name } + SupportGemId.entries.map { it.name } + SkillGemId.entries.map { it.name } + PassiveId.entries.map { "pg_" + it.name } +
        QuenchForm.entries.map { "quench_" + it.name } + StatId.entries.map { "stat_" + it.name } + ActOneZone.entries.map { "scene_" + it.name } + PassiveTree.nodes.filter { it.size != NodeSize.SMALL && it.id != PassiveTree.START }.map { it.id } +
        ItemRules.looks.flatMap { (s, l) -> l.indices.map { "${s.name}_${it + 1}" } } + listOf("whetstone", "hildas_mark")).map { it.lowercase() }.toTypedArray()
    fun abilities(): Array<String> = SkillGemId.entries.map { it.name }.toTypedArray()
    fun slots(): Array<String> = EquipmentSlot.entries.map { it.label }.toTypedArray()
    fun favour(id: String) { s = ArenaEngine.acceptFavour(s, Favour.valueOf(id)) }
    fun favourDone(id: String) { s = ArenaEngine.handInFavour(s, Favour.valueOf(id)) }
    fun treeTake(id: String) { s = ArenaEngine.takePassive(s, id) }
    fun treeClear() { if (s.village || s.actRun == null) s = ArenaEngine.setPassives(s, emptySet()) }
    fun treeBack(id: String) { s = ArenaEngine.giveBackPassive(s, id) }
    fun quench() { s = ArenaEngine.triggerQuench(s) }
    fun skill(name: String) { s = ArenaEngine.toggleSkillGem(s, SkillGemId.valueOf(name)) }
    /** Every gem goes this way. What is not the name of a support is the id of a passive gem. */
    fun support(skill: String, sup: String) {
        val gem = SupportGemId.entries.firstOrNull { it.name == sup }
        if (gem == null) { s = ArenaEngine.togglePassiveGem(s, skill, sup); return }
        if (skill == "DASH") return
        s = if (skill == "QUENCH") ArenaEngine.toggleFormGem(s, gem) else ArenaEngine.toggleSupportGem(s, SkillGemId.valueOf(skill), gem)
    }
    /** place: 0 weapon, 1 gloves, 2 amulet, 3 cuirass. */
    fun seat(skill: String, place: Int) { s = ArenaEngine.seatSkill(s, SkillGemId.valueOf(skill), place) }
    fun form(name: String) { s = ArenaEngine.setForm(s, QuenchForm.valueOf(name)) }

    // --- Items. Every id is the item's own id, on the ground, in the bag and on the end screen. ---
    fun lootItem(id: String): dynamic =
        (s.groundLoot.mapNotNull { it.item } + s.choice.map { it.item } + s.backpack + s.equipped.values).firstOrNull { it.id == id }?.let { item(it) }
    fun take(id: String) { s = ArenaEngine.takeItem(s, id) }
    fun wear(id: String) { s = ArenaEngine.wearItem(s, id) }
    fun melt(id: String): Int = paid { ArenaEngine.meltItem(s, id) }
    fun meltGem(id: String): Int = paid { ArenaEngine.meltPassiveGem(s, id) }
    fun meltAll(): Int = paid { ArenaEngine.meltSpareCopies(s) }
    // --- The vault. It only opens in Ashford. ---
    fun store(id: String, shelf: Int) { if (s.village) s = VaultRules.store(s, id, shelf) }
    fun fetch(id: String) { if (s.village) s = VaultRules.fetch(s, id) }
    fun shelve(id: String, shelf: Int) { if (s.village) s = VaultRules.move(s, id, shelf) }
    fun storeAll(shelf: Int) { if (s.village) s = VaultRules.storeAll(s, shelf) }
    fun sortShelf(shelf: Int) { if (s.village) s = VaultRules.sort(s, shelf) }
    fun lock(id: String) { s = ArenaEngine.toggleLock(s, id) }
    fun buy(id: String): Boolean = changed { ArenaEngine.buyItem(s, id) }
    fun sell(id: String): Int = paid { ArenaEngine.sellItem(s, id) }
    fun strengthen(id: String, toStep: Int): Boolean = changed { ArenaEngine.strengthenItem(s, id, toStep) }
    fun changeTrait(id: String, trait: String): Boolean = changed { TraitId.fromId(trait)?.let { ArenaEngine.changeTrait(s, id, it) } ?: s }
    fun whetstone(id: String): Boolean = changed { ArenaEngine.useWhetstone(s, id) }
    fun mark(id: String, line: Int): Boolean = changed { ArenaEngine.offerMark(s, id, line) }
    fun keepMark(takeNew: Boolean): Boolean = changed { ArenaEngine.chooseMark(s, takeNew) }
    private fun card(f: Firing): dynamic = obj(
        "step" to f.step, "id" to f.zone.name, "title" to f.zone.title, "goal" to f.zone.goalText, "shards" to FiringRules.shards(f),
        "flaws" to f.flaws.toList().js { obj("title" to it.title, "text" to it.text) }, "prize" to obj("title" to f.prize.title, "text" to f.prize.text, "id" to f.prize.name)
    )
    private fun changed(work: () -> ArenaState): Boolean { val before = s; s = work(); return s !== before }

    /** What Hilda can do with one item of the hero, before and after. */
    fun forge(id: String): dynamic {
        val i = (s.equipped.values + s.backpack).firstOrNull { it.id == id } ?: return null
        val lv = s.player.level
        return obj(
            "step" to i.quality, "maxStep" to ShopRules.MAX_STEP, "label" to ItemRules.label(i.slot), "now" to ItemRules.text(i, lv),
            "next" to ShopRules.stepPrice(i)?.let { obj("step" to i.quality + 1, "value" to ItemRules.text(ShopRules.stronger(i), lv), "price" to it) },
            "traits" to ShopRules.otherTraits(i).filter { it in s.foundTraits || it.act <= maxOf(LootRules.act(s.firing.done), LootRules.campaign(s.act)) }.js { t -> val o: dynamic = trait(t, i.living); o.name = ShopRules.withTrait(i, t).name; o.price = ShopRules.TRAIT_PRICE; o.found = t in s.foundTraits; o },
            "whet" to (SmithRules.whetstoneOpen(s.act) && s.whetstones > 0 && ArenaEngine.openOffer(s) == null && SmithRules.whetted(i) != null),
            "mark" to (SmithRules.markOpen(s.act) && s.marks > 0 && ArenaEngine.openOffer(s) == null && i.lines.isNotEmpty())
        )
    }
    /** What changes on the hero if he wears this: what it means, not only what it says. */
    fun compare(id: String): dynamic {
        val i = (s.groundLoot.mapNotNull { it.item } + s.choice.map { it.item } + s.backpack + s.vault.flatten() + s.stock.map { it.item }).firstOrNull { it.id == id } ?: return null
        val now = s.player
        val then = now.withGear(ItemRules.wear(s.equipped, i).first)
        fun blow(p: ArenaPlayer) = ((p.weaponMinDamage + p.weaponMaxDamage) / 2f + p.heroDamage) * (1f + p.critChance * (p.critMultiplier - 1f))
        fun spell(p: ArenaPlayer) = p.spellPower * (1f + p.critChance * (p.critMultiplier - 1f))
        fun row(title: String, a: Float, b: Float): dynamic = obj("title" to title, "pct" to (if (a <= 0f) 0f else (b / a - 1f) * 100f))
        return arrayOf(
            row("Blows", blow(now), blow(then)), row("Spells", spell(now), spell(then)), row("Quench", blow(now) * StatRules.quenchEdge(now.stats) * (1f + now.quenchBonus), blow(then) * StatRules.quenchEdge(then.stats) * (1f + then.quenchBonus)),
            row("Speed", now.attackSpeedMult, then.attackSpeedMult), row("Life", now.maxHp, then.maxHp),
            // How much he can take: less from each blow means more of it
            row("Toughness", 1f / (1f - StatRules.shield(now)), 1f / (1f - StatRules.shield(then))),
            row("Heat", StatRules.heat(now.stats), StatRules.heat(then.stats)), row("Leech", 1f + StatRules.leech(now.stats) * 20f, 1f + StatRules.leech(then.stats) * 20f)
        )
    }

    private fun paid(work: () -> ArenaState): Int { val before = s.shards; s = work(); return s.shards - before }

    /** The floor plan. It never changes during a visit, so the page asks for it once. */
    fun level(): dynamic {
        val m = s.map ?: return null
        fun rect(r: MapRect, kind: String?): dynamic = obj("x0" to r.x0, "y0" to r.y0, "x1" to r.x1, "y1" to r.y1, "kind" to kind)
        return obj(
            "rooms" to m.rooms.js { rect(it.rect, it.kind.name) },
            "halls" to m.halls.js { rect(it, null) },
            "pillars" to (if (s.village) emptyList() else m.pillars).js { obj("x" to it.x, "y" to it.y, "r" to it.r) }
        )
    }

    fun view(): dynamic {
        val p = s.player
        val aim = TraitRules.quenchCenter(p, s.enemies)
        return obj(
            "phase" to s.phase.name, "t" to s.elapsedSeconds, "wave" to s.wave, "waves" to s.maxWaves, "shake" to s.shakeMagnitude,
            "banner" to (if (s.activeBannerTimer > 0f) s.activeBannerText else null), "waveBanner" to s.waveBannerTimer,
            "zone" to (if (s.village) "ASHFORD" else s.actRun?.zone?.name), "firing" to (s.actRun?.firing?.step ?: 0), "goal" to s.actRun?.zone?.goalText, "bossWave" to false,
            "room" to (s.map?.roomAt(p.x, p.y) ?: -1), "cleared" to s.clearedRooms.toTypedArray(),
            "target" to s.map?.let { m -> m.fightRooms.firstOrNull { it !in s.clearedRooms }?.let { obj("x" to m.rooms[it].rect.cx, "y" to m.rooms[it].rect.cy, "room" to it) } },
            "crusts" to s.crusts.js { c -> obj("id" to c.id, "x" to c.x, "y" to c.y, "n" to c.cracks, "gone" to c.broken, "breathes" to (c.holds == CrustHolds.AMBUSH)) },
            "mires" to s.mires.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "r" to q.r, "hid" to q.hidden, "dry" to q.dry / MireRules.DRY) },
            "poles" to s.poles.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "lies" to q.lies, "down" to q.down) },
            "wheels" to s.wheels.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "room" to q.room, "turned" to q.turned.toFloat() / FloodRules.TURNS, "open" to q.open / FloodRules.OPEN_SECONDS) },
            "mouths" to s.mouths.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "a" to q.a, "room" to q.room, "len" to FloodRules.LANE, "half" to FloodRules.HALF, "warn" to (if (q.warns) (q.t - FloodRules.REST) / FloodRules.WARN else 0f), "run" to (if (q.runs) (q.t - FloodRules.REST - FloodRules.WARN) / FloodRules.RUNS else 0f)) },
            "walls" to s.walls?.let { q -> obj("x" to q.x, "y" to q.y, "a" to q.a, "scale" to q.scale, "gaps" to q.gaps.toTypedArray(), "t" to q.t) },
            "bellRings" to s.bellRings?.let { q -> obj("x" to q.x, "y" to q.y, "t" to q.t, "warn" to Mother.RING_WARN, "apart" to Mother.RING_APART, "half" to Mother.RING_GAP, "reach" to Mother.RING_REACH, "gaps" to q.gaps.toTypedArray(), "at" to Array(3) { q.at(it) }, "room" to s.enemies.firstOrNull { Mother.isIt(it) }?.room) },
            "moulds" to s.moulds.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "t" to q.t, "landed" to q.landed, "r" to ChainRules.R) },
            "pours" to s.pours.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "a" to q.a, "len" to q.len, "half" to FoundryRules.HALF, "room" to q.room, "age" to (q.t - FoundryRules.REST).coerceAtLeast(0f), "glow" to q.glow) },
            "water" to s.water.entries.toList().js { q -> obj("room" to q.key, "k" to q.value) }, "deep" to FloodRules.deep(s),
            "baths" to s.hotPools.js { q -> obj("id" to q.id, "x" to q.x, "y" to q.y, "r" to q.r, "dry" to q.dry / SaltRules.DRY) },
            "chests" to s.chests.js { obj("x" to it.x, "y" to it.y, "open" to it.opened) },
            "combo" to TreeRules.row(s), "key" to p.tree.keystones.firstOrNull()?.name, "kills" to s.kills, "score" to s.score, "bag" to s.backpack.size,
            "sfx" to s.soundEvent?.let { obj("id" to it.id.toString(), "name" to (it.combatSfx?.name ?: ("LOOT_" + it.rarity.name))) },
            "p" to obj(
                "x" to p.x, "y" to p.y, "fx" to p.facingX, "fy" to p.facingY, "hp" to p.hp, "maxHp" to p.maxHp, "xp" to p.xp / p.xpToNext,
                "body" to ItemRules.body(s.equipped[EquipmentSlot.CUIRASS]), "blade" to (s.equipped[EquipmentSlot.WEAPON]?.icon ?: "weapon_1"), "sure" to TraitRules.sureFooted(p), "steps" to p.steps, "stepCd" to p.stepCd / TraitRules.STEP_COOLDOWN, "coalR" to (if (TraitId.COAL_WALKER !in p.traits) 0f else if (p.traits[TraitId.COAL_WALKER] == true) TraitRules.COAL_WIDE else TraitRules.COAL_REACH), "arms" to (s.equipped[EquipmentSlot.WEAPON]?.let { when (it.trait) { TraitId.RIMEHOOK -> 4; TraitId.LAST_RATION -> 5; else -> ItemRules.arms(it) } } ?: 1),
                "level" to p.level, "hurt" to p.hurtFlash, "dash" to p.dashTimer, "dashSt" to p.dashStage.ordinal, "storm" to maxOf(p.bladestormTimer, p.storm?.takeIf { it.x == null }?.left ?: 0f), "spin" to (p.storm?.let { (it.total - it.left) * 15f } ?: p.spinAngleRad),
                "sunk" to p.sunk, "heat" to p.heat, "stage" to HeatRules.stage(p.heat).ordinal,
                "worn" to (if (p.traits.keys.none { it.slot == EquipmentSlot.HELMET || it.slot == EquipmentSlot.RING }) null else run { val o: dynamic = js("({})"); p.traits.forEach { (t, best) -> o[t.name] = best }; o }),
                "sinceKill" to p.sinceKill, "rebound" to TraitRules.rebounds(p), "warmed" to (TraitRules.nearCoal(p) > 1f), "hold" to p.hold, "lid" to p.lid, "temper" to p.temper, "studs" to p.studs, "white" to p.whiteTimer / HeatRules.whiteSeconds(p), "quenches" to p.quenches, "folds" to p.folds, "lastFolds" to p.lastFolds, "foldsLost" to p.foldsLost,
                "lastQuench" to p.lastQuench.ordinal, "rest" to p.stormRest, "restMax" to StormRules.seconds(p.lastQuench) * StormRules.REST, "quenchR" to TraitRules.quenchRadius(p) * s.gems.formMods().areaMult * FloodRules.reach(s), "form" to s.gems.form.name, "pull" to p.pull?.let { obj("x" to it.x, "y" to it.y) },
                "whirl" to p.storm?.let { obj("left" to it.left, "total" to it.total, "r" to it.radius, "stage" to it.stage.ordinal, "far" to (it.x != null), "x" to (it.x ?: p.x), "y" to (it.y ?: p.y)) }, "quenchX" to aim.first, "quenchY" to aim.second,
                "strikes" to TraitRules.strikes(p), "coal" to TraitRules.coalGlows(p), "cold" to p.coldBlows, "legend" to p.activeLegendaries.size,
                "dashCd" to p.dashCd, "dashMax" to maxOf(p.dashMaxCd / p.attackSpeedMult, 0.75f), "dashLock" to TraitRules.mustStop(p), "slams" to p.slams, "drafts" to p.drafts, "still" to p.stillFor, "tier" to (s.equipped[EquipmentSlot.CUIRASS]?.kind?.rarity?.ordinal ?: 0)
            ),
            "skills" to s.gems.skills.js { k ->
                val (left, max) = when (k) {
                    SkillGemId.CLEAVE -> p.cleaveCd to p.cleaveMaxCd * TraitRules.swing(p).cooldown
                    SkillGemId.BOLT -> p.boltCd to p.boltMaxCd
                    SkillGemId.FLAME_WAVE -> p.flameCd to p.flameMaxCd
                    SkillGemId.SHOCKWAVE -> p.shockCd to p.shockMaxCd
                    SkillGemId.BRINEHOOK -> p.hookCd to p.hookMaxCd
                }
                val cut = if (GemTag.SPELL !in k.tags) 1f else 1f - StatRules.cooldownCut(p.stats, s.gems.modsFor(k).cooled)
                obj("id" to k.name, "cd" to left, "max" to max * s.gems.modsFor(k).cooldownMult * cut / p.attackSpeedMult)
            },
            "favours" to FavourRules.here(s).js { f -> obj("title" to FavourRules.title(s, f), "limit" to f.kind.limit, "goal" to f.goal, "n" to (s.favour.counts[f] ?: 0), "need" to f.need) },
            "treeDot" to (PassiveTree.points(p.level, s.passives, FavourRules.points(s.act)) > 0), "maxFolds" to HeatRules.maxFolds(p),
            "gemDot" to GemRules.hasSomethingToPlace(s.gems, p.level, GemRules.formSockets(s.act)),
            "enemies" to s.enemies.filter { s.map == null || kotlin.math.abs(it.x - p.x) + kotlin.math.abs(it.y - p.y) < 3.2f }.js { e ->
                obj(
                    "id" to e.id.toString(), "type" to e.type.name, "x" to e.x, "y" to e.y, "hp" to e.hp / e.maxHp, "flash" to e.hitFlash,
                    "chill" to e.chillTimer, "burn" to e.burnTimer, "tel" to e.telegraphTimer, "telMax" to e.telegraphDuration,
                    "telR" to e.telegraphRadius, "rage" to e.enraged, "sleep" to !e.awake, "stun" to e.staggerTimer, "cd" to e.attackCd, "shell" to e.shell, "carrier" to e.carrier,
                    // docs/BRIDGE_COMBAT.md
                    "rank" to e.rank.name, "phase" to e.mind.phase, "title" to e.title, "powers" to e.powers.map { it.called(s.actRun?.zone?.act ?: 1) }.toTypedArray(), "under" to e.under, "size" to e.size, "mood" to e.mood.name,
                    "move" to e.move.name, "run" to (e.moveTimer > 0f), "rest" to e.restTimer, "face" to e.face, "takes" to e.takes, "open" to (e.mind.open > 0f), "alarm" to e.mind.alarm,
                    "telShape" to (if (e.telegraphTimer > 0f || e.moveTimer > 0f) (if (e.move == MobMove.NONE) TelShape.CIRCLE else e.move.shape)?.name else null),
                    "telX" to (if (e.move == MobMove.NONE) e.x else e.telX), "telY" to (if (e.move == MobMove.NONE) e.y else e.telY),
                    "telA" to e.telA, "telLen" to (if (e.move == MobMove.NONE) e.telegraphRadius else e.telLen), "telW" to e.telWide
                )
            },
            "pools" to s.pools.filter { !it.trail }.js { obj("x" to it.x, "y" to it.y, "r" to it.r, "k" to it.life / TraitRules.POOL_SECONDS) },
            "hazards" to s.hazards.js { h ->
                obj("id" to h.id.toString(), "kind" to h.kind.name, "shape" to h.shape.name, "x" to h.x, "y" to h.y, "r" to h.r, "a" to h.a, "len" to h.len, "w" to h.w,
                    "k" to (if (h.armed) h.life / h.lifeMax.coerceAtLeast(0.01f) else 1f - h.wait / h.waitMax), "armed" to h.armed)
            },
            "links" to s.links.js { obj("x1" to it.x1, "y1" to it.y1, "x2" to it.x2, "y2" to it.y2, "kind" to it.kind, "armed" to it.armed) },
            "shots" to s.projectiles.js { obj("x" to it.x, "y" to it.y, "vx" to it.vx, "vy" to it.vy, "mine" to it.fromPlayer, "st" to it.stage.ordinal, "piece" to it.piece, "back" to it.returning) },
            "arcs" to s.slashArcs.js { obj("id" to it.id.toInt(), "x" to it.x, "y" to it.y, "a" to it.angleRad, "r" to it.range, "k" to it.life / it.maxLife, "nova" to it.isNova, "c" to it.colorKey.name, "st" to it.stage.ordinal, "full" to it.full, "again" to it.again) },
            "flames" to s.flameWaves.js { obj("x" to it.x, "y" to it.y, "a" to it.angleRad, "r" to it.range, "k" to 1f - it.life / it.maxLife,
                "id" to it.id.toInt(), "st" to it.stage.ordinal, "h" to it.halfAngle, "pops" to it.pops.js { q -> obj("x" to q.first, "y" to q.second) }) },
            "bolts" to s.lightningArcs.js { obj("x1" to it.x1, "y1" to it.y1, "x2" to it.x2, "y2" to it.y2, "k" to it.life / it.maxLife) },
            "rifts" to s.voidRifts.js { obj("x" to it.x, "y" to it.y, "r" to it.radius, "k" to it.life / it.maxLife) },
            "shocks" to s.shocks.js { obj("id" to it.id.toInt(), "x" to it.x, "y" to it.y, "a" to it.angle, "l" to it.length, "w" to it.half * 2f, "st" to it.stage.ordinal) },
            "hooks" to s.hooks.js { q -> obj("id" to q.id.toInt(), "x" to q.x, "y" to q.y, "a" to q.angle, "l" to q.length, "st" to q.stage.ordinal, "n" to q.caught.size, "home" to (AbilityRules.OUT + AbilityRules.HOME - q.t),
                "bites" to s.enemies.filter { it.id in q.caught }.js { e -> obj("x" to e.x, "y" to e.y) }) },
            "known" to s.gems.abilities.size,
            "loot" to s.groundLoot.js {
                val i = it.item
                obj("id" to (i?.id ?: it.id.toString()), "x" to it.x, "y" to it.y, "name" to it.name,
                    "kind" to (i?.kind?.name ?: if (it.gem != null || it.stone != null || it.ability != null) "GEM" else "SHARDS"), "slot" to i?.slot?.label, "icon" to i?.icon,
                    "gem" to (it.gem?.name?.lowercase() ?: it.stone?.icon ?: it.ability?.name?.lowercase()), "ability" to (it.ability != null), "grade" to (if (it.ability != null) "UNIQUE" else if (it.gem != null) it.gemKind.name else it.stone?.kind?.name), "n" to it.shards, "beam" to it.beam, "pair" to it.pair, "r" to it.rarity.ordinal, "age" to it.age)
            },
            "near" to LootRules.beamInReach(s)?.item?.id, "levelUps" to s.levelUps, "pickups" to s.pickups,
            "texts" to s.floatingTexts.js { obj("x" to it.x, "y" to it.y, "s" to it.text, "st" to it.style, "crit" to it.isCrit, "heal" to it.isHeal, "loot" to (if (it.isLoot) it.lootRarity?.ordinal else null), "k" to it.life / it.maxLife) },
            "parts" to s.particles.js { obj("x" to it.x, "y" to it.y, "k" to it.life / it.maxLife, "z" to it.sizeDp, "c" to it.colorKey.name) }
        )
    }

    private fun trait(t: TraitId, living: Boolean): dynamic = obj("id" to t.name, "title" to t.title, "text" to t.describe(living), "icon" to t.name.lowercase())

    private fun item(i: Item, pair: Int = 0): dynamic {
        val lv = s.player.level
        val worn = s.equipped[i.slot]
        return obj(
            "id" to i.id, "name" to i.name, "slot" to i.slot.label, "kind" to i.kind.name, "icon" to i.icon,
            "num" to obj("label" to ItemRules.label(i.slot), "value" to ItemRules.text(i, lv), "delta" to ItemRules.number(i, lv) - ItemRules.number(worn, lv)),
            "lines" to i.lines.js { l ->
                val now = worn?.lines?.firstOrNull { it.stat == l.stat }?.value ?: 0f
                obj("id" to l.stat.name.lowercase(), "title" to l.stat.title, "value" to l.stat.show(l.value), "from" to l.stat.show(l.stat.value(l.stat.range(l.tier).first)), "to" to l.stat.show(l.stat.value(l.stat.range(l.tier).last)),
                    "k" to (l.roll - l.stat.range(l.tier).first).toFloat() / (l.stat.range(l.tier).last - l.stat.range(l.tier).first), "perfect" to l.perfect,
                    "sign" to (if (l.value > now + 1e-6f) 1 else if (l.value < now - 1e-6f) -1 else 0), "diff" to l.stat.show(kotlin.math.abs(l.value - now)))
            },
            // What the worn one has and this one lacks
            "loses" to (if (worn == null || worn.id == i.id) emptyList() else worn.lines.filter { w -> i.lines.none { it.stat == w.stat } }).js { obj("title" to it.stat.title, "value" to it.stat.show(it.value)) },
            "grade" to i.kind.label, "melt" to i.kind.melt, "trait" to i.trait?.let { trait(it, i.living) }, "also" to i.also?.let { trait(it, false) }, "found" to (i.trait != null && i.trait !in s.foundTraits), "locked" to i.locked, "pair" to pair
        )
    }

    /** The hero's stats, where each comes from, and what it does right now. */
    private fun stats(): Array<dynamic> {
        val p = s.player
        val level = StatRules.ofLevel(p.level)
        val gear = StatRules.ofGear(s.equipped.values)
        val tree = StatRules.ofTree(p.tree)
        val stones = p.gemStats
        fun pc(v: Float, digits: Int = 0) = "${v.asDynamic().toFixed(digits)}%"
        return StatId.entries.toList().js { q ->
            val now = when (q) {
                StatId.STRENGTH -> "Cleave deals ${pc((StatRules.blows(p.stats) - 1f) * 100f)} more, Quench ${pc((StatRules.quench(p.stats) - 1f) * 100f)}."
                StatId.FOCUS -> "Bolt and Flame Wave deal ${pc((StatRules.spells(p.stats) - 1f) * 100f)} more and are ready ${pc(StatRules.cooldownCut(p.stats) * 100f)} sooner."
                StatId.STAMINA -> "${pc((StatRules.life(p.stats) - 1f) * 100f)} more life, ${p.maxHp.toInt()} in all."
                StatId.RESISTANCE -> if (p.pressure > 0f) "This place takes away ${pc(p.pressure * 100f, 1)}. You take ${pc((1f - StatRules.shield(p)) * 100f)} of each blow." else "You take ${pc((1f - StatRules.shield(p)) * 100f)} of each blow."
                StatId.LEECH -> "${(p.maxHp * StatRules.leech(p.stats)).asDynamic().toFixed(1)} life each second while your blows land."
                StatId.CRIT -> "A crit deals ${pc((p.critMultiplier - 1f) * 100f)} more. The quench can crit too."
                StatId.HEAT -> "Each blow heats the blade ${pc((StatRules.heat(p.stats) - 1f) * 100f)} more."
            }
            val base = if (q == StatId.CRIT) LootBalanceConfig.CRIT_CHANCE else level[q]
            val max = when (q) { StatId.CRIT -> StatRules.MAX_CRIT; StatId.HEAT -> StatRules.MAX_HEAT; StatId.RESISTANCE -> StatRules.MAX_RESISTANCE; StatId.LEECH -> StatRules.MAX_LEECH; else -> null }
            obj("id" to q.name.lowercase(), "title" to q.title, "value" to q.show(max?.let { minOf(it, base + gear[q] + tree[q] + stones[q]) } ?: (base + gear[q] + tree[q] + stones[q])), "now" to now, "text" to q.text, "max" to max?.let { q.show(it) },
                "level" to q.show(base), "gear" to q.show(gear[q]), "tree" to q.show(tree[q]), "gems" to q.show(stones[q]))
        }
    }

    /** One cold hit, and the seconds until the skill is ready again. */
    private fun hit(k: SkillGemId): Int {
        val p = s.player
        val base = when (k) {
            SkillGemId.CLEAVE -> (p.weaponMinDamage + p.weaponMaxDamage) / 2f + p.heroDamage
            SkillGemId.BOLT -> p.spellPower * GemRules.BOLT_SPELL_MULT
            SkillGemId.FLAME_WAVE -> p.spellPower * GemRules.FLAME_WAVE_SPELL_MULT
            SkillGemId.SHOCKWAVE -> ((p.weaponMinDamage + p.weaponMaxDamage) / 2f + p.heroDamage) * AbilityRules.WAVE_HITS
            SkillGemId.BRINEHOOK -> ((p.weaponMinDamage + p.weaponMaxDamage) / 2f + p.heroDamage) * AbilityRules.HOOK_HITS
        }
        return (base * s.gems.modsFor(k).more).toInt()
    }

    private fun ready(k: SkillGemId): String {
        val p = s.player
        val cut = if (GemTag.SPELL !in k.tags) 1f else 1f - StatRules.cooldownCut(p.stats, s.gems.modsFor(k).cooled)
        val base = when (k) {
            SkillGemId.CLEAVE -> p.cleaveMaxCd
            SkillGemId.BOLT -> p.boltMaxCd
            SkillGemId.FLAME_WAVE -> p.flameMaxCd
            SkillGemId.SHOCKWAVE -> p.shockMaxCd
            SkillGemId.BRINEHOOK -> p.hookMaxCd
        }
        return (base * s.gems.modsFor(k).cooldownMult * cut / p.attackSpeedMult.coerceAtLeast(1f)).asDynamic().toFixed(2) as String
    }

    /** One line for each colour of the blade, straight from the rules. */
    private fun heats(move: (HeatStage) -> HeatMove): Array<dynamic> =
        HeatStage.entries.toList().js { obj("st" to it.ordinal, "name" to it.name.lowercase().replaceFirstChar { c -> c.uppercase() }, "text" to SkillHeat.describe(move(it))) }

    fun menu(): dynamic {
        val lv = s.player.level
        val news = converted
        converted = null // told once
        return obj(
            "level" to lv, "shards" to s.shards, "stats" to stats(), "life" to s.player.maxHp.toInt(), "slots" to GemRules.skillSlots(lv), "sockets" to GemRules.supportSockets(lv),
            "newGems" to GemRules.unlockedAt(lv).toTypedArray(),
            "boons" to emptyArray<dynamic>(), "costs" to obj(),
            "bar" to s.gems.skills.map { it.name }.toTypedArray(),
            "skills" to SkillGemId.entries.filter { it.act == 0 || it in s.gems.abilities }.js { k ->
                obj(
                    "id" to k.name, "title" to k.title, "text" to k.description, "hit" to hit(k), "ready" to ready(k), "heats" to heats { SkillHeat.move(k, it) }, "lvl" to k.unlockLevel, "on" to (k in s.gems.skills),
                    "tags" to k.tags.map { it.label }.toTypedArray(),
                    "supports" to SupportGemId.entries.filter { GemRules.fits(k, it) }.js { u ->
                        obj("id" to u.name, "title" to u.title, "text" to SupportGrades.text(u, s.gems.grade(u)), "kind" to s.gems.grade(u).name, "grade" to s.gems.grade(u).label, "lvl" to 1, "owned" to (u in s.gems.owned), "on" to (u in s.gems.supportsOf(k)), "owner" to s.gems.ownerOf(u)?.title)
                    }
                )
            },
            "passives" to s.gems.passives.js { g ->
                obj(
                    "id" to g.id, "icon" to g.icon, "title" to g.type.title, "say" to g.type.text, "value" to "+" + g.type.show(g.roll), "lo" to g.type.show(g.type.range(g.kind).first), "hi" to g.type.show(g.type.range(g.kind).last),
                    "perfect" to g.perfect, "kind" to g.kind.name, "grade" to g.kind.label, "melt" to PassiveGems.melt(g.kind), "in" to s.gems.placed.entries.firstOrNull { g.id in it.value }?.key,
                    "fits" to PassiveGems.PLACES.filter { PassiveGems.fits(it, g.type) }.toTypedArray()
                )
            },
            "dashSockets" to PassiveGems.sockets("DASH", lv),
            "quench" to obj(
                "id" to "QUENCH", "title" to "Quench", "sockets" to GemRules.formSockets(s.act), "lvl" to 1, "on" to true, "form" to s.gems.form.name,
                "forms" to (if (GemRules.formSockets(s.act) == 0) listOf(QuenchForm.PLAIN) else QuenchForm.entries.toList()).js { f ->
                    obj("id" to f.name, "title" to f.title, "text" to f.text, "heats" to heats { StormRules.heats(f, it) })
                },
                "supports" to SupportGemId.entries.filter { it in GemRules.FORM_FITS }.js { u ->
                    obj("id" to u.name, "title" to u.title, "text" to SupportGrades.text(u, s.gems.grade(u)), "kind" to s.gems.grade(u).name, "grade" to s.gems.grade(u).label, "lvl" to 1, "owned" to (u in s.gems.owned), "on" to (u in s.gems.formGems), "owner" to null)
                }
            ),
            "dash" to obj("title" to "Dash", "text" to "Always with you, and free. It lies in your boots and holds passive gems.", "heats" to heats { SkillHeat.dash.getValue(it) }),
            "tree" to obj(
                "points" to PassiveTree.points(lv, s.passives, FavourRules.points(s.act)), "used" to s.passives.size, "max" to PassiveTree.MAX_POINTS, "w" to PassiveTree.WIDTH, "h" to PassiveTree.HEIGHT,
                "arms" to TreeArm.entries.filter { it != TreeArm.NONE }.js { obj("id" to it.name, "title" to it.title) },
                "builds" to PassiveTree.builds.js { b -> 
                    fun support(u: SupportGemId, on: Boolean) = obj("id" to u.name, "title" to u.title, "own" to (u in s.gems.owned), "on" to on, "act" to u.act)
                    val worn = s.equipped.values.flatMap { listOfNotNull(it.trait, it.also) }
                    val kept = (s.backpack + s.vault.flatten()).flatMap { listOfNotNull(it.trait, it.also) }
                    fun part(t: TraitId): dynamic { val o: dynamic = trait(t, false); o.slot = t.slot.label; o.own = t in kept; o.on = t in worn; o.act = t.act; return o }
                    obj("name" to b.name, "play" to b.play, "ids" to b.ids.toTypedArray(), "form" to b.form.title, "formOn" to (s.gems.form == b.form), "formOpen" to (GemRules.formSockets(s.act) > 0),
                        "quenchGem" to support(b.quenchGem, b.quenchGem in s.gems.formGems),
                        "bar" to b.skills.js { (k, l) -> obj("id" to k.name, "title" to k.title, "own" to (s.gems.knows(k, lv)), "on" to (k in s.gems.skills), "act" to k.act, "gems" to l.js { support(it, it in s.gems.supportsOf(k)) }) },
                        "dash" to b.dash.js { obj("title" to it.title, "icon" to "pg_" + it.name.lowercase()) },
                        "parts" to b.gear.js { part(it) }, "unique" to part(b.unique))
                 },
                "nodes" to PassiveTree.nodes.js { n ->
                    obj("id" to n.id, "title" to n.title, "text" to n.text, "x" to n.x, "y" to n.y, "size" to n.size.name, "opens" to PassiveTree.opensAt(n), "arm" to n.arm.name, "on" to (n.id == PassiveTree.START || n.id in s.passives),
                        "can" to PassiveTree.canTake(lv, s.passives, n.id, FavourRules.points(s.act)), "back" to PassiveTree.canGiveBack(s.passives, n.id))
                },
                "links" to PassiveTree.links.js { arrayOf(it.first, it.second).asDynamic() }
            ),
            "hint" to ActOneRules.nextStep(s.act).hint,
            "zones" to ActOneZone.entries.js { z ->
                obj("id" to z.name, "title" to z.title, "goal" to z.goalText, "from" to z.levels.first, "to" to z.levels.last,
                    "open" to (z in ActOneRules.openZones(s.act)), "done" to (z in s.act.clearedZones), "act" to z.act)
            },
            "favours" to Favour.entries.filter { (it in s.act.favours || it in FavourRules.open(s.act)) }.js { f ->
                obj("id" to f.name, "title" to f.title, "giver" to f.giver, "zone" to f.zone.title, "zoneId" to f.zone.name, "ask" to f.ask, "goal" to f.goal, "thanks" to f.thanks, "state" to (s.act.favours[f]?.name ?: "OPEN"),
                    "gem" to f.gem?.let { obj("title" to it.title, "icon" to "pg_" + it.name.lowercase()) },
                    "reward" to "${f.gem?.let { "a rare ${it.title} gem" } ?: "1 point for the tree"}, ${f.reward.shards} shards, ${f.reward.xp} experience")
            },
            "quests" to ActOneQuest.entries.filter { it in ActOneRules.availableQuests(s.act) || it in s.act.acceptedQuests }.js { q ->
                obj("id" to q.name, "title" to q.title, "giver" to q.giver, "text" to q.text, "taken" to (q in s.act.acceptedQuests), "ready" to ActOneRules.canHandIn(s.act, q),
                    "reward" to listOfNotNull("${q.reward.shards} shards", "${q.reward.xp} experience").joinToString(", "))
            },
            "actDone" to s.act.isComplete,
            "firing" to obj("open" to FiringRules.isOpen(s.act), "done" to s.firing.done, "steps" to FiringRules.STEPS,
                "level" to FiringRules.level(s.player.level, s.act, (s.firing.done + 1).coerceAtMost(FiringRules.STEPS)), "far" to FiringRules.far((s.firing.done + 1).coerceAtMost(FiringRules.STEPS), s.act), "better" to FiringRules.better((s.firing.done + 1).coerceAtMost(FiringRules.STEPS), s.act),
                "now" to s.actRun?.firing?.let { card(it) }, "cards" to s.firing.cards.js { card(it) }),
            "merchant" to ShopRules.merchantOpen(s.act), "smith" to ShopRules.forgeOpen(s.act),
            "whetstones" to s.whetstones, "marks" to s.marks, "markOpen" to SmithRules.markOpen(s.act),
            "markOffer" to ArenaEngine.openOffer(s)?.let { o ->
                val item = (s.equipped.values + s.backpack).firstOrNull { it.id == o.itemId }
                val line = item?.lines?.getOrNull(o.line)
                if (item == null || line == null) null else obj("item" to o.itemId, "line" to o.line, "title" to line.stat.title, "up" to (o.roll - line.roll), "old" to line.stat.show(line.value), "now" to line.stat.show(line.stat.value(o.roll)))
            },
            "stock" to s.stock.js { g -> val o: dynamic = item(g.item); o.price = g.price; o.special = g.special; o },
            "chest" to s.actReward?.shards,
            "worn" to EquipmentSlot.entries.toList().js { sl -> obj("slot" to sl.label, "item" to s.equipped[sl]?.let { item(it) }) },
            "bag" to s.backpack.js { item(it) }, "bagMax" to VaultRules.BAG, "shelfMax" to VaultRules.PLACES,
            "vault" to VaultRules.shelves(s.vault).js { l -> l.js { item(it) } },
            "drops" to s.collectedLoot.js { item(it) },
            "spares" to ItemRules.spareCopies(s.equipped.values, s.backpack).size,
            "traits" to TraitId.pool(4).js { t -> 
                val o: dynamic = trait(t, false)
                o.slot = t.slot.label
                o.found = t in s.foundTraits
                o
            },
            "choice" to s.choice.js { item(it.item, it.pair) },
            "converted" to news?.let { obj("items" to it.items, "shards" to it.shards) }
        )
    }
}

fun main() {}

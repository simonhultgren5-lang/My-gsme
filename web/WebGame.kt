@file:OptIn(ExperimentalJsExport::class)
@file:Suppress("UnsafeCastFromDynamic", "NON_EXPORTABLE_TYPE")
package com.example.web

import com.example.data.models.*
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
    private var s: ArenaState = ArenaState.initial(1, MAGIC_FIND)

    fun start(save: String?) {
        val loadout = try {
            if (save == null) null else InventoryRepository.decodeLoadout(save)
        } catch (_: Throwable) { null } ?: InventoryRepository.defaultStarterLoadout()
        s = ArenaState.initial(loadout.heroLevel, MAGIC_FIND, loadout)
    }
    private var stock: List<LootItem> = emptyList()

    fun zone(name: String) { s = ArenaEngine.startZone(s, ActOneZone.valueOf(name)); stock = emptyList() }
    fun retry() { s = ArenaEngine.retryZone(s) }
    fun accept(name: String) { s = ArenaEngine.acceptQuest(s, ActOneQuest.valueOf(name)) }
    fun handIn(name: String) { s = ArenaEngine.handInQuest(s, ActOneQuest.valueOf(name)) }
    fun buy(id: String) {
        val i = stock.firstOrNull { it.id == id } ?: return
        val before = s.backpack.size
        s = ArenaEngine.buyItem(s, i)
        if (s.backpack.size > before) stock = stock - i
    }
    fun forge(what: String, id: String) {
        s = when (what) {
            "temper" -> ArenaEngine.temperItem(s, id)
            "reforge" -> ArenaEngine.reforgeItem(s, id)
            else -> ArenaEngine.upgradeItemRarity(s, id)
        }
    }
    /** Back in the village: rested, and the free arena no longer counts as a zone. */
    fun rest() { s = ArenaState.initial(s.player.level, MAGIC_FIND, s.toLoadout()) }

    fun replay() { s = ArenaState.initial(s.player.level, MAGIC_FIND, s.toLoadout(), s.dungeon) }
    fun save(): String = InventoryRepository.encodeLoadout(s.toLoadout())
    fun step(dt: Double, mx: Double, my: Double) { s = ArenaEngine.step(s, dt.toFloat(), mx.toFloat(), my.toFloat()) }
    fun cast(name: String) { SkillGemId.entries.firstOrNull { it.name == name }?.let { s = ArenaEngine.castSkill(s, it) } }
    fun dash(mx: Double, my: Double) { s = ArenaEngine.triggerDash(s, mx.toFloat(), my.toFloat()) }
    fun quench() { s = ArenaEngine.triggerQuench(s) }
    fun boon(name: String) { s.boonChoices.firstOrNull { it.name == name }?.let { s = ArenaEngine.chooseBoon(s, it) } }
    fun skill(name: String) { s = ArenaEngine.toggleSkillGem(s, SkillGemId.valueOf(name)) }
    fun support(skill: String, sup: String) { s = ArenaEngine.toggleSupportGem(s, SkillGemId.valueOf(skill), SupportGemId.valueOf(sup)) }
    fun equip(id: String) { s = ArenaEngine.equipItem(s, id) }
    fun salvage(id: String) { s = ArenaEngine.salvageItem(s, id) }
    fun takeOff(slot: String) { EquipmentSlot.entries.firstOrNull { it.label == slot }?.let { s = ArenaEngine.unequipSlot(s, it) } }
    fun equipBest() { s = ArenaEngine.equipBestGear(s) }

    /** The floor plan. It never changes during a visit, so the page asks for it once. */
    fun level(): dynamic {
        val m = s.map ?: return null
        fun rect(r: MapRect, kind: String?): dynamic = obj("x0" to r.x0, "y0" to r.y0, "x1" to r.x1, "y1" to r.y1, "kind" to kind)
        return obj(
            "rooms" to m.rooms.js { rect(it.rect, it.kind.name) },
            "halls" to m.halls.js { rect(it, null) },
            "pillars" to m.pillars.js { obj("x" to it.x, "y" to it.y, "r" to it.r) }
        )
    }

    fun view(): dynamic {
        val p = s.player
        return obj(
            "phase" to s.phase.name, "t" to s.elapsedSeconds, "wave" to s.wave, "waves" to s.maxWaves, "shake" to s.shakeMagnitude,
            "banner" to (if (s.activeBannerTimer > 0f) s.activeBannerText else null), "waveBanner" to s.waveBannerTimer,
            "zone" to s.actRun?.zone?.name, "goal" to s.actRun?.zone?.goalText, "bossWave" to (s.map == null && s.wave == s.maxWaves),
            "room" to (s.map?.roomAt(p.x, p.y) ?: -1), "cleared" to s.clearedRooms.toTypedArray(),
            "target" to s.map?.let { m -> m.fightRooms.firstOrNull { it !in s.clearedRooms }?.let { obj("x" to m.rooms[it].rect.cx, "y" to m.rooms[it].rect.cy, "room" to it) } },
            "chests" to s.chests.js { obj("x" to it.x, "y" to it.y, "open" to it.opened) },
            "combo" to s.comboCount, "kills" to s.kills, "score" to s.score, "bag" to s.backpack.size,
            "sfx" to s.soundEvent?.let { obj("id" to it.id.toString(), "name" to (it.combatSfx?.name ?: ("LOOT_" + it.rarity.name))) },
            "p" to obj(
                "x" to p.x, "y" to p.y, "fx" to p.facingX, "fy" to p.facingY, "hp" to p.hp, "maxHp" to p.maxHp, "xp" to p.xp / p.xpToNext,
                "level" to p.level, "hurt" to p.hurtFlash, "dash" to p.dashTimer, "storm" to p.bladestormTimer, "spin" to p.spinAngleRad,
                "heat" to p.heat, "stage" to HeatRules.stage(p.heat).ordinal, "white" to p.whiteTimer / HeatRules.WHITE_SECONDS, "quenches" to p.quenches, "folds" to p.folds, "lastFolds" to p.lastFolds, "foldsLost" to p.foldsLost,
                "lastQuench" to p.lastQuench.ordinal, "quenchR" to HeatRules.stage(p.heat).quenchRadius, "legend" to p.activeLegendaries.size,
                "dashCd" to p.dashCd, "dashMax" to maxOf(p.dashMaxCd / p.attackSpeedMult, 0.75f), "tier" to (s.equipped[EquipmentSlot.CUIRASS]?.rarity?.ordinal ?: 0)
            ),
            "skills" to s.gems.skills.js { k ->
                val (left, max) = when (k) {
                    SkillGemId.CLEAVE -> p.cleaveCd to p.cleaveMaxCd
                    SkillGemId.BOLT -> p.boltCd to p.boltMaxCd
                    SkillGemId.FLAME_WAVE -> p.flameCd to p.flameMaxCd
                }
                obj("id" to k.name, "cd" to left, "max" to max / p.attackSpeedMult)
            },
            "gemDot" to GemRules.hasSomethingToPlace(s.gems, p.level),
            "enemies" to s.enemies.filter { s.map == null || kotlin.math.abs(it.x - p.x) + kotlin.math.abs(it.y - p.y) < 3.2f }.js { e ->
                obj(
                    "id" to e.id.toString(), "type" to e.type.name, "x" to e.x, "y" to e.y, "hp" to e.hp / e.maxHp, "flash" to e.hitFlash,
                    "chill" to e.chillTimer, "burn" to e.burnTimer, "tel" to e.telegraphTimer, "telMax" to e.telegraphDuration,
                    "telR" to e.telegraphRadius, "rage" to e.enraged, "sleep" to !e.awake, "stun" to e.staggerTimer, "cd" to e.attackCd, "shell" to e.shell,
                    // docs/BRIDGE_COMBAT.md
                    "rank" to e.rank.name, "title" to e.title, "powers" to e.powers.map { it.title }.toTypedArray(), "size" to e.size, "mood" to e.mood.name,
                    "move" to e.move.name, "run" to (e.moveTimer > 0f), "rest" to e.restTimer, "face" to e.face, "takes" to e.takes, "open" to (e.mind.open > 0f), "alarm" to e.mind.alarm,
                    "telShape" to (if (e.telegraphTimer > 0f || e.moveTimer > 0f) (if (e.move == MobMove.NONE) TelShape.CIRCLE else e.move.shape)?.name else null),
                    "telX" to (if (e.move == MobMove.NONE) e.x else e.telX), "telY" to (if (e.move == MobMove.NONE) e.y else e.telY),
                    "telA" to e.telA, "telLen" to (if (e.move == MobMove.NONE) e.telegraphRadius else e.telLen), "telW" to e.telWide
                )
            },
            "hazards" to s.hazards.js { h ->
                obj("id" to h.id.toString(), "kind" to h.kind.name, "shape" to h.shape.name, "x" to h.x, "y" to h.y, "r" to h.r, "a" to h.a, "len" to h.len, "w" to h.w,
                    "k" to (if (h.armed) h.life / h.lifeMax.coerceAtLeast(0.01f) else 1f - h.wait / h.waitMax), "armed" to h.armed)
            },
            "links" to s.links.js { obj("x1" to it.x1, "y1" to it.y1, "x2" to it.x2, "y2" to it.y2, "kind" to it.kind, "armed" to it.armed) },
            "shots" to s.projectiles.js { obj("x" to it.x, "y" to it.y, "vx" to it.vx, "vy" to it.vy, "mine" to it.fromPlayer) },
            "arcs" to s.slashArcs.js { obj("x" to it.x, "y" to it.y, "a" to it.angleRad, "r" to it.range, "k" to it.life / it.maxLife, "nova" to it.isNova, "c" to it.colorKey.name) },
            "flames" to s.flameWaves.js { obj("x" to it.x, "y" to it.y, "a" to it.angleRad, "r" to it.range, "k" to 1f - it.life / it.maxLife) },
            "bolts" to s.lightningArcs.js { obj("x1" to it.x1, "y1" to it.y1, "x2" to it.x2, "y2" to it.y2, "k" to it.life / it.maxLife) },
            "rifts" to s.voidRifts.js { obj("x" to it.x, "y" to it.y, "r" to it.radius, "k" to it.life / it.maxLife) },
            "loot" to s.groundLoot.js { obj("x" to it.x, "y" to it.y, "name" to it.item.name, "r" to it.item.rarity.ordinal, "age" to it.age) },
            "texts" to s.floatingTexts.js { obj("x" to it.x, "y" to it.y, "s" to it.text, "crit" to it.isCrit, "heal" to it.isHeal, "loot" to (if (it.isLoot) it.lootRarity?.ordinal else null), "k" to it.life / it.maxLife) },
            "parts" to s.particles.js { obj("x" to it.x, "y" to it.y, "k" to it.life / it.maxLife, "z" to it.sizeDp, "c" to it.colorKey.name) }
        )
    }

    private fun item(i: LootItem, eq: LootItem?): dynamic {
        val d = i.stats - (eq?.stats ?: CharacterAttributes())
        fun stats(a: CharacterAttributes) = arrayOf(a.strength, a.intelligence, a.dexterity, a.vitality, a.haste)
        return obj(
            "id" to i.id, "name" to i.name, "slot" to i.slotType.label, "r" to i.rarity.ordinal, "rarity" to i.rarity.name.lowercase().replaceFirstChar { it.uppercase() }, "lvl" to i.itemLevel,
            "power" to i.itemPower, "dPower" to i.itemPower - (eq?.itemPower ?: 0), "min" to i.weaponMinDamage, "max" to i.weaponMaxDamage,
            "dMin" to i.weaponMinDamage - (eq?.weaponMinDamage ?: 0), "dMax" to i.weaponMaxDamage - (eq?.weaponMaxDamage ?: 0),
            "stats" to stats(i.stats), "dStats" to stats(d), "effect" to i.legendaryEffectDesc
        )
    }

    fun shop(): Array<dynamic> {
        if (stock.isEmpty()) stock = MerchantRules.stock(s.player.level)
        return stock.js { i ->
            val o: dynamic = item(i, s.equipped[i.slotType])
            o.price = MerchantRules.price(i)
            o
        }
    }

    fun menu(): dynamic {
        val lv = s.player.level
        return obj(
            "level" to lv, "shards" to s.shards, "slots" to GemRules.skillSlots(lv), "sockets" to GemRules.supportSockets(lv),
            "newGems" to GemRules.unlockedAt(lv).toTypedArray(),
            "boons" to s.boonChoices.js { obj("id" to it.name, "title" to it.title, "text" to it.description) },
            "skills" to SkillGemId.entries.js { k ->
                obj(
                    "id" to k.name, "title" to k.title, "text" to k.description, "lvl" to k.unlockLevel, "on" to (k in s.gems.skills),
                    "tags" to k.tags.map { it.label }.toTypedArray(),
                    "supports" to SupportGemId.entries.filter { GemRules.fits(k, it) }.js { u ->
                        obj("id" to u.name, "title" to u.title, "text" to u.description, "lvl" to u.unlockLevel, "on" to (u in s.gems.supportsOf(k)), "owner" to s.gems.ownerOf(u)?.title)
                    }
                )
            },
            "hint" to ActOneRules.nextStep(s.act).hint,
            "zones" to ActOneZone.entries.js { z ->
                obj("id" to z.name, "title" to z.title, "goal" to z.goalText, "from" to z.levels.first, "to" to z.levels.last,
                    "open" to (z in ActOneRules.openZones(s.act)), "done" to (z in s.act.clearedZones))
            },
            "quests" to ActOneQuest.entries.filter { it in ActOneRules.availableQuests(s.act) || it in s.act.acceptedQuests }.js { q ->
                obj("id" to q.name, "title" to q.title, "giver" to q.giver, "text" to q.text, "taken" to (q in s.act.acceptedQuests), "ready" to ActOneRules.canHandIn(s.act, q),
                    "reward" to listOfNotNull("${q.reward.shards} shards", "${q.reward.xp} experience", q.reward.item?.let { "a Magic ${it.slot.label.lowercase()}" }, q.unlocks?.let { "opens the ${it.title.lowercase()}" }).joinToString(", "))
            },
            "actDone" to s.act.isComplete,
            "merchant" to (VillageService.MERCHANT in s.act.services), "smith" to (VillageService.FORGE in s.act.services),
            "chest" to s.actReward?.shards,
            "costs" to obj("temper" to ForgeCrafting.COST_TEMPER_LEVEL, "reforge" to ForgeCrafting.COST_REFORGE_STATS, "upgrade" to ForgeCrafting.COST_UPGRADE_RARITY),
            "worn" to EquipmentSlot.entries.toList().js { sl -> obj("slot" to sl.label, "item" to s.equipped[sl]?.let { item(it, null) }) },
            "bag" to s.backpack.js { item(it, s.equipped[it.slotType]) },
            "drops" to s.collectedLoot.js { item(it, null) }
        )
    }
}

private const val MAGIC_FIND = 25f

fun main() {}

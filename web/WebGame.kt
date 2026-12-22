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
    fun replay() { s = ArenaState.initial(s.player.level, MAGIC_FIND, s.toLoadout(), s.dungeon) }
    fun save(): String = InventoryRepository.encodeLoadout(s.toLoadout())
    fun step(dt: Double, mx: Double, my: Double) { s = ArenaEngine.step(s, dt.toFloat(), mx.toFloat(), my.toFloat()) }
    fun cast(name: String) { SkillGemId.entries.firstOrNull { it.name == name }?.let { s = ArenaEngine.castSkill(s, it) } }
    fun dash(mx: Double, my: Double) { s = ArenaEngine.triggerDash(s, mx.toFloat(), my.toFloat()) }
    fun boon(name: String) { s.boonChoices.firstOrNull { it.name == name }?.let { s = ArenaEngine.chooseBoon(s, it) } }
    fun skill(name: String) { s = ArenaEngine.toggleSkillGem(s, SkillGemId.valueOf(name)) }
    fun support(skill: String, sup: String) { s = ArenaEngine.toggleSupportGem(s, SkillGemId.valueOf(skill), SupportGemId.valueOf(sup)) }
    fun equip(id: String) { s = ArenaEngine.equipItem(s, id) }
    fun salvage(id: String) { s = ArenaEngine.salvageItem(s, id) }
    fun equipBest() { s = ArenaEngine.equipBestGear(s) }

    fun view(): dynamic {
        val p = s.player
        return obj(
            "phase" to s.phase.name, "t" to s.elapsedSeconds, "wave" to s.wave, "waves" to s.maxWaves, "shake" to s.shakeMagnitude,
            "banner" to (if (s.activeBannerTimer > 0f) s.activeBannerText else null), "waveBanner" to s.waveBannerTimer,
            "combo" to s.comboCount, "kills" to s.kills, "score" to s.score, "bag" to s.backpack.size,
            "sfx" to s.soundEvent?.let { obj("id" to it.id.toString(), "name" to (it.combatSfx?.name ?: ("LOOT_" + it.rarity.name))) },
            "p" to obj(
                "x" to p.x, "y" to p.y, "fx" to p.facingX, "fy" to p.facingY, "hp" to p.hp, "maxHp" to p.maxHp, "xp" to p.xp / p.xpToNext,
                "level" to p.level, "hurt" to p.hurtFlash, "dash" to p.dashTimer, "storm" to p.bladestormTimer, "spin" to p.spinAngleRad,
                "dashCd" to p.dashCd, "dashMax" to maxOf(p.dashMaxCd / p.attackSpeedMult, 0.75f), "tier" to (s.equipped.values.maxOfOrNull { it.rarity.ordinal } ?: 0)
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
            "enemies" to s.enemies.js { e ->
                obj(
                    "id" to e.id.toString(), "type" to e.type.name, "x" to e.x, "y" to e.y, "hp" to e.hp / e.maxHp, "flash" to e.hitFlash,
                    "chill" to e.chillTimer, "burn" to e.burnTimer, "tel" to e.telegraphTimer, "telMax" to e.telegraphDuration,
                    "telR" to e.telegraphRadius, "rage" to e.enraged
                )
            },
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
            "id" to i.id, "name" to i.name, "slot" to i.slotType.label, "r" to i.rarity.ordinal, "rarity" to i.rarity.label, "lvl" to i.itemLevel,
            "power" to i.itemPower, "dPower" to i.itemPower - (eq?.itemPower ?: 0), "min" to i.weaponMinDamage, "max" to i.weaponMaxDamage,
            "dMin" to i.weaponMinDamage - (eq?.weaponMinDamage ?: 0), "dMax" to i.weaponMaxDamage - (eq?.weaponMaxDamage ?: 0),
            "stats" to stats(i.stats), "dStats" to stats(d), "effect" to i.legendaryEffectDesc
        )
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
            "worn" to EquipmentSlot.entries.toList().js { sl -> obj("slot" to sl.label, "item" to s.equipped[sl]?.let { item(it, null) }) },
            "bag" to s.backpack.js { item(it, s.equipped[it.slotType]) },
            "drops" to s.collectedLoot.js { item(it, null) }
        )
    }
}

private const val MAGIC_FIND = 25f

fun main() {}

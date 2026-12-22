package com.example.data.repository

import android.content.Context
import com.example.data.models.ActOneProgress
import com.example.data.models.CharacterAttributes
import com.example.data.models.EquipmentSlot
import com.example.data.models.GemLoadout
import com.example.data.models.GemRules
import com.example.data.models.LegendaryId
import com.example.data.models.LootAffix
import com.example.data.models.LootBalanceConfig
import com.example.data.models.LootItem
import com.example.data.models.RarityTier
import com.example.data.models.SkillGemId
import com.example.data.models.SupportGemId
import org.json.JSONArray
import org.json.JSONObject

data class HeroLoadout(
    val backpack: List<LootItem> = emptyList(),
    val equipped: Map<EquipmentSlot, LootItem> = emptyMap(),
    val heroLevel: Int = 1,
    val shards: Int = 0,
    val mightLevel: Int = 0,
    val arcanaLevel: Int = 0,
    val fortuneLevel: Int = 0,
    val bestScore: Int = 0,
    val gems: GemLoadout = GemLoadout(),
    val xp: Float = 0f,
    val act: ActOneProgress = ActOneProgress()
)

data class ItemComparison(
    val candidate: LootItem,
    val equipped: LootItem?,
    val itemPowerDelta: Int,
    val minDamageDelta: Int,
    val maxDamageDelta: Int,
    val statDelta: CharacterAttributes
)

/**
 * Reliable device-local save/load for inventory, equipped gear, and shards using
 * Android SharedPreferences + org.json (zero extra dependencies, works in Robolectric).
 */
class InventoryRepository(context: Context? = null) {
    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): HeroLoadout {
        val raw = prefs?.getString(KEY_LOADOUT, null) ?: return defaultStarterLoadout()
        return try {
            decodeLoadout(raw)
        } catch (_: Exception) {
            defaultStarterLoadout()
        }
    }

    fun save(loadout: HeroLoadout) {
        prefs?.edit()?.putString(KEY_LOADOUT, encodeLoadout(loadout))?.apply()
    }

    fun clear() {
        prefs?.edit()?.remove(KEY_LOADOUT)?.apply()
    }

    companion object {
        private const val PREFS_NAME = "emberforge_loot_save_v1"
        private const val KEY_LOADOUT = "hero_loadout_json"

        fun defaultStarterLoadout(): HeroLoadout {
            val starterWeapon = GrindSimulatorEngine.rollSpecific(
                rarity = RarityTier.MAGIC,
                slot = EquipmentSlot.WEAPON,
                playerLevel = 1
            )
            return HeroLoadout(
                backpack = emptyList(),
                equipped = mapOf(EquipmentSlot.WEAPON to starterWeapon),
                heroLevel = 1,
                shards = 25
            )
        }

        fun compare(candidate: LootItem, equipped: Map<EquipmentSlot, LootItem>): ItemComparison {
            val current = equipped[candidate.slotType]
            val minDelta = candidate.weaponMinDamage - (current?.weaponMinDamage ?: 0)
            val maxDelta = candidate.weaponMaxDamage - (current?.weaponMaxDamage ?: 0)
            val powerDelta = candidate.itemPower - (current?.itemPower ?: 0)
            val statDelta = candidate.stats - (current?.stats ?: CharacterAttributes())
            return ItemComparison(
                candidate = candidate,
                equipped = current,
                itemPowerDelta = powerDelta,
                minDamageDelta = minDelta,
                maxDamageDelta = maxDelta,
                statDelta = statDelta
            )
        }

        fun encodeLoadout(loadout: HeroLoadout): String {
            val root = JSONObject()
            root.put("characterLevel", loadout.heroLevel)
            root.put("shards", loadout.shards)
            root.put("mightLevel", loadout.mightLevel)
            root.put("arcanaLevel", loadout.arcanaLevel)
            root.put("fortuneLevel", loadout.fortuneLevel)
            root.put("bestScore", loadout.bestScore)

            val bagArr = JSONArray()
            loadout.backpack.take(LootBalanceConfig.INVENTORY_CAPACITY).forEach {
                bagArr.put(encodeItem(it))
            }
            root.put("backpack", bagArr)

            val eqObj = JSONObject()
            loadout.equipped.forEach { (slot, item) ->
                eqObj.put(slot.name, encodeItem(item))
            }
            root.put("equipped", eqObj)
            root.put("gems", encodeGems(loadout.gems))
            root.put("xp", loadout.xp.toInt())
            root.put("act1", JSONObject().apply {
                put("zones", nameArray(loadout.act.clearedZones.map { it.name }))
                put("accepted", nameArray(loadout.act.acceptedQuests.map { it.name }))
                put("done", nameArray(loadout.act.doneQuests.map { it.name }))
                put("services", nameArray(loadout.act.services.map { it.name }))
            })
            return root.toString()
        }

        fun decodeLoadout(raw: String): HeroLoadout {
            val root = JSONObject(raw)
            val heroLevel = root.optInt("characterLevel", 1).coerceIn(1, 100)
            val shards = root.optInt("shards", 0).coerceAtLeast(0)

            val bagList = mutableListOf<LootItem>()
            val bagArr = root.optJSONArray("backpack")
            if (bagArr != null) {
                for (i in 0 until bagArr.length()) {
                    bagArr.optJSONObject(i)?.let { bagList.add(decodeItem(it)) }
                }
            }

            val equippedMap = mutableMapOf<EquipmentSlot, LootItem>()
            val eqObj = root.optJSONObject("equipped")
            if (eqObj != null) {
                EquipmentSlot.entries.forEach { slot ->
                    eqObj.optJSONObject(slot.name)?.let {
                        equippedMap[slot] = decodeItem(it)
                    }
                }
            }
            return HeroLoadout(
                backpack = bagList.take(LootBalanceConfig.INVENTORY_CAPACITY),
                equipped = equippedMap,
                heroLevel = heroLevel,
                shards = shards,
                mightLevel = root.optInt("mightLevel", 0).coerceIn(0, 5),
                arcanaLevel = root.optInt("arcanaLevel", 0).coerceIn(0, 5),
                fortuneLevel = root.optInt("fortuneLevel", 0).coerceIn(0, 5),
                bestScore = root.optInt("bestScore", 0).coerceAtLeast(0),
                gems = GemRules.normalize(decodeGems(root.optJSONObject("gems")), heroLevel),
                xp = root.optInt("xp", 0).coerceAtLeast(0).toFloat(),
                act = decodeAct(root.optJSONObject("act1"))
            )
        }

        private fun nameArray(names: List<String>) = JSONArray().also { arr -> names.forEach { arr.put(it) } }

        private fun names(arr: JSONArray?): List<String> =
            if (arr == null) emptyList() else (0 until arr.length()).map { arr.optString(it) }

        /** Saves from before Act 1 start the act from the beginning, but keep crafting open. */
        private fun decodeAct(obj: JSONObject?): ActOneProgress =
            if (obj == null) ActOneProgress.forOldSave()
            else ActOneProgress.fromSaved(
                names(obj.optJSONArray("zones")),
                names(obj.optJSONArray("accepted")),
                names(obj.optJSONArray("done")),
                names(obj.optJSONArray("services"))
            )

        private fun encodeGems(gems: GemLoadout): JSONObject {
            val obj = JSONObject()
            val skills = JSONArray()
            gems.skills.forEach { skills.put(it.name) }
            obj.put("skills", skills)
            val supports = JSONObject()
            gems.supports.forEach { (skill, list) ->
                val arr = JSONArray()
                list.forEach { arr.put(it.name) }
                supports.put(skill.name, arr)
            }
            obj.put("supports", supports)
            return obj
        }

        /** Saves from before gems have no "gems" field and get the starting skills. */
        private fun decodeGems(obj: JSONObject?): GemLoadout {
            if (obj == null) return GemLoadout()
            val skills = names(obj.optJSONArray("skills"))
                .mapNotNull { n -> SkillGemId.entries.firstOrNull { it.name == n } }
            val supportsObj = obj.optJSONObject("supports")
            val supports = SkillGemId.entries.associateWith { skill ->
                names(supportsObj?.optJSONArray(skill.name))
                    .mapNotNull { n -> SupportGemId.entries.firstOrNull { it.name == n } }
            }.filterValues { it.isNotEmpty() }
            return GemLoadout(skills, supports)
        }

        private fun encodeItem(item: LootItem): JSONObject {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("slot", item.slot)
            obj.put("slotType", item.slotType.name)
            obj.put("rarity", item.rarity.name)
            obj.put("itemLevel", item.itemLevel)
            obj.put("baseStat", item.baseStat)
            obj.put("chaseScore", item.chaseScore)
            obj.put("designNote", item.designNote)
            obj.put("weaponMinDamage", item.weaponMinDamage)
            obj.put("weaponMaxDamage", item.weaponMaxDamage)
            obj.put("itemPower", item.itemPower)
            if (item.legendaryId != null) obj.put("legendaryId", item.legendaryId)
            if (item.legendaryEffectName != null) obj.put("legendaryEffectName", item.legendaryEffectName)
            if (item.legendaryEffectDesc != null) obj.put("legendaryEffectDesc", item.legendaryEffectDesc)

            val statsObj = JSONObject()
            statsObj.put("str", item.stats.strength)
            statsObj.put("int", item.stats.intelligence)
            statsObj.put("dex", item.stats.dexterity)
            statsObj.put("vit", item.stats.vitality)
            statsObj.put("haste", item.stats.haste)
            obj.put("stats", statsObj)

            val affixArr = JSONArray()
            item.affixes.forEach { a ->
                val ao = JSONObject()
                ao.put("isPrefix", a.isPrefix)
                ao.put("statText", a.statText)
                ao.put("tierLabel", a.tierLabel)
                affixArr.put(ao)
            }
            obj.put("affixes", affixArr)
            return obj
        }

        private fun decodeItem(obj: JSONObject): LootItem {
            val slotType = EquipmentSlot.fromLabel(obj.optString("slotType", obj.optString("slot", "WEAPON")))
            val rarityName = obj.optString("rarity", RarityTier.COMMON.name)
            val rarity = RarityTier.entries.firstOrNull { it.name == rarityName } ?: RarityTier.COMMON

            val statsObj = obj.optJSONObject("stats")
            val stats = CharacterAttributes(
                strength = statsObj?.optInt("str", 0) ?: 0,
                intelligence = statsObj?.optInt("int", 0) ?: 0,
                dexterity = statsObj?.optInt("dex", 0) ?: 0,
                vitality = statsObj?.optInt("vit", 0) ?: 0,
                haste = statsObj?.optInt("haste", 0) ?: 0
            )

            val affixList = mutableListOf<LootAffix>()
            val affixArr = obj.optJSONArray("affixes")
            if (affixArr != null) {
                for (i in 0 until affixArr.length()) {
                    val ao = affixArr.optJSONObject(i) ?: continue
                    affixList.add(
                        LootAffix(
                            isPrefix = ao.optBoolean("isPrefix", true),
                            statText = ao.optString("statText", ""),
                            tierLabel = ao.optString("tierLabel", "T1")
                        )
                    )
                }
            }

            val legId = obj.optString("legendaryId").takeIf { it.isNotBlank() }
            val legDef = LegendaryId.fromId(legId)
            return LootItem(
                id = obj.optString("id", "item_${System.nanoTime()}"),
                name = obj.optString("name", "Unknown Item"),
                slot = obj.optString("slot", slotType.label),
                rarity = rarity,
                itemLevel = obj.optInt("itemLevel", 1).coerceIn(1, 100),
                baseStat = obj.optString("baseStat", ""),
                affixes = affixList,
                chaseScore = obj.optInt("chaseScore", 25),
                designNote = obj.optString("designNote", ""),
                slotType = slotType,
                weaponMinDamage = obj.optInt("weaponMinDamage", 0),
                weaponMaxDamage = obj.optInt("weaponMaxDamage", 0),
                stats = stats,
                legendaryId = legId,
                legendaryEffectName = obj.optString("legendaryEffectName").takeIf { it.isNotBlank() } ?: legDef?.effectName,
                legendaryEffectDesc = obj.optString("legendaryEffectDesc").takeIf { it.isNotBlank() } ?: legDef?.effectDescription,
                itemPower = obj.optInt("itemPower", 20)
            )
        }
    }
}

package com.example.data.repository

import android.content.Context
import com.example.data.models.StormRules
import com.example.data.models.Storm
import com.example.data.models.QuenchForm
import com.example.data.models.PassiveGem
import com.example.data.models.PassiveGems
import com.example.data.models.PassiveId
import com.example.data.models.PassiveTree
import com.example.data.models.Favour
import com.example.data.models.FavourState
import com.example.data.models.ActOneProgress
import com.example.data.models.ActOneZone
import com.example.data.models.EquipmentSlot
import com.example.data.models.GemLoadout
import com.example.data.models.Firing
import com.example.data.models.FiringFlaw
import com.example.data.models.FiringPrize
import com.example.data.models.FiringProgress
import com.example.data.models.LootRules
import com.example.data.models.FiringRules
import com.example.data.models.GemRules
import com.example.data.models.Item
import com.example.data.models.ItemKind
import com.example.data.models.ItemRules
import com.example.data.models.PendingChoice
import com.example.data.models.RarityTier
import com.example.data.models.ShopRules
import com.example.data.models.SkillGemId
import com.example.data.models.StockItem
import com.example.data.models.SupportGemId
import com.example.data.models.StatId
import com.example.data.models.StatLine
import com.example.data.models.StatRules
import com.example.data.models.TraitId
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class HeroLoadout(
    val backpack: List<Item> = emptyList(),
    val vault: List<List<Item>> = emptyList(),
    val equipped: Map<EquipmentSlot, Item> = emptyMap(),
    val heroLevel: Int = 1,
    val shards: Int = 0,
    val bestScore: Int = 0,
    val gems: GemLoadout = GemLoadout(),
    val xp: Float = 0f,
    val act: ActOneProgress = ActOneProgress(),
    val foundTraits: Set<TraitId> = emptySet(),
    val livingGiven: Boolean = false,
    val hingeGiven: Boolean = false,
    val bellGiven: Boolean = false,
    val dry: Int = com.example.data.models.LootRules.FIRST_GREAT,
    val passives: Set<String> = emptySet(),
    /** Beams that were not chosen when the hero left the zone. */
    val choice: List<PendingChoice> = emptyList(),
    val stock: List<StockItem> = emptyList(),
    val firing: FiringProgress = FiringProgress(),
    val whetstones: Int = 0,
    val marks: Int = 0,
    val markOffer: com.example.data.models.MarkOffer? = null,
    /** Set only right after an old save was read, so the game can tell the player. It is never saved. */
    val converted: Converted? = null
)

/** What an old save turned into. The shards are already in the loadout. */
data class Converted(val items: Int, val shards: Int)

/**
 * Reliable device-local save/load for inventory, equipped gear, and shards using
 * Android SharedPreferences + org.json (zero extra dependencies, works in Robolectric).
 */
class InventoryRepository(context: Context? = null) {
    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): HeroLoadout {
        val raw = prefs?.getString(KEY_LOADOUT, null) ?: return defaultStarterLoadout()
        val loaded = try {
            decodeLoadout(raw)
        } catch (_: Exception) {
            null
        }
        // The next save overwrites the old one, so an old or unreadable save is kept beside it
        if (loaded == null || loaded.converted != null) prefs?.edit()?.putString(KEY_BACKUP, raw)?.apply()
        return loaded ?: defaultStarterLoadout()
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
        private const val KEY_BACKUP = "hero_loadout_json_backup"

        /** 1: items with five attributes (no "v" field). 2: four slots with a number and a trait. */
        const val VERSION = 2
        const val OLD_ITEM_SHARDS = 6
        const val OLD_RARE_SHARDS = 15

        fun defaultStarterLoadout(): HeroLoadout = HeroLoadout(
            equipped = mapOf(EquipmentSlot.WEAPON to ItemRules.plainWeapon()),
            shards = 25
        )

        fun encodeLoadout(loadout: HeroLoadout): String {
            val root = JSONObject()
            root.put("v", VERSION)
            root.put("characterLevel", loadout.heroLevel)
            root.put("shards", loadout.shards)
            root.put("whetstones", loadout.whetstones)
            root.put("marks", loadout.marks)
            loadout.markOffer?.let { root.put("markOffer", JSONObject().put("item", it.itemId).put("line", it.line).put("roll", it.roll)) }
            root.put("bestScore", loadout.bestScore)

            val bagArr = JSONArray()
            loadout.backpack.forEach { bagArr.put(encodeItem(it)) }
            root.put("backpack", bagArr)
            root.put("vault", JSONArray().also { all -> loadout.vault.forEach { shelf -> all.put(JSONObject().put("items", JSONArray().also { l -> shelf.forEach { l.put(encodeItem(it)) } })) } })

            val eqObj = JSONObject()
            loadout.equipped.forEach { (slot, item) ->
                eqObj.put(slot.name, encodeItem(item))
            }
            root.put("equipped", eqObj)
            root.put("choice", JSONArray().also { arr ->
                loadout.choice.forEach { arr.put(encodeItem(it.item).put("pair", it.pair)) }
            })
            root.put("stock", JSONArray().also { arr ->
                loadout.stock.forEach { arr.put(encodeItem(it.item).put("special", it.special)) }
            })
            root.put("firing", JSONObject().apply {
                put("done", loadout.firing.done)
                put("cards", JSONArray().also { arr ->
                    loadout.firing.cards.forEach { c ->
                        arr.put(JSONObject().put("step", c.step).put("zone", c.zone.name).put("prize", c.prize.name).put("flaws", nameArray(c.flaws.map { it.name })))
                    }
                })
            })
            root.put("found", nameArray(loadout.foundTraits.map { it.name }))
            root.put("tree", nameArray(loadout.passives.toList()))
            root.put("livingGiven", loadout.livingGiven)
            root.put("hingeGiven", loadout.hingeGiven)
            root.put("bellGiven", loadout.bellGiven)
            root.put("dry", loadout.dry)
            root.put("gems", encodeGems(loadout.gems))
            root.put("ownedSupports", nameArray(loadout.gems.owned.map { it.name }))
            root.put("xp", loadout.xp.toInt())
            root.put("act1", JSONObject().apply {
                put("zones", nameArray(loadout.act.clearedZones.map { it.name }))
                put("accepted", nameArray(loadout.act.acceptedQuests.map { it.name }))
                put("done", nameArray(loadout.act.doneQuests.map { it.name }))
                put("services", nameArray(loadout.act.services.map { it.name }))
                put("favours", JSONObject().also { o -> loadout.act.favours.forEach { (f, st) -> o.put(f.name, st.name) } })
            })
            return root.toString()
        }

        fun decodeLoadout(raw: String): HeroLoadout {
            val root = JSONObject(raw)
            return withStock(root, decodeHero(root), raw).copy(firing = decodeFiring(root.optJSONObject("firing")))
        }

        /** A card this version cannot read is dropped, and ArenaState then deals three new ones. */
        private fun decodeFiring(obj: JSONObject?): FiringProgress = if (obj == null) FiringProgress() else FiringProgress(
            done = obj.optInt("done", 0).coerceIn(0, FiringRules.STEPS),
            cards = objects(obj.optJSONArray("cards")).mapNotNull { c ->
                val flaws = names(c.optJSONArray("flaws")).mapNotNull { n -> FiringFlaw.entries.firstOrNull { it.name == n } }.toSet()
                val prize = FiringPrize.entries.firstOrNull { it.name == c.optString("prize") }
                val zone = ActOneZone.entries.firstOrNull { it.name == c.optString("zone") }
                if (zone != null && prize != null) Firing(c.optInt("step", 1).coerceIn(1, FiringRules.STEPS), zone, flaws, prize) else null
            }
        )

        /** Saves from before the shop get a first stock. The seed is the save itself, so loading again shows the same goods. */
        private fun withStock(root: JSONObject, hero: HeroLoadout, raw: String): HeroLoadout {
            val saved = root.optJSONArray("stock")
            return hero.copy(stock = when {
                saved != null -> objects(saved).mapNotNull { obj -> decodeItem(obj)?.let { StockItem(it, obj.optBoolean("special", false)) } }
                ShopRules.merchantOpen(hero.act) -> ShopRules.stock(hero.heroLevel, hero.foundTraits, hero.equipped, Random(raw.hashCode()), LootRules.campaign(hero.act))
                else -> emptyList()
            })
        }

        private fun decodeHero(root: JSONObject): HeroLoadout {
            val heroLevel = root.optInt("characterLevel", 1).coerceIn(1, 100)
            val shards = root.optInt("shards", 0).coerceAtLeast(0)
            val base = HeroLoadout(
                heroLevel = heroLevel,
                bestScore = root.optInt("bestScore", 0).coerceAtLeast(0),
                gems = GemRules.normalize(decodeGems(root.optJSONObject("gems")).copy(owned = ownedSupports(root, heroLevel)), heroLevel, GemRules.MAX_FORM_GEMS),
                xp = root.optInt("xp", 0).coerceAtLeast(0).toFloat(),
                act = decodeAct(root.optJSONObject("act1")),
                passives = PassiveTree.clean(names(root.optJSONArray("tree")).toSet())
            )
            if (root.optInt("v", 1) < 2) return convertOld(root, base, shards)

            // An item this version cannot read becomes shards instead of vanishing
            var unreadable = 0
            fun items(arr: JSONArray?): List<Pair<Item, JSONObject>> = objects(arr).mapNotNull { obj ->
                val item = decodeItem(obj)
                if (item == null) unreadable++
                item?.let { it to obj }
            }
            val bag = items(root.optJSONArray("backpack")).map { it.first }
            val vault = objects(root.optJSONArray("vault")).map { shelf -> items(shelf.optJSONArray("items")).map { it.first } }
            val choice = items(root.optJSONArray("choice")).map { (item, obj) -> PendingChoice(item, obj.optInt("pair", 1).coerceAtLeast(1)) }
            val eqObj = root.optJSONObject("equipped")
            val worn = EquipmentSlot.entries.mapNotNull { slot ->
                val obj = eqObj?.optJSONObject(slot.name) ?: return@mapNotNull null
                val item = decodeItem(obj)?.takeIf { it.slot == slot }
                if (item == null) unreadable++
                item?.let { slot to it }
            }.toMap()
            return base.copy(
                backpack = bag,
                vault = vault,
                equipped = armed(worn),
                shards = shards + unreadable * ItemRules.MELT_SHARDS,
                foundTraits = names(root.optJSONArray("found")).mapNotNull { TraitId.fromId(it) }.toSet() +
                    (bag + worn.values + vault.flatten()).mapNotNull { it.trait },
                livingGiven = root.optBoolean("livingGiven", false),
                hingeGiven = root.optBoolean("hingeGiven", false),
                bellGiven = root.optBoolean("bellGiven", false),
                dry = root.optInt("dry", com.example.data.models.LootRules.FIRST_GREAT),
                choice = choice,
                // Who cleared these zones before the stones were made gets the same two gifts
                whetstones = if (root.optInt("whetstones", -1) >= 0) root.optInt("whetstones", 0) else if (com.example.data.models.ActOneZone.OLD_MINE in decodeAct(root.optJSONObject("act1")).clearedZones) 1 else 0,
                marks = if (root.optInt("marks", -1) >= 0) root.optInt("marks", 0) else if (com.example.data.models.ActOneZone.BURNED_VILLAGE in decodeAct(root.optJSONObject("act1")).clearedZones) 1 else 0,
                markOffer = root.optJSONObject("markOffer")?.let { o ->
                    val id = o.optString("item")
                    val line = o.optInt("line", -1)
                    if (id.isNotEmpty() && line >= 0) com.example.data.models.MarkOffer(id, line, o.optInt("roll", 0)) else null
                }
            )
        }

        private fun armed(worn: Map<EquipmentSlot, Item>): Map<EquipmentSlot, Item> =
            if (EquipmentSlot.WEAPON in worn) worn else worn + (EquipmentSlot.WEAPON to ItemRules.plainWeapon())

        /** Every old item is paid for in shards, and so are the old masteries. */
        private fun convertOld(root: JSONObject, base: HeroLoadout, shards: Int): HeroLoadout {
            val eqObj = root.optJSONObject("equipped")
            // The old game had six slots, so their names are written out here
            val old = objects(root.optJSONArray("backpack")) +
                listOf("WEAPON", "HELM", "CUIRASS", "GLOVES", "RING", "AMULET").mapNotNull { eqObj?.optJSONObject(it) }
            val forItems = old.sumOf { item ->
                val rarity = RarityTier.entries.firstOrNull { it.name == item.optString("rarity", "") } ?: RarityTier.COMMON
                if (rarity >= RarityTier.RARE) OLD_RARE_SHARDS else OLD_ITEM_SHARDS
            }
            // A mastery step cost 25 shards, and 20 more for each step before it
            val forMasteries = listOf("mightLevel", "arcanaLevel", "fortuneLevel").sumOf { key ->
                (0 until root.optInt(key, 0).coerceIn(0, 5)).sumOf { 25 + it * 20 }
            }
            val paid = forItems + forMasteries
            return base.copy(equipped = armed(emptyMap()), shards = shards + paid, converted = Converted(old.size, paid))
        }

        private fun objects(arr: JSONArray?): List<JSONObject> =
            if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }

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
            ).copy(favours = obj.optJSONObject("favours").let { o ->
                Favour.entries.mapNotNull { f -> FavourState.entries.firstOrNull { it.name == o?.optString(f.name) }?.let { f to it } }.toMap()
            })

        private fun ownedSupports(root: JSONObject, level: Int): Set<SupportGemId> {
            val saved = root.optJSONArray("ownedSupports") ?: return GemRules.ownedByLevel(level)
            return names(saved).mapNotNull { n -> SupportGemId.entries.firstOrNull { it.name == n } }.toSet()
        }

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
            obj.put("form", gems.form.name)
            obj.put("formGems", nameArray(gems.formGems.map { it.name }))
            obj.put("abilities", nameArray(gems.abilities.map { it.name }))
            obj.put("grades", JSONObject().also { o -> gems.grades.forEach { (g, k) -> o.put(g.name, k.name) } })
            obj.put("passives", JSONArray().also { a -> gems.passives.forEach { a.put(JSONObject().put("id", it.id).put("type", it.type.name).put("kind", it.kind.name).put("roll", it.roll)) } })
            obj.put("placed", JSONObject().also { o -> gems.placed.forEach { (place, l) -> o.put(place, nameArray(l)) } })
            return obj
        }

        private fun kindOf(name: String?): ItemKind? = ItemKind.entries.firstOrNull { it.name == name && it <= PassiveGems.TOP }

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
            return GemLoadout(
                skills, supports,
                form = QuenchForm.entries.firstOrNull { it.name == obj.optString("form", "") } ?: QuenchForm.PLAIN,
                formGems = names(obj.optJSONArray("formGems")).mapNotNull { n -> SupportGemId.entries.firstOrNull { it.name == n } },
                abilities = names(obj.optJSONArray("abilities")).mapNotNull { n -> SkillGemId.entries.firstOrNull { it.name == n && it.act > 0 } }.toSet(),
                grades = SupportGemId.entries.mapNotNull { g -> kindOf(obj.optJSONObject("grades")?.optString(g.name, ""))?.let { g to it } }.toMap(),
                passives = objects(obj.optJSONArray("passives")).mapNotNull { o ->
                    val type = PassiveId.entries.firstOrNull { it.name == o.optString("type", "") } ?: return@mapNotNull null
                    val kind = kindOf(o.optString("kind", "")) ?: return@mapNotNull null
                    PassiveGem(o.optString("id", "").ifBlank { ItemRules.newId() }, type, kind, o.optInt("roll", 0).coerceIn(type.range(kind).first, type.range(kind).last))
                },
                placed = PassiveGems.PLACES.associateWith { names(obj.optJSONObject("placed")?.optJSONArray(it)) }.filterValues { it.isNotEmpty() }
            )
        }

        private fun encodeItem(item: Item): JSONObject = JSONObject().apply {
            put("id", item.id)
            put("slot", item.slot.name)
            put("kind", item.kind.name)
            item.trait?.let { put("trait", it.name) }
            item.also?.let { put("also", it.name) }
            put("quality", item.quality)
            put("look", item.look)
            put("locked", item.locked)
            put("lines", JSONArray().apply { item.lines.forEach { l -> put(JSONObject().apply { put("s", l.stat.name); put("t", l.tier); put("v", l.roll) }) } })
        }

        /** Null when the slot or the trait is unknown, so nothing half-read can be worn. */
        private fun decodeItem(obj: JSONObject): Item? {
            val slot = EquipmentSlot.entries.firstOrNull { it.name == obj.optString("slot", "") } ?: return null
            val kind = ItemKind.entries.firstOrNull { it.name == obj.optString("kind", "") } ?: return null
            val trait = TraitId.fromId(obj.optString("trait", "")).takeIf { kind.marked }
            if (kind.marked && (trait?.slot != slot || trait.unique != (kind == ItemKind.UNIQUE))) return null
            val lines = objects(obj.optJSONArray("lines")).mapNotNull { l ->
                val stat = StatId.entries.firstOrNull { it.name == l.optString("s", "") } ?: return@mapNotNull null
                val tier = l.optInt("t", 1).coerceIn(1, StatRules.TOP_TIER)
                StatLine(stat, tier, l.optInt("v", 0).coerceIn(stat.range(tier).first, stat.range(tier).last))
            }.distinctBy { it.stat }.take(StatRules.linesFor(kind))
            // Saves from before stats: every item gets its lines now
            return StatRules.aged(Item(
                id = obj.optString("id", "").ifBlank { ItemRules.newId() },
                slot = slot,
                kind = kind,
                trait = trait,
                quality = obj.optInt("quality", 0).coerceIn(0, ShopRules.MAX_STEP),
                look = obj.optInt("look", 1).coerceIn(1, ItemRules.looks.getValue(slot).size),
                locked = obj.optBoolean("locked", false),
                lines = lines,
                also = TraitId.fromId(obj.optString("also", "")).takeIf { kind == ItemKind.LEGENDARY && it?.slot == slot && it != trait && !it.unique }
            ))
        }
    }
}

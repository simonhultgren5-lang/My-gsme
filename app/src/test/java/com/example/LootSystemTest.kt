package com.example

import com.example.data.models.*
import com.example.data.repository.Converted
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.hypot
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LootSystemTest {

    private fun zone(zone: ActOneZone = ActOneZone.ASHFORD_FIELDS, loadout: HeroLoadout = hero()): ArenaState =
        ArenaEngine.startZone(ArenaState.initial(loadout), zone)

    private fun hero(found: Set<TraitId> = emptySet(), given: Boolean = false) = HeroLoadout(
        equipped = mapOf(EquipmentSlot.WEAPON to ItemRules.plainWeapon()),
        act = ActOneProgress(clearedZones = ActOneZone.entries.toSet()),
        foundTraits = found,
        livingGiven = given
    )

    private fun ArenaState.kill(who: (ArenaEnemy) -> Boolean): ArenaState =
        ArenaEngine.step(copy(hitStopRemaining = 0f, enemies = enemies.map { if (who(it)) it.copy(hp = 0f) else it }), 0.02f, 0f, 0f)

    private fun ArenaState.standAt(g: ArenaGroundLoot) = copy(player = player.copy(x = g.x, y = g.y))

    // --- Items ---

    @Test
    fun numbersFollowTheHeroAndQualityIsASmallStep() {
        EquipmentSlot.entries.forEach { slot ->
            (0 until ItemRules.MAX_QUALITY).forEach { q ->
                assertTrue("$slot $q", ItemRules.number(slot, q + 1, 1) > ItemRules.number(slot, q, 1))
            }
            // Boots, helmet and ring are the same at every level
            if (slot !in setOf(EquipmentSlot.BOOTS, EquipmentSlot.HELMET, EquipmentSlot.RING)) assertTrue("$slot grows", ItemRules.number(slot, 0, 10) > ItemRules.number(slot, 0, 1))
        }
        val worn = EquipmentSlot.entries.associateWith { Item("$it", it) }
        val bare = ArenaPlayer().withGear(mapOf(EquipmentSlot.WEAPON to worn.getValue(EquipmentSlot.WEAPON)))
        val full = ArenaPlayer().withGear(worn)
        assertTrue(full.maxHp > bare.maxHp && full.attackSpeedMult > bare.attackSpeedMult && full.quenchBonus > 0f)
        assertEquals(bare.weaponMaxDamage, full.weaponMaxDamage)
    }

    @Test
    fun severalLivingItemsCanBeWornAndNothingIsLost() {
        val a = LootRules.roll(TraitId.COLD_BITE, ItemKind.LIVING)
        val b = LootRules.roll(TraitId.BOIL_OVER, ItemKind.LIVING)
        val c = LootRules.roll(TraitId.COLD_BITE, ItemKind.LIVING)
        var s = ArenaState.initial().copy(backpack = listOf(a, b, c), equipped = emptyMap())
        s = ArenaEngine.wearItem(ArenaEngine.wearItem(s, a.id), b.id)
        assertEquals(setOf(a.id, b.id), s.equipped.values.map { it.id }.toSet())
        assertTrue("both are the strong ones", s.player.traits[TraitId.COLD_BITE] == true && s.player.traits[TraitId.BOIL_OVER] == true)
        s = ArenaEngine.wearItem(s, c.id)
        assertEquals("only the one in the same place comes off", listOf(a.id), s.backpack.map { it.id })
    }

    @Test
    fun meltingPaysAndRespectsLocksAndTheBestCopy() {
        fun item(id: String, t: TraitId?, q: Int = 0, kind: ItemKind = ItemKind.MARKED, locked: Boolean = false) =
            Item(id, t?.slot ?: EquipmentSlot.WEAPON, if (t == null) ItemKind.PLAIN else kind, t, q, 1, locked)
        val worn = item("worn", TraitId.LAST_COAL, 1)
        val s = ArenaState.initial().copy(
            shards = 0,
            equipped = mapOf(EquipmentSlot.GLOVES to worn),
            backpack = listOf(
                item("same", TraitId.LAST_COAL, 1), item("better", TraitId.LAST_COAL, 3), item("locked", TraitId.LAST_COAL, 0, locked = true),
                item("only", TraitId.COLD_BITE), item("living", TraitId.BOIL_OVER, 2, ItemKind.LIVING), item("weak", TraitId.BOIL_OVER, 3), item("plain", null)
            )
        )
        val all = ArenaEngine.meltSpareCopies(s)
        assertEquals(listOf("better", "locked", "only", "living", "plain"), all.backpack.map { it.id })
        assertEquals(2 * ItemRules.MELT_SHARDS, all.shards)
        assertEquals("Locked", s, ArenaEngine.meltItem(s, "locked"))
        assertEquals("Worn", s, ArenaEngine.meltItem(s, "worn"))
        assertFalse(ArenaEngine.toggleLock(s, "locked").backpack.first { it.id == "locked" }.locked)
        assertTrue(ArenaEngine.toggleLock(s, "worn").equipped.getValue(EquipmentSlot.GLOVES).locked)
    }

    // --- Drops ---

    @Test
    fun everyZoneHasOneCarrierInAMiddleRoom() {
        ActOneZone.entries.forEach { zone ->
            repeat(2000) {
                val s = zone(zone)
                val c = s.enemies.single { it.carrier }
                assertNotEquals(ArenaEnemyType.BOSS, c.type)
                assertTrue(c.room in s.map!!.fightRooms.drop(1).dropLast(1))
                assertTrue("Nothing comes before the first choice", s.enemies.filter { it.surprise }.all { it.room > c.room })
            }
        }
    }

    @Test
    fun pairsAreDifferentAndShowSomethingNewWhileTheyCan() {
        repeat(300) { seed ->
            val r = Random(seed)
            val found = TraitId.common.shuffled(r).take(1 + seed % 8).toSet()
            val (a, b) = LootRules.pair(found, living = seed % 2 == 0, random = r)
            assertNotEquals(a.trait, b.trait)
            if (found.size < TraitId.common.size) assertTrue(a.trait !in found || b.trait !in found)
            assertEquals(seed % 2 == 0, a.living)
            assertFalse(b.living)
            listOf(a, b).forEach { assertEquals(it.trait!!.slot, it.slot) }
        }
        assertEquals("The first lesson is always the same", LootRules.FIRST_PAIR, LootRules.pair(emptySet()).map { it.trait })
    }

    @Test
    fun theHeroTakesOneBeamWhenItIsQuietAndTheOtherMelts() {
        repeat(40) {
            var s = zone()
            val carrier = s.enemies.single { it.carrier }
            s = s.kill { it.id == carrier.id }
            val (one, two) = s.groundLoot.filter { it.beam }.also { assertEquals(2, it.size) }
            val oneId = one.item!!.id
            val twoId = two.item!!.id
            assertTrue(one.beam && two.beam && hypot(one.x - two.x, one.y - two.y) > 0.2f)
            listOf(one, two).forEach { assertFalse("On the floor", s.map!!.blocksShot(it.x, it.y)) }

            // Standing on it does not pick it up
            s = s.standAt(two)
            val before = s
            val stay = ArenaEngine.step(s.copy(enemies = s.enemies.filter { it.room == s.map!!.finalRoom }), 0.02f, 0f, 0f)
            assertEquals(2, stay.groundLoot.count { it.beam })

            val danger = s.copy(enemies = listOf(ArenaEnemy(99, ArenaEnemyType.IMP, two.x + 0.5f, two.y, 9f, 9f, 1f, 1f)))
            assertNull(LootRules.beamInReach(danger))
            assertEquals(danger, ArenaEngine.takeItem(danger, twoId))

            val calm = before.copy(enemies = emptyList())
            assertEquals(twoId, LootRules.beamInReach(calm)?.item?.id)
            val took = ArenaEngine.takeItem(calm, twoId)
            assertEquals(listOf(two.item), took.backpack)
            assertTrue(took.groundLoot.none { it.beam })
            assertEquals(calm.shards + ItemRules.MELT_SHARDS, took.shards)
            assertEquals(setOf(two.item?.trait), took.foundTraits)
            assertEquals("Only once", took, ArenaEngine.takeItem(took, oneId))
        }
    }

    @Test
    fun beamsLeftBehindWaitOnTheEndScreenAndSurviveASave() {
        var s = zone().let { z -> z.copy(enemies = z.enemies.map { it.copy(surprise = false) }) }.kill { true }
        assertEquals(ArenaPhase.VICTORY, s.phase)
        assertEquals(2, s.choice.size)
        val back = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(s.toLoadout()))
        assertEquals(s.choice, back.choice)
        val pick = s.choice[1].item
        val shards = s.shards
        s = ArenaEngine.takeItem(s, pick.id)
        assertEquals(listOf(pick), s.backpack)
        assertTrue(s.choice.isEmpty())
        assertEquals(shards + ItemRules.MELT_SHARDS, s.shards)

        // Walking away from both gives shards for both
        val next = ArenaEngine.startZone(ArenaState.initial(back), ActOneZone.OLD_MINE)
        assertTrue(next.choice.isEmpty())
        assertEquals(back.shards + 2 * ItemRules.MELT_SHARDS, next.shards)
        // Leaving in the middle of a zone keeps them too
        val mid = zone().let { z -> z.kill { it.carrier } }
        assertEquals(2, mid.toLoadout().choice.size)
    }

    @Test
    fun theWardenGivesOneLivingItemInASave() {
        fun warden(l: HeroLoadout) = zone(ActOneZone.FORGE_DEPTHS, l).kill { it.type == ArenaEnemyType.BOSS }
        val first = warden(hero(found = setOf(TraitId.COLD_BITE)))
        assertEquals(1, first.groundLoot.count { it.item?.living == true })
        assertEquals(2, first.groundLoot.count { it.beam })
        val saved = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(first.toLoadout()))
        val second = warden(saved.copy(choice = emptyList()))
        assertEquals(0, second.groundLoot.count { it.item?.living == true })
        assertEquals(2, second.groundLoot.count { it.beam })
        // The carrier and the Warden are two separate choices
        val both = zone(ActOneZone.FORGE_DEPTHS).kill { true }
        assertEquals(listOf(2, 2), both.choice.groupBy { it.pair }.values.map { it.size })
        assertEquals(2, ArenaEngine.takeItem(both, both.choice[0].item.id).choice.size)
    }

    @Test
    fun aSurpriseIsPickedUpByWalkingOverIt() {
        var s = zone(loadout = hero(found = setOf(TraitId.COLD_BITE)))
        val who = s.enemies.first { !it.carrier && !it.steel }
        s = s.copy(enemies = s.enemies.map { it.copy(surprise = it.id == who.id) }).kill { it.id == who.id }
        val drop = s.groundLoot.single { it.item != null }
        assertFalse(drop.beam)
        val waiting = ArenaEngine.step(s.standAt(drop).copy(enemies = s.enemies.filter { it.room == s.map!!.finalRoom }), 0.02f, 0f, 0f)
        assertEquals("It is seen on the floor first", 0, waiting.pickups)
        s = s.copy(groundLoot = listOf(drop.copy(age = 1f)))
        s = ArenaEngine.step(s.standAt(drop).copy(enemies = s.enemies.filter { it.room == s.map!!.finalRoom }), 0.02f, 0f, 0f)
        assertEquals(ArenaPhase.PLAYING, s.phase)
        assertEquals(listOf(drop.item), s.backpack)
        assertTrue(drop.item!!.trait in s.foundTraits)
        assertEquals(1, s.pickups)
    }

    @Test
    fun pilesPayAboutOneShardForEachKill() {
        val r = Random(5)
        val piles = List(20_000) { LootRules.pile(ArenaEnemy(1L, ArenaEnemyType.IMP, 0f, 0f, 1f, 1f, 1f, 1f), r) }
        assertEquals(1.0, piles.average(), 0.05)
        assertEquals(0.25, piles.count { it > 0 } / 20_000.0, 0.02)
        // Whatever is left on the floor when a zone ends still counts
        val s = zone()
        val won = s.kill { true }
        assertTrue(won.groundLoot.isEmpty())
        assertTrue(won.shards > s.shards && won.pickups > 0)
    }

    @Test
    fun everyZoneGivesANewSupportUntilAllAreFound() {
        repeat(60) { seed ->
            val r = Random(seed)
            var owned = emptySet<SupportGemId>()
            var zones = 0
            while (owned.size < SupportGemId.entries.size) {
                // Act 1 first, then the later acts one after another
                val act = (1..4).first { a -> SupportGemId.entries.any { it.act <= a && it !in owned } }
                val gems = LootRules.zoneGems(owned, r, act)
                assertTrue(gems.size in 1..2 && gems.none { it in owned } && gems.distinct() == gems)
                if (zones++ == 0) assertTrue(SupportGemId.KINDLE in gems)
                owned = owned + gems
            }
            assertTrue(LootRules.zoneGems(owned, r, 4).isEmpty())
        }
        // Also for someone who runs past the enemy that has it
        val s = zone()
        val won = s.kill { it.room == s.map!!.finalRoom }
        assertEquals(ArenaPhase.VICTORY, won.phase)
        assertTrue(SupportGemId.KINDLE in won.gems.owned)
    }

    @Test
    fun aSupportGemIsPickedUpAndSaved() {
        val s = ArenaState.initial().let { it.copy(groundLoot = listOf(ArenaGroundLoot(1, it.player.x, it.player.y, gem = SupportGemId.ECHO, age = 1f), ArenaGroundLoot(2, it.player.x, it.player.y, shards = 4, age = 1f))) }
        val got = ArenaEngine.step(s, 0.02f, 0f, 0f)
        assertEquals(setOf(SupportGemId.ECHO), got.gems.owned)
        assertEquals(s.shards + 4, got.shards)
        assertEquals(2, got.pickups)
        assertEquals(got.gems, InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(got.toLoadout())).gems)
        assertEquals("Leaving at once loses nothing", got.toLoadout(), s.toLoadout())
    }

    @Test
    fun aZoneHidesAboutOneItem() {
        val n = List(400) { zone(loadout = hero(found = setOf(TraitId.COLD_BITE))).enemies.count { it.surprise } }
        assertEquals(1.0, n.average(), 0.15)
        assertTrue(n.all { it <= 2 })
    }

    @Test
    fun levellingUpNeverStopsTheFight() {
        val start = zone()
        val p = start.player.copy(xp = start.player.xpToNext + 1f, hp = 20f)
        val s = ArenaEngine.step(start.copy(player = p), 0.02f, 0f, 0f)
        assertEquals(ArenaPhase.PLAYING, s.phase)
        assertEquals(2, s.player.level)
        assertEquals(1, s.levelUps)
        assertEquals(20f + s.player.maxHp * 0.3f, s.player.hp, 0.5f)
        assertTrue(s.player.maxHp > p.maxHp && s.player.weaponMaxDamage > p.weaponMaxDamage)
    }

    // --- Saves ---

    /** Written by the version before this one: level 7, five items, one mastery step. */
    private val oldSave = """{"shards":140,"act1":{"accepted":["ASHES_OF_HOME"],"services":["MERCHANT","FORGE"],"zones":["ASHFORD_FIELDS","OLD_MINE"],"done":["IMPS_IN_THE_FIELDS","THE_MISSING_SMITH"]},"fortuneLevel":0,"gems":{"skills":["CLEAVE","FLAME_WAVE"],"supports":{"CLEAVE":["KINDLE"]}},"mightLevel":1,"arcanaLevel":0,"equipped":{"GLOVES":{"weaponMinDamage":0,"slotType":"GLOVES","baseStat":"Ward: 37","affixes":[{"tierLabel":"T5","statText":"+5 Strength (Attack Power)","isPrefix":true},{"tierLabel":"T5","statText":"+6 Dexterity (Critical)","isPrefix":false},{"tierLabel":"T5","statText":"+7 Haste (Attack & Cast Speed)","isPrefix":false}],"chaseScore":50,"slot":"Gloves","designNote":"Rare iLvl 5 (T5) upgrade candidate. Class-matched smart-loot.","weaponMaxDamage":0,"stats":{"str":5,"vit":0,"dex":6,"haste":7,"int":0},"name":"Radiant Anvil Grips","itemPower":102,"id":"43c709d8-1a5a-4cd5-b36f-634925b3dcef","rarity":"RARE","itemLevel":5},"WEAPON":{"weaponMinDamage":23,"slotType":"WEAPON","baseStat":"Damage: 23\u201333","affixes":[{"tierLabel":"T5","statText":"+6 Dexterity (Critical)","isPrefix":false},{"tierLabel":"T5","statText":"+6 Haste (Attack & Cast Speed)","isPrefix":false}],"chaseScore":30,"slot":"Weapon","designNote":"Focused Uncommon iLvl 8 (T5) roll. Class-matched smart-loot.","weaponMaxDamage":33,"stats":{"str":0,"vit":0,"dex":6,"haste":6,"int":0},"name":"Runed War Axe","itemPower":96,"id":"0ae06c3b-119a-4e28-aeba-edbf9e992911","rarity":"MAGIC","itemLevel":8}},"bestScore":5200,"backpack":[{"weaponMinDamage":0,"slotType":"HELM","baseStat":"Ward: 22","affixes":[],"chaseScore":13,"slot":"Helm","designNote":"Baseline Common iLvl 7 item. Class-matched smart-loot.","weaponMaxDamage":0,"stats":{"str":0,"vit":0,"dex":0,"haste":0,"int":0},"name":"Weathered Spirecrown","itemPower":14,"id":"3375ab9c-f212-49dc-bf3a-8995020b71ae","rarity":"COMMON","itemLevel":7},{"weaponMinDamage":0,"slotType":"RING","baseStat":"Implicit: +4% All Resist","affixes":[{"tierLabel":"T5","statText":"+3 Dexterity (Critical)","isPrefix":false},{"tierLabel":"T5","statText":"+4 Haste (Attack & Cast Speed)","isPrefix":false}],"chaseScore":35,"slot":"Ring","designNote":"Focused Uncommon iLvl 5 (T5) roll. Class-matched smart-loot.","weaponMaxDamage":0,"stats":{"str":0,"vit":0,"dex":3,"haste":4,"int":0},"name":"Runed Ember Band","itemPower":52,"id":"bb8e1186-2193-4960-b8e5-254162292363","rarity":"MAGIC","itemLevel":5},{"weaponMinDamage":0,"slotType":"HELM","legendaryId":"BLOODFORGED_CROWN","baseStat":"Ward: 53","affixes":[{"tierLabel":"T5","statText":"+14 Strength (Attack Power)","isPrefix":true},{"tierLabel":"T5","statText":"+7 Dexterity (Critical)","isPrefix":false},{"tierLabel":"T5","statText":"+19 Vitality (Health)","isPrefix":true},{"tierLabel":"T5","statText":"+8 Haste (Attack & Cast Speed)","isPrefix":false},{"tierLabel":"LEG","statText":"Crimson Tithe: Restore 4% max HP on crit and 10% on kill. Gain +25% Attack Power while below 55% Health.","isPrefix":false}],"chaseScore":85,"slot":"Helm","designNote":"Crimson War Greathelm · iLvl 7 (T5). Crimson Tithe: Restore 4% max HP on crit and 10% on kill. Gain +25% Attack Power while below 55% Health. Smart-rolled for Hero.","weaponMaxDamage":0,"legendaryEffectDesc":"Restore 4% max HP on crit and 10% on kill. Gain +25% Attack Power while below 55% Health.","stats":{"str":14,"vit":19,"dex":7,"haste":8,"int":0},"name":"Bloodforged Crown","itemPower":222,"id":"b2ef405c-0b67-41ec-8356-52c65a169a3a","legendaryEffectName":"Crimson Tithe","rarity":"MYTHIC","itemLevel":7}],"xp":41,"characterLevel":7}"""

    @Test
    fun anOldSaveKeepsItsProgressAndIsPaidForItsItems() {
        val s = InventoryRepository.decodeLoadout(oldSave)
        // Three at 6, two Rare or better at 15, and 25 for the mastery
        assertEquals(Converted(items = 5, shards = 3 * 6 + 2 * 15 + 25), s.converted)
        assertEquals(140 + 73, s.shards)
        assertEquals(7, s.heroLevel)
        assertEquals(41f, s.xp, 0f)
        assertEquals(5200, s.bestScore)
        assertEquals(setOf(ActOneZone.ASHFORD_FIELDS, ActOneZone.OLD_MINE), s.act.clearedZones)
        assertEquals(setOf(ActOneQuest.ASHES_OF_HOME), s.act.acceptedQuests)
        assertEquals(VillageService.entries.toSet(), s.act.services)
        assertEquals(listOf(SkillGemId.CLEAVE, SkillGemId.FLAME_WAVE), s.gems.skills)
        assertEquals(listOf(SupportGemId.KINDLE), s.gems.supportsOf(SkillGemId.CLEAVE))
        assertEquals("All that level 7 had opened", SupportGemId.entries.filter { it.level <= 7 }.toSet(), s.gems.owned)
        assertTrue(s.backpack.isEmpty())
        assertEquals(ItemKind.PLAIN, s.equipped.getValue(EquipmentSlot.WEAPON).kind)

        // Paid once only
        val again = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(ArenaState.initial(s).toLoadout()))
        assertNull(again.converted)
        assertEquals(s.copy(converted = null), again)
    }

    @Test
    fun aNewSaveComesBackTheSame() {
        val items = TraitId.pool(4).map { LootRules.roll(it) } + TraitId.uniques.map { LootRules.roll(it, ItemKind.UNIQUE) } + LootRules.made(ItemKind.LEGENDARY, 2) + LootRules.made(ItemKind.FINE, 2)
        val full = HeroLoadout(
            backpack = items.drop(1) + LootRules.roll(TraitId.FAR_QUENCH, ItemKind.LIVING).copy(locked = true),
            equipped = mapOf(EquipmentSlot.WEAPON to items[0]),
            heroLevel = 9, shards = 3, foundTraits = TraitId.entries.toSet(), livingGiven = true
        )
        assertEquals(full, InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(full)))
    }

    @Test
    fun brokenItemsBecomeShardsAndNobodyIsUnarmed() {
        val s = InventoryRepository.decodeLoadout("""{"v":2,"characterLevel":3,"shards":5,"backpack":[{"slot":"BOOTS","kind":"MARKED"},{"slot":"GLOVES","kind":"MARKED","trait":"COLD_BITE"}]}""")
        assertTrue(s.backpack.isEmpty())
        assertEquals(5 + 2 * ItemRules.MELT_SHARDS, s.shards)
        assertNotNull(s.equipped[EquipmentSlot.WEAPON])
        assertNotNull(InventoryRepository.decodeLoadout("{}").equipped[EquipmentSlot.WEAPON])
    }

    // --- Kept from before ---

    @Test
    fun bladestormSpinsWithGuaranteedCrits() {
        val base = ArenaState.initial()
        val s = ArenaEngine.step(
            base.copy(
                player = base.player.copy(bladestormTimer = 2f),
                enemies = listOf(ArenaEnemy(999L, ArenaEnemyType.BRUTE, 0.08f, 0.25f, 5000f, 5000f, 5f, 0f))
            ), 0.03f, 0f, 0f
        )
        assertTrue(s.floatingTexts.any { it.isCrit && it.text.startsWith("CRIT") })
        assertTrue(s.enemies.first().hp < 5000f)
    }

    @Test
    fun theWardenIsEnragedBelowHalfHealth() {
        val boss = ArenaEnemy(777L, ArenaEnemyType.BOSS, 0f, -0.35f, 200f, 500f, 20f, 0.25f)
        assertTrue(ArenaEngine.step(ArenaState.initial().copy(enemies = listOf(boss)), 0.02f, 0f, 0f).enemies.first().enraged)
    }
}

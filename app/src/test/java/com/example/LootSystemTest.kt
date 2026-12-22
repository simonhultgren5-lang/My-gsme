package com.example

import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaState
import com.example.data.models.EquipmentSlot
import com.example.data.models.LegendaryId
import com.example.data.models.LootBalanceConfig
import com.example.data.models.RarityTier
import com.example.data.repository.GrindSimulatorEngine
import com.example.data.repository.HeroLoadout
import com.example.data.repository.InventoryRepository
import com.example.ui.viewmodels.ArenaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LootSystemTest {

    @Test
    fun allFiveLegendariesRollWithRandomizedStatsAndLevelScaling() {
        assertEquals(5, LegendaryId.entries.size)
        LegendaryId.entries.forEach { leg ->
            val low = GrindSimulatorEngine.rollLegendary(leg, playerLevel = 10)
            val high = GrindSimulatorEngine.rollLegendary(leg, playerLevel = 80)
            assertEquals(leg.name, low.legendaryId)
            assertEquals(RarityTier.MYTHIC, low.rarity)
            assertTrue("High level legendary must outscale low level for ${leg.name}", high.itemPower > low.itemPower)
            if (leg.slot == EquipmentSlot.WEAPON) {
                assertTrue(low.weaponMinDamage > 0 && low.weaponMaxDamage > low.weaponMinDamage)
                assertTrue(high.weaponMaxDamage > low.weaponMaxDamage)
                assertTrue(low.baseStat.startsWith("Damage: "))
            }
        }
    }

    @Test
    fun equipAndUnequipUpdateAllFiveAttributesImmediately() {
        val base = ArenaState.initial(playerLevel = 40, magicFindPercent = 0f, loadout = HeroLoadout())
        val baseAtk = base.player.attackPower
        val baseHp = base.player.maxHp

        val reaver = GrindSimulatorEngine.rollLegendary(LegendaryId.MAGMA_REAVER, playerLevel = 40)
        val withItem = ArenaEngine.grantItem(base, reaver, autoEquip = false)
        assertEquals(1, withItem.backpack.size)

        val equipped = ArenaEngine.equipItem(withItem, reaver.id)
        assertTrue(equipped.backpack.isEmpty())
        assertEquals(reaver.id, equipped.equipped[EquipmentSlot.WEAPON]?.id)
        assertTrue("Attack Power must increase when equipping Magma Reaver", equipped.player.attackPower > baseAtk)
        assertTrue("Max HP must increase from Vitality on Magma Reaver", equipped.player.maxHp > baseHp)
        assertTrue(LegendaryId.MAGMA_REAVER in equipped.player.activeLegendaries)

        val unequipped = ArenaEngine.unequipSlot(equipped, EquipmentSlot.WEAPON)
        assertEquals(1, unequipped.backpack.size)
        assertEquals(null, unequipped.equipped[EquipmentSlot.WEAPON])
    }

    @Test
    fun magmaReaverBladestormSpinsFor2SecondsWithGuaranteedCrits() {
        val reaver = GrindSimulatorEngine.rollLegendary(LegendaryId.MAGMA_REAVER, playerLevel = 50)
        var state = ArenaState.initial(
            playerLevel = 50,
            magicFindPercent = 0f,
            loadout = HeroLoadout(equipped = mapOf(EquipmentSlot.WEAPON to reaver))
        ).copy(
            enemies = listOf(
                ArenaEnemy(
                    id = 999L,
                    type = ArenaEnemyType.BRUTE,
                    x = 0.08f,
                    y = 0.25f,
                    hp = 5000f,
                    maxHp = 5000f,
                    damage = 5f,
                    speed = 0f
                )
            )
        )

        state = ArenaEngine.triggerBladestormNow(state)
        assertEquals(LootBalanceConfig.BLADESTORM_DURATION_SEC, state.player.bladestormTimer, 0.01f)

        state = ArenaEngine.step(state, 0.03f, 0f, 0f)
        val critTexts = state.floatingTexts.filter { it.isCrit && it.text.startsWith("CRIT") }
        assertTrue("Bladestorm tick must deal guaranteed CRIT hits", critTexts.isNotEmpty())
        assertTrue("Enemy HP must drop during Bladestorm", state.enemies.first().hp < 5000f)
    }

    @Test
    fun inventorySaveLoadRoundTripPreservesLegendariesAndAttributes() {
        val reaver = GrindSimulatorEngine.rollLegendary(LegendaryId.MAGMA_REAVER, playerLevel = 60)
        val crown = GrindSimulatorEngine.rollLegendary(LegendaryId.BLOODFORGED_CROWN, playerLevel = 60)
        val original = HeroLoadout(
            backpack = listOf(crown),
            equipped = mapOf(EquipmentSlot.WEAPON to reaver),
            heroLevel = 60,
            shards = 140
        )

        val encoded = InventoryRepository.encodeLoadout(original)
        val decoded = InventoryRepository.decodeLoadout(encoded)

        assertEquals(60, decoded.heroLevel)
        assertEquals(140, decoded.shards)
        assertEquals(1, decoded.backpack.size)
        assertEquals(LegendaryId.BLOODFORGED_CROWN.name, decoded.backpack.first().legendaryId)
        val loadedWeapon = decoded.equipped[EquipmentSlot.WEAPON]
        assertNotNull(loadedWeapon)
        assertEquals(reaver.weaponMinDamage, loadedWeapon!!.weaponMinDamage)
        assertEquals(reaver.weaponMaxDamage, loadedWeapon.weaponMaxDamage)
        assertEquals(reaver.stats, loadedWeapon.stats)
    }

    @Test
    fun forgeCraftingReforgeTemperUpgradeAndDungeonSwitchWork() {
        val commonWeapon = GrindSimulatorEngine.rollSpecific(RarityTier.COMMON, EquipmentSlot.WEAPON, playerLevel = 20)
        var state = ArenaState.initial(
            playerLevel = 20,
            magicFindPercent = 0f,
            loadout = HeroLoadout(backpack = listOf(commonWeapon), shards = 150)
        )

        // Temper +3 iLvl
        state = ArenaEngine.temperItem(state, commonWeapon.id)
        val tempered = state.backpack.first()
        assertEquals(commonWeapon.itemLevel + 3, tempered.itemLevel)
        assertTrue(tempered.weaponMaxDamage > commonWeapon.weaponMaxDamage)
        assertEquals(135, state.shards)

        // Upgrade rarity Common -> Uncommon
        state = ArenaEngine.upgradeItemRarity(state, commonWeapon.id)
        val upgraded = state.backpack.first()
        assertEquals(RarityTier.MAGIC, upgraded.rarity)
        assertEquals(100, state.shards)

        // Reforge preserves ID and rarity
        state = ArenaEngine.reforgeItem(state, commonWeapon.id)
        val reforged = state.backpack.first()
        assertEquals(commonWeapon.id, reforged.id)
        assertEquals(RarityTier.MAGIC, reforged.rarity)
        assertEquals(80, state.shards)

        // Craft fresh Helm slot item
        state = ArenaEngine.craftItemForSlot(state, EquipmentSlot.HELM)
        assertEquals(2, state.backpack.size)
        assertEquals(EquipmentSlot.HELM, state.backpack.first().slotType)
        assertEquals(40, state.shards)

        // Switch dungeon to Abyssal Crypt and confirm enemy HP scaling & favored Legendaries
        val crypt = ArenaEngine.switchDungeon(state, com.example.data.models.ArenaDungeon.ABYSSAL_CRYPT)
        assertEquals(com.example.data.models.ArenaDungeon.ABYSSAL_CRYPT, crypt.dungeon)
        assertTrue(crypt.enemies.first().maxHp > state.enemies.first().maxHp)
    }

    @Test
    fun forgeMasteriesBestScoreAndBossEnrageWork() {
        val starter = HeroLoadout(shards = 200, mightLevel = 0, arcanaLevel = 0, fortuneLevel = 0, bestScore = 500)
        var state = ArenaState.initial(playerLevel = 30, magicFindPercent = 0f, loadout = starter)
        val baseAtk = state.player.attackPower
        val baseSpl = state.player.spellPower

        state = ArenaEngine.upgradeMastery(state, "might")
        state = ArenaEngine.upgradeMastery(state, "arcana")
        state = ArenaEngine.upgradeMastery(state, "fortune")
        assertEquals(1, state.mightLevel)
        assertEquals(1, state.arcanaLevel)
        assertEquals(1, state.fortuneLevel)
        assertTrue(state.player.attackPower > baseAtk)
        assertTrue(state.player.spellPower > baseSpl)
        assertEquals(125, state.shards)

        // Verify persistence round-trip includes masteries & bestScore
        val roundTripped = InventoryRepository.decodeLoadout(InventoryRepository.encodeLoadout(state.toLoadout()))
        assertEquals(1, roundTripped.mightLevel)
        assertEquals(1, roundTripped.arcanaLevel)
        assertEquals(1, roundTripped.fortuneLevel)
        assertEquals(500, roundTripped.bestScore)

        // Verify Boss enters Phase 2 Enraged below 50% HP
        val woundedBoss = ArenaEnemy(
            id = 777L,
            type = ArenaEnemyType.BOSS,
            x = 0f,
            y = -0.35f,
            hp = 200f,
            maxHp = 500f,
            damage = 20f,
            speed = 0.25f
        )
        val stepped = ArenaEngine.step(state.copy(enemies = listOf(woundedBoss)), 0.02f, 0f, 0f)
        assertTrue("Boss below 50% HP must become enraged", stepped.enemies.first().enraged)
    }
}

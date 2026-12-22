package com.example.data.models

import kotlin.random.Random

enum class ArenaPhase {
    PLAYING,
    LEVEL_UP,
    VICTORY,
    DEFEAT
}

enum class ArenaEnemyType(
    val displayName: String,
    val baseHp: Float,
    val baseDamage: Float,
    val speed: Float,
    val radius: Float,
    val xpReward: Float
) {
    IMP("Cinder Imp", 42f, 8f, 0.56f, 0.065f, 18f),
    BRUTE("Obsidian Brute", 105f, 16f, 0.34f, 0.095f, 34f),
    WARLOCK("Rift Warlock", 68f, 14f, 0.30f, 0.075f, 28f),
    BOSS("Forge Warden", 520f, 26f, 0.28f, 0.145f, 120f)
}

enum class ArenaBoon(
    val title: String,
    val description: String,
    val shortTag: String
) {
    WIDE_CLEAVE("Smelted Arc", "+35% Ember Cleave reach & +20% damage", "CLEAVE"),
    TWIN_BOLT("Split Conduit", "Arcane Bolt fires +1 extra piercing bolt", "BOLT"),
    DASH_NOVA("Cinder Wake", "Ember Dash erupts in a ring of fire", "DASH"),
    CRIT_EDGE("Tempered Edge", "+14% Critical Chance & +0.4x Crit damage", "CRIT"),
    VITAL_CORE("Molten Heart", "+40 Max HP & restore 45% health now", "VITAL"),
    HASTE_FORGE("Quenched Tempo", "25% faster cooldowns & +12% move speed", "HASTE")
}

data class ArenaPlayer(
    val x: Float = 0f,
    val y: Float = 0.25f,
    val facingX: Float = 0.707f,
    val facingY: Float = -0.707f,
    val hp: Float = 140f,
    val maxHp: Float = 140f,
    val xp: Float = 0f,
    val xpToNext: Float = 75f,
    val level: Int = 1,
    val attackPower: Float = 26f,
    val critChance: Float = 0.18f,
    val critMultiplier: Float = 1.85f,
    val moveSpeed: Float = 0.78f,
    val cleaveRange: Float = 0.44f,
    val boltCount: Int = 1,
    val cooldownScale: Float = 1f,
    val dashNova: Boolean = false,
    val invulnTimer: Float = 0f,
    val dashTimer: Float = 0f,
    val dashDirX: Float = 0f,
    val dashDirY: Float = 0f,
    val cleaveCd: Float = 0f,
    val cleaveMaxCd: Float = 0.42f,
    val boltCd: Float = 0f,
    val boltMaxCd: Float = 1.35f,
    val dashCd: Float = 0f,
    val dashMaxCd: Float = 2.4f,
    val hurtFlash: Float = 0f
)

data class ArenaEnemy(
    val id: Long,
    val type: ArenaEnemyType,
    val x: Float,
    val y: Float,
    val hp: Float,
    val maxHp: Float,
    val damage: Float,
    val speed: Float,
    val attackCd: Float = 0.8f,
    val hitFlash: Float = 0f,
    val knockVx: Float = 0f,
    val knockVy: Float = 0f,
    val telegraphTimer: Float = 0f,
    val telegraphDuration: Float = 1.1f,
    val telegraphRadius: Float = 0.38f
)

data class ArenaProjectile(
    val id: Long,
    val fromPlayer: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val life: Float,
    val radius: Float,
    val hitIds: Set<Long> = emptySet()
)

data class ArenaSlashArc(
    val id: Long,
    val x: Float,
    val y: Float,
    val angleRad: Float,
    val range: Float,
    val life: Float,
    val maxLife: Float,
    val isNova: Boolean = false
)

data class ArenaGroundLoot(
    val id: Long,
    val x: Float,
    val y: Float,
    val item: LootItem,
    val age: Float = 0f
)

data class ArenaFloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val isCrit: Boolean,
    val isHeal: Boolean = false,
    val isLoot: Boolean = false,
    val lootRarity: RarityTier? = null,
    val life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

data class ArenaParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val sizeDp: Float,
    val colorKey: ParticleColor
)

enum class ParticleColor {
    EMBER, CYAN, VIOLET, GOLD, DANGER
}

data class ArenaSoundEvent(
    val id: Long,
    val rarity: RarityTier
)

data class ArenaState(
    val phase: ArenaPhase = ArenaPhase.PLAYING,
    val player: ArenaPlayer = ArenaPlayer(),
    val enemies: List<ArenaEnemy> = emptyList(),
    val projectiles: List<ArenaProjectile> = emptyList(),
    val slashArcs: List<ArenaSlashArc> = emptyList(),
    val groundLoot: List<ArenaGroundLoot> = emptyList(),
    val floatingTexts: List<ArenaFloatingText> = emptyList(),
    val particles: List<ArenaParticle> = emptyList(),
    val boonChoices: List<ArenaBoon> = emptyList(),
    val collectedLoot: List<LootItem> = emptyList(),
    val wave: Int = 1,
    val maxWaves: Int = 3,
    val waveBannerTimer: Float = 1.6f,
    val spawnQueue: Int = 0,
    val spawnTimer: Float = 0.25f,
    val kills: Int = 0,
    val score: Int = 0,
    val elapsedSeconds: Float = 0f,
    val lootItemLevel: Int = 55,
    val magicFindPercent: Float = 35f,
    val hitStopRemaining: Float = 0f,
    val shakeMagnitude: Float = 0f,
    val soundEvent: ArenaSoundEvent? = null,
    val nextId: Long = 1L,
    val latestPickup: LootItem? = null,
    val pickupBannerTimer: Float = 0f
) {
    val bestDrop: LootItem?
        get() = collectedLoot.maxWithOrNull(
            compareBy<LootItem> { it.rarity.ordinal }.thenBy { it.chaseScore }
        )

    companion object {
        fun initial(playerLevel: Int, magicFindPercent: Float): ArenaState {
            val scaledLevel = playerLevel.coerceIn(1, 100)
            val statScale = 1f + (scaledLevel - 1) * 0.015f
            val baseId = Random.nextLong(1, 1000)
            val levelMult = 1f + (scaledLevel - 1) * 0.012f
            val impHp = ArenaEnemyType.IMP.baseHp * levelMult
            val starterEnemies = listOf(
                ArenaEnemy(
                    id = baseId,
                    type = ArenaEnemyType.IMP,
                    x = -0.52f,
                    y = -0.45f,
                    hp = impHp,
                    maxHp = impHp,
                    damage = ArenaEnemyType.IMP.baseDamage,
                    speed = ArenaEnemyType.IMP.speed
                ),
                ArenaEnemy(
                    id = baseId + 1L,
                    type = ArenaEnemyType.IMP,
                    x = 0.56f,
                    y = -0.38f,
                    hp = impHp,
                    maxHp = impHp,
                    damage = ArenaEnemyType.IMP.baseDamage,
                    speed = ArenaEnemyType.IMP.speed
                )
            )
            return ArenaState(
                player = ArenaPlayer(
                    level = 1,
                    attackPower = 26f * statScale,
                    maxHp = 145f,
                    hp = 145f
                ),
                enemies = starterEnemies,
                wave = 1,
                spawnQueue = 4,
                spawnTimer = 0.9f,
                lootItemLevel = scaledLevel,
                magicFindPercent = magicFindPercent,
                waveBannerTimer = 1.6f,
                nextId = baseId + 2L
            )
        }
    }
}

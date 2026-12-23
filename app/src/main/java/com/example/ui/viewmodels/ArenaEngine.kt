package com.example.ui.viewmodels

import com.example.core.CombatSfx
import com.example.data.models.ActMap
import com.example.data.models.ActOneQuest
import com.example.data.models.ActOneRules
import com.example.data.models.ActOneRun
import com.example.data.models.ActOneZone
import com.example.data.models.ActReward
import com.example.data.models.ArenaBoon
import com.example.data.models.ArenaChest
import com.example.data.models.ArenaDungeon
import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaFlameWave
import com.example.data.models.ArenaFloatingText
import com.example.data.models.ArenaGroundLoot
import com.example.data.models.ArenaLightningArc
import com.example.data.models.ArenaParticle
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaPlayer
import com.example.data.models.ArenaProjectile
import com.example.data.models.ArenaSlashArc
import com.example.data.models.ArenaSoundEvent
import com.example.data.models.ArenaState
import com.example.data.models.ArenaVoidRift
import com.example.data.models.DamageMath
import com.example.data.models.EquipmentSlot
import com.example.data.models.ForgeCrafting
import com.example.data.models.GemRules
import com.example.data.models.HeatRules
import com.example.data.models.HeatStage
import com.example.data.models.PendingEcho
import com.example.data.models.SkillGemId
import com.example.data.models.SkillMods
import com.example.data.models.SupportGemId
import com.example.data.models.VillageService
import com.example.data.models.LegendaryId
import com.example.data.models.LootBalanceConfig
import com.example.data.models.LootItem
import com.example.data.models.MerchantRules
import com.example.data.models.ParticleColor
import com.example.data.models.RarityTier
import com.example.data.repository.GrindSimulatorEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object ArenaEngine {
    private const val ARENA_BOUND = 0.92f
    private const val WAKE_DISTANCE = 0.85f

    /** Keeps things on the floor: inside the arena, or inside the rooms of a map. */
    private fun ArenaState.walk(ox: Float, oy: Float, nx: Float, ny: Float, size: Float = 0.05f): Pair<Float, Float> =
        map?.move(ox, oy, nx, ny, size)
            ?: (nx.coerceIn(-ARENA_BOUND, ARENA_BOUND) to ny.coerceIn(-ARENA_BOUND, ARENA_BOUND))

    fun step(
        state: ArenaState,
        dtRaw: Float,
        moveX: Float,
        moveY: Float
    ): ArenaState {
        val frozen = state.phase != ArenaPhase.PLAYING || state.hitStopRemaining > 0f
        val ready = if (frozen) state else stepGems(state, dtRaw.coerceIn(0.001f, 0.045f))
        return stepCore(ready, dtRaw, moveX, moveY)
    }

    /** Burning, echoes and gem cooldowns. Runs before the main step, which handles the deaths. */
    private fun stepGems(state: ArenaState, dt: Float): ArenaState {
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val enemies = state.enemies.map { e ->
            if (e.burnTimer <= 0f) return@map e
            val tick = e.burnTickCd - dt
            val timer = (e.burnTimer - dt).coerceAtLeast(0f)
            if (tick > 0f && timer > 0f) return@map e.copy(burnTimer = timer, burnTickCd = tick)
            // The last tick only counts the time that has passed since the one before it.
            val dmg = DamageMath.hit(e.burnPerSecond * (GemRules.BURN_TICK - tick.coerceAtLeast(0f)).coerceAtMost(GemRules.BURN_TICK))
            texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.05f, "$dmg", isCrit = false, life = 0.5f, maxLife = 0.5f))
            e.copy(
                hp = e.hp - dmg,
                burnTimer = timer,
                burnTickCd = GemRules.BURN_TICK + tick.coerceAtMost(0f),
                burnPerSecond = if (timer > 0f) e.burnPerSecond else 0f
            )
        }
        val waves = state.flameWaves.mapNotNull { w -> (w.life - dt).takeIf { it > 0f }?.let { w.copy(life = it) } }
        val echoes = state.pendingEchoes.map { it.copy(timer = it.timer - dt) }
        var next = state.copy(
            enemies = enemies,
            floatingTexts = texts,
            flameWaves = waves,
            pendingEchoes = echoes.filter { it.timer > 0f },
            player = state.player.copy(
                flameCd = (state.player.flameCd - dt).coerceAtLeast(0f),
                chainCd = (state.player.chainCd - dt).coerceAtLeast(0f),
                critHealCd = (state.player.critHealCd - dt).coerceAtLeast(0f),
                bladestormCd = (state.player.bladestormCd - dt).coerceAtLeast(0f)
            ),
            nextId = nextId
        )
        echoes.filter { it.timer <= 0f }.forEach { next = castSkill(next, it.skill, isEcho = true) }
        return next
    }

    fun castSkill(state: ArenaState, skill: SkillGemId, isEcho: Boolean = false): ArenaState = when (skill) {
        SkillGemId.CLEAVE -> triggerCleave(state, isEcho)
        SkillGemId.BOLT -> triggerBolt(state, isEcho)
        SkillGemId.FLAME_WAVE -> triggerFlameWave(state, isEcho)
    }

    /** The nearest enemy, but one in the direction the hero moves counts as closer than one behind. */
    private fun aimTarget(state: ArenaState): ArenaEnemy? {
        val p = state.player
        return state.enemies.filter { it.awake && it.hp > 0f }.minByOrNull {
            val dx = it.x - p.x
            val dy = it.y - p.y
            val d = hypot(dx, dy).coerceAtLeast(0.001f)
            val ahead = (dx * p.facingX + dy * p.facingY) / d
            d * (1.5f - 0.5f * ahead)
        }
    }

    /** How many imps and brutes may wind up a blow at the same time. */
    private fun maxAttackers(level: Int): Int = when {
        level < 5 -> 2
        level < 10 -> 3
        level < 20 -> 4
        else -> 5
    }

    private fun withEcho(state: ArenaState, skill: SkillGemId, mods: SkillMods, isEcho: Boolean): ArenaState =
        if (isEcho || !mods.echo) state
        else state.copy(pendingEchoes = state.pendingEchoes + PendingEcho(skill, GemRules.ECHO_DELAY))

    /** The strongest burn wins; a new hit renews the time. */
    private fun ArenaEnemy.ignite(damage: Int, fraction: Float, chill: Boolean = false): ArenaEnemy {
        if (chill) return copy(chillTimer = maxOf(chillTimer, GemRules.CHILL_SECONDS)).ignite(damage, fraction)
        if (fraction <= 0f) return this
        val perSecond = damage * fraction / GemRules.BURN_SECONDS
        val burning = burnTimer > 0f
        return copy(
            burnTimer = GemRules.BURN_SECONDS,
            burnPerSecond = if (burning) maxOf(burnPerSecond, perSecond) else perSecond,
            burnTickCd = if (burning) burnTickCd else GemRules.BURN_TICK
        )
    }

    fun toggleSkillGem(state: ArenaState, skill: SkillGemId): ArenaState =
        state.copy(gems = GemRules.toggleSkill(state.gems, skill, state.player.level))

    fun toggleSupportGem(state: ArenaState, skill: SkillGemId, support: SupportGemId): ArenaState =
        state.copy(gems = GemRules.toggleSupport(state.gems, skill, support, state.player.level))

    fun triggerFlameWave(state: ArenaState, isEcho: Boolean = false): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        if (!isEcho && (state.player.flameCd > 0f || SkillGemId.FLAME_WAVE !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.FLAME_WAVE)
        val p = state.player
        var nextId = state.nextId
        val range = GemRules.FLAME_WAVE_RANGE * mods.areaMult
        val target = aimTarget(state)
            ?.takeIf { hypot(it.x - p.x, it.y - p.y) < range * 1.5f }
        val angle = if (target != null) atan2(target.y - p.y, target.x - p.x) else atan2(p.facingY, p.facingX)
        val power = mods.more * if (isEcho) GemRules.ECHO_POWER else 1f
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        var hits = 0
        var anyCrit = false
        val enemies = state.enemies.map { e ->
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy)
            val inFront = abs(wrapAngle(atan2(dy, dx) - angle)) <= GemRules.FLAME_WAVE_HALF_ANGLE || dist < 0.12f
            if (dist > range + e.type.radius || !inFront) return@map e
            hits++
            val crit = p.bladestormTimer > 0f || Random.nextFloat() < p.critChance
            if (crit) anyCrit = true
            val dmg = DamageMath.hit(
                p.spellPower * GemRules.FLAME_WAVE_SPELL_MULT,
                more = power * e.shellMult(),
                critMult = if (crit) p.critMultiplier else 1f
            )
            texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg", crit))
            val d = dist.coerceAtLeast(0.01f)
            e.copy(hp = e.hp - dmg, hitFlash = 0.16f, knockVx = dx / d * 0.5f, knockVy = dy / d * 0.5f)
                .ignite(dmg, mods.burnFraction, mods.chill)
        }
        repeat(12) {
            val a = angle + (Random.nextFloat() - 0.5f) * 2f * GemRules.FLAME_WAVE_HALF_ANGLE
            particles.add(ArenaParticle(p.x, p.y, cos(a) * range * 2f, sin(a) * range * 2f, 0.4f, 0.4f, 4.5f, ParticleColor.EMBER))
        }
        val cd = (p.flameMaxCd * mods.cooldownMult / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(1f)
        val cast = state.copy(
            player = HeatRules.heated(p, if (hits > 0 && !isEcho) HeatRules.PER_FLAME_WAVE else 0f).copy(facingX = cos(angle), facingY = sin(angle), flameCd = if (isEcho) p.flameCd else cd),
            enemies = enemies,
            floatingTexts = texts,
            particles = particles,
            flameWaves = state.flameWaves + ArenaFlameWave(nextId++, p.x, p.y, angle, range),
            hitStopRemaining = if (hits == 0) 0f else if (anyCrit) 0.04f else 0.02f,
            shakeMagnitude = if (hits > 0) maxOf(state.shakeMagnitude, 7f) else state.shakeMagnitude,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.BOSS_SLAM),
            nextId = nextId
        )
        return withEcho(cast, SkillGemId.FLAME_WAVE, mods, isEcho)
    }

    private fun stepCore(
        state: ArenaState,
        dtRaw: Float,
        moveX: Float,
        moveY: Float
    ): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val dt = dtRaw.coerceIn(0.001f, 0.045f)

        var nextId = state.nextId
        var shake = (state.shakeMagnitude - dt * 36f).coerceAtLeast(0f)
        var waveBanner = (state.waveBannerTimer - dt).coerceAtLeast(0f)
        var pickupBanner = (state.pickupBannerTimer - dt).coerceAtLeast(0f)
        var latestPickup = if (pickupBanner > 0f) state.latestPickup else null
        var activeBannerTimer = (state.activeBannerTimer - dt).coerceAtLeast(0f)
        var activeBannerText = if (activeBannerTimer > 0f) state.activeBannerText else null
        var soundEvent: ArenaSoundEvent? = null

        if (state.hitStopRemaining > 0f) {
            return state.copy(
                hitStopRemaining = (state.hitStopRemaining - dt).coerceAtLeast(0f),
                shakeMagnitude = shake,
                waveBannerTimer = waveBanner,
                pickupBannerTimer = pickupBanner,
                latestPickup = latestPickup,
                activeBannerTimer = activeBannerTimer,
                activeBannerText = activeBannerText
            )
        }

        val speedScale = state.player.attackSpeedMult.coerceAtLeast(1f)
        var player = state.player.copy(
            invulnTimer = (state.player.invulnTimer - dt).coerceAtLeast(0f),
            dashTimer = (state.player.dashTimer - dt).coerceAtLeast(0f),
            cleaveCd = (state.player.cleaveCd - dt).coerceAtLeast(0f),
            boltCd = (state.player.boltCd - dt).coerceAtLeast(0f),
            dashCd = (state.player.dashCd - dt).coerceAtLeast(0f),
            hurtFlash = (state.player.hurtFlash - dt).coerceAtLeast(0f),
            crimsonPulseTimer = (state.player.crimsonPulseTimer - dt).coerceAtLeast(0f),
            bladestormTickCd = (state.player.bladestormTickCd - dt).coerceAtLeast(0f)
        ).let { HeatRules.cooled(it, dt) }

        // Move player
        val (vx, vy) = if (player.dashTimer > 0f) {
            Pair(player.dashDirX * 2.55f, player.dashDirY * 2.55f)
        } else {
            val mag = hypot(moveX, moveY)
            if (mag > 0.08f) {
                val nx = moveX / mag
                val ny = moveY / mag
                player = player.copy(facingX = nx, facingY = ny)
                val speedFactor = mag.coerceAtMost(1f) * player.moveSpeed
                Pair(nx * speedFactor, ny * speedFactor)
            } else Pair(0f, 0f)
        }
        val (heroX, heroY) = state.walk(player.x, player.y, player.x + vx * dt, player.y + vy * dt)
        player = player.copy(x = heroX, y = heroY)

        val enemies = state.enemies.toMutableList()
        val projectiles = state.projectiles.toMutableList()
        val arcs = state.slashArcs.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(life = rem) else null
        }.toMutableList()
        val lightnings = state.lightningArcs.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(life = rem) else null
        }.toMutableList()
        val rifts = state.voidRifts.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(life = rem, tickCd = (it.tickCd - dt).coerceAtLeast(0f)) else null
        }.toMutableList()
        val texts = state.floatingTexts.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(y = it.y - dt * 0.16f, life = rem) else null
        }.toMutableList()
        val particles = state.particles.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(x = it.x + it.vx * dt, y = it.y + it.vy * dt, life = rem) else null
        }.toMutableList()
        val loot = state.groundLoot.map { it.copy(age = it.age + dt) }.toMutableList()
        val collectedLoot = state.collectedLoot.toMutableList()
        val backpack = state.backpack.toMutableList()
        var shards = state.shards

        var spawnQueue = state.spawnQueue
        var spawnTimer = state.spawnTimer - dt
        var wave = state.wave
        var kills = state.kills
        var score = state.score
        var comboTimer = (state.comboTimer - dt).coerceAtLeast(0f)
        var comboCount = if (comboTimer > 0f) state.comboCount else 0
        var hitStop = 0f

        val hasBloodCrown = LegendaryId.BLOODFORGED_CROWN in player.activeLegendaries
        val hasStormkeeper = LegendaryId.STORMKEEPER in player.activeLegendaries
        val hasFrostHeart = LegendaryId.FROSTBOUND_HEART in player.activeLegendaries
        val hasVoidcaller = LegendaryId.VOIDCALLER in player.activeLegendaries
        val hasMagmaReaver = LegendaryId.MAGMA_REAVER in player.activeLegendaries

        val lowHpMult = if (hasBloodCrown && player.hp / player.maxHp <= LootBalanceConfig.BLOOD_LOW_HP_THRESHOLD) {
            LootBalanceConfig.BLOOD_LOW_HP_ATK_MULT
        } else 1f

        // Active MAGMA REAVER Bladestorm (2.0s spin, guaranteed critical hits)
        if (player.bladestormTimer > 0f) {
            val nextSpin = player.spinAngleRad + dt * 16f
            val nextTimer = (player.bladestormTimer - dt).coerceAtLeast(0f)
            player = player.copy(bladestormTimer = nextTimer, spinAngleRad = nextSpin)

            if (Random.nextFloat() < 0.72f) {
                val a = nextSpin + Random.nextFloat() * 0.6f
                particles.add(
                    ArenaParticle(
                        player.x + cos(a) * 0.24f,
                        player.y + sin(a) * 0.24f,
                        cos(a) * 0.55f,
                        sin(a) * 0.55f,
                        0.22f,
                        0.22f,
                        4.8f,
                        if (Random.nextBoolean()) ParticleColor.EMBER else ParticleColor.GOLD
                    )
                )
            }

            if (player.bladestormTickCd <= 0f) {
                player = player.copy(bladestormTickCd = LootBalanceConfig.BLADESTORM_TICK_INTERVAL / speedScale.coerceAtMost(1.8f))
                arcs.add(
                    ArenaSlashArc(
                        id = nextId++,
                        x = player.x,
                        y = player.y,
                        angleRad = nextSpin,
                        range = LootBalanceConfig.BLADESTORM_RADIUS,
                        life = 0.20f,
                        maxLife = 0.20f,
                        isNova = true,
                        colorKey = ParticleColor.EMBER
                    )
                )
                for (idx in enemies.indices) {
                    val e = enemies[idx]
                    val dx = e.x - player.x
                    val dy = e.y - player.y
                    val dist = hypot(dx, dy)
                    if (dist <= LootBalanceConfig.BLADESTORM_RADIUS + e.type.radius) {
                        val baseRoll = rollAttackDamage(player, lowHpMult) * LootBalanceConfig.BLADESTORM_DAMAGE_MULT
                        // Guaranteed critical hits during Bladestorm!
                        val dmg = (baseRoll * player.critMultiplier).roundToInt().coerceAtLeast(1)
                        val kx = if (dist > 0.01f) dx / dist else 1f
                        val ky = if (dist > 0.01f) dy / dist else 0f
                        enemies[idx] = e.copy(
                            hp = e.hp - dmg,
                            hitFlash = 0.14f,
                            knockVx = kx * 0.35f,
                            knockVy = ky * 0.35f
                        )
                        texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.11f, "CRIT $dmg!", isCrit = true, isLegendaryProc = true))
                        shake = maxOf(shake, 6f)

                        if (hasBloodCrown && player.critHealCd <= 0f) {
                            val heal = (player.maxHp * LootBalanceConfig.BLOOD_CRIT_HEAL_PCT).roundToInt().coerceAtLeast(1)
                            player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp), crimsonPulseTimer = 0.22f, critHealCd = LootBalanceConfig.BLOOD_CRIT_HEAL_COOLDOWN)
                        }
                        if (hasStormkeeper && player.chainCd <= 0f) {
                            player = player.copy(chainCd = LootBalanceConfig.STORM_CHAIN_COOLDOWN)
                            nextId = triggerChainTempest(enemies, idx, player, lightnings, texts, particles, nextId)
                        }
                    }
                }
            }
        }

        // Active VOIDCALLER Rift Singularities (pull inward + spell damage)
        for (rIdx in rifts.indices) {
            val rift = rifts[rIdx]
            var doDamage = false
            if (rift.tickCd <= 0f) {
                rifts[rIdx] = rift.copy(tickCd = 0.28f)
                doDamage = true
            }
            for (eIdx in enemies.indices) {
                val e = enemies[eIdx]
                val dx = rift.x - e.x
                val dy = rift.y - e.y
                val dist = hypot(dx, dy)
                if (dist in 0.02f..rift.radius) {
                    val pull = LootBalanceConfig.VOID_RIFT_PULL_SPEED * dt * if (e.type == ArenaEnemyType.BOSS) 0.25f else 1f
                    val (pulledX, pulledY) = state.walk(e.x, e.y, e.x + (dx / dist) * pull, e.y + (dy / dist) * pull)
                    var updated = e.copy(x = pulledX, y = pulledY)
                    if (doDamage) {
                        val dmg = (player.spellPower * LootBalanceConfig.VOID_RIFT_SPELL_MULT * 0.4f).roundToInt().coerceAtLeast(1)
                        updated = updated.copy(hp = updated.hp - dmg, hitFlash = 0.1f)
                        texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.08f, "$dmg", isCrit = false, isLegendaryProc = true))
                    }
                    enemies[eIdx] = updated
                }
            }
            if (Random.nextFloat() < 0.45f) {
                val a = Random.nextFloat() * 2f * PI.toFloat()
                val rr = rift.radius * 0.85f
                particles.add(
                    ArenaParticle(
                        rift.x + cos(a) * rr,
                        rift.y + sin(a) * rr,
                        -cos(a) * 0.9f,
                        -sin(a) * 0.9f,
                        0.28f,
                        0.28f,
                        3.5f,
                        ParticleColor.VIOLET
                    )
                )
            }
        }

        // Spawn queued enemies around arena perimeter
        if (spawnQueue > 0 && spawnTimer <= 0f) {
            val spawnBoss = wave == state.maxWaves && spawnQueue == 1
            val type = when {
                spawnBoss -> ArenaEnemyType.BOSS
                wave == 1 -> if (Random.nextFloat() < 0.72f) ArenaEnemyType.IMP else ArenaEnemyType.BRUTE
                else -> when (Random.nextFloat()) {
                    in 0f..0.46f -> ArenaEnemyType.IMP
                    in 0.46f..0.76f -> ArenaEnemyType.BRUTE
                    else -> ArenaEnemyType.WARLOCK
                }
            }
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val sx = (cos(angle) * 0.86f).coerceIn(-ARENA_BOUND, ARENA_BOUND)
            val sy = (sin(angle) * 0.86f).coerceIn(-ARENA_BOUND, ARENA_BOUND)
            val waveMult = (1f + (wave - 1) * 0.28f) * state.dungeon.enemyHpMult
            val levelMult = LootBalanceConfig.enemyHpScale(state.lootItemLevel)
            val maxHp = type.baseHp * waveMult * levelMult
            enemies.add(
                ArenaEnemy(
                    id = nextId++,
                    type = type,
                    x = sx,
                    y = sy,
                    hp = maxHp,
                    maxHp = maxHp,
                    damage = type.baseDamage * (1f + (wave - 1) * 0.14f) * LootBalanceConfig.enemyDamageScale(state.lootItemLevel),
                    speed = type.speed
                )
            )
            spawnQueue--
            spawnTimer = if (type == ArenaEnemyType.BOSS) 1.0f else LootBalanceConfig.spawnDelay(state.lootItemLevel)
        }

        // Update enemies
        val wokenPacks = mutableSetOf<Int>()
        var attackGap = (state.attackGap - dt).coerceAtLeast(0f)
        var attackers = enemies.count { it.telegraphTimer > 0f && it.type != ArenaEnemyType.BOSS }
        val attackerLimit = maxAttackers(state.lootItemLevel)
        for (i in enemies.indices) {
            var e = enemies[i].copy(
                hitFlash = (enemies[i].hitFlash - dt).coerceAtLeast(0f),
                chillTimer = (enemies[i].chillTimer - dt).coerceAtLeast(0f),
                attackCd = (enemies[i].attackCd - dt).coerceAtLeast(0f),
                staggerGuard = (enemies[i].staggerGuard - dt).coerceAtLeast(0f),
                knockVx = enemies[i].knockVx * (1f - dt * 10f),
                knockVy = enemies[i].knockVy * (1f - dt * 10f)
            )
            if (!e.awake) {
                val near = hypot(player.x - e.x, player.y - e.y) < WAKE_DISTANCE && state.map?.roomAt(player.x, player.y) == e.room
                if (near || e.hp < e.maxHp) wokenPacks.add(e.pack)
                enemies[i] = e
                continue
            }
            if (e.staggerTimer > 0f) {
                val (ex, ey) = state.walk(e.x, e.y, e.x + e.knockVx * dt, e.y + e.knockVy * dt, e.type.radius * 0.7f)
                enemies[i] = e.copy(x = ex, y = ey, staggerTimer = (e.staggerTimer - dt).coerceAtLeast(0f))
                continue
            }
            val moveSlow = (if (e.chillTimer > 0f) LootBalanceConfig.FROST_CHILL_SLOW_MULT else 1f) *
                (if (e.type == ArenaEnemyType.IMP && HeatRules.stage(player.heat) >= HeatStage.ORANGE) HeatRules.IMP_RUSH else 1f)
            val dx = player.x - e.x
            val dy = player.y - e.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val nx = dx / dist
            val ny = dy / dist

            // Boss Phase 2 Enrage transition below 50% HP!
            if (e.type == ArenaEnemyType.BOSS && !e.enraged && e.hp > 0f && e.hp / e.maxHp <= 0.50f) {
                e = e.copy(enraged = true, speed = e.speed * 1.25f)
                activeBannerText = "FORGE WARDEN ENRAGED!"
                activeBannerTimer = 2.0f
                shake = maxOf(shake, 14f)
                soundEvent = ArenaSoundEvent(nextId++, RarityTier.UNIQUE, CombatSfx.BOSS_ENRAGE)
                repeat(16) {
                    val a = it * (2f * PI.toFloat() / 16f)
                    particles.add(ArenaParticle(e.x, e.y, cos(a) * 0.72f, sin(a) * 0.72f, 0.42f, 0.42f, 5f, ParticleColor.CRIMSON))
                }
            }

            if (e.telegraphTimer > 0f) {
                val nextTele = e.telegraphTimer - dt
                if (nextTele <= 0f && e.type != ArenaEnemyType.BOSS) {
                    // Imps and brutes: step out of the ring in time and the blow misses
                    if (dist <= e.telegraphRadius && player.invulnTimer <= 0f) {
                        val dmg = e.damage.roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.45f)
                        shake = maxOf(shake, 8f)
                        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                    }
                    e = e.copy(telegraphTimer = 0f, attackCd = 1.15f)
                } else if (nextTele <= 0f) {
                    shake = maxOf(shake, 16f)
                    hitStop = maxOf(hitStop, 0.045f)
                    soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.BOSS_SLAM)
                    arcs.add(ArenaSlashArc(nextId++, e.x, e.y, 0f, e.telegraphRadius, 0.28f, 0.28f, isNova = true, colorKey = ParticleColor.DANGER))
                    repeat(14) {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        val sp = 0.45f + Random.nextFloat() * 0.55f
                        particles.add(ArenaParticle(e.x, e.y, cos(a) * sp, sin(a) * sp, 0.45f, 0.45f, 5f, ParticleColor.DANGER))
                    }
                    // Phase 2 Enraged boss unleashes a 4-bolt radial ember ring on slam!
                    if (e.enraged) {
                        val base = atan2(player.y - e.y, player.x - e.x)
                        repeat(4) { bIdx ->
                            val ba = base + bIdx * (PI.toFloat() * 0.5f)
                            projectiles.add(
                                ArenaProjectile(
                                    id = nextId++,
                                    fromPlayer = false,
                                    x = e.x,
                                    y = e.y,
                                    vx = cos(ba) * 0.96f,
                                    vy = sin(ba) * 0.96f,
                                    damage = e.damage * 0.65f,
                                    life = 2.0f,
                                    radius = 0.046f
                                )
                            )
                        }
                    }
                    if (dist <= e.telegraphRadius && player.invulnTimer <= 0f) {
                        val dmg = e.damage.roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.28f, invulnTimer = 0.42f)
                        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                    }
                    e = e.copy(telegraphTimer = 0f, attackCd = if (e.enraged) 1.9f else 2.6f)
                } else {
                    e = e.copy(telegraphTimer = nextTele)
                }
            } else {
                var sepX = 0f
                var sepY = 0f
                for (j in enemies.indices) {
                    if (i == j || !enemies[j].awake) continue
                    val ox = e.x - enemies[j].x
                    val oy = e.y - enemies[j].y
                    val od = hypot(ox, oy)
                    val minSep = e.type.radius + enemies[j].type.radius
                    if (od in 0.001f..minSep) {
                        val push = (minSep - od) * 2.2f
                        sepX += (ox / od) * push
                        sepY += (oy / od) * push
                    }
                }

                val effSpeed = e.speed * moveSlow
                when (e.type) {
                    ArenaEnemyType.WARLOCK -> {
                        val desiredDist = 0.62f
                        val dirMult = if (dist > desiredDist + 0.08f) 1f else if (dist < desiredDist - 0.14f) -0.7f else 0f
                        state.walk(e.x, e.y, e.x + (nx * effSpeed * dirMult + sepX + e.knockVx) * dt, e.y + (ny * effSpeed * dirMult + sepY + e.knockVy) * dt, e.type.radius * 0.7f).let { (ex, ey) -> e = e.copy(x = ex, y = ey) }
                        if (e.attackCd <= 0f) {
                            projectiles.add(
                                ArenaProjectile(
                                    id = nextId++,
                                    fromPlayer = false,
                                    x = e.x,
                                    y = e.y,
                                    vx = nx * 0.92f,
                                    vy = ny * 0.92f,
                                    damage = e.damage,
                                    life = 2.2f,
                                    radius = 0.042f
                                )
                            )
                            e = e.copy(attackCd = 2.2f)
                        }
                    }

                    ArenaEnemyType.BOSS -> {
                        state.walk(e.x, e.y, e.x + (nx * effSpeed + sepX + e.knockVx * 0.25f) * dt, e.y + (ny * effSpeed + sepY + e.knockVy * 0.25f) * dt, e.type.radius * 0.7f).let { (ex, ey) -> e = e.copy(x = ex, y = ey) }
                        if (dist < 0.48f && e.attackCd <= 0f) {
                            e = e.copy(telegraphTimer = 1.05f, telegraphDuration = 1.05f, telegraphRadius = 0.42f)
                        }
                    }

                    else -> {
                        // Just struck, or no turn free: keep a small distance and wait
                        val waits = e.attackCd > 0.55f || attackers >= attackerLimit
                        val pace = if (!waits) effSpeed else if (dist < 0.24f) -0.35f * effSpeed else 0.45f * effSpeed
                        state.walk(e.x, e.y, e.x + (nx * pace + sepX + e.knockVx) * dt, e.y + (ny * pace + sepY + e.knockVy) * dt, e.type.radius * 0.7f).let { (ex, ey) -> e = e.copy(x = ex, y = ey) }
                        if (dist < e.type.radius + 0.09f && e.attackCd <= 0f && attackers < attackerLimit && attackGap <= 0f) {
                            attackers++
                            attackGap = 0.18f
                            val windUp = if (e.type == ArenaEnemyType.BRUTE) 0.60f else 0.35f
                            e = e.copy(telegraphTimer = windUp, telegraphDuration = windUp, telegraphRadius = e.type.radius + 0.12f)
                        }
                    }
                }
            }
            enemies[i] = e
        }

        if (wokenPacks.isNotEmpty()) {
            for (i in enemies.indices) {
                val e = enemies[i]
                // A short, uneven pause before a pack strikes, so the hero sees it first
                if (!e.awake && e.pack in wokenPacks) enemies[i] = e.copy(awake = true, attackCd = 0.4f + Random.nextFloat() * 0.8f)
            }
        }

        // Update projectiles & collisions (Spells use Spellpower!)
        val deadEnemyIds = mutableSetOf<Long>()
        val nextProjectiles = mutableListOf<ArenaProjectile>()
        for (p in projectiles) {
            val np = p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = p.life - dt)
            if (np.life <= 0f || (state.map?.blocksShot(np.x, np.y) ?: (np.x !in -1.08f..1.08f || np.y !in -1.08f..1.08f))) continue

            if (np.fromPlayer) {
                val hitIds = np.hitIds.toMutableSet()
                for (idx in enemies.indices) {
                    val e = enemies[idx]
                    if (e.id in hitIds || e.id in deadEnemyIds) continue
                    if (hypot(np.x - e.x, np.y - e.y) <= e.type.radius + np.radius) {
                        hitIds.add(e.id)
                        val isCrit = player.bladestormTimer > 0f || Random.nextFloat() < player.critChance
                        val dmg = DamageMath.hit(np.damage, more = e.shellMult(), critMult = if (isCrit) player.critMultiplier else 1f)
                        val chilled = if (hasFrostHeart) LootBalanceConfig.FROST_CHILL_DURATION else e.chillTimer
                        enemies[idx] = e.copy(
                            hp = e.hp - dmg,
                            hitFlash = 0.14f,
                            chillTimer = chilled,
                            knockVx = np.vx * 0.20f,
                            knockVy = np.vy * 0.20f
                        ).ignite(dmg, np.burnFraction, np.chill)
                        texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.08f, if (isCrit) "$dmg!" else "$dmg", isCrit))
                        val sparkColor = if (hasFrostHeart) ParticleColor.FROST else ParticleColor.CYAN
                        repeat(4) {
                            val a = Random.nextFloat() * 2f * PI.toFloat()
                            particles.add(ArenaParticle(e.x, e.y, cos(a) * 0.4f, sin(a) * 0.4f, 0.25f, 0.25f, 3.5f, sparkColor))
                        }
                        if (isCrit) {
                            hitStop = maxOf(hitStop, 0.024f)
                            if (hasBloodCrown && player.critHealCd <= 0f) {
                                val heal = (player.maxHp * LootBalanceConfig.BLOOD_CRIT_HEAL_PCT).roundToInt().coerceAtLeast(1)
                                player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp), crimsonPulseTimer = 0.24f, critHealCd = LootBalanceConfig.BLOOD_CRIT_HEAL_COOLDOWN)
                            }
                            if (hasStormkeeper && player.chainCd <= 0f) {
                                player = player.copy(chainCd = LootBalanceConfig.STORM_CHAIN_COOLDOWN)
                                nextId = triggerChainTempest(enemies, idx, player, lightnings, texts, particles, nextId)
                            }
                        }
                        if (hasVoidcaller && Random.nextFloat() < LegendaryId.VOIDCALLER.procChance && rifts.size < 2) {
                            rifts.add(ArenaVoidRift(nextId++, e.x, e.y, LootBalanceConfig.VOID_RIFT_RADIUS, 1.25f, 1.25f, 0.05f))
                            activeBannerText = "RIFT SINGULARITY!"
                            activeBannerTimer = 1.1f
                        }
                        if (hasMagmaReaver && player.bladestormTimer <= 0f && player.bladestormCd <= 0f && Random.nextFloat() < LegendaryId.MAGMA_REAVER.procChance * 0.7f) {
                            player = player.copy(bladestormTimer = LootBalanceConfig.BLADESTORM_DURATION_SEC, bladestormTickCd = 0f, bladestormCd = LootBalanceConfig.BLADESTORM_COOLDOWN)
                            activeBannerText = "BLADESTORM! (2s ALL CRIT)"
                            activeBannerTimer = 2.0f
                            soundEvent = ArenaSoundEvent(nextId++, RarityTier.MYTHIC)
                        }
                        if (enemies[idx].hp <= 0f) deadEnemyIds.add(e.id)
                    }
                }
                nextProjectiles.add(np.copy(hitIds = hitIds))
            } else {
                if (hypot(np.x - player.x, np.y - player.y) <= 0.085f + np.radius) {
                    if (player.invulnTimer <= 0f) {
                        val dmg = np.damage.roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.42f, heat = (player.heat - HeatRules.STOLEN_BY_SPELL).coerceAtLeast(0f))
                        shake = maxOf(shake, 6f)
                        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                    }
                    continue
                }
                nextProjectiles.add(np)
            }
        }

        // Handle defeated enemies + XP + loot drops
        val survivingEnemies = mutableListOf<ArenaEnemy>()
        for (e in enemies) {
            if (e.hp <= 0f || e.id in deadEnemyIds) {
                kills++
                comboCount = (comboCount + 1).coerceAtMost(25)
                comboTimer = 3.5f
                val comboMult = if (comboCount <= 1) 1f else (1f + (comboCount - 1) * 0.1f).coerceAtMost(2.5f)
                val basePts = if (e.type == ArenaEnemyType.BOSS) 1000 else 100 + wave * 25
                score += (basePts * comboMult).roundToInt()
                val inAct = state.actRun != null
                shards += ((if (e.type == ArenaEnemyType.BOSS) 35 else 4) * (if (inAct) ActOneRules.KILL_SHARD_MULT else state.dungeon.shardMult)).roundToInt()
                player = player.copy(xp = player.xp + e.type.xpReward * (if (inAct) ActOneRules.KILL_XP_MULT else 1f))
                if (hasBloodCrown) {
                    val heal = (player.maxHp * LootBalanceConfig.BLOOD_KILL_HEAL_PCT).roundToInt().coerceAtLeast(2)
                    player = player.copy(hp = (player.hp + heal).coerceAtMost(player.maxHp), crimsonPulseTimer = 0.30f)
                    texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.14f, "+$heal HP", isCrit = false, isHeal = true))
                }
                val pColor = if (e.type == ArenaEnemyType.BOSS) ParticleColor.GOLD else ParticleColor.EMBER
                repeat(if (e.type == ArenaEnemyType.BOSS) 24 else 9) {
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    val sp = 0.35f + Random.nextFloat() * 0.65f
                    particles.add(ArenaParticle(e.x, e.y, cos(a) * sp, sin(a) * sp, 0.42f, 0.42f, 4.5f, pColor))
                }

                val dropCount = when {
                    e.type == ArenaEnemyType.BOSS -> 2
                    e.type == ArenaEnemyType.BRUTE && Random.nextFloat() < 0.10f -> 1
                    Random.nextFloat() < 0.03f -> 1
                    else -> 0
                }
                repeat(dropCount) { idx ->
                    val effectiveMf = state.magicFindPercent + state.dungeon.magicFindBonus + (state.fortuneLevel * 10f)
                    val rolled = if (e.type == ArenaEnemyType.BOSS && idx == 0) {
                        // First boss drop favors this dungeon's signature Legendary table!
                        if (state.lootItemLevel > 10 && Random.nextFloat() < 0.08f) {
                            GrindSimulatorEngine.rollLegendary(
                                state.dungeon.favoredLegendaries.random(),
                                state.lootItemLevel
                            )
                        } else {
                            GrindSimulatorEngine.rollLoot(effectiveMf + 115f, 22, true, state.lootItemLevel)
                        }
                    } else {
                        GrindSimulatorEngine.rollLoot(
                            magicFindPercent = if (e.type == ArenaEnemyType.BOSS) effectiveMf + 115f else effectiveMf,
                            pityStacks = if (e.type == ArenaEnemyType.BOSS) 22 else (kills % 14),
                            smartLootEnabled = true,
                            playerLevel = state.lootItemLevel
                        )
                    }
                    val spread = if (dropCount > 1) (idx - 1) * 0.18f else 0f
                    val (dropX, dropY) = state.walk(e.x, e.y, e.x + spread, e.y + Random.nextFloat() * 0.08f)
                    loot.add(
                        ArenaGroundLoot(
                            id = nextId++,
                            x = dropX,
                            y = dropY,
                            item = rolled
                        )
                    )
                    if (rolled.rarity.ordinal >= RarityTier.RARE.ordinal) {
                        soundEvent = ArenaSoundEvent(nextId++, rolled.rarity)
                    }
                }
            } else {
                survivingEnemies.add(e)
            }
        }

        // Magnetic loot pickup -> adds to both run summary AND persistent Backpack
        val remainingLoot = mutableListOf<ArenaGroundLoot>()
        for (drop in loot) {
            val d = hypot(player.x - drop.x, player.y - drop.y)
            if (d < 0.14f) {
                collectedLoot.add(drop.item)
                if (backpack.size < LootBalanceConfig.INVENTORY_CAPACITY) {
                    backpack.add(0, drop.item)
                } else {
                    shards += (drop.item.rarity.ordinal + 1) * 6
                }
                score += drop.item.itemPower * 2
                latestPickup = drop.item
                pickupBanner = 2.8f
                soundEvent = ArenaSoundEvent(nextId++, drop.item.rarity)
                // Pickup burst ring particles
                val pCol = when (drop.item.rarity) {
                    RarityTier.MYTHIC -> ParticleColor.GOLD
                    RarityTier.UNIQUE -> ParticleColor.VIOLET
                    RarityTier.RARE -> ParticleColor.CYAN
                    else -> ParticleColor.EMBER
                }
                repeat(8) {
                    val a = it * (2f * PI.toFloat() / 8f)
                    particles.add(ArenaParticle(drop.x, drop.y, cos(a) * 0.45f, sin(a) * 0.45f, 0.30f, 0.30f, 3.8f, pCol))
                }
                texts.add(
                    ArenaFloatingText(
                        id = nextId++,
                        x = drop.x,
                        y = drop.y - 0.1f,
                        text = "+ ${drop.item.name.take(22)}",
                        isCrit = false,
                        isLoot = true,
                        lootRarity = drop.item.rarity,
                        life = 1.35f,
                        maxLife = 1.35f
                    )
                )
            } else if (d < 0.35f && drop.age > 0.35f) {
                val pull = 1.25f * dt / d.coerceAtLeast(0.01f)
                remainingLoot.add(drop.copy(x = drop.x + (player.x - drop.x) * pull, y = drop.y + (player.y - drop.y) * pull))
            } else {
                remainingLoot.add(drop)
            }
        }

        var chests = state.chests
        var clearedRooms = state.clearedRooms
        // Rooms that are now empty, and chests the hero walks up to
        state.map?.let { map ->
            for (room in map.fightRooms) {
                if (room in clearedRooms || survivingEnemies.any { it.room == room }) continue
                clearedRooms = clearedRooms + room
                wave = clearedRooms.size.coerceAtMost(state.maxWaves - 1) + 1
                player = player.copy(hp = (player.hp + player.maxHp * 0.15f).coerceAtMost(player.maxHp))
            }
            chests = chests.map { chest ->
                if (chest.opened || hypot(player.x - chest.x, player.y - chest.y) > 0.17f) return@map chest
                val item = GrindSimulatorEngine.rollLoot(state.magicFindPercent + 60f, 12, true, state.lootItemLevel)
                val found = 6 + state.lootItemLevel * 2
                shards += found
                remainingLoot.add(ArenaGroundLoot(nextId++, chest.x, chest.y + 0.2f, item))
                texts.add(ArenaFloatingText(nextId++, chest.x, chest.y - 0.1f, "+$found shards", isCrit = false, isHeal = true, life = 1.2f, maxLife = 1.2f))
                soundEvent = ArenaSoundEvent(nextId++, RarityTier.UNIQUE)
                chest.copy(opened = true)
            }
        }
        val fightOver = state.map?.let { it.finalRoom in clearedRooms } ?: (spawnQueue == 0 && survivingEnemies.isEmpty())

        // Check death / level up / wave progression
        var phase = state.phase
        var lootItemLevel = state.lootItemLevel
        var act = state.act
        var actRun = state.actRun
        var actReward = state.actReward
        var boonChoices = state.boonChoices
        if (player.hp <= 0f) {
            phase = ArenaPhase.DEFEAT
        } else if (player.xp >= player.xpToNext) {
            val newLevel = player.level + 1
            val computed = LootBalanceConfig.computeHeroStats(
                heroLevel = newLevel,
                equipped = state.equipped,
                bonusStr = player.bonusStr,
                bonusInt = player.bonusInt,
                bonusDex = player.bonusDex,
                bonusVit = player.bonusVit,
                bonusHaste = player.bonusHaste,
                bonusCritChance = player.bonusCritChance,
                bonusAtkMult = 1f + state.mightLevel * 0.04f,
                boonCooldownScale = player.cooldownScale
            )
            player = player.copy(
                xp = player.xp - player.xpToNext,
                level = newLevel,
                xpToNext = player.xpToNext * 1.32f,
                weaponMinDamage = computed.weaponMinDamage,
                weaponMaxDamage = computed.weaponMaxDamage,
                attackPower = computed.attackPower,
                spellPower = computed.spellPower * (1f + state.arcanaLevel * 0.05f),
                critChance = computed.critChance,
                critMultiplier = computed.critMultiplier,
                attackSpeedMult = computed.attackSpeedMultiplier,
                attributes = computed.attributes,
                maxHp = computed.maxHp,
                hp = (player.hp + computed.maxHp * 0.3f).coerceAtMost(computed.maxHp)
            )
            boonChoices = ArenaBoon.entries.shuffled().take(3)
            lootItemLevel = state.actRun?.zone?.enemyLevel(newLevel) ?: newLevel
            phase = ArenaPhase.LEVEL_UP
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.UNIQUE, CombatSfx.LEVEL_UP)
        } else if (fightOver) {
            if (state.map != null || wave >= state.maxWaves) {
                remainingLoot.forEach {
                    collectedLoot.add(it.item)
                    if (backpack.size < LootBalanceConfig.INVENTORY_CAPACITY) backpack.add(0, it.item)
                    else shards += (it.item.rarity.ordinal + 1) * 6
                }
                remainingLoot.clear()
                phase = ArenaPhase.VICTORY
                actRun = actRun?.let { it.copy(waveIndex = it.zone.waves.size, killed = emptyMap()) }
                actRun?.let { run ->
                    val result = ActOneRules.recordZoneClear(act, run)
                    act = result.progress
                    actReward = result.reward
                    result.reward?.let { reward ->
                        shards += reward.shards
                        reward.item?.roll(player.level)?.let { item ->
                            collectedLoot.add(item)
                            if (backpack.size < LootBalanceConfig.INVENTORY_CAPACITY) backpack.add(0, item)
                            else shards += (item.rarity.ordinal + 1) * 6
                        }
                    }
                }
                soundEvent = ArenaSoundEvent(nextId++, RarityTier.MYTHIC, CombatSfx.VICTORY)
            } else {
                wave++
                spawnQueue = (if (wave == state.maxWaves) 6 else 8) + LootBalanceConfig.extraEnemiesPerWave(state.lootItemLevel)
                spawnTimer = 0.8f
                waveBanner = 2.0f
                player = player.copy(hp = (player.hp + player.maxHp * 0.25f).coerceAtMost(player.maxHp))
            }
        }

        if (player.hurtFlash > state.player.hurtFlash && player.folds > 0) player = player.copy(folds = 0, foldsLost = player.foldsLost + 1)

        return state.copy(
            phase = phase,
            player = player,
            enemies = survivingEnemies,
            projectiles = nextProjectiles,
            slashArcs = arcs,
            lightningArcs = lightnings,
            voidRifts = rifts,
            groundLoot = remainingLoot,
            floatingTexts = texts,
            particles = particles,
            boonChoices = boonChoices,
            lootItemLevel = lootItemLevel,
            act = act,
            actRun = actRun,
            chests = chests,
            clearedRooms = clearedRooms,
            attackGap = attackGap,
            actReward = actReward,
            collectedLoot = collectedLoot,
            backpack = backpack,
            shards = shards,
            wave = wave,
            waveBannerTimer = waveBanner,
            spawnQueue = spawnQueue,
            spawnTimer = spawnTimer,
            kills = kills,
            score = score,
            bestScore = maxOf(state.bestScore, score),
            comboCount = comboCount,
            comboTimer = comboTimer,
            elapsedSeconds = state.elapsedSeconds + dt,
            hitStopRemaining = hitStop,
            shakeMagnitude = shake,
            soundEvent = soundEvent ?: state.soundEvent,
            nextId = nextId,
            latestPickup = latestPickup,
            pickupBannerTimer = pickupBanner,
            activeBannerText = activeBannerText,
            activeBannerTimer = activeBannerTimer
        )
    }

    fun triggerCleave(state: ArenaState, isEcho: Boolean = false): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        if (!isEcho && (state.player.cleaveCd > 0f || SkillGemId.CLEAVE !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.CLEAVE)
        val heat = HeatRules.stage(state.player.heat)
        val power = mods.more * heat.swingPower * if (isEcho) GemRules.ECHO_POWER else 1f
        val reach = state.player.cleaveRange * mods.areaMult * heat.swingReach
        var nextId = state.nextId
        var p = state.player

        val hasBloodCrown = LegendaryId.BLOODFORGED_CROWN in p.activeLegendaries
        val hasStormkeeper = LegendaryId.STORMKEEPER in p.activeLegendaries
        val hasVoidcaller = LegendaryId.VOIDCALLER in p.activeLegendaries
        val hasMagmaReaver = LegendaryId.MAGMA_REAVER in p.activeLegendaries
        val lowHpMult = if (hasBloodCrown && p.hp / p.maxHp <= LootBalanceConfig.BLOOD_LOW_HP_THRESHOLD) {
            LootBalanceConfig.BLOOD_LOW_HP_ATK_MULT
        } else 1f

        val target = aimTarget(state)
        val aimX: Float
        val aimY: Float
        if (target != null && hypot(target.x - p.x, target.y - p.y) < reach * 1.45f) {
            val d = hypot(target.x - p.x, target.y - p.y).coerceAtLeast(0.001f)
            aimX = (target.x - p.x) / d
            aimY = (target.y - p.y) / d
        } else {
            aimX = p.facingX
            aimY = p.facingY
        }
        val aimAngle = atan2(aimY, aimX)

        val enemies = state.enemies.toMutableList()
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        val lightnings = state.lightningArcs.toMutableList()
        val rifts = state.voidRifts.toMutableList()
        var hitCount = 0
        var anyCrit = false
        var bannerText = state.activeBannerText
        var bannerTimer = state.activeBannerTimer
        var triggeredBladestorm = false

        for (i in enemies.indices) {
            val e = enemies[i]
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy)
            if (dist <= reach + e.type.radius) {
                val eAngle = atan2(dy, dx)
                val diff = abs(wrapAngle(eAngle - aimAngle))
                if (diff <= 1.25f || dist < 0.16f) {
                    hitCount++
                    val isCrit = p.bladestormTimer > 0f || Random.nextFloat() < p.critChance
                    if (isCrit) anyCrit = true
                    val raw = rollAttackDamage(p, lowHpMult)
                    val dmg = DamageMath.hit(raw, more = power * e.shellMult(), critMult = if (isCrit) p.critMultiplier else 1f)
                    val kx = if (dist > 0.01f) dx / dist else aimX
                    val ky = if (dist > 0.01f) dy / dist else aimY
                    enemies[i] = e.copy(
                        hp = e.hp - dmg,
                        hitFlash = 0.16f,
                        knockVx = kx * 0.65f,
                        knockVy = ky * 0.65f
                    ).struck().ignite(dmg, mods.burnFraction + heat.burn, mods.chill)
                    texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (isCrit) "CRIT $dmg!" else "$dmg", isCrit))
                    repeat(5) {
                        val a = eAngle + (Random.nextFloat() - 0.5f) * 1.1f
                        particles.add(ArenaParticle(e.x, e.y, cos(a) * 0.55f, sin(a) * 0.55f, 0.28f, 0.28f, 4f, if (isCrit) ParticleColor.GOLD else ParticleColor.EMBER))
                    }

                    if (isCrit && hasBloodCrown && p.critHealCd <= 0f) {
                        val heal = (p.maxHp * LootBalanceConfig.BLOOD_CRIT_HEAL_PCT).roundToInt().coerceAtLeast(1)
                        p = p.copy(hp = (p.hp + heal).coerceAtMost(p.maxHp), crimsonPulseTimer = 0.24f, critHealCd = LootBalanceConfig.BLOOD_CRIT_HEAL_COOLDOWN)
                    }
                    if (isCrit && hasStormkeeper && p.chainCd <= 0f) {
                        p = p.copy(chainCd = LootBalanceConfig.STORM_CHAIN_COOLDOWN)
                        nextId = triggerChainTempest(enemies, i, p, lightnings, texts, particles, nextId)
                    }
                    if (hasVoidcaller && Random.nextFloat() < LegendaryId.VOIDCALLER.procChance && rifts.size < 2) {
                        rifts.add(ArenaVoidRift(nextId++, e.x, e.y, LootBalanceConfig.VOID_RIFT_RADIUS, 1.25f, 1.25f, 0.05f))
                        bannerText = "RIFT SINGULARITY!"
                        bannerTimer = 1.2f
                    }
                    if (hasMagmaReaver && p.bladestormTimer <= 0f && p.bladestormCd <= 0f && Random.nextFloat() < LegendaryId.MAGMA_REAVER.procChance) {
                        triggeredBladestorm = true
                        p = p.copy(bladestormTimer = LootBalanceConfig.BLADESTORM_DURATION_SEC, bladestormTickCd = 0f, bladestormCd = LootBalanceConfig.BLADESTORM_COOLDOWN)
                        bannerText = "BLADESTORM! (2s ALL CRIT)"
                        bannerTimer = 2.0f
                    }
                }
            }
        }

        val arcs = state.slashArcs + ArenaSlashArc(
            id = nextId++,
            x = p.x,
            y = p.y,
            angleRad = aimAngle,
            range = reach,
            life = 0.22f,
            maxLife = 0.22f,
            colorKey = when {
                hasMagmaReaver -> ParticleColor.EMBER
                hasVoidcaller -> ParticleColor.VIOLET
                else -> ParticleColor.EMBER
            }
        )

        // Haste directly accelerates attack speed!
        val effectiveCd = (p.cleaveMaxCd * mods.cooldownMult / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.14f)

        val cast = state.copy(
            player = HeatRules.heated(if (isEcho) p else HeatRules.folded(p, hitCount), if (isEcho) 0f else HeatRules.gain(hitCount)).copy(facingX = aimX, facingY = aimY, cleaveCd = if (isEcho) p.cleaveCd else effectiveCd),
            enemies = enemies,
            slashArcs = arcs,
            lightningArcs = lightnings,
            voidRifts = rifts,
            floatingTexts = texts,
            particles = particles,
            hitStopRemaining = if (triggeredBladestorm || anyCrit) 0.046f else if (hitCount > 0) 0.020f else 0f,
            shakeMagnitude = if (triggeredBladestorm) 14f else if (anyCrit) maxOf(state.shakeMagnitude, 10f) else if (hitCount > 0) maxOf(state.shakeMagnitude, 5f) else state.shakeMagnitude,
            soundEvent = if (triggeredBladestorm) ArenaSoundEvent(nextId++, RarityTier.MYTHIC, CombatSfx.BLADESTORM)
            else if (anyCrit) ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.CRIT)
            else ArenaSoundEvent(nextId++, RarityTier.COMMON, CombatSfx.CLEAVE),
            activeBannerText = bannerText,
            activeBannerTimer = bannerTimer,
            nextId = nextId
        )
        return withEcho(cast, SkillGemId.CLEAVE, mods, isEcho)
    }

    private fun ArenaEnemy.shellMult(): Float = if (shell) HeatRules.SHELL_TAKES else 1f

    /** A swing knocks light enemies out of their blow. Slag and the Warden do not care. */
    private fun ArenaEnemy.struck(): ArenaEnemy =
        if (shell || type == ArenaEnemyType.BOSS || staggerGuard > 0f) this
        else staggered(HeatRules.HIT_STAGGER).copy(staggerGuard = HeatRules.STAGGER_GUARD)

    private fun ArenaEnemy.staggered(seconds: Float): ArenaEnemy = copy(
        staggerTimer = maxOf(staggerTimer, seconds),
        telegraphTimer = 0f,
        attackCd = maxOf(attackCd, if (telegraphTimer > 0f) 0.7f else 0f)
    )

    /** Quench: all heat leaves the weapon in one burst around the hero. */
    fun triggerQuench(state: ArenaState): ArenaState {
        if (state.phase != ArenaPhase.PLAYING || !HeatRules.canQuench(state.player)) return state
        val p = state.player
        val stage = HeatRules.stage(p.heat)
        val push = if (stage == HeatStage.RED) 2.4f else 1.1f
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        val enemies = state.enemies.map { e ->
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            if (!e.awake || dist > stage.quenchRadius + e.type.radius) return@map e
            val cracks = e.shell && stage >= HeatStage.ORANGE
            val shell = if (cracks) 1f else e.shellMult()
            val dmg = DamageMath.hit(rollAttackDamage(p, 1f), more = HeatRules.quenchPower(p) * shell)
            texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, "$dmg!", true))
            if (cracks) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.2f, "CRACKED", true, life = 1.1f, maxLife = 1.1f))
            val hit = e.copy(hp = e.hp - dmg, hitFlash = 0.2f, knockVx = dx / dist * push, knockVy = dy / dist * push, shell = e.shell && !cracks)
            when {
                // The Warden only gives way to white heat, and not again until he has struck once
                e.type == ArenaEnemyType.BOSS ->
                    if (stage == HeatStage.WHITE && e.staggerGuard <= 0f) hit.staggered(stage.stagger).copy(staggerGuard = 6f) else hit
                cracks -> hit.staggered(HeatRules.CRACK_STAGGER)
                e.shell -> hit
                else -> hit.staggered(stage.stagger)
            }
        }
        repeat(10 + stage.ordinal * 8) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = stage.quenchRadius * (1f + Random.nextFloat())
            particles.add(ArenaParticle(p.x, p.y, cos(a) * sp, sin(a) * sp, 0.5f, 0.5f, 5f, if (it % 3 == 0) ParticleColor.GOLD else ParticleColor.EMBER))
        }
        return state.copy(
            player = p.copy(
                // Red is the way out: it pushes everyone back and the dash is ready again
                dashCd = if (stage == HeatStage.RED) 0f else p.dashCd,
                heat = 0f, heatIdle = 0f, whiteTimer = 0f, folds = 0, lastFolds = p.folds, quenchCd = HeatRules.QUENCH_COOLDOWN, quenches = p.quenches + 1, lastQuench = stage),
            enemies = enemies,
            floatingTexts = texts,
            particles = particles,
            slashArcs = state.slashArcs + ArenaSlashArc(nextId++, p.x, p.y, 0f, stage.quenchRadius, 0.35f, 0.35f, isNova = true, colorKey = ParticleColor.GOLD),
            hitStopRemaining = 0.03f * stage.ordinal,
            shakeMagnitude = maxOf(state.shakeMagnitude, 5f * stage.ordinal),
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.FROST_NOVA),
            nextId = nextId
        )
    }

    fun triggerBolt(state: ArenaState, isEcho: Boolean = false): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        if (!isEcho && (state.player.boltCd > 0f || SkillGemId.BOLT !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.BOLT)
        val power = mods.more * if (isEcho) GemRules.ECHO_POWER else 1f
        var nextId = state.nextId
        var p = state.player
        val target = aimTarget(state)
        val baseAngle = if (target != null) atan2(target.y - p.y, target.x - p.x) else atan2(p.facingY, p.facingX)
        val count = p.boltCount + mods.extraProjectiles
        val spreadStep = 0.22f
        val newBolts = (0 until count).map { idx ->
            val offset = (idx - (count - 1) / 2f) * spreadStep
            val ang = baseAngle + offset
            ArenaProjectile(
                id = nextId++,
                fromPlayer = true,
                x = p.x + cos(ang) * 0.08f,
                y = p.y + sin(ang) * 0.08f,
                vx = cos(ang) * 1.72f,
                vy = sin(ang) * 1.72f,
                burnFraction = mods.burnFraction,
                chill = mods.chill,
                damage = p.spellPower * 1.20f * power, // Spells scale cleanly with Spellpower (Intelligence)
                life = 1.25f,
                radius = 0.055f
            )
        }

        val enemies = state.enemies.toMutableList()
        val arcs = state.slashArcs.toMutableList()
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        var bannerText = state.activeBannerText
        var bannerTimer = state.activeBannerTimer

        val castCount = if (isEcho) p.boltCastCounter else p.boltCastCounter + 1
        val hasFrostHeart = LegendaryId.FROSTBOUND_HEART in p.activeLegendaries
        if (!isEcho && hasFrostHeart && castCount % 3 == 0) {
            arcs.add(ArenaSlashArc(nextId++, p.x, p.y, 0f, LootBalanceConfig.FROST_NOVA_RADIUS, 0.34f, 0.34f, isNova = true, colorKey = ParticleColor.FROST))
            repeat(16) {
                val a = it * (2f * PI.toFloat() / 16f)
                particles.add(ArenaParticle(p.x, p.y, cos(a) * 0.72f, sin(a) * 0.72f, 0.35f, 0.35f, 4.5f, ParticleColor.FROST))
            }
            for (i in enemies.indices) {
                val e = enemies[i]
                if (hypot(e.x - p.x, e.y - p.y) <= LootBalanceConfig.FROST_NOVA_RADIUS + e.type.radius) {
                    val dmg = (p.spellPower * LootBalanceConfig.FROST_NOVA_SPELL_MULT).roundToInt().coerceAtLeast(1)
                    enemies[i] = e.copy(hp = e.hp - dmg, hitFlash = 0.16f, chillTimer = LootBalanceConfig.FROST_CHILL_DURATION)
                    texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.11f, "FROST $dmg", isCrit = false, isLegendaryProc = true))
                }
            }
            bannerText = "GLACIAL NOVA!"
            bannerTimer = 1.4f
        }

        val effectiveCd = (p.boltMaxCd * mods.cooldownMult / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.35f)
        p = p.copy(
            facingX = cos(baseAngle),
            facingY = sin(baseAngle),
            boltCd = if (isEcho) p.boltCd else effectiveCd,
            boltCastCounter = castCount
        )

        val cast = state.copy(
            player = p,
            enemies = enemies,
            projectiles = state.projectiles + newBolts,
            slashArcs = arcs,
            floatingTexts = texts,
            particles = particles,
            activeBannerText = bannerText,
            activeBannerTimer = bannerTimer,
            soundEvent = ArenaSoundEvent(
                nextId++,
                RarityTier.MAGIC,
                if (!isEcho && hasFrostHeart && castCount % 3 == 0) CombatSfx.FROST_NOVA else CombatSfx.BOLT
            ),
            nextId = nextId
        )
        return withEcho(cast, SkillGemId.BOLT, mods, isEcho)
    }

    fun triggerDash(state: ArenaState, moveX: Float, moveY: Float): ArenaState {
        if (state.phase != ArenaPhase.PLAYING || state.player.dashCd > 0f) return state
        var nextId = state.nextId
        val p = state.player
        val mag = hypot(moveX, moveY)
        val dx = if (mag > 0.1f) moveX / mag else p.facingX
        val dy = if (mag > 0.1f) moveY / mag else p.facingY

        val particles = state.particles.toMutableList()
        repeat(10) {
            val a = atan2(-dy, -dx) + (Random.nextFloat() - 0.5f) * 1.2f
            particles.add(ArenaParticle(p.x, p.y, cos(a) * 0.5f, sin(a) * 0.5f, 0.3f, 0.3f, 4.5f, ParticleColor.CYAN))
        }

        var enemies = state.enemies
        var arcs = state.slashArcs
        var texts = state.floatingTexts
        if (p.dashNova) {
            arcs = arcs + ArenaSlashArc(nextId++, p.x, p.y, 0f, 0.42f, 0.3f, 0.3f, isNova = true, colorKey = ParticleColor.EMBER)
            val newTexts = texts.toMutableList()
            enemies = enemies.map { e ->
                if (hypot(e.x - p.x, e.y - p.y) <= 0.42f + e.type.radius) {
                    val dmg = (p.spellPower * 1.15f).roundToInt().coerceAtLeast(1)
                    newTexts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, "$dmg!", true))
                    e.copy(hp = e.hp - dmg, hitFlash = 0.18f)
                } else e
            }
            texts = newTexts
        }

        return state.copy(
            player = p.copy(
                dashTimer = 0.18f,
                invulnTimer = 0.34f,
                dashDirX = dx,
                dashDirY = dy,
                dashCd = (p.dashMaxCd / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.75f)
            ),
            enemies = enemies,
            slashArcs = arcs,
            floatingTexts = texts,
            particles = particles,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.COMMON, CombatSfx.DASH),
            nextId = nextId
        )
    }

    fun chooseBoon(state: ArenaState, boon: ArenaBoon): ArenaState {
        val p = state.player
        val next = when (boon) {
            ArenaBoon.WIDE_CLEAVE -> p.copy(cleaveRange = p.cleaveRange * 1.3f, bonusStr = p.bonusStr + 6)
            ArenaBoon.TWIN_BOLT -> p.copy(boltCount = (p.boltCount + 1).coerceAtMost(5), bonusInt = p.bonusInt + 8)
            ArenaBoon.DASH_NOVA -> p.copy(dashNova = true, bonusHaste = p.bonusHaste + 6)
            ArenaBoon.CRIT_EDGE -> p.copy(bonusDex = p.bonusDex + 10, bonusCritChance = p.bonusCritChance + 0.10f)
            ArenaBoon.VITAL_CORE -> p.copy(bonusVit = p.bonusVit + 10, hp = p.hp + p.maxHp * 0.45f)
            ArenaBoon.HASTE_FORGE -> p.copy(bonusHaste = p.bonusHaste + 12, moveSpeed = (p.moveSpeed * 1.12f).coerceAtMost(1.18f))
        }
        return recalculateStats(
            state.copy(phase = ArenaPhase.PLAYING, player = next, boonChoices = emptyList()),
            preserveHpRatio = false
        )
    }

    // --- Inventory, Equipment & Stat Recalculation ---

    fun recalculateStats(state: ArenaState, preserveHpRatio: Boolean = true): ArenaState {
        val p = state.player
        val hpRatio = if (p.maxHp > 0f) (p.hp / p.maxHp).coerceIn(0.1f, 1f) else 1f
        val computed = LootBalanceConfig.computeHeroStats(
            heroLevel = p.level,
            equipped = state.equipped,
            bonusStr = p.bonusStr,
            bonusInt = p.bonusInt,
            bonusDex = p.bonusDex,
            bonusVit = p.bonusVit,
            bonusHaste = p.bonusHaste,
            bonusCritChance = p.bonusCritChance,
            bonusAtkMult = 1f + state.mightLevel * 0.04f,
            boonCooldownScale = p.cooldownScale
        )
        val newHp = if (preserveHpRatio) (computed.maxHp * hpRatio).coerceIn(1f, computed.maxHp) else p.hp.coerceAtMost(computed.maxHp)
        return state.copy(
            player = p.copy(
                weaponMinDamage = computed.weaponMinDamage,
                weaponMaxDamage = computed.weaponMaxDamage,
                attackPower = computed.attackPower,
                spellPower = computed.spellPower * (1f + state.arcanaLevel * 0.05f),
                critChance = computed.critChance,
                critMultiplier = computed.critMultiplier,
                attackSpeedMult = computed.attackSpeedMultiplier,
                attributes = computed.attributes,
                maxHp = computed.maxHp,
                hp = newHp,
                activeLegendaries = computed.activeLegendaries
            )
        )
    }

    fun equipItem(state: ArenaState, itemId: String): ArenaState {
        val idx = state.backpack.indexOfFirst { it.id == itemId }
        if (idx < 0) return state
        val item = state.backpack[idx]
        val nextBag = state.backpack.toMutableList()
        nextBag.removeAt(idx)
        val prevEquipped = state.equipped[item.slotType]
        if (prevEquipped != null) {
            nextBag.add(idx.coerceAtMost(nextBag.size), prevEquipped)
        }
        val nextEquipped = state.equipped.toMutableMap()
        nextEquipped[item.slotType] = item
        return recalculateStats(
            state.copy(
                backpack = nextBag,
                equipped = nextEquipped,
                soundEvent = ArenaSoundEvent(state.nextId + 1, item.rarity),
                nextId = state.nextId + 2
            ),
            preserveHpRatio = true
        )
    }

    fun unequipSlot(state: ArenaState, slot: EquipmentSlot): ArenaState {
        val item = state.equipped[slot] ?: return state
        if (state.backpack.size >= LootBalanceConfig.INVENTORY_CAPACITY) return state
        val nextEquipped = state.equipped.toMutableMap()
        nextEquipped.remove(slot)
        val nextBag = listOf(item) + state.backpack
        return recalculateStats(state.copy(equipped = nextEquipped, backpack = nextBag), preserveHpRatio = true)
    }

    fun salvageItem(state: ArenaState, itemId: String): ArenaState {
        val item = state.backpack.firstOrNull { it.id == itemId } ?: return state
        val value = (item.rarity.ordinal + 1) * 8 + (item.itemLevel / 5)
        return state.copy(
            backpack = state.backpack.filterNot { it.id == itemId },
            shards = state.shards + value
        )
    }

    // --- Admin & Testing Tools ---

    fun grantItem(state: ArenaState, item: LootItem, autoEquip: Boolean = false): ArenaState {
        val nextBag = (listOf(item) + state.backpack).take(LootBalanceConfig.INVENTORY_CAPACITY)
        val base = state.copy(
            backpack = nextBag,
            collectedLoot = listOf(item) + state.collectedLoot,
            latestPickup = item,
            pickupBannerTimer = 2.6f,
            soundEvent = ArenaSoundEvent(state.nextId + 1, item.rarity),
            nextId = state.nextId + 2
        )
        return if (autoEquip) equipItem(base, item.id) else base
    }

    fun equipBestGear(state: ArenaState): ArenaState {
        var cur = state
        EquipmentSlot.entries.forEach { slot ->
            val bestInBag = cur.backpack.filter { it.slotType == slot }.maxByOrNull { it.itemPower }
            val eq = cur.equipped[slot]
            if (bestInBag != null && (eq == null || bestInBag.itemPower > eq.itemPower)) {
                cur = equipItem(cur, bestInBag.id)
            }
        }
        return cur
    }

    fun clearBackpack(state: ArenaState): ArenaState = state.copy(backpack = emptyList())

    fun triggerBladestormNow(state: ArenaState): ArenaState {
        val p = state.player
        return state.copy(
            phase = ArenaPhase.PLAYING,
            player = p.copy(
                bladestormTimer = LootBalanceConfig.BLADESTORM_DURATION_SEC,
                bladestormTickCd = 0f
            ),
            activeBannerText = "BLADESTORM! (2s ALL CRIT)",
            activeBannerTimer = 2.0f,
            soundEvent = ArenaSoundEvent(state.nextId + 1, RarityTier.MYTHIC),
            nextId = state.nextId + 2
        )
    }

    fun spawnLootShower(state: ArenaState, count: Int = 5): ArenaState {
        var nextId = state.nextId
        val loot = state.groundLoot.toMutableList()
        repeat(count) { i ->
            val ang = i * (2f * PI.toFloat() / count.coerceAtLeast(1))
            val radius = 0.28f + Random.nextFloat() * 0.14f
            val item = if (i == 0) {
                GrindSimulatorEngine.rollLegendary(LegendaryId.entries.random(), state.lootItemLevel)
            } else {
                GrindSimulatorEngine.rollLoot(state.magicFindPercent + 80f, 18, true, state.lootItemLevel)
            }
            loot.add(
                ArenaGroundLoot(
                    id = nextId++,
                    x = (state.player.x + cos(ang) * radius).coerceIn(-0.82f, 0.82f),
                    y = (state.player.y + sin(ang) * radius).coerceIn(-0.82f, 0.82f),
                    item = item
                )
            )
        }
        return state.copy(
            groundLoot = loot,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.MYTHIC),
            nextId = nextId
        )
    }

    fun spawnBossNow(state: ArenaState): ArenaState {
        val levelMult = LootBalanceConfig.enemyHpScale(state.lootItemLevel)
        val hp = ArenaEnemyType.BOSS.baseHp * levelMult
        val boss = ArenaEnemy(
            id = state.nextId,
            type = ArenaEnemyType.BOSS,
            x = 0f,
            y = -0.58f,
            hp = hp,
            maxHp = hp,
            damage = ArenaEnemyType.BOSS.baseDamage * LootBalanceConfig.enemyDamageScale(state.lootItemLevel),
            speed = ArenaEnemyType.BOSS.speed
        )
        return state.copy(
            phase = ArenaPhase.PLAYING,
            enemies = state.enemies + boss,
            activeBannerText = "FORGE WARDEN SPAWNED",
            activeBannerTimer = 1.8f,
            nextId = state.nextId + 1
        )
    }

    fun setLootLevel(state: ArenaState, level: Int): ArenaState =
        state.copy(lootItemLevel = level.coerceIn(1, 100))

    fun setMagicFind(state: ArenaState, magicFind: Float): ArenaState =
        state.copy(magicFindPercent = magicFind.coerceIn(0f, 300f))

    // --- M8: Forge Crafting & Dungeon Selection ---

    fun reforgeItem(state: ArenaState, itemId: String): ArenaState {
        if (state.shards < ForgeCrafting.COST_REFORGE_STATS) return state
        val idx = state.backpack.indexOfFirst { it.id == itemId }
        if (idx < 0) return state
        val reforged = ForgeCrafting.reforge(state.backpack[idx])
        val nextBag = state.backpack.toMutableList().also { it[idx] = reforged }
        return state.copy(
            backpack = nextBag,
            shards = state.shards - ForgeCrafting.COST_REFORGE_STATS,
            soundEvent = ArenaSoundEvent(state.nextId + 1, reforged.rarity),
            nextId = state.nextId + 2
        )
    }

    fun temperItem(state: ArenaState, itemId: String): ArenaState {
        if (state.shards < ForgeCrafting.COST_TEMPER_LEVEL) return state
        val idx = state.backpack.indexOfFirst { it.id == itemId }
        if (idx < 0) return state
        val item = state.backpack[idx]
        if (item.itemLevel >= 100) return state
        val tempered = ForgeCrafting.temper(item)
        val nextBag = state.backpack.toMutableList().also { it[idx] = tempered }
        return state.copy(
            backpack = nextBag,
            shards = state.shards - ForgeCrafting.COST_TEMPER_LEVEL,
            soundEvent = ArenaSoundEvent(state.nextId + 1, RarityTier.RARE),
            nextId = state.nextId + 2
        )
    }

    fun upgradeItemRarity(state: ArenaState, itemId: String): ArenaState {
        if (state.shards < ForgeCrafting.COST_UPGRADE_RARITY) return state
        val idx = state.backpack.indexOfFirst { it.id == itemId }
        if (idx < 0) return state
        val upgraded = ForgeCrafting.upgradeRarity(state.backpack[idx]) ?: return state
        // Same rule as for drops: nothing above Magic before level 11
        if (upgraded.itemLevel <= 10 && upgraded.rarity > RarityTier.MAGIC) return state
        val nextBag = state.backpack.toMutableList().also { it[idx] = upgraded }
        return state.copy(
            backpack = nextBag,
            shards = state.shards - ForgeCrafting.COST_UPGRADE_RARITY,
            soundEvent = ArenaSoundEvent(state.nextId + 1, upgraded.rarity),
            nextId = state.nextId + 2
        )
    }

    fun craftItemForSlot(state: ArenaState, slot: EquipmentSlot): ArenaState {
        if (state.shards < ForgeCrafting.COST_CRAFT_SLOT || state.backpack.size >= LootBalanceConfig.INVENTORY_CAPACITY) return state
        val crafted = ForgeCrafting.craftForSlot(slot, state.lootItemLevel)
        return state.copy(
            backpack = listOf(crafted) + state.backpack,
            shards = state.shards - ForgeCrafting.COST_CRAFT_SLOT,
            latestPickup = crafted,
            pickupBannerTimer = 2.4f,
            soundEvent = ArenaSoundEvent(state.nextId + 1, crafted.rarity),
            nextId = state.nextId + 2
        )
    }

    fun switchDungeon(state: ArenaState, dungeon: ArenaDungeon): ArenaState =
        ArenaState.initial(state.lootItemLevel, state.magicFindPercent, state.toLoadout(), dungeon)

    // --- Act 1 ---

    /** Enters a zone, or returns the state unchanged when it is locked. */
    fun startZone(state: ArenaState, zone: ActOneZone): ArenaState =
        ActOneRules.startZone(state.act, zone)?.let { enter(state, it) } ?: state

    /** After dying: back on your feet in the last room you cleared. What you killed stays dead. */
    fun retryZone(state: ArenaState): ArenaState {
        val map = state.map ?: return state
        val at = map.rooms[state.clearedRooms.maxOrNull() ?: 0].rect
        val p = state.player
        return state.copy(
            phase = ArenaPhase.PLAYING,
            player = p.copy(x = at.cx, y = at.cy, hp = p.maxHp, invulnTimer = 1.5f, dashTimer = 0f, hurtFlash = 0f, heat = 0f, whiteTimer = 0f, folds = 0),
            // Whoever is left goes back to sleep at full health
            enemies = map.spawns.mapIndexedNotNull { i, spawn ->
                state.enemies.firstOrNull { it.id == i + 1L }?.copy(
                    x = spawn.x, y = spawn.y, awake = false, telegraphTimer = 0f, burnTimer = 0f, staggerTimer = 0f, shell = spawn.type == ArenaEnemyType.BRUTE, knockVx = 0f, knockVy = 0f
                )?.let { it.copy(hp = it.maxHp) }
            },
            projectiles = emptyList(),
            voidRifts = emptyList(),
            pendingEchoes = emptyList(),
            comboCount = 0
        )
    }

    private fun enter(state: ArenaState, run: ActOneRun, map: ActMap = ActMap.build(run.zone)): ArenaState {
        val zone = run.zone
        val level = zone.enemyLevel(state.player.level)
        val base = ArenaState.initial(level, state.magicFindPercent, state.toLoadout(), zone.theme)
        val enemies = map.spawns.mapIndexed { i, spawn ->
            val hp = spawn.type.baseHp * LootBalanceConfig.enemyHpScale(level) *
                if (spawn.type == ArenaEnemyType.BOSS) ActOneRules.BOSS_HP_MULT else ActOneRules.ENEMY_HP_MULT
            ArenaEnemy(
                id = i + 1L,
                type = spawn.type,
                x = spawn.x,
                y = spawn.y,
                hp = hp,
                maxHp = hp,
                damage = spawn.type.baseDamage * LootBalanceConfig.enemyDamageScale(level) *
                    if (spawn.type == ArenaEnemyType.BOSS) ActOneRules.BOSS_DAMAGE_MULT else ActOneRules.ENEMY_DAMAGE_MULT,
                speed = spawn.type.speed,
                awake = false,
                room = spawn.room,
                pack = spawn.pack
            )
        }
        return base.copy(
            player = base.player.copy(x = map.rooms[0].rect.cx + 0.2f, y = map.rooms[0].rect.cy + 0.2f),
            enemies = enemies,
            actRun = run,
            map = map,
            chests = map.chests.map { ArenaChest(it.first, it.second) },
            spawnQueue = 0,
            wave = 1,
            maxWaves = map.fightRooms.size,
            nextId = 10_000L
        )
    }

    fun acceptQuest(state: ArenaState, quest: ActOneQuest): ArenaState =
        state.copy(act = ActOneRules.acceptQuest(state.act, quest))

    fun handInQuest(state: ArenaState, quest: ActOneQuest): ArenaState {
        val result = ActOneRules.handInQuest(state.act, quest)
        val reward = result.reward ?: return state
        return giveReward(state.copy(act = result.progress), reward)
    }

    private fun giveReward(state: ArenaState, reward: ActReward): ArenaState {
        var level = state.player.level
        var xp = state.player.xp + reward.xp
        while (level < 100 && xp >= ArenaState.xpForNext(level)) {
            xp -= ArenaState.xpForNext(level)
            level++
        }
        val item = reward.item?.roll(level)
        val fits = state.backpack.size < LootBalanceConfig.INVENTORY_CAPACITY
        val leveled = state.copy(
            player = state.player.copy(level = level, xp = xp, xpToNext = ArenaState.xpForNext(level)),
            shards = state.shards + reward.shards + if (item != null && !fits) (item.rarity.ordinal + 1) * 6 else 0,
            backpack = if (item != null && fits) listOf(item) + state.backpack else state.backpack
        )
        return recalculateStats(leveled)
    }

    fun buyItem(state: ArenaState, item: LootItem): ArenaState {
        val price = MerchantRules.price(item)
        if (VillageService.MERCHANT !in state.act.services || state.shards < price) return state
        if (state.backpack.size >= LootBalanceConfig.INVENTORY_CAPACITY) return state
        return state.copy(shards = state.shards - price, backpack = listOf(item) + state.backpack)
    }

    fun upgradeMastery(state: ArenaState, kind: String): ArenaState {
        val current = when (kind) {
            "might" -> state.mightLevel
            "arcana" -> state.arcanaLevel
            "fortune" -> state.fortuneLevel
            else -> return state
        }
        if (current >= ArenaState.MAX_MASTERY_LEVEL) return state
        val cost = ArenaState.masteryCost(current)
        if (state.shards < cost) return state
        val next = when (kind) {
            "might" -> state.copy(mightLevel = current + 1, shards = state.shards - cost)
            "arcana" -> state.copy(arcanaLevel = current + 1, shards = state.shards - cost)
            else -> state.copy(fortuneLevel = current + 1, shards = state.shards - cost)
        }
        return recalculateStats(
            next.copy(
                soundEvent = ArenaSoundEvent(next.nextId + 1, RarityTier.RARE, CombatSfx.LEVEL_UP),
                nextId = next.nextId + 2
            ),
            preserveHpRatio = true
        )
    }

    // --- Helpers ---

    private fun rollAttackDamage(player: ArenaPlayer, lowHpMult: Float): Float {
        val wMin = player.weaponMinDamage.toFloat().coerceAtLeast(1f)
        val wMax = player.weaponMaxDamage.toFloat().coerceAtLeast(wMin)
        val rolledWeapon = wMin + Random.nextFloat() * (wMax - wMin)
        val strBonus = player.attributes.strength * LootBalanceConfig.ATK_PER_STR
        return (rolledWeapon + strBonus) * lowHpMult
    }

    private fun triggerChainTempest(
        enemies: MutableList<ArenaEnemy>,
        sourceIdx: Int,
        player: ArenaPlayer,
        lightnings: MutableList<ArenaLightningArc>,
        texts: MutableList<ArenaFloatingText>,
        particles: MutableList<ArenaParticle>,
        startId: Long
    ): Long {
        var nextId = startId
        val src = enemies.getOrNull(sourceIdx) ?: return nextId
        val chainDmg = ((player.attackPower + player.spellPower) * 0.5f * LootBalanceConfig.STORM_CHAIN_DMG_MULT)
            .roundToInt()
            .coerceAtLeast(1)

        var chained = 0
        for (j in enemies.indices) {
            if (j == sourceIdx || chained >= LootBalanceConfig.STORM_CHAIN_MAX_TARGETS) continue
            val e = enemies[j]
            if (e.hp <= 0f) continue
            val dist = hypot(e.x - src.x, e.y - src.y)
            if (dist <= LootBalanceConfig.STORM_CHAIN_RANGE) {
                chained++
                enemies[j] = e.copy(hp = e.hp - chainDmg, hitFlash = 0.14f)
                lightnings.add(ArenaLightningArc(nextId++, src.x, src.y, e.x, e.y, 0.22f, 0.22f))
                texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.12f, "$chainDmg", isCrit = false, isLegendaryProc = true))
                particles.add(ArenaParticle(e.x, e.y, 0f, -0.35f, 0.2f, 0.2f, 3.8f, ParticleColor.CYAN))
            }
        }
        return nextId
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= 2f * PI.toFloat()
        while (r < -PI.toFloat()) r += 2f * PI.toFloat()
        return r
    }
}

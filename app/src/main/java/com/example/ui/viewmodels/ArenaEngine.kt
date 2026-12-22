package com.example.ui.viewmodels

import com.example.data.models.ArenaBoon
import com.example.data.models.ArenaEnemy
import com.example.data.models.ArenaEnemyType
import com.example.data.models.ArenaFloatingText
import com.example.data.models.ArenaGroundLoot
import com.example.data.models.ArenaParticle
import com.example.data.models.ArenaPhase
import com.example.data.models.ArenaProjectile
import com.example.data.models.ArenaSlashArc
import com.example.data.models.ArenaSoundEvent
import com.example.data.models.ArenaState
import com.example.data.models.ParticleColor
import com.example.data.models.RarityTier
import com.example.data.repository.GrindSimulatorEngine
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object ArenaEngine {
    private const val ARENA_BOUND = 0.92f

    fun step(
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
        var soundEvent: ArenaSoundEvent? = null

        // Hit-stop freeze frame still decays particles & shake subtly for crisp impact
        if (state.hitStopRemaining > 0f) {
            return state.copy(
                hitStopRemaining = (state.hitStopRemaining - dt).coerceAtLeast(0f),
                shakeMagnitude = shake,
                waveBannerTimer = waveBanner,
                pickupBannerTimer = pickupBanner,
                latestPickup = latestPickup
            )
        }

        var player = state.player.copy(
            invulnTimer = (state.player.invulnTimer - dt).coerceAtLeast(0f),
            dashTimer = (state.player.dashTimer - dt).coerceAtLeast(0f),
            cleaveCd = (state.player.cleaveCd - dt).coerceAtLeast(0f),
            boltCd = (state.player.boltCd - dt).coerceAtLeast(0f),
            dashCd = (state.player.dashCd - dt).coerceAtLeast(0f),
            hurtFlash = (state.player.hurtFlash - dt).coerceAtLeast(0f)
        )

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
        player = player.copy(
            x = (player.x + vx * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND),
            y = (player.y + vy * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND)
        )

        val enemies = state.enemies.toMutableList()
        val projectiles = state.projectiles.toMutableList()
        val arcs = state.slashArcs.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(life = rem) else null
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

        var spawnQueue = state.spawnQueue
        var spawnTimer = state.spawnTimer - dt
        var wave = state.wave
        var kills = state.kills
        var score = state.score
        var hitStop = 0f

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
            val waveMult = 1f + (wave - 1) * 0.28f
            val levelMult = 1f + (state.lootItemLevel - 1) * 0.012f
            val maxHp = type.baseHp * waveMult * levelMult
            enemies.add(
                ArenaEnemy(
                    id = nextId++,
                    type = type,
                    x = sx,
                    y = sy,
                    hp = maxHp,
                    maxHp = maxHp,
                    damage = type.baseDamage * (1f + (wave - 1) * 0.14f),
                    speed = type.speed
                )
            )
            spawnQueue--
            spawnTimer = if (type == ArenaEnemyType.BOSS) 1.0f else 0.72f
        }

        // Update enemies
        for (i in enemies.indices) {
            var e = enemies[i].copy(
                hitFlash = (enemies[i].hitFlash - dt).coerceAtLeast(0f),
                attackCd = (enemies[i].attackCd - dt).coerceAtLeast(0f),
                knockVx = enemies[i].knockVx * (1f - dt * 10f),
                knockVy = enemies[i].knockVy * (1f - dt * 10f)
            )
            val dx = player.x - e.x
            val dy = player.y - e.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val nx = dx / dist
            val ny = dy / dist

            if (e.telegraphTimer > 0f) {
                val nextTele = e.telegraphTimer - dt
                if (nextTele <= 0f) {
                    // Boss slam detonation
                    shake = maxOf(shake, 16f)
                    hitStop = maxOf(hitStop, 0.045f)
                    arcs.add(ArenaSlashArc(nextId++, e.x, e.y, 0f, e.telegraphRadius, 0.28f, 0.28f, isNova = true))
                    repeat(14) {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        val sp = 0.45f + Random.nextFloat() * 0.55f
                        particles.add(ArenaParticle(e.x, e.y, cos(a) * sp, sin(a) * sp, 0.45f, 0.45f, 5f, ParticleColor.DANGER))
                    }
                    if (dist <= e.telegraphRadius && player.invulnTimer <= 0f) {
                        val dmg = e.damage.roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.28f, invulnTimer = 0.42f)
                        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                    }
                    e = e.copy(telegraphTimer = 0f, attackCd = 2.6f)
                } else {
                    e = e.copy(telegraphTimer = nextTele)
                }
            } else {
                // Separation from other enemies
                var sepX = 0f
                var sepY = 0f
                for (j in enemies.indices) {
                    if (i == j) continue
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

                when (e.type) {
                    ArenaEnemyType.WARLOCK -> {
                        val desiredDist = 0.62f
                        val dirMult = if (dist > desiredDist + 0.08f) 1f else if (dist < desiredDist - 0.14f) -0.7f else 0f
                        e = e.copy(
                            x = (e.x + (nx * e.speed * dirMult + sepX + e.knockVx) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND),
                            y = (e.y + (ny * e.speed * dirMult + sepY + e.knockVy) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND)
                        )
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
                        e = e.copy(
                            x = (e.x + (nx * e.speed + sepX + e.knockVx * 0.25f) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND),
                            y = (e.y + (ny * e.speed + sepY + e.knockVy * 0.25f) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND)
                        )
                        if (dist < 0.48f && e.attackCd <= 0f) {
                            e = e.copy(telegraphTimer = 1.05f, telegraphDuration = 1.05f, telegraphRadius = 0.42f)
                        }
                    }

                    else -> {
                        e = e.copy(
                            x = (e.x + (nx * e.speed + sepX + e.knockVx) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND),
                            y = (e.y + (ny * e.speed + sepY + e.knockVy) * dt).coerceIn(-ARENA_BOUND, ARENA_BOUND)
                        )
                        if (dist < e.type.radius + 0.09f && e.attackCd <= 0f && player.invulnTimer <= 0f) {
                            val dmg = e.damage.roundToInt()
                            player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.45f)
                            shake = maxOf(shake, 8f)
                            texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                            e = e.copy(attackCd = 1.15f)
                        }
                    }
                }
            }
            enemies[i] = e
        }

        // Update projectiles & collisions
        val deadEnemyIds = mutableSetOf<Long>()
        val nextProjectiles = mutableListOf<ArenaProjectile>()
        for (p in projectiles) {
            val np = p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = p.life - dt)
            if (np.life <= 0f || np.x !in -1.08f..1.08f || np.y !in -1.08f..1.08f) continue

            if (np.fromPlayer) {
                val hitIds = np.hitIds.toMutableSet()
                for (idx in enemies.indices) {
                    val e = enemies[idx]
                    if (e.id in hitIds || e.id in deadEnemyIds) continue
                    if (hypot(np.x - e.x, np.y - e.y) <= e.type.radius + np.radius) {
                        hitIds.add(e.id)
                        val isCrit = Random.nextFloat() < player.critChance
                        val dmg = (np.damage * if (isCrit) player.critMultiplier else 1f).roundToInt()
                        enemies[idx] = e.copy(
                            hp = e.hp - dmg,
                            hitFlash = 0.14f,
                            knockVx = np.vx * 0.22f,
                            knockVy = np.vy * 0.22f
                        )
                        texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.08f, if (isCrit) "$dmg!" else "$dmg", isCrit))
                        repeat(4) {
                            val a = Random.nextFloat() * 2f * PI.toFloat()
                            particles.add(ArenaParticle(e.x, e.y, cos(a) * 0.4f, sin(a) * 0.4f, 0.25f, 0.25f, 3.5f, ParticleColor.CYAN))
                        }
                        if (isCrit) hitStop = maxOf(hitStop, 0.025f)
                        if (enemies[idx].hp <= 0f) deadEnemyIds.add(e.id)
                    }
                }
                nextProjectiles.add(np.copy(hitIds = hitIds))
            } else {
                if (hypot(np.x - player.x, np.y - player.y) <= 0.085f + np.radius) {
                    if (player.invulnTimer <= 0f) {
                        val dmg = np.damage.roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.42f)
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
                score += if (e.type == ArenaEnemyType.BOSS) 1000 else 100 + wave * 25
                player = player.copy(xp = player.xp + e.type.xpReward)
                val pColor = if (e.type == ArenaEnemyType.BOSS) ParticleColor.VIOLET else ParticleColor.EMBER
                repeat(if (e.type == ArenaEnemyType.BOSS) 22 else 8) {
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    val sp = 0.35f + Random.nextFloat() * 0.65f
                    particles.add(ArenaParticle(e.x, e.y, cos(a) * sp, sin(a) * sp, 0.4f, 0.4f, 4.5f, pColor))
                }

                // Boss erupts 3 guaranteed high-roll loot items; regular enemies have smart drop chance
                val dropCount = when {
                    e.type == ArenaEnemyType.BOSS -> 3
                    e.type == ArenaEnemyType.BRUTE && Random.nextFloat() < 0.45f -> 1
                    Random.nextFloat() < 0.24f -> 1
                    else -> 0
                }
                repeat(dropCount) { idx ->
                    val mf = if (e.type == ArenaEnemyType.BOSS) state.magicFindPercent + 95f else state.magicFindPercent
                    val rolled = GrindSimulatorEngine.rollLoot(
                        magicFindPercent = mf,
                        pityStacks = if (e.type == ArenaEnemyType.BOSS) 18 else (kills % 12),
                        smartLootEnabled = true,
                        playerLevel = state.lootItemLevel
                    )
                    val spread = if (dropCount > 1) (idx - 1) * 0.16f else 0f
                    loot.add(
                        ArenaGroundLoot(
                            id = nextId++,
                            x = (e.x + spread).coerceIn(-0.82f, 0.82f),
                            y = (e.y + Random.nextFloat() * 0.08f).coerceIn(-0.82f, 0.82f),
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

        // Magnetic loot pickup
        val remainingLoot = mutableListOf<ArenaGroundLoot>()
        for (drop in loot) {
            val d = hypot(player.x - drop.x, player.y - drop.y)
            if (d < 0.14f) {
                collectedLoot.add(drop.item)
                score += drop.item.chaseScore * 4
                latestPickup = drop.item
                pickupBanner = 2.6f
                soundEvent = ArenaSoundEvent(nextId++, drop.item.rarity)
                texts.add(
                    ArenaFloatingText(
                        id = nextId++,
                        x = drop.x,
                        y = drop.y - 0.1f,
                        text = drop.item.name.take(22),
                        isCrit = false,
                        isLoot = true,
                        lootRarity = drop.item.rarity,
                        life = 1.25f,
                        maxLife = 1.25f
                    )
                )
            } else if (d < 0.34f && drop.age > 0.35f) {
                val pull = 1.15f * dt / d.coerceAtLeast(0.01f)
                remainingLoot.add(drop.copy(x = drop.x + (player.x - drop.x) * pull, y = drop.y + (player.y - drop.y) * pull))
            } else {
                remainingLoot.add(drop)
            }
        }

        // Check death
        var phase = state.phase
        var boonChoices = state.boonChoices
        if (player.hp <= 0f) {
            phase = ArenaPhase.DEFEAT
        } else if (player.xp >= player.xpToNext) {
            player = player.copy(
                xp = player.xp - player.xpToNext,
                level = player.level + 1,
                xpToNext = player.xpToNext * 1.32f,
                hp = (player.hp + player.maxHp * 0.25f).coerceAtMost(player.maxHp)
            )
            boonChoices = ArenaBoon.entries.shuffled().take(3)
            phase = ArenaPhase.LEVEL_UP
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.UNIQUE)
        } else if (spawnQueue == 0 && survivingEnemies.isEmpty()) {
            if (wave >= state.maxWaves) {
                // Keep ground loot visible briefly? Collect remaining unpicked boss loot cleanly on victory
                remainingLoot.forEach { collectedLoot.add(it.item) }
                remainingLoot.clear()
                phase = ArenaPhase.VICTORY
                soundEvent = ArenaSoundEvent(nextId++, RarityTier.MYTHIC)
            } else {
                wave++
                spawnQueue = if (wave == state.maxWaves) 6 else 8
                spawnTimer = 0.8f
                waveBanner = 2.0f
                player = player.copy(hp = (player.hp + player.maxHp * 0.22f).coerceAtMost(player.maxHp))
            }
        }

        return state.copy(
            phase = phase,
            player = player,
            enemies = survivingEnemies,
            projectiles = nextProjectiles,
            slashArcs = arcs,
            groundLoot = remainingLoot,
            floatingTexts = texts,
            particles = particles,
            boonChoices = boonChoices,
            collectedLoot = collectedLoot,
            wave = wave,
            waveBannerTimer = waveBanner,
            spawnQueue = spawnQueue,
            spawnTimer = spawnTimer,
            kills = kills,
            score = score,
            elapsedSeconds = state.elapsedSeconds + dt,
            hitStopRemaining = hitStop,
            shakeMagnitude = shake,
            soundEvent = soundEvent ?: state.soundEvent,
            nextId = nextId,
            latestPickup = latestPickup,
            pickupBannerTimer = pickupBanner
        )
    }

    fun triggerCleave(state: ArenaState): ArenaState {
        if (state.phase != ArenaPhase.PLAYING || state.player.cleaveCd > 0f) return state
        var nextId = state.nextId
        val p = state.player

        // Auto-face nearest enemy within generous range
        val target = state.enemies.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
        val aimX: Float
        val aimY: Float
        if (target != null && hypot(target.x - p.x, target.y - p.y) < p.cleaveRange * 1.45f) {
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
        var hitCount = 0
        var anyCrit = false

        for (i in enemies.indices) {
            val e = enemies[i]
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy)
            if (dist <= p.cleaveRange + e.type.radius) {
                val eAngle = atan2(dy, dx)
                val diff = kotlin.math.abs(wrapAngle(eAngle - aimAngle))
                if (diff <= 1.25f || dist < 0.16f) {
                    hitCount++
                    val isCrit = Random.nextFloat() < p.critChance
                    if (isCrit) anyCrit = true
                    val dmg = (p.attackPower * if (isCrit) p.critMultiplier else 1f).roundToInt()
                    val kx = if (dist > 0.01f) dx / dist else aimX
                    val ky = if (dist > 0.01f) dy / dist else aimY
                    enemies[i] = e.copy(
                        hp = e.hp - dmg,
                        hitFlash = 0.16f,
                        knockVx = kx * 0.65f,
                        knockVy = ky * 0.65f
                    )
                    texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (isCrit) "CRIT $dmg!" else "$dmg", isCrit))
                    repeat(5) {
                        val a = eAngle + (Random.nextFloat() - 0.5f) * 1.1f
                        particles.add(ArenaParticle(e.x, e.y, cos(a) * 0.55f, sin(a) * 0.55f, 0.28f, 0.28f, 4f, if (isCrit) ParticleColor.GOLD else ParticleColor.EMBER))
                    }
                }
            }
        }

        val arcs = state.slashArcs + ArenaSlashArc(
            id = nextId++,
            x = p.x,
            y = p.y,
            angleRad = aimAngle,
            range = p.cleaveRange,
            life = 0.22f,
            maxLife = 0.22f
        )

        return state.copy(
            player = p.copy(
                facingX = aimX,
                facingY = aimY,
                cleaveCd = p.cleaveMaxCd * p.cooldownScale
            ),
            enemies = enemies,
            slashArcs = arcs,
            floatingTexts = texts,
            particles = particles,
            hitStopRemaining = if (anyCrit) 0.048f else if (hitCount > 0) 0.022f else 0f,
            shakeMagnitude = if (anyCrit) maxOf(state.shakeMagnitude, 11f) else if (hitCount > 0) maxOf(state.shakeMagnitude, 5f) else state.shakeMagnitude,
            soundEvent = if (anyCrit) ArenaSoundEvent(nextId++, RarityTier.RARE) else if (hitCount > 0) ArenaSoundEvent(nextId++, RarityTier.COMMON) else state.soundEvent,
            nextId = nextId
        )
    }

    fun triggerBolt(state: ArenaState): ArenaState {
        if (state.phase != ArenaPhase.PLAYING || state.player.boltCd > 0f) return state
        var nextId = state.nextId
        val p = state.player
        val target = state.enemies.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
        val baseAngle = if (target != null) {
            atan2(target.y - p.y, target.x - p.x)
        } else {
            atan2(p.facingY, p.facingX)
        }
        val count = p.boltCount
        val spreadStep = 0.22f
        val newBolts = (0 until count).map { idx ->
            val offset = (idx - (count - 1) / 2f) * spreadStep
            val ang = baseAngle + offset
            ArenaProjectile(
                id = nextId++,
                fromPlayer = true,
                x = p.x + cos(ang) * 0.08f,
                y = p.y + sin(ang) * 0.08f,
                vx = cos(ang) * 1.65f,
                vy = sin(ang) * 1.65f,
                damage = p.attackPower * 1.25f,
                life = 1.25f,
                radius = 0.055f
            )
        }
        return state.copy(
            player = p.copy(
                facingX = cos(baseAngle),
                facingY = sin(baseAngle),
                boltCd = p.boltMaxCd * p.cooldownScale
            ),
            projectiles = state.projectiles + newBolts,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.MAGIC),
            nextId = nextId
        )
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
            arcs = arcs + ArenaSlashArc(nextId++, p.x, p.y, 0f, 0.42f, 0.3f, 0.3f, isNova = true)
            val newTexts = texts.toMutableList()
            enemies = enemies.map { e ->
                if (hypot(e.x - p.x, e.y - p.y) <= 0.42f + e.type.radius) {
                    val dmg = (p.attackPower * 1.35f).roundToInt()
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
                dashCd = p.dashMaxCd * p.cooldownScale
            ),
            enemies = enemies,
            slashArcs = arcs,
            floatingTexts = texts,
            particles = particles,
            nextId = nextId
        )
    }

    fun chooseBoon(state: ArenaState, boon: ArenaBoon): ArenaState {
        val p = state.player
        val upgraded = when (boon) {
            ArenaBoon.WIDE_CLEAVE -> p.copy(cleaveRange = p.cleaveRange * 1.3f, attackPower = p.attackPower * 1.2f)
            ArenaBoon.TWIN_BOLT -> p.copy(boltCount = (p.boltCount + 1).coerceAtMost(5))
            ArenaBoon.DASH_NOVA -> p.copy(dashNova = true, dashMaxCd = p.dashMaxCd * 0.85f)
            ArenaBoon.CRIT_EDGE -> p.copy(critChance = (p.critChance + 0.14f).coerceAtMost(0.75f), critMultiplier = p.critMultiplier + 0.4f)
            ArenaBoon.VITAL_CORE -> p.copy(maxHp = p.maxHp + 40f, hp = (p.hp + p.maxHp * 0.45f).coerceAtMost(p.maxHp + 40f))
            ArenaBoon.HASTE_FORGE -> p.copy(cooldownScale = (p.cooldownScale * 0.78f).coerceAtLeast(0.45f), moveSpeed = (p.moveSpeed * 1.12f).coerceAtMost(1.18f))
        }
        return state.copy(
            phase = ArenaPhase.PLAYING,
            player = upgraded,
            boonChoices = emptyList()
        )
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= 2f * PI.toFloat()
        while (r < -PI.toFloat()) r += 2f * PI.toFloat()
        return r
    }
}

package com.example.ui.viewmodels

import com.example.core.CombatSfx
import com.example.data.models.StormRules
import com.example.data.models.Storm
import com.example.data.models.QuenchForm
import com.example.data.models.ActOneResult
import com.example.data.models.Firing
import com.example.data.models.FiringFlaw
import com.example.data.models.FiringPrize
import com.example.data.models.FiringRules
import com.example.data.models.HordeRules
import com.example.data.models.Favour
import com.example.data.models.FavourRules
import com.example.data.models.PassiveGems
import com.example.data.models.VaultRules
import com.example.data.models.ItemKind
import com.example.data.models.GemLoadout
import com.example.data.models.AbilityRules
import com.example.data.models.Hook
import com.example.data.models.Shock
import com.example.data.models.LeechRules
import com.example.data.models.FloodRules
import com.example.data.models.ChainRules
import com.example.data.models.FoundryRules
import com.example.data.models.Hinge
import com.example.data.models.Mother
import com.example.data.models.MireRules
import com.example.data.models.SmithRules
import com.example.data.models.MarkOffer
import com.example.data.models.PassiveTree
import com.example.data.models.TreeRules
import com.example.data.models.MobRank
import com.example.data.models.Village
import com.example.data.models.ActMap
import com.example.data.models.ActOneQuest
import com.example.data.models.ActOneRules
import com.example.data.models.ActOneRun
import com.example.data.models.ActOneZone
import com.example.data.models.ActReward
import com.example.data.models.ArenaChest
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
import com.example.data.models.GemRules
import com.example.data.models.HeatRules
import com.example.data.models.HeatStage
import com.example.data.models.Item
import com.example.data.models.ItemRules
import com.example.data.models.LootRules
import com.example.data.models.StatRules
import com.example.data.models.TraitId
import com.example.data.models.TraitRules
import com.example.data.models.withGear
import com.example.data.models.PendingEcho
import com.example.data.models.Pull
import com.example.data.models.SaltRules
import com.example.data.models.ShotRules
import com.example.data.models.ShopRules
import com.example.data.models.SkillGemId
import com.example.data.models.SkillHeat
import com.example.data.models.SkillMods
import com.example.data.models.SupportGemId
import com.example.data.models.LegendaryId
import com.example.data.models.LootBalanceConfig
import com.example.data.models.MobBrain
import com.example.data.models.MobMove
import com.example.data.models.MobRules
import com.example.data.models.MobTurn
import com.example.data.models.ParticleColor
import com.example.data.models.RarityTier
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
    private const val MAX_LEVEL = 100
    private const val STRIKE_SECONDS = 0.18f
    private const val STRIKE_PACE = 0.7f
    private const val LEVEL_UP_HEAL = 0.30f
    private const val CARRIER_PAIR = 1
    private const val WARDEN_PAIR = 2
    private const val GREAT_PAIR = 9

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
        val ready = if (frozen) state else stepStorm(stepGems(state, dtRaw.coerceIn(0.001f, 0.045f)), dtRaw.coerceIn(0.001f, 0.045f))
        val next = countFelled(state, stepCore(ready, dtRaw, moveX, moveY))
        // Scavenger in the passive tree: a share more of every find, rounded by chance so small piles count too
        val more = (next.shards - ready.shards) * next.player.tree.shards
        return FavourRules.watch(state, if (more > 0f) next.copy(shards = next.shards + (more + Random.nextFloat()).toInt()) else next)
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
            val dmg = DamageMath.hit(e.burnPerSecond * (1f + state.player.tree.burn) * (GemRules.BURN_TICK - tick.coerceAtLeast(0f)).coerceAtMost(GemRules.BURN_TICK))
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
                shockCd = (state.player.shockCd - dt).coerceAtLeast(0f),
                hookCd = (state.player.hookCd - dt).coerceAtLeast(0f),
                afterglowCd = (state.player.afterglowCd - dt).coerceAtLeast(0f),
                chainCd = (state.player.chainCd - dt).coerceAtLeast(0f),
                critHealCd = (state.player.critHealCd - dt).coerceAtLeast(0f),
                bladestormCd = (state.player.bladestormCd - dt).coerceAtLeast(0f)
            ),
            nextId = nextId
        )
        next = ChainRules.step(FoundryRules.step(Mother.step(Hinge.step(LeechRules.step(FloodRules.step(MireRules.step(stepHooks(stepShocks(dashThrough(next), dt), dt), dt), dt), dt), dt), dt), dt), dt)
        echoes.filter { it.timer <= 0f }.forEach { next = castSkill(next, it.skill, it) }
        return next
    }

    fun castSkill(state: ArenaState, skill: SkillGemId, echo: PendingEcho? = null): ArenaState = if (echo == null && state.player.storm != null) state else when (skill) {
        SkillGemId.CLEAVE -> triggerCleave(state, echo)
        SkillGemId.BOLT -> triggerBolt(state, echo)
        SkillGemId.FLAME_WAVE -> triggerFlameWave(state, echo)
        SkillGemId.SHOCKWAVE -> triggerShockwave(state, echo)
        SkillGemId.BRINEHOOK -> triggerBrinehook(state, echo)
    }

    private fun seen(map: ActMap?, x: Float, y: Float, tx: Float, ty: Float): Boolean {
        if (map == null) return true
        val n = (hypot(tx - x, ty - y) / 0.08f).toInt()
        return (1 until n).none { map.blocksShot(x + (tx - x) * it / n, y + (ty - y) * it / n) }
    }

    /** The nearest enemy, but one in the direction the hero moves counts as closer than one behind. */
    private fun aimTarget(state: ArenaState): ArenaEnemy? {
        val p = state.player
        return state.enemies.filter { it.awake && it.hp > 0f && !it.under }.minByOrNull {
            val dx = it.x - p.x
            val dy = it.y - p.y
            val d = hypot(dx, dy).coerceAtLeast(0.001f)
            val ahead = (dx * p.facingX + dy * p.facingY) / d
            // A shot at someone behind a wall is wasted
            d * (1.5f - 0.5f * ahead) + if (d < 2f && !seen(state.map, p.x, p.y, it.x, it.y)) 2f else 0f
        }
    }

    private fun withEcho(state: ArenaState, skill: SkillGemId, mods: SkillMods, stage: HeatStage, isEcho: Boolean): ArenaState {
        if (isEcho) return state
        val again = listOfNotNull(
            // An orange Cleave cuts twice by itself
            if (skill == SkillGemId.CLEAVE && stage == HeatStage.ORANGE) PendingEcho(skill, SkillHeat.SECOND_CUT_DELAY, stage, SkillHeat.SECOND_CUT) else null,
            if (mods.echo) PendingEcho(skill, GemRules.ECHO_DELAY, stage, mods.echoPower) else null,
            TraitRules.crowdStrike(state.player, state.enemies).let { if (it > 0f) PendingEcho(skill, GemRules.ECHO_DELAY * 0.6f, stage, it) else null }
        )
        return state.copy(
            pendingEchoes = state.pendingEchoes + again, lastSkill = skill,
            player = state.player.let { p ->
                p.copy(
                    temper = (p.temper - 1).coerceAtLeast(0),
                    cleaveCd = if (skill == SkillGemId.CLEAVE) p.cleaveCd else maxOf(p.cleaveCd, SkillHeat.HANDS),
                    boltCd = if (skill == SkillGemId.BOLT) p.boltCd else maxOf(p.boltCd, SkillHeat.HANDS),
                    flameCd = if (skill == SkillGemId.FLAME_WAVE) p.flameCd else maxOf(p.flameCd, SkillHeat.HANDS),
                    shockCd = if (skill == SkillGemId.SHOCKWAVE) p.shockCd else maxOf(p.shockCd, SkillHeat.HANDS),
                    hookCd = if (skill == SkillGemId.BRINEHOOK) p.hookCd else maxOf(p.hookCd, SkillHeat.HANDS)
                )
            }
        )
    }

    /** What the dash does to those it passes. Each enemy once for each dash. */
    private fun dashThrough(state: ArenaState): ArenaState {
        val p = state.player
        if (p.dashTimer <= 0f || p.dashStage == HeatStage.COLD) return state
        val hit = state.enemies.filter {
            it.id !in p.dashHits && it.awake && it.hp > 0f && !it.under && hypot(it.x - p.x, it.y - p.y) <= SkillHeat.DASH_REACH + it.type.radius
        }.map { it.id }.toSet()
        if (hit.isEmpty()) return state
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val enemies = state.enemies.map { e ->
            if (e.id !in hit) return@map e
            when (p.dashStage) {
                HeatStage.RED -> {
                    // To the side it stands on, seen from the dash
                    val side = if (p.dashDirX * (e.y - p.y) - p.dashDirY * (e.x - p.x) >= 0f) 1f else -1f
                    if (MobRules.standsFirm(e)) e
                    else e.copy(knockVx = -p.dashDirY * side * SkillHeat.DASH_PUSH, knockVy = p.dashDirX * side * SkillHeat.DASH_PUSH, hitFlash = 0.12f).struck()
                }
                HeatStage.ORANGE -> e.ignite(DamageMath.hit(rollAttackDamage(p, 1f), more = e.shellMult()), SkillHeat.DASH_BURN).copy(hitFlash = 0.12f)
                else -> {
                    val dmg = DamageMath.hit(rollAttackDamage(p, 1f), more = SkillHeat.DASH_CUT * e.shellMult())
                    texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, "$dmg", isCrit = false))
                    e.copy(hp = e.hp - dmg, hitFlash = 0.16f).struck()
                }
            }
        }
        return state.copy(enemies = enemies, floatingTexts = texts, nextId = nextId, player = p.copy(dashHits = p.dashHits + hit))
    }

    /** The strongest burn wins; a new hit renews the time. */
    private fun ArenaEnemy.ignite(damage: Int, fraction: Float, chill: Float = 0f): ArenaEnemy {
        if (chill > 0f) return copy(chillTimer = maxOf(chillTimer, chill)).ignite(damage, fraction)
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

    fun setForm(state: ArenaState, form: QuenchForm): ArenaState =
        if (GemRules.formSockets(state.act) == 0 || state.player.storm != null) state else state.copy(gems = state.gems.copy(form = form))

    fun toggleFormGem(state: ArenaState, support: SupportGemId): ArenaState =
        state.copy(gems = GemRules.toggleFormGem(state.gems, support, GemRules.formSockets(state.act)))

    fun toggleSupportGem(state: ArenaState, skill: SkillGemId, support: SupportGemId): ArenaState =
        state.copy(gems = GemRules.toggleSupport(state.gems, skill, support, state.player.level))

    /** Where an ability in a straight line goes: at the nearest enemy within reach, or the way he looks. */
    private fun lineAim(state: ArenaState, reach: Float): Float {
        val p = state.player
        val target = aimTarget(state)?.takeIf { hypot(it.x - p.x, it.y - p.y) < reach * 1.3f }
        return if (target != null) atan2(target.y - p.y, target.x - p.x) else atan2(p.facingY, p.facingX)
    }

    private fun readyIn(max: Float, mods: SkillMods, p: ArenaPlayer, felled: Boolean): Float =
        (max * mods.cooldownMult / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.5f).let { if (mods.readies && felled) GemRules.SWIFT_LEAST else it }

    fun triggerShockwave(state: ArenaState, echo: PendingEcho? = null): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val isEcho = echo != null
        val p = state.player
        if (!isEcho && (p.shockCd > 0f || SkillGemId.SHOCKWAVE !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.SHOCKWAVE)
        val stage = SkillHeat.stage(p, mods, echo)
        val move = SkillHeat.move(SkillGemId.SHOCKWAVE, stage)
        val length = AbilityRules.WAVE_LENGTH * mods.areaMult * TreeRules.reach(state)
        val half = AbilityRules.WAVE_HALF * mods.areaMult
        val angle = lineAim(state, length)
        val power = mods.more * (echo?.power ?: 1f) * TreeRules.dealt(state)
        var id = state.nextId
        fun wave(a: Float, share: Float = 1f) = Shock(id++, p.x, p.y, a, AbilityRules.free(state.map, p.x, p.y, a, length), half, stage, power * share, warms = !isEcho)
        val fan = if (stage == HeatStage.WHITE) listOf(0f, -AbilityRules.WAVE_FAN, AbilityRules.WAVE_FAN) else listOf(0f)
        val waves = fan.map { wave(angle + it) } + if (mods.backdraft) listOf(wave(angle + PI.toFloat(), mods.backPower)) else emptyList()
        // White steel folds and pays at once, like the other abilities, if anyone stands in the way
        val inWay = state.enemies.count { e -> e.hp > 0f && !e.under && waves.any { touches(it, e, it.length) } }
        val cast = state.copy(
            player = (if (isEcho) p else SkillHeat.folded(SkillHeat.paid(p, move), move, inWay)).copy(facingX = cos(angle), facingY = sin(angle), shockCd = if (isEcho) p.shockCd else readyIn(p.shockMaxCd, mods, p, false)),
            shocks = state.shocks + waves, shakeMagnitude = maxOf(state.shakeMagnitude, 8f), nextId = id
        )
        val salted = SaltRules.struck(cast, SaltRules.force(stage)) { c -> waves.any { w -> AbilityRules.along(w.x, w.y, w.angle, c.x, c.y).let { (a, b) -> a in 0f..(w.length + SaltRules.SIZE) && abs(b) <= w.half + SaltRules.SIZE } } }
        return withEcho(salted, SkillGemId.SHOCKWAVE, mods, stage, isEcho)
    }

    private fun touches(w: Shock, e: ArenaEnemy, reach: Float): Boolean {
        val (a, b) = AbilityRules.along(w.x, w.y, w.angle, e.x, e.y)
        return a >= -e.type.radius && a <= reach + e.type.radius && abs(b) <= w.half + e.type.radius
    }

    private fun stepShocks(state: ArenaState, dt: Float): ArenaState {
        if (state.shocks.isEmpty()) return state
        val mods = state.gems.modsFor(SkillGemId.SHOCKWAVE)
        var id = state.nextId
        var p = state.player
        val enemies = state.enemies.toMutableList()
        val texts = state.floatingTexts.toMutableList()
        var felled = false
        var landed = 0
        val shocks = state.shocks.mapNotNull { old ->
            var w = old.copy(t = old.t + dt)
            if (old.t < AbilityRules.WAVE_SECONDS) for (i in enemies.indices) {
                val e = enemies[i]
                // Three waves start in the same place: nobody is hit by more than one of them
                if (e.hp <= 0f || e.under || e.id in w.hit || !touches(w, e, w.reach) || state.shocks.any { it.id != w.id && it.t == old.t && it.stage == HeatStage.WHITE && w.stage == HeatStage.WHITE && e.id in it.hit }) continue
                if (old.stage == HeatStage.WHITE && hypot(e.x - w.x, e.y - w.y) < 0.35f && state.shocks.any { it.id < w.id && it.t == old.t && it.stage == HeatStage.WHITE && touches(it, e, w.reach) }) continue
                w = w.copy(hit = w.hit + e.id)
                landed++
                val crit = Random.nextFloat() < p.critChance
                val dmg = DamageMath.hit(rollAttackDamage(p, 1f) * AbilityRules.WAVE_HITS, more = w.power * e.shellMult(), critMult = if (crit) p.critMultiplier else 1f)
                val (_, side) = AbilityRules.along(w.x, w.y, w.angle, e.x, e.y)
                val thrown = w.stage == HeatStage.RED && !MobRules.standsFirm(e)
                val s = if (side >= 0f) 1f else -1f
                val kx = if (thrown) -sin(w.angle) * s * AbilityRules.WAVE_ASIDE else cos(w.angle) * 0.6f
                val ky = if (thrown) cos(w.angle) * s * AbilityRules.WAVE_ASIDE else sin(w.angle) * 0.6f
                enemies[i] = e.copy(hp = e.hp - dmg, hitFlash = 0.16f, knockVx = kx, knockVy = ky)
                    .let { if (mods.crushes) it.crushed() else if (thrown) it.struck() else it }
                    .ignite(dmg, mods.burnFraction + if (w.stage == HeatStage.ORANGE) AbilityRules.WAVE_BURN else 0f, mods.chillSeconds)
                if (enemies[i].hp <= 0f) felled = true
                texts.add(ArenaFloatingText(id++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg", crit, style = w.stage.ordinal))
                if (w.warms && w.hit.size <= SkillHeat.WAVE_HITS_THAT_HEAT) p = SkillHeat.gained(p, SkillHeat.HEAT_PER_HIT, mods.coldHeat)
            }
            w.takeIf { it.t < AbilityRules.WAVE_SECONDS }
        }
        if (mods.readies && felled) p = p.copy(shockCd = minOf(p.shockCd, GemRules.SWIFT_LEAST))
        return state.copy(shocks = shocks, enemies = enemies, floatingTexts = texts, player = p, nextId = id, shakeMagnitude = if (landed > 0) maxOf(state.shakeMagnitude, 6f) else state.shakeMagnitude)
    }

    fun triggerBrinehook(state: ArenaState, echo: PendingEcho? = null): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val isEcho = echo != null
        val p = state.player
        if (!isEcho && (p.hookCd > 0f || SkillGemId.BRINEHOOK !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.BRINEHOOK)
        val stage = SkillHeat.stage(p, mods, echo)
        val move = SkillHeat.move(SkillGemId.BRINEHOOK, stage)
        val far = AbilityRules.HOOK_LENGTH * TreeRules.reach(state) * if (stage == HeatStage.ORANGE) AbilityRules.HOOK_FURTHER else 1f
        val angle = lineAim(state, far)
        val length = AbilityRules.free(state.map, p.x, p.y, angle, far)
        val power = mods.more * (echo?.power ?: 1f) * TreeRules.dealt(state)
        var id = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val caught = mutableSetOf<Long>()
        val enemies = state.enemies.map { e ->
            val (a, b) = AbilityRules.along(p.x, p.y, angle, e.x, e.y)
            if (e.hp <= 0f || e.under || a < -e.type.radius || a > length + e.type.radius || abs(b) > AbilityRules.HOOK_HALF + e.type.radius) return@map e
            caught += e.id
            val crit = Random.nextFloat() < p.critChance
            val dmg = DamageMath.hit(rollAttackDamage(p, 1f) * AbilityRules.HOOK_HITS, more = power * e.shellMult(), critMult = if (crit) p.critMultiplier else 1f)
            texts.add(ArenaFloatingText(id++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg", crit, style = stage.ordinal))
            val d = hypot(e.x - p.x, e.y - p.y).coerceAtLeast(0.01f)
            val firm = MobRules.standsFirm(e)
            // A shove dies away by a tenth of a second's worth, so this carries it just as far as it should go
            val v = if (firm) 0f else ((d - AbilityRules.HOOK_STOPS) * 10f).coerceAtLeast(0f)
            e.copy(hp = e.hp - dmg, hitFlash = 0.16f, knockVx = (p.x - e.x) / d * v, knockVy = (p.y - e.y) / d * v)
                .let { if (mods.crushes) it.crushed() else if (stage >= HeatStage.RED && !firm) it.struck() else it }
                .ignite(dmg, mods.burnFraction + if (stage == HeatStage.ORANGE) AbilityRules.HOOK_BURN else 0f, mods.chillSeconds)
        }
        val hits = caught.size
        val cast = state.copy(
            player = (if (isEcho) p else SkillHeat.gained(SkillHeat.folded(SkillHeat.paid(p, move), move, hits), SkillHeat.waveHeat(hits), mods.coldHeat))
                .copy(facingX = cos(angle), facingY = sin(angle), hookCd = if (isEcho) p.hookCd else readyIn(p.hookMaxCd, mods, p, enemies.any { it.hp <= 0f })),
            enemies = enemies, floatingTexts = texts, hooks = state.hooks + Hook(id++, p.x, p.y, angle, length, stage, power, caught),
            hitStopRemaining = if (hits > 0) 0.02f else 0f, shakeMagnitude = if (hits > 0) maxOf(state.shakeMagnitude, 5f) else state.shakeMagnitude, nextId = id
        )
        val salted = SaltRules.struck(cast, SaltRules.force(stage)) { c -> AbilityRules.along(p.x, p.y, angle, c.x, c.y).let { (a, b) -> a in 0f..(length + SaltRules.SIZE) && abs(b) <= AbilityRules.HOOK_HALF + SaltRules.SIZE } }
        return withEcho(salted, SkillGemId.BRINEHOOK, mods, stage, isEcho)
    }

    private fun stepHooks(state: ArenaState, dt: Float): ArenaState {
        if (state.hooks.isEmpty()) return state
        val old = state.hooks.map { it.copy(t = it.t + dt) }
        val home = old.filter { it.t >= AbilityRules.OUT + AbilityRules.HOME }
        var s = state.copy(hooks = old - home.toSet())
        val p = state.player
        for (h in home.filter { it.stage == HeatStage.WHITE && it.caught.isNotEmpty() }) {
            var id = s.nextId
            val texts = s.floatingTexts.toMutableList()
            s = s.copy(enemies = s.enemies.map { e ->
                if (e.hp <= 0f || e.under || hypot(e.x - p.x, e.y - p.y) > AbilityRules.PILE_REACH + e.type.radius) return@map e
                val dmg = DamageMath.hit(rollAttackDamage(p, 1f) * AbilityRules.PILE_POWER, more = h.power * e.shellMult())
                texts.add(ArenaFloatingText(id++, e.x, e.y - 0.1f, "$dmg", false, style = 3))
                e.copy(hp = e.hp - dmg, hitFlash = 0.2f)
            }, floatingTexts = texts, nextId = id, shakeMagnitude = maxOf(s.shakeMagnitude, 9f))
        }
        return s
    }

    fun triggerFlameWave(state: ArenaState, echo: PendingEcho? = null): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val isEcho = echo != null
        if (!isEcho && (state.player.flameCd > 0f || SkillGemId.FLAME_WAVE !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.FLAME_WAVE)
        val p = state.player
        var nextId = state.nextId
        val stage = SkillHeat.stage(p, mods, echo)
        val move = SkillHeat.move(SkillGemId.FLAME_WAVE, stage)
        val range = GemRules.FLAME_WAVE_RANGE * mods.areaMult * TreeRules.reach(state) * if (stage == HeatStage.ORANGE) SkillHeat.TONGUE_REACH else 1f
        val half = TreeRules.waveAngle(p, stage, if (stage == HeatStage.ORANGE) SkillHeat.TONGUE_ANGLE else GemRules.FLAME_WAVE_HALF_ANGLE)
        val target = aimTarget(state)
            ?.takeIf { hypot(it.x - p.x, it.y - p.y) < range * 1.5f }
        val angle = if (target != null) atan2(target.y - p.y, target.x - p.x) else atan2(p.facingY, p.facingX)
        val power = mods.more * (echo?.power ?: 1f) * TreeRules.dealt(state)
        val roasts = TreeRules.roasts(p)
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        var hits = 0
        var anyCrit = false
        fun reached(e: ArenaEnemy): Float {
            val dist = hypot(e.x - p.x, e.y - p.y)
            if (e.under || dist > range + e.type.radius) return 0f
            val off = abs(wrapAngle(atan2(e.y - p.y, e.x - p.x) - angle))
            return if (off <= half || dist < 0.12f) 1f else if (mods.backdraft && off >= PI.toFloat() - half) mods.backPower else 0f
        }
        // At white, those who burned before the wave came burst and hurt the ones beside them. Nobody is hurt by more than one.
        val pops = if (stage != HeatStage.WHITE) emptyList() else state.enemies.filter { it.burnTimer > 0f && it.hp > 0f && reached(it) > 0f }
        val enemies = state.enemies.map { e ->
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy)
            val share = reached(e)
            val pop = if (!e.under && pops.any { hypot(it.x - e.x, it.y - e.y) <= SkillHeat.POP_REACH }) SkillHeat.POP_POWER else 0f
            if (share + pop <= 0f) return@map e
            hits++
            val crit = p.bladestormTimer > 0f || Random.nextFloat() < p.critChance
            if (crit) anyCrit = true
            val dmg = DamageMath.hit(
                p.spellPower * GemRules.FLAME_WAVE_SPELL_MULT,
                more = power * (share + pop) * e.shellMult(),
                critMult = if (crit) p.critMultiplier else 1f
            )
            if (!roasts) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg", crit, style = stage.ordinal))
            val d = dist.coerceAtLeast(0.01f)
            val thrown = stage == HeatStage.RED && !MobRules.standsFirm(e)
            val push = if (thrown) SkillHeat.WAVE_PUSH else 0.5f
            e.copy(hp = if (roasts) e.hp else e.hp - dmg, hitFlash = 0.16f, knockVx = dx / d * push, knockVy = dy / d * push)
                .let { if (mods.crushes) it.crushed() else if (thrown) it.struck() else it }
                .ignite(dmg, mods.burnFraction * if (roasts) TreeRules.ROAST_BURN else 1f, mods.chillSeconds)
        }
        val kindled = TreeRules.kindling(p, state.enemies.any { it.burnTimer > 0f && it.hp > 0f && reached(it) > 0f })
        repeat(12) {
            val a = angle + (Random.nextFloat() - 0.5f) * 2f * half
            particles.add(ArenaParticle(p.x, p.y, cos(a) * range * 2f, sin(a) * range * 2f, 0.4f, 0.4f, 4.5f, ParticleColor.EMBER))
        }
        val cd = (p.flameMaxCd * mods.cooldownMult * (1f - StatRules.cooldownCut(p.stats, mods.cooled)) / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.5f).let { if (mods.readies && enemies.any { e -> e.hp <= 0f }) GemRules.SWIFT_LEAST else it }
        val cast = state.copy(
            player = (if (isEcho) p else SkillHeat.gained(SkillHeat.folded(SkillHeat.paid(p, move), move, hits), SkillHeat.waveHeat(hits) + kindled, mods.coldHeat)).copy(facingX = cos(angle), facingY = sin(angle), flameCd = if (isEcho) p.flameCd else cd),
            enemies = enemies,
            floatingTexts = texts,
            particles = particles,
            flameWaves = state.flameWaves + listOfNotNull(
                ArenaFlameWave(nextId++, p.x, p.y, angle, range, stage = stage, halfAngle = half, pops = pops.map { it.x to it.y }),
                if (mods.backdraft) ArenaFlameWave(nextId++, p.x, p.y, angle + PI.toFloat(), range, stage = stage, halfAngle = half) else null
            ),
            hitStopRemaining = if (hits == 0) 0f else if (anyCrit) 0.04f else 0.02f,
            shakeMagnitude = if (hits > 0) maxOf(state.shakeMagnitude, 7f) else state.shakeMagnitude,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.FLAME_WAVE),
            nextId = nextId
        )
        val salted = SaltRules.struck(cast, SaltRules.force(stage)) { c ->
            hypot(c.x - p.x, c.y - p.y) <= range + SaltRules.SIZE && abs(wrapAngle(atan2(c.y - p.y, c.x - p.x) - angle)) <= half
        }
        return withEcho(salted, SkillGemId.FLAME_WAVE, mods, stage, isEcho)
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
        val pickupBanner = (state.pickupBannerTimer - dt).coerceAtLeast(0f)
        val latestPickup = if (pickupBanner > 0f) state.latestPickup else null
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
        ).let { p -> p.copy(flintCd = (p.flintCd - dt).coerceAtLeast(0f), stepCd = (p.stepCd - dt).coerceAtLeast(0f)) }
        // A burst that a trait sets off when this step is done, with the heat and folds it uses
        var burstPower = if (HeatRules.whiteEnds(player, dt)) TraitRules.burstWhenWhiteEnds(player) else 0f
        val burstFrom = player
        if (HeatRules.whiteEnds(player, dt)) TreeRules.jacket(player).let { if (it > 0f) player = player.copy(hp = (player.hp + it).coerceAtMost(player.maxHp)) }
        player = TraitRules.aging(HeatRules.cooled(player, dt), dt)

        // Move player
        // On a rope: it reels him in until he is close, it runs out, or its owner falls
        player.pull?.let { r ->
            val left = r.left - dt
            val owner = state.enemies.firstOrNull { it.id == r.by && it.hp > 0f && it.staggerTimer <= 0f }
            player = player.copy(pull = if (left <= 0f || owner == null || hypot(owner.x - player.x, owner.y - player.y) < Pull.STOPS) null else r.copy(x = owner.x, y = owner.y, left = left))
        }
        val rope = player.pull
        val (vx, vy) = if (player.dashTimer <= 0f && rope != null) {
            val d = hypot(rope.x - player.x, rope.y - player.y).coerceAtLeast(0.01f)
            Pair((rope.x - player.x) / d * Pull.SPEED, (rope.y - player.y) / d * Pull.SPEED)
        } else if (player.dashTimer > 0f) {
            Pair(player.dashDirX * 2.55f * TraitRules.dashShare(player), player.dashDirY * 2.55f * TraitRules.dashShare(player))
        } else {
            val mag = hypot(moveX, moveY)
            if (mag > 0.08f) {
                val nx = moveX / mag
                val ny = moveY / mag
                player = player.copy(facingX = nx, facingY = ny)
                // A blow has weight: the feet slow down while it lands
                val striking = player.cleaveCd > 0f && player.cleaveMaxCd - player.cleaveCd < STRIKE_SECONDS
                val speedFactor = mag.coerceAtMost(1f) * player.moveSpeed * HordeRules.pace(TreeRules.row(state)) * TreeRules.pace(state) * MireRules.pace(state) * FloodRules.pace(state) * if (striking && !TraitRules.sureFooted(player)) STRIKE_PACE else 1f
                Pair(nx * speedFactor, ny * speedFactor)
            } else Pair(0f, 0f)
        }
        val walked = FloodRules.around(state, SaltRules.around(state, state.walk(player.x, player.y, player.x + vx * dt, player.y + vy * dt)))
        val (heroX, heroY) = if (player.dashTimer > 0f && TraitRules.backdraft(player)) TraitRules.heldDash(player.x, player.y, walked.first, walked.second, state.enemies) else walked
        player = player.copy(x = heroX, y = heroY)
        player = TraitRules.afterFeet(player, dt, hypot(moveX, moveY) > 0.08f || player.dashTimer > 0f || rope != null)
        val struck = TraitRules.dashHeat(player, state.enemies, state.projectiles, state.hazards)
        if (struck > 0f) player = HeatRules.heated(player, struck).copy(flintCd = TraitRules.FLINT_COOLDOWN)

        val enemies = state.enemies.toMutableList()
        if (TraitRules.drags(player)) for (i in enemies.indices) {
            // Caught ones come along at arm's length and cannot strike
            val e = enemies[i]
            if (!e.awake || MobRules.standsFirm(e) || hypot(e.x - state.player.x, e.y - state.player.y) > TraitRules.TONGS_REACH + e.type.radius) continue
            val (ex, ey) = state.walk(e.x, e.y, e.x + heroX - state.player.x, e.y + heroY - state.player.y)
            if (e.id !in state.dragged) player = HeatRules.heated(player, TraitRules.dragHeat(player))
            enemies[i] = e.copy(x = ex, y = ey).staggered(0.45f)
        }
        val dragged = if (!TraitRules.drags(player)) emptySet() else state.dragged + enemies.filter { it.staggerTimer > 0.4f && hypot(it.x - heroX, it.y - heroY) < 0.4f }.map { it.id }
        val pools = state.pools.mapNotNull { q -> (q.life - dt).takeIf { it > 0f }?.let { q.copy(life = it) } }.let { l -> l + listOfNotNull(TraitRules.coal(player, l)) }
        for (q in state.pools) for (i in enemies.indices) enemies[i].let { e ->
            if (e.awake && !e.under && hypot(e.x - q.x, e.y - q.y) <= q.r + if (q.trail) e.type.radius else 0f) enemies[i] = e.copy(hp = e.hp - q.perSecond * (1f + state.player.tree.burn) * dt * e.shellMult(), burnTimer = maxOf(e.burnTimer, 0.3f), burnTickCd = maxOf(e.burnTickCd, 0.35f))
        }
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
        if (struck > 0f) texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.16f, "+${struck.roundToInt()} heat", isCrit = true))
        val particles = state.particles.mapNotNull {
            val rem = it.life - dt
            if (rem > 0f) it.copy(x = it.x + it.vx * dt, y = it.y + it.vy * dt, life = rem) else null
        }.toMutableList()
        val loot = state.groundLoot.map { it.copy(age = it.age + dt) }.toMutableList()
        var shards = state.shards
        var livingGiven = state.livingGiven
        var hingeGiven = state.hingeGiven
        var bellGiven = state.bellGiven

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

        // Enemies think, move and strike (MobBrain)
        val mobs = MobTurn(state, player, enemies, projectiles, arcs, texts, particles, nextId, shake, MobBrain.dice)
        MobBrain.step(mobs, dt)
        player = mobs.player
        if (player.dashTimer > 0f && TraitRules.backdraft(player)) {
            val (sx, sy) = TraitRules.shutOut(player.x, player.y, enemies)
            val (wx, wy) = state.walk(player.x, player.y, sx, sy)
            player = player.copy(x = wx, y = wy)
        }
        nextId = mobs.nextId
        shake = mobs.shake
        hitStop = maxOf(hitStop, mobs.hitStop)
        mobs.sound?.let { soundEvent = it }
        mobs.banner?.let { activeBannerText = it; activeBannerTimer = 2.4f }

        // Update projectiles & collisions (Spells use Spellpower!)
        val deadEnemyIds = mutableSetOf<Long>()
        val nextProjectiles = mutableListOf<ArenaProjectile>()
        val chipped = mutableListOf<Pair<Int, Int>>()
        val flying = ArrayDeque(projectiles)
        while (flying.isNotEmpty()) {
            val p = flying.removeFirst().let { if (it.fromPlayer) ShotRules.homing(it, player) else it } ?: continue
            val flew = p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = p.life - dt)
            // Crusts of salt crack, but do not stop a shot
            val salt = if (!p.fromPlayer) null else state.crusts.firstOrNull { !it.broken && it.id !in p.salted && hypot(flew.x - it.x, flew.y - it.y) <= SaltRules.SIZE + p.radius }
            if (salt != null) chipped.add(salt.id to SaltRules.force(p.stage))
            val np = if (salt != null) flew.copy(salted = p.salted + salt.id) else flew
            if (np.life <= 0f || (state.map?.blocksShot(np.x, np.y) ?: (np.x !in -1.08f..1.08f || np.y !in -1.08f..1.08f))) {
                // A shot that comes back turns where it stood, before the wall
                if (p.fromPlayer) ShotRules.turned(p, player)?.let { nextProjectiles.add(it) }
                continue
            }

            if (np.fromPlayer) {
                val hitIds = np.hitIds.toMutableSet()
                var stopped: ArenaEnemy? = null
                val touched = enemies.indices.filter { i ->
                    val e = enemies[i]
                    e.id !in hitIds && !e.under && e.id !in deadEnemyIds && hypot(np.x - e.x, np.y - e.y) <= e.type.radius + np.radius
                }.sortedBy { hypot(np.x - enemies[it].x, np.y - enemies[it].y) }
                for (idx in touched) {
                    val e = enemies[idx]
                    // Only a shot that goes straight through can hit more than one here
                    if (stopped == null) {
                        hitIds.add(e.id)
                        if (!np.pierce || np.jumps > 0) stopped = e
                        val isCrit = player.bladestormTimer > 0f || Random.nextFloat() < player.critChance
                        val dmg = DamageMath.hit(np.damage, more = e.shellMult() * if (np.hitIds.isEmpty() && hitIds.size == 1) TreeRules.firstHit(player, np.stage) else 1f, critMult = if (isCrit) player.critMultiplier else 1f)
                        val chilled = if (hasFrostHeart) LootBalanceConfig.FROST_CHILL_DURATION else e.chillTimer
                        enemies[idx] = e.copy(
                            hp = e.hp - dmg,
                            hitFlash = 0.14f,
                            chillTimer = chilled,
                            knockVx = np.vx * 0.20f,
                            knockVy = np.vy * 0.20f
                        ).ignite(dmg, np.burnFraction, np.chill)
                        texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.08f, if (isCrit) "$dmg!" else "$dmg", isCrit, style = np.stage.ordinal))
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
                        if (np.crushes) enemies[idx] = enemies[idx].crushed()
                        if (enemies[idx].hp <= 0f) {
                            deadEnemyIds.add(e.id)
                            if (np.readies) player = player.copy(boltCd = minOf(player.boltCd, GemRules.SWIFT_LEAST))
                        }
                        if (np.splash > 0f) arcs.add(ArenaSlashArc(nextId++, e.x, e.y, 0f, np.splash, 0.25f, 0.25f, isNova = true, colorKey = ParticleColor.CYAN, stage = np.stage))
                        var warmed = 1
                        if (np.splash > 0f) for (j in enemies.indices) {
                            val o = enemies[j]
                            if (j == idx || o.id in deadEnemyIds || !o.awake || o.under || hypot(o.x - e.x, o.y - e.y) > np.splash + o.type.radius * 0.5f) continue
                            val part = DamageMath.hit(np.damage, more = SkillHeat.SPLASH_POWER * o.shellMult())
                            if (np.heat > 0f && ++warmed <= SkillHeat.HITS_THAT_HEAT) player = SkillHeat.gained(player, np.heat, np.coldHeat)
                            enemies[j] = o.copy(hp = o.hp - part, hitFlash = 0.14f).ignite(part, np.burnFraction, np.chill)
                            texts.add(ArenaFloatingText(nextId++, o.x, o.y - 0.08f, "$part", false, style = np.stage.ordinal))
                            if (enemies[j].hp <= 0f) deadEnemyIds.add(o.id)
                        }
                        if (np.folds && hitIds.size == np.hitIds.size + 1) player = SkillHeat.folded(player, SkillHeat.move(SkillGemId.BOLT, HeatStage.WHITE), 1)
                        if (hitIds.size == 1 && np.toll > 0f) player = SkillHeat.gained(player, np.toll, np.coldHeat)
                        if (np.heat > 0f && hitIds.size <= SkillHeat.HITS_THAT_HEAT) player = SkillHeat.gained(player, np.heat, np.coldHeat)
                    }
                }
                val at = stopped
                val flown = np.copy(hitIds = hitIds, folds = np.folds && touched.isEmpty())
                if (at == null) nextProjectiles.add(flown)
                else ShotRules.afterHit(flown, at, enemies, player).forEach { nextProjectiles.add(if (it.piece) it.copy(id = nextId++) else it) }
            } else {
                if (hypot(np.x - player.x, np.y - player.y) <= 0.085f + np.radius) {
                    if (player.invulnTimer <= 0f) {
                        val dmg = (np.damage * TreeRules.takes(player)).roundToInt()
                        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.42f, heat = if (TreeRules.keepsHeat(player)) player.heat else (player.heat - HeatRules.STOLEN_BY_SPELL).coerceAtLeast(0f))
                        shake = maxOf(shake, 6f)
                        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
                    }
                    continue
                }
                nextProjectiles.add(np)
            }
        }

        mobs.nextId = nextId
        MobBrain.deaths(mobs, deadEnemyIds)
        nextId = mobs.nextId

        // Handle defeated enemies + XP + loot drops
        var survivingEnemies = mutableListOf<ArenaEnemy>()
        val white = HordeRules.bursts(state.player)
        val fallen = mutableListOf<ArenaEnemy>()
        for (e in enemies) {
            if (e.hp <= 0f || e.id in deadEnemyIds) {
                kills++
                comboCount++
                if (TreeRules.rowReadiesDash(player, comboCount - 1, comboCount)) player = player.copy(dashCd = 0f)
                comboTimer = HordeRules.ROW_SECONDS
                if (white) fallen.add(e)
                val comboMult = if (comboCount <= 1) 1f else (1f + (comboCount - 1) * 0.1f).coerceAtMost(2.5f)
                val basePts = if (e.type == ArenaEnemyType.BOSS) 1000 else 100 + wave * 25
                score += (basePts * comboMult).roundToInt()
                player = player.copy(xp = player.xp + e.type.xpReward * ActOneRules.KILL_XP_MULT * e.worth)
                // What a leech has drunk comes back at once
                if (e.drunk > 0f) player = HeatRules.heated(player, e.drunk)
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

                val pairs = listOfNotNull(
                    if (e.carrier) CARRIER_PAIR else null,
                    if (e.type == ArenaEnemyType.BOSS && state.actRun != null) WARDEN_PAIR else null
                )
                for (pair in pairs) {
                    // Each boss gives his Living item once in a save, and none of them uses up another's.
                    val hinge = Hinge.isIt(e)
                    val mother = Mother.isIt(e)
                    val living = pair == WARDEN_PAIR && if (hinge) !hingeGiven else if (mother) !bellGiven else !livingGiven
                    if (living) { if (hinge) hingeGiven = true else if (mother) bellGiven = true else livingGiven = true }
                    val spots = LootRules.beamSpots(e.x, e.y) { x, y -> state.walk(e.x, e.y, x, y) }
                    val fine = state.actRun?.firing?.prize == FiringPrize.FINE_STEEL
                    LootRules.pair(state.foundTraits, living, act = LootRules.act(state.actRun, state.act), tier = LootRules.tier(LootRules.act(state.actRun, state.act))).map { if (fine) it.copy(quality = maxOf(it.quality, ItemRules.MAX_QUALITY)) else it }.zip(spots).forEach { (item, at) ->
                        loot.add(ArenaGroundLoot(nextId++, at.first, at.second, item = item, pair = pair))
                    }
                    soundEvent = ArenaSoundEvent(nextId++, if (living) RarityTier.MYTHIC else RarityTier.UNIQUE)
                }
                val pile = LootRules.pile(e)
                if (pile > 0) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, shards = pile))
                if (e.gem != null) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, gem = e.gem, gemKind = e.gemKind))
                if (e.stone != null) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, stone = e.stone))
                if (e.ability != null) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, ability = e.ability))
                if (e.surprise) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, item = LootRules.surprise(act = LootRules.act(state.actRun, state.act), tier = LootRules.tier(LootRules.act(state.actRun, state.act)))))
                if (e.steel) loot.add(ArenaGroundLoot(nextId++, e.x, e.y, item = LootRules.steelDrop(state, loot)))
                if (e.gem != null || e.surprise) soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE)
            } else {
                survivingEnemies.add(e)
            }
        }

        if (fallen.isNotEmpty()) {
            survivingEnemies = HordeRules.chain(survivingEnemies, fallen, TraitRules.burstReach(state.player)).toMutableList()
            fallen.take(5).forEach { arcs.add(ArenaSlashArc(nextId++, it.x, it.y, 0f, HordeRules.BURST_REACH, 0.22f, 0.22f, isNova = true, colorKey = ParticleColor.EMBER)) }
        }

        // Loose loot close to the hero slides to him. Beams wait for a choice.
        val remainingLoot = loot.map { drop ->
            val d = hypot(player.x - drop.x, player.y - drop.y)
            if (drop.beam || d >= 0.35f || drop.age <= 0.35f) return@map drop
            val pull = (1.25f * dt / d.coerceAtLeast(0.01f)).coerceAtMost(1f)
            drop.copy(x = drop.x + (player.x - drop.x) * pull, y = drop.y + (player.y - drop.y) * pull)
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
                val found = LootRules.CHEST_SHARDS
                shards += found
                texts.add(ArenaFloatingText(nextId++, chest.x, chest.y - 0.1f, "+$found shards", isCrit = false, isHeal = true, life = 1.2f, maxLife = 1.2f))
                soundEvent = ArenaSoundEvent(nextId++, RarityTier.UNIQUE)
                chest.copy(opened = true)
            }
        }

        // Leech: life comes back while blows land
        val landing = if (enemies.any { it.awake && it.hitFlash > 0.1f } || kills > state.kills) StatRules.LEECH_SECONDS else (player.leechTimer - dt).coerceAtLeast(0f)
        player = player.copy(leechTimer = landing, hp = if (landing > 0f && player.hp > 0f) (player.hp + player.maxHp * StatRules.leech(player.stats) * dt).coerceAtMost(player.maxHp) else player.hp)

        val wasHurt = player.hurtFlash > state.player.hurtFlash
        if (wasHurt) burstPower = maxOf(burstPower, TraitRules.burstWhenHit(burstFrom))
        if (wasHurt) player = player.copy(sinceHurt = 0f, hold = 0f)
        if (kills > state.kills) player = player.copy(sinceKill = 0f)
        // Folds that go into a burst are used, not lost
        // A heavy blow shakes out every fold, any other takes one
        val foldsBefore = player.folds
        if (wasHurt && player.folds > 0 && (burstPower > 0f || TraitRules.crowned(player) || !TraitRules.keepsFolds(player))) player = player.copy(folds = if (burstPower > 0f || TraitRules.crowned(player)) 0 else if (mobs.heavyHit || FiringFlaw.BRITTLE_STEEL in player.flaws) TreeRules.foldsAfterHeavy(player) else player.folds - 1, foldsLost = player.foldsLost + if (burstPower > 0f) 0 else 1)

        val wave2 = if (burstPower > 0f) 0f else TraitRules.bellows(player) * (foldsBefore - player.folds)
        if (wave2 > 0f) {
            arcs.add(ArenaSlashArc(nextId++, player.x, player.y, 0f, TraitRules.BELLOWS_REACH, 0.3f, 0.3f, isNova = true, colorKey = ParticleColor.GOLD))
            survivingEnemies = survivingEnemies.map { e ->
                val d = hypot(e.x - player.x, e.y - player.y).coerceAtLeast(0.01f)
                if (!e.awake || e.under || d > TraitRules.BELLOWS_REACH) e
                else e.copy(hp = e.hp - player.heroDamage * wave2 * e.shellMult(), hitFlash = 0.2f, knockVx = (e.x - player.x) / d * 1.6f, knockVy = (e.y - player.y) / d * 1.6f).struck()
            }.toMutableList()
        }

        val next = state.copy(
            pools = pools,
            hotPools = if (state.hotPools.none { it.dry > 0f }) state.hotPools else state.hotPools.map { if (it.dry > 0f) it.copy(dry = (it.dry - dt).coerceAtLeast(0f)) else it },
            dragged = dragged,
            player = player,
            enemies = survivingEnemies,
            projectiles = nextProjectiles,
            slashArcs = arcs,
            lightningArcs = lightnings,
            voidRifts = rifts,
            groundLoot = remainingLoot,
            floatingTexts = texts,
            particles = particles,
            livingGiven = livingGiven,
            hingeGiven = hingeGiven,
            bellGiven = bellGiven,
            chests = chests,
            clearedRooms = clearedRooms,
            attackGap = mobs.attackGap,
            hazards = mobs.hazards,
            walls = mobs.walls,
            bellRings = mobs.bellRings,
            links = mobs.links,
            floorBurnCd = mobs.floorBurnCd,
            heroTrack = mobs.track,
            shards = shards,
            wave = wave,
            waveBannerTimer = waveBanner,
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
        ).let { s ->
            var out = s
            if (mobs.rammed.isNotEmpty()) out = SaltRules.struck(out, SaltRules.TOUGH) { it.id in mobs.rammed }
            if (mobs.bells.isNotEmpty()) out = ChainRules.tolled(FoundryRules.tolled(out, mobs.bells), mobs.bells)
            for ((id, force) in chipped) out = SaltRules.struck(out, force) { it.id == id }
            out
        }
        if (next.player.hp <= 0f) return next.copy(phase = ArenaPhase.DEFEAT)
        val levelled = gainLevels(walkOverLoot(next))
        if (next.map != null && next.map.finalRoom in clearedRooms) return finishZone(levelled)
        if (burstPower <= 0f) return levelled
        // The burst uses the heat from before this step: white heat has just ended, or a spell has stolen some
        return burst(levelled.copy(player = levelled.player.copy(heat = burstFrom.heat, folds = burstFrom.folds)), burstPower, auto = true)
    }

    private fun walkOverLoot(state: ArenaState): ArenaState {
        val p = state.player
        val drops = state.groundLoot.filter {
            !it.beam && it.age >= LootRules.PICK_UP_AFTER && hypot(p.x - it.x, p.y - it.y) < LootRules.PICK_UP_RANGE
        }
        if (drops.isEmpty()) return state
        var nextId = state.nextId
        val best = drops.maxByOrNull { it.rarity }!!
        val burst = if (best.rarity == RarityTier.COMMON) emptyList() else List(8) {
            val a = it * (2f * PI.toFloat() / 8f)
            ArenaParticle(best.x, best.y, cos(a) * 0.45f, sin(a) * 0.45f, 0.30f, 0.30f, 3.8f, ParticleColor.GOLD)
        }
        val texts = drops.map {
            ArenaFloatingText(
                id = nextId++, x = it.x, y = it.y - 0.1f, text = if (it.shards > 0) "+${it.shards}" else "+ ${it.name}",
                isCrit = false, isLoot = true, lootRarity = it.rarity, life = 1.35f, maxLife = 1.35f
            )
        }
        val item = drops.mapNotNull { it.item }.lastOrNull()
        return LootRules.pickUp(state, drops).copy(
            player = TraitRules.shardsHeal(p, drops.count { it.shards > 0 }),
            floatingTexts = state.floatingTexts + texts,
            particles = state.particles + burst,
            latestPickup = item ?: state.latestPickup,
            pickupBannerTimer = if (item != null) 2.8f else state.pickupBannerTimer,
            soundEvent = ArenaSoundEvent(nextId++, best.rarity),
            nextId = nextId
        )
    }

    /** Turns experience into levels. Used for kills and for quest rewards. */
    private fun gainLevels(state: ArenaState): ArenaState {
        var next = state
        while (next.player.level < MAX_LEVEL && next.player.xp >= next.player.xpToNext) next = levelUp(next)
        return next
    }

    /** One level, and the only place where it happens: higher numbers, some health back and a short event. */
    private fun levelUp(state: ArenaState): ArenaState {
        val level = state.player.level + 1
        val p = state.player.copy(
            level = level,
            xp = state.player.xp - state.player.xpToNext,
            xpToNext = ArenaState.xpForNext(level)
        ).withGear(state.equipped)
        return state.copy(
            player = p.copy(hp = (p.hp + p.maxHp * LEVEL_UP_HEAL).coerceAtMost(p.maxHp)),
            enemyLevel = if (state.actRun?.firing != null) state.enemyLevel else state.actRun?.zone?.enemyLevel(level) ?: level,
            levelUps = state.levelUps + 1,
            soundEvent = ArenaSoundEvent(state.nextId, RarityTier.UNIQUE, CombatSfx.LEVEL_UP),
            activeBannerText = "LEVEL $level",
            activeBannerTimer = 1.6f,
            nextId = state.nextId + 1
        )
    }

    /** The last room is empty. Loose loot comes along, and beams wait on the end screen. */
    private fun finishZone(at: ArenaState): ArenaState {
        // Someone who ran past the enemy with the support gem still gets it
        val missed = at.enemies.filter { it.gem != null }.map { ArenaGroundLoot(0L, 0f, 0f, gem = it.gem, gemKind = it.gemKind) } + at.enemies.mapNotNull { it.stone }.map { ArenaGroundLoot(0L, 0f, 0f, stone = it) } + at.enemies.mapNotNull { it.ability }.map { ArenaGroundLoot(0L, 0f, 0f, ability = it) }
        val state = LootRules.pickUp(at, at.groundLoot.filter { !it.beam } + missed)
        val run = state.actRun?.let { it.copy(waveIndex = it.zone.waves.size, killed = emptyMap()) }
        val firing = run?.firing
        val firstClear = run != null && firing == null && run.zone !in state.act.clearedZones
        val result = run?.let { if (firing != null) ActOneResult(state.act, ActReward(shards = FiringRules.shards(firing))) else ActOneRules.recordZoneClear(state.act, it) }
        val act = FavourRules.arrived(state, result?.progress ?: state.act)
        val far = LootRules.act(run, state.act)
        val dry = if (far > 1) state.dry + 1 else state.dry
        val great = dry >= LootRules.GREAT_EVERY
        return state.copy(
            phase = ArenaPhase.VICTORY,
            groundLoot = emptyList(),
            dry = if (great) 0 else dry,
            choice = LootRules.beams(state.groundLoot) + (if (great) LootRules.greatPair(state.foundTraits, far, GREAT_PAIR) else emptyList()) + if (firing?.prize == FiringPrize.LIVING) FiringRules.livingPair(state.foundTraits, far) else emptyList(),
            firing = if (firing != null) FiringRules.won(state.firing, firing, act) else FiringRules.ready(state.firing, act),
            stock = ShopRules.stock(state.player.level, state.foundTraits, state.equipped, act = LootRules.campaign(act)),
            act = act,
            actRun = run,
            actReward = result?.reward,
            shards = state.shards + (result?.reward?.shards ?: 0),
            whetstones = state.whetstones + if (firstClear && run?.zone == ActOneZone.OLD_MINE) 1 else 0,
            marks = state.marks + if (firstClear && run?.zone == ActOneZone.BURNED_VILLAGE) 1 else 0,
            soundEvent = ArenaSoundEvent(state.nextId, RarityTier.MYTHIC, CombatSfx.VICTORY),
            nextId = state.nextId + 1
        )
    }

    fun triggerCleave(state: ArenaState, echo: PendingEcho? = null): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val isEcho = echo != null
        if (!isEcho && (state.player.cleaveCd > 0f || SkillGemId.CLEAVE !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.CLEAVE)
        val heat = SkillHeat.stage(state.player, mods, echo)
        val around = heat == HeatStage.WHITE || TreeRules.mill(state.player)
        val swing = TraitRules.swing(state.player)
        val power = mods.more * HeatRules.swingPower(state.player, heat) * swing.more * (echo?.power ?: 1f) * TreeRules.dealt(state) * TreeRules.cleavePower(state.player)
        val reach = state.player.cleaveRange * mods.areaMult * heat.swingReach * TreeRules.reach(state) * TreeRules.cleaveReach(state.player)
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
            // Nobody to strike: a crust of salt within reach will do
            val salt = state.crusts.filter { !it.broken && hypot(it.x - p.x, it.y - p.y) <= reach + SaltRules.SIZE }.minByOrNull { hypot(it.x - p.x, it.y - p.y) }
            val d = if (salt == null) 0f else hypot(salt.x - p.x, salt.y - p.y)
            aimX = if (salt != null && d > 0.01f) (salt.x - p.x) / d else p.facingX
            aimY = if (salt != null && d > 0.01f) (salt.y - p.y) / d else p.facingY
        }
        val aimAngle = atan2(aimY, aimX)

        val enemies = state.enemies.toMutableList()
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        val lightnings = state.lightningArcs.toMutableList()
        val rifts = state.voidRifts.toMutableList()
        var hitCount = 0
        val bite = TraitRules.bites(p, state.enemies.count { it.hp > 0f && !it.under && hypot(it.x - p.x, it.y - p.y).let { d -> d <= reach + it.type.radius && (around || d < 0.16f || abs(wrapAngle(atan2(it.y - p.y, it.x - p.x) - aimAngle)) <= 1.25f) } })
        var anyCrit = false
        var bannerText = state.activeBannerText
        var bannerTimer = state.activeBannerTimer
        var triggeredBladestorm = false

        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.under) continue
            val dx = e.x - p.x
            val dy = e.y - p.y
            val dist = hypot(dx, dy)
            if (dist <= reach + e.type.radius) {
                val eAngle = atan2(dy, dx)
                val diff = abs(wrapAngle(eAngle - aimAngle))
                val front = around || diff <= 1.25f || dist < 0.16f
                if (front || (mods.backdraft && diff >= PI.toFloat() - 1.25f)) {
                    hitCount++
                    val isCrit = p.bladestormTimer > 0f || (swing.alwaysCrits && !isEcho) || Random.nextFloat() < p.critChance
                    if (isCrit) anyCrit = true
                    val raw = rollAttackDamage(p, lowHpMult)
                    val dmg = DamageMath.hit(raw, more = power * bite * (if (front) 1f else mods.backPower) * e.shellMult() * TreeRules.close(p, heat, dist), critMult = if (isCrit) p.critMultiplier else 1f)
                    val kx = if (dist > 0.01f) dx / dist else aimX
                    val ky = if (dist > 0.01f) dy / dist else aimY
                    val push = when {
                        heat != HeatStage.RED || MobRules.standsFirm(e) -> 0.65f
                        dist > SkillHeat.PULL_STOPS -> -SkillHeat.PULL
                        else -> 0f
                    }
                    enemies[i] = e.copy(
                        hp = e.hp - dmg,
                        hitFlash = 0.16f,
                        knockVx = kx * push,
                        knockVy = ky * push
                    ).let { if (mods.crushes) it.crushed() else if (swing.knocksBrutes && !isEcho) it.knocked() else it.struck() }.ignite(dmg, mods.burnFraction + heat.burn, mods.chillSeconds)
                    texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (isCrit) "CRIT $dmg!" else "$dmg", isCrit, style = heat.ordinal))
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

        fun chips(c: com.example.data.models.SaltCrust): Boolean =
            hypot(c.x - p.x, c.y - p.y) <= reach + SaltRules.SIZE && (around || abs(wrapAngle(atan2(c.y - p.y, c.x - p.x) - aimAngle)) <= 1.25f)
        // Salt warms the blade like one enemy would
        val warmed = if (hitCount == 0 && state.crusts.any { !it.broken && chips(it) }) 1 else hitCount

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
            },
            stage = heat,
            full = around,
            again = isEcho
        ).let { arc -> if (mods.backdraft && !around) listOf(arc, arc.copy(id = nextId++, angleRad = aimAngle + PI.toFloat())) else listOf(arc) }

        if (TreeRules.drags(p, hitCount)) for (i in enemies.indices) {
            val e = enemies[i]
            val d = hypot(e.x - p.x, e.y - p.y)
            if (e.hitFlash < 0.16f || d <= SkillHeat.PULL_STOPS || MobRules.standsFirm(e)) continue
            enemies[i] = e.copy(knockVx = (p.x - e.x) / d * TreeRules.HEEL_PULL, knockVy = (p.y - e.y) / d * TreeRules.HEEL_PULL)
        }

        // Haste directly accelerates attack speed!
        val effectiveCd = (p.cleaveMaxCd * mods.cooldownMult * swing.cooldown / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.14f).let { if (mods.readies && enemies.any { e -> e.hp <= 0f }) minOf(it, GemRules.SWIFT_LEAST) else it }

        val cast = state.copy(
            player = (if (isEcho) p else HeatRules.heated(TraitRules.talons(TreeRules.afterCleave(HeatRules.folded(TraitRules.afterSwing(p, hitCount), hitCount), hitCount), heat, hitCount), HeatRules.gain(warmed) * swing.heat)).copy(facingX = aimX, facingY = aimY, cleaveCd = if (isEcho) p.cleaveCd else effectiveCd),
            enemies = enemies,
            slashArcs = arcs,
            lightningArcs = lightnings,
            voidRifts = rifts,
            floatingTexts = texts,
            particles = particles,
            hitStopRemaining = if (triggeredBladestorm || anyCrit) 0.046f else if (warmed > 0) 0.020f else 0f,
            shakeMagnitude = if (triggeredBladestorm) 14f else if (anyCrit) maxOf(state.shakeMagnitude, 10f) else if (hitCount > 0) maxOf(state.shakeMagnitude, 5f) else state.shakeMagnitude,
            soundEvent = if (triggeredBladestorm) ArenaSoundEvent(nextId++, RarityTier.MYTHIC, CombatSfx.BLADESTORM)
            else if (anyCrit) ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.CRIT)
            else ArenaSoundEvent(nextId++, RarityTier.COMMON, CombatSfx.CLEAVE),
            activeBannerText = bannerText,
            activeBannerTimer = bannerTimer,
            nextId = nextId
        )
        return withEcho(SaltRules.struck(cast, SaltRules.force(heat), hit = ::chips), SkillGemId.CLEAVE, mods, heat, isEcho)
    }

    private fun ArenaEnemy.shellMult(): Float = (if (shell) HeatRules.SHELL_TAKES else 1f) * takes

    /** A swing knocks light enemies out of their blow. Slag and the Warden do not care. */
    private fun ArenaEnemy.struck(): ArenaEnemy =
        // An arm lifted to ring the bell is always stopped
        if (MobRules.standsFirm(this) || staggerGuard > 0f && move != MobMove.TOLL) this
        else staggered(HeatRules.HIT_STAGGER).copy(staggerGuard = HeatRules.STAGGER_GUARD)

    /** Force: shell, shield and rank do not help. Only the Warden stands. */
    private fun ArenaEnemy.crushed(): ArenaEnemy =
        if (type == ArenaEnemyType.BOSS || staggerGuard > 0f) this
        else staggered(GemRules.FORCE_STAGGER).copy(staggerGuard = HeatRules.STAGGER_GUARD)

    /** The Living sledge stops brutes too, shell or not. */
    private fun ArenaEnemy.knocked(): ArenaEnemy =
        if (type != ArenaEnemyType.BRUTE || staggerGuard > 0f) struck()
        else staggered(TraitRules.SLEDGE_KNOCK).copy(staggerGuard = HeatRules.STAGGER_GUARD)

    private fun ArenaEnemy.staggered(seconds: Float): ArenaEnemy = copy(
        staggerTimer = maxOf(staggerTimer, seconds),
        telegraphTimer = 0f,
        attackCd = maxOf(attackCd, if (telegraphTimer > 0f) 0.7f else 0f)
    )

    /** Quench: all heat leaves the weapon in one burst. */
    fun triggerQuench(state: ArenaState): ArenaState {
        val storm = state.player.storm
        return when {
            state.phase != ArenaPhase.PLAYING -> state
            // The second press lets it go early. What has not burned yet stays in the blade.
            storm != null -> if (StormRules.canStop(storm)) endStorm(state) else state
            !HeatRules.canQuench(state.player) -> state
            // Any quench snaps the rope
            else -> FavourRules.watch(state, SkillHeat.afterglow(state, if (state.gems.form == QuenchForm.BLADESTORM) startStorm(state) else burst(state)).let { it.copy(player = it.player.copy(pull = null)) })
        }
    }

    // --- Bladestorm ---

    private fun startStorm(state: ArenaState): ArenaState {
        val p = state.player
        val stage = TraitRules.quenchStage(p)
        val (cx, cy) = TraitRules.quenchCenter(p, state.enemies)
        val thrown = TraitRules.throwsQuench(p)
        val time = StormRules.seconds(stage)
        val storm = Storm(
            stage, time, time, TraitRules.quenchRadius(p) * state.gems.formMods().areaMult * FloodRules.reach(state),
            HeatRules.quenchPower(p) * StormRules.WHOLE / StormRules.cuts(stage), from = p.heat, floor = 0f,
            tick = StormRules.TICK, x = if (thrown) cx else null, y = if (thrown) cy else null
        )
        val shells = state.enemies.count { it.shell }
        val cut = stormCut(state.copy(player = p.copy(storm = storm)))
        val after = TreeRules.afterQuench(TraitRules.afterQuench(p, stage, false), stage, cut.enemies.count { it.shell } < shells, false)
        return cut.copy(
            pools = cut.pools + listOfNotNull(TraitRules.pool(p, stage, cx, cy)),
            player = after.copy(heat = p.heat, heatIdle = 0f, whiteTimer = 0f, folds = 0, lastFolds = p.folds, quenches = p.quenches + 1, lastQuench = stage,
                storm = cut.player.storm?.copy(floor = after.heat)),
            shakeMagnitude = maxOf(cut.shakeMagnitude, 3f * stage.ordinal),
            soundEvent = ArenaSoundEvent(cut.nextId, RarityTier.RARE, CombatSfx.FROST_NOVA),
            nextId = cut.nextId + 1
        )
    }

    private fun stepStorm(state: ArenaState, dt: Float): ArenaState {
        val storm = state.player.storm ?: return state
        val left = storm.left - dt
        if (left <= 0f) return endStorm(state.copy(player = state.player.copy(storm = storm.copy(left = 0f))))
        val tick = storm.tick - dt
        val s = state.copy(player = state.player.copy(storm = storm.copy(left = left, tick = if (tick > 0f) tick else tick + StormRules.TICK)))
        return if (tick > 0f) s else stormCut(s)
    }

    private fun endStorm(state: ArenaState): ArenaState {
        val p = state.player
        val storm = p.storm ?: return state
        return state.copy(player = p.copy(storm = null, heat = storm.heat, heatIdle = 0f, whiteTimer = 0f, quenchCd = HeatRules.QUENCH_COOLDOWN, stormRest = (storm.total - storm.left) * StormRules.REST, dashCd = if (HeatRules.readiesDash(p, storm.stage)) 0f else p.dashCd))
    }

    private fun countFelled(was: ArenaState, now: ArenaState): ArenaState {
        val storm = now.player.storm ?: return now
        val left = now.enemies.filter { it.hp > 0f }.map { it.id }.toSet()
        val n = was.enemies.count { it.hp > 0f && it.id !in left }
        return if (n == 0) now else now.copy(player = now.player.copy(storm = storm.copy(felled = storm.felled + n)))
    }

    /** One turn of the blades. The first cut on each enemy is the one that stuns, cracks and shoves. */
    private fun stormCut(state: ArenaState): ArenaState {
        val p = state.player
        val storm = p.storm ?: return state
        val stage = storm.stage
        val mods = state.gems.formMods()
        val cx = storm.x ?: p.x
        val cy = storm.y ?: p.y
        fun inside(e: ArenaEnemy) = e.awake && e.hp > 0f && hypot(e.x - cx, e.y - cy) <= storm.radius + e.type.radius
        val caught = state.enemies.count(::inside)
        val treePower = TreeRules.quenchPower(p, stage, caught) * TreeRules.dealt(state) * TraitRules.ledger(p, stage, caught)
        val push = (if (stage == HeatStage.RED && TraitRules.hooks(p)) -TraitRules.HOOK_PULL else TreeRules.quenchPush(p, stage, if (stage == HeatStage.RED) 2.4f else 0f)) * StormRules.PUSH
        val crit = Random.nextFloat() < p.critChance
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val enemies = state.enemies.map { e0 ->
            if (!inside(e0)) return@map e0
            val e = MobRules.risen(e0)
            val first = e.id !in storm.touched
            val dx = e.x - cx
            val dy = e.y - cy
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val cracks = e.shell && stage >= HeatStage.ORANGE
            val shell = if (cracks) e.takes * TreeRules.crackPower(p, stage) else e.shellMult()
            val dmg = if (treePower <= 0f) 0 else DamageMath.hit(rollAttackDamage(p, 1f), increased = p.quenchBonus, more = StatRules.quenchEdge(p.stats) * storm.power * treePower * shell, critMult = if (crit) p.critMultiplier else 1f)
            if (dmg > 0) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg", crit, life = 0.55f, maxLife = 0.55f, style = 4))
            if (cracks) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.2f, "CRACKED", true, life = 1.1f, maxLife = 1.1f))
            val shoved = push != 0f && !MobRules.standsFirm(e) && (push > 0f || dist > SkillHeat.PULL_STOPS)
            val hit = e.copy(hp = e.hp - dmg, hitFlash = 0.12f, shell = e.shell && !cracks,
                knockVx = if (shoved) dx / dist * push else e.knockVx, knockVy = if (shoved) dy / dist * push else e.knockVy)
            when {
                cracks && e.type == ArenaEnemyType.BOSS -> hit.staggered(Hinge.DOWN).copy(staggerGuard = 6f)
                e.type == ArenaEnemyType.BOSS -> if (first && stage == HeatStage.WHITE && e.staggerGuard <= 0f) hit.staggered(stage.stagger).copy(staggerGuard = 6f) else hit
                cracks -> hit.staggered(HeatRules.CRACK_STAGGER)
                e.shell -> if (mods.crushes) hit.crushed() else hit
                first -> hit.staggered(stage.stagger)
                mods.crushes -> hit.crushed()
                else -> hit.struck()
            }.let { if (first) MobRules.quenched(it) else it }.scorched(dmg, mods)
        }
        // Red is the shield: blades knock shots out of the air
        val shots = if (stage != HeatStage.RED) state.projectiles else state.projectiles.filter { it.fromPlayer || hypot(it.x - cx, it.y - cy) > storm.radius }
        return state.copy(
            enemies = enemies, projectiles = shots, floatingTexts = texts, nextId = nextId,
            player = p.copy(storm = storm.copy(touched = storm.touched + state.enemies.filter(::inside).map { it.id }))
        ).let { quenchedFloor(it, p, cx, cy, storm.radius, storm.power * StormRules.cuts(stage) / StormRules.WHOLE, stage) }
    }

    /** What a quench does to the floor of the Salt Stair: crusts break, and hot pools go up in steam that boils everybody around them. */
    private fun quenchedFloor(state: ArenaState, p: ArenaPlayer, cx: Float, cy: Float, radius: Float, power: Float, stage: HeatStage): ArenaState {
        val (firm, held) = MireRules.baked(state, stage, cx, cy, radius)
        val caught = if (held.isEmpty()) firm else firm.copy(enemies = firm.enemies.map { if (it.id in held && it.type != ArenaEnemyType.BOSS) it.staggered(MireRules.BAKED) else it })
        val out = SaltRules.struck(FloodRules.struck(caught, FloodRules.TURNS) { x, y -> hypot(x - cx, y - cy) <= radius }, SaltRules.quenchForce(stage)) { hypot(it.x - cx, it.y - cy) <= radius + SaltRules.SIZE }
        val up = out.hotPools.filter { it.dry <= 0f && hypot(it.x - cx, it.y - cy) <= radius }
        val bronze = FoundryRules.ripe(out, cx, cy, radius)
        if (up.isEmpty() && bronze.isEmpty()) return out
        val area = state.gems.formMods().areaMult
        val reach = SaltRules.STEAM_REACH * area
        var nextId = out.nextId
        val texts = out.floatingTexts.toMutableList()
        val enemies = out.enemies.map { e0 ->
            val near = up.count { hypot(it.x - e0.x, it.y - e0.y) <= reach + e0.type.radius }
            // A channel bursts along its whole length, but nobody is hit by more than one
            val lane = if (bronze.any { FoundryRules.inside(it, e0.x, e0.y, FoundryRules.BURST * area + e0.type.radius) }) 1 else 0
            if (near + lane == 0 || !e0.awake || e0.hp <= 0f) return@map e0
            val e = MobRules.risen(e0)
            val cracks = e.shell && stage >= HeatStage.ORANGE
            val dmg = DamageMath.hit(
                rollAttackDamage(p, 1f), increased = p.quenchBonus,
                more = StatRules.quenchEdge(p.stats) * power * (SaltRules.STEAM_SHARE * near + FoundryRules.BURST_SHARE * lane) * if (cracks) e.takes else e.shellMult()
            )
            texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.16f, "$dmg", isCrit = false, style = 5))
            val hit = e.copy(hp = e.hp - dmg, hitFlash = 0.2f, shell = e.shell && !cracks)
            when {
                cracks && e.type == ArenaEnemyType.BOSS -> hit.staggered(Hinge.DOWN).copy(staggerGuard = 6f)
                e.type == ArenaEnemyType.BOSS -> hit
                cracks -> hit.staggered(HeatRules.CRACK_STAGGER)
                e.shell -> hit
                else -> hit.staggered(SaltRules.SCALD)
            }
        }
        val dried = up.map { it.id }.toSet()
        return FoundryRules.hardened(out, bronze).copy(
            enemies = enemies, floatingTexts = texts, shakeMagnitude = maxOf(out.shakeMagnitude, 9f),
            slashArcs = out.slashArcs + up.map { ArenaSlashArc(nextId++, it.x, it.y, 0f, reach, 0.4f, 0.4f, isNova = true, colorKey = ParticleColor.FROST) },
            hotPools = out.hotPools.map { if (it.id in dried) it.copy(dry = SaltRules.DRY) else it }, nextId = nextId
        )
    }

    /** Kindle and Chill in a storm. Its cuts are many and small, so their burns add up instead of taking turns. */
    private fun ArenaEnemy.scorched(damage: Int, mods: SkillMods): ArenaEnemy {
        val cold = if (mods.chill) copy(chillTimer = maxOf(chillTimer, mods.chillSeconds)) else this
        if (mods.burnFraction <= 0f || damage <= 0) return cold
        val burning = burnTimer > 0f
        return cold.copy(
            burnTimer = GemRules.BURN_SECONDS,
            burnPerSecond = (if (burning) burnPerSecond else 0f) + damage * mods.burnFraction * StormRules.BURN / GemRules.BURN_SECONDS,
            burnTickCd = if (burning) burnTickCd else GemRules.BURN_TICK
        )
    }

    /** [auto] is a burst set off by a trait. It calls nothing that could set off another one. */
    private fun burst(state: ArenaState, power: Float = 1f, auto: Boolean = false): ArenaState {
        val p = state.player
        val stage = TraitRules.quenchStage(p)
        val mods = state.gems.formMods()
        val radius = TraitRules.quenchRadius(p) * mods.areaMult * FloodRules.reach(state)
        val (cx, cy) = TraitRules.quenchCenter(p, state.enemies)
        val push = if (stage == HeatStage.RED && TraitRules.hooks(p)) -TraitRules.HOOK_PULL else TreeRules.quenchPush(p, stage, if (stage == HeatStage.RED) 2.4f else 1.1f)
        val caught = state.enemies.count { it.awake && it.hp > 0f && hypot(it.x - cx, it.y - cy) <= radius + it.type.radius }
        val treePower = TreeRules.quenchPower(p, stage, caught) * TreeRules.dealt(state) * TraitRules.ledger(p, stage, caught)
        var cracked = false
        // One crit for the whole burst
        val crit = Random.nextFloat() < p.critChance
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        val enemies = state.enemies.map { e0 ->
            if (!e0.awake || hypot(e0.x - cx, e0.y - cy) > radius + e0.type.radius) return@map e0
            val e = MobRules.risen(e0)
            // Red always pushes away from the hero, wherever the quench lands
            val dx = e.x - if (stage == HeatStage.RED) p.x else cx
            val dy = e.y - if (stage == HeatStage.RED) p.y else cy
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val cracks = e.shell && stage >= HeatStage.ORANGE
            if (cracks) cracked = true
            val shell = if (cracks) e.takes * TreeRules.crackPower(p, stage) else e.shellMult()
            // With Undertow Trough a white quench only pushes
            val dmg = if (treePower <= 0f) 0 else DamageMath.hit(rollAttackDamage(p, 1f), increased = p.quenchBonus, more = StatRules.quenchEdge(p.stats) * HeatRules.quenchPower(p) * power * treePower * shell, critMult = if (crit) p.critMultiplier else 1f)
            if (dmg > 0) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, if (crit) "CRIT $dmg!" else "$dmg!", true, style = 4))
            if (cracks) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.2f, "CRACKED", true, life = 1.1f, maxLife = 1.1f))
            val hit = e.copy(hp = e.hp - dmg, hitFlash = 0.2f, knockVx = dx / dist * push, knockVy = dy / dist * push, shell = e.shell && !cracks)
            when {
                // The Warden only gives way to white heat, and not again until he has struck once
                cracks && e.type == ArenaEnemyType.BOSS -> hit.staggered(Hinge.DOWN).copy(staggerGuard = 6f)
                e.type == ArenaEnemyType.BOSS ->
                    if (stage == HeatStage.WHITE && e.staggerGuard <= 0f) hit.staggered(stage.stagger).copy(staggerGuard = 6f) else hit
                cracks -> hit.staggered(HeatRules.CRACK_STAGGER)
                e.shell -> if (mods.crushes) hit.crushed() else hit
                // Red knocks a leader back once, and then he stands for a moment. Otherwise red for ever would be a fight without an answer
                stage == HeatStage.RED && e.rank == MobRank.ELITE -> if (e.staggerGuard > 0f) hit else hit.staggered(stage.stagger).copy(staggerGuard = stage.stagger + HeatRules.STAGGER_GUARD)
                else -> hit.staggered(stage.stagger)
            }.let(MobRules::quenched).let { if (dmg > 0) it.ignite(dmg, mods.burnFraction, mods.chillSeconds) else it }
        }
        repeat(10 + stage.ordinal * 8) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = radius * (1f + Random.nextFloat())
            particles.add(ArenaParticle(cx, cy, cos(a) * sp, sin(a) * sp, 0.5f, 0.5f, 5f, if (it % 3 == 0) ParticleColor.GOLD else ParticleColor.EMBER))
        }
        return state.copy(
            pools = state.pools + listOfNotNull(TraitRules.pool(p, stage, cx, cy)),
            player = TreeRules.afterQuench(TraitRules.afterQuench(p, stage, auto), stage, cracked, auto).copy(
                // Red is the way out: it pushes everyone back and the dash is ready again
                dashCd = if (HeatRules.readiesDash(p, stage)) 0f else p.dashCd,
                heatIdle = 0f, whiteTimer = 0f, folds = 0, lastFolds = p.folds, quenchCd = HeatRules.QUENCH_COOLDOWN, quenches = p.quenches + 1, lastQuench = stage).let { TraitRules.redBack(it, stage, caught) },
            enemies = enemies,
            floatingTexts = texts,
            particles = particles,
            slashArcs = state.slashArcs + ArenaSlashArc(nextId++, cx, cy, 0f, radius, 0.35f, 0.35f, isNova = true, colorKey = ParticleColor.GOLD),
            hitStopRemaining = 0.03f * stage.ordinal,
            shakeMagnitude = maxOf(state.shakeMagnitude, 5f * stage.ordinal),
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.RARE, CombatSfx.FROST_NOVA),
            nextId = nextId
        ).let { quenchedFloor(it, p, cx, cy, radius, HeatRules.quenchPower(p) * power, stage) }
    }

    fun triggerBolt(state: ArenaState, echo: PendingEcho? = null): ArenaState {
        if (state.phase != ArenaPhase.PLAYING) return state
        val isEcho = echo != null
        if (!isEcho && (state.player.boltCd > 0f || SkillGemId.BOLT !in state.gems.skills)) return state
        val mods = state.gems.modsFor(SkillGemId.BOLT)
        val power = mods.more * (echo?.power ?: 1f) * TreeRules.dealt(state)
        val rivets = TreeRules.rivets(state.player)
        val stage = SkillHeat.stage(state.player, mods, echo)
        val move = SkillHeat.move(SkillGemId.BOLT, stage)
        var nextId = state.nextId
        var p = state.player
        val target = aimTarget(state)
        val baseAngle = if (target != null) atan2(target.y - p.y, target.x - p.x) else atan2(p.facingY, p.facingX)
        val count = 1 + mods.extraProjectiles + if (rivets) TreeRules.RIVETS else 0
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
                chill = mods.chillSeconds,
                damage = p.spellPower * GemRules.BOLT_SPELL_MULT * power, // Spells scale cleanly with Spellpower (Intelligence)
                life = 1.25f,
                radius = 0.055f,
                stage = stage,
                pierce = stage == HeatStage.ORANGE && !rivets,
                // With Split only the middle one breaks
                fork = stage == HeatStage.WHITE && idx == count / 2 && !rivets,
                jumps = if (rivets) 0 else mods.jumps,
                comesBack = mods.comesBack && !rivets,
                toll = if (!isEcho) TreeRules.toll(p) else 0f,
                splash = if (stage == HeatStage.RED) SkillHeat.SPLASH else 0f,
                heat = if (!isEcho && idx == count / 2) SkillHeat.HEAT_PER_HIT else 0f,
                crushes = mods.crushes,
                readies = mods.readies && !isEcho,
                folds = !isEcho && move.fold && idx == count / 2,
                coldHeat = mods.coldHeat,
                chainKeeps = mods.chainKeeps, homePower = mods.homePower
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

        val effectiveCd = (p.boltMaxCd * mods.cooldownMult * (1f - StatRules.cooldownCut(p.stats, mods.cooled)) / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.35f)
        p = (if (isEcho) p else SkillHeat.paid(p, move)).copy(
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
        return withEcho(cast, SkillGemId.BOLT, mods, stage, isEcho)
    }

    fun triggerDash(state: ArenaState, moveX: Float, moveY: Float): ArenaState {
        if (state.phase != ArenaPhase.PLAYING || state.player.dashCd > 0f || state.player.storm != null) return state
        var nextId = state.nextId
        val p = state.player
        if (TraitRules.mustStop(p)) return state
        val mag = hypot(moveX, moveY)
        val dx = if (mag > 0.1f) moveX / mag else p.facingX
        val dy = if (mag > 0.1f) moveY / mag else p.facingY
        if (TraitRules.slamReady(p)) return anvilSlam(state, dx, dy)

        val back = TraitRules.backdraft(p)
        val mx = if (back) -dx else dx
        val my = if (back) -dy else dy
        val particles = state.particles.toMutableList()
        repeat(10) {
            val a = atan2(-my, -mx) + (Random.nextFloat() - 0.5f) * 1.2f
            particles.add(ArenaParticle(p.x, p.y, cos(a) * 0.5f, sin(a) * 0.5f, 0.3f, 0.3f, 4.5f, ParticleColor.CYAN))
        }

        val dashed = state.copy(
            player = p.copy(
                dashTimer = 0.18f,
                pull = null,
                dashStage = HeatRules.stage(p.heat),
                dashHits = emptySet(),
                invulnTimer = 0.34f,
                dashDirX = mx,
                dashDirY = my,
                facingX = dx,
                facingY = dy,
                dashCd = (p.dashMaxCd / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.75f),
                stillFor = 0f,
                needStop = TraitRules.anvil(p),
                drafts = if (back) p.drafts + 1 else p.drafts
            ).let { if (TraitRules.atLastMoment(p, state.enemies, state.projectiles, state.hazards)) TraitRules.lastStep(it) else it }.let(TraitRules::afterDash),
            particles = particles,
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.COMMON, CombatSfx.DASH),
            nextId = nextId
        )
        return if (back) bootWave(dashed, p.x, p.y, atan2(dy, dx)) else dashed
    }

    /**
     * Backdraft: one Shockwave from the spot he left, in the way he aimed.
     * It uses the blade's colour. It does not pay heat, start the Shockwave wait, or need the skill.
     * White still sends one wave, not three: the boots are a Dash, not a second Shockwave button.
     */
    private fun bootWave(state: ArenaState, x: Float, y: Float, angle: Float): ArenaState {
        val p = state.player
        val mods = state.gems.modsFor(SkillGemId.SHOCKWAVE)
        val stage = HeatRules.stage(p.heat)
        val length = AbilityRules.WAVE_LENGTH * mods.areaMult * TreeRules.reach(state)
        val half = AbilityRules.WAVE_HALF * mods.areaMult
        val power = mods.more * TreeRules.dealt(state)
        var id = state.nextId
        fun wave(a: Float, share: Float = 1f) = Shock(id++, x, y, a, AbilityRules.free(state.map, x, y, a, length), half, stage, power * share, warms = true)
        val waves = listOf(wave(angle)) + if (mods.backdraft) listOf(wave(angle + PI.toFloat(), mods.backPower)) else emptyList()
        return state.copy(shocks = state.shocks + waves, shakeMagnitude = maxOf(state.shakeMagnitude, 8f), nextId = id)
    }

    /** Anvil-Heel: the charged Dash stays on the spot, hits around him and cracks shells. */
    private fun anvilSlam(state: ArenaState, dx: Float, dy: Float): ArenaState {
        val p = state.player
        var nextId = state.nextId
        val texts = state.floatingTexts.toMutableList()
        val particles = state.particles.toMutableList()
        val enemies = state.enemies.map { e0 ->
            if (!e0.awake || e0.hp <= 0f || e0.under || hypot(e0.x - p.x, e0.y - p.y) > TraitRules.SLAM_REACH + e0.type.radius) return@map e0
            val e = MobRules.risen(e0)
            val dist = hypot(e.x - p.x, e.y - p.y).coerceAtLeast(0.01f)
            val cracks = e.shell
            val dmg = DamageMath.hit(rollAttackDamage(p, 1f), more = TraitRules.SLAM_POWER * if (cracks) e.takes else e.shellMult())
            texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.1f, "$dmg", isCrit = false))
            if (cracks) texts.add(ArenaFloatingText(nextId++, e.x, e.y - 0.2f, "CRACKED", true, life = 1.1f, maxLife = 1.1f))
            e.copy(
                hp = e.hp - dmg, hitFlash = 0.2f, shell = e.shell && !cracks,
                knockVx = (e.x - p.x) / dist * TraitRules.SLAM_PUSH, knockVy = (e.y - p.y) / dist * TraitRules.SLAM_PUSH
            ).let { if (cracks) it.staggered(HeatRules.CRACK_STAGGER) else it.struck() }
        }
        repeat(14) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val sp = TraitRules.SLAM_REACH * (0.6f + Random.nextFloat())
            particles.add(ArenaParticle(p.x, p.y, cos(a) * sp, sin(a) * sp, 0.45f, 0.45f, 5f, if (it % 3 == 0) ParticleColor.GOLD else ParticleColor.EMBER))
        }
        val slammed = p.copy(
            dashTimer = 0f, pull = null, dashStage = HeatRules.stage(p.heat), dashHits = emptySet(),
            invulnTimer = 0.34f, dashDirX = dx, dashDirY = dy, facingX = dx, facingY = dy,
            dashCd = (p.dashMaxCd / p.attackSpeedMult.coerceAtLeast(1f)).coerceAtLeast(0.75f),
            stillFor = 0f, needStop = true, slams = p.slams + 1
        ).let { if (TraitRules.atLastMoment(p, state.enemies, state.projectiles, state.hazards)) TraitRules.lastStep(it) else it }.let(TraitRules::afterDash)
        return state.copy(
            player = slammed, enemies = enemies, floatingTexts = texts, particles = particles,
            shakeMagnitude = maxOf(state.shakeMagnitude, 10f),
            soundEvent = ArenaSoundEvent(nextId++, RarityTier.COMMON, CombatSfx.DASH),
            nextId = nextId
        )
    }

    // --- Items ---

    /** New numbers after a change of gear. The share of health that is left stays the same. */
    private fun ArenaState.regeared(): ArenaState {
        val left = if (player.maxHp > 0f) (player.hp / player.maxHp).coerceIn(0f, 1f) else 1f
        val p = player.withGear(equipped)
        return copy(player = p.copy(hp = p.maxHp * left))
    }

    fun wearItem(state: ArenaState, itemId: String): ArenaState {
        val item = state.backpack.firstOrNull { it.id == itemId } ?: return state
        val (worn, off) = ItemRules.wear(state.equipped, item)
        return state.copy(
            backpack = state.backpack.flatMap { if (it.id == itemId) off else listOf(it) },
            equipped = worn,
            soundEvent = ArenaSoundEvent(state.nextId, item.kind.rarity),
            nextId = state.nextId + 1
        ).regeared()
    }

    /** Puts a passive gem in a place or takes it out, and the hero's numbers follow. */
    fun togglePassiveGem(state: ArenaState, place: String, id: String): ArenaState =
        state.withGems(PassiveGems.toggle(state.gems, place, id, state.player.level))

    fun meltPassiveGem(state: ArenaState, id: String): ArenaState {
        val gem = PassiveGems.loose(state.gems).firstOrNull { it.id == id } ?: return state
        return state.copy(gems = state.gems.copy(passives = state.gems.passives - gem), shards = state.shards + PassiveGems.melt(gem.kind))
    }

    /** Puts an ability in one of the four places on the body. */
    fun seatSkill(state: ArenaState, skill: SkillGemId, place: Int): ArenaState = state.withGems(GemRules.seat(state.gems, skill, place, state.player.level))

    private fun ArenaState.withGems(g: GemLoadout): ArenaState = copy(gems = g, player = player.copy(gemStats = PassiveGems.stats(g))).regeared()

    /** Only from the bag, and never a locked item. */
    fun meltItem(state: ArenaState, itemId: String): ArenaState {
        val item = state.backpack.firstOrNull { it.id == itemId && !it.locked } ?: return state
        return melted(state.copy(backpack = state.backpack - item, shards = state.shards + item.kind.melt, markOffer = state.markOffer?.takeIf { it.itemId != itemId }), 1)
    }

    /** Melted items can leave a whetstone, and later a mark. The shards stay what they were. */
    private fun melted(state: ArenaState, n: Int): ArenaState {
        val (stones, marks) = SmithRules.fromMelts(SmithRules.whetstoneOpen(state.act), SmithRules.markOpen(state.act), n, MobBrain.dice)
        return state.copy(whetstones = state.whetstones + stones, marks = state.marks + marks)
    }

    fun meltSpareCopies(state: ArenaState): ArenaState =
        ItemRules.spareCopies(state.equipped.values, state.backpack).fold(state) { s, item -> meltItem(s, item.id) }

    fun toggleLock(state: ArenaState, itemId: String): ArenaState {
        fun flip(i: Item) = if (i.id == itemId) i.copy(locked = !i.locked) else i
        return state.copy(backpack = state.backpack.map(::flip), equipped = state.equipped.mapValues { flip(it.value) })
    }

    // --- Bram and Hilda. Only in the village, and a call that does not fit what is there changes nothing. ---

    private fun ArenaState.canPay(price: Int) = actRun == null && shards >= price

    fun buyItem(state: ArenaState, itemId: String): ArenaState {
        val goods = state.stock.firstOrNull { it.item.id == itemId } ?: return state
        if (!ShopRules.merchantOpen(state.act) || !state.canPay(goods.price)) return state
        val (bag, vault) = VaultRules.settle(listOf(goods.item) + state.backpack, state.vault)
        return state.copy(
            shards = state.shards - goods.price,
            stock = state.stock - goods,
            backpack = bag, vault = vault,
            foundTraits = state.foundTraits + setOfNotNull(goods.item.trait)
        )
    }

    /** Bram pays what melting gives, so nobody has to carry things home for him. */
    fun sellItem(state: ArenaState, itemId: String): ArenaState =
        if (state.actRun == null && ShopRules.merchantOpen(state.act)) meltItem(state, itemId) else state

    /** [toStep] is the step the player was shown, so a second tap does not pay for the one after it. */
    fun strengthenItem(state: ArenaState, itemId: String, toStep: Int): ArenaState = atForge(state, itemId) { item ->
        ShopRules.stepPrice(item)?.takeIf { toStep == item.quality + 1 }?.let { ShopRules.stronger(item) to it }
    }

    /** The line that waits for an answer. An offer dies with its item: sold, melted or put in the vault, it may never lock Hilda's stones. */
    fun openOffer(state: ArenaState): MarkOffer? = state.markOffer?.takeIf { o -> (state.equipped.values + state.backpack).any { it.id == o.itemId && o.line in it.lines.indices } }

    /** A common item takes one more stat. The line it already has stays. */
    fun useWhetstone(state: ArenaState, itemId: String): ArenaState {
        if (state.actRun != null || !SmithRules.whetstoneOpen(state.act) || state.whetstones <= 0 || openOffer(state) != null) return state
        val item = (state.equipped.values + state.backpack).firstOrNull { it.id == itemId } ?: return state
        val made = SmithRules.whetted(item, MobBrain.dice) ?: return state
        fun swap(i: Item) = if (i.id == itemId) made else i
        return state.copy(whetstones = state.whetstones - 1, backpack = state.backpack.map(::swap), equipped = state.equipped.mapValues { swap(it.value) }).regeared()
    }

    /** Rolls one line again. The item does not change until the hero chooses. */
    fun offerMark(state: ArenaState, itemId: String, line: Int): ArenaState {
        if (state.actRun != null || !SmithRules.markOpen(state.act) || state.marks <= 0 || openOffer(state) != null) return state
        val item = (state.equipped.values + state.backpack).firstOrNull { it.id == itemId } ?: return state
        val old = item.lines.getOrNull(line) ?: return state
        return state.copy(marks = state.marks - 1, markOffer = MarkOffer(itemId, line, SmithRules.rolled(old, MobBrain.dice).roll))
    }

    /** Keeps the old line or takes the new one. The item is never left worse against its will. */
    fun chooseMark(state: ArenaState, takeNew: Boolean): ArenaState {
        val offer = state.markOffer ?: return state
        if (!takeNew) return state.copy(markOffer = null)
        val item = (state.equipped.values + state.backpack).firstOrNull { it.id == offer.itemId } ?: return state.copy(markOffer = null)
        val old = item.lines.getOrNull(offer.line) ?: return state.copy(markOffer = null)
        val made = item.copy(lines = item.lines.mapIndexed { i, l -> if (i == offer.line) old.copy(roll = offer.roll) else l })
        fun swap(i: Item) = if (i.id == offer.itemId) made else i
        return state.copy(markOffer = null, backpack = state.backpack.map(::swap), equipped = state.equipped.mapValues { swap(it.value) }).regeared()
    }

    /** Hilda can only make what the hero has shown her: a trait that has not been found yet is still something to look for. */
    fun changeTrait(state: ArenaState, itemId: String, trait: TraitId): ArenaState = atForge(state, itemId) { item ->
        if (trait in ShopRules.otherTraits(item) && trait in state.foundTraits) ShopRules.withTrait(item, trait) to ShopRules.TRAIT_PRICE else null
    }

    /** [work] gives the new item and its price. The item keeps its place, worn or in the bag. */
    private fun atForge(state: ArenaState, itemId: String, work: (Item) -> Pair<Item, Int>?): ArenaState {
        val item = (state.equipped.values + state.backpack).firstOrNull { it.id == itemId } ?: return state
        val (made, price) = work(item) ?: return state
        if (!ShopRules.forgeOpen(state.act) || !state.canPay(price)) return state
        fun swap(i: Item) = if (i.id == itemId) made else i
        return state.copy(
            shards = state.shards - price,
            backpack = state.backpack.map(::swap),
            equipped = state.equipped.mapValues { swap(it.value) },
            foundTraits = state.foundTraits + setOfNotNull(made.trait)
        ).regeared()
    }

    /** Takes one beam: from the floor when it is quiet, or from the end screen. The other one of the pair melts. */
    fun takeItem(state: ArenaState, itemId: String): ArenaState {
        val floor = state.groundLoot.firstOrNull { it.beam && it.item?.id == itemId }
        val item: Item
        val left: ArenaState
        if (floor?.item != null) {
            // Standing at either beam is enough to compare and take
            if (LootRules.beamInReach(state)?.pair != floor.pair) return state
            item = floor.item
            val leftBehind = state.groundLoot.count { it.pair == floor.pair && it.id != floor.id && it.item != null }
            left = melted(state.copy(
                groundLoot = state.groundLoot.filter { it.pair != floor.pair },
                shards = state.shards + state.groundLoot.filter { it.pair == floor.pair && it.id != floor.id }.sumOf { it.item?.kind?.melt ?: 0 }
            ), leftBehind)
        } else {
            val chosen = state.choice.firstOrNull { it.item.id == itemId } ?: return state
            item = chosen.item
            val leftBehind = state.choice.count { it.pair == chosen.pair && it.item.id != itemId }
            left = melted(state.copy(
                choice = state.choice.filter { it.pair != chosen.pair },
                shards = state.shards + state.choice.filter { it.pair == chosen.pair && it.item.id != itemId }.sumOf { it.item.kind.melt }
            ), leftBehind)
        }
        return left.copy(
            backpack = listOf(item) + left.backpack,
            collectedLoot = left.collectedLoot + item,
            foundTraits = left.foundTraits + setOfNotNull(item.trait),
            soundEvent = ArenaSoundEvent(left.nextId, item.kind.rarity),
            nextId = left.nextId + 1
        )
    }

    // --- Act 1 ---

    /** Enters a zone, or returns the state unchanged when it is locked. */
    /** Takes a node in the passive tree, or gives one back. */
    fun setPassives(state: ArenaState, taken: Set<String>): ArenaState {
        val gain = PassiveTree.totals(taken)
        val share = state.player.hp / state.player.maxHp
        val player = state.player.copy(tree = gain).withGear(state.equipped).let { it.copy(hp = it.maxHp * share) }
        return state.copy(
            passives = PassiveTree.clean(taken),
            player = player
        )
    }

    fun takePassive(state: ArenaState, id: String): ArenaState =
        if (PassiveTree.canTake(state.player.level, state.passives, id, FavourRules.points(state.act))) setPassives(state, state.passives + id) else state

    fun giveBackPassive(state: ArenaState, id: String): ArenaState =
        if (PassiveTree.canGiveBack(state.passives, id)) setPassives(state, state.passives - id) else state

    fun startZone(state: ArenaState, zone: ActOneZone): ArenaState =
        ActOneRules.startZone(state.act, zone)?.let { enter(state, it) } ?: state

    /** Home: rested, in the square of Ashford. */
    fun enterVillage(state: ArenaState): ArenaState = ArenaState.initial(state.toLoadout()).let {
        it.copy(
            village = true, map = Village.map, levelUps = state.levelUps, pickups = state.pickups, nextId = 10_000L,
            player = it.player.copy(x = Village.START_X, y = Village.START_Y, facingX = 0f, facingY = 1f)
        )
    }

    /** Lights the great forge with one of its three cards. */
    fun startFiring(state: ArenaState, card: Int): ArenaState {
        val f = state.firing.cards.getOrNull(card)?.takeIf { FiringRules.isOpen(state.act) } ?: return state
        return enter(state, ActOneRun(f.zone, firing = f))
    }

    /** After dying: back on your feet in the last room you cleared. What you killed stays dead. */
    fun retryZone(state: ArenaState): ArenaState {
        val map = state.map ?: return state
        val at = map.rooms[state.clearedRooms.maxOrNull() ?: 0].rect
        val p = state.player
        return state.copy(
            phase = ArenaPhase.PLAYING,
            player = p.copy(x = at.cx, y = at.cy, hp = p.maxHp, stormRest = 0f, invulnTimer = 1.5f, dashTimer = 0f, hurtFlash = 0f, heat = 0f, whiteTimer = 0f, folds = 0, storm = null, pull = null),
            // Whoever is left goes back to sleep at full health
            enemies = map.spawns.indices.mapNotNull { i ->
                state.enemies.firstOrNull { it.id == i + 1L }?.let(MobRules::asleep)
            },
            projectiles = emptyList(),
            voidRifts = emptyList(),
            hazards = emptyList(),
            links = emptyList(),
            pendingEchoes = emptyList(),
            pools = emptyList(),
            hotPools = state.hotPools.map { it.copy(dry = 0f) },
            mires = state.mires.map { it.copy(dry = 0f) },
            wheels = state.wheels.map { it.copy(turned = 0, open = 0f) },
            mouths = state.mouths.map { it.copy(t = 0f) },
            pours = state.pours.map { it.copy(t = 0f, bites = 0f) },
            moulds = emptyList(),
            mouldIn = ChainRules.FIRST,
            water = emptyMap(),
            walls = null,
            bellRings = null,
            comboCount = 0
        )
    }

    private fun enter(state: ArenaState, run: ActOneRun): ArenaState {
        val zone = run.zone
        val firing = run.firing
        val planned = ActMap.build(zone)
        val map = HordeRules.crowd(planned, HordeRules.extra(zone, firing), MobBrain.dice)
        val level = if (firing != null) FiringRules.level(state.player.level, state.act, firing.step) else zone.enemyLevel(state.player.level)
        val base = ArenaState.initial(state.toLoadout(), zone.theme).let {
            // Whoever leaves the beams behind gets the shards for them
            melted(it.copy(choice = emptyList(), shards = it.shards + it.choice.sumOf { c -> c.item.kind.melt }, enemyLevel = level, levelUps = state.levelUps, pickups = state.pickups), it.choice.size)
        }
        val (soft, poles) = MireRules.make(zone, map, MobBrain.dice)
        val crusts = SaltRules.crusts(zone, map, base.gems.owned, MobBrain.dice)
        val (wheels, mouths) = FloodRules.make(zone, map, crusts.map { it.x to it.y }, MobBrain.dice)
        val enemies = MobRules.muster(zone, map, level, MobBrain.dice).let { if (firing != null) FiringRules.temper(it, map, firing, level, MobBrain.dice) else it }
            .map { if (it.id > planned.spawns.size && it.rank != MobRank.ELITE) it.copy(worth = HordeRules.EXTRA_WORTH, lootWeight = it.lootWeight * HordeRules.EXTRA_WORTH) else it }.map { ActOneRules.hardened(it, zone, firing != null) }.map { Mother.dressed(Hinge.dressed(it, zone), zone) }
        return base.copy(
            player = base.player.copy(x = map.rooms[0].rect.cx + 0.2f, y = map.rooms[0].rect.cy + 0.2f, flaws = firing?.flaws.orEmpty(), pressure = ActOneRules.pressure(zone, firing)),
            enemies = LootRules.giveLoot(enemies, map, base.foundTraits, base.gems.owned, act = LootRules.act(run, state.act), grades = base.gems.grades, ability = AbilityRules.drop(base.gems.abilities, LootRules.act(run, state.act), MobBrain.dice)).let { if (firing != null) FiringRules.hide(it, firing, MobBrain.dice) else it },
            actRun = run,
            map = map,
            chests = map.chests.map { ArenaChest(it.first, it.second) },
            crusts = crusts,
            hotPools = SaltRules.hotPools(zone, map, MobBrain.dice),
            mires = soft,
            poles = poles,
            wheels = wheels,
            mouths = mouths,
            moulds = emptyList(),
            mouldIn = ChainRules.FIRST,
            pours = FoundryRules.make(zone, map, crusts.map { it.x to it.y }, MobBrain.dice),
            wave = 1,
            maxWaves = map.fightRooms.size,
            nextId = 10_000L
        )
    }

    fun acceptQuest(state: ArenaState, quest: ActOneQuest): ArenaState =
        state.copy(act = ActOneRules.acceptQuest(state.act, quest))

    fun acceptFavour(state: ArenaState, favour: Favour): ArenaState = state.copy(act = FavourRules.accept(state.act, favour))

    fun handInFavour(state: ArenaState, favour: Favour): ArenaState =
        FavourRules.handIn(state.act, favour)?.let { act ->
            val gem = favour.gem?.let { listOf(PassiveGems.roll(it, ItemKind.MARKED)) }.orEmpty()
            val (gems, melted) = PassiveGems.add(state.gems, gem)
            giveReward(state.copy(act = act, gems = gems, shards = state.shards + melted), favour.reward)
        } ?: state

    fun handInQuest(state: ArenaState, quest: ActOneQuest): ArenaState {
        val result = ActOneRules.handInQuest(state.act, quest)
        val reward = result.reward ?: return state
        return giveReward(state.copy(act = result.progress), reward)
    }

    private fun giveReward(state: ArenaState, reward: ActReward): ArenaState = gainLevels(
        state.copy(
            player = state.player.copy(xp = state.player.xp + reward.xp),
            shards = state.shards + reward.shards
        )
    )

    // --- Helpers ---

    private fun rollAttackDamage(player: ArenaPlayer, lowHpMult: Float): Float {
        val wMin = player.weaponMinDamage.toFloat().coerceAtLeast(1f)
        val wMax = player.weaponMaxDamage.toFloat().coerceAtLeast(wMin)
        val rolledWeapon = wMin + Random.nextFloat() * (wMax - wMin)
        return (rolledWeapon + player.heroDamage) * lowHpMult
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

package com.example.data.models

import com.example.core.CombatSfx
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** The part of one game step that enemies may change. ArenaEngine fills it in, MobBrain works on it. */
class MobTurn(
    val state: ArenaState,
    var player: ArenaPlayer,
    val enemies: MutableList<ArenaEnemy>,
    val projectiles: MutableList<ArenaProjectile>,
    val arcs: MutableList<ArenaSlashArc>,
    val texts: MutableList<ArenaFloatingText>,
    val particles: MutableList<ArenaParticle>,
    var nextId: Long,
    var shake: Float,
    val dice: Random
) {
    val map: ActMap? = state.map
    val level: Int = state.enemyLevel
    val hazards: MutableList<MobHazard> = state.hazards.toMutableList()
    val links = mutableListOf<MobLink>()
    var attackGap = state.attackGap
    var floorBurnCd = state.floorBurnCd
    var track = state.heroTrack
    var attackers = 0
    /** Those who want to strike in this step: where in the list, and what. One of them gets to. */
    val wishes = mutableListOf<Pair<Int, ArenaEnemy>>()
    var hitStop = 0f
    var heavyHit = false
    var walls: BrineWalls? = state.walls
    var bellRings: BellRings? = state.bellRings
    var banner: String? = null
    var sound: ArenaSoundEvent? = null
    /** Crusts of salt that somebody ran into. */
    val rammed = mutableSetOf<Int>()
    /** Bells that were rung in this step, and where. */
    val bells = mutableListOf<Pair<Float, Float>>()

    fun distance(e: ArenaEnemy): Float = hypot(player.x - e.x, player.y - e.y)

    fun walk(ox: Float, oy: Float, nx: Float, ny: Float, size: Float): Pair<Float, Float> =
        map?.move(ox, oy, nx, ny, size) ?: (nx.coerceIn(-0.92f, 0.92f) to ny.coerceIn(-0.92f, 0.92f))

    /** How far something can run in a straight line, up to [max]. */
    fun runway(x: Float, y: Float, a: Float, max: Float, size: Float): Float {
        var d = 0f
        while (d < max) {
            val n = (d + 0.05f).coerceAtMost(max)
            val nx = x + cos(a) * n
            val ny = y + sin(a) * n
            val (gx, gy) = walk(x + cos(a) * d, y + sin(a) * d, nx, ny, size)
            if (hypot(gx - nx, gy - ny) > 0.012f) return d
            d = n
        }
        return max
    }

    fun sees(x: Float, y: Float, tx: Float, ty: Float): Boolean = map?.nav?.clear(x, y, tx, ty) ?: true

    /** A blow on the hero. Returns false when it did not land. */
    fun hurt(amount: Float, thief: Boolean = false, heavy: Boolean = false): Boolean {
        if (player.invulnTimer > 0f) return false
        if (player.lid) {
            texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.14f, "Held", isCrit = false, isHeal = true))
            player = player.copy(lid = false, invulnTimer = 0.45f)
            return false
        }
        val dmg = (amount * TreeRules.takes(player)).roundToInt().coerceAtLeast(1)
        val heat = if (thief && !TreeRules.keepsHeat(player)) (player.heat - MobRules.THIEF_STEALS).coerceAtLeast(0f) else player.heat
        texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.1f, "-$dmg", isCrit = false))
        if (heat < player.heat) texts.add(ArenaFloatingText(nextId++, player.x, player.y - 0.2f, "Heat stolen", isCrit = false))
        player = player.copy(hp = (player.hp - dmg).coerceAtLeast(0f), hurtFlash = 0.22f, invulnTimer = 0.45f, heat = heat)
        shake = maxOf(shake, if (heavy) 12f else 8f)
        if (heavy) heavyHit = true
        return true
    }

    fun ring(x: Float, y: Float, r: Float) {
        arcs.add(ArenaSlashArc(nextId++, x, y, 0f, r, 0.28f, 0.28f, isNova = true, colorKey = ParticleColor.DANGER))
    }

    fun sparks(x: Float, y: Float, n: Int, color: ParticleColor = ParticleColor.DANGER) = repeat(n) {
        val a = dice.nextFloat() * 2f * PI.toFloat()
        val v = 0.35f + dice.nextFloat() * 0.5f
        particles.add(ArenaParticle(x, y, cos(a) * v, sin(a) * v, 0.4f, 0.4f, 4.5f, color))
    }

    fun danger(kind: HazardKind, shape: TelShape, x: Float, y: Float, r: Float, wait: Float, damage: Float, life: Float = 0f, a: Float = 0f, len: Float = 0f, w: Float = 0f) {
        if (hazards.size < 60) hazards.add(MobHazard(nextId++, kind, shape, x, y, r, a, len, w, wait, wait, life, life, damage))
    }

    fun play(sfx: CombatSfx) { sound = ArenaSoundEvent(nextId++, RarityTier.RARE, sfx) }
}

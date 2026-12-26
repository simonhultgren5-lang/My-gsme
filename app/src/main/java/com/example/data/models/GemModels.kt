package com.example.data.models

import kotlin.math.roundToInt

/** Tags decide which supports can go into which skill. */
enum class GemTag(val label: String) {
    ATTACK("Attack"),
    SPELL("Spell"),
    AREA("Area"),
    PROJECTILE("Projectile"),
    FIRE("Fire")
}

enum class SkillGemId(
    val title: String,
    val description: String,
    val unlockLevel: Int,
    val tags: Set<GemTag>,
    /** 0 is learnt by level. Others are found, from this act on. */
    val act: Int = 0
) {
    CLEAVE(
        "Cleave", "Swing your weapon. Every blow that lands feeds the heat.",
        1, setOf(GemTag.ATTACK, GemTag.AREA)
    ),
    BOLT(
        "Arcane Bolt", "Fire a bolt at the nearest enemy. Each enemy it hits gives 8 heat.",
        1, setOf(GemTag.SPELL, GemTag.PROJECTILE)
    ),
    FLAME_WAVE(
        "Flame Wave", "A wave of fire that leaves enemies burning. Each enemy it hits gives 8 heat.",
        3, setOf(GemTag.SPELL, GemTag.AREA, GemTag.FIRE)
    ),
    SHOCKWAVE(
        "Shockwave", "Strike the ground. A wave of broken stone rolls out through everyone in its way.",
        1, setOf(GemTag.ATTACK, GemTag.AREA), act = 2
    ),
    BRINEHOOK(
        "Brinehook", "Throw a hook on a chain. It bites everyone in its way and drags light enemies to you.",
        1, setOf(GemTag.ATTACK), act = 2
    )
}

/** Supports are found as loot. The level is only the rough order they drop in, and what an old save already had. */
enum class SupportGemId(
    val title: String,
    val description: String,
    val level: Int,
    val requiredTag: GemTag?,
    /** The act where it starts to drop. 4 is the endgame. */
    val act: Int = 1
) {
    KINDLE("Kindle", "Hits set enemies on fire for 60% of the damage over 3 seconds.", 2, null),
    SPLIT("Split", "Fires 2 more projectiles. Each deals 25% less damage.", 3, GemTag.PROJECTILE),
    ECHO("Echo", "The skill repeats once by itself for 45% of the damage.", 4, null, act = 3),
    WIDEN("Widen", "35% larger area.", 5, GemTag.AREA),
    CHAIN("Chain", "Jumps to 2 more enemies. Each jump deals 40% less damage.", 4, GemTag.PROJECTILE, act = 2),
    BACKDRAFT("Backdraft", "Also strikes behind you for 60% of the damage.", 5, GemTag.AREA, act = 2),
    HOMEWARD("Homeward", "Flies back to you and hits again for 60% of the damage.", 6, GemTag.PROJECTILE, act = 3),
    AFTERGLOW("Afterglow", "Your quench repeats this skill for 45% of the damage, if you used it last.", 7, null, act = 4),
    COLD_CORE("Cold Core", "Always acts as if your blade is cold. Gives 50% more heat, but never white.", 8, GemTag.SPELL, act = 4),
    FORCE("Force", "Its hits stop the blow of every enemy but the Warden. 30% longer cooldown.", 7, null, act = 2),
    SWIFT("Swift", "A kill makes the skill ready at once. Otherwise 25% longer cooldown.", 8, null, act = 3),
    CHILL("Chill", "Hits slow enemies for 2 seconds.", 9, null)
}

/** What a skill's supports add up to. */
data class SkillMods(
    val more: Float = 1f,
    val areaMult: Float = 1f,
    val extraProjectiles: Int = 0,
    val echo: Boolean = false,
    val burnFraction: Float = 0f,
    val cooldownMult: Float = 1f,
    val chill: Boolean = false,
    val crushes: Boolean = false,
    val readies: Boolean = false,
    val jumps: Int = 0,
    val backdraft: Boolean = false,
    val comesBack: Boolean = false,
    val afterglow: Boolean = false,
    val coldCore: Boolean = false,
    // How strong each one is follows the grade of the gem (SupportGrades)
    val echoPower: Float = GemRules.ECHO_POWER,
    val chainKeeps: Float = GemRules.CHAIN_LESS,
    val backPower: Float = GemRules.BACKDRAFT_POWER,
    val homePower: Float = GemRules.HOMEWARD_LESS,
    val afterPower: Float = GemRules.ECHO_POWER,
    val coldHeat: Float = 0f,
    val chillSeconds: Float = 0f,
    /** From Cooldown gems that lie with this ability. */
    val cooled: Float = 0f
)

data class GemLoadout(
    val skills: List<SkillGemId> = listOf(SkillGemId.CLEAVE, SkillGemId.BOLT),
    val supports: Map<SkillGemId, List<SupportGemId>> = emptyMap(),
    val owned: Set<SupportGemId> = emptySet(),
    /** What Quench is, and the gems in it. */
    val form: QuenchForm = QuenchForm.PLAIN,
    val formGems: List<SupportGemId> = emptyList(),
    /** The best copy he has found of each support. What is not here is common. */
    val grades: Map<SupportGemId, ItemKind> = emptyMap(),
    val passives: List<PassiveGem> = emptyList(),
    /** Which passive gems lie where: the name of an ability, or DASH. */
    val placed: Map<String, List<String>> = emptyMap(),
    /** The abilities he has found. Those that come by level are not listed. */
    val abilities: Set<SkillGemId> = emptySet()
) {
    fun knows(skill: SkillGemId, level: Int): Boolean = if (skill.act > 0) skill in abilities else skill.unlockLevel <= level

    fun grade(support: SupportGemId): ItemKind = grades[support] ?: ItemKind.PLAIN

    /** A better copy takes the place of the old one, wherever it lies. */
    fun found(support: SupportGemId, kind: ItemKind): GemLoadout =
        copy(owned = owned + support, grades = if (kind > grade(support)) grades + (support to kind) else grades)

    fun supportsOf(skill: SkillGemId): List<SupportGemId> = supports[skill].orEmpty()

    fun ownerOf(support: SupportGemId): SkillGemId? =
        supports.entries.firstOrNull { support in it.value }?.key

    fun inUse(support: SupportGemId): Boolean = support in formGems || ownerOf(support) != null

    fun modsFor(skill: SkillGemId): SkillMods = mods(supportsOf(skill), if (GemTag.FIRE in skill.tags) GemRules.FIRE_SKILL_BURN else 0f)
        .copy(cooled = placed[skill.name].orEmpty().let { on -> passives.filter { it.id in on && it.type == PassiveId.COOLDOWN }.sumOf { it.roll } * PassiveId.COOLDOWN.step })

    /** What the gems in Quench add up to. */
    fun formMods(): SkillMods = mods(formGems, 0f)

    private fun mods(s: List<SupportGemId>, innateBurn: Float): SkillMods {
        fun v(g: SupportGemId) = SupportGrades.value(g, grade(g))
        return SkillMods(
            echoPower = v(SupportGemId.ECHO), chainKeeps = v(SupportGemId.CHAIN), backPower = v(SupportGemId.BACKDRAFT), homePower = v(SupportGemId.HOMEWARD),
            afterPower = v(SupportGemId.AFTERGLOW), coldHeat = if (SupportGemId.COLD_CORE in s) v(SupportGemId.COLD_CORE) else 0f,
            chillSeconds = if (SupportGemId.CHILL in s) v(SupportGemId.CHILL) else 0f,
            crushes = SupportGemId.FORCE in s,
            readies = SupportGemId.SWIFT in s,
            more = if (SupportGemId.SPLIT in s) v(SupportGemId.SPLIT) else 1f,
            areaMult = if (SupportGemId.WIDEN in s) v(SupportGemId.WIDEN) else 1f,
            extraProjectiles = if (SupportGemId.SPLIT in s) 2 else 0,
            echo = SupportGemId.ECHO in s,
            burnFraction = innateBurn + if (SupportGemId.KINDLE in s) v(SupportGemId.KINDLE) else 0f,
            cooldownMult = (if (SupportGemId.SWIFT in s) v(SupportGemId.SWIFT) else 1f) * (if (SupportGemId.FORCE in s) v(SupportGemId.FORCE) else 1f),
            chill = SupportGemId.CHILL in s,
            jumps = if (SupportGemId.CHAIN in s) GemRules.CHAIN_JUMPS else 0,
            backdraft = SupportGemId.BACKDRAFT in s,
            comesBack = SupportGemId.HOMEWARD in s,
            afterglow = SupportGemId.AFTERGLOW in s,
            coldCore = SupportGemId.COLD_CORE in s
        )
    }
}

object GemRules {
    const val MAX_SKILL_SLOTS = 4
    const val MAX_SUPPORTS = 3
    const val MAX_FORM_GEMS = 1
    /** Gems that change a quench. The others speak of cooldowns, shots and repeats, which it has none of. */
    val FORM_FITS = setOf(SupportGemId.KINDLE, SupportGemId.WIDEN, SupportGemId.CHILL, SupportGemId.FORCE)

    const val KINDLE_BURN = 0.60f
    const val FIRE_SKILL_BURN = 0.30f
    const val BURN_SECONDS = 3f
    const val BURN_TICK = 0.5f
    const val SPLIT_LESS = 0.75f
    const val FORCE_COOLDOWN = 1.3f
    const val FORCE_STAGGER = 0.5f
    const val SWIFT_COOLDOWN = 1.25f
    /** A kill never makes a skill ready faster than this. */
    const val SWIFT_LEAST = 0.16f
    const val CHILL_SECONDS = 2f
    const val WIDEN_AREA = 1.35f
    const val ECHO_POWER = 0.45f
    const val ECHO_DELAY = 0.28f
    const val CHAIN_JUMPS = 2
    const val CHAIN_LESS = 0.6f
    const val BACKDRAFT_POWER = 0.6f
    const val HOMEWARD_LESS = 0.6f
    const val AFTERGLOW_DELAY = 0.2f
    const val AFTERGLOW_COOLDOWN = 1.5f

    const val BOLT_SPELL_MULT = 1.4f
    const val FLAME_WAVE_RANGE = 0.58f
    const val FLAME_WAVE_HALF_ANGLE = 0.87f
    const val FLAME_WAVE_SPELL_MULT = 1.6f

    fun skillSlots(level: Int): Int = when {
        level >= 12 -> 4
        level >= 5 -> 3
        else -> 2
    }

    fun supportSockets(level: Int): Int = when {
        level >= 12 -> 3
        level >= 6 -> 2
        level >= 2 -> 1
        else -> 0
    }

    /** Forms, and the place for a gem in Quench, open when the first act is done. */
    fun formSockets(act: ActOneProgress): Int = if (act.isComplete) 1 else 0

    fun fits(skill: SkillGemId, support: SupportGemId): Boolean =
        support.requiredTag == null || support.requiredTag in skill.tags

    /** Removes anything the hero may not use yet, so old or edited saves stay valid. */
    fun normalize(gems: GemLoadout, level: Int, formSockets: Int = 0): GemLoadout {
        val skills = gems.skills.distinct()
            .filter { gems.knows(it, level) }
            .take(skillSlots(level))
            .ifEmpty { listOf(SkillGemId.CLEAVE) }
        val used = mutableSetOf<SupportGemId>()
        val supports = SkillGemId.entries.associateWith { skill ->
            gems.supportsOf(skill)
                .filter { it in gems.owned && fits(skill, it) }
                .take(supportSockets(level))
                .filter { used.add(it) }
        }.filterValues { it.isNotEmpty() }
        return PassiveGems.clean(gems.copy(
            skills = skills, supports = supports, form =
            if (formSockets > 0) gems.form else QuenchForm.PLAIN,
            formGems = gems.formGems.filter { it in gems.owned && it in FORM_FITS }.take(formSockets).filter { used.add(it) }
        ), level)
    }

    /** Puts a skill on the bar or takes it off. The last skill always stays. */
    fun toggleSkill(gems: GemLoadout, skill: SkillGemId, level: Int): GemLoadout = when {
        !gems.knows(skill, level) -> gems
        skill in gems.skills -> if (gems.skills.size > 1) gems.copy(skills = gems.skills - skill) else gems
        gems.skills.size >= skillSlots(level) -> gems
        else -> PassiveGems.clean(gems.copy(skills = gems.skills + skill), level)
    }

    /**
     * Puts an ability in a place: 0 weapon, 1 gloves, 2 amulet, 3 cuirass. If it lies in another place the two change places.
     * Otherwise the one that lay there goes, and leaves the gems that fit.
     */
    fun seat(gems: GemLoadout, skill: SkillGemId, place: Int, level: Int): GemLoadout {
        if (!gems.knows(skill, level) || place !in 0 until skillSlots(level) || place > gems.skills.size) return gems
        if (place == gems.skills.size) return if (skill in gems.skills) gems else toggleSkill(gems, skill, level)
        val old = gems.skills[place]
        if (old == skill) return gems
        if (skill in gems.skills) return gems.copy(skills = gems.skills.map { if (it == old) skill else if (it == skill) old else it })
        val kept = gems.supportsOf(old).filter { fits(skill, it) }
        return PassiveGems.clean(gems.copy(
            skills = gems.skills.map { if (it == old) skill else it },
            supports = (gems.supports - old + (skill to kept)).filterValues { it.isNotEmpty() },
            placed = (gems.placed - old.name + (skill.name to gems.placed[old.name].orEmpty())).filterValues { it.isNotEmpty() }
        ), level)
    }

    /** Sockets or removes a support. There is one copy of each, so it moves from its old skill. */
    fun toggleSupport(gems: GemLoadout, skill: SkillGemId, support: SupportGemId, level: Int): GemLoadout {
        val here = gems.supportsOf(skill)
        if (support in here) return gems.copy(supports = gems.supports + (skill to (here - support)))
        if (support !in gems.owned || !fits(skill, support) || PassiveGems.used(gems, skill.name) >= supportSockets(level)) return gems
        val moved = gems.supports.mapValues { it.value - support }
        return gems.copy(supports = moved + (skill to (here + support)), formGems = gems.formGems - support)
    }

    /** The same for the place in Quench. */
    fun toggleFormGem(gems: GemLoadout, support: SupportGemId, sockets: Int): GemLoadout = when {
        support in gems.formGems -> gems.copy(formGems = gems.formGems - support)
        support !in gems.owned || support !in FORM_FITS || gems.formGems.size >= sockets -> gems
        else -> gems.copy(supports = gems.supports.mapValues { it.value - support }.filterValues { it.isNotEmpty() }, formGems = gems.formGems + support)
    }

    fun unlockedAt(level: Int): List<String> =
        SkillGemId.entries.filter { it.act == 0 && it.unlockLevel == level && level > 1 }.map { it.title }

    /** What a save from before supports were loot had opened by its level. */
    fun ownedByLevel(level: Int): Set<SupportGemId> = SupportGemId.entries.filter { it.level <= level }.toSet()

    /** True when an unlocked gem is lying unused and there is room for it. */
    fun hasSomethingToPlace(gems: GemLoadout, level: Int, formSockets: Int = 0): Boolean {
        val freeSkill = gems.skills.size < skillSlots(level) &&
            SkillGemId.entries.any { gems.knows(it, level) && it !in gems.skills }
        val freeSupport = SupportGemId.entries.any { s ->
            s in gems.owned && !gems.inUse(s) &&
                (gems.skills.any { fits(it, s) && PassiveGems.used(gems, it.name) < supportSockets(level) } || s in FORM_FITS && gems.formGems.size < formSockets)
        }
        return freeSkill || freeSupport || PassiveGems.loose(gems).any { g -> PassiveGems.open(gems).any { PassiveGems.fits(it, g.type) && PassiveGems.used(gems, it) < PassiveGems.sockets(it, level) } }
    }
}

/** The one damage calculation: base x (1 + all increased) x more x crit. */
object DamageMath {
    fun hit(base: Float, increased: Float = 0f, more: Float = 1f, critMult: Float = 1f): Int =
        (base * (1f + increased) * more * critMult).roundToInt().coerceAtLeast(1)
}

package com.example.data.models

/** What Quench turns into. The hero has one form at a time, and each act opens a new one. */
enum class QuenchForm(val title: String, val text: String) {
    PLAIN("Burst", "All the heat leaves at once. You are free the moment it is over."),
    BLADESTORM("Bladestorm", "The heat becomes blades that whirl around you while you walk. You take 40% less damage, but cannot strike or Dash. Press again to stop and keep the heat that is left. Afterwards the blade must rest before the next quench.")
}

/** A whirl that is running. Everything about it was decided when it began. */
data class Storm(
    val stage: HeatStage,
    val left: Float,
    val total: Float,
    val radius: Float,
    /** The power of one cut. */
    val power: Float,
    /** Heat when it began, and what is left when it has burned out. */
    val from: Float,
    val floor: Float,
    val tick: Float = 0f,
    /** Far Quench throws the storm: then it stays where it landed. */
    val x: Float? = null,
    val y: Float? = null,
    val touched: Set<Long> = emptySet(),
    val felled: Int = 0
) {
    val heat: Float get() = floor + (from - floor).coerceAtLeast(0f) * (left / total).coerceIn(0f, 1f)
}

/**
 * Bladestorm, the form of the second act. It spends the heat over time instead of at once.
 * Somebody who stands in it from start to end takes more than from a burst, but the hero has given up the Dash for it.
 */
object StormRules {
    const val TICK = 0.2f
    /** Everything it deals from start to end, against a plain burst of the same colour. */
    const val WHOLE = 1.7f
    /** It cannot be stopped before this, so that starting and stopping is never a trick. */
    const val LEAST = 0.4f
    /** Afterwards the blade rests this many times as long as it whirled, so it never whirls more than two fifths of the time. */
    const val REST = 1.5f
    const val PUSH = 0.35f
    /** The blades catch part of every blow, in return for the Dash. */
    const val TAKES = 0.6f
    /** Burns from a storm add up. This makes the whole come to what the gem says. */
    const val BURN = 0.7f

    fun seconds(stage: HeatStage): Float = when (stage) {
        HeatStage.COLD -> 0f
        HeatStage.RED -> 1.2f
        HeatStage.ORANGE -> 1.8f
        HeatStage.WHITE -> 2.6f
    }

    fun cuts(stage: HeatStage): Int = (seconds(stage) / TICK + 0.5f).toInt()

    fun canStop(s: Storm): Boolean = s.total - s.left >= LEAST

    /** What each colour does, for the menu. */
    fun heats(form: QuenchForm, stage: HeatStage): HeatMove = HeatMove(when (form) {
        QuenchForm.PLAIN -> when (stage) {
            HeatStage.COLD -> "Nothing to let go."
            HeatStage.RED -> "Throws everyone back, and Dash is ready."
            HeatStage.ORANGE -> "Breaks shells."
            HeatStage.WHITE -> "Clears the room. Stronger with every fold."
        }
        QuenchForm.BLADESTORM -> when (stage) {
            HeatStage.COLD -> "Nothing to let go."
            HeatStage.RED -> "Short. Shoves enemies away and knocks shots out of the air."
            HeatStage.ORANGE -> "Breaks every shell it touches."
            HeatStage.WHITE -> "Wide and long. Stuns the first time it cuts. Stronger with every fold."
        }
    })
}

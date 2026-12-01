package dev.kevin.kevetal.domain.campaign

import dev.kevin.kevetal.domain.generator.GenParams
import dev.kevin.kevetal.domain.generator.LevelGenerator
import dev.kevin.kevetal.domain.model.Level

/** Le marché du jour : une grille par jour, la même pour tout le monde (la graine est le jour). */
object Daily {
    private val PARAMS = GenParams(7, 7, density = 0.15, maxRun = 6, maxGivens = 4, extremes = 0.3)

    fun level(day: Long): Level = LevelGenerator.generate(PARAMS, seed(day))

    /** Graine du jour, affichée pour que la grille puisse être rejouée et vérifiée. */
    fun seed(day: Long): Long = DAY_SEED + day

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
}

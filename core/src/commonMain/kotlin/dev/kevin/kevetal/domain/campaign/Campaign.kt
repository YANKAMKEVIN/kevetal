package dev.kevin.kevetal.domain.campaign

import dev.kevin.kevetal.domain.generator.GenParams
import dev.kevin.kevetal.domain.generator.LevelGenerator
import dev.kevin.kevetal.domain.model.Level

/**
 * Une nouveauté de la route, annoncée à l'avance puis débloquée à son niveau : les étals de cinq paniers,
 * les marchés de sept colonnes, puis ceux de huit.
 */
enum class Feature(
    val level: Int,
) {
    LONG_RUNS(21),
    BIG_MARKET(31),
    GRAND_MARKET(51),
}

/** Ce que le premier passage d'un niveau apprend (une règle à la fois, par l'action). */
enum class Lesson { SUM, NO_REPEAT, CROSS, DRAFT }

/**
 * La route : 60 grilles en 6 marchés de 10. Les trois premières sont faites main (elles apprennent
 * les règles), les suivantes sont sorties du générateur puis figées dans [CampaignGrids], choisies pour
 * suivre la courbe de difficulté. Après la 60e, la route continue sans fin avec des grilles générées.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        HANDMADE.getOrNull(number - 1)?.let { return LevelCodec.decode(it) }
        if (number <= LEVELS) return LevelCodec.decode(CampaignGrids.ALL[number - HANDMADE.size - 1])
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Marché (0..5) du niveau ; au-delà de la route, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque marché. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    /** La grille [level] montre-t-elle la nouveauté [feature] ? */
    fun shows(
        feature: Feature,
        level: Level,
    ): Boolean =
        when (feature) {
            Feature.LONG_RUNS -> level.runs.any { it.length >= LONG_RUN }
            Feature.BIG_MARKET -> level.width >= BIG_WIDTH
            Feature.GRAND_MARKET -> level.width >= GRAND_WIDTH
        }

    fun seed(number: Int): Long = ENDLESS_SEED + number

    /** Réglages du générateur : la grille grandit de marché en marché, plus grande sur les niveaux corsés. */
    fun params(number: Int): GenParams {
        if (number > LEVELS) return ENDLESS
        val stage = STAGE_PARAMS[stage(number)]
        val step = (number - 1) % STAGE
        val big = isHard(number) || step >= BIG_FROM
        val (w, h) = if (big) stage.big else stage.small
        return GenParams(w, h, density = DENSITY, maxRun = stage.maxRun, maxGivens = MAX_GIVENS, extremes = stage.extremes)
    }

    private class StageParams(
        val small: Pair<Int, Int>,
        val big: Pair<Int, Int>,
        val maxRun: Int,
        val extremes: Double,
    )

    private const val LONG_RUN = 5
    private const val BIG_WIDTH = 7
    private const val GRAND_WIDTH = 8
    private const val ENDLESS_SEED = 70_000L
    private const val BIG_FROM = 6
    private const val DENSITY = 0.15
    private const val MAX_GIVENS = 4

    private val ENDLESS = GenParams(7, 8, density = DENSITY, maxRun = 6, maxGivens = MAX_GIVENS, extremes = 0.3)

    private val STAGE_PARAMS =
        listOf(
            StageParams(4 to 4, 5 to 5, maxRun = 4, extremes = 0.6),
            StageParams(5 to 5, 6 to 6, maxRun = 4, extremes = 0.5),
            StageParams(6 to 6, 6 to 7, maxRun = 5, extremes = 0.4),
            StageParams(7 to 7, 7 to 7, maxRun = 6, extremes = 0.3),
            StageParams(7 to 7, 7 to 8, maxRun = 6, extremes = 0.3),
            StageParams(8 to 8, 8 to 9, maxRun = 7, extremes = 0.2),
        )

    /** Grilles faites main : le total d'un étal, pas de répétition, puis les étals qui se croisent. */
    private val HANDMADE = listOf("###/#ac/#b4", "###/#13/#ba", "####/##12/#124/#34#")

    /** Nombre de grilles faites main en tête de route. */
    val handmade: Int get() = HANDMADE.size
}

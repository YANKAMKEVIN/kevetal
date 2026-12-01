package dev.kevin.kevetal.outils

import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.generator.LevelGenerator
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.solver.Solver
import java.io.File
import java.util.concurrent.Executors
import kotlin.test.Test

/**
 * Outil de conception : génère puis fige les grilles de la route (niveaux 4 à 60) en suivant la courbe
 * de difficulté (passes de déduction visées), et réécrit `CampaignGrids.kt`. À lancer avec `KEV_GRILLES=1`.
 */
class ChoisirGrilles {
    @Test
    fun `fige les grilles de la route`() {
        if (System.getenv("KEV_GRILLES") == null) return
        val first = Campaign.handmade + 1
        val pool = Executors.newFixedThreadPool(THREADS)
        val jobs = (first..Campaign.LEVELS).map { n -> n to pool.submit<Level> { choose(n) } }
        val grids = jobs.map { (n, job) -> job.get().also { report(n, it) } }
        pool.shutdown()
        val body = grids.joinToString("\n") { "            \"${LevelCodec.encode(it)}\"," }
        val text =
            """
            |package dev.kevin.kevetal.domain.campaign
            |
            |/** Grilles de la route, niveaux $first à ${Campaign.LEVELS} : générées puis figées par `outils/ChoisirGrilles`. */
            |internal object CampaignGrids {
            |    val ALL: List<String> =
            |        listOf(
            |$body
            |        )
            |}
            |
            """.trimMargin()
        File(System.getProperty("user.dir"), "src/commonMain/kotlin/dev/kevin/kevetal/domain/campaign/CampaignGrids.kt").writeText(text)
    }

    private fun report(
        n: Int,
        level: Level,
    ) {
        val d = Solver.deduce(level)
        val size = "${level.width}x${level.height}"
        println("niveau $n : $size, ${level.whites.size} paniers, ${level.givens.size} offerts, ${d.passes} passes (cible ${target(n)})")
    }

    private fun choose(n: Int): Level {
        val params = Campaign.params(n)
        val goal = target(n)
        var best: Level? = null
        var bestScore = Int.MAX_VALUE
        for (k in 0 until TRIES) {
            val level = LevelGenerator.generate(params, n * SEED_SPAN + k)
            val d = Solver.deduce(level)
            check(d.solved)
            val missing = Campaign.unlockedAt(n)?.let { !Campaign.shows(it, level) } ?: false
            val score = kotlin.math.abs(d.passes - goal) * PASS_WEIGHT + level.givens.size * GIVEN_WEIGHT + if (missing) MISSING else 0
            if (score < bestScore) {
                best = level
                bestScore = score
            }
            if (score == 0) break
        }
        return best!!
    }

    private companion object {
        const val THREADS = 3
        const val TRIES = 12
        const val MISSING = 1000
        const val SEED_SPAN = 1000L
        const val PASS_WEIGHT = 3
        const val GIVEN_WEIGHT = 2

        /** Passes de déduction visées : elles montent de marché en marché, plus encore sur les niveaux corsés. */
        fun target(n: Int): Int {
            val stage = Campaign.stage(n)
            val step = (n - 1) % Campaign.STAGE
            val base = 2 + stage + if (step >= 6) 1 else 0
            return base + if (Campaign.isHard(n)) 2 else 0
        }
    }
}

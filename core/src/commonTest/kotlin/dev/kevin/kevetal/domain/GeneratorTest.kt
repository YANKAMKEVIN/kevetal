package dev.kevin.kevetal.domain

import dev.kevin.kevetal.domain.generator.GenParams
import dev.kevin.kevetal.domain.generator.LevelGenerator
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeneratorTest {
    @Test
    fun `la meme graine donne la meme grille`() {
        val p = GenParams(6, 6, density = 0.15, maxRun = 5, maxGivens = 4)
        assertEquals(LevelGenerator.generate(p, 42), LevelGenerator.generate(p, 42))
    }

    @Test
    fun `chaque grille generee est valide et se resout sans deviner`() {
        for ((w, h) in listOf(4 to 4, 5 to 5, 6 to 7, 7 to 8)) {
            val p = GenParams(w, h, density = 0.15, maxRun = 5, maxGivens = 4)
            for (seed in 1L..4L) {
                val level = LevelGenerator.generate(p, seed)
                assertNull(Rules.validate(level), "$w x $h graine $seed")
                assertTrue(Solver.deduce(level).solved, "$w x $h graine $seed")
                assertTrue(level.runs.all { it.length <= 5 })
                assertEquals(w, level.width)
                assertEquals(h, level.height)
            }
        }
    }

    @Test
    fun `le plan est symetrique et borde de bois`() {
        val p = GenParams(7, 7, density = 0.2, maxRun = 6)
        val shape = assertNotNull((1..20).firstNotNullOfOrNull { LevelGenerator.shape(p, Mulberry32(it.toLong())) })
        for (y in 0 until 7) {
            for (x in 0 until 7) {
                val c = y * 7 + x
                if (x == 0 || y == 0) assertTrue(!shape[c])
                if (x > 0 && y > 0) assertEquals(shape[c], shape[(7 - y) * 7 + (7 - x)])
            }
        }
    }

    @Test
    fun `sans grille propre il offre des paniers - et en dernier recours tous`() {
        // Aucune forme ne peut remplir 100 % de l'intérieur avec des étals de 2 au plus sur 6 colonnes :
        // le générateur se rabat sur un plan simple et offre ce qu'il faut.
        val p = GenParams(6, 6, density = 0.0, maxRun = 2, minFill = 1.0)
        val level = LevelGenerator.generate(p, 3)
        assertTrue(Solver.deduce(level).solved)
        val square =
            LevelGenerator.withGivens(
                LevelGenerator.generate(GenParams(3, 3, density = 0.0, minFill = 0.0), 1).copy(givens = emptySet()),
                4,
            )
        assertNotNull(square)
        assertTrue(Solver.deduce(square).solved)
    }

    @Test
    fun `le remplissage ne repete aucun chiffre dans un etal`() {
        val p = GenParams(8, 9, density = 0.15, maxRun = 7)
        val rng = Mulberry32(9)
        val shape = assertNotNull((1..30).firstNotNullOfOrNull { LevelGenerator.shape(p, rng) })
        val values = assertNotNull(LevelGenerator.fill(p, shape, rng))
        val level =
            dev.kevin.kevetal.domain.model
                .Level(8, 9, values)
        assertNull(Rules.validate(level))
    }
}

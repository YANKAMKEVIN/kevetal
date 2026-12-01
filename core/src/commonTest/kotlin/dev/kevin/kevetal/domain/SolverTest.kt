package dev.kevin.kevetal.domain

import dev.kevin.kevetal.CROSS
import dev.kevin.kevetal.SQUARE
import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.solver.Digits
import dev.kevin.kevetal.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    @Test
    fun `les recettes d'un total`() {
        assertEquals(listOf(Digits.of(listOf(1, 3))), Digits.combos(2, 4))
        assertEquals(listOf(Digits.of(listOf(1, 2, 4))), Digits.combos(3, 7))
        assertEquals(3, Digits.combos(2, 7).size)
        assertEquals(1, Digits.combos(9, 45).size)
        assertTrue(Digits.combos(2, 2).isEmpty())
        assertTrue(Digits.combos(0, 3).isEmpty())
        assertTrue(Digits.combos(2, 50).isEmpty())
        assertEquals(listOf(2, 5, 9), Digits.list(Digits.of(listOf(9, 2, 5))))
        assertEquals(16, Digits.sum(Digits.of(listOf(9, 2, 5))))
        assertEquals(7, Digits.single(Digits.bit(7)))
        assertEquals(0, Digits.single(Digits.of(listOf(1, 2))))
        assertTrue(Digits.reachable(4, 2, 0))
        assertFalse(Digits.reachable(4, 2, Digits.bit(1)))
    }

    @Test
    fun `la deduction resout les petites grilles sans deviner`() {
        for (level in listOf(CROSS, LevelCodec.decode("###/#13/#ba"))) {
            val d = Solver.deduce(level)
            assertTrue(d.solved, LevelCodec.encode(level))
            assertFalse(d.contradiction)
            level.whites.forEach { assertEquals(level.solution[it], Digits.single(d.cands!![it])) }
            assertEquals(1, Solver.count(level))
        }
    }

    @Test
    fun `un carre ouvert a plusieurs solutions et la deduction le voit`() {
        // 2 x 2 tous vides, totaux 4 / 6 en ligne et 3 / 7 en colonne : 1 3 / 2 4 est la seule réponse.
        assertEquals(1, Solver.count(SQUARE))
        // Totaux symétriques : 1 2 / 2 1 et 2 1 / 1 2 conviennent tous deux.
        val twin = LevelCodec.decode("###/#12/#21")
        assertEquals(2, Solver.count(twin))
        assertEquals(2, Solver.count(twin, limit = 5))
        assertFalse(Solver.deduce(twin).solved)
    }

    @Test
    fun `des chiffres impossibles menent a une contradiction`() {
        val d = Solver.deduce(SQUARE, listOf(0, 0, 0, 0, 2, 2, 0, 0, 0))
        assertTrue(d.contradiction)
        assertNull(d.cands)
        assertFalse(d.solved)
        val bad = LevelCodec.decode("###/#ab/#ba")
        assertEquals(2, Solver.count(bad.copy(givens = emptySet())))
        assertEquals(1, Solver.count(bad))
    }
}

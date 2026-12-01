package dev.kevin.kevetal.scene

import dev.kevin.kevetal.CROSS
import dev.kevin.kevetal.domain.campaign.Campaign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardGeometryTest {
    @Test
    fun `la grille est centree et la bande des panneaux plus etroite`() {
        val g = BoardGeometry(400f, 600f, CROSS)
        assertTrue(g.left >= 0f && g.top >= 0f)
        assertEquals(400f - g.gridWidth, 2 * g.left, 0.01f)
        assertEquals(600f - g.gridHeight, 2 * g.top, 0.01f)
        val corner = g.box(0)
        assertEquals(g.cell * BoardGeometry.BORDER, corner.width, 0.01f)
        val basket = g.box(CROSS.index(2, 2))
        assertEquals(g.cell, basket.width, 0.01f)
        assertEquals(g.left + g.cell * (BoardGeometry.BORDER + 1), basket.left, 0.01f)
        assertEquals(CROSS.index(2, 2), g.hit(basket.center.x, basket.center.y))
        assertEquals(-1, g.hit(-5f, -5f))
    }

    @Test
    fun `sur un telephone de 360 dp les paniers font au moins 44 dp sur toutes les grilles de la route`() {
        // Surface du plateau sur un téléphone de 360 x 800 dp, une fois barres, pavé et outils posés.
        for (n in 1..Campaign.LEVELS) {
            val level = Campaign.level(n)
            val g = BoardGeometry(PHONE_WIDTH, BOARD_HEIGHT, level)
            assertTrue(g.cell >= MIN_TARGET, "niveau $n : cases de ${g.cell} dp")
        }
    }

    @Test
    fun `un panier vendu vole du panneau au compteur en arc`() {
        val g = BoardGeometry(400f, 600f, CROSS)
        val run = CROSS.runs.first()
        val start = g.flight(run.clue, 0f)
        assertEquals(g.box(run.clue).center, start)
        assertEquals(g.counter, g.flight(run.clue, 1f))
        val mid = g.flight(run.clue, 0.5f)
        assertTrue(mid.y < (start.y + g.counter.y) / 2)
    }

    @Test
    fun `les courbes d'animation partent de 0 et arrivent a 1`() {
        assertEquals(0f, BoardGeometry.pop(0f))
        assertEquals(1f, BoardGeometry.pop(1f), 0.001f)
        assertTrue(BoardGeometry.pop(0.55f) > 1.1f)
        assertEquals(0f, BoardGeometry.easeInOut(0f))
        assertEquals(1f, BoardGeometry.easeInOut(1f))
        assertEquals(0.5f, BoardGeometry.easeInOut(0.5f), 0.001f)
        assertEquals(1f, BoardGeometry.easeOut(1f))
    }

    private companion object {
        const val PHONE_WIDTH = 360f
        const val BOARD_HEIGHT = 440f
        const val MIN_TARGET = 44f
    }
}

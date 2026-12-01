package dev.kevin.kevetal.palette

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG AA), et couleurs d'état qui restent
 * distinctes pour les trois daltonismes (simulation de Machado, 2009 ; ΔE d'au moins 10).
 */
class PaletteTest {
    @Test
    fun `les textes ont un contraste d'au moins 4 -5 sur leurs fonds`() {
        Palette.TEXTS.forEach { (name, pair) ->
            val ratio = ColorMath.contrast(pair.first, pair.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les couleurs d'etat restent distinctes pour les trois daltonismes`() {
        val states = Palette.STATES.entries.toList()
        Vision.entries.forEach { vision ->
            for (i in states.indices) {
                for (j in i + 1 until states.size) {
                    val d = ColorMath.deltaE(states[i].value, states[j].value, vision)
                    assertTrue(d >= MIN_DISTANCE, "$vision : ${states[i].key} et ${states[j].key} trop proches ($d)")
                }
            }
        }
    }

    @Test
    fun `les calculs de couleur sont justes sur les cas connus`() {
        assertEquals(21.0, ColorMath.contrast(Palette.WHITE, 0xFF000000), 0.01)
        assertEquals(1.0, ColorMath.contrast(Palette.INK, Palette.INK), 0.0001)
        assertEquals(0.0, ColorMath.deltaE(Palette.GOLD, Palette.GOLD, Vision.DEUTAN), 0.0001)
        assertEquals(100.0, ColorMath.seen(Palette.WHITE, Vision.NORMAL)[0], 0.1)
        assertTrue(ColorMath.deltaE(0xFFFF0000, 0xFF00FF00) > ColorMath.deltaE(0xFFFF0000, 0xFF00FF00, Vision.DEUTAN))
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val MIN_DISTANCE = 10.0
    }
}

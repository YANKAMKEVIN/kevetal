package dev.kevin.kevetal.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.kevin.kevetal.palette.ColorMath
import dev.kevin.kevetal.palette.Palette
import dev.kevin.kevetal.palette.Vision
import dev.kevin.kevetal.ui.game.Fruit
import dev.kevin.kevetal.ui.theme.EtalColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette de l'écran est celle que vérifient les tests du moteur (contraste, daltonisme) ; ici on
 * s'assure qu'elle n'a pas dérivé, que les textes du plateau se lisent, et que les fruits restent
 * distincts entre eux (ils habillent le chiffre, toujours écrit).
 */
class PaletteTest {
    private fun argb(c: Color): Long = c.toArgb().toLong() and 0xFFFFFFFFL

    @Test
    fun `les couleurs de l'ecran sont celles de la palette verifiee`() {
        assertEquals(Palette.CREAM, argb(EtalColors.Cream))
        assertEquals(Palette.INK, argb(EtalColors.Ink))
        assertEquals(Palette.ACTION, argb(EtalColors.Action))
        assertEquals(Palette.DANGER, argb(EtalColors.Danger))
        assertEquals(Palette.GOLD, argb(EtalColors.Gold))
        assertEquals(Palette.BASKET, argb(EtalColors.Basket))
        assertEquals(Palette.WOOD_DARK, argb(EtalColors.WoodDark))
    }

    @Test
    fun `les chiffres et les totaux du plateau se lisent`() {
        val pairs =
            listOf(
                "chiffre sur osier" to (EtalColors.Ink to EtalColors.Basket),
                "chiffre sur panier offert" to (EtalColors.Ink to EtalColors.Given),
                "brouillon sur osier" to (EtalColors.InkSoft to EtalColors.Basket),
                "total sur bois" to (EtalColors.Paper to EtalColors.WoodDark),
                "total sur pastille rouge" to (EtalColors.Paper to EtalColors.Danger),
                "chiffre sur touche" to (EtalColors.Ink to EtalColors.Paper),
                "chiffre sur touche montree" to (EtalColors.Ink to EtalColors.Gold),
            )
        pairs.forEach { (name, colors) ->
            val ratio = ColorMath.contrast(argb(colors.first), argb(colors.second))
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `l'habillage d'osier et d'etiquettes se lit`() {
        val pairs =
            listOf(
                "texte sur la natte" to (EtalColors.Ink to EtalColors.Mat),
                "icône d'outil sur l'osier" to (EtalColors.Ink to EtalColors.Osier),
                "verbe bleu sur étiquette" to (EtalColors.Action to EtalColors.Paper),
                "prix rouge sur étiquette" to (EtalColors.Danger to EtalColors.Paper),
                "conseil sur toile bleue" to (EtalColors.Paper to EtalColors.Action),
                "avertissement sur toile rouge" to (EtalColors.Paper to EtalColors.Danger),
                "titre de victoire sur le voile" to (EtalColors.Paper to Color(Palette.SCRIM_OPAQUE)),
            )
        pairs.forEach { (name, colors) ->
            val ratio = ColorMath.contrast(argb(colors.first), argb(colors.second))
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
        assertEquals(Palette.OSIER, argb(EtalColors.Osier))
        assertEquals(Palette.MAT, argb(EtalColors.Mat))
    }

    @Test
    fun `les fruits se distinguent entre eux`() {
        for (a in Fruit.entries) {
            for (b in Fruit.entries) {
                if (a.ordinal >= b.ordinal) continue
                val d = ColorMath.deltaE(argb(a.main), argb(b.main), Vision.NORMAL)
                assertTrue(d >= FRUIT_DISTANCE, "$a et $b trop proches ($d)")
            }
        }
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val FRUIT_DISTANCE = 10.0
    }
}

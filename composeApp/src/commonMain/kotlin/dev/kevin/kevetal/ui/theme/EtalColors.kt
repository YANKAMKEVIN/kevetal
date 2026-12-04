package dev.kevin.kevetal.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevetal.palette.Palette

/**
 * Couleurs du marché, tirées de [Palette] (vérifiée par les tests du moteur) : l'osier tressé, le
 * papier des étiquettes, l'encre brune, le bleu des teinturières pour seule couleur d'action, le rouge
 * des prix et de la ficelle, le bois sombre des panneaux.
 */
object EtalColors {
    val Cream = Color(Palette.CREAM)
    val CreamDeep = Color(Palette.CREAM_DEEP)
    val Line = Color(Palette.LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_SOFT).copy(alpha = 0.4f)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Gold = Color(Palette.GOLD)
    val GoldDeep = Color(Palette.GOLD_DEEP)
    val Danger = Color(Palette.DANGER)
    val Leaf = Color(Palette.LEAF)
    val Wood = Color(Palette.WOOD)
    val WoodDark = Color(Palette.WOOD_DARK)
    val Basket = Color(Palette.BASKET)
    val BasketDark = Color(Palette.BASKET_DARK)
    val Given = Color(Palette.GIVEN)
    val White = Color(Palette.WHITE)
    val Osier = Color(Palette.OSIER)
    val OsierLight = Color(Palette.OSIER_LIGHT)
    val OsierShade = Color(Palette.OSIER_SHADE)
    val OsierGap = Color(Palette.OSIER_GAP)
    val Mat = Color(Palette.MAT)
    val MatLight = Color(Palette.MAT_LIGHT)
    val MatShade = Color(Palette.MAT_SHADE)
    val MatGap = Color(Palette.MAT_GAP)

    /** Ombre portée des étiquettes et des paniers sur la natte. */
    val Shadow = Color(0x61321905)

    /** Liseré du papier des étiquettes. */
    val LabelEdge = Color(0x73785020)
    val Scrim = Color(Palette.SCRIM_OPAQUE).copy(alpha = 0.72f)
}

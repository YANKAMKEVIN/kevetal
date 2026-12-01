package dev.kevin.kevetal.ui.game

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density

/**
 * Les textes du plateau (chiffres des paniers, brouillon, totaux des panneaux), mesurés une seule fois
 * par taille de case : une image d'animation ne fait que les poser.
 */
class Glyphs(
    private val measurer: TextMeasurer,
    style: TextStyle,
    cell: Float,
    density: Density,
) {
    private val digitStyle = style.copy(fontSize = with(density) { (cell * DIGIT).toSp() })
    private val noteStyle = style.copy(fontSize = with(density) { (cell * NOTE).toSp() })
    private val clueStyle = style.copy(fontSize = with(density) { (cell * CLUE).toSp() })
    private val digits = (0..9).map { measurer.measure("$it", digitStyle) }
    private val notes = (0..9).map { measurer.measure("$it", noteStyle) }
    private val clues = HashMap<Int, TextLayoutResult>()

    fun digit(d: Int): TextLayoutResult = digits[d.coerceIn(0, 9)]

    fun note(d: Int): TextLayoutResult = notes[d.coerceIn(0, 9)]

    fun clue(sum: Int): TextLayoutResult = clues.getOrPut(sum) { measurer.measure("$sum", clueStyle) }

    private companion object {
        const val DIGIT = 0.4f
        const val NOTE = 0.2f
        const val CLUE = 0.26f
    }
}

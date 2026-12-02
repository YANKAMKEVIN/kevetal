package dev.kevin.kevetal.ui.game

import androidx.compose.runtime.Composable
import dev.kevin.kevetal.domain.solver.Digits
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.cell_empty
import dev.kevin.kevetal.resources.cell_given
import dev.kevin.kevetal.resources.cell_notes
import dev.kevin.kevetal.resources.cell_repeated
import dev.kevin.kevetal.resources.cell_selected
import dev.kevin.kevetal.resources.cell_value
import dev.kevin.kevetal.ui.text.digitList
import dev.kevin.kevetal.ui.text.fruitName
import dev.kevin.kevetal.ui.text.joinList
import org.jetbrains.compose.resources.stringResource

/**
 * Ce qu'un lecteur d'écran dit d'un panier : sa place, son chiffre et ses fruits, puis ce que
 * l'écran montre par la couleur (offert, sélectionné, répété), jamais laissé à la couleur seule.
 */
@Composable
fun cellLabel(
    cell: Int,
    state: GameUiState,
): String {
    val game = state.game
    val level = game.level
    val row = level.y(cell)
    val col = level.x(cell)
    val value = game.values[cell]
    val parts = ArrayList<String>()
    parts +=
        if (value == 0) {
            stringResource(Res.string.cell_empty, row, col)
        } else {
            stringResource(Res.string.cell_value, row, col, value, stringResource(fruitName(value)))
        }
    if (game.isGiven(cell)) parts += stringResource(Res.string.cell_given)
    if (cell == state.selected) parts += stringResource(Res.string.cell_selected)
    if (cell in state.duplicates) parts += stringResource(Res.string.cell_repeated)
    val notes = game.notes[cell]
    if (value == 0 && notes != 0) parts += stringResource(Res.string.cell_notes, digitList(Digits.list(notes)))
    return joinList(parts)
}

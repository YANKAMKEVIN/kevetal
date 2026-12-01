package dev.kevin.kevetal.game

import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.domain.session.Hints

/**
 * La main du tutoriel : sans ambiguïté, elle montre une seule cible à la fois. Au premier niveau, la
 * touche du chiffre qui manque (il se gagne en un geste) ; ensuite, le panier qui se déduit le plus
 * simplement (le joueur choisit le chiffre) ; au niveau du brouillon, le bouton Brouillon.
 */
object Tutor {
    fun pointer(
        lesson: Lesson?,
        state: GameState,
        selected: Int?,
        draft: Boolean,
    ): Pointer? {
        if (lesson == null || state.status != Status.PLAYING) return null
        return when (lesson) {
            Lesson.SUM -> selected?.takeIf { state.values[it] == 0 }?.let { Pointer.Key(state.level.solution[it]) }
            Lesson.NO_REPEAT, Lesson.CROSS -> next(state)?.takeIf { it != selected }?.let { Pointer.Cell(it) }
            Lesson.DRAFT -> if (!draft && state.notes.all { it == 0 }) Pointer.Draft else null
        }
    }

    /** Le panier à remplir ensuite : celui que l'indice désignerait. */
    private fun next(state: GameState): Int? =
        when (val hint = Hints.hintFor(state)) {
            is Hint.Deduce -> hint.cell
            is Hint.Draft -> hint.cell
            is Hint.Wrong -> hint.cell
            is Hint.Recipe ->
                state.level.runs[hint.run]
                    .cells
                    .first { state.values[it] == 0 }
            is Hint.Repeat, Hint.None -> null
        }
}

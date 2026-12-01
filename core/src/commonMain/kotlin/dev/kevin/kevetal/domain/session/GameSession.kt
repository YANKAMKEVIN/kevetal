package dev.kevin.kevetal.domain.session

import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.solver.Digits

/**
 * Partie en cours, telle qu'on la sauvegarde : les chiffres posés et le brouillon de chaque case,
 * l'aide utilisée et les grilles pleines mais fausses.
 */
data class SavedRun(
    val values: List<Int> = emptyList(),
    val notes: List<Int> = emptyList(),
    val hints: Int = 0,
    val mistakes: Int = 0,
)

/**
 * Une partie sur une grille : état courant, historique pour annuler (gratuit et illimité, même après
 * une grille fausse), indices et décompte de l'aide pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()

    var state: GameState = restore(level, saved) ?: Rules.initial(level)
        private set

    var hints: Int = saved.hints
        private set

    var mistakes: Int = saved.mistakes
        private set

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    /** Un panier a été touché depuis le début (le bouton Recommencer a un sens). */
    val touched: Boolean get() = state != Rules.initial(level)

    fun place(
        cell: Int,
        digit: Int,
    ): MoveResult = apply(Rules.place(state, cell, digit))

    fun erase(cell: Int): MoveResult = apply(Rules.erase(state, cell))

    fun note(
        cell: Int,
        digit: Int,
    ): MoveResult = apply(Rules.toggleNote(state, cell, digit))

    private fun apply(result: MoveResult): MoveResult {
        if (result is MoveResult.Moved) {
            history += state
            state = result.state
            if (state.status == Status.LOST) mistakes++
        }
        return result
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        return true
    }

    fun restart() {
        history.clear()
        state = Rules.initial(level)
    }

    fun snapshot(): SavedRun = SavedRun(state.values, state.notes, hints, mistakes)

    /** Compte un indice demandé (il coûte des étoiles). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 sans indice ni grille fausse, 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && mistakes == 0 -> 3
            hints == 0 -> 2
            else -> 1
        }

    private companion object {
        /** Relit une partie gardée ; `null` si elle ne correspond pas à la grille (abîmée, autre version). */
        fun restore(
            level: Level,
            saved: SavedRun,
        ): GameState? {
            val values = saved.values
            if (values.size != level.size) return null
            val fits =
                values.indices.all { i ->
                    val v = values[i]
                    when {
                        !level.isWhite(i) -> v == 0
                        i in level.givens -> v == level.solution[i]
                        else -> v in 0..9
                    }
                }
            if (!fits) return null
            val notes =
                if (saved.notes.size == level.size) {
                    saved.notes.mapIndexed { i, n -> if (level.isWhite(i) && values[i] == 0) n and Digits.ALL else 0 }
                } else {
                    List(level.size) { 0 }
                }
            return Rules.evaluate(GameState(level, values, notes, Status.PLAYING))
        }
    }
}

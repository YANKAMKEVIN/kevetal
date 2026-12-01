package dev.kevin.kevetal.domain.rules

import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.Mistake
import dev.kevin.kevetal.domain.model.MistakeKind
import dev.kevin.kevetal.domain.model.MoveEvent
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.Run
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.solver.Digits

/**
 * Règles du marché.
 *  - Chaque panier reçoit un chiffre de 1 à 9 (autant de fruits).
 *  - Un étal atteint exactement le total de son panneau, sans jamais répéter un chiffre.
 *  - Gagné quand tous les paniers sont remplis et tous les étals justes ; si la grille est pleine
 *    mais fausse, la partie s'arrête sur la règle enfreinte (un toucher pour annuler).
 */
object Rules {
    fun initial(level: Level): GameState {
        val values = List(level.size) { if (it in level.givens) level.solution[it] else 0 }
        return evaluate(GameState(level, values, List(level.size) { 0 }, Status.PLAYING))
    }

    /** Le joueur pose [digit] dans le panier [cell]. */
    fun place(
        state: GameState,
        cell: Int,
        digit: Int,
    ): MoveResult {
        val level = state.level
        if (state.status != Status.PLAYING || !level.isWhite(cell) || digit !in 1..9) return MoveResult.Ignored
        if (state.isGiven(cell)) return MoveResult.Locked(cell)
        val previous = state.values[cell]
        if (previous == digit) return MoveResult.Ignored
        val values = state.values.toMutableList()
        values[cell] = digit
        // Le chiffre posé disparaît du brouillon des paniers voisins : il n'y est plus possible.
        val notes = state.notes.toMutableList()
        notes[cell] = 0
        level.runsOf(cell).forEach { run -> run.cells.forEach { notes[it] = notes[it] and Digits.bit(digit).inv() } }
        val next = GameState(level, values, notes, Status.PLAYING)
        val events = ArrayList<MoveEvent>()
        events += MoveEvent.Placed(cell, digit, previous)
        level.runsOf(cell).forEach { run ->
            if (runState(next, run) == RunState.SOLD && runState(state, run) != RunState.SOLD) events += MoveEvent.Sold(run.id)
        }
        return MoveResult.Moved(evaluate(next), events)
    }

    /** Vide le panier [cell] ; s'il est déjà vide, efface son brouillon. */
    fun erase(
        state: GameState,
        cell: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING || !state.level.isWhite(cell)) return MoveResult.Ignored
        if (state.isGiven(cell)) return MoveResult.Locked(cell)
        val digit = state.values[cell]
        if (digit == 0 && state.notes[cell] == 0) return MoveResult.Ignored
        val next =
            if (digit != 0) {
                state.copy(values = state.values.toMutableList().also { it[cell] = 0 })
            } else {
                state.copy(notes = state.notes.toMutableList().also { it[cell] = 0 })
            }
        return MoveResult.Moved(evaluate(next), listOf(MoveEvent.Erased(cell, digit)))
    }

    /** Ajoute ou retire [digit] du brouillon d'un panier vide. */
    fun toggleNote(
        state: GameState,
        cell: Int,
        digit: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING || !state.level.isWhite(cell) || digit !in 1..9) return MoveResult.Ignored
        if (state.isGiven(cell)) return MoveResult.Locked(cell)
        if (state.values[cell] != 0) return MoveResult.Ignored
        val on = !state.hasNote(cell, digit)
        val notes = state.notes.toMutableList()
        notes[cell] = notes[cell] xor Digits.bit(digit)
        return MoveResult.Moved(state.copy(notes = notes), listOf(MoveEvent.Noted(cell, digit, on)))
    }

    /** État d'un étal d'après les chiffres posés. */
    fun runState(
        state: GameState,
        run: Run,
    ): RunState {
        var used = 0
        var placed = 0
        var empty = 0
        for (cell in run.cells) {
            val v = state.values[cell]
            if (v == 0) {
                empty++
            } else {
                if (used and Digits.bit(v) != 0) return RunState.DUPLICATE
                used = used or Digits.bit(v)
                placed += v
            }
        }
        return when {
            empty == 0 -> if (placed == run.sum) RunState.SOLD else RunState.WRONG
            !Digits.reachable(run.sum - placed, empty, used) -> RunState.OVER
            else -> RunState.OPEN
        }
    }

    /** Paniers où un chiffre est répété dans un même étal (montrés tout de suite au joueur). */
    fun duplicates(state: GameState): Set<Int> {
        val cells = HashSet<Int>()
        for (run in state.level.runs) {
            val byDigit = run.cells.filter { state.values[it] != 0 }.groupBy { state.values[it] }
            byDigit.values.filter { it.size > 1 }.forEach { cells += it }
        }
        return cells
    }

    /** Fixe l'issue : en cours tant qu'un panier est vide, puis gagné ou arrêté sur la première règle enfreinte. */
    fun evaluate(state: GameState): GameState {
        if (state.empty > 0) return state.copy(status = Status.PLAYING, mistake = null)
        val broken = state.level.runs.firstOrNull { runState(state, it) != RunState.SOLD }
        return if (broken == null) {
            state.copy(status = Status.WON, mistake = null)
        } else {
            val kind = if (runState(state, broken) == RunState.DUPLICATE) MistakeKind.DUPLICATE else MistakeKind.SUM
            state.copy(status = Status.LOST, mistake = Mistake(kind, broken.id))
        }
    }

    /** Une grille est valide si elle est bordée de bois et que chaque panier est dans deux étals de 2 à 9 cases. */
    fun validate(level: Level): String? {
        val border = (0 until level.width).map { level.index(it, 0) } + (0 until level.height).map { level.index(0, it) }
        return when {
            level.solution.size != level.size -> "Taille incohérente"
            level.solution.any { it !in 0..9 } -> "Chiffre hors de 1 à 9"
            border.any { level.isWhite(it) } -> "Bord sans panneau"
            level.whites.isEmpty() -> "Aucun panier"
            level.whites.any { level.acrossOf[it] < 0 || level.downOf[it] < 0 } -> "Panier hors d'un étal"
            level.givens.any { !level.isWhite(it) } -> "Panier offert sur du bois"
            level.runs.any { run ->
                run.cells
                    .map { level.solution[it] }
                    .toSet()
                    .size != run.length
            } -> "Chiffre répété"
            else -> null
        }
    }
}

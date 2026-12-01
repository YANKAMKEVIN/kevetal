package dev.kevin.kevetal.domain.session

import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Run
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.solver.Digits
import dev.kevin.kevetal.domain.solver.RunFilter
import dev.kevin.kevetal.domain.solver.Solver

/** Pourquoi un seul chiffre tient dans ce panier. */
enum class HintReason {
    /** Il ne manque qu'un panier à l'étal : le compte se fait de tête. */
    LAST_ONE,

    /** L'étal à lui seul ne laisse qu'un chiffre ici (recette unique, chiffre obligatoire). */
    RUN_FORCED,

    /** Les deux étals qui se croisent n'ont qu'un chiffre en commun. */
    CROSSING,
}

/**
 * Un indice qui explique le raisonnement sans jouer à la place du joueur : il désigne le panier ou
 * l'étal et dit pourquoi, mais ne pose jamais le chiffre.
 */
sealed interface Hint {
    /** Un panier se déduit d'un seul coup d'œil. */
    data class Deduce(
        val cell: Int,
        val reason: HintReason,
        /** Étal qui porte le raisonnement. */
        val run: Int,
        /** Chiffres que permet l'étal en ligne, puis l'étal en colonne (pour CROSSING). */
        val across: List<Int>,
        val down: List<Int>,
    ) : Hint

    /** Un étal n'a qu'une recette possible : ses chiffres sont connus, pas encore leur place. */
    data class Recipe(
        val run: Int,
        val digits: List<Int>,
    ) : Hint

    /** Plus rien d'évident : les candidats du panier le plus serré, à noter au brouillon. */
    data class Draft(
        val cell: Int,
        val digits: List<Int>,
    ) : Hint

    /** Un chiffre est répété dans un étal. */
    data class Repeat(
        val run: Int,
        val digit: Int,
    ) : Hint

    /** Un chiffre posé ne mène pas à la solution : il faut l'effacer. */
    data class Wrong(
        val cell: Int,
    ) : Hint

    data object None : Hint
}

/** Le moteur d'indices : du plus simple au plus profond. */
object Hints {
    fun hintFor(state: GameState): Hint {
        mistake(state)?.let { return it }
        if (state.empty == 0) return Hint.None
        val level = state.level
        val filter = RunFilter()
        val byRun = level.runs.map { runAlone(state, it, filter) }
        val alone = IntArray(level.size)
        for (cell in level.whites) {
            if (state.values[cell] != 0) continue
            alone[cell] = local(level.runs[level.acrossOf[cell]], cell, byRun) and local(level.runs[level.downOf[cell]], cell, byRun)
        }
        return lastOne(state) ?: single(state, alone, byRun) ?: recipe(state) ?: draft(state, alone)
    }

    /** Une erreur à corriger d'abord : un chiffre en double, puis un chiffre faux. */
    private fun mistake(state: GameState): Hint? {
        val level = state.level
        val run = level.runs.firstOrNull { Rules.runState(state, it) == RunState.DUPLICATE }
        if (run != null) {
            val digit =
                run.cells
                    .map { state.values[it] }
                    .filter { it != 0 }
                    .groupBy { it }
                    .entries
                    .first { it.value.size > 1 }
                    .key
            return Hint.Repeat(run.id, digit)
        }
        return level.whites.firstOrNull { state.values[it] != 0 && state.values[it] != level.solution[it] }?.let { Hint.Wrong(it) }
    }

    private fun local(
        run: Run,
        cell: Int,
        byRun: List<IntArray>,
    ): Int = byRun[run.id][run.cells.indexOf(cell)]

    /** Un panier où un seul chiffre tient, d'après son étal seul ou d'après le croisement des deux. */
    private fun single(
        state: GameState,
        alone: IntArray,
        byRun: List<IntArray>,
    ): Hint? {
        val level = state.level
        val cell = level.whites.firstOrNull { state.values[it] == 0 && Digits.count(alone[it]) == 1 } ?: return null
        val across = level.runs[level.acrossOf[cell]]
        val down = level.runs[level.downOf[cell]]
        val a = local(across, cell, byRun)
        val d = local(down, cell, byRun)
        return when {
            Digits.count(a) == 1 -> Hint.Deduce(cell, HintReason.RUN_FORCED, across.id, Digits.list(a), Digits.list(d))
            Digits.count(d) == 1 -> Hint.Deduce(cell, HintReason.RUN_FORCED, down.id, Digits.list(a), Digits.list(d))
            else -> Hint.Deduce(cell, HintReason.CROSSING, across.id, Digits.list(a), Digits.list(d))
        }
    }

    /** Plus rien d'évident : le panier le plus serré et ses candidats, à noter au brouillon. */
    private fun draft(
        state: GameState,
        alone: IntArray,
    ): Hint {
        val level = state.level
        val cands = Solver.deduce(level, state.values).cands ?: return Hint.None
        val open = level.whites.filter { state.values[it] == 0 }
        val tight = open.minBy { Digits.count(cands[it] and alone[it]) }
        return Hint.Draft(tight, Digits.list(cands[tight] and alone[tight]))
    }

    /** Un étal auquel il ne manque qu'un panier. */
    private fun lastOne(state: GameState): Hint? {
        val level = state.level
        val run = level.runs.firstOrNull { r -> r.cells.count { state.values[it] == 0 } == 1 } ?: return null
        val cell = run.cells.first { state.values[it] == 0 }
        return Hint.Deduce(cell, HintReason.LAST_ONE, run.id, emptyList(), emptyList())
    }

    /** Un étal d'au moins deux paniers vides dont la recette est unique. */
    private fun recipe(state: GameState): Hint? {
        for (run in state.level.runs) {
            val empty = run.cells.filter { state.values[it] == 0 }
            if (empty.size < 2) continue
            val used = Digits.of(run.cells.map { state.values[it] }.filter { it != 0 })
            val placed = Digits.sum(used)
            val combos = Digits.combos(empty.size, run.sum - placed).filter { it and used == 0 }
            if (combos.size == 1) return Hint.Recipe(run.id, Digits.list(combos.single()))
        }
        return null
    }

    /** Candidats de chaque panier de l'étal, d'après ses seuls chiffres posés. */
    private fun runAlone(
        state: GameState,
        run: Run,
        filter: RunFilter,
    ): IntArray {
        val local = IntArray(run.length) { i -> state.values[run.cells[i]].let { if (it != 0) Digits.bit(it) else Digits.ALL } }
        return filter.filter(run.sum, local) ?: IntArray(run.length)
    }
}

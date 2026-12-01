package dev.kevin.kevetal.domain.model

enum class Status { PLAYING, WON, LOST }

/** Règle enfreinte quand tous les paniers sont remplis mais que la grille est fausse. */
enum class MistakeKind {
    /** Deux fois le même chiffre dans un étal. */
    DUPLICATE,

    /** Un étal n'atteint pas (ou dépasse) son total. */
    SUM,
}

data class Mistake(
    val kind: MistakeKind,
    val run: Int,
)

/** Où en est un étal. */
enum class RunState {
    /** Des paniers vides, rien d'impossible pour l'instant. */
    OPEN,

    /** Deux paniers portent le même chiffre. */
    DUPLICATE,

    /** Le total est déjà dépassé, ou ne peut plus être atteint avec les paniers restants. */
    OVER,

    /** Plein, mais le total n'y est pas. */
    WRONG,

    /** Plein et juste : l'étal est vendu. */
    SOLD,
}

/**
 * État d'une partie : le chiffre de chaque case ([values], 0 si vide), le brouillon des candidats
 * ([notes], un bit par chiffre de 1 à 9), et l'issue.
 */
data class GameState(
    val level: Level,
    val values: List<Int>,
    val notes: List<Int>,
    val status: Status,
    val mistake: Mistake? = null,
) {
    /** Paniers encore vides. */
    val empty: Int get() = level.whites.count { values[it] == 0 }

    fun isGiven(cell: Int): Boolean = cell in level.givens

    fun hasNote(
        cell: Int,
        digit: Int,
    ): Boolean = notes[cell] and (1 shl digit) != 0
}

/** Ce qui s'est passé pendant un coup (l'écran l'anime tel quel). */
sealed interface MoveEvent {
    data class Placed(
        val cell: Int,
        val digit: Int,
        /** Chiffre remplacé, ou 0. */
        val previous: Int,
    ) : MoveEvent

    data class Erased(
        val cell: Int,
        val digit: Int,
    ) : MoveEvent

    data class Noted(
        val cell: Int,
        val digit: Int,
        val on: Boolean,
    ) : MoveEvent

    /** Un étal vient d'être rempli juste. */
    data class Sold(
        val run: Int,
    ) : MoveEvent
}

/** Résultat d'un geste du joueur. */
sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val events: List<MoveEvent>,
    ) : MoveResult

    /** Le panier est déjà rempli d'avance : il ne bouge pas. */
    data class Locked(
        val cell: Int,
    ) : MoveResult

    /** Geste sans objet (case bois, partie finie, rien à effacer). */
    data object Ignored : MoveResult
}

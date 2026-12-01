package dev.kevin.kevetal.game

import dev.kevin.kevetal.domain.campaign.Feature
import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Mistake
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.session.Hint

/** Ce qu'on joue : un niveau de la route, ou le marché du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Niveaux restants avant le prochain coffre (route seulement). */
        val toChest: Int,
        /** Marché dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce marché du jour, ou 0 sur la route. */
        val streak: Int,
        /** Étals vendus dans la grille (la phrase de victoire les nomme). */
        val sold: Int,
    ) : Overlay

    data class Lost(
        val mistake: Mistake,
    ) : Overlay
}

/** Ce que montre la main du tutoriel. */
sealed interface Pointer {
    data class Cell(
        val index: Int,
    ) : Pointer

    data class Key(
        val digit: Int,
    ) : Pointer

    data object Draft : Pointer
}

/** Un panier offert touché : l'écran le fait trembler et dit pourquoi. */
data class LockedTap(
    val cell: Int,
    /** Change à chaque toucher, pour rejouer l'effet. */
    val stamp: Int,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    /** Panier sélectionné, où va le prochain chiffre. */
    val selected: Int? = null,
    /** Mode brouillon : les chiffres tapés sont notés comme candidats. */
    val draft: Boolean = false,
    val canUndo: Boolean = false,
    val canRestart: Boolean = false,
    /** État de chaque étal (dans l'ordre de `level.runs`). */
    val runs: List<RunState> = emptyList(),
    /** Paniers dont le chiffre est répété dans un étal. */
    val duplicates: Set<Int> = emptySet(),
    val hint: Hint? = null,
    val locked: LockedTap? = null,
    val lesson: Lesson? = null,
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    /** Graine de la grille générée (marché du jour, au-delà de la route), affichée pour la rejouer ; sinon `null`. */
    val seed: Long? = null,
) {
    val sold: Int get() = runs.count { it == RunState.SOLD }
}

sealed interface GameEvent {
    data class CellTapped(
        val cell: Int,
    ) : GameEvent

    data class DigitTapped(
        val digit: Int,
    ) : GameEvent

    data object EraseClicked : GameEvent

    data object DraftToggled : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Un chiffre posé : une note par chiffre. */
    fun place(digit: Int)

    fun erase()

    fun note()

    /** Un étal vendu arrive au compteur. */
    fun sold()

    fun locked()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun place(digit: Int) = Unit

        override fun erase() = Unit

        override fun note() = Unit

        override fun sold() = Unit

        override fun locked() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}

package dev.kevin.kevetal.game

import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.campaign.Daily
import dev.kevin.kevetal.domain.campaign.Feature
import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.session.GameSession
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.domain.session.Hints
import dev.kevin.kevetal.domain.session.SavedRun
import dev.kevin.kevetal.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevetal.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevetal.domain.usecase.RecordWinUseCase
import dev.kevin.kevetal.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevetal.domain.usecase.SaveRunUseCase
import dev.kevin.kevetal.scene.BoardScene
import dev.kevin.kevetal.scene.Cue
import dev.kevin.kevetal.scene.CueKind
import dev.kevin.kevetal.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul des indices. */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes aux règles, programme la scène animée
 * et les sons, sauvegarde à chaque coup, guide le tutoriel et présente victoire ou grille fausse une fois
 * les animations du dernier coup lancées.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var lockedStamp = 0
    private var outcome: Job? = null

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state) }
        val seed =
            when (mode) {
                is GameMode.Daily -> Daily.seed(mode.day)
                is GameMode.Route -> if (mode.number > Campaign.LEVELS) Campaign.seed(mode.number) else null
            }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state, selected = startCell(), seed = seed)))
        state = mutable.asStateFlow()
        if (session.state.status == Status.LOST) lost()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.CellTapped -> select(event.cell)
            is GameEvent.DigitTapped -> digit(event.digit)
            GameEvent.EraseClicked -> act { session.erase(it) }
            GameEvent.DraftToggled -> if (playing()) mutable.update { snapshot(it.copy(draft = !it.draft)) }
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun playing() = state.value.overlay == Overlay.None && session.state.status == Status.PLAYING

    private fun select(cell: Int) {
        if (!playing() || !level.isWhite(cell)) return
        mutable.update { snapshot(it.copy(selected = cell, locked = null)) }
    }

    private fun digit(digit: Int) {
        val draft = state.value.draft
        act { cell -> if (draft) session.note(cell, digit) else session.place(cell, digit) }
    }

    /** Applique un geste au panier sélectionné. */
    private fun act(move: (Int) -> MoveResult) {
        val cell = state.value.selected ?: return
        if (!playing()) return
        when (val result = move(cell)) {
            is MoveResult.Moved -> {
                play(scene.apply(result.events, deps.clock()))
                scene.recount(result.state)
                save()
                mutable.update { snapshot(it).copy(hint = null, locked = null) }
                when (result.state.status) {
                    Status.WON -> won()
                    Status.LOST -> lost()
                    Status.PLAYING -> Unit
                }
            }
            is MoveResult.Locked -> {
                play(listOf(scene.startShake(cell, deps.clock())))
                mutable.update { it.copy(locked = LockedTap(cell, ++lockedStamp)) }
            }
            MoveResult.Ignored -> Unit
        }
    }

    private fun undo() {
        if (!session.undo()) return
        outcome?.cancel()
        scene.reset(session.state)
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, locked = null) }
    }

    private fun restart() {
        outcome?.cancel()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it.copy(selected = startCell())).copy(overlay = Overlay.None, hint = null, locked = null) }
    }

    private fun hint() {
        if (!playing()) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hints.hintFor(current) }
            if (session.state !== current) return@launch
            val focus =
                when (hint) {
                    is Hint.Deduce -> hint.cell
                    is Hint.Draft -> hint.cell
                    is Hint.Wrong -> hint.cell
                    else -> null
                }
            mutable.update { snapshot(it.copy(selected = focus ?: it.selected)).copy(hint = hint) }
        }
    }

    private fun won() {
        scene.celebrate(deps.clock())
        val stars = session.stars()
        val sold = level.runs.size
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    Overlay.Won(
                        stars = stars,
                        title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                        streak = 0,
                        sold = sold,
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    val streak =
                        deps
                            .observeProgress()
                            .value.daily.streak
                    Overlay.Won(stars, ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES, 0, -1, null, streak, sold)
                }
            }
        conclude(overlay, WIN_DELAY) { deps.feedback.win() }
    }

    private fun lost() {
        val mistake = session.state.mistake ?: return
        conclude(Overlay.Lost(mistake), deps.timing.popMs) { deps.feedback.lose() }
    }

    /** Présente l'issue : la fenêtre vient vite, la fête continue derrière sans bloquer la main. */
    private fun conclude(
        overlay: Overlay,
        maxWait: Long,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                delay((scene.settleAt - deps.clock()).coerceIn(0, maxWait))
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun play(cues: List<Cue>) {
        if (cues.isEmpty()) return
        scope.launch {
            for (cue in cues) {
                delay((cue.at - deps.clock()).coerceIn(0, MAX_CUE_DELAY))
                when (cue.kind) {
                    CueKind.PLACE -> deps.feedback.place(cue.step)
                    CueKind.ERASE -> deps.feedback.erase()
                    CueKind.NOTE -> deps.feedback.note()
                    CueKind.SOLD -> deps.feedback.sold()
                    CueKind.LOCKED -> deps.feedback.locked()
                }
            }
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON && (session.touched || session.hints > 0) }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    /**
     * Panier sélectionné d'emblée : le premier vide (au premier niveau, il suffit alors d'un geste). Aux
     * leçons de déduction, aucun : la main du tutoriel montre lequel choisir.
     */
    private fun startCell(): Int? =
        if (lesson() == Lesson.NO_REPEAT || lesson() == Lesson.CROSS) null else level.whites.firstOrNull { session.state.values[it] == 0 }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState {
        val game = session.state
        return previous.copy(
            game = game,
            canUndo = session.canUndo,
            canRestart = session.touched,
            runs = level.runs.map { Rules.runState(game, it) },
            duplicates = Rules.duplicates(game),
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = Tutor.pointer(lesson(), game, previous.selected, previous.draft),
        )
    }

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val WIN_DELAY = 600L
        private const val MAX_CUE_DELAY = 5_000L
    }
}

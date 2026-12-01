package dev.kevin.kevetal.game

import dev.kevin.kevetal.FakeProgressRepository
import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.campaign.Daily
import dev.kevin.kevetal.domain.campaign.Feature
import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.model.DailyProgress
import dev.kevin.kevetal.domain.model.MistakeKind
import dev.kevin.kevetal.domain.model.Progress
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.domain.session.SavedRun
import dev.kevin.kevetal.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevetal.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevetal.domain.usecase.RecordWinUseCase
import dev.kevin.kevetal.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevetal.domain.usecase.SaveRunUseCase
import dev.kevin.kevetal.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun place(digit: Int) = log.add("place$digit").let { }

    override fun erase() = log.add("erase").let { }

    override fun note() = log.add("note").let { }

    override fun sold() = log.add("sold").let { }

    override fun locked() = log.add("locked").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, this)
    }

    private fun GameController.play(vararg moves: Pair<Int, Int>) {
        moves.forEach { (cell, digit) ->
            onEvent(GameEvent.CellTapped(cell))
            onEvent(GameEvent.DigitTapped(digit))
        }
    }

    private fun GameController.solve() {
        val game = state.value.game
        game.level.whites
            .filter { game.values[it] != game.level.solution[it] }
            .forEach { play(it to game.level.solution[it]) }
    }

    @Test
    fun `le premier niveau se gagne en un geste - la main montre la touche`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            val s = c.state.value
            assertEquals(Lesson.SUM, s.lesson)
            assertEquals(8, s.selected)
            assertEquals(Pointer.Key(4), s.pointAt)
            assertEquals(Feature.LONG_RUNS, s.upcoming)
            assertNull(s.seed)
            c.onEvent(GameEvent.DigitTapped(4))
            assertEquals(Status.WON, c.state.value.game.status)
            advanceUntilIdle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(4, won.sold)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertTrue("win" in feedback.log)
            assertTrue("place4" in feedback.log)
            assertTrue("sold" in feedback.log)
        }

    @Test
    fun `aux niveaux 2 et 3 la main montre le panier a remplir puis s'efface quand il est choisi`() =
        runTest {
            val c = controller(GameMode.Route(2))
            val pointer = assertIs<Pointer.Cell>(c.state.value.pointAt)
            c.onEvent(GameEvent.CellTapped(pointer.index))
            assertNotEquals(pointer, c.state.value.pointAt)
            val three = controller(GameMode.Route(3))
            assertIs<Pointer.Cell>(three.state.value.pointAt)
        }

    private fun assertNotEquals(
        a: Any?,
        b: Any?,
    ) = assertFalse(a == b)

    @Test
    fun `au niveau du brouillon la main montre le bouton puis note les candidats`() =
        runTest {
            val c = controller(GameMode.Route(4))
            assertEquals(Lesson.DRAFT, c.state.value.lesson)
            assertEquals(Pointer.Draft, c.state.value.pointAt)
            c.onEvent(GameEvent.DraftToggled)
            assertTrue(c.state.value.draft)
            assertNull(c.state.value.pointAt)
            val cell = assertNotNull(c.state.value.selected)
            c.onEvent(GameEvent.DigitTapped(3))
            assertTrue(
                c.state.value.game
                    .hasNote(cell, 3),
            )
            assertEquals(0, c.state.value.game.values[cell])
            runCurrent()
            assertEquals("note", feedback.log.last())
            c.onEvent(GameEvent.EraseClicked)
            assertEquals(0, c.state.value.game.notes[cell])
            c.onEvent(GameEvent.DraftToggled)
            assertFalse(c.state.value.draft)
        }

    @Test
    fun `une grille fausse s'explique et s'annule d'un toucher`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(2), repo)
            // 4 en deux paniers : poser 2 et 2 remplit la grille avec une répétition.
            val row = c.level.runs.first()
            c.play(row.cells[0] to 2, row.cells[1] to 2)
            assertEquals(Status.LOST, c.state.value.game.status)
            assertTrue(
                c.state.value.duplicates
                    .isNotEmpty(),
            )
            assertEquals(RunState.DUPLICATE, c.state.value.runs[row.id])
            advanceUntilIdle()
            val lost = assertIs<Overlay.Lost>(c.state.value.overlay)
            assertEquals(MistakeKind.DUPLICATE, lost.mistake.kind)
            assertEquals("lose", feedback.log.last())
            c.onEvent(GameEvent.UndoClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(Status.PLAYING, c.state.value.game.status)
            assertEquals(
                1,
                repo.progress.value.run
                    ?.mistakes,
            )
            c.solve()
            advanceUntilIdle()
            assertEquals(2, assertIs<Overlay.Won>(c.state.value.overlay).stars)
        }

    @Test
    fun `un panier offert tremble au lieu de changer`() =
        runTest {
            val c = controller(GameMode.Route(1))
            c.onEvent(GameEvent.CellTapped(4))
            c.onEvent(GameEvent.DigitTapped(9))
            assertEquals(1, c.state.value.game.values[4])
            val first = assertNotNull(c.state.value.locked)
            c.onEvent(GameEvent.EraseClicked)
            assertTrue(assertNotNull(c.state.value.locked).stamp > first.stamp)
            runCurrent()
            assertEquals("locked", feedback.log.last())
            c.onEvent(GameEvent.CellTapped(0))
            assertEquals(4, c.state.value.selected)
        }

    @Test
    fun `l'indice explique et selectionne le panier sans le remplir et coute une etoile`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3)))
            val c = controller(GameMode.Route(3), repo)
            c.onEvent(GameEvent.HintClicked)
            advanceUntilIdle()
            val hint = assertIs<Hint.Deduce>(c.state.value.hint)
            assertEquals(hint.cell, c.state.value.selected)
            assertEquals(0, c.state.value.game.values[hint.cell])
            assertEquals(
                1,
                repo.progress.value.run
                    ?.hints ?: 0,
            )
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            c.solve()
            advanceUntilIdle()
            assertEquals(1, assertIs<Overlay.Won>(c.state.value.overlay).stars)
        }

    @Test
    fun `chaque coup est garde et la partie reprend ou elle en etait`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3)))
            val c = controller(GameMode.Route(3), repo)
            val cell = c.level.whites.first()
            c.play(cell to c.level.solution[cell])
            assertTrue(c.state.value.canUndo)
            assertTrue(c.state.value.canRestart)
            assertEquals(
                c.level.solution[cell],
                repo.progress.value.run
                    ?.values
                    ?.get(cell),
            )
            val again = controller(GameMode.Route(3), repo)
            assertEquals(c.level.solution[cell], again.state.value.game.values[cell])
            again.onEvent(GameEvent.RestartClicked)
            assertNull(repo.progress.value.run)
            assertFalse(again.state.value.canRestart)
        }

    @Test
    fun `pause et reprise ne touchent pas au plateau - un geste en pause est ignore`() =
        runTest {
            val c = controller(GameMode.Route(2))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            c.onEvent(GameEvent.DigitTapped(1))
            c.onEvent(GameEvent.CellTapped(c.level.whites.last()))
            c.onEvent(GameEvent.HintClicked)
            assertEquals(
                0,
                c.state.value.game.values
                    .sum() - c.level.givens.sumOf { c.level.solution[it] },
            )
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            c.onEvent(GameEvent.UndoClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le marche du jour garde sa partie - montre sa graine et fait grandir la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(level = 9, daily = DailyProgress(lastWin = day - 1, streak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertEquals(Daily.seed(day), c.state.value.seed)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val cell = c.level.whites.first { it !in c.level.givens }
            c.play(cell to c.level.solution[cell])
            assertEquals(day, repo.progress.value.daily.runDay)
            assertNotNull(repo.progress.value.daily.run)
            val again = controller(GameMode.Daily(day), repo)
            assertEquals(c.level.solution[cell], again.state.value.game.values[cell])
            again.solve()
            advanceUntilIdle()
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertNull(repo.progress.value.daily.run)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et la nouveaute suivante est annoncee`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 10, stars = List(9) { 3 }))
            val c = controller(GameMode.Route(10), repo)
            c.solve()
            advanceUntilIdle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            val twenty = FakeProgressRepository(Progress(level = 20, stars = List(19) { 3 }))
            val d = controller(GameMode.Route(20), twenty)
            d.solve()
            advanceUntilIdle()
            assertEquals(Feature.LONG_RUNS, assertIs<Overlay.Won>(d.state.value.overlay).unlocks)
        }

    @Test
    fun `au-dela de la route la graine est affichee`() =
        runTest {
            val c = controller(GameMode.Route(Campaign.LEVELS + 1))
            assertEquals(Campaign.seed(Campaign.LEVELS + 1), c.state.value.seed)
            assertNull(c.state.value.upcoming)
        }

    @Test
    fun `une partie gardee pleine et fausse rouvre sur l'explication`() =
        runTest {
            val level = Campaign.level(2)
            val wrong = level.solution.toMutableList()
            val row = level.runs.first()
            row.cells.forEach { wrong[it] = 2 }
            val repo = FakeProgressRepository(Progress(level = 2, stars = listOf(3), run = SavedRun(wrong)))
            val c = controller(GameMode.Route(2), repo)
            advanceUntilIdle()
            assertIs<Overlay.Lost>(c.state.value.overlay)
        }

    @Test
    fun `avec les vraies durees la fenetre attend un peu et le vol finit au compteur`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.DigitTapped(4))
            runCurrent()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(c.scene.animating(currentTime))
            advanceTimeBy(Timing().flyMs + Timing().popMs)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            advanceUntilIdle()
            assertEquals(4f, c.scene.counter(currentTime + 10_000))
        }
}

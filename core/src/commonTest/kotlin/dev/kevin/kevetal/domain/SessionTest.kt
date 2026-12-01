package dev.kevin.kevetal.domain

import dev.kevin.kevetal.SQUARE
import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.session.GameSession
import dev.kevin.kevetal.domain.session.SavedRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `annuler revient en arriere coup par coup - sans limite`() {
        val s = GameSession(SQUARE)
        assertFalse(s.canUndo)
        assertFalse(s.touched)
        assertIs<MoveResult.Moved>(s.place(4, 2))
        assertIs<MoveResult.Moved>(s.note(5, 3))
        assertIs<MoveResult.Moved>(s.erase(4))
        assertTrue(s.touched)
        assertTrue(s.undo())
        assertEquals(2, s.state.values[4])
        assertTrue(s.undo())
        assertTrue(s.undo())
        assertFalse(s.undo())
        assertFalse(s.touched)
    }

    @Test
    fun `une grille fausse compte une erreur et s'annule`() {
        val s = GameSession(SQUARE)
        s.place(4, 3)
        s.place(5, 1)
        s.place(7, 2)
        s.place(8, 4)
        assertEquals(Status.LOST, s.state.status)
        assertEquals(1, s.mistakes)
        assertTrue(s.canUndo)
        assertTrue(s.undo())
        assertEquals(Status.PLAYING, s.state.status)
    }

    @Test
    fun `les etoiles - sans aide 3 - sans indice 2 - sinon 1`() {
        val clean = GameSession(SQUARE)
        assertEquals(3, clean.stars())
        val mistaken = GameSession(SQUARE, SavedRun(mistakes = 1))
        assertEquals(2, mistaken.stars())
        val helped = GameSession(SQUARE)
        helped.useHint()
        assertEquals(1, helped.stars())
        assertEquals(1, helped.hints)
    }

    @Test
    fun `gagner fige la partie et recommencer repart de zero`() {
        val s = GameSession(SQUARE)
        listOf(4 to 1, 5 to 3, 7 to 2, 8 to 4).forEach { (c, d) -> s.place(c, d) }
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
        s.restart()
        assertEquals(4, s.state.empty)
        assertFalse(s.canUndo)
    }

    @Test
    fun `une partie gardee reprend chiffres - brouillon et compteurs`() {
        val s = GameSession(SQUARE)
        s.place(4, 1)
        s.note(5, 3)
        s.useHint()
        val saved = s.snapshot()
        val back = GameSession(SQUARE, saved)
        assertEquals(s.state, back.state)
        assertEquals(1, back.hints)
        assertEquals(0, back.mistakes)
        assertFalse(back.canUndo)
    }

    @Test
    fun `une partie gardee abimee est ignoree sans plantage`() {
        val values = List(SQUARE.size) { 0 }
        assertEquals(0, GameSession(SQUARE, SavedRun(values = listOf(1, 2))).state.values.sum())
        val onWood = values.toMutableList().also { it[0] = 3 }
        assertEquals(0, GameSession(SQUARE, SavedRun(values = onWood)).state.values.sum())
        val outOfRange = values.toMutableList().also { it[4] = 12 }
        assertEquals(0, GameSession(SQUARE, SavedRun(values = outOfRange)).state.values.sum())
        val given = LevelCodec.decode("###/#ac/#b4")
        val changed = List(given.size) { 0 }.toMutableList().also { it[4] = 9 }
        assertEquals(1, GameSession(given, SavedRun(values = changed)).state.values[4])
        val badNotes = SavedRun(values = values.toMutableList().also { it[4] = 1 }, notes = List(SQUARE.size) { 0xFFFF })
        val restored = GameSession(SQUARE, badNotes).state
        assertEquals(0, restored.notes[4])
        assertEquals(0x3FE, restored.notes[5])
        assertEquals(0, restored.notes[0])
        val shortNotes = GameSession(SQUARE, SavedRun(values = values, notes = listOf(1)))
        assertTrue(shortNotes.state.notes.all { it == 0 })
    }
}

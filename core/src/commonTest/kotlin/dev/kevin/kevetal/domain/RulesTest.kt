package dev.kevin.kevetal.domain

import dev.kevin.kevetal.CROSS
import dev.kevin.kevetal.SQUARE
import dev.kevin.kevetal.cell
import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.MistakeKind
import dev.kevin.kevetal.domain.model.MoveEvent
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.put
import dev.kevin.kevetal.solve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun `les etals se lisent en ligne puis en colonne avec leur panneau`() {
        assertEquals(4, SQUARE.runs.size)
        val first = SQUARE.runs[0]
        assertTrue(first.horizontal)
        assertEquals(listOf(4, 5), first.cells)
        assertEquals(3, first.clue)
        assertEquals(4, first.sum)
        val column = SQUARE.runs[3]
        assertEquals(false, column.horizontal)
        assertEquals(listOf(5, 8), column.cells)
        assertEquals(2, column.clue)
        assertEquals(7, column.sum)
        assertEquals(listOf(SQUARE.runs[1], SQUARE.runs[3]), SQUARE.runsOf(8))
        assertEquals(listOf(SQUARE.runs[0]), SQUARE.cluesAt(3))
        assertEquals(listOf(4, 5, 7, 8), SQUARE.whites)
    }

    @Test
    fun `la grille de depart a ses paniers offerts et rien d'autre`() {
        val level = LevelCodec.decode("###/#ac/#b4")
        val s = Rules.initial(level)
        assertEquals(listOf(0, 0, 0, 0, 1, 3, 0, 2, 0), s.values)
        assertEquals(1, s.empty)
        assertEquals(Status.PLAYING, s.status)
    }

    @Test
    fun `poser un chiffre le fait rebondir et vend l'etal complet`() {
        val s = Rules.initial(SQUARE).put(4 to 1)
        val r = assertIs<MoveResult.Moved>(Rules.place(s, 5, 3))
        assertEquals(listOf(MoveEvent.Placed(5, 3, 0), MoveEvent.Sold(0)), r.events)
        assertEquals(RunState.SOLD, Rules.runState(r.state, SQUARE.runs[0]))
        assertEquals(RunState.OPEN, Rules.runState(r.state, SQUARE.runs[1]))
    }

    @Test
    fun `remplacer un chiffre garde l'ancien dans l'evenement et le meme chiffre ne fait rien`() {
        val s = Rules.initial(SQUARE).put(4 to 2)
        val r = assertIs<MoveResult.Moved>(Rules.place(s, 4, 1))
        assertEquals(MoveEvent.Placed(4, 1, 2), r.events.first())
        assertEquals(MoveResult.Ignored, Rules.place(r.state, 4, 1))
    }

    @Test
    fun `gestes sans objet - bois - chiffre hors limite - partie finie`() {
        val s = Rules.initial(SQUARE)
        assertEquals(MoveResult.Ignored, Rules.place(s, 0, 1))
        assertEquals(MoveResult.Ignored, Rules.place(s, 4, 0))
        assertEquals(MoveResult.Ignored, Rules.place(s, 4, 10))
        assertEquals(MoveResult.Ignored, Rules.erase(s, 4))
        assertEquals(MoveResult.Ignored, Rules.erase(s, 0))
        assertEquals(MoveResult.Ignored, Rules.toggleNote(s, 0, 3))
        assertEquals(MoveResult.Ignored, Rules.toggleNote(s, 4, 12))
        val won = s.solve()
        assertEquals(Status.WON, won.status)
        assertEquals(MoveResult.Ignored, Rules.place(won, 4, 2))
        assertEquals(MoveResult.Ignored, Rules.erase(won, 4))
        assertEquals(MoveResult.Ignored, Rules.toggleNote(won, 4, 2))
    }

    @Test
    fun `un panier offert ne se change pas`() {
        val level = LevelCodec.decode("###/#ac/#b4")
        val s = Rules.initial(level)
        assertEquals(MoveResult.Locked(4), Rules.place(s, 4, 5))
        assertEquals(MoveResult.Locked(4), Rules.erase(s, 4))
        assertEquals(MoveResult.Locked(4), Rules.toggleNote(s, 4, 5))
        assertTrue(s.isGiven(4))
    }

    @Test
    fun `le brouillon se note - se retire et s'efface`() {
        var s = Rules.initial(SQUARE)
        s = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 4, 1)).state
        s = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 4, 3)).state
        assertTrue(s.hasNote(4, 1) && s.hasNote(4, 3))
        val off = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 4, 3))
        assertEquals(listOf(MoveEvent.Noted(4, 3, false)), off.events)
        val cleared = assertIs<MoveResult.Moved>(Rules.erase(s, 4))
        assertEquals(listOf(MoveEvent.Erased(4, 0)), cleared.events)
        assertEquals(0, cleared.state.notes[4])
        val filled = s.put(4 to 1)
        assertEquals(MoveResult.Ignored, Rules.toggleNote(filled, 4, 2))
    }

    @Test
    fun `poser un chiffre le retire du brouillon des etals voisins`() {
        var s = Rules.initial(SQUARE)
        s = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 5, 1)).state
        s = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 7, 1)).state
        s = assertIs<MoveResult.Moved>(Rules.toggleNote(s, 8, 1)).state
        s = s.put(4 to 1)
        assertEquals(0, s.notes[5])
        assertEquals(0, s.notes[7])
        assertTrue(s.hasNote(8, 1))
    }

    @Test
    fun `effacer vide le panier et l'etal n'est plus vendu`() {
        val s = Rules.initial(SQUARE).put(4 to 1, 5 to 3)
        val r = assertIs<MoveResult.Moved>(Rules.erase(s, 5))
        assertEquals(listOf(MoveEvent.Erased(5, 3)), r.events)
        assertEquals(RunState.OPEN, Rules.runState(r.state, SQUARE.runs[0]))
    }

    @Test
    fun `l'etat d'un etal - repetition - depassement - faux - vendu`() {
        val row = CROSS.runs.first { it.horizontal && it.length == 3 }
        val s = Rules.initial(CROSS)
        val a = row.cells[0]
        val b = row.cells[1]
        val c = row.cells[2]
        assertEquals(RunState.DUPLICATE, Rules.runState(s.put(a to 2, b to 2), row))
        assertEquals(RunState.OVER, Rules.runState(s.put(a to 6), row))
        assertEquals(RunState.WRONG, Rules.runState(s.put(a to 1, b to 2, c to 5), row))
        assertEquals(RunState.SOLD, Rules.runState(s.put(a to 2, b to 1, c to 4), row))
        assertEquals(setOf(a, b), Rules.duplicates(s.put(a to 2, b to 2)))
    }

    @Test
    fun `grille pleine mais fausse - la partie s'arrete sur la regle enfreinte`() {
        val s = Rules.initial(SQUARE)
        val dup = s.put(4 to 2, 5 to 2, 7 to 1, 8 to 5)
        assertEquals(Status.LOST, dup.status)
        assertEquals(MistakeKind.DUPLICATE, dup.mistake?.kind)
        assertEquals(0, dup.mistake?.run)
        val sum = s.put(4 to 3, 5 to 1, 7 to 2, 8 to 4)
        assertEquals(Status.LOST, sum.status)
        assertEquals(MistakeKind.SUM, sum.mistake?.kind)
        assertEquals(MoveResult.Ignored, Rules.erase(sum, 4))
        val fixed = Rules.evaluate(sum.copy(values = sum.values.toMutableList().also { it[4] = 0 }))
        assertEquals(Status.PLAYING, fixed.status)
        assertNull(fixed.mistake)
    }

    @Test
    fun `la validation refuse les grilles mal faites`() {
        assertNull(Rules.validate(SQUARE))
        assertNull(Rules.validate(CROSS))
        assertEquals("Taille incohérente", Rules.validate(Level(3, 3, listOf(0, 0, 0))))
        assertEquals("Chiffre hors de 1 à 9", Rules.validate(Level(3, 3, listOf(0, 0, 0, 0, 12, 1, 0, 2, 4))))
        assertEquals("Bord sans panneau", Rules.validate(LevelCodec.decode("1##/###/###")))
        assertEquals("Aucun panier", Rules.validate(LevelCodec.decode("###/###")))
        assertEquals("Panier hors d'un étal", Rules.validate(LevelCodec.decode("###/#1#/###")))
        assertEquals("Panier offert sur du bois", Rules.validate(SQUARE.copy(givens = setOf(0))))
        assertEquals("Chiffre répété", Rules.validate(LevelCodec.decode("###/#11/#24")))
        assertEquals(cell(SQUARE, 2, 2), 8)
    }
}

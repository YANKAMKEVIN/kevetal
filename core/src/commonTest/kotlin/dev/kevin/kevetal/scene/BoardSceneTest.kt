package dev.kevin.kevetal.scene

import dev.kevin.kevetal.SQUARE
import dev.kevin.kevetal.domain.model.MoveEvent
import dev.kevin.kevetal.domain.model.MoveResult
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    @Test
    fun `au repos rien ne bouge et le compteur part des etals deja vendus`() {
        val scene = BoardScene(SQUARE, timing)
        scene.reset(Rules.initial(SQUARE).put(4 to 1, 5 to 3))
        assertFalse(scene.animating(0))
        assertEquals(1f, scene.counter(0))
        assertEquals(1f, scene.scale(4, 0))
        assertEquals(0f, scene.shake(4, 0))
        assertTrue(scene.flights(0).isEmpty())
        assertNull(scene.fading(4, 0))
    }

    @Test
    fun `un chiffre pose rebondit puis se pose`() {
        val scene = BoardScene(SQUARE, timing)
        scene.reset(Rules.initial(SQUARE))
        val cues = scene.apply(listOf(MoveEvent.Placed(4, 7, 0)), 1000)
        assertEquals(listOf(Cue(1000, CueKind.PLACE, 7)), cues)
        assertTrue(scene.animating(1000))
        assertTrue(scene.scale(4, 1000 + timing.popMs / 2) > 1f)
        assertEquals(1f, scene.scale(4, 1000 + timing.popMs))
        assertFalse(scene.animating(1000 + timing.popMs))
    }

    @Test
    fun `un etal vendu vole jusqu'au compteur qui defile`() {
        val scene = BoardScene(SQUARE, timing)
        val before = Rules.initial(SQUARE).put(4 to 1)
        scene.reset(before)
        val r = Rules.place(before, 5, 3) as MoveResult.Moved
        val cues = scene.apply(r.events, 0)
        scene.recount(r.state)
        val start = timing.popMs / 2
        assertEquals(Cue(start + timing.flyMs, CueKind.SOLD), cues.last())
        assertEquals(0f, scene.counter(start))
        assertEquals(1, scene.flights(start + timing.flyMs / 2).size)
        val rolling = scene.counter(start + timing.flyMs + timing.rollMs / 2)
        assertTrue(rolling > 0f && rolling < 1f)
        assertEquals(1f, scene.counter(start + timing.flyMs + timing.rollMs))
        // Effacer un panier de l'étal le retire du compteur.
        val erased = (Rules.erase(r.state, 5) as MoveResult.Moved).state
        scene.recount(erased)
        assertEquals(0f, scene.counter(10_000))
    }

    @Test
    fun `effacer fait retrecir l'ancien chiffre et noter fait un bruit`() {
        val scene = BoardScene(SQUARE, timing)
        scene.reset(Rules.initial(SQUARE))
        val cues = scene.apply(listOf(MoveEvent.Erased(4, 6), MoveEvent.Noted(5, 2, true)), 0)
        assertEquals(listOf(CueKind.ERASE, CueKind.NOTE), cues.map { it.kind })
        val fading = scene.fading(4, timing.eraseMs / 2)
        assertEquals(6, fading?.first)
        assertTrue(fading!!.second < 1f)
        assertNull(scene.fading(4, timing.eraseMs))
        scene.apply(listOf(MoveEvent.Erased(5, 0)), 0)
        assertNull(scene.fading(5, 1))
    }

    @Test
    fun `une case offerte tremble et la victoire fait une vague`() {
        val scene = BoardScene(SQUARE, timing)
        scene.reset(Rules.initial(SQUARE))
        assertEquals(Cue(0, CueKind.LOCKED), scene.startShake(4, 0))
        assertTrue(scene.shake(4, timing.shakeMs / 4) != 0f)
        assertEquals(0f, scene.shake(4, timing.shakeMs))
        assertEquals(0f, scene.wave(4, 0))
        scene.celebrate(1000)
        val first = 1000 + 2 * timing.waveStepMs
        assertEquals(0f, scene.wave(4, 999))
        assertTrue(scene.wave(4, first + timing.waveMs / 2) > 0.9f)
        assertTrue(scene.scale(4, first + timing.waveMs / 2) > 1.2f)
        assertEquals(0f, scene.wave(4, first + timing.waveMs))
        assertTrue(scene.animating(first + timing.waveMs))
        scene.reset(Rules.initial(SQUARE))
        assertFalse(scene.animating(first))
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val scene = BoardScene(SQUARE, Timing.INSTANT)
        scene.reset(Rules.initial(SQUARE))
        scene.apply(listOf(MoveEvent.Placed(4, 1, 0), MoveEvent.Sold(0)), 5)
        assertFalse(scene.animating(5))
        assertEquals(1f, scene.scale(4, 5))
        assertEquals(1f, scene.counter(5))
    }
}

package dev.kevin.kevetal.domain

import dev.kevin.kevetal.CROSS
import dev.kevin.kevetal.SQUARE
import dev.kevin.kevetal.domain.campaign.LevelCodec
import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.domain.session.HintReason
import dev.kevin.kevetal.domain.session.Hints
import dev.kevin.kevetal.put
import dev.kevin.kevetal.solve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HintsTest {
    @Test
    fun `un etal a un seul panier vide se compte de tete`() {
        val s = Rules.initial(SQUARE).put(4 to 1)
        val h = assertIs<Hint.Deduce>(Hints.hintFor(s))
        assertEquals(HintReason.LAST_ONE, h.reason)
        assertEquals(5, h.cell)
        assertEquals(0, h.run)
    }

    @Test
    fun `un etal force seul son chiffre`() {
        // Colonne 1 de CROSS : 4 en deux paniers, donc 1 et 3 ; la ligne 2 (7 en trois) n'admet que 1, 2, 4.
        val h = assertIs<Hint.Deduce>(Hints.hintFor(Rules.initial(CROSS)))
        assertTrue(h.reason == HintReason.CROSSING || h.reason == HintReason.RUN_FORCED)
        assertEquals(CROSS.solution[h.cell], (h.across.toSet() intersect h.down.toSet()).single())
    }

    @Test
    fun `deux etals qui se croisent n'ont qu'un chiffre en commun`() {
        val s = Rules.initial(SQUARE)
        val h = assertIs<Hint.Deduce>(Hints.hintFor(s))
        assertEquals(HintReason.CROSSING, h.reason)
        assertEquals(listOf(1, 3), h.across)
        assertEquals(listOf(1, 2), h.down)
        assertEquals(4, h.cell)
    }

    @Test
    fun `une recette unique se signale quand rien ne se pose d'un coup`() {
        // 3 en deux paniers (1 + 2) en ligne et en colonne, croisés par 3 et 3 : 1 2 / 2 1 ou l'inverse.
        val s = Rules.initial(LevelCodec.decode("###/#12/#21"))
        val h = assertIs<Hint.Recipe>(Hints.hintFor(s))
        assertEquals(listOf(1, 2), h.digits)
    }

    @Test
    fun `sans deduction simple l'indice donne les candidats a noter`() {
        val level = LevelCodec.decode("####/#123/#231/#312")
        val h = Hints.hintFor(Rules.initial(level))
        assertTrue(h is Hint.Draft || h is Hint.Recipe || h is Hint.Deduce)
        if (h is Hint.Draft) assertTrue(level.solution[h.cell] in h.digits)
    }

    @Test
    fun `une repetition puis un chiffre faux sont signales avant tout`() {
        val s = Rules.initial(SQUARE)
        assertEquals(Hint.Repeat(0, 2), Hints.hintFor(s.put(4 to 2, 5 to 2)))
        assertEquals(Hint.Wrong(4), Hints.hintFor(s.put(4 to 3)))
    }

    @Test
    fun `rien a conseiller sur une grille finie`() {
        val won: GameState = Rules.initial(SQUARE).solve()
        assertEquals(Hint.None, Hints.hintFor(won))
    }
}

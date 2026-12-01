package dev.kevin.kevetal.presentation.feedback

import dev.kevin.kevetal.domain.model.GameSettings
import dev.kevin.kevetal.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val DIGITS = 9
    const val MUSIC = "musique"
    const val ERASE = "efface"
    const val NOTE = "note"
    const val SOLD = "vendu"
    const val LOCKED = "bloque"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    /** Un chiffre posé : une note par chiffre, plus haute pour un plus gros chiffre. */
    fun place(digit: Int) = "pose_$digit"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        (1..DIGITS).map(::place) +
            listOf(MUSIC, ERASE, NOTE, SOLD, LOCKED, UNDO, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun place(digit: Int) {
        sounds.play(Sounds.place(digit.coerceIn(1, Sounds.DIGITS)), sfx)
        if (hapticsOn) haptics.click()
    }

    override fun erase() {
        sounds.play(Sounds.ERASE, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun note() {
        sounds.play(Sounds.NOTE, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Un étal vendu : la pièce tinte en arrivant au compteur. */
    override fun sold() {
        sounds.play(Sounds.SOLD, sfx)
        if (hapticsOn) haptics.thud(SOLD_THUD)
    }

    override fun locked() {
        sounds.play(Sounds.LOCKED, sfx)
        if (hapticsOn) haptics.thud(LOCKED_THUD)
    }

    override fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val SOLD_THUD = 0.5f
        const val LOCKED_THUD = 0.8f
    }
}

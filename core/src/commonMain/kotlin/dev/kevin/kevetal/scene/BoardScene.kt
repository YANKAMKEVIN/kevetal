package dev.kevin.kevetal.scene

import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.model.MoveEvent
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.domain.rules.Rules
import kotlin.math.PI
import kotlin.math.sin

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val popMs: Long = 260,
    val eraseMs: Long = 200,
    val shakeMs: Long = 320,
    val flyMs: Long = 650,
    val rollMs: Long = 300,
    val waveStepMs: Long = 45,
    val waveMs: Long = 360,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

enum class CueKind { PLACE, ERASE, NOTE, SOLD, LOCKED }

/** Un son à jouer à l'instant [at] ; [step] porte le chiffre posé (une note par chiffre). */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/** Un panier vendu en route vers le compteur. */
data class Flight(
    val run: Int,
    val progress: Float,
)

/**
 * La scène animée du plateau, en Kotlin pur : rebond du chiffre posé, chiffre effacé qui rétrécit,
 * case qui tremble, panier vendu qui vole jusqu'au compteur (qui défile), vague de la victoire.
 * L'écran la lit à chaque image et ne redessine que tant que [animating] est vrai.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val popAt = LongArray(level.size) { NEVER }
    private val eraseAt = LongArray(level.size) { NEVER }
    private val erased = IntArray(level.size)
    private val shakeAt = LongArray(level.size) { NEVER }
    private val soldAt = LongArray(level.runs.size) { NEVER }
    private var soldBase = 0
    private var winAt = NEVER

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Étals déjà vendus, sans animation (reprise, annulation, nouvelle grille). */
    fun reset(state: GameState) {
        popAt.fill(NEVER)
        eraseAt.fill(NEVER)
        shakeAt.fill(NEVER)
        soldAt.fill(NEVER)
        winAt = NEVER
        settleAt = PAST
        soldBase = level.runs.count { Rules.runState(state, it) == RunState.SOLD }
    }

    /** Recale le compteur sur [state] après un coup (un étal vendu peut redevenir incomplet). */
    fun recount(state: GameState) {
        var flying = 0
        level.runs.forEach { run ->
            if (Rules.runState(state, run) != RunState.SOLD) {
                soldAt[run.id] = NEVER
            } else if (soldAt[run.id] != NEVER) {
                flying++
            }
        }
        soldBase = level.runs.count { Rules.runState(state, it) == RunState.SOLD } - flying
    }

    /** Programme les animations d'un coup joué à l'instant [now] ; renvoie les sons à jouer, dans l'ordre. */
    fun apply(
        events: List<MoveEvent>,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        for (event in events) {
            when (event) {
                is MoveEvent.Placed -> {
                    popAt[event.cell] = now
                    settle(now + timing.popMs)
                    cues += Cue(now, CueKind.PLACE, event.digit)
                }
                is MoveEvent.Erased -> {
                    eraseAt[event.cell] = now
                    erased[event.cell] = event.digit
                    settle(now + timing.eraseMs)
                    cues += Cue(now, CueKind.ERASE)
                }
                is MoveEvent.Noted -> cues += Cue(now, CueKind.NOTE)
                is MoveEvent.Sold -> {
                    val start = now + timing.popMs / 2
                    soldAt[event.run] = start
                    settle(start + timing.flyMs + timing.rollMs)
                    cues += Cue(start + timing.flyMs, CueKind.SOLD)
                }
            }
        }
        return cues
    }

    /** La case [cell] tremble (panier offert qu'on veut changer). */
    fun startShake(
        cell: Int,
        now: Long,
    ): Cue {
        shakeAt[cell] = now
        settle(now + timing.shakeMs)
        return Cue(now, CueKind.LOCKED)
    }

    /** Vague de la victoire : chaque panier saute à son tour, en diagonale. */
    fun celebrate(now: Long) {
        winAt = now
        settle(now + waveDelay(level.size - 1) + timing.waveMs)
    }

    private fun waveDelay(cell: Int): Long = (level.x(cell) + level.y(cell)) * timing.waveStepMs

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Échelle du chiffre de la case [cell] : rebond à la pose, puis saut pendant la vague. */
    fun scale(
        cell: Int,
        now: Long,
    ): Float {
        val pop =
            if (popAt[cell] != NEVER &&
                now < popAt[cell] + timing.popMs
            ) {
                BoardGeometry.pop(ratio(now, popAt[cell], timing.popMs))
            } else {
                1f
            }
        return pop * (1f + wave(cell, now) * WAVE_GROW)
    }

    /** Hauteur du saut de la vague (0 à 1). */
    fun wave(
        cell: Int,
        now: Long,
    ): Float {
        if (winAt == NEVER) return 0f
        val start = winAt + waveDelay(cell)
        if (now < start || now >= start + timing.waveMs) return 0f
        return sin(ratio(now, start, timing.waveMs) * PI.toFloat())
    }

    /** Chiffre effacé encore visible et son échelle (de 1 à 0), ou `null`. */
    fun fading(
        cell: Int,
        now: Long,
    ): Pair<Int, Float>? {
        val at = eraseAt[cell]
        if (at == NEVER || now >= at + timing.eraseMs || erased[cell] == 0) return null
        return erased[cell] to 1f - ratio(now, at, timing.eraseMs)
    }

    /** Décalage horizontal (en fraction de case) d'une case qui tremble. */
    fun shake(
        cell: Int,
        now: Long,
    ): Float {
        val at = shakeAt[cell]
        if (at == NEVER || now >= at + timing.shakeMs) return 0f
        val t = ratio(now, at, timing.shakeMs)
        return sin(t * SHAKES * PI.toFloat()) * (1f - t) * SHAKE_AMOUNT
    }

    /** Paniers vendus en vol à l'instant [now]. */
    fun flights(now: Long): List<Flight> =
        soldAt.indices.mapNotNull { run ->
            val at = soldAt[run]
            if (at == NEVER || now < at || now >= at + timing.flyMs) null else Flight(run, ratio(now, at, timing.flyMs))
        }

    /** Valeur du compteur des étals vendus, fractionnaire pendant qu'il défile. */
    fun counter(now: Long): Float {
        var value = soldBase.toFloat()
        for (at in soldAt) {
            if (at == NEVER) continue
            val arrival = at + timing.flyMs
            value += if (now < arrival) 0f else ratio(now, arrival, timing.rollMs)
        }
        return value
    }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 4
        const val WAVE_GROW = 0.25f
        const val SHAKES = 6f
        const val SHAKE_AMOUNT = 0.12f
    }
}

package dev.kevin.kevetal.scene

import dev.kevin.kevetal.domain.model.Level
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/** Rectangle d'une case à l'écran. */
data class Box(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val center: Pt get() = Pt(left + width / 2, top + height / 2)

    fun contains(
        x: Float,
        y: Float,
    ): Boolean = x >= left && x < left + width && y >= top && y < top + height
}

/**
 * Géométrie du plateau pour une surface de [width] x [height] pixels : la grille est centrée, toujours
 * au même endroit ; la première rangée et la première colonne, qui ne portent que des panneaux, sont
 * plus étroites pour laisser aux paniers des cases d'au moins 44 dp sur un téléphone.
 */
class BoardGeometry(
    val width: Float,
    val height: Float,
    private val level: Level,
) {
    private val margin = width * MARGIN

    /** Côté d'une case de panier. */
    val cell: Float =
        min(
            (width - 2 * margin) / (level.width - 1 + BORDER),
            (height - 2 * margin) / (level.height - 1 + BORDER),
        )
    val gridWidth: Float = cell * (level.width - 1 + BORDER)
    val gridHeight: Float = cell * (level.height - 1 + BORDER)
    val left: Float = (width - gridWidth) / 2
    val top: Float = (height - gridHeight) / 2

    private fun start(k: Int): Float = if (k == 0) 0f else cell * (BORDER + k - 1)

    private fun span(k: Int): Float = if (k == 0) cell * BORDER else cell

    fun box(index: Int): Box {
        val x = level.x(index)
        val y = level.y(index)
        return Box(left + start(x), top + start(y), span(x), span(y))
    }

    /** Case sous le point ([x], [y]), ou -1. */
    fun hit(
        x: Float,
        y: Float,
    ): Int = (0 until level.size).firstOrNull { box(it).contains(x, y) } ?: -1

    /** Où arrivent les paniers vendus : le coin haut droit du plateau, sous le compteur des étals. */
    val counter: Pt get() = Pt(width - margin, 0f)

    /** Position d'un panier vendu en vol depuis le panneau [clue] vers le compteur ([t] de 0 à 1). */
    fun flight(
        clue: Int,
        t: Float,
    ): Pt {
        val from = box(clue).center
        val to = counter
        val e = easeInOut(t)
        val lift = ARC_SHAPE * t * (1f - t) * cell * ARC
        return Pt(from.x + (to.x - from.x) * e, from.y + (to.y - from.y) * e - lift)
    }

    companion object {
        /** Largeur de la bande des panneaux, en cases. */
        const val BORDER = 0.62f
        private const val MARGIN = 0.02f
        private const val ARC = 1.6f
        private const val ARC_SHAPE = 4f

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        fun easeInOut(t: Float): Float = if (t < 0.5f) 2 * t * t else 1 - 2 * (1 - t) * (1 - t)

        /** Rebond d'apparition : monte au-delà de 1 puis se pose (0 au départ, 1 à la fin). */
        fun pop(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            return if (c < POP_PEAK_AT) {
                easeOut(c / POP_PEAK_AT) * POP_PEAK
            } else {
                POP_PEAK - (POP_PEAK - 1f) * easeOut((c - POP_PEAK_AT) / (1f - POP_PEAK_AT))
            }
        }

        private const val POP_PEAK = 1.18f
        private const val POP_PEAK_AT = 0.55f
    }
}

package dev.kevin.kevetal.domain.generator

import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kevetal.domain.solver.Digits
import dev.kevin.kevetal.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.math.abs

/**
 * Réglages du générateur : taille de la grille (bord de panneaux compris), part de bois à l'intérieur,
 * longueur maximale d'un étal, nombre minimal de paniers, et paniers offerts tolérés pour garantir
 * une grille qui se résout sans deviner.
 */
data class GenParams(
    val width: Int,
    val height: Int,
    val density: Double = 0.25,
    val maxRun: Int = 5,
    /** Part minimale de paniers à l'intérieur du bord. */
    val minFill: Double = 0.55,
    val maxGivens: Int = 0,
    /** Passes de déduction minimales (grilles « corsées »). */
    val minPasses: Int = 0,
    /** Penchant pour les chiffres extrêmes (1, 2, 8, 9) : des totaux à peu de recettes, plus faciles. */
    val extremes: Double = 0.3,
)

/**
 * Générateur reproductible (Mulberry32) : il dessine le plan des étals (symétrique, chaque panier dans
 * deux étals de 2 cases au moins), le remplit de chiffres sans répétition, puis garde la première grille
 * que la déduction résout entièrement, donc à solution unique. Faute de mieux, il offre quelques paniers.
 */
object LevelGenerator {
    private const val SHAPES = 30
    private const val FILLS = 4
    private const val IMPROVE_STEPS = 400

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        val rng = Mulberry32(seed)
        var best: Level? = null
        repeat(SHAPES) {
            val shape = shape(params, rng) ?: return@repeat
            repeat(FILLS) {
                val solution = fill(params, shape, rng) ?: return@repeat
                val level = improve(Level(params.width, params.height, solution), rng)
                val deduction = Solver.deduce(level)
                if (deduction.solved && deduction.passes >= params.minPasses) return level
                if (params.maxGivens > 0 && !deduction.solved) {
                    val offered = withGivens(level, params.maxGivens)
                    if (offered != null && offered.givens.size < (best?.givens?.size ?: Int.MAX_VALUE)) best = offered
                }
            }
            best?.takeIf { it.givens.size <= 1 }?.let { return it }
        }
        return best ?: plain(params, rng)
    }

    /** Dernier recours, toujours possible : un plan sans bois intérieur, des paniers offerts autant qu'il faut. */
    private fun plain(
        params: GenParams,
        rng: Mulberry32,
    ): Level {
        val open = GenParams(params.width, params.height, density = 0.0, maxRun = params.maxRun, minFill = 0.0)
        val shape = shape(open, rng) ?: BooleanArray(params.width * params.height) { false }
        val solution = fill(open, shape, rng) ?: List(shape.size) { 0 }
        val level = Level(params.width, params.height, solution)
        return withGivens(level, level.whites.size) ?: level.copy(givens = level.whites.toSet())
    }

    /**
     * Retouche une grille remplie pour qu'elle se résolve sans deviner : on change le chiffre d'un panier
     * encore incertain (sans créer de répétition) et on garde le changement s'il n'ajoute pas d'incertitude.
     */
    fun improve(
        level: Level,
        rng: Mulberry32,
        steps: Int = IMPROVE_STEPS,
    ): Level {
        var current = level
        var score = unsolved(current)
        var step = 0
        while (score > 0 && step++ < steps) {
            val cands = Solver.deduce(current).cands ?: return current
            val open = current.whites.filter { Digits.count(cands[it]) > 1 }
            val cell = open[rng.nextInt(open.size)]
            val peers = current.runsOf(cell).flatMap { it.cells }.filter { it != cell }
            val used = Digits.of(peers.map { current.solution[it] }) or Digits.bit(current.solution[cell])
            val options = Digits.list(Digits.ALL and used.inv())
            if (options.isEmpty()) continue
            val trial = current.copy(solution = current.solution.toMutableList().also { it[cell] = options[rng.nextInt(options.size)] })
            val trialScore = unsolved(trial)
            if (trialScore <= score) {
                current = trial
                score = trialScore
            }
        }
        return current
    }

    /** Paniers que la déduction laisse incertains. */
    private fun unsolved(level: Level): Int = Solver.deduce(level).cands?.count { Digits.count(it) > 1 } ?: level.whites.size

    /** Offre des paniers là où la déduction bloque, jusqu'à ce qu'elle aille au bout ; `null` au-delà de [max]. */
    fun withGivens(
        level: Level,
        max: Int,
    ): Level? {
        var current = level
        repeat(max) {
            val cands = Solver.deduce(current).cands ?: return null
            val open = current.whites.filter { Digits.count(cands[it]) > 1 }
            if (open.isEmpty()) return current
            val pick = open.maxBy { Digits.count(cands[it]) * BIG + (current.size - it) }
            current = current.copy(givens = current.givens + pick)
        }
        return current.takeIf { Solver.deduce(it).solved }
    }

    /** Plan des étals : `true` pour un panier. Symétrique par demi-tour, bord de bois, étals de 2 à [GenParams.maxRun]. */
    fun shape(
        params: GenParams,
        rng: Mulberry32,
    ): BooleanArray? {
        val w = params.width
        val h = params.height
        val white = BooleanArray(w * h) { it % w > 0 && it / w > 0 }

        fun close(cell: Int) {
            val x = cell % w
            val y = cell / w
            white[cell] = false
            white[(h - y) * w + (w - x)] = false
        }
        for (cell in white.indices) {
            if (white[cell] && rng.next() < params.density) close(cell)
        }
        var guard = 0
        while (guard++ < w * h) {
            val bad = white.indices.firstOrNull { white[it] && (span(white, w, it, 1) < 2 || span(white, w, it, w) < 2) }
            val long =
                white.indices.firstOrNull {
                    white[it] &&
                        (span(white, w, it, 1) > params.maxRun || span(white, w, it, w) > params.maxRun)
                }
            when {
                bad != null -> close(bad)
                long != null -> close(long)
                else -> break
            }
        }
        val count = white.count { it }
        return white.takeIf { count >= params.minFill * (w - 1) * (h - 1) && connected(it, w) }
    }

    /** Remplit le plan de chiffres sans répétition dans un étal ; `null` si le tirage s'enlise. */
    fun fill(
        params: GenParams,
        shape: BooleanArray,
        rng: Mulberry32,
    ): List<Int>? {
        val w = params.width
        val cells = shape.indices.filter { shape[it] }
        val values = IntArray(shape.size)
        var budget = BACKTRACK_BUDGET

        fun used(cell: Int): Int {
            var mask = 0
            for (step in intArrayOf(1, w)) {
                var c = cell - step
                while (c >= 0 && shape[c] && (step == w || c / w == cell / w)) {
                    mask = mask or Digits.bit(values[c])
                    c -= step
                }
                c = cell + step
                while (c < shape.size && shape[c] && (step == w || c / w == cell / w)) {
                    mask = mask or Digits.bit(values[c])
                    c += step
                }
            }
            return mask
        }

        fun place(k: Int): Boolean {
            if (k == cells.size) return true
            if (--budget < 0) return false
            val cell = cells[k]
            val options =
                Digits
                    .list(Digits.ALL and used(cell).inv())
                    .map { it to rng.next() - params.extremes * abs(it - MIDDLE) / MIDDLE }
                    .sortedBy { it.second }
                    .map { it.first }
            for (d in options) {
                values[cell] = d
                if (place(k + 1)) return true
            }
            values[cell] = 0
            return false
        }
        return if (place(0)) values.toList() else null
    }

    /** Longueur du segment de paniers qui passe par [cell] dans la direction [step] (1 : ligne, largeur : colonne). */
    private fun span(
        white: BooleanArray,
        w: Int,
        cell: Int,
        step: Int,
    ): Int {
        fun same(c: Int) = c in white.indices && white[c] && (step == w || c / w == cell / w)
        var n = 1
        var c = cell - step
        while (same(c)) {
            n++
            c -= step
        }
        c = cell + step
        while (same(c)) {
            n++
            c += step
        }
        return n
    }

    private fun connected(
        white: BooleanArray,
        w: Int,
    ): Boolean {
        val cells = white.indices.filter { white[it] }
        if (cells.isEmpty()) return false
        val seen = HashSet<Int>()
        val stack = ArrayDeque(listOf(cells.first()))
        while (stack.isNotEmpty()) {
            val c = stack.removeLast()
            if (!seen.add(c)) continue
            for (n in listOf(c - 1, c + 1, c - w, c + w)) {
                val adjacent = n == c - w || n == c + w || n / w == c / w
                if (adjacent && n in white.indices && white[n]) stack += n
            }
        }
        return seen.size == cells.size
    }

    private const val BIG = 1000
    private const val MIDDLE = 5
    private const val BACKTRACK_BUDGET = 20_000
}

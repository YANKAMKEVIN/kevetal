package dev.kevin.kevetal.domain.solver

import dev.kevin.kevetal.domain.model.Level

/** Ce que la déduction pure (sans deviner) tire d'une grille. */
data class Deduction(
    /** Candidats restants de chaque case (0 pour le bois), ou `null` si la grille est contradictoire. */
    val cands: List<Int>?,
    /** Passes complètes sur les étals avant de ne plus rien apprendre : mesure de la profondeur du raisonnement. */
    val passes: Int,
) {
    val contradiction: Boolean get() = cands == null

    /** Chaque panier n'a plus qu'un chiffre possible. */
    val solved: Boolean get() = cands != null && cands.all { it == 0 || Digits.count(it) == 1 }
}

/**
 * Solveur des grilles. La déduction filtre chaque étal jusqu'à ce que plus rien ne bouge : si elle
 * suffit à tout remplir, la grille se résout sans deviner et sa solution est unique. Le comptage par
 * essais (avec la même déduction à chaque pas) dit combien de solutions existent, jusqu'à une limite.
 */
object Solver {
    /** Déduit tout ce qui peut l'être à partir des chiffres [values] (0 = vide), sans deviner. */
    fun deduce(
        level: Level,
        values: List<Int> = List(level.size) { if (it in level.givens) level.solution[it] else 0 },
    ): Deduction {
        val cands =
            IntArray(level.size) {
                if (!level.isWhite(it)) {
                    0
                } else if (values[it] != 0) {
                    Digits.bit(values[it])
                } else {
                    Digits.ALL
                }
            }
        val passes = propagate(level, cands, RunFilter())
        return Deduction(if (passes < 0) null else cands.toList(), passes.coerceAtLeast(0))
    }

    /** Nombre de solutions de la grille (en comptant ses paniers offerts), plafonné à [limit]. */
    fun count(
        level: Level,
        limit: Int = 2,
    ): Int {
        val cands =
            IntArray(level.size) {
                if (!level.isWhite(it)) {
                    0
                } else if (it in
                    level.givens
                ) {
                    Digits.bit(level.solution[it])
                } else {
                    Digits.ALL
                }
            }
        val filter = RunFilter()
        if (propagate(level, cands, filter) < 0) return 0
        return search(level, cands, filter, limit)
    }

    private fun search(
        level: Level,
        cands: IntArray,
        filter: RunFilter,
        limit: Int,
    ): Int {
        var pick = -1
        for (cell in level.whites) {
            val n = Digits.count(cands[cell])
            if (n > 1 && (pick < 0 || n < Digits.count(cands[pick]))) pick = cell
        }
        if (pick < 0) return 1
        var found = 0
        for (digit in Digits.list(cands[pick])) {
            val trial = cands.copyOf()
            trial[pick] = Digits.bit(digit)
            if (propagate(level, trial, filter) >= 0) found += search(level, trial, filter, limit - found)
            if (found >= limit) break
        }
        return found
    }

    /**
     * Filtre les étals jusqu'au point fixe. Renvoie le nombre de passes utiles, ou -1 sur une contradiction.
     */
    internal fun propagate(
        level: Level,
        cands: IntArray,
        filter: RunFilter,
    ): Int {
        var passes = 0
        var changed = true
        while (changed) {
            changed = false
            for (run in level.runs) {
                val local = IntArray(run.length) { cands[run.cells[it]] }
                val next = filter.filter(run.sum, local) ?: return -1
                for (i in 0 until run.length) {
                    if (next[i] != local[i]) {
                        cands[run.cells[i]] = next[i]
                        changed = true
                    }
                }
            }
            if (changed) passes++
        }
        return passes
    }
}

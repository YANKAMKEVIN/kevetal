package dev.kevin.kevetal.domain.model

/**
 * Un étal : une suite de paniers (cases blanches) sur une ligne ou une colonne, dont les fruits doivent
 * atteindre [sum], chaque chiffre au plus une fois. Le panneau du total est posé sur la case bois [clue],
 * juste avant le premier panier.
 */
data class Run(
    val id: Int,
    val horizontal: Boolean,
    val clue: Int,
    val cells: List<Int>,
    val sum: Int,
) {
    val length: Int get() = cells.size
}

/**
 * Une grille du marché, [width] x [height] cases, rangée par rangée. [solution] vaut 0 pour une case
 * bois (panneau ou étal fermé) et le chiffre attendu (1 à 9) pour un panier. Les paniers de [givens]
 * sont déjà remplis au départ. La première rangée et la première colonne sont toujours en bois.
 */
data class Level(
    val width: Int,
    val height: Int,
    val solution: List<Int>,
    val givens: Set<Int> = emptySet(),
) {
    val size: Int get() = width * height

    /** Tous les étals : d'abord ceux en ligne (rangée par rangée), puis ceux en colonne. */
    val runs: List<Run> = buildRuns(width, height, solution)

    /** Étal en ligne de chaque case, ou -1. */
    val acrossOf: List<Int> = runIndex(true)

    /** Étal en colonne de chaque case, ou -1. */
    val downOf: List<Int> = runIndex(false)

    /** Les paniers, dans l'ordre de lecture. */
    val whites: List<Int> = solution.indices.filter { solution[it] != 0 }

    fun isWhite(cell: Int): Boolean = cell in solution.indices && solution[cell] != 0

    fun x(cell: Int): Int = cell % width

    fun y(cell: Int): Int = cell / width

    fun index(
        x: Int,
        y: Int,
    ): Int = y * width + x

    /** Les étals d'une case (en ligne puis en colonne). */
    fun runsOf(cell: Int): List<Run> = listOfNotNull(runs.getOrNull(acrossOf[cell]), runs.getOrNull(downOf[cell]))

    /** Étals dont le panneau est posé sur la case [cell] (au plus un en ligne et un en colonne). */
    fun cluesAt(cell: Int): List<Run> = runs.filter { it.clue == cell }

    private fun runIndex(horizontal: Boolean): List<Int> {
        val index = MutableList(size) { -1 }
        runs.filter { it.horizontal == horizontal }.forEach { run -> run.cells.forEach { index[it] = run.id } }
        return index
    }

    private companion object {
        fun buildRuns(
            width: Int,
            height: Int,
            solution: List<Int>,
        ): List<Run> {
            val runs = ArrayList<Run>()
            for (horizontal in listOf(true, false)) {
                val lines = if (horizontal) height else width
                for (line in 0 until lines) {
                    val at: (Int) -> Int = { k -> if (horizontal) line * width + k else k * width + line }
                    lineRuns(if (horizontal) width else height, at, solution).forEach { range ->
                        val cells = range.map(at)
                        runs += Run(runs.size, horizontal, at(range.first - 1), cells, cells.sumOf { solution[it] })
                    }
                }
            }
            return runs
        }

        /** Positions des suites d'au moins deux paniers d'une rangée, hors première case (celle des panneaux). */
        fun lineRuns(
            span: Int,
            at: (Int) -> Int,
            solution: List<Int>,
        ): List<IntRange> {
            val found = ArrayList<IntRange>()
            var start = -1
            for (k in 0..span) {
                val white = k in 1 until span && solution.getOrElse(at(k)) { 0 } != 0
                if (white && start < 0) start = k
                if (!white && start >= 0) {
                    if (k - start >= 2) found += start until k
                    start = -1
                }
            }
            return found
        }
    }
}

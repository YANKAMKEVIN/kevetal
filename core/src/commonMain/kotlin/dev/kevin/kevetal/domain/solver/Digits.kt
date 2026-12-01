package dev.kevin.kevetal.domain.solver

/**
 * Ensembles de chiffres 1 à 9 codés en bits (le bit d pour le chiffre d), et la table des « recettes » :
 * toutes les façons d'atteindre un total avec un nombre donné de chiffres distincts.
 */
object Digits {
    const val ALL: Int = 0x3FE
    private const val MASKS = 1024
    private const val MAX_SUM = 45

    fun bit(digit: Int): Int = 1 shl digit

    fun count(mask: Int): Int = mask.countOneBits()

    fun sum(mask: Int): Int = SUMS[mask and ALL]

    fun list(mask: Int): List<Int> = (1..9).filter { mask and bit(it) != 0 }

    fun of(digits: Iterable<Int>): Int = digits.fold(0) { m, d -> m or bit(d) }

    /** Seul chiffre de [mask], ou 0 s'il y en a zéro ou plusieurs. */
    fun single(mask: Int): Int = if (count(mask) == 1) mask.countTrailingZeroBits() else 0

    /** Recettes pour [length] chiffres distincts qui font [sum]. */
    fun combos(
        length: Int,
        sum: Int,
    ): List<Int> = if (length !in 1..9 || sum !in 1..MAX_SUM) emptyList() else COMBOS[length][sum]

    /** Peut-on encore faire [sum] avec [length] chiffres distincts pris hors de [used] ? */
    fun reachable(
        sum: Int,
        length: Int,
        used: Int,
    ): Boolean = combos(length, sum).any { it and used == 0 }

    private val SUMS = IntArray(MASKS) { m -> (1..9).filter { m and (1 shl it) != 0 }.sum() }

    private val COMBOS: List<List<List<Int>>> =
        List(10) { length ->
            List(MAX_SUM + 1) { sum -> (0 until MASKS step 2).filter { it.countOneBits() == length && SUMS[it] == sum } }
        }
}

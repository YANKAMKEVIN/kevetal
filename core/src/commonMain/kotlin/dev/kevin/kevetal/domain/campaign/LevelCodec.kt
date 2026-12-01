package dev.kevin.kevetal.domain.campaign

import dev.kevin.kevetal.domain.model.Level

/**
 * Écriture compacte d'une grille, rangée par rangée séparées par `/` : `#` pour le bois, `1` à `9`
 * pour un panier et son chiffre attendu, `a` à `i` pour un panier offert (1 à 9).
 * Exemple : `###/#ac/#b4`.
 */
object LevelCodec {
    private const val BLOCK = '#'

    fun encode(level: Level): String =
        (0 until level.height).joinToString("/") { y ->
            (0 until level.width)
                .map { x ->
                    val cell = level.index(x, y)
                    val v = level.solution[cell]
                    when {
                        v == 0 -> BLOCK
                        cell in level.givens -> 'a' + (v - 1)
                        else -> '0' + v
                    }
                }.joinToString("")
        }

    fun decode(text: String): Level {
        val rows = text.split('/')
        val width = rows.first().length
        require(rows.all { it.length == width }) { "Rangées de longueurs différentes : $text" }
        val solution = ArrayList<Int>()
        val givens = HashSet<Int>()
        rows.forEach { row ->
            row.forEach { c ->
                when (c) {
                    BLOCK -> solution += 0
                    in '1'..'9' -> solution += c - '0'
                    in 'a'..'i' -> {
                        givens += solution.size
                        solution += c - 'a' + 1
                    }
                    else -> throw IllegalArgumentException("Caractère inconnu « $c » dans $text")
                }
            }
        }
        return Level(width, rows.size, solution, givens)
    }
}

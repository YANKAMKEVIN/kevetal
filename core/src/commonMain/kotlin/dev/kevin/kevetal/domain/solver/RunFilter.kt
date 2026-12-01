package dev.kevin.kevetal.domain.solver

/**
 * Filtre d'un étal : garde dans chaque panier les seuls chiffres qui entrent dans au moins une façon
 * complète de remplir l'étal (recette juste, chiffres distincts, candidats de chaque panier respectés).
 * C'est le raisonnement d'un joueur qui « fait le tour » d'un étal, sans rien deviner.
 */
internal class RunFilter {
    private val forward = BooleanArray(MASKS)
    private val finish = BooleanArray(MASKS)

    /**
     * Restreint [cands] (candidats des paniers de l'étal, dans l'ordre) pour un total [sum].
     * Renvoie les nouveaux candidats, ou `null` si l'étal ne peut plus être rempli.
     */
    fun filter(
        sum: Int,
        cands: IntArray,
    ): IntArray? {
        val length = cands.size
        val out = IntArray(length)
        val union = cands.fold(0) { m, c -> m or c }
        for (combo in Digits.combos(length, sum)) {
            if (combo and union.inv() != 0) continue
            support(combo, cands, out)
        }
        return if (out.any { it == 0 }) null else out
    }

    /** Ajoute à [out] les chiffres de [combo] qui ont une place dans une affectation complète. */
    private fun support(
        combo: Int,
        cands: IntArray,
        out: IntArray,
    ) {
        val length = cands.size
        // Arrière : depuis le sous-ensemble déjà placé (dans l'ordre des paniers), peut-on finir ?
        var sub = combo
        while (true) {
            val i = sub.countOneBits()
            finish[sub] =
                if (i == length) {
                    true
                } else {
                    var ok = false
                    var rest = combo and sub.inv() and cands[i]
                    while (rest != 0 && !ok) {
                        val b = rest and -rest
                        ok = finish[sub or b]
                        rest = rest xor b
                    }
                    ok
                }
            if (sub == 0) break
            sub = (sub - 1) and combo
        }
        if (!finish[0]) return
        // Avant : chaque étape atteignable qui peut finir donne un chiffre possible au panier suivant.
        forEachSubset(combo) { forward[it] = false }
        forward[0] = true
        forEachSubsetAscending(combo) { s ->
            if (!forward[s]) return@forEachSubsetAscending
            val i = s.countOneBits()
            if (i == length) return@forEachSubsetAscending
            var rest = combo and s.inv() and cands[i]
            while (rest != 0) {
                val b = rest and -rest
                if (finish[s or b]) {
                    forward[s or b] = true
                    out[i] = out[i] or b
                }
                rest = rest xor b
            }
        }
    }

    private inline fun forEachSubset(
        combo: Int,
        action: (Int) -> Unit,
    ) {
        var sub = combo
        while (true) {
            action(sub)
            if (sub == 0) break
            sub = (sub - 1) and combo
        }
    }

    /** Sous-ensembles par taille croissante : un état n'est vu qu'une fois tous ses prédécesseurs traités. */
    private inline fun forEachSubsetAscending(
        combo: Int,
        action: (Int) -> Unit,
    ) {
        val n = combo.countOneBits()
        for (k in 0..n) {
            forEachSubset(combo) { if (it.countOneBits() == k) action(it) }
        }
    }

    private companion object {
        const val MASKS = 1024
    }
}

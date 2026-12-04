package dev.kevin.kevetal.palette

/**
 * Palette du marché, en ARGB, partagée par l'écran et vérifiée par les tests du moteur : l'osier
 * tressé des paniers, le papier des étiquettes de prix, l'encre brune, le bleu des teinturières pour
 * seule couleur d'action, le rouge des prix et de la ficelle, le bois sombre des panneaux.
 * Tout ce qui porte un état du jeu a en plus une forme ou un symbole (cadre, hachures, coche, sceau).
 */
object Palette {
    const val CREAM: Long = 0xFFFBF1DC
    const val CREAM_DEEP: Long = 0xFFF1DFBA
    const val LINE: Long = 0xFFDCC08E
    const val PAPER: Long = 0xFFF7EBD0
    const val INK: Long = 0xFF3E2414
    const val INK_SOFT: Long = 0xFF65452F
    const val ACTION: Long = 0xFF2E5E8C
    const val ACTION_LIGHT: Long = 0xFF5B8DBB
    const val ACTION_DEEP: Long = 0xFF1D4264
    const val GOLD: Long = 0xFFF4B53A
    const val GOLD_DEEP: Long = 0xFFC9820E
    const val DANGER: Long = 0xFFB3341F
    const val LEAF: Long = 0xFF2E8B4A
    const val WOOD: Long = 0xFF7B4A2B
    const val WOOD_DARK: Long = 0xFF4E2C17
    const val BASKET: Long = 0xFFE8C285
    const val BASKET_DARK: Long = 0xFFB07F3A
    const val GIVEN: Long = 0xFFCBB79A
    const val WHITE: Long = 0xFFFFFFFF
    const val SCRIM_OPAQUE: Long = 0xFF2A1608

    /** L'osier : le brin, son dos éclairé, son flanc à l'ombre, le creux entre deux brins. */
    const val OSIER: Long = 0xFFC98B3A
    const val OSIER_LIGHT: Long = 0xFFE2AD5E
    const val OSIER_SHADE: Long = 0xFF9C6626
    const val OSIER_GAP: Long = 0xFF6B4316

    /** La natte du fond des écrans : un osier plus pâle, qui laisse les paniers ressortir. */
    const val MAT: Long = 0xFFDDB06A
    const val MAT_LIGHT: Long = 0xFFEBC789
    const val MAT_SHADE: Long = 0xFFC2924C
    const val MAT_GAP: Long = 0xFFA87A3A

    /** Couleurs qui portent un état de case : sélection, erreur, étal vendu, panier offert, panier vide. */
    val STATES: Map<String, Long> =
        mapOf("sélection" to GOLD, "erreur" to DANGER, "vendu" to LEAF, "offert" to GIVEN, "panier" to BASKET, "action" to ACTION)

    /** Paires texte / fond utilisées à l'écran. */
    val TEXTS: Map<String, Pair<Long, Long>> =
        mapOf(
            "encre sur papier" to (INK to PAPER),
            "encre sur crème" to (INK to CREAM),
            "encre sur crème foncée" to (INK to CREAM_DEEP),
            "encre sur or" to (INK to GOLD),
            "encre sur panier" to (INK to BASKET),
            "encre sur panier offert" to (INK to GIVEN),
            "encre douce sur papier" to (INK_SOFT to PAPER),
            "encre douce sur crème" to (INK_SOFT to CREAM),
            "encre douce sur crème foncée" to (INK_SOFT to CREAM_DEEP),
            "papier sur bois sombre" to (PAPER to WOOD_DARK),
            "blanc sur indigo profond" to (WHITE to ACTION_DEEP),
            "blanc sur le voile" to (WHITE to SCRIM_OPAQUE),
            "bleu sur étiquette" to (ACTION to PAPER),
            "rouge sur étiquette" to (DANGER to PAPER),
            "étiquette sur bleu" to (PAPER to ACTION),
            "étiquette sur rouge" to (PAPER to DANGER),
            "étiquette sur le voile" to (PAPER to SCRIM_OPAQUE),
            "encre sur osier" to (INK to OSIER),
            "encre sur la natte" to (INK to MAT),
        )
}

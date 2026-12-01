package dev.kevin.kevetal.palette

/**
 * Palette du marché, en ARGB, partagée par l'écran et vérifiée par les tests du moteur : fond crème,
 * encre brune, une seule couleur d'action (l'indigo des teinturières), bois sombre des panneaux.
 * Tout ce qui porte un état du jeu a en plus une forme ou un symbole (cadre, hachures, coche, sceau).
 */
object Palette {
    const val CREAM: Long = 0xFFFBF1DC
    const val CREAM_DEEP: Long = 0xFFF1DFBA
    const val LINE: Long = 0xFFDCC08E
    const val PAPER: Long = 0xFFFFFAF0
    const val INK: Long = 0xFF3E2414
    const val INK_SOFT: Long = 0xFF65452F
    const val ACTION: Long = 0xFF2E4A9E
    const val ACTION_LIGHT: Long = 0xFF5C7BD4
    const val ACTION_DEEP: Long = 0xFF1E3170
    const val GOLD: Long = 0xFFF4B53A
    const val GOLD_DEEP: Long = 0xFFC9820E
    const val DANGER: Long = 0xFFC0392B
    const val LEAF: Long = 0xFF2E8B4A
    const val WOOD: Long = 0xFF7B4A2B
    const val WOOD_DARK: Long = 0xFF4E2C17
    const val BASKET: Long = 0xFFE8C285
    const val BASKET_DARK: Long = 0xFFB07F3A
    const val GIVEN: Long = 0xFFCBB79A
    const val WHITE: Long = 0xFFFFFFFF
    const val SCRIM_OPAQUE: Long = 0xFF2A1608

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
        )
}

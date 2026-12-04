package dev.kevin.kevetal.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : un panier d'au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 64.dp

    /** Le panier qui porte le verbe du jeu au-dessus du niveau. */
    val buttonHeightTall = 76.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 248.dp
    val iconButton = 48.dp

    /** Petite étiquette à icône : 48 dp de large, 52 de haut avec son œillet. */
    val tagButtonHeight = 52.dp

    /** La corde tendue en haut des écrans, et la hauteur où pendent ses étiquettes. */
    val lineAt = 4.dp
    val hangFrom = 14.dp

    /** La ficelle d'une fenêtre qui descend du haut de l'écran : plus longue que tout écran. */
    val hangingString = 1200.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val topBar = 60.dp
    val toolBar = 72.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotBig = 168.dp
    val stamp = 64.dp
    val hand = 54.dp
    val messageStrip = 60.dp
    val mascotSmall = 96.dp
    val chip = 36.dp

    /** Touches du pavé : des étiquettes de 52 dp de haut, au moins 56 de large sur un téléphone de 360 dp. */
    val keyHeight = 52.dp
    val keyGap = 6.dp
    val fruitBadge = 14.dp

    /** Étiquettes : coin coupé, œillet et sa ficelle. */
    val tagCut = 8.dp
    val tagCutBig = 22.dp
    val tagCorner = 3.dp
    val eyelet = 4.5.dp
    val twine = 2.dp
    val tagLift = 2.5.dp

    /** Paniers : bourrelet tressé du haut, fuite des flancs, arrondi du fond. */
    val basketRim = 11.dp
    val basketRimSmall = 8.dp
    val basketTaper = 9.dp
    val basketRound = 12.dp
    val basketPlate = 36.dp

    /** Outils de la partie : trois petits paniers. */
    val toolWidth = 104.dp
    val toolHeight = 56.dp
    val toolIcon = 22.dp

    /** Perles du chemin vers le coffre, enfilées sur la ficelle. */
    val bead = 11.dp
    val beadRow = 20.dp
}

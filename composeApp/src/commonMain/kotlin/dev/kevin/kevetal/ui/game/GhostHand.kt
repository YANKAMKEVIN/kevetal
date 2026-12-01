package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.components.pulse
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors

/**
 * La main du tutoriel : un seul doigt, posé sur la seule cible à toucher, qui tapote doucement.
 * Le [modifier] la place (son bout de doigt est en haut, un peu à gauche du centre de l'icône).
 */
@Composable
fun GhostHand(modifier: Modifier = Modifier) {
    val beat by pulse(true, HAND_MS)
    Icon(
        EtalIcons.Hand,
        contentDescription = null,
        tint = EtalColors.Ink,
        modifier =
            modifier
                .size(Dimens.hand)
                .testTag("main")
                .graphicsLayer {
                    translationY = beat * size.height * BOB
                    val s = 1f - beat * PRESS
                    scaleX = s
                    scaleY = s
                },
    )
}

/** Décalage du bout du doigt dans l'icône de la main, en fraction de sa taille. */
const val HAND_TIP_X = 0.38f
const val HAND_TIP_Y = 0.12f

private const val HAND_MS = 650
private const val BOB = 0.14f
private const val PRESS = 0.08f

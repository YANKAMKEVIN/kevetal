package dev.kevin.kevetal.ui.osier

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import dev.kevin.kevetal.ui.components.LocalAnimated

/**
 * Le mouvement du jeu au repos : une étiquette se balance au bout de sa ficelle, de quelques degrés,
 * comme sous un souffle d'air entre les étals. La valeur va de -1 à 1 ; elle reste à 0 quand les
 * animations sont coupées. Seule une rotation de calque change : rien n'est redessiné.
 */
@Composable
fun rememberBalancement(periodMs: Int = SWAY_MS): State<Float> {
    if (!LocalAnimated.current) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "balancement").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "balancement",
    )
}

/**
 * Penche l'élément de [rest] degrés et le fait osciller de [swing] degrés autour, pendu à
 * [pivotTop] de son bord haut, au milieu (là où la ficelle le tient : son œillet).
 */
fun Modifier.balance(
    sway: State<Float>,
    rest: Float = 0f,
    swing: Float = SWING,
    pivotTop: Dp = eyeletDrop,
): Modifier =
    graphicsLayer {
        transformOrigin = TransformOrigin(0.5f, if (size.height > 0f) pivotTop.toPx() / size.height else 0f)
        rotationZ = rest + sway.value * swing
    }

private const val SWAY_MS = 2600
private const val SWING = 1.6f

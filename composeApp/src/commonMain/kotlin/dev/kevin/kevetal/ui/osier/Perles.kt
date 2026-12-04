package dev.kevin.kevetal.ui.osier

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors

/**
 * Le chemin vers le prochain coffre : [of] perles enfilées sur une ficelle, [done] déjà gagnées
 * (pleines, rouges) et les autres à gagner (creuses). La couleur n'est pas seule : la forme change.
 */
@Composable
fun Perles(
    done: Int,
    of: Int,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.height(Dimens.beadRow)) {
        val radius = Dimens.bead.toPx() / 2
        val y = size.height / 2
        val path = ficellePath(Offset(0f, y), Offset(size.width, y))
        drawFicelle(path, Dimens.twine.toPx() * THIN)
        val step = (size.width - radius * 2) / (of - 1).coerceAtLeast(1)
        val rtl = layoutDirection == LayoutDirection.Rtl
        for (i in 0 until of) {
            val along = radius + step * i
            val center = Offset(if (rtl) size.width - along else along, y)
            if (i < done) {
                drawCircle(EtalColors.Danger, radius, center)
                drawCircle(
                    EtalColors.Paper.copy(alpha = SHINE),
                    radius * SHINE_SIZE,
                    Offset(
                        center.x - radius * SHINE_AT,
                        y - radius * SHINE_AT,
                    ),
                )
            } else {
                drawCircle(EtalColors.Paper, radius * HOLLOW, center)
                drawCircle(EtalColors.InkSoft, radius * HOLLOW, center, style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}

private const val THIN = 0.75f
private const val SHINE = 0.55f
private const val SHINE_SIZE = 0.28f
private const val SHINE_AT = 0.3f
private const val HOLLOW = 0.72f

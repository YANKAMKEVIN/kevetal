package dev.kevin.kevetal.ui.osier

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors

/**
 * La ficelle de boucher, torsadée rouge et blanc : elle tient les étiquettes. [path] est son tracé,
 * [width] son épaisseur en pixels. Elle porte une ombre courte, comme posée sur la natte.
 */
fun DrawScope.drawFicelle(
    path: Path,
    width: Float,
) {
    translate(width * SHADOW_SIDE, width * SHADOW_DROP) {
        drawPath(path, EtalColors.Shadow, style = Stroke(width * SHADOW_GROW, cap = StrokeCap.Round))
    }
    drawPath(path, EtalColors.Paper, style = Stroke(width, cap = StrokeCap.Round))
    val twist = PathEffect.dashPathEffect(floatArrayOf(width * TWIST, width * TWIST))
    drawPath(path, EtalColors.Danger, style = Stroke(width, pathEffect = twist))
}

/** Une ficelle tendue de [from] à [to], qui pend de [sag] pixels en son milieu. */
fun ficellePath(
    from: Offset,
    to: Offset,
    sag: Float = 0f,
): Path =
    Path().apply {
        moveTo(from.x, from.y)
        quadraticTo((from.x + to.x) / 2, (from.y + to.y) / 2 + sag * 2, to.x, to.y)
    }

/**
 * Une ficelle tendue en travers, à [at] du haut, d'un bord à l'autre et un peu au-delà : la corde à
 * linge du marché, où pendent les étiquettes. Elle dépasse de [overhang] de chaque côté.
 */
fun Modifier.ficelleTendue(
    at: Dp,
    overhang: Dp = Dimens.twine * 8,
    sag: Dp = Dimens.twine,
): Modifier =
    drawWithCache {
        val y = at.toPx()
        val out = overhang.toPx()
        val path = ficellePath(Offset(-out, y), Offset(size.width + out, y), sag.toPx())
        val width = Dimens.twine.toPx()
        onDrawBehind { drawFicelle(path, width) }
    }

private const val SHADOW_SIDE = 0.3f
private const val SHADOW_DROP = 0.6f
private const val SHADOW_GROW = 1.4f
private const val TWIST = 1.6f

package dev.kevin.kevetal.ui.osier

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors

/**
 * Le panier : la forme des boutons qui agissent. Un corps d'osier tressé ([osier], voir
 * [rememberOsier]) qui se resserre vers un fond arrondi, coiffé d'un bourrelet torsadé de hauteur
 * [rim] qui déborde un peu des flancs. Les flancs et le fond sont à l'ombre : le panier a du ventre.
 */
fun Modifier.panier(
    osier: Brush,
    rim: Dp = Dimens.basketRim,
    taper: Dp = Dimens.basketTaper,
): Modifier =
    drawWithCache {
        val rimPx = rim.toPx()
        val body = panierPath(size, rimPx, taper.toPx(), Dimens.basketRound.toPx())
        val over = Dimens.tagCorner.toPx()
        val band = Path().apply { addRoundRect(RoundRect(Rect(-over, 0f, size.width + over, rimPx), CornerRadius(rimPx / 2))) }
        val line = 1.dp.toPx()
        val drop = Dimens.tagLift.toPx() * SHADOW_DROP
        val dark = EtalColors.OsierGap.copy(alpha = BELLY)
        val none = EtalColors.OsierGap.copy(alpha = 0f)
        val flanks = Brush.horizontalGradient(0f to dark, FLANK to none, 1f - FLANK to none, 1f to dark)
        val bottom = Brush.verticalGradient(FLOOR to none, 1f to dark)
        onDrawBehind {
            translate(top = drop) { drawPath(body, EtalColors.Shadow) }
            drawPath(body, osier)
            clipPath(body) {
                drawRect(flanks)
                drawRect(bottom)
            }
            drawPath(body, EtalColors.OsierGap, style = Stroke(line))
            drawRim(band, rimPx, line)
        }
    }

/** Le corps : large en haut, sous le bourrelet, plus étroit de [taper] de chaque côté en bas. */
internal fun panierPath(
    size: Size,
    rim: Float,
    taper: Float,
    round: Float,
): Path {
    val w = size.width
    val h = size.height
    val top = rim * BODY_FROM
    return Path().apply {
        moveTo(0f, top)
        lineTo(w, top)
        lineTo(w - taper, h - round)
        quadraticTo(w - taper - round * FOOT, h, w - taper - round, h)
        lineTo(taper + round, h)
        quadraticTo(taper + round * FOOT, h, taper, h - round)
        close()
    }
}

/** Le bourrelet : une torsade, des brins clairs en biais sur le flanc sombre, cernée d'un trait. */
private fun DrawScope.drawRim(
    band: Path,
    rim: Float,
    line: Float,
) {
    drawPath(band, EtalColors.OsierShade)
    clipPath(band) {
        val step = rim * TWIST_STEP
        var x = -rim * 2
        while (x < size.width + rim) {
            drawLine(EtalColors.OsierLight, Offset(x, rim + line), Offset(x + rim * TWIST_LEAN, -line), rim * TWIST_WIDTH)
            x += step
        }
        val none = EtalColors.OsierGap.copy(alpha = 0f)
        val dark = EtalColors.OsierGap.copy(alpha = BELLY)
        drawRect(Brush.verticalGradient(RIM_SHADE to none, 1f to dark, startY = 0f, endY = rim))
    }
    drawPath(band, EtalColors.OsierGap, style = Stroke(line))
}

private const val SHADOW_DROP = 1.6f
private const val BELLY = 0.5f
private const val FLANK = 0.2f
private const val FLOOR = 0.55f
private const val BODY_FROM = 0.6f
private const val FOOT = 0.15f
private const val TWIST_STEP = 0.85f
private const val TWIST_LEAN = 0.7f
private const val TWIST_WIDTH = 0.4f
private const val RIM_SHADE = 0.5f

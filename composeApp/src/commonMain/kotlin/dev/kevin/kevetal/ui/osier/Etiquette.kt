package dev.kevin.kevetal.ui.osier

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors

/** Où l'étiquette est percée, donc quel bout a les coins coupés. */
enum class Oeillet {
    /** En haut, au milieu : l'étiquette pend à sa ficelle. */
    HAUT,

    /** Au début de la ligne (à gauche, à droite en arabe et en ourdou) : l'étiquette est couchée. */
    DEBUT,

    /** Pas d'œillet : une étiquette collée ou cousue, aux quatre coins droits. */
    AUCUN,
}

/**
 * L'étiquette de prix : le support de tout ce qui se lit hors du plateau. Du papier kraft clair, deux
 * coins coupés du côté de l'[oeillet], un œillet rouge, une ombre courte. [couture] y ajoute un point
 * de couture (les étiquettes de tissu des consignes). [attache] trace la ficelle qui monte de l'œillet
 * du haut, sur cette longueur, jusqu'à la corde où elle pend.
 */
fun Modifier.etiquette(
    oeillet: Oeillet = Oeillet.AUCUN,
    papier: Color = EtalColors.Paper,
    couture: Color? = null,
    cut: Dp = Dimens.tagCut,
    attache: Dp = 0.dp,
): Modifier =
    drawWithCache {
        val cutPx = if (oeillet == Oeillet.AUCUN) 0f else cut.toPx().coerceAtMost(size.minDimension / 2)
        val path = etiquettePath(size, cutPx, Dimens.tagCorner.toPx(), oeillet, layoutDirection == LayoutDirection.Rtl)
        val hole = eyeletCenter(size, cutPx, Dimens.eyelet.toPx(), oeillet, layoutDirection == LayoutDirection.Rtl)
        val lift = Dimens.tagLift.toPx()
        val line = 1.dp.toPx()
        val string =
            if (hole != null && attache > 0.dp) ficellePath(hole, Offset(hole.x, hole.y - attache.toPx())) else null
        onDrawBehind {
            translate(lift * SHADOW_SIDE, lift) { drawPath(path, EtalColors.Shadow) }
            drawPath(path, papier)
            drawPath(path, EtalColors.LabelEdge, style = Stroke(line))
            if (couture != null) drawStitches(couture, cutPx, oeillet, line)
            if (hole != null) {
                drawCircle(EtalColors.Danger, Dimens.eyelet.toPx(), hole)
                drawCircle(EtalColors.OsierGap, Dimens.eyelet.toPx() * HOLE, hole)
            }
            if (string != null) drawFicelle(string, Dimens.twine.toPx())
        }
    }

/** Le contour de l'étiquette : un rectangle aux coins à peine adoucis, deux coins coupés côté œillet. */
internal fun etiquettePath(
    size: Size,
    cut: Float,
    corner: Float,
    oeillet: Oeillet,
    rtl: Boolean,
): Path {
    val w = size.width
    val h = size.height
    val path = Path()
    when (oeillet) {
        Oeillet.HAUT -> {
            path.moveTo(cut, 0f)
            path.lineTo(w - cut, 0f)
            path.lineTo(w, cut)
            path.lineTo(w, h - corner)
            path.quadraticTo(w, h, w - corner, h)
            path.lineTo(corner, h)
            path.quadraticTo(0f, h, 0f, h - corner)
            path.lineTo(0f, cut)
        }
        Oeillet.DEBUT -> {
            // Tracé pour une lecture de gauche à droite ; x() le retourne pour l'arabe et l'ourdou.
            fun x(v: Float) = if (rtl) w - v else v
            path.moveTo(x(cut), 0f)
            path.lineTo(x(w - corner), 0f)
            path.quadraticTo(x(w), 0f, x(w), corner)
            path.lineTo(x(w), h - corner)
            path.quadraticTo(x(w), h, x(w - corner), h)
            path.lineTo(x(cut), h)
            path.lineTo(x(0f), h - cut)
            path.lineTo(x(0f), cut)
        }
        Oeillet.AUCUN -> {
            path.moveTo(corner, 0f)
            path.lineTo(w - corner, 0f)
            path.quadraticTo(w, 0f, w, corner)
            path.lineTo(w, h - corner)
            path.quadraticTo(w, h, w - corner, h)
            path.lineTo(corner, h)
            path.quadraticTo(0f, h, 0f, h - corner)
            path.lineTo(0f, corner)
            path.quadraticTo(0f, 0f, corner, 0f)
        }
    }
    path.close()
    return path
}

/** Le centre de l'œillet, ou `null` pour une étiquette sans œillet. */
internal fun eyeletCenter(
    size: Size,
    cut: Float,
    radius: Float,
    oeillet: Oeillet,
    rtl: Boolean,
): Offset? =
    when (oeillet) {
        Oeillet.HAUT -> Offset(size.width / 2, radius * EYELET_INSET)
        Oeillet.DEBUT -> {
            val x = cut * EYELET_BACK + radius
            Offset(if (rtl) size.width - x else x, size.height / 2)
        }
        Oeillet.AUCUN -> null
    }

/** La distance du haut de l'étiquette au centre de son œillet du haut ([Oeillet.HAUT]). */
val eyeletDrop: Dp get() = Dimens.eyelet * EYELET_INSET

/** Le point de couture : un pointillé à l'intérieur du bord, qui évite le bout coupé. */
private fun DrawScope.drawStitches(
    color: Color,
    cut: Float,
    oeillet: Oeillet,
    line: Float,
) {
    val inset = line * STITCH_INSET
    val start = if (oeillet == Oeillet.DEBUT) cut + inset else inset
    val left = if (layoutDirection == LayoutDirection.Rtl) inset else start
    drawRoundRect(
        color,
        Offset(left, inset),
        Size(size.width - start - inset, size.height - inset * 2),
        CornerRadius(line * 2),
        style = Stroke(line * STITCH_WIDTH, pathEffect = PathEffect.dashPathEffect(floatArrayOf(line * STITCH, line * STITCH_GAP))),
    )
}

private const val SHADOW_SIDE = 0.4f
private const val HOLE = 0.48f
private const val EYELET_INSET = 1.9f
private const val EYELET_BACK = 0.55f
private const val STITCH_INSET = 5f
private const val STITCH_WIDTH = 1.3f
private const val STITCH = 4f
private const val STITCH_GAP = 3f

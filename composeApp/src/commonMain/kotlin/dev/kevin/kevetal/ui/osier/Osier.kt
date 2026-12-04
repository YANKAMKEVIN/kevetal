package dev.kevin.kevetal.ui.osier

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.theme.EtalColors
import kotlin.math.roundToInt

/**
 * La matière du jeu : l'osier tressé. Un brin passe sur un montant, sous le suivant, et le rang du
 * dessous fait l'inverse. [stake] est l'écart entre deux montants, [strand] la hauteur d'un brin.
 */
enum class Tressage(
    val light: Color,
    val base: Color,
    val shade: Color,
    val gap: Color,
    val stake: Dp,
    val strand: Dp,
) {
    /** Le fond des écrans : une natte pâle à larges brins, peu contrastée, qui laisse le reste ressortir. */
    NATTE(EtalColors.MatLight, EtalColors.Mat, EtalColors.MatShade, EtalColors.MatGap, 18.dp, 9.dp),

    /** Le corps des paniers : osier franc, brins serrés. */
    PANIER(EtalColors.OsierLight, EtalColors.Osier, EtalColors.OsierShade, EtalColors.OsierGap, 12.dp, 6.dp),
}

/**
 * Le pinceau d'osier : un carreau de tressage dessiné une seule fois par densité d'écran, puis répété.
 * Peindre un fond ou un panier ne coûte ensuite qu'un remplissage.
 */
@Composable
fun rememberOsier(tressage: Tressage = Tressage.NATTE): Brush {
    val density = LocalDensity.current
    return remember(tressage, density.density) { OsierTiles.brush(tressage, density) }
}

/** Les carreaux déjà dessinés (deux tressages, une densité par écran) : jamais redessinés. */
private object OsierTiles {
    private val brushes = HashMap<Pair<Tressage, Float>, Brush>()

    fun brush(
        tressage: Tressage,
        density: Density,
    ): Brush =
        brushes.getOrPut(tressage to density.density) {
            ShaderBrush(ImageShader(weaveTile(tressage, density), TileMode.Repeated, TileMode.Repeated))
        }
}

/** Un carreau de deux montants sur deux rangs, qui se raccorde à lui-même dans les deux sens. */
internal fun weaveTile(
    tressage: Tressage,
    density: Density,
): ImageBitmap {
    val stake = with(density) { tressage.stake.toPx() }.roundToInt().coerceAtLeast(2)
    val strand = with(density) { tressage.strand.toPx() }.roundToInt().coerceAtLeast(2)
    val image = ImageBitmap(stake * 2, strand * 2)
    val size = Size(image.width.toFloat(), image.height.toFloat())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), size) {
        drawWeave(tressage, stake.toFloat(), strand.toFloat())
    }
    return image
}

private fun DrawScope.drawWeave(
    tressage: Tressage,
    stake: Float,
    strand: Float,
) {
    drawRect(tressage.gap)
    val width = stake * STAKE_WIDTH
    for (k in 0..2) {
        val x = k * stake
        drawRect(
            Brush.horizontalGradient(listOf(tressage.shade, tressage.light, tressage.shade), x - width / 2, x + width / 2),
            Offset(x - width / 2, 0f),
            Size(width, size.height),
        )
    }
    drawStrand(tressage, Offset(0f, strand / 2), stake, strand)
    drawStrand(tressage, Offset(stake * 2, strand / 2), stake, strand)
    drawStrand(tressage, Offset(stake, strand * 1.5f), stake, strand)
}

/** Le dos visible d'un brin, là où il passe sur un montant : bombé, il plonge aux deux bouts. */
private fun DrawScope.drawStrand(
    tressage: Tressage,
    center: Offset,
    stake: Float,
    strand: Float,
) {
    val length = stake * STRAND_LENGTH
    val height = strand * STRAND_HEIGHT
    val topLeft = Offset(center.x - length / 2, center.y - height / 2)
    val size = Size(length, height)
    val radius = CornerRadius(height / 2)
    drawRoundRect(
        Brush.verticalGradient(
            0f to tressage.light,
            BELLY to tressage.base,
            1f to tressage.shade,
            startY = topLeft.y,
            endY =
                topLeft.y + height,
        ),
        topLeft,
        size,
        radius,
    )
    val dive = tressage.gap.copy(alpha = DIVE)
    val none = tressage.gap.copy(alpha = 0f)
    drawRoundRect(
        Brush.horizontalGradient(
            0f to dive,
            DIVE_END to none,
            1f - DIVE_END to none,
            1f to dive,
            startX = topLeft.x,
            endX = topLeft.x + length,
        ),
        topLeft,
        size,
        radius,
    )
    val y = topLeft.y + height * SHEEN_AT
    drawLine(
        tressage.light.copy(alpha = SHEEN),
        Offset(topLeft.x + length * SHEEN_FROM, y),
        Offset(topLeft.x + length * (1f - SHEEN_FROM), y),
        height * SHEEN_WIDTH,
    )
}

private const val STAKE_WIDTH = 0.34f
private const val STRAND_LENGTH = 1.5f
private const val STRAND_HEIGHT = 0.84f
private const val BELLY = 0.45f
private const val DIVE = 0.6f
private const val DIVE_END = 0.22f
private const val SHEEN = 0.5f
private const val SHEEN_AT = 0.3f
private const val SHEEN_FROM = 0.22f
private const val SHEEN_WIDTH = 0.1f

package dev.kevin.kevetal.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Les fruits du marché : le chiffre d se compte en d fruits de sa sorte (1 mangue, 2 bananes, 3 oranges,
 * 4 avocats, 5 tomates, 6 piments, 7 goyaves, 8 safous, 9 arachides). Le chiffre reste toujours écrit :
 * les fruits habillent, ils ne portent jamais seuls l'information.
 */
enum class Fruit(
    val main: Color,
    val dark: Color,
) {
    MANGUE(Color(0xFFF2A33A), Color(0xFFC0701A)),
    BANANE(Color(0xFFF5D44A), Color(0xFFB8941A)),
    ORANGE(Color(0xFFF07A1C), Color(0xFFB5520A)),
    AVOCAT(Color(0xFF5E8F2E), Color(0xFF3B5E1A)),
    TOMATE(Color(0xFFD9412F), Color(0xFF9C2618)),
    PIMENT(Color(0xFF9C1238), Color(0xFF5E0A20)),
    GOYAVE(Color(0xFFA8C95A), Color(0xFF6E8A2C)),
    SAFOU(Color(0xFF6A3E8C), Color(0xFF41245A)),
    ARACHIDE(Color(0xFFD9B27A), Color(0xFF9C7440)),
    ;

    companion object {
        fun of(digit: Int): Fruit = entries[(digit - 1).coerceIn(0, entries.lastIndex)]
    }
}

private val LEAF = Color(0xFF2E8B4A)

/** Les [digit] fruits d'un panier, en couronne autour du chiffre (centre [center], rayon de couronne [ring]). */
fun DrawScope.drawFruitRing(
    digit: Int,
    center: Offset,
    ring: Float,
    fruit: Float,
    alpha: Float = 1f,
) {
    val kind = Fruit.of(digit)
    for (i in 0 until digit) {
        val angle = -PI / 2 + i * 2 * PI / digit
        val c = Offset(center.x + (cos(angle) * ring).toFloat(), center.y + (sin(angle) * ring).toFloat())
        drawFruit(kind, c, fruit, alpha)
    }
}

/** Un fruit de diamètre [d] centré sur [c]. */
fun DrawScope.drawFruit(
    kind: Fruit,
    c: Offset,
    d: Float,
    alpha: Float = 1f,
) {
    val r = d / 2
    val main = kind.main.copy(alpha = alpha)
    val dark = kind.dark.copy(alpha = alpha)
    val leaf = LEAF.copy(alpha = alpha)
    when (kind) {
        Fruit.MANGUE -> {
            drawOval(main, Offset(c.x - r * 0.85f, c.y - r), Size(r * 1.7f, r * 2f))
            drawLine(leaf, Offset(c.x, c.y - r), Offset(c.x + r * 0.6f, c.y - r * 1.3f), r * 0.35f, StrokeCap.Round)
        }
        Fruit.BANANE -> {
            val path =
                Path().apply {
                    moveTo(c.x - r, c.y - r * 0.6f)
                    quadraticTo(c.x, c.y + r * 1.4f, c.x + r, c.y - r * 0.6f)
                    quadraticTo(c.x, c.y + r * 0.5f, c.x - r, c.y - r * 0.6f)
                    close()
                }
            drawPath(path, main)
            drawPath(path, dark, style = Stroke(r * 0.18f))
        }
        Fruit.ORANGE, Fruit.GOYAVE -> {
            drawCircle(main, r, c)
            drawCircle(dark, r * 0.22f, Offset(c.x + r * 0.3f, c.y - r * 0.35f))
        }
        Fruit.AVOCAT -> {
            drawOval(main, Offset(c.x - r * 0.7f, c.y - r), Size(r * 1.4f, r * 2f))
            drawCircle(dark, r * 0.35f, Offset(c.x, c.y + r * 0.25f))
        }
        Fruit.TOMATE -> {
            drawCircle(main, r, c)
            drawLine(leaf, Offset(c.x - r * 0.45f, c.y - r * 0.8f), Offset(c.x + r * 0.45f, c.y - r * 0.8f), r * 0.3f, StrokeCap.Round)
        }
        Fruit.PIMENT -> {
            val path =
                Path().apply {
                    moveTo(c.x - r * 0.5f, c.y - r * 0.7f)
                    lineTo(c.x + r * 0.5f, c.y - r * 0.7f)
                    quadraticTo(c.x + r * 0.3f, c.y + r * 0.6f, c.x - r * 0.2f, c.y + r)
                    close()
                }
            drawPath(path, main)
            drawLine(leaf, Offset(c.x, c.y - r * 0.7f), Offset(c.x, c.y - r * 1.1f), r * 0.3f, StrokeCap.Round)
        }
        Fruit.SAFOU -> drawOval(main, Offset(c.x - r * 0.65f, c.y - r), Size(r * 1.3f, r * 2f))
        Fruit.ARACHIDE -> {
            drawCircle(main, r * 0.6f, Offset(c.x, c.y - r * 0.42f))
            drawCircle(main, r * 0.6f, Offset(c.x, c.y + r * 0.42f))
            drawLine(dark, Offset(c.x - r * 0.4f, c.y), Offset(c.x + r * 0.4f, c.y), r * 0.15f)
        }
    }
}

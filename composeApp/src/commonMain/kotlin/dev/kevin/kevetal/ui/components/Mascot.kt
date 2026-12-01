package dev.kevin.kevetal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevetal.ui.theme.EtalColors

/** Humeurs et poses de Tantie Afi, la marchande pangoline. */
enum class Mood { HAPPY, CHEER, WINK, THINK, SAD }

/**
 * Tantie Afi, la marchande pangoline : écailles de bronze, foulard indigo à pois d'or noué sur la tête,
 * anneaux d'or aux oreilles, et son panier de fruits dans les bras. Dessinée en code, elle reste nette
 * à toutes les tailles ; ses yeux, sa bouche et ses bras suivent l'humeur du moment.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

/** Repère de 100 x 100 unités centré dans la zone de dessin. */
private class Frame(
    val u: Float,
    val left: Float,
    val top: Float,
) {
    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

private fun DrawScope.drawMascot(mood: Mood) {
    val u = size.minDimension / UNITS
    val f = Frame(u, (size.width - UNITS * u) / 2, (size.height - UNITS * u) / 2)
    drawOval(EtalColors.Shadow, f.at(18f, 89f), f.size(64f, 8f))
    drawTail(f)
    drawBody(f)
    if (mood == Mood.CHEER) drawRaisedArms(f) else drawBasket(f)
    drawHead(f, mood)
}

private fun DrawScope.drawTail(f: Frame) {
    val tail =
        Path().apply {
            moveTo(f.at(70f, 80f).x, f.at(70f, 80f).y)
            quadraticTo(f.at(92f, 82f).x, f.at(92f, 82f).y, f.at(90f, 64f).x, f.at(90f, 64f).y)
            quadraticTo(f.at(88f, 56f).x, f.at(88f, 56f).y, f.at(82f, 60f).x, f.at(82f, 60f).y)
        }
    drawPath(tail, MascotColors.ScaleDark, style = Stroke(9f * f.u, cap = StrokeCap.Round))
    drawPath(tail, MascotColors.Scale, style = Stroke(6f * f.u, cap = StrokeCap.Round))
}

/** Le corps en poire, couvert d'écailles en rangs, le ventre clair au milieu. */
private fun DrawScope.drawBody(f: Frame) {
    drawOval(MascotColors.ScaleDark, f.at(21f, 40f), f.size(58f, 51f))
    drawOval(MascotColors.Scale, f.at(23f, 42f), f.size(54f, 47f))
    val scale = Stroke(1.6f * f.u, cap = StrokeCap.Round)
    for (row in 0 until SCALE_ROWS) {
        val y = 47f + row * 8f
        val shift = if (row % 2 == 0) 0f else 4.5f
        var x = 25f + shift
        while (x < 74f) {
            drawArc(MascotColors.ScaleDark, 0f, 180f, false, f.at(x, y), f.size(9f, 7f), style = scale)
            x += 9f
        }
    }
    drawOval(MascotColors.Skin, f.at(37f, 55f), f.size(26f, 32f))
    // Petits pieds griffus.
    for (x in listOf(32f, 58f)) {
        drawOval(MascotColors.ScaleDark, f.at(x, 85f), f.size(11f, 6f))
    }
}

/** Les bras tiennent le panier de fruits devant le ventre. */
private fun DrawScope.drawBasket(f: Frame) {
    val basket =
        Path().apply {
            moveTo(f.at(33f, 66f).x, f.at(33f, 66f).y)
            lineTo(f.at(67f, 66f).x, f.at(67f, 66f).y)
            lineTo(f.at(62f, 82f).x, f.at(62f, 82f).y)
            lineTo(f.at(38f, 82f).x, f.at(38f, 82f).y)
            close()
        }
    // Les fruits dépassent du panier : mangue, avocat, orange.
    drawOval(MascotColors.Mango, f.at(36f, 58f), f.size(12f, 10f))
    drawCircle(MascotColors.Avocado, 5.5f * f.u, f.at(51f, 61f))
    drawCircle(MascotColors.Orange, 5f * f.u, f.at(61f, 62f))
    drawLine(MascotColors.Leaf, f.at(42f, 58f), f.at(45f, 55f), 1.6f * f.u, StrokeCap.Round)
    drawPath(basket, EtalColors.Basket)
    for (y in listOf(70f, 74f, 78f)) {
        drawLine(EtalColors.BasketDark, f.at(35f + (y - 66f) / 3, y), f.at(65f - (y - 66f) / 3, y), 1.2f * f.u)
    }
    drawPath(basket, EtalColors.BasketDark, style = Stroke(1.6f * f.u))
    // Bras.
    drawLine(MascotColors.ScaleDark, f.at(27f, 56f), f.at(35f, 69f), 7f * f.u, StrokeCap.Round)
    drawLine(MascotColors.ScaleDark, f.at(73f, 56f), f.at(65f, 69f), 7f * f.u, StrokeCap.Round)
    drawLine(MascotColors.Scale, f.at(27f, 56f), f.at(35f, 69f), 4.5f * f.u, StrokeCap.Round)
    drawLine(MascotColors.Scale, f.at(73f, 56f), f.at(65f, 69f), 4.5f * f.u, StrokeCap.Round)
}

/** Bras levés de joie ; le panier attend à ses pieds. */
private fun DrawScope.drawRaisedArms(f: Frame) {
    drawRoundRect(
        EtalColors.Basket,
        f.at(68f, 78f),
        f.size(20f, 11f),
        CornerRadius(3f * f.u),
    )
    drawCircle(MascotColors.Mango, 4f * f.u, f.at(74f, 77f))
    drawCircle(MascotColors.Orange, 3.5f * f.u, f.at(82f, 77f))
    for ((from, to) in listOf(Offset(27f, 52f) to Offset(14f, 30f), Offset(73f, 52f) to Offset(86f, 30f))) {
        drawLine(MascotColors.ScaleDark, f.at(from.x, from.y), f.at(to.x, to.y), 7f * f.u, StrokeCap.Round)
        drawLine(MascotColors.Scale, f.at(from.x, from.y), f.at(to.x, to.y), 4.5f * f.u, StrokeCap.Round)
        drawCircle(MascotColors.Skin, 3f * f.u, f.at(to.x, to.y))
    }
}

/** La tête : coiffe d'écailles, visage en pointe vers le museau, foulard noué, anneaux d'or. */
private fun DrawScope.drawHead(
    f: Frame,
    mood: Mood,
) {
    drawOval(MascotColors.ScaleDark, f.at(28f, 14f), f.size(44f, 36f))
    drawOval(MascotColors.Scale, f.at(30f, 16f), f.size(40f, 32f))
    val face =
        Path().apply {
            moveTo(f.at(33f, 30f).x, f.at(33f, 30f).y)
            quadraticTo(f.at(50f, 24f).x, f.at(50f, 24f).y, f.at(67f, 30f).x, f.at(67f, 30f).y)
            cubicTo(f.at(67f, 44f).x, f.at(67f, 44f).y, f.at(57f, 52f).x, f.at(57f, 52f).y, f.at(50f, 57f).x, f.at(50f, 57f).y)
            cubicTo(f.at(43f, 52f).x, f.at(43f, 52f).y, f.at(33f, 44f).x, f.at(33f, 44f).y, f.at(33f, 30f).x, f.at(33f, 30f).y)
            close()
        }
    drawPath(face, MascotColors.Skin)
    drawOval(MascotColors.Nose, f.at(47f, 53.5f), f.size(6f, 4f))
    drawOval(MascotColors.Blush, f.at(34f, 41f), f.size(7f, 4f))
    drawOval(MascotColors.Blush, f.at(59f, 41f), f.size(7f, 4f))
    drawEyes(f, mood)
    drawMouth(f, mood)
    drawScarf(f)
    for (x in listOf(30.5f, 69.5f)) {
        drawCircle(EtalColors.Gold, 3.2f * f.u, f.at(x, 38f), style = Stroke(1.5f * f.u))
    }
}

private fun DrawScope.drawEyes(
    f: Frame,
    mood: Mood,
) {
    val line = Stroke(2.2f * f.u, cap = StrokeCap.Round)
    for ((i, x) in listOf(42f, 58f).withIndex()) {
        val closed = mood == Mood.CHEER || (mood == Mood.WINK && i == 1)
        if (closed) {
            drawArc(EtalColors.Ink, 180f, 180f, false, f.at(x - 3.5f, 35f), f.size(7f, 6f), style = line)
        } else {
            val look = if (mood == Mood.THINK) Offset(1f * f.u, -1.4f * f.u) else Offset.Zero
            drawCircle(EtalColors.Ink, 3.3f * f.u, f.at(x, 37f) + look)
            drawCircle(EtalColors.White, 1.1f * f.u, f.at(x - 1f, 35.8f) + look)
        }
    }
    if (mood == Mood.SAD) {
        drawLine(EtalColors.Ink, f.at(37f, 31f), f.at(45f, 33f), 1.8f * f.u, StrokeCap.Round)
        drawLine(EtalColors.Ink, f.at(63f, 31f), f.at(55f, 33f), 1.8f * f.u, StrokeCap.Round)
    }
}

private fun DrawScope.drawMouth(
    f: Frame,
    mood: Mood,
) {
    val line = Stroke(1.8f * f.u, cap = StrokeCap.Round)
    when (mood) {
        Mood.HAPPY, Mood.WINK -> drawArc(EtalColors.Ink, 20f, 140f, false, f.at(45f, 42f), f.size(10f, 7f), style = line)
        Mood.CHEER -> {
            drawArc(EtalColors.Ink, 0f, 180f, true, f.at(44.5f, 42f), f.size(11f, 9f))
            drawOval(MascotColors.Tongue, f.at(47.5f, 46.5f), f.size(5f, 3f))
        }
        Mood.THINK -> drawCircle(EtalColors.Ink, 1.6f * f.u, f.at(51f, 47f), style = line)
        Mood.SAD -> drawArc(EtalColors.Ink, 200f, 140f, false, f.at(45f, 46f), f.size(10f, 7f), style = line)
    }
}

/** Foulard indigo à pois d'or, noué en deux ailes au sommet. */
private fun DrawScope.drawScarf(f: Frame) {
    drawOval(EtalColors.ActionDeep, f.at(36f, 3f), f.size(14f, 11f))
    drawOval(EtalColors.ActionDeep, f.at(50f, 3f), f.size(14f, 11f))
    val wrap =
        Path().apply {
            moveTo(f.at(27f, 27f).x, f.at(27f, 27f).y)
            quadraticTo(f.at(28f, 7f).x, f.at(28f, 7f).y, f.at(50f, 8f).x, f.at(50f, 8f).y)
            quadraticTo(f.at(72f, 7f).x, f.at(72f, 7f).y, f.at(73f, 27f).x, f.at(73f, 27f).y)
            quadraticTo(f.at(50f, 20f).x, f.at(50f, 20f).y, f.at(27f, 27f).x, f.at(27f, 27f).y)
            close()
        }
    drawPath(wrap, EtalColors.Action)
    drawCircle(EtalColors.ActionDeep, 4f * f.u, f.at(50f, 9f))
    for ((x, y) in listOf(34f to 17f, 42f to 13f, 50f to 15f, 58f to 13f, 66f to 17f, 39f to 21f, 61f to 21f)) {
        drawCircle(EtalColors.Gold, 1.3f * f.u, f.at(x, y))
    }
    drawPath(wrap, EtalColors.ActionDeep, style = Stroke(1.2f * f.u))
}

private object MascotColors {
    val Scale = Color(0xFFB8773F)
    val ScaleDark = Color(0xFF7A4524)
    val Skin = Color(0xFFEBC9A4)
    val Nose = Color(0xFF5A3020)
    val Blush = Color(0x55E8705A)
    val Tongue = Color(0xFFE86A5C)
    val Mango = Color(0xFFF2A33A)
    val Avocado = Color(0xFF5E8F2E)
    val Orange = Color(0xFFF07A1C)
    val Leaf = Color(0xFF2E8B4A)
}

private const val UNITS = 100f
private const val SCALE_ROWS = 5

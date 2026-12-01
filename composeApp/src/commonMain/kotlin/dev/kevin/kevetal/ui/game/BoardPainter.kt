package dev.kevin.kevetal.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import dev.kevin.kevetal.domain.model.RunState
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.scene.BoardGeometry
import dev.kevin.kevetal.scene.BoardScene
import dev.kevin.kevetal.scene.Box
import dev.kevin.kevetal.ui.theme.EtalColors

/** Ce que le dessin d'une image doit savoir en plus de l'état et de la scène. */
class Marks(
    /** Paniers des étals du panier sélectionné (teintés d'or). */
    val peers: Set<Int>,
    /** Panier désigné par l'indice ou la main du tutoriel (il pulse). */
    val advised: Int?,
    /** Chiffre montré en aperçu dans le panier sélectionné tant qu'une touche est enfoncée. */
    val preview: Int?,
    /** Battement de 0 à 1 pour ce qui pulse. */
    val beat: Float,
)

/** Une case : panneau de bois (avec ses totaux) ou panier d'osier (avec ses fruits). */
fun DrawScope.drawCell(
    cell: Int,
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
    glyphs: Glyphs,
) {
    val level = state.game.level
    val box = g.box(cell)
    if (!level.isWhite(cell)) {
        drawWood(box, g.cell)
        level.cluesAt(cell).forEach { run ->
            drawClue(box, run.horizontal, run.sum, state.runs.getOrElse(run.id) { RunState.OPEN }, glyphs)
        }
        return
    }
    val dx = scene.shake(cell, t) * g.cell
    translate(left = dx) { drawBasket(cell, box, state, scene, t, marks, glyphs) }
}

/** Bois des étals fermés : planche sombre, veinée. */
private fun DrawScope.drawWood(
    box: Box,
    cell: Float,
) {
    drawRect(EtalColors.WoodDark, Offset(box.left, box.top), Size(box.width, box.height))
    val line = cell * VEIN
    for (k in 1..2) {
        val y = box.top + box.height * k / 3
        drawLine(EtalColors.Wood, Offset(box.left + line * 2, y), Offset(box.left + box.width - line * 2, y), line)
    }
}

/**
 * Total d'un étal sur son panneau : en haut à droite pour la ligne, en bas à gauche pour la colonne,
 * séparés par la diagonale. Étal vendu : une coche d'or ; étal impossible : une pastille rouge et un
 * point d'exclamation. La couleur n'est jamais seule.
 */
private fun DrawScope.drawClue(
    box: Box,
    horizontal: Boolean,
    sum: Int,
    runState: RunState,
    glyphs: Glyphs,
) {
    drawLine(EtalColors.Wood, Offset(box.left, box.top), Offset(box.left + box.width, box.top + box.height), box.width * DIAGONAL)
    val text = glyphs.clue(sum)
    val w = text.size.width.toFloat()
    val h = text.size.height.toFloat()
    val pos =
        if (horizontal) {
            Offset(box.left + box.width * CLUE_FAR - w / 2, box.top + box.height * CLUE_NEAR - h / 2)
        } else {
            Offset(box.left + box.width * CLUE_NEAR - w / 2, box.top + box.height * CLUE_FAR - h / 2)
        }
    val center = Offset(pos.x + w / 2, pos.y + h / 2)
    val bad = runState == RunState.DUPLICATE || runState == RunState.OVER || runState == RunState.WRONG
    if (bad) drawCircle(EtalColors.Danger, maxOf(w, h) * BADGE, center)
    drawText(text, color = EtalColors.Paper, topLeft = pos)
    val mark = box.width * MARK
    val corner =
        if (horizontal) {
            Offset(box.left + box.width - mark * 1.2f, box.top + mark * 1.2f)
        } else {
            Offset(
                box.left + mark * 1.2f,
                box.top + box.height - mark * 1.2f,
            )
        }
    when {
        runState == RunState.SOLD -> drawCheck(corner, mark, EtalColors.Gold)
        bad -> drawBang(corner, mark, EtalColors.Paper)
    }
}

private fun DrawScope.drawCheck(
    c: Offset,
    s: Float,
    color: Color,
) {
    val stroke = s * CHECK_STROKE
    drawLine(color, Offset(c.x - s * 0.6f, c.y), Offset(c.x - s * 0.15f, c.y + s * 0.45f), stroke)
    drawLine(color, Offset(c.x - s * 0.15f, c.y + s * 0.45f), Offset(c.x + s * 0.6f, c.y - s * 0.5f), stroke)
}

private fun DrawScope.drawBang(
    c: Offset,
    s: Float,
    color: Color,
) {
    drawLine(color, Offset(c.x, c.y - s * 0.6f), Offset(c.x, c.y + s * 0.15f), s * CHECK_STROKE)
    drawCircle(color, s * DOT, Offset(c.x, c.y + s * 0.55f))
}

@Suppress("LongParameterList")
private fun DrawScope.drawBasket(
    cell: Int,
    box: Box,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
    glyphs: Glyphs,
) {
    val game = state.game
    val inset = box.width * INSET
    val topLeft = Offset(box.left + inset, box.top + inset)
    val size = Size(box.width - 2 * inset, box.height - 2 * inset)
    val radius = CornerRadius(box.width * RADIUS)
    val given = game.isGiven(cell)
    drawRoundRect(if (given) EtalColors.Given else EtalColors.Basket, topLeft, size, radius)
    if (cell in marks.peers) drawRoundRect(EtalColors.Gold.copy(alpha = PEER_TINT), topLeft, size, radius)
    // Tressage de l'osier.
    for (k in 1..WEAVE) {
        val y = topLeft.y + size.height * k / (WEAVE + 1)
        drawLine(
            EtalColors.BasketDark.copy(alpha = WEAVE_ALPHA),
            Offset(topLeft.x + inset, y),
            Offset(topLeft.x + size.width - inset, y),
            box.width * VEIN,
        )
    }
    drawRoundRect(EtalColors.BasketDark, topLeft, size, radius, style = Stroke(box.width * RIM))
    if (cell in state.duplicates) {
        // Répétition : hachures et cadre rouges.
        clipRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height) {
            var x = -size.height
            while (x < size.width) {
                drawLine(
                    EtalColors.Danger.copy(alpha = HATCH_ALPHA),
                    Offset(topLeft.x + x, topLeft.y + size.height),
                    Offset(topLeft.x + x + size.height, topLeft.y),
                    box.width * VEIN * 2,
                )
                x += box.width * HATCH_STEP
            }
        }
        drawRoundRect(EtalColors.Danger, topLeft, size, radius, style = Stroke(box.width * FRAME))
    }
    if (given) drawCircle(EtalColors.WoodDark, box.width * SEAL, Offset(topLeft.x + box.width * SEAL * 2, topLeft.y + box.width * SEAL * 2))
    if (cell == marks.advised) {
        val glow = GLOW_MIN + (1f - GLOW_MIN) * marks.beat
        drawRoundRect(EtalColors.Gold.copy(alpha = glow), topLeft, size, radius, style = Stroke(box.width * FRAME * 1.4f))
    }
    if (cell == state.selected) drawRoundRect(EtalColors.Ink, topLeft, size, radius, style = Stroke(box.width * FRAME))
    drawContent(cell, box, state, scene, t, marks, glyphs)
}

@Suppress("LongParameterList")
private fun DrawScope.drawContent(
    cell: Int,
    box: Box,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: Marks,
    glyphs: Glyphs,
) {
    val c = box.center.let { Offset(it.x, it.y) }
    val value = state.game.values[cell]
    val lift = scene.wave(cell, t) * box.height * WAVE_LIFT
    when {
        value != 0 -> scale(scene.scale(cell, t), Offset(c.x, c.y - lift)) { drawDigit(value, Offset(c.x, c.y - lift), box, glyphs, 1f) }
        cell == state.selected && marks.preview != null -> drawDigit(marks.preview, c, box, glyphs, PREVIEW_ALPHA)
        state.game.notes[cell] != 0 -> drawNotes(state.game.notes[cell], box, glyphs)
    }
    scene.fading(cell, t)?.let { (digit, k) -> scale(k, c) { drawDigit(digit, c, box, glyphs, k) } }
}

/** Le chiffre au centre, ses fruits en couronne autour. */
private fun DrawScope.drawDigit(
    digit: Int,
    c: Offset,
    box: Box,
    glyphs: Glyphs,
    alpha: Float,
) {
    drawFruitRing(digit, c, box.width * RING, box.width * FRUIT, alpha)
    val text: TextLayoutResult = glyphs.digit(digit)
    drawText(
        text,
        color = EtalColors.Ink,
        topLeft = Offset(c.x - text.size.width / 2f, c.y - text.size.height / 2f),
        alpha = alpha,
    )
}

/** Le brouillon : les candidats notés, chacun à sa place sur une grille de 3 x 3. */
private fun DrawScope.drawNotes(
    mask: Int,
    box: Box,
    glyphs: Glyphs,
) {
    val step = box.width * NOTE_STEP
    for (d in 1..9) {
        if (mask and (1 shl d) == 0) continue
        val col = (d - 1) % 3
        val row = (d - 1) / 3
        val text = glyphs.note(d)
        val x = box.center.x + (col - 1) * step - text.size.width / 2f
        val y = box.center.y + (row - 1) * step - text.size.height / 2f
        drawText(text, color = EtalColors.InkSoft, topLeft = Offset(x, y))
    }
}

private const val VEIN = 0.025f
private const val DIAGONAL = 0.03f
private const val CLUE_NEAR = 0.3f
private const val CLUE_FAR = 0.7f
private const val BADGE = 0.62f
private const val MARK = 0.13f
private const val CHECK_STROKE = 0.35f
private const val DOT = 0.18f
private const val INSET = 0.05f
private const val RADIUS = 0.18f
private const val PEER_TINT = 0.28f
private const val WEAVE = 3
private const val WEAVE_ALPHA = 0.3f
private const val RIM = 0.04f
private const val HATCH_ALPHA = 0.45f
private const val HATCH_STEP = 0.2f
private const val FRAME = 0.07f
private const val SEAL = 0.06f
private const val GLOW_MIN = 0.35f
private const val WAVE_LIFT = 0.12f
private const val PREVIEW_ALPHA = 0.45f
private const val RING = 0.34f
private const val FRUIT = 0.11f
private const val NOTE_STEP = 0.27f

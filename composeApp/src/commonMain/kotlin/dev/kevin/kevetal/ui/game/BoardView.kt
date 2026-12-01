package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.game.Pointer
import dev.kevin.kevetal.scene.BoardGeometry
import dev.kevin.kevetal.scene.BoardScene
import dev.kevin.kevetal.scene.Box
import dev.kevin.kevetal.ui.components.LocalAnimated
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Le plateau : panneaux de bois et paniers d'osier, dessinés d'après la scène à l'instant présent.
 * Il ne redessine en continu que pendant qu'une animation court (ou qu'une cible pulse) ; au repos,
 * il ne coûte rien. Chaque panier est aussi une cible tactile et un élément lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    preview: Int?,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.game.level
    val animated = LocalAnimated.current
    val pointed = (state.pointAt as? Pointer.Cell)?.index
    val advised = pointed ?: state.hint.cell()
    var frame by remember { mutableLongStateOf(now()) }
    val pulsing = animated && advised != null
    LaunchedEffect(state.game, state.locked?.stamp, state.overlay, pulsing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.animating(frame) || pulsing)
    }
    val measurer = rememberTextMeasurer()
    val style = EtalTheme.type.number
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val glyphs = remember(g.cell, style, density) { Glyphs(measurer, style, g.cell, density) }
        val peers =
            state.selected?.let { cell -> level.runsOf(cell).flatMap { it.cells }.toSet() } ?: emptySet()
        Canvas(Modifier.fillMaxSize().testTag("plateau")) {
            // L'instant n'est lu qu'ici : une image d'animation redessine sans recomposer l'écran.
            val t = frame
            val beat = if (animated) (sin(t % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
            val marks = Marks(peers = peers, advised = advised, preview = preview, beat = beat)
            for (cell in 0 until level.size) drawCell(cell, g, state, scene, t, marks, glyphs)
            if (pointed != null) drawSpotlight(g, g.box(pointed))
            drawFlights(g, state, scene, t)
        }
        level.whites.forEach { cell -> CellTarget(cell, g, state, onTap) }
        if (pointed != null) {
            val c = g.box(pointed).center
            val hand = with(density) { Dimens.hand.toPx() }
            GhostHand(
                Modifier.offset { IntOffset((c.x - hand * HAND_TIP_X).roundToInt(), (c.y - hand * HAND_TIP_Y).roundToInt()) },
            )
        }
    }
}

/** Le panier que désigne l'indice, s'il en désigne un. */
private fun Hint?.cell(): Int? =
    when (this) {
        is Hint.Deduce -> cell
        is Hint.Draft -> cell
        is Hint.Wrong -> cell
        else -> null
    }

/** Cible tactile d'un panier : toute sa case. */
@Composable
private fun CellTarget(
    cell: Int,
    g: BoardGeometry,
    state: GameUiState,
    onTap: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val box = g.box(cell)
    val label = cellLabel(cell, state)
    val isSelected = cell == state.selected
    Box(
        Modifier
            .offset { IntOffset(box.left.roundToInt(), box.top.roundToInt()) }
            .size(with(density) { box.width.toDp() }, with(density) { box.height.toDp() })
            .testTag("case-$cell")
            .semantics {
                contentDescription = label
                selected = isSelected
            }.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
            ) { onTap(cell) },
    )
}

/** Tutoriel : tout s'assombrit autour du panier à toucher, qui reste en pleine lumière. */
private fun DrawScope.drawSpotlight(
    g: BoardGeometry,
    hole: Box,
) {
    val dim = EtalColors.Scrim.copy(alpha = SPOT_DIM)
    val right = hole.left + hole.width
    val bottom = hole.top + hole.height
    drawRect(dim, Offset(0f, 0f), Size(g.width, hole.top))
    drawRect(dim, Offset(0f, bottom), Size(g.width, g.height - bottom))
    drawRect(dim, Offset(0f, hole.top), Size(hole.left, hole.height))
    drawRect(dim, Offset(right, hole.top), Size(g.width - right, hole.height))
}

/** Les étals vendus s'envolent du panneau vers le compteur, sous forme de petites pièces d'or cochées. */
private fun DrawScope.drawFlights(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
) {
    val runs = state.game.level.runs
    scene.flights(t).forEach { flight ->
        val p = g.flight(runs[flight.run].clue, flight.progress)
        val r = g.cell * COIN * (1f - COIN_SHRINK * flight.progress)
        val c = Offset(p.x, p.y)
        drawCircle(EtalColors.GoldDeep, r * RIM_GROW, c)
        drawCircle(EtalColors.Gold, r, c)
        val s = r * TICK
        drawLine(EtalColors.Ink, Offset(c.x - s, c.y), Offset(c.x - s * TICK_MID, c.y + s * TICK_DROP), r * TICK_STROKE)
        drawLine(EtalColors.Ink, Offset(c.x - s * TICK_MID, c.y + s * TICK_DROP), Offset(c.x + s, c.y - s * TICK_DROP), r * TICK_STROKE)
    }
}

private const val GLOW_MS = 1100L
private const val SPOT_DIM = 0.42f
private const val COIN = 0.3f
private const val COIN_SHRINK = 0.35f
private const val RIM_GROW = 1.15f
private const val TICK = 0.5f
private const val TICK_MID = 0.25f
private const val TICK_DROP = 0.6f
private const val TICK_STROKE = 0.22f

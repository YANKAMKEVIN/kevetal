package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.game.GameEvent
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.game.Overlay
import dev.kevin.kevetal.game.Pointer
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.key_digit
import dev.kevin.kevetal.resources.tool_erase
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.text.fruitName
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Le pavé de saisie, sous le pouce : 1 à 5 puis 6 à 9 et Effacer. Chaque touche est une étiquette de
 * prix percée en haut, qui montre son chiffre peint et son fruit ; en brouillon, l'étiquette est
 * piquée d'un point de couture bleu. Tant qu'une touche est enfoncée, le chiffre apparaît en transparence dans le panier
 * choisi ([onPreview]) : on voit le résultat avant de lâcher.
 */
@Composable
fun Keypad(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    onPreview: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    val pointed = (state.pointAt as? Pointer.Key)?.digit
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Dimens.keyGap),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.keyGap)) {
            for (d in 1..ROW) DigitKey(d, state.draft, enabled, d == pointed, onEvent, onPreview)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.keyGap)) {
            for (d in ROW + 1..9) DigitKey(d, state.draft, enabled, d == pointed, onEvent, onPreview)
            EraseKey(enabled) { onEvent(GameEvent.EraseClicked) }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun RowScope.DigitKey(
    digit: Int,
    draft: Boolean,
    enabled: Boolean,
    pointed: Boolean,
    onEvent: (GameEvent) -> Unit,
    onPreview: (Int?) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) { if (!draft) onPreview(if (pressed) digit else null) }
    val label = stringResource(Res.string.key_digit, digit, stringResource(fruitName(digit)))
    Box(Modifier.weight(1f).height(Dimens.keyHeight)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (pressed) PRESSED else 1f
                    scaleX = s
                    scaleY = s
                }.alpha(if (enabled) 1f else DISABLED)
                .etiquette(
                    Oeillet.HAUT,
                    papier = if (pointed) EtalColors.Gold else EtalColors.Paper,
                    couture = if (draft) EtalColors.Action else null,
                ).testTag("touche-$digit")
                .semantics { contentDescription = label }
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    onEvent(GameEvent.DigitTapped(digit))
                },
            contentAlignment = Alignment.Center,
        ) {
            if (draft) {
                // Brouillon : le chiffre se fait petit, rangé à sa place de note, comme dans le panier.
                val col = (digit - 1) % 3 - 1
                val row = (digit - 1) / 3 - 1
                Text(
                    "$digit",
                    style = EtalTheme.type.bodyStrong.copy(color = EtalColors.Action),
                    modifier = Modifier.offset(x = NOTE_STEP.dp * col, y = NOTE_STEP_Y.dp * row + NOTE_DROP.dp),
                )
            } else {
                Text("$digit", style = EtalTheme.type.number, modifier = Modifier.offset(y = KEY_DROP.dp))
                Canvas(Modifier.align(Alignment.BottomEnd).padding(Spacing.xs).size(Dimens.fruitBadge)) {
                    drawFruit(Fruit.of(digit), Offset(size.width / 2, size.height / 2), size.minDimension)
                }
            }
        }
        if (pointed) GhostHand(Modifier.align(Alignment.Center).offset(y = Dimens.keyHeight / 3))
    }
}

@Composable
private fun RowScope.EraseKey(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(Res.string.tool_erase)
    Box(
        Modifier
            .weight(1f)
            .height(Dimens.keyHeight)
            .alpha(if (enabled) 1f else DISABLED)
            .etiquette(Oeillet.HAUT, papier = EtalColors.CreamDeep)
            .testTag("touche-effacer")
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label) {
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            EtalIcons.Erase,
            contentDescription = label,
            tint = EtalColors.Ink,
            modifier = Modifier.offset(y = KEY_DROP.dp).size(Dimens.icon),
        )
    }
}

private const val ROW = 5
private const val PRESSED = 0.92f
private const val DISABLED = 0.4f
private const val NOTE_STEP = 14
private const val NOTE_STEP_Y = 11

/** Le chiffre descend un peu sous l'œillet de l'étiquette. */
private const val KEY_DROP = 4
private const val NOTE_DROP = 6

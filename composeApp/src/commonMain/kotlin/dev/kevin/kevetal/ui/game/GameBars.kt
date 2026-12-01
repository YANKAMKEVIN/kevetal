package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.game.GameEvent
import dev.kevin.kevetal.game.GameMode
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.game.Overlay
import dev.kevin.kevetal.game.Pointer
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.game_beyond
import dev.kevin.kevetal.resources.game_daily
import dev.kevin.kevetal.resources.game_hard
import dev.kevin.kevetal.resources.game_level
import dev.kevin.kevetal.resources.game_pause
import dev.kevin.kevetal.resources.game_seed
import dev.kevin.kevetal.resources.game_sold
import dev.kevin.kevetal.resources.game_sold_short
import dev.kevin.kevetal.resources.tool_draft
import dev.kevin.kevetal.resources.tool_hint
import dev.kevin.kevetal.resources.tool_undo
import dev.kevin.kevetal.scene.BoardScene
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.components.RoundIconButton
import dev.kevin.kevetal.ui.text.stageName
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

/** Barre du haut : pause à gauche, niveau au centre, étals vendus à droite (le compteur défile). */
@Composable
fun GameTopBar(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        RoundIconButton(
            EtalIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (val mode = state.mode) {
                    is GameMode.Route -> stringResource(Res.string.game_level, mode.number)
                    is GameMode.Daily -> stringResource(Res.string.game_daily)
                },
                style = EtalTheme.type.heading,
                modifier = Modifier.semantics { heading() },
            )
            Text(subtitle(state), style = EtalTheme.type.label, modifier = Modifier.testTag("sous-titre"))
        }
        SoldCounter(state, scene, now, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun subtitle(state: GameUiState): String {
    val seed = state.seed
    val mode = state.mode
    return when {
        seed != null -> stringResource(Res.string.game_seed, seed)
        mode is GameMode.Route && Campaign.isHard(mode.number) -> stringResource(Res.string.game_hard)
        mode is GameMode.Route && mode.number > Campaign.LEVELS -> stringResource(Res.string.game_beyond)
        mode is GameMode.Route -> stringResource(stageName(Campaign.stage(mode.number)))
        else -> ""
    }
}

/** Le compteur des étals vendus : il avance quand un panier vendu l'atteint, le chiffre défile. */
@Composable
private fun SoldCounter(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    modifier: Modifier = Modifier,
) {
    val total = state.game.level.runs.size
    var shown by remember { mutableFloatStateOf(scene.counter(now())) }
    LaunchedEffect(state.game) {
        do {
            withFrameNanos { }
            val t = now()
            shown = scene.counter(t)
        } while (scene.animating(t))
    }
    val label = pluralStringResource(Res.plurals.game_sold, state.sold, state.sold, total)
    Column(
        modifier
            .widthIn(min = Dimens.chip * 2)
            .background(EtalColors.Paper, CircleShape)
            .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
            .testTag("compteur")
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = "${state.sold}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val whole = floor(shown).toInt()
        val roll = shown - whole
        Box(Modifier.clipToBounds()) {
            Text("$whole/$total", style = EtalTheme.type.number, modifier = Modifier.graphicsLayer { translationY = -roll * size.height })
            if (roll > 0f) {
                Text(
                    "${whole + 1}/$total",
                    style = EtalTheme.type.number,
                    modifier = Modifier.graphicsLayer { translationY = (1f - roll) * size.height },
                )
            }
        }
        Text(stringResource(Res.string.game_sold_short), style = EtalTheme.type.caption)
    }
}

/** Les trois outils, gratuits et sans limite : annuler, brouillon, indice. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(EtalIcons.Undo, stringResource(Res.string.tool_undo), "annuler", enabled = state.canUndo) { onEvent(GameEvent.UndoClicked) }
        Tool(
            EtalIcons.Draft,
            stringResource(Res.string.tool_draft),
            "brouillon",
            enabled = playing,
            on = state.draft,
            pointed = state.pointAt == Pointer.Draft,
        ) { onEvent(GameEvent.DraftToggled) }
        Tool(EtalIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
    }
}

/**
 * Un outil : bouton rond et son nom dessous. [on] le montre enclenché (fond d'action, et l'état est
 * dit au lecteur d'écran) ; [pointed] y pose la main du tutoriel.
 */
@Suppress("LongParameterList")
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    on: Boolean = false,
    pointed: Boolean = false,
    onClick: () -> Unit,
) {
    Box {
        Column(
            Modifier.widthIn(min = Dimens.toolWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            RoundIconButton(
                icon = icon,
                contentDescription = label,
                onClick = onClick,
                enabled = enabled,
                size = Dimens.toolButton,
                background =
                    when {
                        on -> EtalColors.Action
                        pointed -> EtalColors.Gold
                        else -> EtalColors.Paper
                    },
                tint = if (on) EtalColors.White else EtalColors.Ink,
                modifier = Modifier.testTag(tag).semantics { selected = on },
            )
            Text(
                label,
                style = EtalTheme.type.label.copy(color = if (enabled) EtalColors.Ink else EtalColors.InkSoft),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        if (pointed) GhostHand(Modifier.align(Alignment.Center))
    }
}

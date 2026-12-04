package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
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
import dev.kevin.kevetal.ui.components.LocalUiFeedback
import dev.kevin.kevetal.ui.components.TagIconButton
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.Tressage
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.osier.eyeletDrop
import dev.kevin.kevetal.ui.osier.ficelleTendue
import dev.kevin.kevetal.ui.osier.panier
import dev.kevin.kevetal.ui.osier.rememberOsier
import dev.kevin.kevetal.ui.text.stageName
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

/**
 * Barre du haut, une corde tendue : l'étiquette « pause » pend à gauche, l'étiquette de prix des étals
 * vendus à droite (le compteur défile), le niveau est peint au milieu.
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
) {
    val attache = Dimens.hangFrom + eyeletDrop - Dimens.lineAt
    Box(
        Modifier
            .fillMaxWidth()
            .height(Dimens.topBar + Spacing.m)
            .ficelleTendue(Dimens.lineAt)
            .padding(horizontal = Spacing.m),
    ) {
        TagIconButton(
            EtalIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.TopStart).padding(top = Dimens.hangFrom).testTag("pause"),
            attache = attache,
        )
        Column(Modifier.align(Alignment.Center).padding(top = Spacing.s), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (val mode = state.mode) {
                    is GameMode.Route -> stringResource(Res.string.game_level, mode.number)
                    is GameMode.Daily -> stringResource(Res.string.game_daily)
                },
                style = EtalTheme.type.title.copy(color = EtalColors.Ink, fontSize = EtalTheme.type.heading.fontSize * TITLE_SCALE),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                subtitle(state),
                style = EtalTheme.type.label.copy(color = EtalColors.Ink),
                modifier = Modifier.testTag("sous-titre"),
            )
        }
        SoldCounter(
            state,
            scene,
            now,
            Spacing.s + eyeletDrop - Dimens.lineAt,
            Modifier.align(Alignment.TopEnd).padding(top = Spacing.s),
        )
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

/**
 * Le compteur des étals vendus, écrit au feutre rouge sur une étiquette de prix pendue à la corde : il
 * avance quand un panier vendu l'atteint, le chiffre défile.
 */
@Composable
private fun SoldCounter(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    attache: Dp,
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
            .etiquette(Oeillet.HAUT, attache = attache)
            .padding(start = Spacing.m, end = Spacing.m, top = eyeletDrop * 2, bottom = Spacing.xs)
            .testTag("compteur")
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = "${state.sold}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val counter = EtalTheme.type.number.copy(color = EtalColors.Danger)
        val whole = floor(shown).toInt()
        val roll = shown - whole
        Box(Modifier.clipToBounds()) {
            Text("$whole/$total", style = counter, modifier = Modifier.graphicsLayer { translationY = -roll * size.height })
            if (roll > 0f) {
                Text(
                    "${whole + 1}/$total",
                    style = counter,
                    modifier = Modifier.graphicsLayer { translationY = (1f - roll) * size.height },
                )
            }
        }
        Text(stringResource(Res.string.game_sold_short), style = EtalTheme.type.caption.copy(color = EtalColors.Ink))
    }
}

/** Les trois outils, gratuits et sans limite, rangés dans trois petits paniers : annuler, brouillon, indice. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.m),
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
 * Un outil : un petit panier où pend l'étiquette de son icône, et son nom peint dessous ; tout se
 * touche. [on] le montre enclenché (étiquette bleue, et l'état est dit au lecteur d'écran) ;
 * [pointed] dore l'étiquette et y pose la main du tutoriel.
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
    val feedback = LocalUiFeedback.current
    val osier = rememberOsier(Tressage.PANIER)
    Box {
        Column(
            Modifier
                .widthIn(min = Dimens.toolWidth)
                .alpha(if (enabled) 1f else DISABLED)
                .clickable(enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.testTag(tag)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    selected = on
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(Dimens.toolWidth - Spacing.l, Dimens.toolHeight - Spacing.l)
                    .panier(osier, rim = Dimens.basketRimSmall, taper = Dimens.basketTaper / 2)
                    .padding(top = Dimens.basketRimSmall),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .etiquette(
                            Oeillet.DEBUT,
                            papier =
                                when {
                                    on -> EtalColors.Action
                                    pointed -> EtalColors.Gold
                                    else -> EtalColors.Paper
                                },
                            cut = Dimens.tagCut * TOOL_CUT,
                        ).padding(start = Spacing.l, end = Spacing.s, top = Spacing.xxs, bottom = Spacing.xxs),
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (on) EtalColors.Paper else EtalColors.Ink,
                        modifier = Modifier.size(Dimens.toolIcon),
                    )
                }
            }
            Text(
                label,
                style = EtalTheme.type.label.copy(color = EtalColors.Ink),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        if (pointed) GhostHand(Modifier.align(Alignment.Center))
    }
}

private const val TITLE_SCALE = 1.1f
private const val DISABLED = 0.45f
private const val TOOL_CUT = 0.7f

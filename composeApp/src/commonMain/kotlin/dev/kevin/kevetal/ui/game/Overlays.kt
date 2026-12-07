package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevetal.domain.model.GameState
import dev.kevin.kevetal.domain.model.MistakeKind
import dev.kevin.kevetal.game.GameEvent
import dev.kevin.kevetal.game.Overlay
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.lost_repeat_text
import dev.kevin.kevetal.resources.lost_repeat_title
import dev.kevin.kevetal.resources.lost_restart
import dev.kevin.kevetal.resources.lost_sum_text
import dev.kevin.kevetal.resources.lost_sum_title
import dev.kevin.kevetal.resources.lost_undo
import dev.kevin.kevetal.resources.pause_home
import dev.kevin.kevetal.resources.pause_restart
import dev.kevin.kevetal.resources.pause_resume
import dev.kevin.kevetal.resources.pause_saved
import dev.kevin.kevetal.resources.pause_title
import dev.kevin.kevetal.ui.components.AppButton
import dev.kevin.kevetal.ui.components.ButtonStyle
import dev.kevin.kevetal.ui.components.Mascot
import dev.kevin.kevetal.ui.components.Mood
import dev.kevin.kevetal.ui.components.Panel
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : le plateau reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(EtalColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/**
 * Pause : une grande étiquette descend au bout de sa ficelle. Reprendre (le panier) est le geste
 * évident ; toucher à côté reprend aussi. Recommencer vide la grille.
 */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Scrim(Modifier.testTag("pause-fenetre"), onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
            oeillet = Oeillet.HAUT,
            couture = null,
            attache = Dimens.hangingString,
        ) {
            Text(
                stringResource(Res.string.pause_title),
                style = EtalTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Text(
                stringResource(Res.string.pause_saved),
                style = EtalTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
            )
            AppButton(
                stringResource(Res.string.pause_resume),
                { onEvent(GameEvent.ResumeClicked) },
                Modifier.fillMaxWidth().testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
            AppButton(
                stringResource(Res.string.pause_restart),
                { onEvent(GameEvent.RestartClicked) },
                Modifier.fillMaxWidth().testTag("recommencer"),
                small = true,
            )
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.fillMaxWidth().testTag("accueil"),
                small = true,
            )
        }
    }
}

/**
 * Échec : court, il nomme la règle enfreinte (fruit en double, ou compte qui n'y est pas), sans punition.
 * Un toucher retire le dernier chiffre et remet en jeu ; il n'y a ni vies ni attente.
 */
@Composable
fun LostOverlay(
    overlay: Overlay.Lost,
    game: GameState,
    canUndo: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    val repeat = overlay.mistake.kind == MistakeKind.DUPLICATE
    val run = game.level.runs[overlay.mistake.run]
    val total = run.cells.sumOf { game.values[it] }
    Scrim(Modifier.testTag("echec")) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(Spacing.l)
                .padding(bottom = Spacing.xxl)
                .widthIn(max = Dimens.contentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(Mood.SAD, Modifier.size(Dimens.mascotSmall))
            Panel(Modifier.fillMaxWidth(), oeillet = Oeillet.HAUT, couture = null) {
                Text(
                    stringResource(if (repeat) Res.string.lost_repeat_title else Res.string.lost_sum_title),
                    style = EtalTheme.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                Text(
                    if (repeat) stringResource(Res.string.lost_repeat_text) else stringResource(Res.string.lost_sum_text, run.sum, total),
                    style = EtalTheme.type.body,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    if (canUndo) {
                        AppButton(
                            stringResource(Res.string.lost_undo),
                            { onEvent(GameEvent.UndoClicked) },
                            Modifier.fillMaxWidth().testTag("annuler-dernier"),
                            ButtonStyle.PRIMARY,
                        )
                    }
                    AppButton(
                        stringResource(Res.string.lost_restart),
                        { onEvent(GameEvent.RestartClicked) },
                        Modifier.fillMaxWidth().testTag("rejouer"),
                        if (canUndo) ButtonStyle.SECONDARY else ButtonStyle.PRIMARY,
                    )
                }
            }
        }
    }
}

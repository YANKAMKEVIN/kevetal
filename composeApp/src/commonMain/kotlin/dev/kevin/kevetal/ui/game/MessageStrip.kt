package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.model.Status
import dev.kevin.kevetal.domain.session.Hint
import dev.kevin.kevetal.domain.session.HintReason
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.hint_crossing
import dev.kevin.kevetal.resources.hint_draft
import dev.kevin.kevetal.resources.hint_last_one
import dev.kevin.kevetal.resources.hint_none
import dev.kevin.kevetal.resources.hint_recipe
import dev.kevin.kevetal.resources.hint_repeat
import dev.kevin.kevetal.resources.hint_run_forced
import dev.kevin.kevetal.resources.hint_wrong
import dev.kevin.kevetal.resources.lesson_cross
import dev.kevin.kevetal.resources.lesson_draft
import dev.kevin.kevetal.resources.lesson_no_repeat
import dev.kevin.kevetal.resources.lesson_sum
import dev.kevin.kevetal.resources.locked
import dev.kevin.kevetal.resources.pick_cell
import dev.kevin.kevetal.resources.upcoming
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.text.digitList
import dev.kevin.kevetal.ui.text.label
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * La toile de l'étiquette cousue et son fil : papier pour l'information, toile bleue des teinturières
 * pour le conseil (indice, leçon), toile rouge pour l'avertissement.
 */
private enum class Tone(
    val cloth: Color,
    val thread: Color,
    val ink: Color,
) {
    INFO(EtalColors.Paper, EtalColors.Line, EtalColors.Ink),
    ADVICE(EtalColors.Action, EtalColors.ActionLight, EtalColors.Paper),
    WARNING(EtalColors.Danger, EtalColors.Paper, EtalColors.Paper),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * L'étiquette de conseil, de hauteur fixe, cousue en travers de l'étal sous la corde : une seule
 * phrase à la fois, la plus utile sur le moment (le panier offert qu'on ne touche pas, l'indice
 * demandé, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .etiquette(Oeillet.DEBUT, papier = message.tone.cloth, couture = message.tone.thread)
                    .padding(start = Spacing.xl, end = Spacing.m, top = Spacing.xxs, bottom = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = message.tone.ink, modifier = Modifier.size(Dimens.star))
                }
                Text(
                    message.text,
                    style = EtalTheme.type.bodyStrong.copy(color = message.tone.ink),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    val playing = state.game.status == Status.PLAYING
    return when {
        state.locked != null -> Message(stringResource(Res.string.locked), Tone.WARNING, EtalIcons.Lock)
        hint is Hint.Repeat || hint is Hint.Wrong -> Message(hintText(hint, state), Tone.WARNING, EtalIcons.Hint)
        hint != null -> Message(hintText(hint, state), Tone.ADVICE, EtalIcons.Hint)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        playing && state.selected == null -> Message(stringResource(Res.string.pick_cell), Tone.INFO, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, EtalIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi, jamais quoi poser : c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    hint: Hint,
    state: GameUiState,
): String {
    val runs = state.game.level.runs
    return when (hint) {
        is Hint.Deduce ->
            when (hint.reason) {
                HintReason.LAST_ONE -> stringResource(Res.string.hint_last_one, runs[hint.run].sum)
                HintReason.RUN_FORCED -> stringResource(Res.string.hint_run_forced, runs[hint.run].sum)
                HintReason.CROSSING -> stringResource(Res.string.hint_crossing, digitList(hint.across), digitList(hint.down))
            }
        is Hint.Recipe -> stringResource(Res.string.hint_recipe, runs[hint.run].sum, digitList(hint.digits, all = true))
        is Hint.Draft -> stringResource(Res.string.hint_draft, digitList(hint.digits))
        is Hint.Repeat -> stringResource(Res.string.hint_repeat, hint.digit)
        is Hint.Wrong -> stringResource(Res.string.hint_wrong)
        Hint.None -> stringResource(Res.string.hint_none)
    }
}

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.SUM -> Res.string.lesson_sum
            Lesson.NO_REPEAT -> Res.string.lesson_no_repeat
            Lesson.CROSS -> Res.string.lesson_cross
            Lesson.DRAFT -> Res.string.lesson_draft
        }

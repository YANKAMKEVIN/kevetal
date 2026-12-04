package dev.kevin.kevetal.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.presentation.home.HomeEvent
import dev.kevin.kevetal.presentation.home.HomeUiState
import dev.kevin.kevetal.presentation.home.HomeViewModel
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.album_title
import dev.kevin.kevetal.resources.app_title
import dev.kevin.kevetal.resources.chest_in
import dev.kevin.kevetal.resources.game_beyond
import dev.kevin.kevetal.resources.game_daily
import dev.kevin.kevetal.resources.game_level
import dev.kevin.kevetal.resources.home_daily_done
import dev.kevin.kevetal.resources.home_daily_locked
import dev.kevin.kevetal.resources.home_daily_pitch
import dev.kevin.kevetal.resources.home_resume
import dev.kevin.kevetal.resources.play_verb
import dev.kevin.kevetal.resources.settings_title
import dev.kevin.kevetal.resources.stars
import dev.kevin.kevetal.resources.streak
import dev.kevin.kevetal.ui.components.AppButton
import dev.kevin.kevetal.ui.components.ButtonStyle
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.components.Mascot
import dev.kevin.kevetal.ui.components.Mood
import dev.kevin.kevetal.ui.components.Panel
import dev.kevin.kevetal.ui.components.ScreenBackground
import dev.kevin.kevetal.ui.components.TagIconButton
import dev.kevin.kevetal.ui.components.pulse
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.Perles
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.osier.eyeletDrop
import dev.kevin.kevetal.ui.osier.ficelleTendue
import dev.kevin.kevetal.ui.text.stageName
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, un coin d'étal : la corde tendue en haut (étoiles, carnet, réglages y pendent), le nom du
 * jeu sur sa grande étiquette qui se balance, Tantie Afi, le marché en cours cousu sur une étiquette
 * avec ses perles jusqu'au coffre, et sous le pouce le panier qui lance le prochain niveau.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(Modifier.fillMaxWidth().height(buttonTop)) {
                TopRow(state, onEvent)
                Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l)) {
                    TitleTag(
                        stringResource(Res.string.app_title),
                        up = Dimens.topBar + Spacing.s + TITLE_GAP - Dimens.lineAt,
                        modifier = Modifier.padding(top = TITLE_GAP, start = Spacing.xs),
                    )
                    Spacer(Modifier.weight(1f))
                    Mascot(Mood.HAPPY, Modifier.align(Alignment.End).size(min(Dimens.mascotBig, screen * MASCOT_SHARE)))
                    Journey(state)
                    Spacer(Modifier.height(Spacing.m))
                }
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                val beat by pulse(active = state.level == 1 && !state.inProgress)
                AppButton(
                    stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_level, state.level),
                    { onEvent(HomeEvent.PlayClicked) },
                    Modifier
                        .widthIn(min = Dimens.buttonMinWidth)
                        .testTag("jouer")
                        .graphicsLayer {
                            scaleX = 1f + beat * PLAY_GROW
                            scaleY = 1f + beat * PLAY_GROW
                        },
                    ButtonStyle.PRIMARY,
                    verb = if (state.inProgress) null else stringResource(Res.string.play_verb),
                )
                Daily(state, onEvent)
            }
        }
    }
}

/** La corde du haut : l'étiquette des étoiles à gauche ; carnet de route et réglages à droite. */
@Composable
private fun TopRow(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val starsLabel = pluralStringResource(Res.plurals.stars, state.stars, state.stars)
    val attache = Dimens.hangFrom + eyeletDrop - Dimens.lineAt
    Row(
        Modifier
            .fillMaxWidth()
            .height(Dimens.topBar + Spacing.s)
            .ficelleTendue(Dimens.lineAt)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            Modifier
                .padding(top = Dimens.hangFrom)
                .height(Dimens.tagButtonHeight)
                .etiquette(Oeillet.HAUT, attache = attache)
                .padding(start = Spacing.m, end = Spacing.m, top = eyeletDrop)
                .clearAndSetSemantics { contentDescription = starsLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(EtalIcons.Star, contentDescription = null, tint = EtalColors.GoldDeep, modifier = Modifier.size(Dimens.star))
            Text("${state.stars}", style = EtalTheme.type.number.copy(color = EtalColors.Danger))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.End)) {
            TagIconButton(
                EtalIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.padding(top = Dimens.hangFrom).testTag("carnet"),
                attache = attache,
            )
            TagIconButton(
                EtalIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.padding(top = Dimens.hangFrom).testTag("reglages"),
                attache = attache,
            )
        }
    }
}

/** Où en est la route, cousu sur une étiquette : le marché en cours et les perles jusqu'au prochain coffre. */
@Composable
private fun Journey(state: HomeUiState) {
    Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) {
        val beyond = state.level > Campaign.LEVELS
        Text(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            style = EtalTheme.type.heading,
        )
        if (!beyond) {
            Perles(Campaign.STAGE - state.toChest, Campaign.STAGE, Modifier.fillMaxWidth())
            Text(
                pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest),
                style = EtalTheme.type.label.copy(color = EtalColors.Ink),
            )
        }
    }
}

/** Le départ du jour : un casse-tête par jour, qui fait grandir une série. Fermé tant que les règles s'apprennent. */
@Composable
private fun Daily(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val onMat = EtalTheme.type.label.copy(color = EtalColors.Ink)
    if (!state.dailyOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(EtalIcons.Lock, contentDescription = null, tint = EtalColors.Ink, modifier = Modifier.size(Dimens.star))
            Text(stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM + 1), style = onMat)
        }
        return
    }
    AppButton(
        stringResource(if (state.dailyDone) Res.string.home_daily_done else Res.string.game_daily),
        { onEvent(HomeEvent.DailyClicked) },
        Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("jour"),
        enabled = !state.dailyDone,
        small = true,
    )
    if (state.streak > 0) {
        Text(pluralStringResource(Res.plurals.streak, state.streak, state.streak), style = onMat)
    } else {
        Text(stringResource(Res.string.home_daily_pitch), style = onMat)
    }
}

private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.2f
private const val PLAY_GROW = 0.05f
private val TITLE_GAP = 8.dp

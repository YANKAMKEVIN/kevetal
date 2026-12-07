package dev.kevin.kevetal.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.presentation.album.AlbumUiState
import dev.kevin.kevetal.presentation.album.AlbumViewModel
import dev.kevin.kevetal.presentation.album.StageCard
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.album_best_streak
import dev.kevin.kevetal.resources.album_beyond
import dev.kevin.kevetal.resources.album_locked
import dev.kevin.kevetal.resources.album_progress
import dev.kevin.kevetal.resources.album_stamp_done
import dev.kevin.kevetal.resources.album_stamp_todo
import dev.kevin.kevetal.resources.album_title
import dev.kevin.kevetal.resources.back
import dev.kevin.kevetal.resources.stars
import dev.kevin.kevetal.ui.components.EtalIcons
import dev.kevin.kevetal.ui.components.MenuScaffold
import dev.kevin.kevetal.ui.game.Fruit
import dev.kevin.kevetal.ui.game.drawFruit
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.Perles
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.text.stageName
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet du marché : une page par marché, tamponnée quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = EtalTheme.type.bodyStrong,
                modifier = Modifier.etiquette().padding(horizontal = Spacing.m, vertical = Spacing.xs),
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(
                    pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond),
                    style = EtalTheme.type.body,
                    modifier = Modifier.etiquette().padding(horizontal = Spacing.m, vertical = Spacing.xs),
                )
            }
        }
    }
}

/** Un marché : une étiquette de prix couchée, piquée de bleu si c'est le marché en cours. */
@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    Row(
        Modifier
            .fillMaxWidth()
            .etiquette(
                Oeillet.DEBUT,
                papier = if (reached) EtalColors.Paper else EtalColors.CreamDeep,
                couture = if (card.current) EtalColors.Action else null,
            ).padding(start = Spacing.xl, end = Spacing.m, top = Spacing.m, bottom = Spacing.m)
            .testTag("marche-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = EtalTheme.type.heading)
            if (reached) {
                Perles(card.won, Campaign.STAGE, Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = EtalTheme.type.label.copy(color = EtalColors.Ink),
                )
            } else {
                Text(
                    stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1),
                    style = EtalTheme.type.label.copy(color = EtalColors.Ink),
                )
            }
        }
    }
}

/** Le tampon du marché, à son fruit : à l'encre de sa couleur une fois gagné, cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val fruit = STAMP_FRUITS[card.index % STAMP_FRUITS.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(fruit.dark, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(fruit.dark, r * INNER, c, style = Stroke(r * THIN))
                drawFruit(fruit, c, r * FRUIT)
            }
        } else {
            Icon(EtalIcons.Lock, contentDescription = null, tint = EtalColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** Le fruit qui signe chaque marché de la route. */
private val STAMP_FRUITS = listOf(Fruit.MANGUE, Fruit.PIMENT, Fruit.BANANE, Fruit.SAFOU, Fruit.GOYAVE, Fruit.AVOCAT)

private const val STAMP_TILT = -12f
private const val FRUIT = 0.8f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f

package dev.kevin.kevetal.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.Tressage
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.osier.eyeletDrop
import dev.kevin.kevetal.ui.osier.ficelleTendue
import dev.kevin.kevetal.ui.osier.rememberOsier
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing

/**
 * Fond de tous les écrans : une natte d'osier pâle, tressée, qui s'assombrit un peu vers le bas
 * (le carreau de tressage est dessiné une fois puis répété). Le contenu reste dans la zone sûre.
 */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val natte = rememberOsier(Tressage.NATTE)
    Box(
        modifier
            .fillMaxSize()
            .background(natte)
            .background(Brush.verticalGradient(listOf(Color.Transparent, EtalColors.OsierGap.copy(alpha = FLOOR_SHADE))))
            .safeDrawingPadding(),
        content = content,
    )
}

/**
 * Le support des textes hors du plateau : une étiquette de papier. Sans œillet, c'est une étiquette
 * cousue (point de couture [couture]) ; avec [Oeillet.HAUT], elle pend au bout d'une ficelle de
 * longueur [attache].
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    oeillet: Oeillet = Oeillet.AUCUN,
    couture: Color? = EtalColors.Line,
    attache: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hung = oeillet == Oeillet.HAUT
    Column(
        modifier
            .etiquette(oeillet, couture = couture, cut = if (hung) Dimens.tagCutBig else Dimens.tagCut, attache = attache)
            .padding(horizontal = Spacing.l + Spacing.xs, vertical = Spacing.l)
            .padding(top = if (hung) Spacing.l else 0.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/**
 * Écran secondaire (réglages, carnet) : l'étiquette « retour » pend à la ficelle tendue en haut, le
 * titre est peint sur une étiquette couchée ; le contenu est centré, de largeur bornée.
 */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Row(
                Modifier.fillMaxWidth().height(Dimens.topBar + Spacing.s).ficelleTendue(Dimens.lineAt),
                verticalAlignment = Alignment.Top,
            ) {
                TagIconButton(
                    EtalIcons.Back,
                    backLabel,
                    onBack,
                    Modifier.padding(top = Dimens.hangFrom).testTag("retour"),
                    attache = Dimens.hangFrom + eyeletDrop - Dimens.lineAt,
                )
                Text(
                    title,
                    style = EtalTheme.type.title,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .padding(start = Spacing.m, top = Dimens.hangFrom)
                            .etiquette(Oeillet.DEBUT)
                            .padding(start = Spacing.xl, end = Spacing.l, top = Spacing.xxs, bottom = Spacing.xxs)
                            .semantics { heading() },
                )
            }
            Column(
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                EtalIcons.Star,
                contentDescription = null,
                tint = if (i < count) EtalColors.Gold else EtalColors.InkFaint,
                modifier = Modifier.size(size),
            )
        }
    }
}

const val MAX_STARS = 3
private const val FLOOR_SHADE = 0.22f

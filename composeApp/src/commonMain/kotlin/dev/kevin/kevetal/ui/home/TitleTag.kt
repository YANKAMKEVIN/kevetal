package dev.kevin.kevetal.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.balance
import dev.kevin.kevetal.ui.osier.drawFicelle
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.osier.eyeletDrop
import dev.kevin.kevetal.ui.osier.ficellePath
import dev.kevin.kevetal.ui.osier.rememberBalancement
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing

/**
 * Le nom du jeu, peint en Londrina Solid sur une grande étiquette de prix : la première ligne en bleu
 * des teinturières, la suite en rouge. L'étiquette pend à la corde du haut par une ficelle longue de
 * [up] (du haut de l'étiquette à la corde) et se balance doucement autour de son œillet : c'est le
 * mouvement du jeu au repos. Le nom du jeu reste en lettres latines dans toutes les langues.
 */
@Composable
fun TitleTag(
    title: String,
    up: Dp,
    modifier: Modifier = Modifier,
) {
    val sway = rememberBalancement()
    val lines = title.split('\n')
    Box(
        modifier.drawBehind {
            val x = size.width / 2
            drawFicelle(ficellePath(Offset(x, -up.toPx()), Offset(x, eyeletDrop.toPx())), Dimens.twine.toPx())
        },
    ) {
        Column(
            Modifier
                .balance(sway, rest = REST)
                .etiquette(Oeillet.HAUT, cut = Dimens.tagCutBig)
                .drawBehind {
                    // La ligne prédécoupée sous l'œillet, comme sur les étiquettes de prix.
                    val y = eyeletDrop.toPx() * 2 + Spacing.xs.toPx()
                    val dash = Spacing.xs.toPx()
                    drawLine(
                        EtalColors.LabelEdge,
                        Offset(Dimens.tagCutBig.toPx() / 2, y),
                        Offset(size.width - Dimens.tagCutBig.toPx() / 2, y),
                        1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                    )
                }.padding(start = Spacing.xl, end = Spacing.xl, top = eyeletDrop * 2 + Spacing.m, bottom = Spacing.l)
                .semantics(mergeDescendants = true) { heading() },
        ) {
            Text(lines.first(), style = EtalTheme.type.logo, maxLines = 1)
            if (lines.size > 1) {
                Text(lines.drop(1).joinToString(" "), style = EtalTheme.type.logoSmall, maxLines = 1)
            }
        }
    }
}

private const val REST = -2.5f

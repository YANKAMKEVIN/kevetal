package dev.kevin.kevetal.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevetal.domain.campaign.Feature
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.digits_and
import dev.kevin.kevetal.resources.digits_or
import dev.kevin.kevetal.resources.feature_big_market
import dev.kevin.kevetal.resources.feature_grand_market
import dev.kevin.kevetal.resources.feature_long_runs
import dev.kevin.kevetal.resources.fruit_1
import dev.kevin.kevetal.resources.fruit_2
import dev.kevin.kevetal.resources.fruit_3
import dev.kevin.kevetal.resources.fruit_4
import dev.kevin.kevetal.resources.fruit_5
import dev.kevin.kevetal.resources.fruit_6
import dev.kevin.kevetal.resources.fruit_7
import dev.kevin.kevetal.resources.fruit_8
import dev.kevin.kevetal.resources.fruit_9
import dev.kevin.kevetal.resources.list_join
import dev.kevin.kevetal.resources.stage_0
import dev.kevin.kevetal.resources.stage_1
import dev.kevin.kevetal.resources.stage_2
import dev.kevin.kevetal.resources.stage_3
import dev.kevin.kevetal.resources.stage_4
import dev.kevin.kevetal.resources.stage_5
import dev.kevin.kevetal.resources.win_title_0
import dev.kevin.kevetal.resources.win_title_1
import dev.kevin.kevetal.resources.win_title_2
import dev.kevin.kevetal.resources.win_title_3
import dev.kevin.kevetal.resources.win_title_4
import dev.kevin.kevetal.resources.win_title_5
import dev.kevin.kevetal.resources.win_title_6
import dev.kevin.kevetal.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Nom des fruits d'un chiffre (« 3 oranges ») : à l'oral, le chiffre n'est jamais porté par l'image seule. */
fun fruitName(digit: Int): StringResource =
    when (digit) {
        1 -> Res.string.fruit_1
        2 -> Res.string.fruit_2
        3 -> Res.string.fruit_3
        4 -> Res.string.fruit_4
        5 -> Res.string.fruit_5
        6 -> Res.string.fruit_6
        7 -> Res.string.fruit_7
        8 -> Res.string.fruit_8
        else -> Res.string.fruit_9
    }

/** Nom d'un marché de la route. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la route. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.LONG_RUNS -> Res.string.feature_long_runs
            Feature.BIG_MARKET -> Res.string.feature_big_market
            Feature.GRAND_MARKET -> Res.string.feature_grand_market
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }

/** « 1, 2 ou 4 » (ou « 1, 2 et 4 » avec [all]) : une liste de chiffres dite comme on la dirait. */
@Composable
fun digitList(
    digits: List<Int>,
    all: Boolean = false,
): String =
    when (digits.size) {
        0 -> ""
        1 -> "${digits[0]}"
        else ->
            stringResource(
                if (all) Res.string.digits_and else Res.string.digits_or,
                joinList(digits.dropLast(1).map { "$it" }),
                "${digits.last()}",
            )
    }

/** Une énumération avec la virgule de la langue (« 1, 2 », « 1、2 », « 1، 2 »). [items] n'est jamais vide. */
@Composable
fun joinList(items: List<String>): String = items.reduce { acc, item -> stringResource(Res.string.list_join, acc, item) }

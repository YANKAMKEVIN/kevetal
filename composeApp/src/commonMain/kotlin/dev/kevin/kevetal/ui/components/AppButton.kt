package dev.kevin.kevetal.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevetal.ui.osier.Oeillet
import dev.kevin.kevetal.ui.osier.Tressage
import dev.kevin.kevetal.ui.osier.drawFicelle
import dev.kevin.kevetal.ui.osier.etiquette
import dev.kevin.kevetal.ui.osier.ficellePath
import dev.kevin.kevetal.ui.osier.panier
import dev.kevin.kevetal.ui.osier.rememberOsier
import dev.kevin.kevetal.ui.theme.Dimens
import dev.kevin.kevetal.ui.theme.EtalColors
import dev.kevin.kevetal.ui.theme.EtalTheme
import dev.kevin.kevetal.ui.theme.Spacing

/**
 * Les trois rangs de bouton : le panier (l'action, une seule par écran), l'étiquette de prix (le
 * secondaire) et le mot souligné d'une ficelle (le discret).
 */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Un bouton du marché. Le principal est un panier d'osier où est cousue une étiquette : elle porte le
 * [verb] du jeu (« Garnir ») au-dessus de [text], ou [text] seul. Le secondaire est une étiquette de
 * prix percée de son œillet. Tous s'enfoncent sous le doigt, jouent le son d'interface et un
 * effleurement haptique.
 */
@Suppress("LongParameterList")
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    verb: String? = null,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val pressable =
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }.alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                feedback()
                onClick()
            }
    when (style) {
        ButtonStyle.PRIMARY -> BasketButton(text, verb, pressable)
        ButtonStyle.SECONDARY -> TagButton(text, small, pressable)
        ButtonStyle.GHOST -> TwineButton(text, pressable)
    }
}

/** Le panier : un corps tressé, et sur son ventre l'étiquette cousue qui dit l'action. */
@Composable
private fun BasketButton(
    text: String,
    verb: String?,
    modifier: Modifier,
) {
    val osier = rememberOsier(Tressage.PANIER)
    Box(
        modifier
            .defaultMinSize(minHeight = if (verb != null) Dimens.buttonHeightTall else Dimens.buttonHeight)
            .panier(osier)
            .padding(
                top = Dimens.basketRim + Spacing.xs,
                bottom = Spacing.s,
                start = Dimens.basketTaper + Spacing.s,
                end =
                    Dimens.basketTaper + Spacing.s,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .graphicsLayer { rotationZ = LABEL_TILT }
                .etiquette(Oeillet.DEBUT, couture = EtalColors.Line)
                .padding(start = Spacing.xl, end = Spacing.l, top = Spacing.xxs, bottom = Spacing.xxs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (verb != null) {
                Text(verb, style = EtalTheme.type.button, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text, style = EtalTheme.type.bodyStrong.copy(color = EtalColors.Danger), textAlign = TextAlign.Center, maxLines = 1)
            } else {
                // Une action longue (« Annuler le dernier chiffre ») passe en plus petit, sur deux lignes au besoin.
                val long = text.length > LONG_LABEL
                Text(
                    text,
                    style = if (long) EtalTheme.type.button.copy(fontSize = EtalTheme.type.heading.fontSize) else EtalTheme.type.button,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** L'étiquette de prix : papier, coin coupé et œillet au début de la ligne. */
@Composable
private fun TagButton(
    text: String,
    small: Boolean,
    modifier: Modifier,
) {
    Box(
        modifier
            .defaultMinSize(minHeight = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight)
            .etiquette(Oeillet.DEBUT)
            .padding(start = Spacing.xl, end = Spacing.l, top = Spacing.xs, bottom = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = EtalTheme.type.button.copy(color = EtalColors.Ink, fontSize = EtalTheme.type.heading.fontSize),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Le bouton discret, posé sur le voile : le mot en papier clair, souligné d'un bout de ficelle. */
@Composable
private fun TwineButton(
    text: String,
    modifier: Modifier,
) {
    Box(
        modifier
            .defaultMinSize(minHeight = Dimens.buttonHeightSmall)
            .padding(horizontal = Spacing.l)
            .drawBehind {
                val y = size.height - Spacing.s.toPx()
                drawFicelle(ficellePath(Offset(0f, y), Offset(size.width, y), Spacing.xxs.toPx()), Dimens.twine.toPx())
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = EtalTheme.type.heading.copy(color = EtalColors.Paper), textAlign = TextAlign.Center, maxLines = 1)
    }
}

private const val PRESSED_SCALE = 0.95f
private const val DISABLED_ALPHA = 0.45f
private const val LABEL_TILT = -1.2f
private const val LONG_LABEL = 16

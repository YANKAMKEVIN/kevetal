package dev.kevin.kevetal.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : osier, papier d'étiquette, encre brune, bleu pour agir ; Material 3 pour les composants système. */
@Composable
fun EtalTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = EtalColors.Action,
            onPrimary = EtalColors.White,
            secondary = EtalColors.Gold,
            onSecondary = EtalColors.Ink,
            background = EtalColors.Mat,
            onBackground = EtalColors.Ink,
            surface = EtalColors.Paper,
            onSurface = EtalColors.Ink,
            surfaceVariant = EtalColors.CreamDeep,
            onSurfaceVariant = EtalColors.InkSoft,
            outline = EtalColors.Line,
            error = EtalColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalEtalTypography provides etalTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `EtalTheme.type.title`. */
object EtalTheme {
    val type: EtalTypography
        @Composable @ReadOnlyComposable
        get() = LocalEtalTypography.current
}

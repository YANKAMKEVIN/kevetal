package dev.kevin.kevetal.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevetal.resources.Res
import dev.kevin.kevetal.resources.londrina_solid_black
import dev.kevin.kevetal.resources.londrina_solid_regular
import dev.kevin.kevetal.resources.nunito_bold
import dev.kevin.kevetal.resources.nunito_extrabold
import dev.kevin.kevetal.resources.nunito_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Londrina Solid, des lettres peintes au pinceau plat comme sur une ardoise de marché,
 * pour le nom du jeu, les titres, les boutons et les chiffres ; Nunito pour le texte courant.
 */
@Immutable
data class EtalTypography(
    /** Le nom du jeu, peint en grand sur son étiquette. */
    val logo: TextStyle,
    /** La seconde ligne du nom du jeu, plus fine. */
    val logoSmall: TextStyle,
    /** Titres d'émotion (victoire, échec). */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Suppress("LongMethod")
@Composable
fun etalTypography(): EtalTypography {
    val paintedLatin =
        FontFamily(
            Font(Res.font.londrina_solid_regular, FontWeight.Normal),
            Font(Res.font.londrina_solid_black, FontWeight.Black),
        )
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    // Les titres traduits suivent l'écriture de la langue ; le nom du jeu et les chiffres, toujours
    // latins, gardent Londrina Solid partout.
    val painted = scriptAware(paintedLatin)
    val sans = scriptAware(sansLatin)
    return EtalTypography(
        logo =
            TextStyle(
                fontFamily = paintedLatin,
                fontWeight = FontWeight.Black,
                fontSize = 74.sp,
                lineHeight = 70.sp,
                color = EtalColors.Action,
            ),
        logoSmall =
            TextStyle(
                fontFamily = paintedLatin,
                fontWeight = FontWeight.Normal,
                fontSize = 40.sp,
                lineHeight = 42.sp,
                color = EtalColors.Danger,
            ),
        display =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Black,
                fontSize = 40.sp,
                lineHeight = 44.sp,
                color = EtalColors.Paper,
            ),
        title =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Black,
                fontSize = 30.sp,
                lineHeight = 34.sp,
                color = EtalColors.Action,
            ),
        heading =
            TextStyle(
                fontFamily = painted,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                color = EtalColors.Ink,
            ),
        button = TextStyle(fontFamily = painted, fontWeight = FontWeight.Black, fontSize = 24.sp, color = EtalColors.Action),
        number = TextStyle(fontFamily = paintedLatin, fontWeight = FontWeight.Black, fontSize = 22.sp, color = EtalColors.Ink),
        body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp, color = EtalColors.Ink),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = EtalColors.Ink,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = EtalColors.InkSoft,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = EtalColors.InkSoft,
            ),
    )
}

val LocalEtalTypography = staticCompositionLocalOf<EtalTypography> { error("EtalTheme absent") }

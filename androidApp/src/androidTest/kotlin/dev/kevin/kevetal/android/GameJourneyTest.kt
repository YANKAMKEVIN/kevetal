package dev.kevin.kevetal.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.model.Level
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier niveau gagné en un geste, niveaux suivants,
 * panier offert, échec annulé, retour système (pause), reprise après fermeture, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevetal", 0)
            .edit()
            .clear()
            // La CI tourne en anglais : le parcours se joue dans la langue d'origine du jeu.
            .putString(LanguagePreference.KEY, AppLanguage.FRENCH.code)
            .commit()
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private fun open(level: Level): List<Int> = level.whites.filter { it !in level.givens }

    private fun put(
        cell: Int,
        digit: Int,
    ) {
        rule.tap("case-$cell")
        rule.tap("touche-$digit")
    }

    private fun win(
        number: Int,
        skip: Set<Int> = emptySet(),
    ) {
        val level = Campaign.level(number)
        open(level).filter { it !in skip }.forEach { put(it, level.solution[it]) }
        rule.waitTag("victoire")
    }

    private fun next() {
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("touche-1")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        val one = Campaign.level(1)
        rule.tap("touche-${one.solution[open(one).single()]}")
        rule.waitTag("victoire")
        capture("03-victoire")
        next()

        // Niveau 2 : toucher un panier offert l'explique.
        val two = Campaign.level(2)
        val given = two.givens.first()
        put(given, two.solution[given] % DIGITS + 1)
        capture("04-offert")
        win(2)
        next()
        win(LAST_LESSON - 1)
        next()
        capture("05-niveau-4")
        win(LAST_LESSON)
        next()

        // Niveau 5 : grille pleine mais fausse, expliquée, annulée d'un toucher.
        val five = Campaign.level(LOSS_LEVEL)
        val cells = open(five)
        cells.dropLast(1).forEach { put(it, five.solution[it]) }
        val last = cells.last()
        put(last, five.solution[last] % DIGITS + 1)
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("annuler-dernier")
        rule.waitGone("echec")
        put(last, five.solution[last])
        rule.waitTag("victoire")
        next()

        // Niveau 6 : un chiffre, retour système (pause), puis l'appli se ferme et reprend la grille.
        val six = Campaign.level(LOSS_LEVEL + 1)
        val first = open(six).first()
        put(first, six.solution[first])
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        win(LOSS_LEVEL + 1, setOf(first))
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet du marché et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val LOSS_LEVEL = 5
        const val DIGITS = 9
    }
}

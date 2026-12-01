package dev.kevin.kevetal.domain

import dev.kevin.kevetal.domain.campaign.Campaign
import dev.kevin.kevetal.domain.campaign.Daily
import dev.kevin.kevetal.domain.campaign.Feature
import dev.kevin.kevetal.domain.campaign.Lesson
import dev.kevin.kevetal.domain.rules.Rules
import dev.kevin.kevetal.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    @Test
    fun `les soixante grilles sont valides - a solution unique et se resolvent sans deviner`() {
        for (number in 1..Campaign.LEVELS) {
            val level = Campaign.level(number)
            assertNull(Rules.validate(level), "niveau $number")
            assertTrue(Solver.deduce(level).solved, "niveau $number")
            assertEquals(1, Solver.count(level), "niveau $number")
        }
    }

    @Test
    fun `les grilles vont de 4 x 4 a 8 x 9 apres le tutoriel`() {
        for (number in Campaign.handmade + 1..Campaign.LEVELS) {
            val level = Campaign.level(number)
            assertTrue(level.width in 4..8 && level.height in 4..9, "niveau $number : ${level.width} x ${level.height}")
        }
        assertEquals(8 to 9, Campaign.level(Campaign.LEVELS).let { it.width to it.height })
    }

    @Test
    fun `le premier niveau se gagne en un geste`() {
        val level = Campaign.level(1)
        assertEquals(1, Rules.initial(level).empty)
        assertEquals(Lesson.SUM, Campaign.lesson(1))
    }

    @Test
    fun `chaque lecon arrive une fois dans l'ordre`() {
        assertEquals(Lesson.entries, (1..Lesson.entries.size).map { Campaign.lesson(it) })
        assertNull(Campaign.lesson(Lesson.entries.size + 1))
    }

    @Test
    fun `la grille grandit de marche en marche`() {
        val area = (1..Campaign.LEVELS).map { Campaign.level(it).whites.size }
        val means = area.chunked(Campaign.STAGE).map { it.average() }
        for (i in 1 until means.size) assertTrue(means[i] > means[i - 1], "marché $i : $means")
    }

    @Test
    fun `les niveaux corses demandent plus de raisonnement que leur voisin`() {
        var harder = 0
        var total = 0
        for (number in 1..Campaign.LEVELS) {
            if (!Campaign.isHard(number)) continue
            total++
            if (Solver.deduce(Campaign.level(number)).passes >= Solver.deduce(Campaign.level(number - 1)).passes) harder++
        }
        assertTrue(harder * 4 >= total * 3, "$harder sur $total")
    }

    @Test
    fun `les nouveautes apparaissent au niveau annonce`() {
        Feature.entries.forEach { feature ->
            assertTrue((1 until feature.level).none { Campaign.shows(feature, Campaign.level(it)) }, "$feature trop tôt")
            assertTrue(Campaign.shows(feature, Campaign.level(feature.level)), "$feature absente")
            assertEquals(feature, Campaign.unlockedAt(feature.level))
        }
        assertNull(Campaign.unlockedAt(22))
    }

    @Test
    fun `marches - coffres et niveaux corses`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(0, Campaign.stage(10))
        assertEquals(1, Campaign.stage(11))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(75))
        assertFalse(Campaign.isHard(5))
        assertTrue(Campaign.isHard(10))
        assertTrue(Campaign.isHard(15))
        assertFalse(Campaign.isHard(16))
        assertEquals(9, Campaign.toNextChest(1))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(1, Campaign.chests(10))
        assertEquals(6, Campaign.chests(200))
    }

    @Test
    fun `la route continue apres le dernier niveau`() {
        for (number in listOf(61, 62, 100)) {
            val level = Campaign.level(number)
            assertNull(Rules.validate(level))
            assertTrue(Solver.deduce(level).solved, "niveau $number")
            assertEquals(level, Campaign.level(number))
        }
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `le marche du jour est le meme pour tous et resoluble chaque jour`() {
        assertEquals(Daily.level(20_800), Daily.level(20_800))
        assertEquals(Daily.seed(20_800) + 1, Daily.seed(20_801))
        for (day in 20_800L until 20_815L) {
            val level = Daily.level(day)
            assertNull(Rules.validate(level), "jour $day")
            assertTrue(Solver.deduce(level).solved, "jour $day")
        }
    }

    @Test
    fun `la serie avance d'un jour sur l'autre et tombe apres un jour saute`() {
        assertEquals(1, Daily.nextStreak(100, -1, 0))
        assertEquals(4, Daily.nextStreak(100, 99, 3))
        assertEquals(3, Daily.nextStreak(100, 100, 3))
        assertEquals(1, Daily.nextStreak(100, 97, 3))
        assertEquals(3, Daily.liveStreak(100, 99, 3))
        assertEquals(3, Daily.liveStreak(100, 100, 3))
        assertEquals(0, Daily.liveStreak(101, 99, 3))
    }
}

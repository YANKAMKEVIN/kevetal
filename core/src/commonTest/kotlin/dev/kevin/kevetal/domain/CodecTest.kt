package dev.kevin.kevetal.domain

import dev.kevin.kevetal.domain.campaign.LevelCodec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CodecTest {
    @Test
    fun `une grille s'ecrit et se relit a l'identique`() {
        val text = "####/##1c/#a24/#34#"
        val level = LevelCodec.decode(text)
        assertEquals(4, level.width)
        assertEquals(4, level.height)
        assertEquals(setOf(7, 9), level.givens)
        assertEquals(3, level.solution[7])
        assertEquals(text, LevelCodec.encode(level))
    }

    @Test
    fun `une grille mal ecrite est refusee`() {
        assertFailsWith<IllegalArgumentException> { LevelCodec.decode("###/#1") }
        assertFailsWith<IllegalArgumentException> { LevelCodec.decode("###/#1z") }
    }
}

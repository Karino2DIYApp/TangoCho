package io.github.karino2.tangocho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckFileManagerTest {

    @Test
    fun isDeckFile_identifiesTxtFiles() {
        assertTrue(DeckFileManager.isDeckFile("vocab.txt", null))
        assertTrue(DeckFileManager.isDeckFile("kanji.TXT", null))
        assertTrue(DeckFileManager.isDeckFile("deck", "text/plain"))
        assertFalse(DeckFileManager.isDeckFile("image.png", "image/png"))
        assertFalse(DeckFileManager.isDeckFile(null, null))
    }

    @Test
    fun ensureTxtExtension_appendsExtensionIfNeeded() {
        assertEquals("deck.txt", DeckFileManager.ensureTxtExtension("deck"))
        assertEquals("deck.txt", DeckFileManager.ensureTxtExtension("deck.txt"))
        assertEquals("DECK.TXT", DeckFileManager.ensureTxtExtension("DECK.TXT"))
    }
}

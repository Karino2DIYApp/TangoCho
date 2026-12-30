package io.github.karino2.tangocho

import org.junit.Assert.assertEquals
import org.junit.Test

class DeckFileRoundTripTest {

    @Test
    fun roundTrip_preservesCommentsAndBlanks_onParseModifySerialize() {
        val originalContent = """
            # Header comment
            apple	りんご
            
            # Middle comment
            book	本
            
            # Footer comment
        """.trimIndent()

        val deckLines = CardParser.parseDeckLines(originalContent).toMutableList()

        // Verify initial parse
        assertEquals(7, deckLines.size)
        assertEquals(DeckLine.Comment("# Header comment"), deckLines[0])
        assertEquals(DeckLine.Card(Flashcard("apple", "りんご")), deckLines[1])
        assertEquals(DeckLine.Blank, deckLines[2])
        assertEquals(DeckLine.Comment("# Middle comment"), deckLines[3])
        assertEquals(DeckLine.Card(Flashcard("book", "本")), deckLines[4])
        assertEquals(DeckLine.Blank, deckLines[5])
        assertEquals(DeckLine.Comment("# Footer comment"), deckLines[6])

        // Modify: edit first card, add a card
        val firstCardLineIdx = deckLines.indexOfFirst { it is DeckLine.Card }
        deckLines[firstCardLineIdx] = DeckLine.Card(Flashcard("apple", "アップル"))

        // Add a new card at the end
        deckLines.add(DeckLine.Card(Flashcard("cat", "猫")))

        val serialized = CardSerializer.serializeDeckLines(deckLines)
        val reparsed = CardParser.parseDeckLines(serialized)

        assertEquals(deckLines, reparsed)
        assertEquals("apple\tアップル", (reparsed[1] as DeckLine.Card).let { "${it.card.front}\t${it.card.back}" })
        assertEquals(DeckLine.Card(Flashcard("cat", "猫")), reparsed.last())
        assertEquals(DeckLine.Comment("# Footer comment"), reparsed[6])
    }
}

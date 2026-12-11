package io.github.karino2.tangocho

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardSerializerTest {

    @Test
    fun serialize_listOfCards_returnsTabSeparatedLines() {
        val cards = listOf(
            Flashcard("apple", "りんご"),
            Flashcard("book", "本")
        )
        val result = CardSerializer.serialize(cards)
        val expected = "apple\tりんご\nbook\t本"
        assertEquals(expected, result)
    }

    @Test
    fun serialize_emptyList_returnsEmptyString() {
        val result = CardSerializer.serialize(emptyList())
        assertEquals("", result)
    }

    @Test
    fun serialize_cardWithEmptyBack_returnsFrontWithTab() {
        val cards = listOf(Flashcard("question only", ""))
        val result = CardSerializer.serialize(cards)
        assertEquals("question only\t", result)
    }

    @Test
    fun serializeToOutputStream_writesCorrectBytes() {
        val cards = listOf(
            Flashcard("cat", "猫"),
            Flashcard("dog", "犬")
        )
        val outputStream = ByteArrayOutputStream()
        CardSerializer.serializeToOutputStream(cards, outputStream)

        val writtenString = outputStream.toString("UTF-8")
        assertEquals("cat\t猫\ndog\t犬", writtenString)
    }

    @Test
    fun roundTrip_parseAndSerialize_matchesOriginalCards() {
        val originalCards = listOf(
            Flashcard("apple", "りんご"),
            Flashcard("orange", "みかん"),
            Flashcard("banana", "バナナ")
        )
        val serialized = CardSerializer.serialize(originalCards)
        val parsedCards = CardParser.parseCards(serialized)

        assertEquals(originalCards, parsedCards)
    }
}

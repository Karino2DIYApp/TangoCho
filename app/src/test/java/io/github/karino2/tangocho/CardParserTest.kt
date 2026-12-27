package io.github.karino2.tangocho

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardParserTest {

    @Test
    fun parseLine_validTabDelimitedLine_returnsFlashcard() {
        val line = "apple\tりんご"
        val card = CardParser.parseLine(line)
        assertEquals(Flashcard("apple", "りんご"), card)
    }

    @Test
    fun parseLine_lineWithoutTab_returnsFlashcardWithEmptyBack() {
        val line = "question only"
        val card = CardParser.parseLine(line)
        assertEquals(Flashcard("question only", ""), card)
    }

    @Test
    fun parseLine_tabWithEmptyAnswer_returnsFlashcardWithEmptyBack() {
        val line = "question\t"
        val card = CardParser.parseLine(line)
        assertEquals(Flashcard("question", ""), card)
    }

    @Test
    fun parseLine_tabWithEmptyQuestion_returnsFlashcardWithEmptyFront() {
        val line = "\tanswer"
        val card = CardParser.parseLine(line)
        assertEquals(Flashcard("", "answer"), card)
    }

    @Test
    fun parseLine_emptyLine_returnsNull() {
        assertNull(CardParser.parseLine(""))
        assertNull(CardParser.parseLine("   "))
        assertNull(CardParser.parseLine("\t"))
        assertNull(CardParser.parseLine("  \t  "))
    }

    @Test
    fun parseLine_commentLine_returnsNull() {
        assertNull(CardParser.parseLine("# comment"))
        assertNull(CardParser.parseLine("   # indented comment"))
    }

    @Test
    fun parseLine_multipleTabs_takesFirstTwoParts() {
        val line = "front\tback\textra"
        val card = CardParser.parseLine(line)
        assertEquals(Flashcard("front", "back"), card)
    }

    @Test
    fun parseCards_stringContent_parsesValidCardsAndSkipsEmptyLinesAndComments() {
        val content = """
            # This is a comment
            hello	こんにちは
            
            # Another comment
            world	世界
            
            single_word
            # Final comment
        """.trimIndent()

        val cards = CardParser.parseCards(content)
        assertEquals(3, cards.size)
        assertEquals(Flashcard("hello", "こんにちは"), cards[0])
        assertEquals(Flashcard("world", "世界"), cards[1])
        assertEquals(Flashcard("single_word", ""), cards[2])
    }

    @Test
    fun parseCards_inputStream_parsesValidCards() {
        val content = "dog\t犬\r\n# comment\r\ncat\t猫\r\n"
        val stream = ByteArrayInputStream(content.toByteArray(Charsets.UTF_8))
        val cards = CardParser.parseCards(stream)

        assertEquals(2, cards.size)
        assertEquals(Flashcard("dog", "犬"), cards[0])
        assertEquals(Flashcard("cat", "猫"), cards[1])
    }

    @Test
    fun parseCards_emptyContent_returnsEmptyList() {
        val cards = CardParser.parseCards("")
        assertTrue(cards.isEmpty())
    }
}

package io.github.karino2.tangocho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ProgressManagerTest {

    @Test
    fun testGetProgressFileName() {
        assertEquals("Deck1_progress.txt", ProgressManager.getProgressFileName("Deck1.txt"))
        assertEquals("deck_name_progress.txt", ProgressManager.getProgressFileName("deck_name.TXT"))
        assertEquals("nodot_progress.txt", ProgressManager.getProgressFileName("nodot"))
    }

    @Test
    fun testSerializeAndParse() {
        val list = listOf(
            CardProgress(0, 0L, 2.5, 12345L),
            CardProgress(1, 6L, 2.46, 67890L)
        )
        val serialized = ProgressManager.serializeProgress(list)
        assertEquals("0 0 2.5 12345\n1 6 2.46 67890", serialized)

        val parsed = ProgressManager.parseProgress(serialized)
        assertEquals(2, parsed.size)
        assertEquals(list[0], parsed[0])
        assertEquals(list[1], parsed[1])
    }

    @Test
    fun testParseLineInvalid() {
        val invalid = CardProgress.parse("abc def ghi")
        assertEquals(null, invalid)

        val valid = CardProgress.parse("0 1 2.5 1000")
        assertNotNull(valid)
        assertEquals(0, valid?.reps)
        assertEquals(1L, valid?.interval)
        assertEquals(2.5, valid?.easeFactor ?: 0.0, 0.001)
        assertEquals(1000L, valid?.dueDate)
    }
}

package io.github.karino2.tangocho

import java.io.OutputStream

object CardSerializer {

    fun serialize(cards: List<Flashcard>): String {
        return cards.joinToString("\n") { card ->
            "${card.front}\t${card.back}"
        }
    }

    fun serializeToOutputStream(cards: List<Flashcard>, outputStream: OutputStream) {
        val content = serialize(cards)
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }
}

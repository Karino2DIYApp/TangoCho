package io.github.karino2.tangocho

import java.io.OutputStream

object CardSerializer {

    fun serialize(cards: List<Flashcard>): String {
        val deckLines = cards.map { DeckLine.Card(it) }
        return serializeDeckLines(deckLines)
    }

    fun serializeDeckLine(line: DeckLine): String {
        return when (line) {
            is DeckLine.Comment -> {
                val t = line.text
                if (t.trim().startsWith("#")) t else "# $t"
            }
            DeckLine.Blank -> ""
            is DeckLine.Card -> "${line.card.front}\t${line.card.back}"
        }
    }

    fun serializeDeckLines(lines: List<DeckLine>): String {
        return lines.joinToString("\n") { serializeDeckLine(it) }
    }

    fun serializeToOutputStream(cards: List<Flashcard>, outputStream: OutputStream) {
        val deckLines = cards.map { DeckLine.Card(it) }
        serializeDeckLinesToOutputStream(deckLines, outputStream)
    }

    fun serializeDeckLinesToOutputStream(lines: List<DeckLine>, outputStream: OutputStream) {
        val content = serializeDeckLines(lines)
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }
}

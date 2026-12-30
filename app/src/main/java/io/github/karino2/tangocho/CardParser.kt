package io.github.karino2.tangocho

import java.io.InputStream

object CardParser {

    fun parseLine(line: String): Flashcard? {
        return when (val deckLine = parseDeckLine(line)) {
            is DeckLine.Card -> {
                val card = deckLine.card
                if (card.front.isEmpty() && card.back.isEmpty()) null else card
            }
            else -> null
        }
    }

    fun parseDeckLine(line: String): DeckLine {
        val trimmed = line.trim()
        return when {
            trimmed.isEmpty() -> DeckLine.Blank
            trimmed.startsWith("#") -> DeckLine.Comment(line)
            else -> {
                val parts = line.split("\t")
                val front = parts[0].trim()
                val back = parts.getOrNull(1)?.trim() ?: ""
                DeckLine.Card(Flashcard(front, back))
            }
        }
    }

    fun parseDeckLines(inputStream: InputStream): List<DeckLine> {
        return inputStream.bufferedReader().useLines { lines ->
            lines.map { parseDeckLine(it) }.toList()
        }
    }

    fun parseDeckLines(content: String): List<DeckLine> {
        return content.lineSequence().map { parseDeckLine(it) }.toList()
    }

    fun parseCards(inputStream: InputStream): List<Flashcard> {
        return parseDeckLines(inputStream).mapNotNull { line ->
            when (line) {
                is DeckLine.Card -> {
                    val card = line.card
                    if (card.front.isEmpty() && card.back.isEmpty()) null else card
                }
                else -> null
            }
        }
    }

    fun parseCards(content: String): List<Flashcard> {
        return parseDeckLines(content).mapNotNull { line ->
            when (line) {
                is DeckLine.Card -> {
                    val card = line.card
                    if (card.front.isEmpty() && card.back.isEmpty()) null else card
                }
                else -> null
            }
        }
    }
}

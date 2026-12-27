package io.github.karino2.tangocho

import java.io.InputStream

object CardParser {

    fun parseLine(line: String): Flashcard? {
        val trimmedLine = line.trim()
        if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")) {
            return null
        }
        val parts = line.split("\t")
        val front = parts[0].trim()
        val back = parts.getOrNull(1)?.trim() ?: ""
        if (front.isEmpty() && back.isEmpty()) {
            return null
        }
        return Flashcard(front, back)
    }

    fun parseCards(inputStream: InputStream): List<Flashcard> {
        return inputStream.bufferedReader().useLines { lines ->
            lines.mapNotNull { parseLine(it) }.toList()
        }
    }

    fun parseCards(content: String): List<Flashcard> {
        return content.lineSequence().mapNotNull { parseLine(it) }.toList()
    }
}

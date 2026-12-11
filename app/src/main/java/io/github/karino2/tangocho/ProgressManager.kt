package io.github.karino2.tangocho

import android.content.ContentResolver
import androidx.documentfile.provider.DocumentFile
import java.io.InputStream

object ProgressManager {

    fun getProgressFileName(deckFileName: String): String {
        val baseName = if (deckFileName.endsWith(".txt", ignoreCase = true)) {
            deckFileName.substring(0, deckFileName.length - 4)
        } else {
            deckFileName
        }
        return "${baseName}_progress.txt"
    }

    fun parseProgress(inputStream: InputStream): List<CardProgress> {
        return inputStream.bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) null else CardProgress.parse(trimmed)
            }.toList()
        }
    }

    fun parseProgress(content: String): List<CardProgress> {
        return content.lineSequence().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) null else CardProgress.parse(trimmed)
        }.toList()
    }

    fun serializeProgress(progressList: List<CardProgress>): String {
        return progressList.joinToString("\n") { it.serialize() }
    }

    fun loadProgress(
        contentResolver: ContentResolver,
        deckFile: DocumentFile,
        cardCount: Int
    ): List<CardProgress> {
        val parent = deckFile.parentFile ?: return generateDefaultProgress(cardCount)
        val progressFileName = getProgressFileName(deckFile.name ?: "deck.txt")
        val progressFile = parent.findFile(progressFileName)

        val loaded = if (progressFile != null && progressFile.exists()) {
            try {
                contentResolver.openInputStream(progressFile.uri)?.use { inputStream ->
                    parseProgress(inputStream)
                } ?: emptyList()
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }
        } else {
            emptyList()
        }

        val mutableList = loaded.toMutableList()
        while (mutableList.size < cardCount) {
            mutableList.add(CardProgress.DEFAULT)
        }
        if (mutableList.size > cardCount) {
            return mutableList.subList(0, cardCount)
        }
        return mutableList
    }

    fun saveProgress(
        contentResolver: ContentResolver,
        parentDir: DocumentFile,
        deckFile: DocumentFile,
        progressList: List<CardProgress>
    ) {
        val progressFileName = getProgressFileName(deckFile.name ?: "deck.txt")
        var progressFile = parentDir.findFile(progressFileName)
        if (progressFile == null) {
            progressFile = parentDir.createFile("text/plain", progressFileName)
        }
        if (progressFile != null) {
            try {
                contentResolver.openOutputStream(progressFile.uri, "wt")?.use { outputStream ->
                    val content = serializeProgress(progressList)
                    outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(content)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun generateDefaultProgress(count: Int): List<CardProgress> {
        return List(count) { CardProgress.DEFAULT }
    }
}

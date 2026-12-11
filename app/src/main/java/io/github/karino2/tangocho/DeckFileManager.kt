package io.github.karino2.tangocho

object DeckFileManager {
    fun isDeckFile(fileName: String?, mimeType: String?): Boolean {
        if (fileName.isNullOrEmpty()) return false
        return fileName.endsWith(".txt", ignoreCase = true) && !fileName.endsWith("_progress.txt", ignoreCase = true)
    }

    fun ensureTxtExtension(fileName: String): String {
        val trimmed = fileName.trim()
        return if (trimmed.endsWith(".txt", ignoreCase = true)) {
            trimmed
        } else {
            "$trimmed.txt"
        }
    }
}

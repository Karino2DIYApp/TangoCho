package io.github.karino2.tangocho

object DeckFileManager {
    fun isDeckFile(fileName: String?, mimeType: String?): Boolean {
        if (fileName.isNullOrEmpty()) return false
        val isNotProgress = !fileName.endsWith("_progress.txt", ignoreCase = true)
        val isTxt = fileName.endsWith(".txt", ignoreCase = true)
        val isTextPlain = mimeType == "text/plain"
        return isNotProgress && (isTxt || isTextPlain)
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

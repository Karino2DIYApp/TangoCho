package io.github.karino2.tangocho

data class CardProgress(
    val reps: Int,
    val interval: Long,
    val easeFactor: Double,
    val dueDate: Long
) {
    fun serialize(): String = "$reps $interval $easeFactor $dueDate"

    companion object {
        val DEFAULT = CardProgress(0, 0L, 2.5, 0L)

        fun parse(line: String): CardProgress? {
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 4) return null
            val reps = parts[0].toIntOrNull() ?: return null
            val interval = parts[1].toLongOrNull() ?: return null
            val easeFactor = parts[2].toDoubleOrNull() ?: return null
            val dueDate = parts[3].toLongOrNull() ?: return null
            return CardProgress(reps, interval, easeFactor, dueDate)
        }
    }
}

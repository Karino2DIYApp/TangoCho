package io.github.karino2.tangocho

object Sm2Algorithm {
    fun calculate(
        progress: CardProgress,
        quality: Int,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): CardProgress {
        val q = quality.coerceIn(0, 5)
        val efDelta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val newEf = maxOf(1.3, progress.easeFactor + efDelta)

        val (newReps, newInterval) = if (q < 3) {
            0 to 1
        } else {
            val reps = progress.reps
            val interval = when (reps) {
                0 -> 1
                1 -> 6
                else -> Math.round(progress.interval * newEf).toInt()
            }
            (reps + 1) to maxOf(1, interval)
        }

        val dueDate = currentTimeMillis + newInterval * 24L * 60L * 60L * 1000L
        return CardProgress(newReps, newInterval, newEf, dueDate)
    }
}

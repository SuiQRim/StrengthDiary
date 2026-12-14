package ru.samadi.diary.domain

import java.time.LocalDate

private val decimalPattern = Regex("[0-9]+([.,][0-9]+)?")

fun String.decimal(): Double? {
    val input = trim()
    if (!decimalPattern.matches(input)) {
        return null
    }

    return input.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

fun Double.display(): String = toBigDecimal().stripTrailingZeros().toPlainString().replace('.', ',')

// При вводе поле может быть пустым или содержать только часть числа.
data class SetInput(val exercise: String, val weight: String = "", val reps: String = "") : java.io.Serializable {
    fun toSetOrNull(): ExerciseSet? {
        val kg = weight.decimal() ?: return null
        val count = reps.toIntOrNull() ?: return null
        if (count <= 0 || kg < 0) {
            return null
        }

        return ExerciseSet(exercise, kg, count)
    }
}

data class WorkoutDraft(
    val id: Long = 0,
    val date: LocalDate = LocalDate.now(),
    val startedAt: Long = System.currentTimeMillis(),
    val minutes: String = "",
    val rating: Int? = null,
    val comment: String = "",
    val sets: List<SetInput> = emptyList()
) : java.io.Serializable {
    fun copyLast(exercise: String): WorkoutDraft {
        val last = sets.last { it.exercise == exercise }
        return copy(sets = sets + last.copy())
    }

    fun elapsedSeconds(now: Long): Long = ((now - startedAt) / 1000).coerceAtLeast(0)

    fun duration(now: Long): Int? {
        if (minutes.isBlank() && id == 0L) {
            return (elapsedSeconds(now) / 60).toInt().coerceAtLeast(1)
        }

        return minutes.toIntOrNull()?.takeIf { it > 0 }
    }

    fun finish(now: Long): Workout? {
        val duration = duration(now) ?: return null
        if (sets.isEmpty() || (rating != null && rating !in 1..10)) {
            return null
        }

        val completed = sets.map { it.toSetOrNull() ?: return null }
        return Workout(id, date, duration, rating, comment.trim(), completed)
    }
}

fun Workout.toDraft() = WorkoutDraft(
    id = id,
    date = date,
    minutes = minutes.toString(),
    rating = rating,
    comment = comment,
    sets = sets.map { SetInput(it.exercise, it.weight.display(), it.reps.toString()) }
)


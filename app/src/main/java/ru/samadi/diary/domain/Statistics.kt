package ru.samadi.diary.domain

import java.time.LocalDate

data class ExerciseResult(val date: LocalDate, val sets: List<ExerciseSet>) {
    val maxWeight = sets.maxOf { it.weight }
}

class Statistics(workouts: List<Workout>, from: LocalDate, to: LocalDate) {
    // Идентификатор сохраняет порядок, если в один день было несколько занятий.
    private val period = workouts
        .filter { it.date in from..to }
        .sortedWith(compareBy<Workout> { it.date }.thenBy { it.id })

    val count = period.size
    val minutes = period.sumOf { it.minutes.toLong() }

    fun results(exercise: String): List<ExerciseResult> {
        return period.mapNotNull { workout ->
            val sets = workout.sets.filter { it.exercise == exercise }
            if (sets.isEmpty()) null else ExerciseResult(workout.date, sets)
        }
    }
}

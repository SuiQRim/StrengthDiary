package ru.samadi.diary.domain

import java.time.LocalDate

val exercises = listOf(
    "Жим штанги лёжа",
    "Подтягивания",
    "Приседания со штангой",
    "Жим штанги на наклонной скамье",
    "Жим гантелей сидя",
    "Тяга верхнего блока",
    "Тяга горизонтального блока",
    "Румынская тяга",
    "Жим ногами",
    "Сгибание ног",
    "Разгибание ног",
    "Сведение рук в тренажёре",
    "Подъём гантелей на бицепс",
    "Разгибание рук на блоке",
    "Подъём гантелей в стороны"
)

data class ExerciseSet(val exercise: String, val weight: Double, val reps: Int)

data class Workout(
    val id: Long,
    val date: LocalDate,
    val minutes: Int,
    val rating: Int?,
    val comment: String,
    val sets: List<ExerciseSet>
)

data class Measurement(val date: LocalDate, val weight: Double)

data class Diary(
    val workouts: List<Workout> = emptyList(),
    val height: Double? = null,
    val measurements: List<Measurement> = emptyList()
) {
    val currentWeight: Double?
        get() = measurements.maxByOrNull { it.date }?.weight

    val bmi: Double?
        get() {
            val meters = (height ?: return null) / 100
            val weight = currentWeight ?: return null
            return weight / (meters * meters)
        }
}

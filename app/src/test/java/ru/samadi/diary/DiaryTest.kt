package ru.samadi.diary

import org.junit.Assert.*
import org.junit.Test
import ru.samadi.diary.domain.*
import java.time.LocalDate

class DiaryTest {
    private val day = LocalDate.of(2026, 12, 8)
    private val bench = "Жим штанги лёжа"
    private val first = WorkoutDraft(
        date = day,
        minutes = "30",
        rating = 7,
        sets = listOf(SetInput(bench, "40", "8"))
    ).copyLast(bench)

    @Test
    fun copiedSetKeepsWeightAndReps() {
        val workout = requireNotNull(first.finish(0))
        assertEquals(30, workout.minutes)
        assertEquals(7, workout.rating)
        assertEquals(listOf(ExerciseSet(bench, 40.0, 8), ExerciseSet(bench, 40.0, 8)), workout.sets)
        assertEquals(workout, workout.toDraft().finish(0))
    }

    @Test
    fun statisticsUseOneMaximumPerWorkoutAndReflectEdits() {
        val a = requireNotNull(first.finish(0)).copy(id = 1)
        val b = Workout(2, day, 20, null, "", listOf(ExerciseSet(bench, 45.0, 6)))
        val stats = Statistics(listOf(b, a), day, day)

        assertEquals(2, stats.count)
        assertEquals(50L, stats.minutes)
        assertEquals(listOf(40.0, 45.0), stats.results(bench).map { it.maxWeight })

        val edit = b.toDraft().copy(sets = listOf(SetInput(bench, "42,5", "6")))
        val updated = requireNotNull(edit.finish(0))
        val after = Statistics(listOf(updated, a), day, day)
        assertEquals(listOf(40.0, 42.5), after.results(bench).map { it.maxWeight })
        assertEquals(2L, updated.id)
    }

    @Test
    fun latestMeasurementDeterminesBmiRegardlessOfInputOrder() {
        val diary = Diary(
            height = 180.0,
            measurements = listOf(Measurement(day, 81.0), Measurement(day.minusDays(1), 82.0))
        )
        assertEquals(81.0, requireNotNull(diary.currentWeight), 0.001)
        assertEquals(25.0, requireNotNull(diary.bmi), 0.001)
        assertNull(diary.copy(height = null).bmi)
        assertNull(Diary().bmi)
    }

    @Test
    fun invalidNumbersAreRejected() {
        for (weight in listOf("", "-1", "NaN", "Infinity", "4,2,5", "1e5")) {
            assertNull(SetInput(bench, weight, "8").toSetOrNull())
        }
        for (reps in listOf("", "-1", "0", "1.5", "2147483648")) {
            assertNull(SetInput(bench, "40", reps).toSetOrNull())
        }
        assertNotNull(SetInput("Подтягивания", "0", "10").toSetOrNull())
        assertEquals("42,5".decimal(), "42.5".decimal())
    }

    @Test
    fun emptyWorkoutInvalidDurationAndRatingAreRejected() {
        assertNull(WorkoutDraft().finish(0))
        assertNull(first.copy(minutes = "0").finish(0))
        assertNull(first.copy(rating = 11).finish(0))
        assertNull(first.copy(rating = 0).finish(0))
        assertNotNull(first.copy(rating = null).finish(0))
    }

    @Test
    fun timerIncludesRestAndManualDurationTakesPriority() {
        val draft = first.copy(minutes = "", startedAt = 5000L)
        assertEquals(1, draft.duration(6000L))
        assertEquals(65, draft.duration(5000L + 65 * 60000L))
        assertEquals(30, first.duration(0))
    }

    @Test
    fun periodIncludesBothBoundariesAndIgnoresOtherExercisesOnGraph() {
        val a = requireNotNull(first.finish(0))
        val b = a.copy(date = day.minusDays(1), sets = listOf(ExerciseSet("Подтягивания", 0.0, 9)))
        val c = a.copy(date = day.minusDays(2))
        val stats = Statistics(listOf(a, b, c), day.minusDays(1), day)
        assertEquals(2, stats.count)
        assertEquals(1, stats.results(bench).size)
        assertEquals(2, stats.results(bench).single().sets.size)
    }

    @Test
    fun copyUsesLastSetOfSelectedExercise() {
        val draft = first.copy(sets = listOf(
            SetInput(bench, "20", "12"),
            SetInput(bench, "40", "8"),
            SetInput("Подтягивания", "0", "9")
        ))
        val result = draft.copyLast(bench)
        assertEquals(SetInput(bench, "40", "8"), result.sets.last())
        assertEquals(3, draft.sets.size)
        val stats = Statistics(listOf(requireNotNull(result.finish(0))), day, day)
        assertEquals(40.0, stats.results(bench).single().maxWeight, 0.001)
    }
}

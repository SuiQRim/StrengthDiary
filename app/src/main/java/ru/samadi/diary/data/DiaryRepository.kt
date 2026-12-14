package ru.samadi.diary.data

import android.content.ContentValues
import androidx.core.database.sqlite.transaction
import ru.samadi.diary.domain.Diary
import ru.samadi.diary.domain.ExerciseSet
import ru.samadi.diary.domain.Measurement
import ru.samadi.diary.domain.Workout
import java.time.LocalDate

class DiaryRepository(private val database: DiaryDatabase) {
    fun load(): Diary {
        val db = database.readableDatabase
        val height = db.rawQuery("SELECT height FROM profile", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0) else null
        }

        val measurements = mutableListOf<Measurement>()
        db.rawQuery("SELECT date, weight FROM measurements ORDER BY date", null).use { cursor ->
            while (cursor.moveToNext()) {
                measurements.add(Measurement(LocalDate.parse(cursor.getString(0)), cursor.getDouble(1)))
            }
        }

        return Diary(loadWorkouts(), height, measurements)
    }

    private fun loadWorkouts(): List<Workout> {
        val db = database.readableDatabase
        val sets = mutableMapOf<Long, MutableList<ExerciseSet>>()
        val setQuery = "SELECT workout_id, exercise, weight, reps FROM exercise_sets ORDER BY id"
        db.rawQuery(setQuery, null).use { cursor ->
            while (cursor.moveToNext()) {
                val workoutId = cursor.getLong(0)
                val item = ExerciseSet(cursor.getString(1), cursor.getDouble(2), cursor.getInt(3))
                sets.getOrPut(workoutId) { mutableListOf() }.add(item)
            }
        }

        val workouts = mutableListOf<Workout>()
        val query = "SELECT id, date, minutes, rating, comment FROM workouts ORDER BY date DESC, id DESC"
        db.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val workout = Workout(
                    id = id,
                    date = LocalDate.parse(cursor.getString(1)),
                    minutes = cursor.getInt(2),
                    rating = if (cursor.isNull(3)) null else cursor.getInt(3),
                    comment = cursor.getString(4),
                    sets = sets[id].orEmpty()
                )
                workouts.add(workout)
            }
        }

        return workouts
    }

    fun saveWorkout(workout: Workout) {
        val values = ContentValues().apply {
            put("date", workout.date.toString())
            put("minutes", workout.minutes)
            put("rating", workout.rating)
            put("comment", workout.comment)
        }

        // Если запись подхода не удалась, SQLite откатит всю тренировку.
        database.writableDatabase.transaction {
            val id = if (workout.id == 0L) {
                insertOrThrow("workouts", null, values)
            } else {
                val args = arrayOf(workout.id.toString())
                check(update("workouts", values, "id = ?", args) == 1)
                delete("exercise_sets", "workout_id = ?", args)
                workout.id
            }

            for (item in workout.sets) {
                val row = ContentValues().apply {
                    put("workout_id", id)
                    put("exercise", item.exercise)
                    put("weight", item.weight)
                    put("reps", item.reps)
                }
                insertOrThrow("exercise_sets", null, row)
            }
        }
    }

    fun deleteWorkout(id: Long) {
        database.writableDatabase.delete("workouts", "id = ?", arrayOf(id.toString()))
    }

    fun saveHeight(height: Double) {
        database.writableDatabase.execSQL(
            "INSERT OR REPLACE INTO profile(id, height) VALUES(1, ?)",
            arrayOf(height)
        )
    }

    fun saveMeasurement(item: Measurement) {
        database.writableDatabase.execSQL(
            "INSERT OR REPLACE INTO measurements(date, weight) VALUES(?, ?)",
            arrayOf<Any>(item.date.toString(), item.weight)
        )
    }

    fun deleteMeasurement(date: LocalDate) {
        database.writableDatabase.delete("measurements", "date = ?", arrayOf(date.toString()))
    }
}

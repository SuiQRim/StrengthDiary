package ru.samadi.diary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DiaryDatabase(context: Context) : SQLiteOpenHelper(context, "diary.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE workouts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                minutes INTEGER NOT NULL CHECK(minutes > 0),
                rating INTEGER CHECK(rating BETWEEN 1 AND 10),
                comment TEXT NOT NULL
            )"""
        )

        db.execSQL(
            """CREATE TABLE exercise_sets (
                id INTEGER PRIMARY KEY,
                workout_id INTEGER NOT NULL REFERENCES workouts(id) ON DELETE CASCADE,
                exercise TEXT NOT NULL,
                weight REAL NOT NULL CHECK(weight >= 0),
                reps INTEGER NOT NULL CHECK(reps > 0)
            )"""
        )
        db.execSQL("CREATE INDEX sets_by_workout ON exercise_sets(workout_id)")

        db.execSQL("CREATE TABLE profile (id INTEGER PRIMARY KEY CHECK(id = 1), height REAL NOT NULL CHECK(height > 0))")
        db.execSQL("CREATE TABLE measurements (date TEXT PRIMARY KEY, weight REAL NOT NULL CHECK(weight > 0))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Первая версия схемы. При изменении структуры здесь появятся миграции.
    }
}

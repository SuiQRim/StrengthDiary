package ru.samadi.diary.ui

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.samadi.diary.data.DiaryDatabase
import ru.samadi.diary.data.DiaryRepository
import ru.samadi.diary.domain.Diary
import ru.samadi.diary.domain.Measurement
import ru.samadi.diary.domain.Workout
import ru.samadi.diary.domain.WorkoutDraft
import java.time.LocalDate

class DiaryViewModel(application: Application, private val state: SavedStateHandle) :
    AndroidViewModel(application) {

    private val database = DiaryDatabase(application)
    private val repository = DiaryRepository(database)

    var diary by mutableStateOf<Diary?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
    var draft by mutableStateOf(state.get<WorkoutDraft>("draft"))
        private set

    init {
        reload()
    }

    fun updateDraft(value: WorkoutDraft?) {
        draft = value
        state["draft"] = value
    }

    fun reload() = execute { }

    fun saveWorkout(workout: Workout) = execute(closeEditor = true) {
        repository.saveWorkout(workout)
    }

    fun deleteWorkout(id: Long) = execute(closeEditor = true) {
        repository.deleteWorkout(id)
    }

    fun saveHeight(height: Double) = execute {
        repository.saveHeight(height)
    }

    fun saveMeasurement(value: Measurement) = execute {
        repository.saveMeasurement(value)
    }

    fun deleteMeasurement(date: LocalDate) = execute {
        repository.deleteMeasurement(date)
    }

    private fun execute(closeEditor: Boolean = false, action: () -> Unit) {
        if (busy) {
            return
        }

        busy = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
                if (closeEditor) {
                    updateDraft(null)
                }
                diary = withContext(Dispatchers.IO) { repository.load() }
            } catch (exception: SQLiteException) {
                Log.e("Diary", "Ошибка SQLite", exception)
                error = "Не удалось выполнить операцию. Проверьте свободное место на телефоне и повторите попытку."
            } finally {
                busy = false
            }
        }
    }

    override fun onCleared() {
        database.close()
    }
}

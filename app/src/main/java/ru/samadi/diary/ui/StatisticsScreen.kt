package ru.samadi.diary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.samadi.diary.domain.*
import java.time.LocalDate

@Composable
fun StatisticsScreen(workouts: List<Workout>) {
    val today = LocalDate.now()
    var from by rememberSaveable { mutableStateOf(today.minusDays(29)) }
    var to by rememberSaveable { mutableStateOf(today) }
    var exercise by rememberSaveable { mutableStateOf(workouts.firstOrNull()?.sets?.firstOrNull()?.exercise ?: exercises.first()) }
    var picking by remember { mutableStateOf(false) }
    var weight by rememberSaveable { mutableStateOf("") }

    val stats = remember(workouts, from, to) { Statistics(workouts, from, to) }
    val results = remember(stats, exercise) { stats.results(exercise) }
    val kg = weight.decimal()
    val history = results.asReversed().mapNotNull { result ->
        val sets = result.sets.filter { weight.isBlank() || it.weight == kg }
        if (sets.isEmpty()) null else ExerciseResult(result.date, sets)
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Heading("Статистика") }
        item {
            Panel {
                Subtitle("Период")
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    DateButton(from) {
                        from = it
                        if (to < it) to = it
                    }
                    Text("—")
                    DateButton(to) {
                        to = it
                        if (from > it) from = it
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    listOf(7 to "7 дней", 30 to "30 дней", 0 to "Всё время").forEach { (days, label) ->
                        TextButton(onClick = {
                            from = if (days == 0) workouts.minOfOrNull { it.date } ?: today
                            else today.minusDays(days - 1L)
                            to = today
                        }) { Text(label) }
                    }
                }
            }
        }
        item {
            Summary(listOf("Тренировок" to stats.count.toString(), "Всего минут" to stats.minutes.toString()))
        }
        item {
            Panel {
                Subtitle("Максимальный вес, кг")
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(exercise, Modifier.weight(1f))
                    Text("▾")
                }
                WeightChart(results.map { Measurement(it.date, it.maxWeight) })
                if (results.isNotEmpty()) {
                    Hint("Одна точка — одна тренировка.")
                }
            }
        }
        item {
            Subtitle("История подходов")
            NumberField(weight, "Сравнить при весе, кг", Modifier.fillMaxWidth(), error = weight.isNotBlank() && kg == null) {
                weight = it
            }
            if (history.isEmpty()) {
                Hint("За этот период подходов с такими параметрами нет.")
            }
        }

        items(history) { entry ->
            Panel {
                Text(entry.date.label(), fontWeight = FontWeight.SemiBold)
                entry.sets.groupBy { it.weight }.forEach { (value, sets) ->
                    Row(Modifier.fillMaxWidth()) {
                        Text("${value.display()} кг", Modifier.weight(1f), color = rust)
                        Text(sets.joinToString(", ") { it.reps.toString() } + " повт.", Modifier.weight(2f))
                    }
                }
            }
        }
    }

    if (picking) {
        ExercisePicker(onClose = { picking = false }) {
            exercise = it
            weight = ""
            picking = false
        }
    }
}

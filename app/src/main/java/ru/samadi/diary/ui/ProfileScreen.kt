package ru.samadi.diary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.samadi.diary.R
import ru.samadi.diary.domain.*
import java.time.LocalDate

@Composable
fun ProfileScreen(diary: Diary, model: DiaryViewModel) {
    var height by rememberSaveable(diary.height) { mutableStateOf(diary.height?.display().orEmpty()) }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var weight by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Measurement?>(null) }
    val cm = height.decimal()
    val kg = weight.decimal()
    val previous = diary.measurements.find { it.date == date }
    val bmi = diary.bmi?.let { String.format(russian, "%.1f", it) } ?: "—"

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Heading("Профиль") }
        item {
            Summary(listOf(
                "Рост, см" to (diary.height?.display() ?: "—"),
                "Вес, кг" to (diary.currentWeight?.display() ?: "—"),
                "ИМТ" to bmi
            ))
        }
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(height, "Рост, см", Modifier.weight(1f), error = height.isNotBlank() && (cm ?: 0.0) <= 0) {
                        height = it
                    }
                    TextButton(
                        onClick = { if (cm != null) model.saveHeight(cm) },
                        enabled = !model.busy && cm != null && cm > 0 && cm != diary.height
                    ) { Text("Сохранить") }
                }
                if (diary.bmi == null) {
                    Hint("Укажите рост и вес, чтобы рассчитать ИМТ.")
                }
            }
        }
        item {
            Panel {
                Subtitle("Измерение веса")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(weight, "Вес, кг", Modifier.weight(1f), error = weight.isNotBlank() && (kg ?: 0.0) <= 0) {
                        weight = it
                    }
                    DateButton(date) { date = it }
                }
                if (previous != null) {
                    Hint("За этот день записано ${previous.weight.display()} кг. Новое значение заменит прежнее.")
                }
                PrimaryButton(
                    if (previous == null) "Записать вес" else "Обновить вес",
                    !model.busy && kg != null && kg > 0 && kg != previous?.weight
                ) {
                    if (kg != null) {
                        model.saveMeasurement(Measurement(date, kg))
                        weight = ""
                    }
                }
            }
        }
        item {
            Panel {
                Subtitle("Вес тела, кг")
                WeightChart(diary.measurements)
            }
        }
        items(diary.measurements.asReversed(), key = { it.date.toString() }) { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(item.date.label(), Modifier.weight(1f))
                Text("${item.weight.display()} кг", fontWeight = FontWeight.Bold)
                IconButton(onClick = { deleting = item }, enabled = !model.busy) {
                    Icon(painterResource(R.drawable.ic_remove), "Удалить измерение")
                }
            }
        }
    }

    deleting?.let { item ->
        Confirm("Удалить измерение?", "${item.date.label()} · ${item.weight.display()} кг", "Удалить", { deleting = null }) {
            model.deleteMeasurement(item.date)
            deleting = null
        }
    }
}

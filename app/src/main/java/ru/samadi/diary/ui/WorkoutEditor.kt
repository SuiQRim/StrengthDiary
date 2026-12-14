package ru.samadi.diary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.samadi.diary.R
import ru.samadi.diary.domain.*

@Composable
fun WorkoutEditor(draft: WorkoutDraft, model: DiaryViewModel) {
    val isNew = draft.id == 0L
    val original = model.diary?.workouts?.find { it.id == draft.id }
    val groups = draft.sets.withIndex().groupBy { it.value.exercise }
    val available = exercises.filterNot { it in groups }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var picking by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var invalid by rememberSaveable { mutableStateOf(false) }

    fun back() {
        if (model.busy) {
            return
        }

        val empty = isNew && draft.sets.isEmpty() && draft.minutes.isEmpty() &&
            draft.comment.isEmpty() && draft.rating == null
        if (empty || (!isNew && original == draft.finish(System.currentTimeMillis()))) {
            model.updateDraft(null)
        } else {
            leaving = true
        }
    }

    BackHandler { back() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { back() }) { Icon(painterResource(R.drawable.ic_back), "Назад") }
            Subtitle(if (isNew) "Тренировка" else "Изменение", Modifier.weight(1f))
            if (isNew) {
                Timer(draft)
            } else {
                TextButton(onClick = { deleting = true }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Subtitle("Упражнения")
                    DateButton(draft.date) { model.updateDraft(draft.copy(date = it)) }
                }
            }

            groups.forEach { (name, rows) ->
                item(key = name) {
                    ExerciseCard(name, rows, invalid, draft, model::updateDraft)
                }
            }

            if (available.isNotEmpty()) {
                item {
                    FilledTonalButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("＋  Добавить упражнение")
                    }
                }
            }

            item { WorkoutDetails(draft, invalid, model::updateDraft) }
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (invalid && draft.finish(System.currentTimeMillis()) == null) {
                Text(
                    "Проверьте подходы и длительность. Вес от 0 кг, повторы и минуты — целые числа от 1.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            PrimaryButton(if (isNew) "Завершить тренировку" else "Сохранить изменения", !model.busy) {
                val result = draft.finish(System.currentTimeMillis())
                if (result != null) {
                    model.saveWorkout(result)
                } else {
                    invalid = true
                    val problem = groups.values.indexOfFirst { rows -> rows.any { it.value.toSetOrNull() == null } }
                    val target = when {
                        groups.isEmpty() -> 0
                        problem >= 0 -> problem + 1
                        else -> listState.layoutInfo.totalItemsCount - 1
                    }
                    scope.launch { listState.animateScrollToItem(target.coerceAtLeast(0)) }
                }
            }
        }
    }

    if (picking) {
        ExercisePicker(available, onClose = { picking = false }) { name ->
            model.updateDraft(draft.copy(sets = draft.sets + SetInput(name)))
            picking = false
            scope.launch { listState.animateScrollToItem(groups.size + 1) }
        }
    }

    if (deleting) {
        Confirm("Удалить тренировку?", "Все её подходы будут удалены.", "Удалить", { deleting = false }) {
            deleting = false
            model.deleteWorkout(draft.id)
        }
    }

    if (leaving) {
        Confirm("Выйти без сохранения?", "Изменения будут потеряны.", "Выйти", { leaving = false }) {
            model.updateDraft(null)
        }
    }
}

@Composable
private fun Timer(draft: WorkoutDraft) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(draft.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val seconds = draft.elapsedSeconds(now)
    Text(
        "%02d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60),
        Modifier.padding(end = 10.dp),
        color = rust,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun ExerciseCard(
    name: String,
    rows: List<IndexedValue<SetInput>>,
    invalid: Boolean,
    draft: WorkoutDraft,
    onChange: (WorkoutDraft) -> Unit
) {
    Panel {
        Subtitle(name)
        if (name.contains("гантел")) {
            Hint("Указывайте вес одной гантели.")
        } else if (name == "Подтягивания") {
            Hint("Без дополнительного веса укажите 0 кг.")
        }

        rows.forEachIndexed { number, (index, input) ->
            fun change(value: SetInput) {
                val updated = draft.sets.toMutableList()
                updated[index] = value
                onChange(draft.copy(sets = updated))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${number + 1}", color = muted, modifier = Modifier.widthIn(min = 16.dp))
                NumberField(input.weight, "Вес, кг", Modifier.weight(1f), error = invalid && input.weight.decimal() == null) {
                    change(input.copy(weight = it))
                }
                NumberField(
                    input.reps, "Повторы", Modifier.weight(1f), integer = true,
                    error = invalid && (input.reps.toIntOrNull() ?: 0) <= 0
                ) { change(input.copy(reps = it)) }
                IconButton(onClick = {
                    val updated = draft.sets.toMutableList()
                    updated.removeAt(index)
                    onChange(draft.copy(sets = updated))
                }) {
                    Icon(painterResource(R.drawable.ic_remove), "Удалить подход ${number + 1}", tint = muted)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onChange(draft.copy(sets = draft.sets + SetInput(name))) }) {
                Text("＋ Подход")
            }
            TextButton(onClick = { onChange(draft.copyLast(name)) }) {
                Icon(painterResource(R.drawable.ic_copy), null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Копировать")
            }
        }
    }
}

@Composable
private fun WorkoutDetails(draft: WorkoutDraft, invalid: Boolean, onChange: (WorkoutDraft) -> Unit) {
    Panel {
        Subtitle("Итоги занятия")
        NumberField(
            draft.minutes, "Длительность, мин", Modifier.fillMaxWidth(), integer = true,
            error = invalid && draft.duration(System.currentTimeMillis()) == null
        ) { onChange(draft.copy(minutes = it)) }
        if (draft.id == 0L) {
            Hint("Оставьте поле пустым, чтобы взять время с таймера вместе с отдыхом.")
        }

        Text("Самочувствие", fontWeight = FontWeight.SemiBold)
        Hint("1 — очень плохо, 10 — отлично. Оценка по желанию.")
        for (start in listOf(1, 6)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (rating in start until start + 5) {
                    val selected = rating == draft.rating
                    Surface(
                        onClick = { onChange(draft.copy(rating = if (selected) null else rating)) },
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = if (selected) ink else paper,
                        contentColor = if (selected) Color.White else ink
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(rating.toString()) }
                    }
                }
            }
        }
        OutlinedTextField(
            value = draft.comment,
            onValueChange = { onChange(draft.copy(comment = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Комментарий") },
            minLines = 2,
            maxLines = 5
        )
    }
}

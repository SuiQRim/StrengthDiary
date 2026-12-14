package ru.samadi.diary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.samadi.diary.R
import ru.samadi.diary.domain.*
import java.time.LocalDate

private enum class Tab(val title: String, val icon: Int) {
    DIARY("Дневник", R.drawable.ic_diary),
    STATS("Статистика", R.drawable.ic_chart),
    PROFILE("Профиль", R.drawable.ic_profile)
}

private val colors = lightColorScheme(
    primary = rust,
    onPrimary = Color.White,
    primaryContainer = peach,
    background = paper,
    surface = Color.White,
    onSurface = ink,
    onBackground = ink,
    onSurfaceVariant = muted,
    outlineVariant = Color(0xFFE6E7E2)
)

@Composable
fun DiaryApp(model: DiaryViewModel) {
    MaterialTheme(colorScheme = colors) {
        var tab by rememberSaveable { mutableStateOf(Tab.DIARY) }
        val screens = rememberSaveableStateHolder()
        val draft = model.draft
        val diary = model.diary

        BackHandler(draft == null && tab != Tab.DIARY) { tab = Tab.DIARY }

        Scaffold(
            bottomBar = {
                if (draft == null) {
                    NavigationBar(containerColor = Color.White) {
                        Tab.entries.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                label = { Text(item.title) },
                                icon = { Icon(painterResource(item.icon), null) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = peach,
                                    selectedIconColor = rust,
                                    selectedTextColor = rust
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                when {
                    diary == null && !model.busy -> Button(
                        onClick = model::reload,
                        modifier = Modifier.align(Alignment.Center)
                    ) { Text("Загрузить заново") }

                    diary == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    draft != null -> WorkoutEditor(draft, model)
                    else -> screens.SaveableStateProvider(tab.name) {
                        when (tab) {
                            Tab.DIARY -> Feed(diary.workouts, model::updateDraft)
                            Tab.STATS -> StatisticsScreen(diary.workouts)
                            Tab.PROFILE -> ProfileScreen(diary, model)
                        }
                    }
                }

                if (model.busy && diary != null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }

        model.error?.let { message ->
            AlertDialog(
                onDismissRequest = { model.error = null },
                title = { Text("Ошибка базы данных") },
                text = { Text(message) },
                confirmButton = { TextButton(onClick = { model.error = null }) { Text("Понятно") } }
            )
        }
    }
}

@Composable
private fun Feed(workouts: List<Workout>, open: (WorkoutDraft) -> Unit) {
    val today = LocalDate.now()
    val week = Statistics(workouts, today.minusDays(6), today)

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Heading("Дневник")
            Spacer(Modifier.height(4.dp))
            Hint(today.label("EEEE, d MMMM").replaceFirstChar { it.uppercase() })
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = corners, color = ink) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("ПОСЛЕДНИЕ 7 ДНЕЙ", color = orange, fontSize = 12.sp, letterSpacing = 1.4.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        WeekMetric(week.count.toString(), "Тренировок")
                        WeekMetric(week.minutes.toString(), "Минут в зале")
                    }
                    PrimaryButton("＋  Начать тренировку") { open(WorkoutDraft()) }
                }
            }
        }
        item { Subtitle("История") }
        if (workouts.isEmpty()) {
            item {
                Panel {
                    Text("Здесь появятся ваши тренировки", fontWeight = FontWeight.SemiBold)
                    Hint("Начните занятие, выберите упражнение и запишите первый подход.")
                }
            }
        }
        items(workouts, key = { it.id }) { workout ->
            Surface(onClick = { open(workout.toDraft()) }, shape = corners, color = Color.White) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Subtitle(workout.date.label(), Modifier.weight(1f))
                        Icon(painterResource(R.drawable.ic_next), "Открыть", tint = muted)
                    }
                    val rating = workout.rating?.let { "   ·   Самочувствие $it/10" }.orEmpty()
                    Hint("${workout.minutes} мин   ·   Подходов: ${workout.sets.size}$rating")
                    HorizontalDivider()
                    workout.sets.groupBy { it.exercise }.forEach { (name, sets) ->
                        Text(name, fontWeight = FontWeight.Medium)
                        Hint(sets.joinToString("   ·   ") { "${it.weight.display()} кг × ${it.reps}" })
                    }
                    if (workout.comment.isNotEmpty()) {
                        Text(workout.comment, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekMetric(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color(0xFFD0D6D1), fontSize = 14.sp)
    }
}

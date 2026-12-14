package ru.samadi.diary.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.samadi.diary.domain.exercises
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val ink = Color(0xFF202824)
val muted = Color(0xFF616963)
val orange = Color(0xFFFF793E)
val rust = Color(0xFFA43809)
val paper = Color(0xFFF5F5F1)
val peach = Color(0xFFFFE6D8)
val corners = RoundedCornerShape(20.dp)
val russian = Locale.forLanguageTag("ru-RU")

fun LocalDate.label(pattern: String = "d MMMM yyyy"): String =
    format(DateTimeFormatter.ofPattern(pattern, russian))

@Composable
fun Heading(title: String) {
    Text(title, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, color = ink)
}

@Composable
fun Subtitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Hint(text: String) {
    Text(text, color = muted, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = corners, color = Color.White) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun PrimaryButton(title: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = orange, contentColor = ink)
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NumberField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    integer: Boolean = false,
    error: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 14.sp) },
        modifier = modifier,
        isError = error,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal
        )
    )
}

@Composable
fun DateButton(date: LocalDate, modifier: Modifier = Modifier, onSelect: (LocalDate) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val dialog = DatePickerDialog(
                context,
                { _, year, month, day -> onSelect(LocalDate.of(year, month + 1, day)) },
                date.year, date.monthValue - 1, date.dayOfMonth
            )
            dialog.datePicker.maxDate = System.currentTimeMillis()
            dialog.show()
        },
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Text(date.label("dd.MM.yyyy"))
    }
}

@Composable
fun ExercisePicker(options: List<String> = exercises, onClose: () -> Unit, onPick: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    val filtered = options.filter { it.contains(search.trim(), ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Упражнения") },
        text = {
            Column {
                OutlinedTextField(search, { search = it }, label = { Text("Поиск по названию") }, singleLine = true)
                if (filtered.isEmpty()) {
                    Text("Ничего не найдено", Modifier.padding(top = 16.dp))
                }
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(filtered) { name ->
                        TextButton(onClick = { onPick(name) }, modifier = Modifier.fillMaxWidth()) {
                            Text(name, Modifier.fillMaxWidth(), color = ink, fontSize = 16.sp)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Закрыть") } }
    )
}

@Composable
fun Confirm(title: String, message: String, action: String, onClose: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(message) },
        dismissButton = { TextButton(onClick = onClose) { Text("Отмена") } },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(action, color = MaterialTheme.colorScheme.error) }
        }
    )
}

@Composable
fun Summary(metrics: List<Pair<String, String>>) {
    Surface(Modifier.fillMaxWidth(), color = ink, shape = corners) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
            metrics.forEach { (label, value) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(value, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text(label, color = Color(0xFFD0D6D1), fontSize = 13.sp)
                }
            }
        }
    }
}

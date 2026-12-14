package ru.samadi.diary.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.samadi.diary.domain.Measurement
import ru.samadi.diary.domain.display

@Composable
fun WeightChart(points: List<Measurement>) {
    if (points.isEmpty()) {
        Hint("Пока нет данных для графика.")
        return
    }

    val scroll = rememberScrollState()
    val low = points.minOf { it.weight }
    val high = points.maxOf { it.weight }
    val levels = points.map {
        if (high == low) 0.5f else ((high - it.weight) / (high - low)).toFloat()
    }

    // Каждой точке соответствует отдельная подпись, даже при совпадении дат.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val step = maxOf(78.dp, maxWidth / points.size)
        val width = step * points.size
        val plotHeight = 100.dp
        LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }

        Box(Modifier.horizontalScroll(scroll)) {
            Box(Modifier.width(width).height(170.dp)) {
                Canvas(Modifier.padding(top = 32.dp).fillMaxWidth().height(plotHeight)) {
                    val gap = size.width / points.size
                    val positions = levels.mapIndexed { index, level ->
                        Offset(gap * (index + 0.5f), level * size.height)
                    }

                    for (i in 0..2) {
                        val y = i * size.height / 2
                        drawLine(Color(0xFFE1E5DF), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    }

                    val area = Path().apply {
                        moveTo(positions.first().x, size.height)
                        positions.forEach { lineTo(it.x, it.y) }
                        lineTo(positions.last().x, size.height)
                        close()
                    }
                    drawPath(area, Brush.verticalGradient(listOf(peach, Color.Transparent)))
                    positions.zipWithNext { a, b -> drawLine(orange, a, b, 3.dp.toPx(), StrokeCap.Round) }
                    positions.forEach {
                        drawCircle(Color.White, 7.dp.toPx(), it)
                        drawCircle(rust, 4.dp.toPx(), it)
                    }
                }

                points.forEachIndexed { index, point ->
                    Column(
                        Modifier.offset(x = step * index).width(step).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            point.weight.display(),
                            Modifier.offset(y = plotHeight * levels[index]),
                            color = ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.weight(1f))
                        Text(point.date.label("dd.MM.yy"), color = muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

package com.akkaari.swimtimer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akkaari.swimtimer.util.TimeFormat

val CardShape = RoundedCornerShape(20.dp)

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = CardShape, color = Palette.Card) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun Dot(color: Color, size: Int = 10) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color))
}

@Composable
fun Avatar(name: String, color: Color, size: Int = 32) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1), color = color, fontWeight = FontWeight.Bold, fontSize = (size * 0.45f).sp)
    }
}

/** Shows raw digits as m:ss.hh; cursor always stays at the end. */
object TimeDigitsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val out = TimeFormat.formatDigits(text.text)
        return TransformedText(AnnotatedString(out), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = out.length
            override fun transformedToOriginal(offset: Int) = text.length
        })
    }
}

data class ChartPoint(val epochSec: Long, val seconds: Double)
data class ChartSeries(val label: String, val color: Color, val points: List<ChartPoint>)

/**
 * Progress line chart. Y axis is inverted so that faster times sit higher —
 * an upward line means improvement.
 */
@Composable
fun ProgressChart(series: List<ChartSeries>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Palette.Muted, fontSize = 10.sp, fontFamily = Mono)
    val all = series.flatMap { it.points }
    if (all.isEmpty()) {
        Box(modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
            Text("No times recorded for this stroke yet", color = Palette.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        return
    }
    Canvas(modifier.fillMaxWidth().height(220.dp)) {
        val left = 52.dp.toPx()
        val right = 10.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = 26.dp.toPx()
        val w = size.width - left - right
        val h = size.height - top - bottom

        var minY = all.minOf { it.seconds }
        var maxY = all.maxOf { it.seconds }
        val padY = ((maxY - minY) * 0.12).coerceAtLeast(0.5)
        minY -= padY; maxY += padY
        var minX = all.minOf { it.epochSec }.toDouble()
        var maxX = all.maxOf { it.epochSec }.toDouble()
        if (maxX - minX < 1) { minX -= 86_400.0; maxX += 86_400.0 }

        fun px(x: Long) = left + ((x - minX) / (maxX - minX) * w).toFloat()
        fun py(y: Double) = top + ((y - minY) / (maxY - minY) * h).toFloat() // faster (lower) = higher on screen

        // grid + y labels
        val steps = 4
        for (i in 0..steps) {
            val v = minY + (maxY - minY) * i / steps
            val y = py(v)
            drawLine(
                Palette.Line, Offset(left, y), Offset(size.width - right, y), 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)),
            )
            val label = measurer.measure(TimeFormat.display(v), labelStyle)
            drawText(label, topLeft = Offset(left - label.size.width - 6.dp.toPx(), y - label.size.height / 2f))
        }
        // x labels: first and last date
        val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH)
        fun dateLabel(sec: Long) = java.time.Instant.ofEpochSecond(sec).atZone(java.time.ZoneId.systemDefault()).format(fmt)
        val firstX = all.minOf { it.epochSec }
        val lastX = all.maxOf { it.epochSec }
        val l1 = measurer.measure(dateLabel(firstX), labelStyle)
        drawText(l1, topLeft = Offset(px(firstX).coerceAtLeast(left) - 4.dp.toPx(), size.height - l1.size.height))
        if (lastX != firstX) {
            val l2 = measurer.measure(dateLabel(lastX), labelStyle)
            drawText(l2, topLeft = Offset((px(lastX) - l2.size.width).coerceAtLeast(left), size.height - l2.size.height))
        }

        series.forEach { s ->
            val pts = s.points.sortedBy { it.epochSec }
            if (pts.size > 1) {
                val path = Path()
                pts.forEachIndexed { i, p ->
                    if (i == 0) path.moveTo(px(p.epochSec), py(p.seconds)) else path.lineTo(px(p.epochSec), py(p.seconds))
                }
                drawPath(path, s.color, style = DrawStroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            val best = pts.minByOrNull { it.seconds }
            pts.forEach { p ->
                val c = Offset(px(p.epochSec), py(p.seconds))
                drawCircle(Palette.Card, 5.dp.toPx(), c)
                drawCircle(s.color, 3.5.dp.toPx(), c)
            }
            if (best != null) {
                val c = Offset(px(best.epochSec), py(best.seconds))
                drawCircle(s.color.copy(alpha = 0.25f), 9.dp.toPx(), c)
            }
        }
    }
}

@Composable
fun Legend(items: List<Pair<String, Color>>) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(color, 8)
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            }
        }
    }
}

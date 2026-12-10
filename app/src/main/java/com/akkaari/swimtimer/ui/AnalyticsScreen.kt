package com.akkaari.swimtimer.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.akkaari.swimtimer.SwimViewModel
import com.akkaari.swimtimer.data.Stroke
import com.akkaari.swimtimer.data.SwimEntry
import com.akkaari.swimtimer.data.Swimmer
import com.akkaari.swimtimer.util.TimeFormat

/** null = compare both swimmers */
private val viewOptions: List<Swimmer?> = listOf(Swimmer.ARYAN, Swimmer.AKSHAT, null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    vm: SwimViewModel,
    contentPadding: PaddingValues,
    showMessage: (String) -> Unit,
) {
    var viewIdx by rememberSaveable { mutableStateOf(0) }
    var stroke by rememberSaveable { mutableStateOf(Stroke.FREESTYLE) }
    var toDelete by remember { mutableStateOf<SwimEntry?>(null) }
    val view = viewOptions[viewIdx]
    val swimmers = view?.let { listOf(it) } ?: Swimmer.entries
    val entries = vm.entries

    PullToRefreshBox(
        isRefreshing = vm.loading,
        onRefresh = { vm.refresh() },
        modifier = Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding()),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    viewOptions.forEachIndexed { i, opt ->
                        val c = opt?.color ?: Palette.Text
                        SegmentedButton(
                            selected = viewIdx == i,
                            onClick = { viewIdx = i },
                            shape = SegmentedButtonDefaults.itemShape(i, viewOptions.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = c.copy(alpha = 0.18f),
                                activeContentColor = c,
                                activeBorderColor = Palette.Line,
                                inactiveContainerColor = Palette.Card,
                                inactiveContentColor = Palette.Muted,
                                inactiveBorderColor = Palette.Line,
                            ),
                        ) { Text(opt?.label ?: "Compare") }
                    }
                }
            }

            vm.loadError?.let { err ->
                item {
                    SectionCard {
                        Text("Couldn't load data: $err", color = Palette.Red)
                        TextButton(onClick = { vm.refresh() }) { Text("Retry") }
                    }
                }
            }

            item { PersonalBests(entries, swimmers) }

            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Stroke.entries.forEach { s ->
                        FilterChip(
                            selected = stroke == s,
                            onClick = { stroke = s },
                            label = { Text(s.label) },
                            leadingIcon = { Dot(s.color, 8) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Palette.Card,
                                selectedContainerColor = s.color.copy(alpha = 0.18f),
                                selectedLabelColor = s.color,
                                labelColor = Palette.Muted,
                            ),
                        )
                    }
                }
            }

            item {
                SectionCard(title = "${stroke.label} progress", trailing = {
                    Text("↑ faster", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                }) {
                    val series = swimmers.map { sw ->
                        ChartSeries(
                            sw.label, sw.color,
                            entries.filter { it.swimmer == sw }.mapNotNull { e ->
                                e.time(stroke)?.let { ChartPoint(e.datetime.toEpochSecond(), it) }
                            },
                        )
                    }
                    ProgressChart(series)
                    if (swimmers.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        Legend(swimmers.map { it.label to it.color })
                    }
                }
            }

            items(swimmers) { sw -> StrokeStats(sw, stroke, entries.filter { it.swimmer == sw }) }

            item {
                Text(
                    "HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.Muted,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }

            val history = entries.filter { it.swimmer in swimmers }.sortedByDescending { it.datetime }
            if (history.isEmpty() && !vm.loading) {
                item {
                    SectionCard {
                        Text(
                            "No sessions yet. Add times on the Entry tab.",
                            color = Palette.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        )
                    }
                }
            }
            items(history, key = { it.id }) { e -> HistoryRow(e, entries) { toDelete = e } }
        }
    }

    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Palette.Card,
            title = { Text("Delete this session?") },
            text = { Text("${e.swimmer.label} · ${TimeFormat.date(e.datetime)} ${TimeFormat.time(e.datetime)}\nThis removes it for everyone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(e) { r -> showMessage(if (r.isSuccess) "Session deleted" else "Couldn't delete: ${r.exceptionOrNull()?.message}") }
                    toDelete = null
                }) { Text("Delete", color = Palette.Red) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PersonalBests(entries: List<SwimEntry>, swimmers: List<Swimmer>) {
    SectionCard(title = "Personal bests", trailing = {
        Icon(Icons.Rounded.EmojiEvents, null, tint = Palette.Amber, modifier = Modifier.size(16.dp))
    }) {
        if (swimmers.size > 1) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Spacer(Modifier.weight(1.2f))
                swimmers.forEach {
                    Text(it.label, color = it.color, style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
        }
        Stroke.entries.forEach { s ->
            val bests = swimmers.map { sw -> entries.filter { it.swimmer == sw }.mapNotNull { it.time(s) }.minOrNull() }
            val fastest = bests.filterNotNull().minOrNull()
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
                    Dot(s.color, 8)
                    Spacer(Modifier.width(8.dp))
                    Text(s.label, style = MaterialTheme.typography.bodyMedium)
                }
                bests.forEachIndexed { i, b ->
                    val lead = swimmers.size > 1 && b != null && b == fastest
                    Text(
                        TimeFormat.display(b),
                        style = TimeStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                        color = if (b == null) Palette.Muted else if (lead) swimmers[i].color else Palette.Text,
                        fontWeight = if (lead) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StrokeStats(swimmer: Swimmer, stroke: Stroke, entries: List<SwimEntry>) {
    val times = entries.sortedBy { it.datetime }.mapNotNull { it.time(stroke) }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(swimmer.label, swimmer.color, 30)
            Spacer(Modifier.width(10.dp))
            Text("${swimmer.label} · ${stroke.label}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${times.size} swims", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val last = times.lastOrNull()
            val prev = times.dropLast(1).lastOrNull()
            val first = times.firstOrNull()
            StatTile("Best", TimeFormat.display(times.minOrNull()), null, Modifier.weight(1f))
            StatTile("Latest", TimeFormat.display(last),
                if (last != null && prev != null) last - prev else null, Modifier.weight(1f))
            StatTile("Since first", if (last != null && first != null && times.size > 1) TimeFormat.delta(last - first) else "–",
                if (last != null && first != null && times.size > 1) last - first else null, Modifier.weight(1f), showDelta = false,
                tint = if (last != null && first != null && times.size > 1) deltaColor(last - first) else null)
        }
    }
}

private fun deltaColor(d: Double): Color = when {
    d < 0 -> Palette.Green
    d > 0 -> Palette.Red
    else -> Palette.Muted
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    delta: Double?,
    modifier: Modifier = Modifier,
    showDelta: Boolean = true,
    tint: Color? = null,
) {
    Surface(modifier, shape = RoundedCornerShape(14.dp), color = Palette.CardHigh) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = TimeStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize), color = tint ?: Palette.Text, maxLines = 1)
            if (showDelta && delta != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (delta <= 0) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp, null,
                        tint = deltaColor(delta), modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(TimeFormat.delta(delta), style = MaterialTheme.typography.labelSmall, color = deltaColor(delta))
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(e: SwimEntry, all: List<SwimEntry>, onDelete: () -> Unit) {
    // Which strokes in this entry were a PB at the time they were swum
    val earlier = all.filter { it.swimmer == e.swimmer && it.datetime < e.datetime }
    Surface(shape = CardShape, color = Palette.Card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(e.swimmer.label, e.swimmer.color, 30)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.swimmer.label, style = MaterialTheme.typography.titleSmall)
                    Text("${TimeFormat.date(e.datetime)} · ${TimeFormat.time(e.datetime)}",
                        style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Palette.Muted) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.padding(end = 12.dp)) {
                Stroke.entries.forEach { s ->
                    val t = e.time(s)
                    val prevBest = earlier.mapNotNull { it.time(s) }.minOrNull()
                    val isPb = t != null && prevBest != null && t < prevBest
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.short, style = MaterialTheme.typography.labelSmall, color = s.color)
                        Spacer(Modifier.height(2.dp))
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                TimeFormat.display(t),
                                style = TimeStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
                                color = if (t == null) Palette.Muted else if (isPb) Palette.Amber else Palette.Text,
                            )
                        }
                        if (isPb) Text("PB", style = MaterialTheme.typography.labelSmall, color = Palette.Amber)
                    }
                }
            }
            e.notes?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
            }
        }
    }
}

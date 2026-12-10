package com.akkaari.swimtimer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.akkaari.swimtimer.SwimViewModel
import com.akkaari.swimtimer.data.NewEntry
import com.akkaari.swimtimer.data.Stroke
import com.akkaari.swimtimer.data.Swimmer
import com.akkaari.swimtimer.util.TimeFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    vm: SwimViewModel,
    contentPadding: PaddingValues,
    showMessage: (String) -> Unit,
) {
    var swimmer by rememberSaveable { mutableStateOf(Swimmer.DEFAULT) }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var time by rememberSaveable { mutableStateOf(LocalTime.now().withSecond(0).withNano(0)) }
    var timeEdited by rememberSaveable { mutableStateOf(false) }
    val digits = remember { mutableStateMapOf<Stroke, String>() }
    var notes by rememberSaveable { mutableStateOf("") }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    val parsed = Stroke.entries.associateWith { TimeFormat.digitsToSeconds(digits[it].orEmpty()) }
    val anyInvalid = parsed.values.any { it != null && it.isNaN() }
    val validTimes = parsed.filterValues { it != null && !it.isNaN() }.mapValues { it.value!! }
    val canSave = validTimes.isNotEmpty() && !anyInvalid && !vm.saving

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Swimmer + date/time
        SectionCard(title = "Session") {
            SwimmerDropdown(swimmer) { swimmer = it }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickerTile(
                    icon = Icons.Rounded.CalendarMonth,
                    label = "Date",
                    value = if (date == LocalDate.now()) "Today"
                    else date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)),
                    modifier = Modifier.weight(1.3f),
                ) { showDate = true }
                PickerTile(
                    icon = Icons.Rounded.Schedule,
                    label = "Time",
                    value = time.format(DateTimeFormatter.ofPattern("HH:mm")),
                    modifier = Modifier.weight(1f),
                ) { showTime = true }
            }
        }

        SectionCard(title = "Times", trailing = {
            Text("m:ss.hh · type digits", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
        }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Stroke.entries.forEachIndexed { i, stroke ->
                    StrokeInput(
                        stroke = stroke,
                        digits = digits[stroke].orEmpty(),
                        invalid = parsed[stroke]?.isNaN() == true,
                        pb = vm.personalBest(swimmer, stroke),
                        last = i == Stroke.entries.lastIndex,
                        onDigits = { digits[stroke] = it },
                        onDone = { focus.clearFocus() },
                    )
                }
            }
        }

        SectionCard(title = "Notes (optional)") {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(200) },
                placeholder = { Text("e.g. 25 m pool, training set, meet…") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                colors = fieldColors(),
                maxLines = 3,
            )
        }

        Button(
            onClick = {
                focus.clearFocus()
                val dt = LocalDateTime.of(date, if (timeEdited || date != LocalDate.now()) time else LocalTime.now())
                    .atZone(ZoneId.systemDefault()).toOffsetDateTime()
                vm.save(NewEntry(swimmer, validTimes, dt, notes.trim().ifBlank { null })) { r ->
                    r.onSuccess { pbs ->
                        digits.clear(); notes = ""
                        showMessage(
                            if (pbs.isEmpty()) "Saved for ${swimmer.label}"
                            else "🏆 New PB for ${swimmer.label}: ${pbs.joinToString { it.label }}"
                        )
                    }.onFailure { showMessage("Couldn't save: ${it.message}") }
                }
            },
            enabled = canSave,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = swimmer.color, contentColor = Palette.Bg),
        ) {
            if (vm.saving) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Palette.Bg)
            } else {
                Icon(Icons.Rounded.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("Save ${swimmer.label}'s times", style = MaterialTheme.typography.titleMedium)
            }
        }
        if (anyInvalid) {
            Text("Seconds must be below 60 when minutes are entered.", color = Palette.Red, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis <= LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
            colors = DatePickerDefaults.colors(containerColor = Palette.Card),
        ) {
            DatePicker(state = state, colors = DatePickerDefaults.colors(containerColor = Palette.Card))
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            containerColor = Palette.Card,
            title = { Text("Session time") },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(clockDialColor = Palette.CardHigh),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(state.hour, state.minute); timeEdited = true; showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwimmerDropdown(selected: Swimmer, onSelect: (Swimmer) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Swimmer") },
            leadingIcon = { Avatar(selected.label, selected.color, 28) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors(),
            textStyle = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable, true),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Palette.CardHigh,
        ) {
            Swimmer.entries.forEach { s ->
                DropdownMenuItem(
                    text = { Text(s.label, style = MaterialTheme.typography.titleMedium) },
                    leadingIcon = { Avatar(s.label, s.color, 28) },
                    trailingIcon = { if (s == selected) Icon(Icons.Rounded.Check, null, tint = s.color) },
                    onClick = { onSelect(s); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun PickerTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Palette.CardHigh,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Palette.Aqua, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun StrokeInput(
    stroke: Stroke,
    digits: String,
    invalid: Boolean,
    pb: Double?,
    last: Boolean,
    onDigits: (String) -> Unit,
    onDone: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(stroke.color)
                Spacer(Modifier.width(8.dp))
                Text(stroke.label, style = MaterialTheme.typography.titleSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 18.dp, top = 2.dp)) {
                if (pb != null) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = Palette.Amber, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PB ${TimeFormat.display(pb)}", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                } else {
                    Text("No PB yet", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                }
            }
        }
        OutlinedTextField(
            value = digits,
            onValueChange = { v -> onDigits(v.filter(Char::isDigit).trimStart('0').take(TimeFormat.MAX_DIGITS)) },
            visualTransformation = TimeDigitsTransformation,
            placeholder = { Text("0.00", style = TimeStyle, color = Palette.Line) },
            textStyle = TimeStyle.copy(color = if (invalid) Palette.Red else Palette.Text),
            singleLine = true,
            isError = invalid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = if (last) ImeAction.Done else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            trailingIcon = if (digits.isNotEmpty()) {
                { IconButton(onClick = { onDigits("") }) { Icon(Icons.Rounded.Close, "Clear", tint = Palette.Muted) } }
            } else null,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors(stroke.color),
            modifier = Modifier.width(170.dp),
        )
    }
}

@Composable
fun fieldColors(accent: androidx.compose.ui.graphics.Color = Palette.Aqua) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = Palette.Line,
    focusedContainerColor = Palette.CardHigh,
    unfocusedContainerColor = Palette.CardHigh,
    cursorColor = accent,
    focusedLabelColor = accent,
)

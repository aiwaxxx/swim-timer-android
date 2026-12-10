package com.akkaari.swimtimer.data

import java.time.OffsetDateTime

enum class Swimmer(val label: String) {
    ARYAN("Aryan"),
    AKSHAT("Akshat");

    companion object {
        val DEFAULT = ARYAN
        fun from(name: String) = entries.firstOrNull { it.label.equals(name, ignoreCase = true) }
    }
}

enum class Stroke(val column: String, val label: String, val short: String) {
    FREESTYLE("freestyle", "Freestyle", "FR"),
    BACKSTROKE("backstroke", "Backstroke", "BK"),
    BREASTSTROKE("breaststroke", "Breaststroke", "BR"),
    BUTTERFLY("butterfly", "Butterfly", "FLY"),
}

data class SwimEntry(
    val id: Long,
    val swimmer: Swimmer,
    val times: Map<Stroke, Double>,
    val datetime: OffsetDateTime,
    val notes: String?,
) {
    fun time(stroke: Stroke): Double? = times[stroke]
}

data class NewEntry(
    val swimmer: Swimmer,
    val times: Map<Stroke, Double>,
    val datetime: OffsetDateTime,
    val notes: String?,
)

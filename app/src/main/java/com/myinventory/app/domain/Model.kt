package com.myinventory.app.domain

import java.time.DayOfWeek
import java.time.LocalDate

enum class Status(val label: String, val meaning: String) {
    ENOUGH("Enough", "Enough for your next meal prep"),
    LOW("Low", "Less than one batch remaining"),
    OUT("Out", "Completely finished"),
    USE_FIRST("Use first", "Needs to be consumed soon"),
}

enum class Location(val label: String) {
    FRIDGE("Fridge"),
    PANTRY("Pantry"),
    FREEZER("Freezer"),
    SPICE_RACK("Spice rack"),
}

data class Item(
    val id: Long = 0,
    val name: String,
    val location: Location,
    val status: Status = Status.ENOUGH,
    val checkDate: LocalDate? = null,
    val updatedAt: Long = 0,
    /** Optional free-text amount left, e.g. "500 g" or "2 packets". Cleared when marked Out or bought. */
    val quantity: String? = null,
)

data class Reminder(
    val id: Long = 0,
    val label: String,
    val days: Set<DayOfWeek>,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
)

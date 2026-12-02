package com.pim.wspolnemieszkanie.domain.model

import java.time.LocalDate

enum class ChoreFrequency {
    DAILY,
    WEEKLY,
    MONTHLY;

    fun nextDate(from: LocalDate): LocalDate = when (this) {
        DAILY -> from.plusDays(1)
        WEEKLY -> from.plusWeeks(1)
        MONTHLY -> from.plusMonths(1)
    }

    companion object {
        fun fromName(name: String): ChoreFrequency =
            entries.firstOrNull { it.name == name } ?: WEEKLY
    }
}

data class Chore(
    val id: String,
    val name: String,
    val frequency: ChoreFrequency,
    val assignedTo: String,
    val nextDue: LocalDate,
    val addedBy: String,
)

data class NewChore(
    val name: String,
    val frequency: ChoreFrequency,
    val assignedTo: String,
    val nextDue: LocalDate,
    val addedBy: String,
)

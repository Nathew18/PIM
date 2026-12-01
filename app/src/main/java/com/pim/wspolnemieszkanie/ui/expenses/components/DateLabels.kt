package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pim.wspolnemieszkanie.R
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val polish: Locale = Locale.forLanguageTag("pl")
private val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", polish)
private val dayFormatter = DateTimeFormatter.ofPattern("d MMM", polish)

internal fun monthLabel(month: YearMonth): String =
    month.format(monthFormatter).replaceFirstChar { it.titlecase(polish) }

// Świeżo dodany wydatek nie ma jeszcze daty z serwera.
@Composable
internal fun dayLabel(instant: Instant?): String =
    instant?.atZone(ZoneId.systemDefault())?.format(dayFormatter) ?: stringResource(R.string.expenses_now)

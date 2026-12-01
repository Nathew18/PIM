package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.ui.expenses.icon
import com.pim.wspolnemieszkanie.ui.expenses.labelRes
import java.time.YearMonth

// total = null, gdy po filtrach nie ma żadnego wydatku.
@Composable
fun HistoryHeader(
    monthFilter: YearMonth?,
    availableMonths: List<YearMonth>,
    onMonthSelected: (YearMonth?) -> Unit,
    categoryFilter: ExpenseCategory?,
    onCategorySelected: (ExpenseCategory?) -> Unit,
    total: Long?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.expenses_history), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            MonthFilterButton(monthFilter, availableMonths, onMonthSelected)
        }

        CategoryFilterChips(categoryFilter, onCategorySelected)

        if (total != null) {
            Text(
                stringResource(R.string.expenses_total, Money.format(total)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthFilterButton(
    selected: YearMonth?,
    months: List<YearMonth>,
    onSelected: (YearMonth?) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    fun select(month: YearMonth?) {
        onSelected(month)
        menuOpen = false
    }

    Box {
        OutlinedButton(onClick = { menuOpen = true }) {
            Text((selected?.let { monthLabel(it) } ?: stringResource(R.string.expenses_all_months)) + " ▾")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.expenses_all_months)) }, onClick = { select(null) })
            months.forEach { month ->
                DropdownMenuItem(text = { Text(monthLabel(month)) }, onClick = { select(month) })
            }
        }
    }
}

@Composable
private fun CategoryFilterChips(selected: ExpenseCategory?, onSelected: (ExpenseCategory?) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelected(null) },
            label = { Text(stringResource(R.string.expenses_all_categories)) },
        )
        ExpenseCategory.entries.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelected(if (selected == category) null else category) },
                label = { Text("${category.icon} ${stringResource(category.labelRes)}") },
            )
        }
    }
}

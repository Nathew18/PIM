package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.ui.expenses.icon
import com.pim.wspolnemieszkanie.ui.expenses.label

// Usunąć może tylko osoba, która dodała wydatek (canDelete).
@Composable
fun ExpenseDetailsDialog(
    expense: Expense,
    canDelete: Boolean,
    displayName: (String) -> String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(expense.description) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${expense.category.icon} ${expense.category.label} · ${dayLabel(expense.date)}")
                Text("Kwota: ${Money.format(expense.amount)}", fontWeight = FontWeight.SemiBold)
                Text("Zapłacił(a): ${displayName(expense.paidBy)}")
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Podział", style = MaterialTheme.typography.titleSmall)
                expense.shares.forEach { (uid, share) ->
                    Row {
                        Text(displayName(uid), modifier = Modifier.weight(1f))
                        Text(Money.format(share))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Zamknij") } },
        dismissButton = {
            if (canDelete) {
                TextButton(onClick = {
                    onDelete()
                    onDismiss()
                }) { Text("Usuń", color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

@Composable
fun SettleDebtDialog(
    debt: Debt,
    displayName: (String) -> String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Oznaczyć jako spłacone?") },
        text = {
            Text(
                "${displayName(debt.from)} → ${displayName(debt.to)}: " +
                    "${Money.format(debt.amount)}.\nZrób to dopiero, gdy pieniądze faktycznie zostały oddane."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text("Spłacone") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

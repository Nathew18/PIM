package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.BalanceCalculator
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.ui.expenses.icon
import com.pim.wspolnemieszkanie.ui.expenses.labelRes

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
                Text("${expense.category.icon} ${stringResource(expense.category.labelRes)} · ${dayLabel(expense.date)}")
                Text(stringResource(R.string.expense_details_amount, Money.format(expense.amount)), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.expense_details_paid_by, displayName(expense.paidBy)))
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(stringResource(R.string.expense_details_split), style = MaterialTheme.typography.titleSmall)
                expense.shares.forEach { (uid, share) ->
                    Row {
                        Text(displayName(uid), modifier = Modifier.weight(1f))
                        Text(Money.format(share))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
        dismissButton = {
            if (canDelete) {
                TextButton(onClick = {
                    onDelete()
                    onDismiss()
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

// onConfirm zwraca false przy błędzie walidacji, wtedy dialog zostaje otwarty.
@Composable
fun PayDebtDialog(
    debts: List<Debt>,
    displayName: (String) -> String,
    @StringRes error: Int?,
    onAmountChange: () -> Unit,
    onConfirm: (amountText: String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val owed = debts.sumOf { it.amount }
    var amountText by rememberSaveable { mutableStateOf(Money.format(owed).removeSuffix(" zł")) }
    val allocation = BalanceCalculator.allocatePayment(debts, Money.parse(amountText) ?: 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.payment_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        onAmountChange()
                    },
                    label = { Text(stringResource(R.string.payment_amount)) },
                    supportingText = {
                        Text(stringResource(error ?: R.string.payment_owed, Money.format(owed)))
                    },
                    isError = error != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                allocation.forEach { debt ->
                    Row {
                        Text(
                            stringResource(R.string.debt_transfer, displayName(debt.from), displayName(debt.to)),
                            modifier = Modifier.weight(1f),
                        )
                        Text(Money.format(debt.amount))
                    }
                }
                Text(stringResource(R.string.payment_hint), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (onConfirm(amountText)) onDismiss() }) {
                Text(stringResource(R.string.payment_action))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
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
        title = { Text(stringResource(R.string.debt_settle_title)) },
        text = {
            Text(
                stringResource(
                    R.string.debt_settle_message,
                    displayName(debt.from),
                    displayName(debt.to),
                    Money.format(debt.amount),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(stringResource(R.string.debt_settle)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

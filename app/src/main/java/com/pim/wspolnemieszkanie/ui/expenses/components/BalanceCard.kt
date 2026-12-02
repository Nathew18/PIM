package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Debt

@Composable
fun BalanceCard(
    myBalance: Long,
    debts: List<Debt>,
    currentUserId: String,
    displayName: (String) -> String,
    onSettle: (Debt) -> Unit,
    onPay: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.balance_title), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        myBalance > 0 -> stringResource(R.string.balance_owed_to_you, Money.format(myBalance))
                        myBalance < 0 -> stringResource(R.string.balance_you_owe, Money.format(-myBalance))
                        else -> stringResource(R.string.balance_settled)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        myBalance < 0 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.weight(1f),
                )
                if (myBalance < 0) {
                    Button(onClick = onPay, modifier = Modifier.padding(start = 8.dp)) {
                        Text(stringResource(R.string.payment_action))
                    }
                }
            }

            if (debts.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(stringResource(R.string.balance_debts), style = MaterialTheme.typography.titleSmall)
                debts.forEach { debt ->
                    DebtRow(
                        debt = debt,
                        displayName = displayName,
                        // Dłużnik ma przycisk „Spłać” przy saldzie, tu otrzymanie pieniędzy potwierdza wierzyciel.
                        canSettle = debt.to == currentUserId,
                        onSettle = { onSettle(debt) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DebtRow(debt: Debt, displayName: (String) -> String, canSettle: Boolean, onSettle: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.debt_transfer, displayName(debt.from), displayName(debt.to)),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(Money.format(debt.amount), fontWeight = FontWeight.SemiBold)
        if (canSettle) {
            TextButton(onClick = onSettle) { Text(stringResource(R.string.debt_settle)) }
        }
    }
}

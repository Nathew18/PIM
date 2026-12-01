package com.pim.wspolnemieszkanie.ui.expenses.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.Settlement
import com.pim.wspolnemieszkanie.ui.expenses.icon

@Composable
fun ExpenseRow(expense: Expense, myShare: Long?, paidByName: String, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(expense.category.icon, style = MaterialTheme.typography.titleLarge)
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(expense.description, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.expenses_paid_by_line, dayLabel(expense.date), paidByName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Money.format(expense.amount), fontWeight = FontWeight.Bold)
                if (myShare != null) {
                    Text(
                        stringResource(R.string.expenses_my_share, Money.format(myShare)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun SettlementRow(settlement: Settlement, displayName: (String) -> String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(
                R.string.expenses_settlement_line,
                displayName(settlement.from),
                displayName(settlement.to),
                dayLabel(settlement.date),
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(Money.format(settlement.amount), style = MaterialTheme.typography.bodyMedium)
    }
}

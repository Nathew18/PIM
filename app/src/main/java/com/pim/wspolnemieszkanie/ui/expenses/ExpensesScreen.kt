package com.pim.wspolnemieszkanie.ui.expenses

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.ui.addexpense.AddExpenseActivity
import com.pim.wspolnemieszkanie.ui.addexpense.AddExpenseRequest
import com.pim.wspolnemieszkanie.ui.components.LoadErrorMessage
import com.pim.wspolnemieszkanie.ui.components.PlaceholderScreen
import com.pim.wspolnemieszkanie.ui.components.rememberDisplayName
import com.pim.wspolnemieszkanie.ui.expenses.components.BalanceCard
import com.pim.wspolnemieszkanie.ui.expenses.components.ExpenseDetailsDialog
import com.pim.wspolnemieszkanie.ui.expenses.components.ExpenseRow
import com.pim.wspolnemieszkanie.ui.expenses.components.HistoryHeader
import com.pim.wspolnemieszkanie.ui.expenses.components.PayDebtDialog
import com.pim.wspolnemieszkanie.ui.expenses.components.SettleDebtDialog
import com.pim.wspolnemieszkanie.ui.expenses.components.SettlementRow
import kotlinx.coroutines.launch

@Composable
fun ExpensesScreen(flat: Flat?, viewModel: ExpensesViewModel) {
    if (flat == null) {
        PlaceholderScreen(stringResource(R.string.no_flat_title_expenses), stringResource(R.string.no_flat_description))
        return
    }
    LaunchedEffect(flat) { viewModel.bind(flat) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val addExpense = rememberLauncherForActivityResult(AddExpenseActivity.Contract()) { added ->
        if (added != null) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.expenses_added, added.description, Money.format(added.amount)),
                )
            }
        }
    }

    var selectedExpense by remember { mutableStateOf<Expense?>(null) }
    var debtToSettle by remember { mutableStateOf<Debt?>(null) }
    var showPayDialog by rememberSaveable { mutableStateOf(false) }
    val displayName = rememberDisplayName(viewModel.currentUserId, viewModel.memberIds, viewModel.memberNames)

    Box(Modifier.fillMaxSize()) {
        if (viewModel.isLoading) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            ExpensesList(
                viewModel = viewModel,
                displayName = displayName,
                onExpenseClick = { selectedExpense = it },
                onSettle = { debtToSettle = it },
                onPay = { showPayDialog = true },
            )
        }

        ExtendedFloatingActionButton(
            onClick = { addExpense.launch(AddExpenseRequest(flat)) },
            icon = { Text("+", style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.expenses_add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp),
        )
    }

    selectedExpense?.let { expense ->
        ExpenseDetailsDialog(
            expense = expense,
            canDelete = expense.createdBy == viewModel.currentUserId,
            displayName = displayName,
            onDelete = { viewModel.deleteExpense(expense) },
            onDismiss = { selectedExpense = null },
        )
    }

    debtToSettle?.let { debt ->
        SettleDebtDialog(
            debt = debt,
            displayName = displayName,
            onConfirm = { viewModel.settle(debt) },
            onDismiss = { debtToSettle = null },
        )
    }

    if (showPayDialog) {
        PayDebtDialog(
            debts = viewModel.myDebts,
            displayName = displayName,
            error = viewModel.paymentError,
            onAmountChange = viewModel::clearPaymentError,
            onConfirm = viewModel::payDebt,
            onDismiss = {
                showPayDialog = false
                viewModel.clearPaymentError()
            },
        )
    }
}

@Composable
private fun ExpensesList(
    viewModel: ExpensesViewModel,
    displayName: (String) -> String,
    onExpenseClick: (Expense) -> Unit,
    onSettle: (Debt) -> Unit,
    onPay: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        viewModel.loadError?.let { message ->
            item { LoadErrorMessage(message, onRetry = viewModel::retry) }
        }

        item {
            BalanceCard(
                myBalance = viewModel.myBalance,
                debts = viewModel.debts,
                currentUserId = viewModel.currentUserId,
                displayName = displayName,
                onSettle = onSettle,
                onPay = onPay,
            )
        }

        viewModel.errorMessage?.let { message ->
            item {
                Text(
                    stringResource(message),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.clickable { viewModel.clearError() },
                )
            }
        }

        val filtered = viewModel.filteredExpenses
        item {
            HistoryHeader(
                monthFilter = viewModel.monthFilter,
                availableMonths = viewModel.availableMonths,
                onMonthSelected = { viewModel.monthFilter = it },
                categoryFilter = viewModel.categoryFilter,
                onCategorySelected = { viewModel.categoryFilter = it },
                total = filtered.takeIf { it.isNotEmpty() }?.sumOf { it.amount },
            )
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    stringResource(
                        if (viewModel.expenses.isEmpty()) R.string.expenses_empty else R.string.expenses_empty_filtered,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(filtered, key = { it.id }) { expense ->
            ExpenseRow(
                expense = expense,
                myShare = expense.shares[viewModel.currentUserId],
                paidByName = displayName(expense.paidBy),
                isSettled = expense.id in viewModel.settledExpenseIds,
                onClick = { onExpenseClick(expense) },
            )
        }

        if (viewModel.settlements.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.expenses_settlements),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(viewModel.settlements.take(10), key = { "s-" + it.id }) { settlement ->
                SettlementRow(settlement, displayName = displayName)
            }
        }
    }
}

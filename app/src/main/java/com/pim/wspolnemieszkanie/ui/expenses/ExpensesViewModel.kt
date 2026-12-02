package com.pim.wspolnemieszkanie.ui.expenses

import androidx.annotation.StringRes
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.ExpenseRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirestoreExpenseRepository
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.domain.BalanceCalculator
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.model.Settlement
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ExpensesViewModel(
    private val repository: ExpenseRepository = FirestoreExpenseRepository(),
    private val auth: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {

    private var flat: Flat? = null
    private val flatId: String? get() = flat?.id
    private var observeJob: Job? = null

    // Blokuje drugą spłatę, zanim lokalny zapis wróci w obserwowanej liście i przeliczy długi.
    private var isSettling = false

    var expenses by mutableStateOf<List<Expense>>(emptyList())
        private set
    var settlements by mutableStateOf<List<Settlement>>(emptyList())
        private set
    var memberIds by mutableStateOf<List<String>>(emptyList())
        private set
    var memberNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    var isLoading by mutableStateOf(true)
        private set
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    var paymentError by mutableStateOf<Int?>(null)
        private set

    // Po błędzie Firestore zamyka nasłuch, więc dane wracają dopiero po retry().
    var loadError by mutableStateOf<Int?>(null)
        private set

    // null = bez filtra.
    var monthFilter by mutableStateOf<YearMonth?>(null)
    var categoryFilter by mutableStateOf<ExpenseCategory?>(null)

    val currentUserId: String get() = auth.currentUserId.orEmpty()

    val balances by derivedStateOf { BalanceCalculator.netBalances(expenses, settlements) }

    val debts: List<Debt> by derivedStateOf { BalanceCalculator.simplifyDebts(balances) }

    val myDebts: List<Debt> get() = debts.filter { it.from == currentUserId }

    val settledExpenseIds: Set<String> by derivedStateOf {
        BalanceCalculator.settledExpenseIds(expenses, balances, currentUserId)
    }

    val myBalance: Long get() = balances[currentUserId] ?: 0L

    val filteredExpenses: List<Expense> by derivedStateOf {
        expenses.filter { expense ->
            (monthFilter == null || expense.yearMonth() == monthFilter) &&
                (categoryFilter == null || expense.category == categoryFilter)
        }
    }

    val availableMonths: List<YearMonth> by derivedStateOf {
        expenses.mapNotNull { it.yearMonth() }.distinct().sortedDescending()
    }

    fun bind(flat: Flat) {
        memberIds = flat.memberIds
        memberNames = flat.memberNames
        val isSameFlat = flat.id == flatId
        this.flat = flat
        if (isSameFlat) return

        observeJob?.cancel()
        expenses = emptyList()
        settlements = emptyList()
        isSettling = false
        isLoading = true
        errorMessage = null
        loadError = null
        observeJob = viewModelScope.launch {
            launch {
                repository.observeExpenses(flat.id)
                    .catch {
                        isLoading = false
                        loadError = R.string.expenses_error_load
                    }
                    .collect {
                        expenses = it
                        isLoading = false
                    }
            }
            launch {
                repository.observeSettlements(flat.id)
                    .catch { loadError = R.string.expenses_error_load_settlements }
                    .collect {
                        settlements = it
                        isSettling = false
                    }
            }
        }
    }

    fun unbind() {
        isSettling = false
        observeJob?.cancel()
        observeJob = null
        flat = null
        expenses = emptyList()
        settlements = emptyList()
    }

    fun retry() {
        val current = flat ?: return
        flat = null
        bind(current)
    }

    fun deleteExpense(expense: Expense) {
        val flatId = flatId ?: return
        viewModelScope.launch {
            when (repository.deleteExpense(flatId, expense.id)) {
                is OperationResult.Success -> Unit
                is OperationResult.Error -> errorMessage = R.string.expenses_error_delete
            }
        }
    }

    // Dialog pokazuje dług z chwili otwarcia, a w międzyczasie ktoś mógł go już spłacić.
    fun settle(debt: Debt) {
        val flatId = flatId ?: return
        if (isSettling) return
        val current = debts.firstOrNull { it.from == debt.from && it.to == debt.to } ?: return
        saveSettlements(flatId, listOf(debt.copy(amount = minOf(debt.amount, current.amount))))
    }

    // false = błąd walidacji, dialog zostaje otwarty.
    fun payDebt(amountText: String): Boolean {
        val flatId = flatId ?: return false
        if (isSettling) return false
        val amount = Money.parse(amountText)
        paymentError = when {
            amount == null || amount <= 0 -> R.string.payment_error_amount
            amount > myDebts.sumOf { it.amount } -> R.string.payment_error_too_much
            else -> null
        }
        if (paymentError != null || amount == null) return false

        saveSettlements(flatId, BalanceCalculator.allocatePayment(myDebts, amount))
        return true
    }

    fun clearPaymentError() {
        paymentError = null
    }

    private fun saveSettlements(flatId: String, settled: List<Debt>) {
        isSettling = true
        viewModelScope.launch {
            when (repository.addSettlements(flatId, settled, currentUserId)) {
                is OperationResult.Success -> Unit
                is OperationResult.Error -> {
                    isSettling = false
                    errorMessage = R.string.expenses_error_settle
                }
            }
        }
    }

    fun clearError() {
        errorMessage = null
    }
}

private fun Expense.yearMonth(): YearMonth? =
    date?.atZone(ZoneId.systemDefault())?.let { YearMonth.from(it) }

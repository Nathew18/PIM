package com.pim.wspolnemieszkanie.ui.addexpense

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.ExpenseRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirestoreExpenseRepository
import com.pim.wspolnemieszkanie.domain.BalanceCalculator
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.domain.model.NewExpense
import com.pim.wspolnemieszkanie.ui.expenses.label
import kotlinx.coroutines.launch

class AddExpenseViewModel(
    private val repository: ExpenseRepository = FirestoreExpenseRepository(),
    private val auth: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {

    var errorMessage by mutableStateOf<String?>(null)
        private set

    // Aktywność zamyka się z opóźnieniem, więc szybkie drugie kliknięcie dodałoby wydatek drugi raz.
    var isSaved by mutableStateOf(false)
        private set

    val currentUserId: String
        get() = auth.currentUserId.orEmpty()

    fun clearError() {
        errorMessage = null
    }

    // null = błąd walidacji, formularz zostaje otwarty.
    fun save(
        flatId: String,
        memberIds: List<String>,
        amountText: String,
        description: String,
        category: ExpenseCategory,
        paidBy: String,
        participants: List<String>,
    ): AddedExpense? {
        if (isSaved) return null
        val amount = Money.parse(amountText)
        errorMessage = when {
            amount == null || amount <= 0 -> "Podaj poprawną kwotę, np. 12,50"
            amount > Money.MAX_AMOUNT -> "Kwota jest za duża"
            paidBy.isBlank() -> "Wybierz, kto zapłacił"
            participants.isEmpty() -> "Wybierz co najmniej jedną osobę do podziału"
            else -> null
        }
        if (errorMessage != null || amount == null) return null

        // Kolejność jak w mieszkaniu, żeby reszta groszy trafiała zawsze do tych samych osób.
        val ordered = participants.sortedBy { memberIds.indexOf(it) }
        val finalDescription = description.trim().ifBlank { category.label }
        val expense = NewExpense(
            amount = amount,
            description = finalDescription,
            category = category,
            paidBy = paidBy,
            shares = BalanceCalculator.splitEqually(amount, ordered),
            createdBy = currentUserId,
        )
        // Nie czekamy na serwer: Firestore pokazuje wydatek od razu, także offline. Zamknięcie ekranu
        // anuluje tylko czekanie na wynik, a sam zapis Firestore i tak dokończy w tle.
        viewModelScope.launch { repository.addExpense(flatId, expense) }
        isSaved = true
        return AddedExpense(finalDescription, amount)
    }
}

package com.pim.wspolnemieszkanie.ui.expenses

import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.fakes.FakeAuthRepository
import com.pim.wspolnemieszkanie.fakes.FakeExpenseRepository
import com.pim.wspolnemieszkanie.fakes.MainDispatcherRule
import com.pim.wspolnemieszkanie.fakes.testFlat
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ExpensesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeExpenseRepository()
    private val viewModel = ExpensesViewModel(repository, FakeAuthRepository())

    private fun expense(id: String, day: Long, paidBy: String, vararg shares: Pair<String, Long>) = Expense(
        id = id,
        amount = shares.sumOf { it.second },
        paidBy = paidBy,
        shares = mapOf(*shares),
        date = Instant.ofEpochSecond(day * 86_400),
    )

    // Jestem winien 30 zł osobie a (starszy wydatek) i 20 zł osobie b (nowszy).
    @Before
    fun setUp() {
        repository.expenses.value = listOf(
            expense("new", 2, "b", "me" to 2000L, "b" to 2000L),
            expense("old", 1, "a", "me" to 3000L, "a" to 3000L),
        )
        viewModel.bind(testFlat())
    }

    @Test
    fun shouldSettleEveryCreditor_whenWholeDebtIsPaid() {
        // when
        val paid = viewModel.payDebt("50,00")

        // then
        assertTrue(paid)
        assertEquals(mapOf("a" to 3000L, "b" to 2000L), repository.settlements.value.associate { it.to to it.amount })
        assertEquals(0L, viewModel.myBalance)
        assertEquals(setOf("old", "new"), viewModel.settledExpenseIds)
    }

    @Test
    fun shouldMarkOnlyOldestExpense_whenDebtIsPaidPartially() {
        // when
        viewModel.payDebt("35")

        // then
        assertEquals(-1500L, viewModel.myBalance)
        assertEquals(setOf("old"), viewModel.settledExpenseIds)
    }

    @Test
    fun shouldRejectPayment_whenAmountExceedsDebt() {
        // when
        val paid = viewModel.payDebt("50,01")

        // then
        assertFalse(paid)
        assertTrue(repository.settlements.value.isEmpty())
        assertEquals(R.string.payment_error_too_much, viewModel.paymentError)
    }

    @Test
    fun shouldRejectPayment_whenAmountIsNotPositive() {
        // when
        val paid = viewModel.payDebt("0")

        // then
        assertFalse(paid)
        assertEquals(R.string.payment_error_amount, viewModel.paymentError)
    }

    @Test
    fun shouldNotMarkExpenseAsSettled_whenOtherPersonStillOwesMe() {
        // given
        repository.expenses.value = listOf(expense("mine", 1, "me", "me" to 1000L, "a" to 1000L, "b" to 1000L))

        // when
        viewModel.settle(viewModel.debts.first { it.from == "a" })
        val afterFirst = viewModel.settledExpenseIds
        viewModel.settle(viewModel.debts.first { it.from == "b" })

        // then
        assertTrue(afterFirst.isEmpty())
        assertEquals(setOf("mine"), viewModel.settledExpenseIds)
    }
}

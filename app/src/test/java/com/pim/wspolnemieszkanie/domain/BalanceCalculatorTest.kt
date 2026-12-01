package com.pim.wspolnemieszkanie.domain

import com.pim.wspolnemieszkanie.domain.model.Debt
import com.pim.wspolnemieszkanie.domain.model.Expense
import com.pim.wspolnemieszkanie.domain.model.Settlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceCalculatorTest {

    private fun expense(amount: Long, paidBy: String, vararg people: String) = Expense(
        amount = amount,
        paidBy = paidBy,
        shares = BalanceCalculator.splitEqually(amount, people.toList()),
    )

    // --- splitEqually (FR6) ---

    @Test
    fun shouldSplitEvenly_whenAmountDividesWithoutRemainder() {
        // when
        val shares = BalanceCalculator.splitEqually(10000, listOf("a", "b"))

        // then
        assertEquals(mapOf("a" to 5000L, "b" to 5000L), shares)
    }

    @Test
    fun shouldGiveRemainderToFirstPeople_whenAmountDoesNotDivideEvenly() {
        // when
        val shares = BalanceCalculator.splitEqually(10000, listOf("a", "b", "c"))

        // then
        assertEquals(mapOf("a" to 3334L, "b" to 3333L, "c" to 3333L), shares)
    }

    @Test
    fun shouldKeepSumEqualToAmount_whenSplittingAnyAmount() {
        for (amount in 1L..2000L) {
            for (n in 1..7) {
                // given
                val people = (1..n).map { "u$it" }

                // when
                val shares = BalanceCalculator.splitEqually(amount, people)

                // then
                assertEquals(amount, shares.values.sum())
            }
        }
    }

    @Test
    fun shouldIgnoreDuplicates_whenSamePersonListedTwice() {
        // when
        val shares = BalanceCalculator.splitEqually(300, listOf("a", "a"))

        // then
        assertEquals(mapOf("a" to 300L), shares)
    }

    @Test(expected = IllegalArgumentException::class)
    fun shouldThrow_whenNoPeopleToSplitBetween() {
        BalanceCalculator.splitEqually(100, emptyList())
    }

    // --- netBalances (FR7) ---

    @Test
    fun shouldMakeOtherPersonOweHalf_whenExpenseSplitInTwo() {
        // given
        val expenses = listOf(expense(10000, "a", "a", "b"))

        // when
        val balances = BalanceCalculator.netBalances(expenses, emptyList())

        // then
        assertEquals(5000L, balances["a"])
        assertEquals(-5000L, balances["b"])
    }

    @Test
    fun shouldSumBalancesToZero_whenThereAreManyExpenses() {
        // given
        val expenses = listOf(
            expense(10000, "a", "a", "b", "c"),
            expense(4599, "b", "a", "b"),
            expense(1, "c", "a", "b", "c"),
        )

        // when
        val balances = BalanceCalculator.netBalances(expenses, emptyList())

        // then
        assertEquals(0L, balances.values.sum())
    }

    @Test
    fun shouldClearDebt_whenFullAmountSettled() {
        // given
        val expenses = listOf(expense(10000, "a", "a", "b"))
        val settlements = listOf(Settlement(from = "b", to = "a", amount = 5000))

        // when
        val balances = BalanceCalculator.netBalances(expenses, settlements)

        // then
        assertEquals(0L, balances["a"])
        assertEquals(0L, balances["b"])
        assertTrue(BalanceCalculator.simplifyDebts(balances).isEmpty())
    }

    @Test
    fun shouldLeaveRestOfDebt_whenPartiallySettled() {
        // given
        val expenses = listOf(expense(10000, "a", "a", "b"))
        val settlements = listOf(Settlement(from = "b", to = "a", amount = 2000))

        // when
        val debts = BalanceCalculator.simplifyDebts(BalanceCalculator.netBalances(expenses, settlements))

        // then
        assertEquals(listOf(Debt("b", "a", 3000)), debts)
    }

    @Test
    fun shouldNotChargePayer_whenPayerIsNotAParticipant() {
        // given
        val expenses = listOf(expense(6000, "a", "b", "c"))

        // when
        val balances = BalanceCalculator.netBalances(expenses, emptyList())

        // then
        assertEquals(6000L, balances["a"])
        assertEquals(-3000L, balances["b"])
        assertEquals(-3000L, balances["c"])
    }

    // --- simplifyDebts (FR7) ---

    @Test
    fun shouldReplaceChainWithSingleTransfer_whenSimplifyingDebts() {
        // given: b jest winien a 50 zł, c jest winien b 50 zł
        val balances = mapOf("a" to 5000L, "b" to 0L, "c" to -5000L)

        // when
        val debts = BalanceCalculator.simplifyDebts(balances)

        // then
        assertEquals(listOf(Debt("c", "a", 5000)), debts)
    }

    @Test
    fun shouldSettleEveryoneWithMinimumNumberOfTransactions_whenSimplifyingDebts() {
        // given
        val expenses = listOf(
            expense(12000, "a", "a", "b", "c", "d"),
            expense(3000, "b", "b", "c"),
            expense(9999, "c", "a", "b", "c", "d"),
            expense(150, "d", "a", "d"),
        )
        val balances = BalanceCalculator.netBalances(expenses, emptyList())

        // when
        val debts = BalanceCalculator.simplifyDebts(balances)

        // then
        val after = BalanceCalculator.netBalances(
            expenses,
            debts.map { Settlement(from = it.from, to = it.to, amount = it.amount) },
        )
        assertTrue(after.values.all { it == 0L })
        // Przy 4 osobach wystarczą maksymalnie 3 przelewy.
        assertTrue(debts.size <= 3)
        assertTrue(debts.all { it.amount > 0 })
    }

    @Test
    fun shouldReturnNoDebts_whenEveryoneIsEven() {
        // when
        val debts = BalanceCalculator.simplifyDebts(mapOf("a" to 0L, "b" to 0L))

        // then
        assertTrue(debts.isEmpty())
    }
}

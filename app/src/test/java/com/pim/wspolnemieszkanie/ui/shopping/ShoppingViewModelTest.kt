package com.pim.wspolnemieszkanie.ui.shopping

import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.fakes.FakeAuthRepository
import com.pim.wspolnemieszkanie.fakes.FakeShoppingRepository
import com.pim.wspolnemieszkanie.fakes.MainDispatcherRule
import com.pim.wspolnemieszkanie.fakes.testFlat
import com.pim.wspolnemieszkanie.fakes.testItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShoppingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeShoppingRepository()
    private val viewModel = ShoppingViewModel(repository, FakeAuthRepository())

    @Test
    fun shouldPutBoughtItemsAtTheBottom_whenListChanges() {
        // given
        viewModel.bind(testFlat())

        // when
        repository.items.value = listOf(testItem("a", bought = true), testItem("b", bought = false))

        // then
        assertEquals(listOf("b", "a"), viewModel.items.map { it.id })
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun shouldShowItemsAgain_whenRetryingAfterLoadError() {
        // given
        repository.failObserving = true
        viewModel.bind(testFlat())
        val errorBeforeRetry = viewModel.loadError
        repository.failObserving = false
        repository.items.value = listOf(testItem("a", bought = false))

        // when
        viewModel.retry()

        // then
        assertNotNull(errorBeforeRetry)
        assertNull(viewModel.loadError)
        assertEquals(listOf("a"), viewModel.items.map { it.id })
    }

    @Test
    fun shouldAddTrimmedItem_whenInputIsValid() {
        // given
        viewModel.bind(testFlat())

        // when
        val added = viewModel.addItem("  Mleko ", "2")

        // then
        assertTrue(added)
        assertEquals(listOf("Mleko" to 2), repository.added)
    }

    @Test
    fun shouldRejectItem_whenQuantityIsNotPositive() {
        // given
        viewModel.bind(testFlat())

        // when
        val added = viewModel.addItem("Mleko", "0")

        // then
        assertFalse(added)
        assertTrue(repository.added.isEmpty())
        assertNotNull(viewModel.errorMessage)
    }

    @Test
    fun shouldShowError_whenSavingItemFails() {
        // given
        repository.writeResult = OperationResult.Error(RuntimeException("offline"))
        viewModel.bind(testFlat())

        // when
        viewModel.addItem("Mleko", "1")

        // then
        assertEquals(R.string.shopping_error_add, viewModel.errorMessage)
    }
}

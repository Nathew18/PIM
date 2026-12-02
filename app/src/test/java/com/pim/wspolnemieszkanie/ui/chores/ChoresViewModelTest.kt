package com.pim.wspolnemieszkanie.ui.chores

import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.domain.model.ChoreFrequency
import com.pim.wspolnemieszkanie.domain.model.NewChore
import com.pim.wspolnemieszkanie.fakes.FakeAuthRepository
import com.pim.wspolnemieszkanie.fakes.FakeChoreRepository
import com.pim.wspolnemieszkanie.fakes.MainDispatcherRule
import com.pim.wspolnemieszkanie.fakes.testChore
import com.pim.wspolnemieszkanie.fakes.testFlat
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChoresViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 2)
    private val repository = FakeChoreRepository()
    private val viewModel = ChoresViewModel(repository, FakeAuthRepository(), today = { today })

    @Test
    fun shouldSortChoresByDueDate_whenListChanges() {
        // given
        viewModel.bind(testFlat())

        // when
        repository.chores.value = listOf(
            testChore("later", nextDue = today.plusDays(7)),
            testChore("sooner", nextDue = today.plusDays(1)),
        )

        // then
        assertEquals(listOf("sooner", "later"), viewModel.chores.map { it.id })
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun shouldListOnlyMyChoresByDueDate_whenOthersHaveChoresToo() {
        // given
        viewModel.bind(testFlat())

        // when
        repository.chores.value = listOf(
            testChore("myLater", nextDue = today.plusDays(7)),
            testChore("foreign", nextDue = today.plusDays(2)).copy(assignedTo = "other"),
            testChore("mySooner", nextDue = today.plusDays(1)),
        )

        // then
        assertEquals(listOf("mySooner", "myLater"), viewModel.myChores.map { it.id })
    }

    @Test
    fun shouldShowChoresAgain_whenRetryingAfterLoadError() {
        // given
        repository.failObserving = true
        viewModel.bind(testFlat())
        val errorBeforeRetry = viewModel.loadError
        repository.failObserving = false
        repository.chores.value = listOf(testChore("a"))

        // when
        viewModel.retry()

        // then
        assertEquals(R.string.chores_error_load, errorBeforeRetry)
        assertNull(viewModel.loadError)
        assertEquals(listOf("a"), viewModel.chores.map { it.id })
    }

    @Test
    fun shouldAddTrimmedChoreWithDueDate_whenInputIsValid() {
        // given
        viewModel.bind(testFlat())

        // when
        val added = viewModel.addChore("  Odkurzanie ", ChoreFrequency.WEEKLY, "other")

        // then
        assertTrue(added)
        assertEquals(
            listOf(NewChore("Odkurzanie", ChoreFrequency.WEEKLY, "other", LocalDate.of(2026, 12, 9), "me")),
            repository.added,
        )
    }

    @Test
    fun shouldRejectChore_whenNameIsBlank() {
        // given
        viewModel.bind(testFlat())

        // when
        val added = viewModel.addChore("   ", ChoreFrequency.DAILY, "me")

        // then
        assertFalse(added)
        assertTrue(repository.added.isEmpty())
        assertEquals(R.string.chores_error_missing_name, viewModel.errorMessage)
    }

    @Test
    fun shouldShowError_whenSavingChoreFails() {
        // given
        repository.writeResult = OperationResult.Error(RuntimeException("offline"))
        viewModel.bind(testFlat())

        // when
        viewModel.addChore("Odkurzanie", ChoreFrequency.WEEKLY, "me")

        // then
        assertEquals(R.string.chores_error_add, viewModel.errorMessage)
    }

    @Test
    fun shouldDeleteOnlyOwnChore_whenAuthorsStillLiveInFlat() {
        // given
        viewModel.bind(testFlat().copy(memberIds = listOf("me", "other")))

        // when
        viewModel.deleteChore(testChore("mine", addedBy = "me"))
        viewModel.deleteChore(testChore("foreign", addedBy = "other"))

        // then
        assertEquals(listOf("mine"), repository.deletedIds)
    }

    @Test
    fun shouldAllowDeletingChore_whenItsAuthorLeftFlat() {
        // given
        val chore = testChore("foreign", addedBy = "other")
        viewModel.bind(testFlat().copy(memberIds = listOf("me", "other")))
        val canDeleteBefore = viewModel.canDelete(chore)

        // when
        viewModel.bind(testFlat().copy(memberIds = listOf("me")))
        viewModel.deleteChore(chore)

        // then
        assertFalse(canDeleteBefore)
        assertEquals(listOf("foreign"), repository.deletedIds)
    }
}

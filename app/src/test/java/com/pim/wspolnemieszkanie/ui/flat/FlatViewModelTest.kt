package com.pim.wspolnemieszkanie.ui.flat

import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.JoinFlatResult
import com.pim.wspolnemieszkanie.fakes.FakeAuthRepository
import com.pim.wspolnemieszkanie.fakes.FakeFlatRepository
import com.pim.wspolnemieszkanie.fakes.MainDispatcherRule
import com.pim.wspolnemieszkanie.fakes.testFlat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FlatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeFlatRepository()
    private val auth = FakeAuthRepository()

    @Test
    fun shouldShowFlat_whenRepositoryEmitsIt() {
        // given
        val viewModel = FlatViewModel(repository, auth)

        // when
        repository.flat.value = testFlat()

        // then
        assertEquals(testFlat(), viewModel.flat)
        assertFalse(viewModel.isLoading)
    }

    @Test
    fun shouldShowError_whenObservingFlatFails() {
        // given
        repository.failObserving = true

        // when
        val viewModel = FlatViewModel(repository, auth)

        // then
        assertFalse(viewModel.isLoading)
        assertNotNull(viewModel.loadError)
    }

    @Test
    fun shouldLoadFlatAgain_whenRetryingAfterError() {
        // given
        repository.failObserving = true
        val viewModel = FlatViewModel(repository, auth)
        repository.failObserving = false
        repository.flat.value = testFlat()

        // when
        viewModel.retry()

        // then
        assertNull(viewModel.loadError)
        assertEquals(testFlat(), viewModel.flat)
    }

    @Test
    fun shouldShowCodeNotFoundError_whenJoiningWithUnknownCode() {
        // given
        repository.joinResult = JoinFlatResult.CodeNotFound
        val viewModel = FlatViewModel(repository, auth)

        // when
        viewModel.joinFlat("abcdef")

        // then
        assertEquals(R.string.flat_error_code_not_found, viewModel.errorMessage)
        assertFalse(viewModel.isSaving)
    }

    @Test
    fun shouldNormalizeCodeAndStopSaving_whenJoinSucceeds() {
        // given
        val viewModel = FlatViewModel(repository, auth)

        // when
        viewModel.joinFlat("  abcdef ")

        // then
        assertEquals(listOf("ABCDEF"), repository.joinedCodes)
        assertFalse(viewModel.isSaving)
        assertNull(viewModel.errorMessage)
    }

    @Test
    fun shouldNotCallRepository_whenInviteCodeIsInvalid() {
        // given
        val viewModel = FlatViewModel(repository, auth)

        // when
        viewModel.joinFlat("AB/DEF")

        // then
        assertTrue(repository.joinedCodes.isEmpty())
        assertEquals(R.string.flat_error_invalid_code, viewModel.errorMessage)
    }

    @Test
    fun shouldClearFlat_whenUserLogsOut() {
        // given
        val viewModel = FlatViewModel(repository, auth)
        repository.flat.value = testFlat()

        // when
        auth.logout()

        // then
        assertNull(viewModel.flat)
    }
}

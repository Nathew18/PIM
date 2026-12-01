package com.pim.wspolnemieszkanie.ui.flat

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirestoreFlatRepository
import com.pim.wspolnemieszkanie.data.repository.FlatRepository
import com.pim.wspolnemieszkanie.data.repository.JoinFlatResult
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.domain.isValidInviteCode
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.normalizeInviteCode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class FlatViewModel(
    private val repository: FlatRepository = FirestoreFlatRepository(),
    private val auth: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {

    private var flatJob: Job? = null

    var flat by mutableStateOf<Flat?>(null)
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    // Po błędzie Firestore zamyka nasłuch, więc dane wracają dopiero po retry().
    var loadError by mutableStateOf<Int?>(null)
        private set

    val currentUserId: String?
        get() = auth.currentUserId

    // ViewModel żyje dłużej niż sesja, więc po zmianie konta trzeba wczytać mieszkanie od nowa.
    // Bez tego następny użytkownik zobaczyłby mieszkanie i kod poprzedniego.
    init {
        viewModelScope.launch {
            auth.observeUserId().collect { observeFlat(it) }
        }
    }

    fun createFlat(name: String) {
        val userId = currentUserId ?: return
        if (name.isBlank()) {
            errorMessage = R.string.flat_error_missing_name
            return
        }
        save {
            when (repository.createFlat(name.trim(), userId, currentUserName())) {
                is OperationResult.Success -> isSaving = false
                is OperationResult.Error ->
                    showError(R.string.flat_error_create)
            }
        }
    }

    fun joinFlat(codeText: String) {
        val userId = currentUserId ?: return
        val code = normalizeInviteCode(codeText)
        if (!isValidInviteCode(code)) {
            errorMessage = R.string.flat_error_invalid_code
            return
        }
        save {
            when (repository.joinFlat(code, userId, currentUserName())) {
                is JoinFlatResult.Success -> isSaving = false
                is JoinFlatResult.CodeNotFound -> showError(R.string.flat_error_code_not_found)
                is JoinFlatResult.Error -> showError(R.string.flat_error_join)
            }
        }
    }

    fun leaveFlat() {
        val userId = currentUserId ?: return
        val currentFlat = flat ?: return
        save {
            when (repository.leaveFlat(currentFlat, userId)) {
                is OperationResult.Success -> isSaving = false
                is OperationResult.Error ->
                    showError(R.string.flat_error_leave)
            }
        }
    }

    fun retry() {
        observeFlat(currentUserId)
    }

    fun clearError() {
        errorMessage = null
    }

    fun showScannerError() {
        errorMessage = R.string.flat_error_scanner
    }

    // Pusty, gdy konto nie ma imienia ani e-maila. UI pokazuje wtedy domyślną nazwę.
    private fun currentUserName(): String = auth.currentUserName.orEmpty()

    private fun save(action: suspend () -> Unit) {
        isSaving = true
        errorMessage = null
        viewModelScope.launch { action() }
    }

    private fun showError(@StringRes message: Int) {
        isSaving = false
        errorMessage = message
    }

    private fun observeFlat(userId: String?) {
        flatJob?.cancel()
        flatJob = null
        flat = null
        errorMessage = null
        loadError = null
        isLoading = userId != null
        if (userId == null) return

        flatJob = viewModelScope.launch {
            repository.observeUserFlat(userId)
                .catch {
                    isLoading = false
                    loadError = R.string.flat_error_load
                }
                .collect { newFlat ->
                    flat = newFlat
                    isLoading = false
                }
        }
    }
}

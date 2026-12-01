package com.pim.wspolnemieszkanie.ui.flat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    var errorMessage by mutableStateOf<String?>(null)
        private set

    // Po błędzie Firestore zamyka nasłuch, więc dane wracają dopiero po retry().
    var loadError by mutableStateOf<String?>(null)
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
            errorMessage = "Podaj nazwę mieszkania"
            return
        }
        save {
            when (repository.createFlat(name.trim(), userId, currentUserName())) {
                is OperationResult.Success -> isSaving = false
                is OperationResult.Error ->
                    showError("Nie udało się utworzyć mieszkania, sprawdź połączenie z internetem")
            }
        }
    }

    fun joinFlat(codeText: String) {
        val userId = currentUserId ?: return
        val code = normalizeInviteCode(codeText)
        if (!isValidInviteCode(code)) {
            errorMessage = "Nieprawidłowy kod zaproszenia"
            return
        }
        save {
            when (repository.joinFlat(code, userId, currentUserName())) {
                is JoinFlatResult.Success -> isSaving = false
                is JoinFlatResult.CodeNotFound -> showError("Nie ma mieszkania z tym kodem")
                is JoinFlatResult.Error -> showError("Nie udało się dołączyć, sprawdź połączenie z internetem")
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
                    showError("Nie udało się opuścić mieszkania, sprawdź połączenie z internetem")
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
        errorMessage = "Nie udało się uruchomić skanera, wpisz kod ręcznie"
    }

    private fun currentUserName(): String = auth.currentUserName ?: "Współlokator"

    private fun save(action: suspend () -> Unit) {
        isSaving = true
        errorMessage = null
        viewModelScope.launch { action() }
    }

    private fun showError(message: String) {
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
                    loadError = "Nie udało się wczytać mieszkania"
                }
                .collect { newFlat ->
                    flat = newFlat
                    isLoading = false
                }
        }
    }
}

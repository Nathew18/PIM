package com.pim.wspolnemieszkanie.ui.chores

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.ChoreRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirestoreChoreRepository
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.domain.model.Chore
import com.pim.wspolnemieszkanie.domain.model.ChoreFrequency
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.model.NewChore
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ChoresViewModel(
    private val repository: ChoreRepository = FirestoreChoreRepository(),
    private val auth: AuthRepository = FirebaseAuthRepository(),
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private var flat by mutableStateOf<Flat?>(null)
    private val flatId: String? get() = flat?.id
    private var choresJob: Job? = null

    var chores by mutableStateOf<List<Chore>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    var loadError by mutableStateOf<Int?>(null)
        private set

    val currentUserId: String get() = auth.currentUserId.orEmpty()

    val myChores: List<Chore> get() = chores.filter { it.assignedTo == currentUserId }

    fun bind(flat: Flat) {
        val sameFlat = flat.id == flatId
        this.flat = flat
        if (sameFlat) return
        choresJob?.cancel()
        chores = emptyList()
        isLoading = true
        errorMessage = null
        loadError = null

        choresJob = viewModelScope.launch {
            repository.observeChores(flat.id)
                .catch {
                    isLoading = false
                    loadError = R.string.chores_error_load
                }
                .collect { list ->
                    chores = list.sortedWith(compareBy({ it.nextDue }, { it.name }))
                    isLoading = false
                }
        }
    }

    fun unbind() {
        choresJob?.cancel()
        choresJob = null
        flat = null
        chores = emptyList()
    }

    fun retry() {
        val current = flat ?: return
        flat = null
        bind(current)
    }

    fun addChore(name: String, frequency: ChoreFrequency, assignedTo: String): Boolean {
        val currentFlatId = flatId ?: return false
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            errorMessage = R.string.chores_error_missing_name
            return false
        }

        errorMessage = null
        val chore = NewChore(
            name = trimmed,
            frequency = frequency,
            assignedTo = assignedTo,
            nextDue = frequency.nextDate(today()),
            addedBy = currentUserId,
        )
        write(R.string.chores_error_add) { repository.addChore(currentFlatId, chore) }
        return true
    }

    // Obowiązek po byłym współlokatorze może usunąć każdy, inaczej zostałby na liście na zawsze.
    fun canDelete(chore: Chore): Boolean =
        chore.addedBy == currentUserId || chore.addedBy !in flat?.memberIds.orEmpty()

    fun deleteChore(chore: Chore) {
        val currentFlatId = flatId ?: return
        if (!canDelete(chore)) return
        write(R.string.chores_error_delete) { repository.deleteChore(currentFlatId, chore.id) }
    }

    fun clearError() {
        errorMessage = null
    }

    private fun write(@StringRes errorText: Int, action: suspend () -> OperationResult) {
        viewModelScope.launch {
            when (action()) {
                is OperationResult.Success -> Unit
                is OperationResult.Error -> errorMessage = errorText
            }
        }
    }
}

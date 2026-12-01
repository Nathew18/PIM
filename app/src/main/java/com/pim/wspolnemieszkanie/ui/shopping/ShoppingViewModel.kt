package com.pim.wspolnemieszkanie.ui.shopping

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.data.repository.AuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirebaseAuthRepository
import com.pim.wspolnemieszkanie.data.repository.FirestoreShoppingRepository
import com.pim.wspolnemieszkanie.data.repository.OperationResult
import com.pim.wspolnemieszkanie.data.repository.ShoppingRepository
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.domain.model.ShoppingItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ShoppingViewModel(
    private val repository: ShoppingRepository = FirestoreShoppingRepository(),
    private val auth: AuthRepository = FirebaseAuthRepository(),
) : ViewModel() {

    private var flatId: String? = null
    private var itemsJob: Job? = null

    var items by mutableStateOf<List<ShoppingItem>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    val currentUserId: String get() = auth.currentUserId.orEmpty()

    fun bind(flat: Flat) {
        if (flat.id == flatId) return
        flatId = flat.id
        itemsJob?.cancel()
        items = emptyList()
        isLoading = true
        errorMessage = null

        itemsJob = viewModelScope.launch {
            repository.observeItems(flat.id)
                .catch {
                    isLoading = false
                    errorMessage = "Nie udało się wczytać listy zakupów"
                }
                .collect { list ->
                    // Niekupione na górze, kupione na dole
                    items = list.sortedBy { it.bought }
                    isLoading = false
                }
        }
    }

    fun unbind() {
        itemsJob?.cancel()
        itemsJob = null
        flatId = null
        items = emptyList()
    }

    fun addItem(name: String, quantityText: String): Boolean {
        val currentFlatId = flatId ?: return false
        val trimmed = name.trim()
        val quantity = quantityText.trim().toIntOrNull()

        if (trimmed.isEmpty()) {
            errorMessage = "Podaj nazwę produktu"
            return false
        }
        if (quantity == null || quantity <= 0) {
            errorMessage = "Podaj poprawną ilość"
            return false
        }

        errorMessage = null
        write("Nie udało się dodać produktu") {
            repository.addItem(currentFlatId, trimmed, quantity, currentUserId)
        }
        return true
    }

    fun toggleBought(item: ShoppingItem) {
        val currentFlatId = flatId ?: return
        write("Nie udało się zaktualizować produktu") {
            repository.setBought(currentFlatId, item.id, !item.bought)
        }
    }

    fun deleteItem(item: ShoppingItem) {
        val currentFlatId = flatId ?: return
        write("Nie udało się usunąć produktu") {
            repository.deleteItem(currentFlatId, item.id)
        }
    }

    fun clearError() {
        errorMessage = null
    }

    private fun write(errorText: String, action: suspend () -> OperationResult) {
        viewModelScope.launch {
            when (action()) {
                is OperationResult.Success -> Unit
                is OperationResult.Error -> errorMessage = errorText
            }
        }
    }
}

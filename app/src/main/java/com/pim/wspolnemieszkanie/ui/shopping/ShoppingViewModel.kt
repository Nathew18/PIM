package com.pim.wspolnemieszkanie.ui.shopping

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pim.wspolnemieszkanie.R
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

    private var flat: Flat? = null
    private val flatId: String? get() = flat?.id
    private var itemsJob: Job? = null

    var items by mutableStateOf<List<ShoppingItem>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var errorMessage by mutableStateOf<Int?>(null)
        private set

    // Po błędzie Firestore zamyka nasłuch, więc dane wracają dopiero po retry().
    var loadError by mutableStateOf<Int?>(null)
        private set

    val currentUserId: String get() = auth.currentUserId.orEmpty()

    fun bind(flat: Flat) {
        if (flat.id == flatId) return
        this.flat = flat
        itemsJob?.cancel()
        items = emptyList()
        isLoading = true
        errorMessage = null
        loadError = null

        itemsJob = viewModelScope.launch {
            repository.observeItems(flat.id)
                .catch {
                    isLoading = false
                    loadError = R.string.shopping_error_load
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
        flat = null
        items = emptyList()
    }

    fun retry() {
        val current = flat ?: return
        flat = null
        bind(current)
    }

    fun addItem(name: String, quantityText: String): Boolean {
        val currentFlatId = flatId ?: return false
        val trimmed = name.trim()
        val quantity = quantityText.trim().toIntOrNull()

        if (trimmed.isEmpty()) {
            errorMessage = R.string.shopping_error_missing_name
            return false
        }
        if (quantity == null || quantity <= 0) {
            errorMessage = R.string.shopping_error_quantity
            return false
        }

        errorMessage = null
        write(R.string.shopping_error_add) {
            repository.addItem(currentFlatId, trimmed, quantity, currentUserId)
        }
        return true
    }

    fun toggleBought(item: ShoppingItem) {
        val currentFlatId = flatId ?: return
        write(R.string.shopping_error_update) {
            repository.setBought(currentFlatId, item.id, !item.bought)
        }
    }

    fun deleteItem(item: ShoppingItem) {
        val currentFlatId = flatId ?: return
        write(R.string.shopping_error_delete) {
            repository.deleteItem(currentFlatId, item.id)
        }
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

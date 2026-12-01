package com.pim.wspolnemieszkanie.ui.shopping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.Flat
import com.pim.wspolnemieszkanie.ui.components.LoadErrorMessage
import com.pim.wspolnemieszkanie.ui.components.PlaceholderScreen
import com.pim.wspolnemieszkanie.ui.shopping.components.AddItemForm
import com.pim.wspolnemieszkanie.ui.shopping.components.ShoppingItemRow

@Composable
fun ShoppingScreen(flat: Flat?, viewModel: ShoppingViewModel) {
    if (flat == null) {
        PlaceholderScreen(stringResource(R.string.no_flat_title_shopping), stringResource(R.string.no_flat_description))
        return
    }

    LaunchedEffect(flat.id) { viewModel.bind(flat) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.shopping_title), style = MaterialTheme.typography.headlineMedium)

        AddItemForm(onAdd = viewModel::addItem, onInputChange = viewModel::clearError)

        viewModel.errorMessage?.let { message ->
            Text(stringResource(message), color = MaterialTheme.colorScheme.error)
        }

        val loadError = viewModel.loadError
        when {
            loadError != null -> LoadErrorMessage(loadError, onRetry = viewModel::retry)
            viewModel.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            viewModel.items.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.shopping_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(viewModel.items, key = { it.id }) { item ->
                        ShoppingItemRow(
                            item = item,
                            onToggle = { viewModel.toggleBought(item) },
                            onDelete = { viewModel.deleteItem(item) },
                        )
                    }
                }
            }
        }
    }
}

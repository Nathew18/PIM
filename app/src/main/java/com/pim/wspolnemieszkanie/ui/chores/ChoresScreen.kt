package com.pim.wspolnemieszkanie.ui.chores

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.pim.wspolnemieszkanie.ui.chores.components.AddChoreForm
import com.pim.wspolnemieszkanie.ui.chores.components.ChoreRow
import com.pim.wspolnemieszkanie.ui.chores.components.MyChoresCard
import com.pim.wspolnemieszkanie.ui.components.LoadErrorMessage
import com.pim.wspolnemieszkanie.ui.components.PlaceholderScreen
import com.pim.wspolnemieszkanie.ui.components.rememberDisplayName

@Composable
fun ChoresScreen(flat: Flat?, viewModel: ChoresViewModel) {
    if (flat == null) {
        PlaceholderScreen(stringResource(R.string.chores_title), stringResource(R.string.no_flat_description))
        return
    }

    LaunchedEffect(flat) { viewModel.bind(flat) }

    val displayName = rememberDisplayName(viewModel.currentUserId, flat.memberIds, flat.memberNames)

    // Formularz przewija się razem z listą, bo na małym ekranie z klawiaturą zająłby całe miejsce.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        item(key = "title") {
            Text(stringResource(R.string.chores_title), style = MaterialTheme.typography.headlineMedium)
        }
        if (!viewModel.isLoading && viewModel.loadError == null) {
            item(key = "myChores") { MyChoresCard(viewModel.myChores) }
        }
        item(key = "form") {
            AddChoreForm(
                memberIds = flat.memberIds,
                currentUserId = viewModel.currentUserId,
                displayName = displayName,
                onAdd = viewModel::addChore,
                onInputChange = viewModel::clearError,
            )
        }
        viewModel.errorMessage?.let { message ->
            item(key = "error") {
                Text(stringResource(message), color = MaterialTheme.colorScheme.error)
            }
        }

        val loadError = viewModel.loadError
        when {
            loadError != null -> item(key = "loadError") {
                LoadErrorMessage(loadError, onRetry = viewModel::retry)
            }
            viewModel.isLoading -> item(key = "loading") {
                CenteredBox { CircularProgressIndicator() }
            }
            viewModel.chores.isEmpty() -> item(key = "empty") {
                CenteredBox {
                    Text(
                        stringResource(R.string.chores_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> items(viewModel.chores, key = { "chore-${it.id}" }) { chore ->
                ChoreRow(
                    chore = chore,
                    assignedToName = displayName(chore.assignedTo),
                    canDelete = viewModel.canDelete(chore),
                    onDelete = { viewModel.deleteChore(chore) },
                )
            }
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

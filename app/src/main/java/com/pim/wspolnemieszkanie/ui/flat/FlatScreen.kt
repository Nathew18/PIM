package com.pim.wspolnemieszkanie.ui.flat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.ui.components.LoadErrorMessage
import com.pim.wspolnemieszkanie.ui.flat.components.CreateFlatForm
import com.pim.wspolnemieszkanie.ui.flat.components.FlatDetails
import com.pim.wspolnemieszkanie.ui.flat.components.JoinFlatForm

@Composable
fun FlatScreen(viewModel: FlatViewModel, onLogout: () -> Unit) {
    val flat = viewModel.flat

    if (viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val loadError = viewModel.loadError
        if (loadError != null) {
            // Bez danych nie wiemy, czy użytkownik ma już mieszkanie, więc nie pokazujemy formularzy.
            LoadErrorMessage(loadError, onRetry = viewModel::retry)
        } else if (flat == null) {
            CreateFlatForm(isSaving = viewModel.isSaving, onCreate = viewModel::createFlat)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            JoinFlatForm(
                isSaving = viewModel.isSaving,
                onJoin = viewModel::joinFlat,
                onScanStart = viewModel::clearError,
                onScanError = viewModel::showScannerError,
            )
        } else {
            FlatDetails(
                flat = flat,
                currentUserId = viewModel.currentUserId,
                isSaving = viewModel.isSaving,
                onLeave = viewModel::leaveFlat,
            )
        }

        viewModel.errorMessage?.let { message ->
            Text(stringResource(message), color = MaterialTheme.colorScheme.error)
        }

        OutlinedButton(onClick = onLogout) {
            Text(stringResource(R.string.flat_logout))
        }
    }
}

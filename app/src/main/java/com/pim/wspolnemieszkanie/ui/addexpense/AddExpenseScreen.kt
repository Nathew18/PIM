package com.pim.wspolnemieszkanie.ui.addexpense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.domain.BalanceCalculator
import com.pim.wspolnemieszkanie.domain.Money
import com.pim.wspolnemieszkanie.domain.model.ExpenseCategory
import com.pim.wspolnemieszkanie.ui.addexpense.components.ChipSelector
import com.pim.wspolnemieszkanie.ui.addexpense.components.ParticipantsSection
import com.pim.wspolnemieszkanie.ui.addexpense.components.SectionTitle
import com.pim.wspolnemieszkanie.ui.expenses.icon
import com.pim.wspolnemieszkanie.ui.expenses.label

@Composable
fun AddExpenseScreen(
    flatId: String,
    members: List<Pair<String, String>>,
    draft: ExpenseDraft,
    viewModel: AddExpenseViewModel,
    onSaved: (AddedExpense) -> Unit,
    onCancel: () -> Unit,
) {
    val memberIds = members.map { it.first }
    val names = members.toMap()
    fun nameOf(uid: String): String {
        val name = names[uid].orEmpty()
        return if (uid == viewModel.currentUserId) "$name (Ty)" else name
    }

    var amountText by rememberSaveable { mutableStateOf(draft.amountText) }
    var description by rememberSaveable { mutableStateOf(draft.description) }
    var category by rememberSaveable { mutableStateOf(draft.category) }
    var paidBy by rememberSaveable { mutableStateOf(viewModel.currentUserId) }
    var participants by rememberSaveable { mutableStateOf(memberIds) }

    val amount = Money.parse(amountText)
    val preview = if (amount != null && amount > 0 && participants.isNotEmpty()) {
        BalanceCalculator.splitEqually(amount, memberIds.filter { it in participants })
    } else {
        emptyMap()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Nowy wydatek", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    viewModel.clearError()
                },
                label = { Text("Kwota (zł)") },
                placeholder = { Text("np. 45,90") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Opis (opcjonalnie)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionTitle("Kategoria")
            ChipSelector(
                options = ExpenseCategory.entries,
                selected = category,
                label = { "${it.icon} ${it.label}" },
                onSelect = { category = it },
            )

            SectionTitle("Kto zapłacił")
            ChipSelector(
                options = memberIds,
                selected = paidBy,
                label = ::nameOf,
                onSelect = { paidBy = it },
            )

            ParticipantsSection(
                memberIds = memberIds,
                participants = participants,
                preview = preview,
                nameOf = ::nameOf,
                onChange = { participants = it },
            )

            viewModel.errorMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    viewModel.save(flatId, memberIds, amountText, description, category, paidBy, participants)
                        ?.let(onSaved)
                },
                enabled = !viewModel.isSaved,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Zapisz wydatek")
            }
            TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Anuluj")
            }
        }
    }
}

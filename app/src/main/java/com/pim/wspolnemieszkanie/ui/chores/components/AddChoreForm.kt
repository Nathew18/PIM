package com.pim.wspolnemieszkanie.ui.chores.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.ChoreFrequency
import com.pim.wspolnemieszkanie.ui.chores.labelRes
import com.pim.wspolnemieszkanie.ui.components.ChipSelector

// onAdd zwraca false przy błędzie walidacji, wtedy pola zostają wypełnione.
@Composable
fun AddChoreForm(
    memberIds: List<String>,
    currentUserId: String,
    displayName: (String) -> String,
    onAdd: (name: String, frequency: ChoreFrequency, assignedTo: String) -> Boolean,
    onInputChange: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var frequency by rememberSaveable { mutableStateOf(ChoreFrequency.WEEKLY) }
    var selectedMember by rememberSaveable { mutableStateOf(currentUserId) }
    // Wybrana osoba mogła w międzyczasie opuścić mieszkanie.
    val assignedTo = if (selectedMember in memberIds) selectedMember else currentUserId
    // Domyślnie wybrana osoba musi być widoczna bez przewijania listy.
    val memberOptions = memberIds.sortedByDescending { it == currentUserId }
    val frequencyLabels = ChoreFrequency.entries.associateWith { stringResource(it.labelRes) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                onInputChange()
            },
            label = { Text(stringResource(R.string.chore_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.chore_frequency), style = MaterialTheme.typography.titleSmall)
        ChipSelector(
            options = ChoreFrequency.entries,
            selected = frequency,
            label = { frequencyLabels.getValue(it) },
            onSelect = { frequency = it },
        )
        Text(stringResource(R.string.chore_assigned_to), style = MaterialTheme.typography.titleSmall)
        ChipSelector(
            options = memberOptions,
            selected = assignedTo,
            label = displayName,
            onSelect = { selectedMember = it },
        )
        Button(
            onClick = {
                if (onAdd(name, frequency, assignedTo)) {
                    name = ""
                    frequency = ChoreFrequency.WEEKLY
                    selectedMember = currentUserId
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.action_add))
        }
    }
}

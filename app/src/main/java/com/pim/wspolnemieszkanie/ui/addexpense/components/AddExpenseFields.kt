package com.pim.wspolnemieszkanie.ui.addexpense.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.Money

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(top = 8.dp))
}

@Composable
fun <T> ChipSelector(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}

// preview: uid -> udział w groszach, pusty, gdy kwota jest jeszcze niepoprawna.
@Composable
fun ParticipantsSection(
    memberIds: List<String>,
    participants: List<String>,
    preview: Map<String, Long>,
    nameOf: (String) -> String,
    onChange: (List<String>) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(stringResource(R.string.add_expense_split_between), Modifier.weight(1f))
        val everyone = participants.size == memberIds.size
        TextButton(onClick = { onChange(if (everyone) emptyList() else memberIds) }) {
            Text(stringResource(if (everyone) R.string.add_expense_select_none else R.string.add_expense_select_all))
        }
    }
    memberIds.forEach { uid ->
        val checked = uid in participants
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    onValueChange = { onChange(if (it) participants + uid else participants - uid) },
                    role = Role.Checkbox,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            Text(
                nameOf(uid),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
            )
            preview[uid]?.let {
                Text(
                    Money.format(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

package com.pim.wspolnemieszkanie.ui.chores.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R
import com.pim.wspolnemieszkanie.domain.model.Chore
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.forLanguageTag("pl"))

@Composable
fun MyChoresCard(chores: List<Chore>) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.my_chores_title), style = MaterialTheme.typography.titleMedium)
            if (chores.isEmpty()) {
                Text(stringResource(R.string.my_chores_empty))
            }
            chores.forEach { chore ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(chore.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(chore.nextDue.format(dayFormatter))
                }
            }
        }
    }
}

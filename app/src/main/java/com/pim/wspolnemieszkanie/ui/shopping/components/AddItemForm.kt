package com.pim.wspolnemieszkanie.ui.shopping.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pim.wspolnemieszkanie.R

// onAdd zwraca false przy błędzie walidacji, wtedy pola zostają wypełnione.
@Composable
fun AddItemForm(onAdd: (name: String, quantityText: String) -> Boolean, onInputChange: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var quantityText by rememberSaveable { mutableStateOf("1") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                onInputChange()
            },
            label = { Text(stringResource(R.string.shopping_item_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = quantityText,
            onValueChange = { input ->
                quantityText = input.filter { it.isDigit() }.take(3)
                onInputChange()
            },
            label = { Text(stringResource(R.string.shopping_quantity)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(76.dp),
        )
        Button(
            onClick = {
                if (onAdd(name, quantityText)) {
                    name = ""
                    quantityText = "1"
                }
            },
        ) {
            Text(stringResource(R.string.action_add))
        }
    }
}

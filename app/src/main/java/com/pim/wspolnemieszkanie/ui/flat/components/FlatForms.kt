package com.pim.wspolnemieszkanie.ui.flat.components

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.pim.wspolnemieszkanie.R

@Composable
fun CreateFlatForm(isSaving: Boolean, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }

    Text(stringResource(R.string.flat_create_title), style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(R.string.flat_name)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { onCreate(name) },
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.flat_create))
    }
}

@Composable
fun JoinFlatForm(
    isSaving: Boolean,
    onJoin: (String) -> Unit,
    onScanStart: () -> Unit,
    onScanError: () -> Unit,
) {
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf("") }

    Text(stringResource(R.string.flat_join_title), style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        value = code,
        // Bez zamiany na wielkie litery przy pisaniu, bo klawiatura gubi wtedy znaki. Robi to joinFlat.
        onValueChange = { code = it },
        label = { Text(stringResource(R.string.flat_invite_code)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { onJoin(code) },
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.flat_join))
    }
    OutlinedButton(
        onClick = {
            onScanStart()
            scanInviteCode(context, onCode = onJoin, onError = onScanError)
        },
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.flat_scan_qr))
    }
}

private fun scanInviteCode(context: Context, onCode: (String) -> Unit, onError: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { barcode -> onCode(barcode.rawValue.orEmpty()) }
        .addOnFailureListener { error ->
            // Przycisk wstecz w skanerze kończy się kodem INTERNAL, a to rezygnacja, nie błąd.
            if ((error as? MlKitException)?.errorCode != MlKitException.INTERNAL) {
                onError()
            }
        }
}

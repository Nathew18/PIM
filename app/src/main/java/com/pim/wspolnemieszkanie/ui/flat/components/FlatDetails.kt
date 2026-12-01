package com.pim.wspolnemieszkanie.ui.flat.components

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.pim.wspolnemieszkanie.domain.model.Flat

@Composable
fun FlatDetails(flat: Flat, currentUserId: String?, isSaving: Boolean, onLeave: () -> Unit) {
    var showLeaveDialog by rememberSaveable { mutableStateOf(false) }

    Text(flat.name, style = MaterialTheme.typography.headlineMedium)
    InviteCode(flat.inviteCode)

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    Text("Współlokatorzy", style = MaterialTheme.typography.titleMedium)
    flat.memberIds.forEach { memberId ->
        val name = flat.memberNames[memberId] ?: "Współlokator"
        Text(if (memberId == currentUserId) "$name (Ty)" else name)
    }

    OutlinedButton(
        onClick = { showLeaveDialog = true },
        enabled = !isSaving,
    ) {
        Text("Opuść mieszkanie")
    }

    if (showLeaveDialog) {
        LeaveFlatDialog(
            isLastMember = flat.memberIds.size == 1,
            onConfirm = {
                showLeaveDialog = false
                onLeave()
            },
            onDismiss = { showLeaveDialog = false },
        )
    }
}

@Composable
private fun InviteCode(code: String) {
    val qrBitmap = remember(code) { createQrBitmap(code) }

    Text("Kod zaproszenia", style = MaterialTheme.typography.titleMedium)
    Image(
        bitmap = qrBitmap.asImageBitmap(),
        contentDescription = "Kod QR zaproszenia $code",
        contentScale = ContentScale.Fit,
        filterQuality = FilterQuality.None,
        modifier = Modifier.size(200.dp),
    )
    Text(
        code,
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = FontFamily.Monospace,
    )
}

@Composable
private fun LeaveFlatDialog(isLastMember: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Opuścić mieszkanie?") },
        text = {
            Text(
                if (isLastMember) {
                    "Jesteś ostatnią osobą, więc mieszkanie zostanie usunięte."
                } else {
                    "Aby wrócić, potrzebny będzie kod zaproszenia."
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Opuść")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        },
    )
}

// Kolory QR są stałe, bo w trybie ciemnym odwrócony kod może się nie skanować.
private fun createQrBitmap(text: String, size: Int = 512): Bitmap {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val pixels = IntArray(size * size) { index ->
        if (matrix[index % size, index / size]) Color.BLACK else Color.WHITE
    }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

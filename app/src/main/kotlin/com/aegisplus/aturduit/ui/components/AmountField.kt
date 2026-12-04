package com.aegisplus.aturduit.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/** Panjang maksimum nominal: 12 digit, sampai ratusan miliar rupiah. */
const val MAX_AMOUNT_DIGITS = 12

/**
 * Kolom nominal rupiah. [state] hanya berisi digit; titik pemisah ribuan
 * ditambahkan saat ditampilkan saja.
 */
@Composable
fun AmountField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Nominal",
    /** Angka besar untuk form transaksi; ukuran teks biasa untuk dialog. */
    large: Boolean = true,
) {
    OutlinedTextField(
        state = state,
        label = { Text(label) },
        prefix = { Text("Rp") },
        placeholder = { Text("0") },
        textStyle = if (large) {
            MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium)
        } else {
            MaterialTheme.typography.bodyLarge
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        inputTransformation = AmountInput,
        outputTransformation = ThousandSeparators,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier,
    )
}

/** Menolak perubahan yang menghasilkan selain digit, angka berawalan nol, atau terlalu panjang. */
private object AmountInput : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence()
        if (text.length > MAX_AMOUNT_DIGITS || text.startsWith('0') || !text.all(Char::isDigit)) {
            revertAllChanges()
        }
    }
}

/** 1250000 → 1.250.000 */
private object ThousandSeparators : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        var index = length - 3
        while (index > 0) {
            insert(index, ".")
            index -= 3
        }
    }
}

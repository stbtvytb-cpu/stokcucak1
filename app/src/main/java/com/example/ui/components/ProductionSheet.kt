package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalInsideOverlayWindow
import com.example.ui.theme.clearOnPress
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentSheetBorderModifier
import com.example.ui.theme.fluentSheetContainerColor
import com.example.ui.theme.fluentSheetShape
import com.example.ui.theme.glassTextFieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionSheet(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, price: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = fluentSheetShape()
    var targetName by rememberSaveable { mutableStateOf("") }
    var targetPriceText by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = fluentSheetContainerColor(MaterialTheme.colorScheme.surface),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fluentSheetBorderModifier(sheetShape),
    ) {
        CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Input Bahan Jadi",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup input bahan jadi")
                    }
                }

                ProductionFormContent(
                    targetName = targetName,
                    onTargetNameChange = {
                        targetName = it
                        validationError = null
                    },
                    targetPriceText = targetPriceText,
                    onTargetPriceChange = {
                        targetPriceText = it
                        validationError = null
                    },
                    validationError = validationError,
                    isSaving = isSaving,
                    onSubmit = {
                        val cleanName = targetName.trim()
                        val parsedPrice = targetPriceText.ifBlank { "0" }.toLongOrNull()

                        validationError = when {
                            cleanName.isEmpty() -> "Nama bahan jadi wajib diisi."
                            parsedPrice == null || parsedPrice !in 0L..100_000_000_000L -> "Harga tidak valid."
                            else -> null
                        }

                        if (validationError == null) {
                            onConfirm(cleanName, parsedPrice ?: 0L)
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun ProductionFormContent(
    targetName: String,
    onTargetNameChange: (String) -> Unit,
    targetPriceText: String,
    onTargetPriceChange: (String) -> Unit,
    validationError: String?,
    isSaving: Boolean,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = targetName,
            onValueChange = {
                if (it.length <= 100) onTargetNameChange(it)
            },
            label = { Text("Nama Bahan Jadi *") },
            singleLine = true,
            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
            colors = glassTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .clearOnPress(
                    value = targetName,
                    enabled = !isSaving,
                    onClear = { onTargetNameChange("") },
                )
                .testTag("production_new_name_input"),
        )

        OutlinedTextField(
            value = targetPriceText,
            onValueChange = { input ->
                onTargetPriceChange(input.filter { it.isDigit() })
            },
            label = { Text("Harga (Rp)") },
            prefix = { Text("Rp ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
            colors = glassTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .clearOnPress(
                    value = targetPriceText,
                    enabled = !isSaving,
                    onClear = { onTargetPriceChange("") },
                )
                .testTag("production_new_price_input"),
        )

        if (validationError != null) {
            Text(
                text = validationError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = onSubmit,
            enabled = !isSaving,
            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("production_confirm_button"),
        ) {
            Icon(Icons.Filled.Factory, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isSaving) "Menyimpan..." else "Simpan Bahan Jadi",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

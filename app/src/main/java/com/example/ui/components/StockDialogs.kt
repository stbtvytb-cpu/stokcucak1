package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MovementType
import com.example.data.StockHealthStatus
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.calculateFinishedStockKgExact
import com.example.data.calculateFinishedStockKgLong
import com.example.data.calculateRawRemainingStockPlan
import com.example.data.extractMovementUsedKg
import com.example.data.findLatestManualRawRemainingMovement
import com.example.data.isManualRawRemainingMovement
import com.example.data.roundKgValue
import com.example.data.totalWeightKg
import com.example.ui.screens.CalendarDayKey
import com.example.ui.screens.CalendarDayKeySaver
import com.example.ui.screens.dayKeyToTransactionTimestamp
import com.example.ui.screens.rememberCurrentDayKey
import com.example.ui.screens.resolveWriteTimestamp
import com.example.ui.screens.timestampToDayKey
import com.example.ui.screens.todayCalendarDayKey
import com.google.firebase.Timestamp
import com.example.ui.theme.LocalInsideOverlayWindow
import com.example.ui.theme.clearOnPress
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentDialogBorderModifier
import com.example.ui.theme.fluentDialogContainerColor
import com.example.ui.theme.fluentDialogElevation
import com.example.ui.theme.fluentDialogShape
import com.example.ui.theme.fluentSheetBorderModifier
import com.example.ui.theme.fluentSheetContainerColor
import com.example.ui.theme.fluentSheetShape
import com.example.ui.theme.fluentSurfaceBorder
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.glassBlur
import com.example.ui.theme.glassTextFieldColors
import com.example.ui.theme.isDarkAppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemFormSheet(
    existingItem: StockItem?,
    isSaving: Boolean,
    defaultMinStock: Long = 5L,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    initialDayKey: CalendarDayKey = todayCalendarDayKey(),
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        sku: String,
        quantity: Long,
        extraKg: Double,
        minStock: Long,
        price: Long,
        notes: String,
        transactionDate: Timestamp?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEdit = existingItem != null
    val todayKey = rememberCurrentDayKey()
    var selectedDayKey by rememberSaveable(
        existingItem?.id,
        initialDayKey.year,
        initialDayKey.month0,
        initialDayKey.day,
        stateSaver = CalendarDayKeySaver,
    ) {
        mutableStateOf(if (initialDayKey > todayKey) todayKey else initialDayKey)
    }

    val formKey = existingItem?.id
    var name by rememberSaveable(formKey) { mutableStateOf(existingItem?.name ?: "") }
    var sku by rememberSaveable(formKey) { mutableStateOf(existingItem?.sku ?: "") }
    var quantityText by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.quantity?.toString() ?: "10")
    }
    var extraKgText by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.let { formatKgValue(it.extraKg) } ?: "0")
    }
    var minStockText by rememberSaveable(formKey, defaultMinStock) {
        mutableStateOf(existingItem?.minStock?.toString() ?: defaultMinStock.toString())
    }
    var priceText by rememberSaveable(formKey) {
        mutableStateOf(existingItem?.price?.toString() ?: "0")
    }
    var notes by rememberSaveable(formKey) { mutableStateOf(existingItem?.notes ?: "") }
    var validationError by rememberSaveable(formKey) { mutableStateOf<String?>(null) }

    val sheetShape = fluentSheetShape()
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isEdit) "Edit Detail Barang" else "Tambah Barang Baru",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup formulir")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 100) name = it
                        validationError = null
                    },
                    label = { Text("Nama Barang *") },
                    placeholder = { Text("Contoh: Kopi Arabika 1kg") },
                    singleLine = true,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = name,
                            enabled = !isSaving,
                            onClear = {
                                name = ""
                                validationError = null
                            },
                        )
                        .testTag("item_name_input"),
                )

                OutlinedTextField(
                    value = sku,
                    onValueChange = {
                        if (it.length <= 40) sku = it
                        validationError = null
                    },
                    label = { Text("Kode SKU") },
                    placeholder = { Text("SKU-001") },
                    singleLine = true,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = sku,
                            enabled = !isSaving,
                            onClear = {
                                sku = ""
                                validationError = null
                            },
                        )
                        .testTag("item_sku_input"),
                )

                if (!isEdit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input ->
                                quantityText = input.filter { it.isDigit() }
                                validationError = null
                            },
                            label = { Text("Stok (Sak) *") },
                            suffix = { Text("sak") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .clearOnPress(
                                    value = quantityText,
                                    enabled = !isSaving,
                                    onClear = {
                                        quantityText = ""
                                        validationError = null
                                    },
                                )
                                .testTag("item_quantity_input"),
                        )

                        OutlinedTextField(
                            value = extraKgText,
                            onValueChange = { input ->
                                extraKgText = sanitizeDecimalKgInput(input)
                                validationError = null
                            },
                            label = { Text("Stok (Kg)") },
                            placeholder = { Text("0,5 / 1/2") },
                            suffix = { Text("kg") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .clearOnPress(
                                    value = extraKgText,
                                    enabled = !isSaving,
                                    onClear = {
                                        extraKgText = ""
                                        validationError = null
                                    },
                                )
                                .testTag("item_quantity_kg_input"),
                        )
                    }

                    val parsedSak = quantityText.toLongOrNull() ?: 0L
                    val parsedExtraKg = parseDecimalKgInput(extraKgText) ?: 0.0
                    val totalWeightText = formatTotalWeightKg(parsedSak, sackWeightKg, parsedExtraKg)
                    val summaryLine = if (parsedExtraKg > 1e-6) {
                        "Total stok: $parsedSak sak + ${formatKgDecimal(parsedExtraKg)} = $totalWeightText (1 sak = $sackWeightKg kg)"
                    } else {
                        "Total stok: $parsedSak sak = $totalWeightText (1 sak = $sackWeightKg kg)"
                    }
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    TransactionDateField(
                        selectedDayKey = selectedDayKey,
                        todayKey = todayKey,
                        onSelectDayKey = { selectedDayKey = it },
                        label = "Tanggal Tambah Barang",
                        enabled = !isSaving,
                        testTag = "item_date_picker",
                    )
                }

                OutlinedTextField(
                    value = minStockText,
                    onValueChange = { input ->
                        minStockText = input.filter { it.isDigit() }
                        validationError = null
                    },
                    label = { Text(if (useSackUnit) "Batas Minimum (sak) *" else "Batas Minimum *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = minStockText,
                            enabled = !isSaving,
                            onClear = {
                                minStockText = ""
                                validationError = null
                            },
                        )
                        .testTag("item_min_stock_input"),
                )

                if (isEdit && (useSackUnit || existingItem!!.extraKg > 1e-6)) {
                    Text(
                        text = "Stok saat ini: ${formatStockDisplay(existingItem!!.quantity, existingItem.extraKg, useSackUnit)} (${formatTotalWeightKg(existingItem.quantity, sackWeightKg, existingItem.extraKg)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        priceText = input.filter { it.isDigit() }
                        validationError = null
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
                            value = priceText,
                            enabled = !isSaving,
                            onClear = {
                                priceText = ""
                                validationError = null
                            },
                        )
                        .testTag("item_price_input"),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        if (it.length <= 300) notes = it
                        validationError = null
                    },
                    label = { Text("Catatan") },
                    placeholder = { Text("Lokasi rak, supplier, atau info tambahan") },
                    minLines = 2,
                    maxLines = 3,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = notes,
                            enabled = !isSaving,
                            onClear = {
                                notes = ""
                                validationError = null
                            },
                        )
                        .testTag("item_notes_input"),
                )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val qty = if (isEdit) existingItem!!.quantity else quantityText.ifBlank { "0" }.toLongOrNull()
                    val extraKg = if (isEdit) existingItem!!.extraKg else parseDecimalKgInput(extraKgText)
                    val min = minStockText.toLongOrNull()
                    val price = priceText.ifBlank { "0" }.toLongOrNull()

                    validationError = when {
                        cleanName.isEmpty() -> "Nama barang wajib diisi."
                        qty == null || qty !in 0L..10_000_000L -> "Jumlah stok sak harus 0 – 10.000.000."
                        extraKg == null || extraKg < 0.0 || extraKg > 10_000_000.0 -> "Stok kg harus 0 – 10.000.000 (contoh: 0,5 atau 1/2)."
                        min == null || min !in 0L..1_000_000L -> "Batas minimum harus 0 – 1.000.000."
                        price == null || price !in 0L..100_000_000_000L -> "Harga tidak valid."
                        else -> null
                    }
                    if (validationError == null) {
                        onSave(
                            cleanName,
                            sku.trim(),
                            qty!!,
                            extraKg!!,
                            min!!,
                            price!!,
                            notes.trim(),
                            if (isEdit) null else resolveWriteTimestamp(selectedDayKey, todayKey),
                        )
                    }
                },
                enabled = !isSaving,
                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_item_button"),
            ) {
                Text(
                    text = when {
                        isSaving -> "Menyimpan..."
                        isEdit -> "Simpan Perubahan"
                        else -> "Tambahkan ke Inventaris"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockAdjustDialog(
    item: StockItem,
    initialType: MovementType,
    isSaving: Boolean,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    initialDayKey: CalendarDayKey = todayCalendarDayKey(),
    onDismiss: () -> Unit,
    onConfirm: (type: MovementType, delta: Long, note: String, transactionDate: Timestamp?) -> Unit,
) {
    val todayKey = rememberCurrentDayKey()
    var selectedDayKey by rememberSaveable(
        item.id,
        initialType.name,
        initialDayKey.year,
        initialDayKey.month0,
        initialDayKey.day,
        stateSaver = CalendarDayKeySaver,
    ) {
        mutableStateOf(if (initialDayKey > todayKey) todayKey else initialDayKey)
    }
    var selectedType by rememberSaveable(item.id, initialType.name) { mutableStateOf(initialType) }
    var amountText by rememberSaveable(item.id, initialType.name) {
        mutableStateOf(if (initialType == MovementType.ADJUST) item.quantity.toString() else "1")
    }
    var note by rememberSaveable(item.id, initialType.name) { mutableStateOf("") }
    var errorMsg by rememberSaveable(item.id, initialType.name) { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val computedDelta = when (selectedType) {
        MovementType.IN -> parsedAmount
        MovementType.OUT -> -parsedAmount
        MovementType.ADJUST -> parsedAmount - item.quantity
    }
    val projectedQty = item.quantity + computedDelta

    val dialogShape = fluentDialogShape()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        tonalElevation = fluentDialogElevation(),
        containerColor = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fluentDialogBorderModifier(dialogShape),
        title = {
            Column {
                Text(
                    text = "Atur Stok Barang",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MovementType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    errorMsg = null
                                    amountText = if (type == MovementType.ADJUST) {
                                        item.quantity.toString()
                                    } else {
                                        "1"
                                    }
                                },
                                label = { Text(type.label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            amountText = input.filter { it.isDigit() }
                            errorMsg = null
                        },
                        label = {
                            val unitSuffix = if (useSackUnit) " (sak)" else ""
                            Text(
                                when (selectedType) {
                                    MovementType.IN -> "Jumlah Masuk$unitSuffix"
                                    MovementType.OUT -> "Jumlah Keluar$unitSuffix"
                                    MovementType.ADJUST -> "Stok Akhir Baru$unitSuffix"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearOnPress(
                                value = amountText,
                                enabled = !isSaving,
                                onClear = {
                                    amountText = ""
                                    errorMsg = null
                                },
                            )
                            .testTag("adjust_amount_input"),
                    )

                    if (selectedType != MovementType.ADJUST) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1L, 5L, 10L, 25L).forEach { quick ->
                                FilterChip(
                                    selected = parsedAmount == quick,
                                    onClick = {
                                        amountText = quick.toString()
                                        errorMsg = null
                                    },
                                    label = {
                                        Text(if (selectedType == MovementType.IN) "+$quick" else "-$quick")
                                    },
                                )
                            }
                        }
                    }

                    val previewShape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                    val isDark = isDarkAppTheme()
                    Surface(
                        shape = previewShape,
                        color = if (projectedQty < 0 && !isDark) {
                            fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.78f)
                        } else if (projectedQty < 0) {
                            fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                        } else {
                            fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
                        },
                        border = if (projectedQty < 0 && isDark) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
                        } else {
                            null
                        },
                    contentColor = when {
                        projectedQty < 0 && isDark -> MaterialTheme.colorScheme.error
                        projectedQty < 0 -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(previewShape),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (useSackUnit) {
                                "Saat ini: ${item.quantity} sak"
                            } else {
                                "Stok saat ini: ${item.quantity}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = if (useSackUnit) {
                                "→ $projectedQty sak (${formatTotalWeightKg(projectedQty.coerceAtLeast(0L), sackWeightKg)})"
                            } else {
                                "→ $projectedQty"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (projectedQty < 0) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 250) note = it },
                    label = { Text("Keterangan (opsional)") },
                    placeholder = {
                        Text(
                            when (selectedType) {
                                MovementType.IN -> "Contoh: Restok dari supplier"
                                MovementType.OUT -> "Contoh: Terjual / pengiriman"
                                MovementType.ADJUST -> "Contoh: Hasil stok opname"
                            }
                        )
                    },
                    singleLine = true,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = note,
                            enabled = !isSaving,
                            onClear = { note = "" },
                        ),
                )

                TransactionDateField(
                    selectedDayKey = selectedDayKey,
                    todayKey = todayKey,
                    onSelectDayKey = { selectedDayKey = it },
                    enabled = !isSaving,
                    testTag = "adjust_date_picker",
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull()
                    errorMsg = when {
                        amount == null -> "Masukkan jumlah yang valid."
                        selectedType != MovementType.ADJUST && amount <= 0L ->
                            "Jumlah harus lebih dari 0."
                        computedDelta == 0L ->
                            "Stok tidak mengalami perubahan."
                        projectedQty < 0L ->
                            "Stok tidak mencukupi (tersedia ${item.quantity})."
                        projectedQty > 10_000_000L ->
                            "Total stok melebihi batas maksimum."
                        else -> null
                    }
                    if (errorMsg == null) {
                        val defaultNote = when (selectedType) {
                            MovementType.IN -> "Penambahan stok"
                            MovementType.OUT -> "Pengurangan stok"
                            MovementType.ADJUST -> "Penyesuaian stok opname"
                        }
                        onConfirm(
                            selectedType,
                            computedDelta,
                            note.trim().ifBlank { defaultNote },
                            resolveWriteTimestamp(selectedDayKey, todayKey),
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_adjust_button"),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditMovementDialog(
    movement: StockMovement,
    linkedItem: StockItem?,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        newType: MovementType,
        newDelta: Long,
        newNote: String,
        newCreatedAt: Timestamp?,
        newUsedKg: Double?,
    ) -> Unit,
) {
    val todayKey = rememberCurrentDayKey()
    val initialDayKey = remember(movement.id, todayKey) {
        val d = timestampToDayKey(movement.createdAt) ?: todayKey
        if (d > todayKey) todayKey else d
    }
    var selectedDayKey by rememberSaveable(movement.id, stateSaver = CalendarDayKeySaver) {
        mutableStateOf(initialDayKey)
    }

    val isSaleLinked = remember(movement.id) { movement.note.trim().startsWith("Penjualan ") }
    val oldUsedKg = remember(movement.id) {
        if (!isSaleLinked && isManualRawRemainingMovement(movement)) {
            extractMovementUsedKg(movement)
        } else {
            null
        }
    }
    val isManualKgMovement = oldUsedKg != null

    var selectedType by rememberSaveable(movement.id) { mutableStateOf(movement.typeEnum) }
    var amountText by rememberSaveable(movement.id) {
        mutableStateOf(
            when {
                movement.typeEnum == MovementType.ADJUST -> movement.newQty.toString()
                else -> kotlin.math.abs(movement.delta).coerceAtLeast(1L).toString()
            }
        )
    }
    var usedKgText by rememberSaveable(movement.id) {
        mutableStateOf(oldUsedKg?.let(::formatKgValue).orEmpty())
    }
    var noteText by rememberSaveable(movement.id) {
        val clean = if (isManualKgMovement) {
            movement.note
                .replace(Regex("""\s*\[-\d+(?:[.,]\d+)?\s*kg bahan baku\]$"""), "")
                .trim()
        } else {
            movement.note
        }
        mutableStateOf(clean)
    }
    var errorMsg by rememberSaveable(movement.id) { mutableStateOf<String?>(null) }

    val safeSackWeight = sackWeightKg.coerceAtLeast(1).toDouble()
    val unitSuffix = if (useSackUnit) " (sak)" else ""

    val parsedAmount = amountText.toLongOrNull()
    val computedDelta = when (selectedType) {
        MovementType.IN -> parsedAmount ?: 0L
        MovementType.OUT -> -(parsedAmount ?: 0L)
        MovementType.ADJUST -> (parsedAmount ?: movement.previousQty) - movement.previousQty
    }
    val currentItemSak = linkedItem?.quantity ?: movement.newQty
    val projectedItemSak = currentItemSak + (computedDelta - movement.delta)

    val parsedUsedKg = if (isManualKgMovement) parseDecimalKgInput(usedKgText) else null
    val restoredTotalKg = remember(linkedItem, oldUsedKg, safeSackWeight) {
        val currentKg = linkedItem?.totalWeightKg(safeSackWeight.toInt())
            ?: (movement.newQty * safeSackWeight)
        roundKgValue(currentKg + (oldUsedKg ?: 0.0))
    }
    val projectedRemainingKg = parsedUsedKg?.let { roundKgValue((restoredTotalKg - it).coerceAtLeast(0.0)) }

    val dialogShape = fluentDialogShape()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = dialogShape,
        tonalElevation = fluentDialogElevation(),
        containerColor = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fluentDialogBorderModifier(dialogShape),
        title = {
            Column {
                Text(
                    text = "Edit Mutasi Stok",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = movement.itemName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        isSaleLinked -> {
                            val noteShape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                            val isDark = isDarkAppTheme()
                            Surface(
                                shape = noteShape,
                                color = if (isDark) {
                                    fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                                } else {
                                    fluentGlassAlpha(MaterialTheme.colorScheme.secondaryContainer, 0.68f)
                                },
                                border = if (isDark) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fluentSurfaceBorder(noteShape),
                            ) {
                                Text(
                                    text = "Mutasi ini tercatat otomatis dari Penjualan. Untuk mengubah jumlah kg, edit transaksi di menu Penjualan. Di sini Anda dapat memperbarui catatan dan tanggal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        isManualKgMovement -> {
                            OutlinedTextField(
                                value = usedKgText,
                                onValueChange = { input ->
                                    usedKgText = sanitizeDecimalKgInput(input)
                                    errorMsg = null
                                },
                                label = { Text("Bahan Baku Terpakai (kg)") },
                                suffix = { Text("kg") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                                colors = glassTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clearOnPress(
                                        value = usedKgText,
                                        enabled = !isSaving,
                                        onClear = {
                                            usedKgText = ""
                                            errorMsg = null
                                        },
                                    )
                                    .testTag("edit_movement_used_kg_input"),
                            )

                            if (parsedUsedKg != null && projectedRemainingKg != null) {
                                val exceeds = parsedUsedKg > restoredTotalKg + 1e-6
                                val isDark = isDarkAppTheme()
                                val kgPreviewShape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                                Surface(
                                    shape = kgPreviewShape,
                                    color = if (exceeds && !isDark) {
                                        fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.78f)
                                    } else if (exceeds) {
                                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    } else {
                                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
                                    },
                                    border = if (exceeds && isDark) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
                                    } else {
                                        null
                                    },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fluentSurfaceBorder(kgPreviewShape),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Tersedia: ${formatKgDecimal(restoredTotalKg)}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = if (exceeds) {
                                            "Melebihi stok"
                                        } else {
                                            "Sisa → ${formatKgDecimal(projectedRemainingKg)}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            exceeds && isDark -> MaterialTheme.colorScheme.error
                                            exceeds -> MaterialTheme.colorScheme.onErrorContainer
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MovementType.entries.forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = {
                                        selectedType = type
                                        errorMsg = null
                                        if (type == MovementType.ADJUST && parsedAmount == null) {
                                            amountText = movement.newQty.toString()
                                        }
                                    },
                                    label = { Text(type.label) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                amountText = input.filter { it.isDigit() }
                                errorMsg = null
                            },
                            label = {
                                Text(
                                    when (selectedType) {
                                        MovementType.IN -> "Jumlah Masuk$unitSuffix"
                                        MovementType.OUT -> "Jumlah Keluar$unitSuffix"
                                        MovementType.ADJUST -> "Stok Akhir Mutasi$unitSuffix"
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            colors = glassTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clearOnPress(
                                    value = amountText,
                                    enabled = !isSaving,
                                    onClear = {
                                        amountText = ""
                                        errorMsg = null
                                    },
                                )
                                .testTag("edit_movement_amount_input"),
                        )

                        val sakPreviewShape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                        val isDark = isDarkAppTheme()
                        Surface(
                            shape = sakPreviewShape,
                            color = if (projectedItemSak < 0L && !isDark) {
                                fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.78f)
                            } else if (projectedItemSak < 0L) {
                                fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                            } else {
                                fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
                            },
                            border = if (projectedItemSak < 0L && isDark) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .fluentSurfaceBorder(sakPreviewShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (useSackUnit) "Stok barang: $currentItemSak sak" else "Stok barang: $currentItemSak",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = if (useSackUnit) "→ $projectedItemSak sak" else "→ $projectedItemSak",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (projectedItemSak < 0L) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = {
                        if (it.length <= 250) noteText = it
                        errorMsg = null
                    },
                    label = { Text("Keterangan") },
                    singleLine = true,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = noteText,
                            enabled = !isSaving,
                            onClear = {
                                noteText = ""
                                errorMsg = null
                            },
                        )
                        .testTag("edit_movement_note_input"),
                )

                TransactionDateField(
                    selectedDayKey = selectedDayKey,
                    todayKey = todayKey,
                    onSelectDayKey = { selectedDayKey = it },
                    enabled = !isSaving,
                    testTag = "edit_movement_date_picker",
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetTimestamp = dayKeyToTransactionTimestamp(selectedDayKey, movement.createdAt)
                    when {
                        isSaleLinked -> {
                            onConfirm(
                                movement.typeEnum,
                                movement.delta,
                                noteText.trim().ifBlank { movement.note },
                                targetTimestamp,
                                null,
                            )
                        }
                        isManualKgMovement -> {
                            val kg = parseDecimalKgInput(usedKgText)
                            errorMsg = when {
                                kg == null || kg < 0.01 || kg > 10_000_000.0 ->
                                    "Pemakaian harus antara 0,01 – 10.000.000 kg."
                                kg > restoredTotalKg + 1e-6 ->
                                    "Pemakaian melebihi stok tersedia (${formatKgDecimal(restoredTotalKg)})."
                                else -> null
                            }
                            if (errorMsg == null && kg != null) {
                                onConfirm(
                                    MovementType.OUT,
                                    movement.delta,
                                    noteText.trim().ifBlank { "Update sisa stok" },
                                    targetTimestamp,
                                    kg,
                                )
                            }
                        }
                        else -> {
                            val amount = amountText.toLongOrNull()
                            errorMsg = when {
                                amount == null -> "Masukkan jumlah yang valid."
                                selectedType != MovementType.ADJUST && amount <= 0L ->
                                    "Jumlah harus lebih dari 0."
                                computedDelta == 0L ->
                                    "Mutasi tidak menghasilkan perubahan stok."
                                projectedItemSak < 0L ->
                                    "Stok barang tidak mencukupi (tersedia $currentItemSak)."
                                projectedItemSak > 10_000_000L ->
                                    "Total stok melebihi batas maksimum."
                                else -> null
                            }
                            if (errorMsg == null) {
                                val defaultNote = when (selectedType) {
                                    MovementType.IN -> "Penambahan stok"
                                    MovementType.OUT -> "Pengurangan stok"
                                    MovementType.ADJUST -> "Penyesuaian stok opname"
                                }
                                onConfirm(
                                    selectedType,
                                    computedDelta,
                                    noteText.trim().ifBlank { defaultNote },
                                    targetTimestamp,
                                    null,
                                )
                            }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("edit_movement_save_button"),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
            ) {
                Text("Batal")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualRawRemainingStockDialog(
    rawItems: List<StockItem>,
    movements: List<StockMovement> = emptyList(),
    sackWeightKg: Int,
    isSaving: Boolean,
    initialDayKey: CalendarDayKey = todayCalendarDayKey(),
    onDismiss: () -> Unit,
    onConfirm: (rawItem: StockItem, remainingTotalKg: Double, note: String, transactionDate: Timestamp?) -> Unit,
    onResetLastInput: (rawItem: StockItem, movement: StockMovement) -> Unit = { _, _ -> },
) {
    val todayKey = rememberCurrentDayKey()
    var selectedDayKey by rememberSaveable(
        initialDayKey.year,
        initialDayKey.month0,
        initialDayKey.day,
        stateSaver = CalendarDayKeySaver,
    ) {
        mutableStateOf(if (initialDayKey > todayKey) todayKey else initialDayKey)
    }
    var selectedItemId by rememberSaveable {
        mutableStateOf(
            rawItems.firstOrNull { it.totalWeightKg(sackWeightKg) > 0.0 }?.id
                ?: rawItems.firstOrNull()?.id.orEmpty()
        )
    }
    val selectedItem = rawItems.firstOrNull { it.id == selectedItemId } ?: rawItems.firstOrNull()
    if (selectedItem == null) return

    val initialSakText = selectedItem.quantity.toString()
    val initialKgText = if (selectedItem.extraKg > 1e-6) formatKgValue(selectedItem.extraKg) else ""
    var sakText by rememberSaveable(selectedItem.id) {
        mutableStateOf(initialSakText)
    }
    var kgText by rememberSaveable(selectedItem.id) {
        mutableStateOf(initialKgText)
    }
    var note by rememberSaveable(selectedItem.id) { mutableStateOf("") }
    var errorMsg by rememberSaveable(selectedItem.id) {
        mutableStateOf<String?>(null)
    }

    val safeSackWeight = sackWeightKg.coerceAtLeast(1)
    val currentTotalKg = selectedItem.totalWeightKg(safeSackWeight)
    val latestRemainingMovement = remember(movements, selectedItem.id) {
        findLatestManualRawRemainingMovement(movements, selectedItem.id)
    }
    val lastUsedKg = remember(latestRemainingMovement) {
        latestRemainingMovement?.let(::extractMovementUsedKg)
    }
    val isFormModified = sakText != initialSakText || kgText != initialKgText || note.isNotEmpty()
    val canReset = !isSaving && (isFormModified || latestRemainingMovement != null)

    val parsedSak = sakText.ifBlank { "0" }.toLongOrNull()
    val parsedKg = parseDecimalKgInput(kgText)
    val remainingTotalKg = if (parsedSak != null && parsedKg != null) {
        roundKg((parsedSak * safeSackWeight.toDouble()) + parsedKg)
    } else {
        null
    }
    val isExceedingCurrent = remainingTotalKg != null && remainingTotalKg > currentTotalKg + 1e-6
    val plan = calculateRawRemainingStockPlan(
        currentTotalKg = currentTotalKg,
        remainingTotalKg = remainingTotalKg ?: currentTotalKg,
        sackWeightKg = safeSackWeight,
    )

    val dialogShape = fluentDialogShape()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = dialogShape,
        tonalElevation = fluentDialogElevation(),
        containerColor = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fluentDialogBorderModifier(dialogShape),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Input Sisa Stok Bahan Baku",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Selisih dari stok saat ini otomatis dicatat ke bahan baku terpakai (1 sak = $safeSackWeight kg)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                if (rawItems.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Nama Bahan Baku",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rawItems.forEach { raw ->
                                FilterChip(
                                    selected = raw.id == selectedItem.id,
                                    onClick = {
                                        selectedItemId = raw.id
                                    },
                                    label = { Text(raw.name) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = selectedItem.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = "Stok saat ini: ${formatStockDisplay(selectedItem.quantity, selectedItem.extraKg, true)} (${formatKgDecimal(currentTotalKg)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = sakText,
                        onValueChange = { input ->
                            sakText = input.filter { it.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("Sisa (Sak)") },
                        placeholder = { Text("0") },
                        suffix = { Text("sak") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .clearOnPress(
                                value = sakText,
                                enabled = !isSaving,
                                onClear = {
                                    sakText = ""
                                    errorMsg = null
                                },
                            )
                            .testTag("manual_remaining_sak_input"),
                    )

                    OutlinedTextField(
                        value = kgText,
                        onValueChange = { input ->
                            kgText = sanitizeDecimalKgInput(input)
                            errorMsg = null
                        },
                        label = { Text("Sisa (Kg)") },
                        placeholder = { Text("0,5 / 1/2") },
                        suffix = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        colors = glassTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .clearOnPress(
                                value = kgText,
                                enabled = !isSaving,
                                onClear = {
                                    kgText = ""
                                    errorMsg = null
                                },
                            )
                            .testTag("manual_remaining_kg_input"),
                    )
                }

                val remPreviewShape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                val isDark = isDarkAppTheme()
                Surface(
                    shape = remPreviewShape,
                    color = if (isExceedingCurrent && !isDark) {
                        fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.78f)
                    } else if (isExceedingCurrent) {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    } else {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
                    },
                    border = if (isExceedingCurrent && isDark) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
                    } else {
                        null
                    },
                    contentColor = when {
                        isExceedingCurrent && isDark -> MaterialTheme.colorScheme.error
                        isExceedingCurrent -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(remPreviewShape),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sisa Stok Baru",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isExceedingCurrent) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = if (remainingTotalKg != null) {
                                    formatKgDecimal(remainingTotalKg)
                                } else {
                                    "-"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Otomatis Terpakai",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isExceedingCurrent) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = when {
                                    remainingTotalKg == null -> "-"
                                    isExceedingCurrent -> "Melebihi stok"
                                    else -> formatKgDecimal(plan.usedKg)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isExceedingCurrent) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        if (it.length <= 180) note = it
                        errorMsg = null
                    },
                    label = { Text("Keterangan (opsional)") },
                    placeholder = { Text("Contoh: Cek sisa stok sore") },
                    singleLine = true,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    colors = glassTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearOnPress(
                            value = note,
                            enabled = !isSaving,
                            onClear = {
                                note = ""
                                errorMsg = null
                            },
                        )
                        .testTag("manual_remaining_note_input"),
                )

                TransactionDateField(
                    selectedDayKey = selectedDayKey,
                    todayKey = todayKey,
                    onSelectDayKey = { selectedDayKey = it },
                    enabled = !isSaving,
                    testTag = "manual_remaining_date_picker",
                )

                if (latestRemainingMovement != null && lastUsedKg != null) {
                    val resetBannerShape = fluentCardShape(defaultRadius = 10.dp, fluentRadius = 6.dp)
                    val isDarkBanner = isDarkAppTheme()
                    Surface(
                        shape = resetBannerShape,
                        color = if (isDarkBanner) {
                            fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                        } else {
                            fluentGlassAlpha(MaterialTheme.colorScheme.secondaryContainer, 0.72f)
                        },
                        border = if (isDarkBanner) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                        } else {
                            null
                        },
                        contentColor = if (isDarkBanner) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .fluentSurfaceBorder(resetBannerShape),
                    ) {
                        Text(
                            text = if (isFormModified) {
                                "Ketuk Reset untuk mengembalikan isian, atau ketuk lagi untuk mengembalikan stok sebelum input (-${formatKgDecimal(lastUsedKg)})."
                            } else {
                                "Input sisa stok terakhir (-${formatKgDecimal(lastUsedKg)}). Ketuk Reset untuk kembali ke stok semula."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDarkBanner) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeSak = parsedSak
                    val safeKg = parsedKg
                    val computedRemaining = if (safeSak != null && safeKg != null) {
                        roundKg((safeSak * safeSackWeight.toDouble()) + safeKg)
                    } else {
                        null
                    }
                    val computedUsed = if (computedRemaining != null) {
                        roundKg(currentTotalKg - computedRemaining)
                    } else {
                        0.0
                    }
                    errorMsg = when {
                        currentTotalKg <= 0.0 ->
                            "Stok ${selectedItem.name} saat ini kosong (0 kg)."
                        safeSak == null || safeSak < 0L ->
                            "Jumlah sak sisa stok tidak valid."
                        safeKg == null || safeKg < 0.0 ->
                            "Jumlah kg sisa stok tidak valid (contoh: 0,5 atau 1/2)."
                        computedRemaining == null || computedRemaining < 0.0 ->
                            "Sisa stok tidak valid."
                        computedRemaining > 10_000_000.0 ->
                            "Sisa stok maksimal 10.000.000 kg."
                        computedRemaining > currentTotalKg + 1e-6 ->
                            "Sisa stok melebihi stok saat ini (${formatKgDecimal(currentTotalKg)})."
                        computedUsed < 0.01 ->
                            "Masukkan sisa stok lebih kecil dari stok saat ini (minimal selisih 0,01 kg)."
                        else -> null
                    }
                    if (errorMsg == null && computedRemaining != null) {
                        onConfirm(
                            selectedItem,
                            computedRemaining,
                            note.trim(),
                            resolveWriteTimestamp(selectedDayKey, todayKey),
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("manual_remaining_save_button"),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        if (isFormModified) {
                            sakText = initialSakText
                            kgText = initialKgText
                            note = ""
                            errorMsg = null
                        } else if (latestRemainingMovement != null) {
                            note = ""
                            errorMsg = null
                            onResetLastInput(selectedItem, latestRemainingMovement)
                        }
                    },
                    enabled = canReset,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manual_remaining_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manual_remaining_cancel_button"),
                ) {
                    Text("Batal")
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailSheet(
    item: StockItem,
    totalRawKg: Double = 0.0,
    confirmBeforeDelete: Boolean = true,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    onDismiss: () -> Unit,
    onAdjustStock: (MovementType) -> Unit,
    onEditDetails: () -> Unit,
    onDeleteItem: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    val calculatedFinishedKgExact = calculateFinishedStockKgExact(totalRawKg)
    val calculatedFinishedKgLong = calculateFinishedStockKgLong(totalRawKg)
    val effectiveStatus = item.effectiveStockStatus(calculatedFinishedKgLong)

    val sheetShape = fluentSheetShape()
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
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (item.sku.isNotBlank()) {
                            Surface(
                                shape = fluentControlShape(defaultRadius = 8.dp, fluentRadius = 4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.66f),
                            ) {
                                Text(
                                    text = item.sku,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup detail")
                    }
                }

                val detailCardShape = fluentCardShape(defaultRadius = 18.dp, fluentRadius = 8.dp)
                Surface(
                    shape = detailCardShape,
                    color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(detailCardShape),
                ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stok Tersedia",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (item.isFinishedGood) {
                                Text(
                                    text = formatKgDecimal(calculatedFinishedKgExact),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Mengikuti bahan baku (${formatKgDecimal(totalRawKg)} • rasio 0,8:1)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Text(
                                    text = formatStockDisplay(item.quantity, item.extraKg, useSackUnit),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (useSackUnit || item.extraKg > 1e-6) {
                                    Text(
                                        text = "Total berat: ${formatTotalWeightKg(item.quantity, sackWeightKg, item.extraKg)} ($sackWeightKg kg/sak)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StockStatusBadge(status = effectiveStatus)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DetailMetric("Harga", formatRupiah(item.price))
                        DetailMetric(
                            "Total Nilai",
                            formatRupiah(
                                if (item.isFinishedGood) calculatedFinishedKgLong * item.price
                                else item.totalValue
                            ),
                        )
                        DetailMetric(
                            "Batas Min",
                            when {
                                item.isFinishedGood -> "${item.minStock} kg"
                                useSackUnit -> "${item.minStock} sak"
                                else -> item.minStock.toString()
                            },
                        )
                    }
                }
            }

            if (item.notes.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Catatan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (!item.isFinishedGood) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onAdjustStock(MovementType.IN) },
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_stock_in_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Masuk")
                    }

                    Button(
                        onClick = { onAdjustStock(MovementType.OUT) },
                        enabled = item.quantity > 0L,
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_stock_out_button"),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Keluar")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!item.isFinishedGood) {
                    OutlinedButton(
                        onClick = { onAdjustStock(MovementType.ADJUST) },
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Opname")
                    }
                }

                OutlinedButton(
                    onClick = onEditDetails,
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_edit_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }

            TextButton(
                onClick = {
                    if (confirmBeforeDelete) {
                        showDeleteConfirm = true
                    } else {
                        onDeleteItem()
                    }
                },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_delete_button"),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hapus Barang dari Inventaris")
            }
        }
        }
    }

    if (showDeleteConfirm) {
        val deleteDialogShape = fluentDialogShape()
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = deleteDialogShape,
            tonalElevation = fluentDialogElevation(),
            containerColor = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fluentDialogBorderModifier(deleteDialogShape),
            title = { Text("Hapus Barang?") },
            text = {
                CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
                    Text("Barang \"${item.name}\" akan dihapus permanen dari katalog stok Anda.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteItem()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun DetailMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun StockStatusBadge(status: StockHealthStatus) {
    val isDark = isDarkAppTheme()
    val (label, lightContainer, lightContent, darkContent) = when (status) {
        StockHealthStatus.HEALTHY -> Quad4(
            "Stok Aman",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            MaterialTheme.colorScheme.tertiary,
        )
        StockHealthStatus.LOW_STOCK -> Quad4(
            "Stok Menipis",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondary,
        )
        StockHealthStatus.OUT_OF_STOCK -> Quad4(
            "Stok Habis",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error,
        )
    }
    val badgeShape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 4.dp)
    Surface(
        shape = badgeShape,
        color = if (isDark) {
            fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.72f)
        } else {
            fluentGlassAlpha(lightContainer, 0.78f)
        },
        modifier = Modifier.glassBlur(shape = badgeShape),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isDark) darkContent else lightContent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

private data class Quad4<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

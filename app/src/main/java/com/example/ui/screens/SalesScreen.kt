package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.glassBlur
import com.example.ui.theme.isDarkAppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseRecord
import com.example.data.SaleRecord
import com.example.data.SalesFinancialSummary
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.UiState
import com.example.data.calculateRawTotalKg
import com.example.data.calculateSalesFinancialSummary
import com.example.data.extractSaleFinishedKg
import com.example.data.extractSaleManualNote
import com.example.data.sortExpensesOldestFirst
import com.example.data.sortSalesOldestFirst
import com.example.ui.components.EditSaleDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.QuickSalePriceDialog
import com.example.ui.components.WorkingDateSelectorCard
import com.example.ui.components.formatKgDecimal
import com.example.ui.components.formatRupiah
import com.google.firebase.Timestamp
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalesScreen(
    itemsState: UiState<List<StockItem>>,
    movementsState: UiState<List<StockMovement>>,
    salesState: UiState<List<SaleRecord>>,
    expensesState: UiState<List<ExpenseRecord>>,
    isSaving: Boolean,
    sackWeightKg: Int = 25,
    selectedDayKey: CalendarDayKey = todayCalendarDayKey(),
    onSelectDayKey: (CalendarDayKey) -> Unit = {},
    onOpenCalendar: (() -> Unit)? = null,
    onRecordQuickSales: (
        item: StockItem,
        unitPrices: List<Long>,
        transactionDate: Timestamp?,
        onComplete: () -> Unit,
    ) -> Unit,
    onUpdateSale: (
        oldSale: SaleRecord,
        newQuantityKg: Double,
        newUnitPrice: Long,
        newTotalPrice: Long,
        newManualNote: String,
        newCreatedAt: Timestamp?,
        onComplete: () -> Unit,
    ) -> Unit,
    onDeleteSale: (SaleRecord) -> Unit,
    onAddExpense: (
        title: String,
        amount: Long,
        note: String,
        transactionDate: Timestamp?,
        onComplete: () -> Unit,
    ) -> Unit,
    onUpdateExpense: (
        oldExpense: ExpenseRecord,
        title: String,
        amount: Long,
        note: String,
        newCreatedAt: Timestamp?,
        onComplete: () -> Unit,
    ) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
    onGoToProduction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedQuickSaleItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingSaleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var editingExpenseId by rememberSaveable { mutableStateOf<String?>(null) }

    val todayKey = rememberCurrentDayKey()
    val activeDayKey = if (selectedDayKey > todayKey) todayKey else selectedDayKey
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val allSales = (salesState as? UiState.Success)?.data.orEmpty()
    val allMovements = (movementsState as? UiState.Success)?.data.orEmpty()
    val dayMovements = remember(allMovements, activeDayKey, todayKey) {
        filterMovementsForDay(allMovements, activeDayKey, todayKey = todayKey)
    }
    val rawExpenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val expenses = remember(rawExpenses, activeDayKey, todayKey) {
        sortExpensesOldestFirst(filterExpensesForDay(rawExpenses, activeDayKey, todayKey = todayKey))
    }
    val itemsById = remember(allItems) {
        allItems.associateBy { it.id }
    }
    val finishedItems = remember(allItems) {
        allItems.filter { it.isFinishedGood }
    }
    val totalRawKg = remember(allItems, sackWeightKg) {
        calculateRawTotalKg(allItems, sackWeightKg)
    }

    when (salesState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = salesState.message,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        is UiState.Success -> {
            val sales = remember(salesState.data, activeDayKey, todayKey) {
                sortSalesOldestFirst(filterSalesForDay(salesState.data, activeDayKey, todayKey = todayKey))
            }
            val financialSummary = remember(sales, allItems, dayMovements, expenses, sackWeightKg) {
                calculateSalesFinancialSummary(
                    sales = sales,
                    items = allItems,
                    movements = dayMovements,
                    expenses = expenses,
                    sackWeightKg = sackWeightKg,
                )
            }
            val totalRevenue = financialSummary.totalRevenue
            val totalUnitsSold = financialSummary.totalSoldKg

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Penjualan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("sales_header"),
                        )
                        val badgeShape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp)
                        val isDark = isDarkAppTheme()
                        Surface(
                            shape = badgeShape,
                            color = when {
                                isDark -> fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.72f)
                                activeDayKey < todayKey -> fluentGlassAlpha(MaterialTheme.colorScheme.secondaryContainer, 0.78f)
                                else -> fluentGlassAlpha(MaterialTheme.colorScheme.primaryContainer, 0.78f)
                            },
                            modifier = Modifier.glassBlur(shape = badgeShape),
                        ) {
                            val badgeLabel = if (sales.isNotEmpty()) {
                                "${formatTodayShortDate(activeDayKey)} • ${sales.size} transaksi"
                            } else {
                                formatTodayShortDate(activeDayKey)
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isDark -> MaterialTheme.colorScheme.onSurface
                                    activeDayKey < todayKey -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                item {
                    WorkingDateSelectorCard(
                        selectedDayKey = activeDayKey,
                        todayKey = todayKey,
                        onSelectDayKey = onSelectDayKey,
                        subtitleText = "${sales.size} penjualan • ${expenses.size} biaya",
                        onOpenCalendar = onOpenCalendar,
                    )
                }

                if (finishedItems.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Bahan Jadi",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                finishedItems.forEach { item ->
                                    Button(
                                        onClick = { selectedQuickSaleItemId = item.id },
                                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("finished_good_sale_button_${item.id}"),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_flat_sales),
                                                    contentDescription = null,
                                                    tint = Color.Unspecified,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = item.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (sales.isEmpty() && expenses.isEmpty() && financialSummary.rawMaterialUsages.isEmpty()) {
                    item {
                        val emptySalesShape = fluentCardShape(defaultRadius = 20.dp)
                        Card(
                            shape = emptySalesShape,
                            colors = CardDefaults.cardColors(
                                containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = fluentCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassBlur(shape = emptySalesShape),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f),
                                    modifier = Modifier.size(58.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_flat_sales),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(34.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.empty_sales_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (finishedItems.isEmpty()) {
                                        "Belum ada bahan jadi yang tersedia. Tambahkan bahan jadi terlebih dahulu."
                                    } else {
                                        "Tekan salah satu tombol bahan jadi di atas untuk mencatat penjualan."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                if (finishedItems.isEmpty()) {
                                    Button(
                                        onClick = onGoToProduction,
                                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("sale_go_to_production_button"),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_flat_production),
                                                    contentDescription = null,
                                                    tint = Color.Unspecified,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text("Buka Menu Bahan Jadi")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            editingExpenseId = null
                                            showExpenseDialog = true
                                        },
                                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("add_expense_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Catat Pengeluaran")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (finishedItems.isEmpty()) {
                        item {
                            Button(
                                onClick = onGoToProduction,
                                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sale_go_to_production_button"),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_flat_production),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Tambah Bahan Jadi")
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Tabel Penjualan",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (sales.isNotEmpty()) {
                                Text(
                                    text = "Geser kanan/kiri",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        SalesTableCard(
                            sales = sales,
                            itemsById = itemsById,
                            totalUnitsSold = totalUnitsSold,
                            totalRevenue = totalRevenue,
                            financialSummary = financialSummary,
                            expenses = expenses,
                            onEditSale = { sale -> editingSaleId = sale.id },
                            onDeleteSale = onDeleteSale,
                            onAddExpenseClick = {
                                editingExpenseId = null
                                showExpenseDialog = true
                            },
                            onEditExpense = { exp ->
                                editingExpenseId = exp.id
                                showExpenseDialog = true
                            },
                            onDeleteExpense = onDeleteExpense,
                        )
                    }
                }
            }
        }
    }

    val activeQuickItem = selectedQuickSaleItemId?.let { itemsById[it] }
    if (activeQuickItem != null) {
        QuickSalePriceDialog(
            item = activeQuickItem,
            totalRawKg = totalRawKg,
            isSaving = isSaving,
            initialDayKey = activeDayKey,
            onDismiss = {
                if (!isSaving) selectedQuickSaleItemId = null
            },
            onConfirm = { unitPrices, transactionDate ->
                onRecordQuickSales(activeQuickItem, unitPrices, transactionDate) {
                    selectedQuickSaleItemId = null
                }
            },
        )
    }

    val activeEditSale = editingSaleId?.let { id -> allSales.firstOrNull { it.id == id } }
    if (activeEditSale != null) {
        EditSaleDialog(
            sale = activeEditSale,
            linkedItemUnitPrice = itemsById[activeEditSale.itemId]?.price ?: 0L,
            totalRawKg = totalRawKg,
            isSaving = isSaving,
            onDismiss = {
                if (!isSaving) editingSaleId = null
            },
            onConfirm = { newQtyKg, newUnitPrice, newTotalPrice, newManualNote, newCreatedAt ->
                onUpdateSale(
                    activeEditSale,
                    newQtyKg,
                    newUnitPrice,
                    newTotalPrice,
                    newManualNote,
                    newCreatedAt,
                ) {
                    editingSaleId = null
                }
            },
        )
    }

    if (showExpenseDialog) {
        val activeExpense = editingExpenseId?.let { id -> rawExpenses.firstOrNull { it.id == id } }
        ExpenseFormDialog(
            existingExpense = activeExpense,
            isSaving = isSaving,
            initialDayKey = activeDayKey,
            onDismiss = {
                if (!isSaving) {
                    showExpenseDialog = false
                    editingExpenseId = null
                }
            },
            onConfirm = { title, amount, note, transactionDate ->
                if (activeExpense == null) {
                    onAddExpense(title, amount, note, transactionDate) {
                        showExpenseDialog = false
                        editingExpenseId = null
                    }
                } else {
                    onUpdateExpense(activeExpense, title, amount, note, transactionDate) {
                        showExpenseDialog = false
                        editingExpenseId = null
                    }
                }
            },
        )
    }
}

private data class PreparedSaleRow(
    val sale: SaleRecord,
    val priceText: String,
    val qtyText: String,
    val totalText: String,
    val noteText: String,
)

private data class SalesTableColumnWidths(
    val nameMinWidth: Dp,
    val priceMinWidth: Dp,
    val qtyMinWidth: Dp,
    val totalMinWidth: Dp,
    val noteMinWidth: Dp,
    val actionWidth: Dp,
)

private data class PreparedRawUsageRow(
    val name: String,
    val priceText: String,
    val qtyText: String,
    val totalText: String,
    val noteText: String,
)

@Composable
private fun SalesTableCard(
    sales: List<SaleRecord>,
    itemsById: Map<String, StockItem>,
    totalUnitsSold: Double,
    totalRevenue: Long,
    financialSummary: SalesFinancialSummary,
    expenses: List<ExpenseRecord>,
    onEditSale: (SaleRecord) -> Unit,
    onDeleteSale: (SaleRecord) -> Unit,
    onAddExpenseClick: () -> Unit,
    onEditExpense: (ExpenseRecord) -> Unit,
    onDeleteExpense: (ExpenseRecord) -> Unit,
) {
    val horizontalScrollState = rememberScrollState()
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val cellStyle = MaterialTheme.typography.titleMedium
    val actionLabelStyle = MaterialTheme.typography.labelLarge

    val preparedSales = remember(sales, itemsById) {
        val quickKgRegex = Regex("""^\d+(?:[.,]\d+)?\s*kg(?:\s*•\s*.*)?$""")
        sales.map { sale ->
            val finishedKg = extractSaleFinishedKg(sale)
            val manualNote = extractSaleManualNote(sale)
            val cleanNote = sale.note.trim()
            val isQuickNoteKg = cleanNote.matches(quickKgRegex)
            val displayUnitPrice = if (isQuickNoteKg) {
                val linkedPrice = itemsById[sale.itemId]?.price ?: 0L
                when {
                    linkedPrice > 0L -> linkedPrice
                    finishedKg > 0.0 -> (sale.totalPrice.toDouble() / finishedKg).roundToLong()
                    else -> sale.unitPrice
                }
            } else {
                sale.unitPrice
            }
            PreparedSaleRow(
                sale = sale,
                priceText = formatRupiah(displayUnitPrice),
                qtyText = formatKgDecimal(finishedKg),
                totalText = formatRupiah(sale.totalPrice),
                noteText = manualNote,
            )
        }
    }

    val preparedRawUsages = remember(financialSummary.rawMaterialUsages) {
        financialSummary.rawMaterialUsages.map { usage ->
            val unitPerKg = if (usage.estimatedCostRupiah > 0L && usage.totalUsedKg > 0.0) {
                formatRupiah((usage.estimatedCostRupiah.toDouble() / usage.totalUsedKg).roundToLong())
            } else {
                ""
            }
            PreparedRawUsageRow(
                name = usage.itemName,
                priceText = unitPerKg,
                qtyText = formatKgDecimal(usage.totalUsedKg),
                totalText = if (usage.estimatedCostRupiah > 0L) formatRupiah(usage.estimatedCostRupiah) else "",
                noteText = "Bahan baku terpakai",
            )
        }
    }

    val salesTotalQtyText = remember(totalUnitsSold) { formatKgDecimal(totalUnitsSold) }
    val salesTotalRevenueText = remember(totalRevenue) { formatRupiah(totalRevenue) }
    val rawTotalQtyText = remember(financialSummary.totalRawUsedKg) { formatKgDecimal(financialSummary.totalRawUsedKg) }
    val rawTotalCostText = remember(financialSummary.rawMaterialCostTotal) {
        if (financialSummary.rawMaterialCostTotal > 0L) formatRupiah(financialSummary.rawMaterialCostTotal) else ""
    }
    val rawCountNoteText = remember(financialSummary.rawMaterialUsages.size) {
        "${financialSummary.rawMaterialUsages.size} jenis"
    }
    val totalExpensesText = remember(financialSummary.totalExpenses) { formatRupiah(financialSummary.totalExpenses) }
    val profitLabelText = if (financialSummary.profit >= 0L) "Laba" else "Rugi"
    val profitAmountText = remember(financialSummary.profit) { formatRupiah(financialSummary.profit) }

    val (
        nameMinWidth,
        priceMinWidth,
        qtyMinWidth,
        totalMinWidth,
        noteMinWidth,
        actionWidth,
    ) = remember(
        preparedSales,
        preparedRawUsages,
        expenses,
        salesTotalQtyText,
        salesTotalRevenueText,
        rawTotalQtyText,
        rawTotalCostText,
        rawCountNoteText,
        totalExpensesText,
        profitLabelText,
        profitAmountText,
        cellStyle,
        actionLabelStyle,
        density,
        textMeasurer,
    ) {
        fun measureMaxWidth(
            entries: List<Pair<String, FontWeight>>,
            horizontalPadding: Dp,
            minWidth: Dp = 0.dp,
        ): Dp {
            var maxPx = 0
            for ((text, weight) in entries) {
                if (text.isEmpty()) continue
                val measured = textMeasurer.measure(
                    text = text,
                    style = cellStyle.copy(fontWeight = weight),
                    maxLines = 1,
                    softWrap = false,
                )
                if (measured.size.width > maxPx) {
                    maxPx = measured.size.width
                }
            }
            val measuredDp = with(density) { maxPx.toDp() }
            return maxOf(minWidth, measuredDp + horizontalPadding + 6.dp)
        }

        val nameEntries = buildList {
            add("Nama" to FontWeight.Bold)
            if (preparedSales.isEmpty()) {
                add("Belum ada transaksi" to FontWeight.SemiBold)
            } else {
                preparedSales.forEach { add(it.sale.itemName to FontWeight.SemiBold) }
                add("Total (${preparedSales.size})" to FontWeight.Bold)
            }
            if (preparedRawUsages.isEmpty()) {
                add("Bahan Baku Terpakai" to FontWeight.SemiBold)
            } else {
                preparedRawUsages.forEach { add(it.name to FontWeight.SemiBold) }
                if (preparedRawUsages.size > 1) {
                    add("Total Bahan Baku" to FontWeight.Bold)
                }
            }
            expenses.forEach { add(it.title to FontWeight.SemiBold) }
            add("Pengeluaran" to FontWeight.Bold)
            add(profitLabelText to FontWeight.Bold)
        }

        val priceEntries = buildList {
            add("Harga" to FontWeight.Bold)
            preparedSales.forEach { add(it.priceText to FontWeight.Normal) }
            preparedRawUsages.forEach { add(it.priceText to FontWeight.Normal) }
        }

        val qtyEntries = buildList {
            add("Jumlah" to FontWeight.Bold)
            if (preparedSales.isNotEmpty()) {
                preparedSales.forEach { add(it.qtyText to FontWeight.Medium) }
                add(salesTotalQtyText to FontWeight.Bold)
            }
            if (preparedRawUsages.isEmpty()) {
                add(formatKgDecimal(0.0) to FontWeight.Medium)
            } else {
                preparedRawUsages.forEach { add(it.qtyText to FontWeight.Medium) }
                if (preparedRawUsages.size > 1) {
                    add(rawTotalQtyText to FontWeight.Bold)
                }
            }
        }

        val totalEntries = buildList {
            add("Total" to FontWeight.Bold)
            if (preparedSales.isNotEmpty()) {
                preparedSales.forEach { add(it.totalText to FontWeight.Bold) }
                add(salesTotalRevenueText to FontWeight.Bold)
            }
            preparedRawUsages.forEach { add(it.totalText to FontWeight.Bold) }
            if (preparedRawUsages.size > 1) {
                add(rawTotalCostText to FontWeight.Bold)
            }
            expenses.forEach { add(formatRupiah(it.amount) to FontWeight.Bold) }
            add(totalExpensesText to FontWeight.Bold)
            add(profitAmountText to FontWeight.Bold)
        }

        val noteEntries = buildList {
            add("Keterangan" to FontWeight.Bold)
            preparedSales.forEach { add(it.noteText to FontWeight.Normal) }
            if (preparedRawUsages.isEmpty()) {
                add("Belum ada" to FontWeight.Normal)
            } else {
                preparedRawUsages.forEach { add(it.noteText to FontWeight.Normal) }
                if (preparedRawUsages.size > 1) {
                    add(rawCountNoteText to FontWeight.Normal)
                }
            }
            expenses.forEach { add(it.note.ifBlank { "Pengeluaran" } to FontWeight.Normal) }
        }

        val addButtonTextWidthDp = with(density) {
            textMeasurer.measure(
                text = "Tambah",
                style = actionLabelStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width.toDp()
        }
        val computedActionWidth = maxOf(96.dp, addButtonTextWidthDp + 16.dp + 2.dp + 8.dp + 6.dp)

        SalesTableColumnWidths(
            nameMinWidth = measureMaxWidth(nameEntries, horizontalPadding = 8.dp, minWidth = 80.dp),
            priceMinWidth = measureMaxWidth(priceEntries, horizontalPadding = 16.dp, minWidth = 72.dp),
            qtyMinWidth = measureMaxWidth(qtyEntries, horizontalPadding = 16.dp, minWidth = 68.dp),
            totalMinWidth = measureMaxWidth(totalEntries, horizontalPadding = 16.dp, minWidth = 76.dp),
            noteMinWidth = measureMaxWidth(noteEntries, horizontalPadding = 16.dp, minWidth = 96.dp),
            actionWidth = computedActionWidth,
        )
    }

    val rowChromeWidth = 21.dp // start=12.dp + end=4.dp + 5 * 1.dp VerticalDivider
    val minTableWidth = nameMinWidth + priceMinWidth + qtyMinWidth + totalMinWidth + noteMinWidth + actionWidth + rowChromeWidth

    val isDark = isDarkAppTheme()
    val profitColor = when {
        isDark && financialSummary.profit >= 0L -> MaterialTheme.colorScheme.tertiary
        isDark -> MaterialTheme.colorScheme.error
        financialSummary.profit >= 0L -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val profitContainerColor = when {
        isDark -> fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.72f)
        financialSummary.profit >= 0L -> fluentGlassAlpha(MaterialTheme.colorScheme.tertiaryContainer, 0.78f)
        else -> fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.78f)
    }

    val tableShape = fluentCardShape(defaultRadius = 18.dp)
    Surface(
        shape = tableShape,
        color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = tableShape)
            .testTag("sales_table_card"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val tableWidth = maxOf(maxWidth, minTableWidth)
            val extraWidth = (tableWidth - minTableWidth).coerceAtLeast(0.dp)
            val nameWidth = nameMinWidth + (extraWidth * 0.25f)
            val priceWidth = priceMinWidth + (extraWidth * 0.17f)
            val qtyWidth = qtyMinWidth + (extraWidth * 0.12f)
            val totalWidth = totalMinWidth + (extraWidth * 0.18f)
            val noteWidth = noteMinWidth + (extraWidth * 0.28f)
            val cellDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

            Column(
                modifier = Modifier
                    .horizontalScroll(horizontalScrollState)
                    .width(tableWidth),
            ) {
                val headerBgColor = if (isDark) {
                    fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.68f)
                } else {
                    fluentGlassAlpha(MaterialTheme.colorScheme.primaryContainer, 0.72f)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(headerBgColor)
                        .padding(start = 12.dp, end = 4.dp)
                        .testTag("sales_table_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TableHeaderCell(
                        text = "Nama",
                        modifier = Modifier.width(nameWidth).padding(end = 8.dp, top = 10.dp, bottom = 10.dp),
                        textAlign = TextAlign.Start,
                    )
                    VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                    TableHeaderCell(
                        text = "Harga",
                        modifier = Modifier.width(priceWidth).padding(horizontal = 8.dp, vertical = 10.dp),
                        textAlign = TextAlign.End,
                    )
                    VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                    TableHeaderCell(
                        text = "Jumlah",
                        modifier = Modifier.width(qtyWidth).padding(horizontal = 8.dp, vertical = 10.dp),
                        textAlign = TextAlign.End,
                    )
                    VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                    TableHeaderCell(
                        text = "Total",
                        modifier = Modifier.width(totalWidth).padding(horizontal = 8.dp, vertical = 10.dp),
                        textAlign = TextAlign.End,
                    )
                    VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                    TableHeaderCell(
                        text = "Keterangan",
                        modifier = Modifier.width(noteWidth).padding(horizontal = 8.dp, vertical = 10.dp),
                        textAlign = TextAlign.Start,
                    )
                    VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                    Spacer(Modifier.width(actionWidth))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                if (preparedSales.isEmpty()) {
                    SalesTableGridRow(
                        name = "Belum ada transaksi",
                        price = "",
                        quantity = "",
                        total = "",
                        note = "",
                        nameWidth = nameWidth,
                        priceWidth = priceWidth,
                        qtyWidth = qtyWidth,
                        totalWidth = totalWidth,
                        noteWidth = noteWidth,
                        actionWidth = actionWidth,
                        cellDividerColor = cellDividerColor,
                        nameColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                } else {
                    preparedSales.forEachIndexed { index, row ->
                        val sale = row.sale
                        val rowBackground = if (index % 2 == 1) {
                            fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainer, 0.44f)
                        } else {
                            Color.Transparent
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .background(rowBackground)
                                .padding(start = 12.dp, end = 4.dp)
                                .testTag("sales_table_row_${sale.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sale.itemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(nameWidth).padding(end = 8.dp),
                            )
                            VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                            Text(
                                text = row.priceText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(priceWidth).padding(horizontal = 8.dp),
                            )
                            VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                            Text(
                                text = row.qtyText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(qtyWidth).padding(horizontal = 8.dp),
                            )
                            VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                            Text(
                                text = row.totalText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(totalWidth).padding(horizontal = 8.dp),
                            )
                            VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                            Text(
                                text = row.noteText,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(noteWidth).padding(horizontal = 8.dp),
                            )
                            VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
                            Row(
                                modifier = Modifier.width(actionWidth),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onEditSale(sale) },
                                    modifier = Modifier.testTag("sales_table_edit_${sale.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit penjualan ${sale.itemName}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSale(sale) },
                                    modifier = Modifier.testTag("sales_table_delete_${sale.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Hapus penjualan ${sale.itemName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }

                    SalesTableGridRow(
                        name = "Total (${preparedSales.size})",
                        price = "",
                        quantity = salesTotalQtyText,
                        total = salesTotalRevenueText,
                        note = "",
                        nameWidth = nameWidth,
                        priceWidth = priceWidth,
                        qtyWidth = qtyWidth,
                        totalWidth = totalWidth,
                        noteWidth = noteWidth,
                        actionWidth = actionWidth,
                        cellDividerColor = cellDividerColor,
                        backgroundColor = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.62f),
                        nameFontWeight = FontWeight.Bold,
                        qtyFontWeight = FontWeight.Bold,
                        totalFontWeight = FontWeight.Bold,
                        totalColor = MaterialTheme.colorScheme.primary,
                    )
                }

                HorizontalDivider(
                    thickness = 1.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                )

                // Footer: Bahan Baku Terpakai (di dalam baris/kolom tabel)
                if (preparedRawUsages.isEmpty()) {
                    SalesTableGridRow(
                        name = "Bahan Baku Terpakai",
                        price = "",
                        quantity = formatKgDecimal(0.0),
                        total = "",
                        note = "Belum ada",
                        nameWidth = nameWidth,
                        priceWidth = priceWidth,
                        qtyWidth = qtyWidth,
                        totalWidth = totalWidth,
                        noteWidth = noteWidth,
                        actionWidth = actionWidth,
                        cellDividerColor = cellDividerColor,
                        rowModifier = Modifier.testTag("sales_raw_usage_card"),
                        nameColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                } else {
                    preparedRawUsages.forEachIndexed { idx, usage ->
                        SalesTableGridRow(
                            name = usage.name,
                            price = usage.priceText,
                            quantity = usage.qtyText,
                            total = usage.totalText,
                            note = usage.noteText,
                            nameWidth = nameWidth,
                            priceWidth = priceWidth,
                            qtyWidth = qtyWidth,
                            totalWidth = totalWidth,
                            noteWidth = noteWidth,
                            actionWidth = actionWidth,
                            cellDividerColor = cellDividerColor,
                            rowModifier = if (idx == 0 && preparedRawUsages.size == 1) {
                                Modifier.testTag("sales_raw_usage_card")
                            } else {
                                Modifier
                            },
                            totalColor = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }

                    if (preparedRawUsages.size > 1) {
                        SalesTableGridRow(
                            name = "Total Bahan Baku",
                            price = "",
                            quantity = rawTotalQtyText,
                            total = rawTotalCostText,
                            note = rawCountNoteText,
                            nameWidth = nameWidth,
                            priceWidth = priceWidth,
                            qtyWidth = qtyWidth,
                            totalWidth = totalWidth,
                            noteWidth = noteWidth,
                            actionWidth = actionWidth,
                            cellDividerColor = cellDividerColor,
                            rowModifier = Modifier.testTag("sales_raw_usage_card"),
                            backgroundColor = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainer, 0.48f),
                            nameFontWeight = FontWeight.Bold,
                            qtyFontWeight = FontWeight.Bold,
                            totalFontWeight = FontWeight.Bold,
                            totalColor = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }

                // Footer: Pengeluaran manual (di dalam baris/kolom tabel)
                expenses.forEach { expense ->
                    SalesTableGridRow(
                        name = expense.title,
                        price = "",
                        quantity = "",
                        total = formatRupiah(expense.amount),
                        note = expense.note.ifBlank { "Pengeluaran" },
                        nameWidth = nameWidth,
                        priceWidth = priceWidth,
                        qtyWidth = qtyWidth,
                        totalWidth = totalWidth,
                        noteWidth = noteWidth,
                        actionWidth = actionWidth,
                        cellDividerColor = cellDividerColor,
                        rowModifier = Modifier.testTag("expense_row_${expense.id}"),
                        totalColor = MaterialTheme.colorScheme.secondary,
                        actionContent = {
                            Row(
                                modifier = Modifier.width(actionWidth),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onEditExpense(expense) },
                                    modifier = Modifier.testTag("expense_edit_${expense.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit pengeluaran ${expense.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteExpense(expense) },
                                    modifier = Modifier.testTag("expense_delete_${expense.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Hapus pengeluaran ${expense.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                }

                // Footer: Total Pengeluaran (di dalam baris/kolom tabel + tombol tambah di kolom Aksi)
                SalesTableGridRow(
                    name = "Pengeluaran",
                    price = "",
                    quantity = "",
                    total = formatRupiah(financialSummary.totalExpenses),
                    note = "",
                    nameWidth = nameWidth,
                    priceWidth = priceWidth,
                    qtyWidth = qtyWidth,
                    totalWidth = totalWidth,
                    noteWidth = noteWidth,
                    actionWidth = actionWidth,
                    cellDividerColor = cellDividerColor,
                    rowModifier = Modifier.testTag("sales_expenses_box"),
                    backgroundColor = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainer, 0.48f),
                    nameFontWeight = FontWeight.Bold,
                    totalFontWeight = FontWeight.Bold,
                    totalColor = MaterialTheme.colorScheme.secondary,
                    actionContent = {
                        Box(
                            modifier = Modifier.width(actionWidth),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(
                                onClick = onAddExpenseClick,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_expense_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "Tambah",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Footer: Laba (di dalam baris/kolom tabel)
                SalesTableGridRow(
                    name = if (financialSummary.profit >= 0L) "Laba" else "Rugi",
                    price = "",
                    quantity = "",
                    total = formatRupiah(financialSummary.profit),
                    note = "",
                    nameWidth = nameWidth,
                    priceWidth = priceWidth,
                    qtyWidth = qtyWidth,
                    totalWidth = totalWidth,
                    noteWidth = noteWidth,
                    actionWidth = actionWidth,
                    cellDividerColor = cellDividerColor,
                    rowModifier = Modifier.testTag("sales_profit_box"),
                    backgroundColor = profitContainerColor,
                    nameFontWeight = FontWeight.Bold,
                    totalFontWeight = FontWeight.Bold,
                    nameColor = profitColor,
                    totalColor = profitColor,
                )
            }
        }
    }
}

@Composable
private fun SalesTableGridRow(
    name: String,
    price: String,
    quantity: String,
    total: String,
    note: String,
    nameWidth: androidx.compose.ui.unit.Dp,
    priceWidth: androidx.compose.ui.unit.Dp,
    qtyWidth: androidx.compose.ui.unit.Dp,
    totalWidth: androidx.compose.ui.unit.Dp,
    noteWidth: androidx.compose.ui.unit.Dp,
    actionWidth: androidx.compose.ui.unit.Dp,
    cellDividerColor: androidx.compose.ui.graphics.Color,
    rowModifier: Modifier = Modifier,
    backgroundColor: androidx.compose.ui.graphics.Color = Color.Transparent,
    nameFontWeight: FontWeight = FontWeight.SemiBold,
    qtyFontWeight: FontWeight = FontWeight.Medium,
    totalFontWeight: FontWeight = FontWeight.Bold,
    nameColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    totalColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    actionContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(backgroundColor)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = nameFontWeight,
            color = nameColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(nameWidth).padding(end = 8.dp, top = 10.dp, bottom = 10.dp),
        )
        VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
        Text(
            text = price,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(priceWidth).padding(horizontal = 8.dp, vertical = 10.dp),
        )
        VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
        Text(
            text = quantity,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = qtyFontWeight,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(qtyWidth).padding(horizontal = 8.dp, vertical = 10.dp),
        )
        VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
        Text(
            text = total,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = totalFontWeight,
            color = totalColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(totalWidth).padding(horizontal = 8.dp, vertical = 10.dp),
        )
        VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
        Text(
            text = note,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(noteWidth).padding(horizontal = 8.dp, vertical = 10.dp),
        )
        VerticalDivider(color = cellDividerColor, modifier = Modifier.fillMaxHeight())
        if (actionContent != null) {
            actionContent()
        } else {
            Spacer(Modifier.width(actionWidth))
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (isDarkAppTheme()) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

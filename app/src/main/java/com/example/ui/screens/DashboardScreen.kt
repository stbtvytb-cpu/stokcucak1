package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.fluentHairlineDividerColor
import com.example.ui.theme.fluentSurfaceBorder
import com.example.ui.theme.glassBlur
import com.example.ui.theme.isDarkAppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.util.Calendar
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExpenseRecord
import com.example.data.MovementType
import com.example.data.RawMaterialUsageToday
import com.example.data.SaleRecord
import com.example.data.StockHealthStatus
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.UiState
import com.example.data.calculateFinishedStockKgExact
import com.example.data.calculateFinishedStockKgLong
import com.example.data.calculateRawMaterialUsageToday
import com.example.data.calculateRawTotalKg
import com.example.data.calculateSalesFinancialSummary
import com.example.data.extractMovementUsedKg
import com.example.ui.InventorySummary
import com.example.ui.components.DashboardDateTrackerCard
import com.example.ui.components.DashboardDaySummaryCard
import com.example.ui.components.EditMovementDialog
import com.example.ui.components.EditSaleDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.ManualRawRemainingStockDialog
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.formatCompactNumber
import com.example.ui.components.formatKgDecimal
import com.example.ui.components.formatKgValue
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatStockDisplay
import com.example.ui.components.formatStockHeaderTitle
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatTotalWeightKg
import com.google.firebase.Timestamp

@Composable
fun DashboardScreen(
    userName: String,
    itemsState: UiState<List<StockItem>>,
    movementsState: UiState<List<StockMovement>>,
    summary: InventorySummary,
    onAddNewItem: () -> Unit,
    onOpenCatalogLowStock: () -> Unit,
    onOpenCatalog: (() -> Unit)? = null,
    onOpenHistory: () -> Unit,
    onQuickRestock: (StockItem) -> Unit,
    onOpenItemDetail: (StockItem) -> Unit,
    showLowStockAlerts: Boolean = true,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    isSaving: Boolean = false,
    onUpdateRawRemainingStock: (
        rawItem: StockItem,
        remainingTotalKg: Double,
        note: String,
        transactionDate: Timestamp?,
        onComplete: () -> Unit,
    ) -> Unit = { _, _, _, _, _ -> },
    onResetRawRemainingStock: (rawItem: StockItem, movement: StockMovement, onComplete: () -> Unit) -> Unit = { _, _, _ -> },
    selectedDayKey: CalendarDayKey = todayCalendarDayKey(),
    onSelectDayKey: (CalendarDayKey) -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenSalesForDay: ((CalendarDayKey) -> Unit)? = null,
    onOpenHistoryForDay: ((CalendarDayKey) -> Unit)? = null,
    onUpdateSale: (
        (
            oldSale: SaleRecord,
            newQuantityKg: Double,
            newUnitPrice: Long,
            newTotalPrice: Long,
            newManualNote: String,
            newCreatedAt: Timestamp?,
            onComplete: () -> Unit,
        ) -> Unit
    )? = null,
    onDeleteSale: ((SaleRecord) -> Unit)? = null,
    onAddExpense: (
        (
            title: String,
            amount: Long,
            note: String,
            transactionDate: Timestamp?,
            onComplete: () -> Unit,
        ) -> Unit
    )? = null,
    onUpdateExpense: (
        (
            oldExpense: ExpenseRecord,
            title: String,
            amount: Long,
            note: String,
            newCreatedAt: Timestamp?,
            onComplete: () -> Unit,
        ) -> Unit
    )? = null,
    onDeleteExpense: ((ExpenseRecord) -> Unit)? = null,
    onUpdateMovement: (
        (
            oldMovement: StockMovement,
            newType: MovementType,
            newDelta: Long,
            newNote: String,
            newCreatedAt: Timestamp?,
            newUsedKg: Double?,
            onComplete: () -> Unit,
        ) -> Unit
    )? = null,
    onDeleteMovement: ((StockMovement) -> Unit)? = null,
    salesState: UiState<List<SaleRecord>> = UiState.Success(emptyList()),
    expensesState: UiState<List<ExpenseRecord>> = UiState.Success(emptyList()),
    modifier: Modifier = Modifier,
) {
    when (itemsState) {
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
                val errorShape = fluentCardShape(defaultRadius = 20.dp, fluentRadius = 8.dp)
                val isDark = isDarkAppTheme()
                Surface(
                    shape = errorShape,
                    color = if (isDark) {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    } else {
                        fluentGlassAlpha(MaterialTheme.colorScheme.errorContainer, 0.72f)
                    },
                    border = if (isDark) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
                    } else {
                        null
                    },
                    modifier = Modifier.fluentSurfaceBorder(errorShape),
                ) {
                    Text(
                        text = itemsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isDark) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
        is UiState.Success -> {
            val allItems = itemsState.data
            val rawItems = allItems.filter { !it.isFinishedGood }
            val totalRawKg = calculateRawTotalKg(allItems, sackWeightKg)
            val calculatedFinishedKgExact = calculateFinishedStockKgExact(totalRawKg)
            val calculatedFinishedKgLong = calculateFinishedStockKgLong(totalRawKg)
            val lowStockItems = allItems
                .filter { it.effectiveStockStatus(calculatedFinishedKgLong) != StockHealthStatus.HEALTHY }
                .sortedBy { if (it.isFinishedGood) calculatedFinishedKgLong else it.quantity }
            val allMovements = (movementsState as? UiState.Success)?.data.orEmpty()
            val allSales = (salesState as? UiState.Success)?.data.orEmpty()
            val allExpenses = (expensesState as? UiState.Success)?.data.orEmpty()
            val todayKey = rememberCurrentDayKey()
            val safeSelectedDayKey = if (selectedDayKey > todayKey) todayKey else selectedDayKey

            var showRemainingStockDialog by rememberSaveable { mutableStateOf(false) }
            var editingSaleId by rememberSaveable { mutableStateOf<String?>(null) }
            var showExpenseDialog by rememberSaveable { mutableStateOf(false) }
            var editingExpenseId by rememberSaveable { mutableStateOf<String?>(null) }
            var editingMovementId by rememberSaveable { mutableStateOf<String?>(null) }

            val selectedRefCal = remember(safeSelectedDayKey) {
                Calendar.getInstance().apply {
                    clear()
                    set(safeSelectedDayKey.year, safeSelectedDayKey.month0, safeSelectedDayKey.day)
                }
            }
            val trackedDaySales = remember(allSales, safeSelectedDayKey, todayKey) {
                filterSalesForDay(allSales, safeSelectedDayKey, todayKey = todayKey)
            }
            val trackedDayMovements = remember(allMovements, safeSelectedDayKey, todayKey) {
                filterMovementsForDay(allMovements, safeSelectedDayKey, todayKey = todayKey)
            }
            val trackedDayExpenses = remember(allExpenses, safeSelectedDayKey, todayKey) {
                filterExpensesForDay(allExpenses, safeSelectedDayKey, todayKey = todayKey)
            }
            val trackedDayFinancialSummary = remember(
                trackedDaySales,
                allItems,
                trackedDayMovements,
                trackedDayExpenses,
                sackWeightKg,
            ) {
                calculateSalesFinancialSummary(
                    sales = trackedDaySales,
                    items = allItems,
                    movements = trackedDayMovements,
                    expenses = trackedDayExpenses,
                    sackWeightKg = sackWeightKg,
                )
            }
            val trackedDayRawUsage = remember(allItems, trackedDayMovements, sackWeightKg, safeSelectedDayKey) {
                calculateRawMaterialUsageToday(
                    items = allItems,
                    movements = trackedDayMovements,
                    sackWeightKg = sackWeightKg,
                    referenceCalendar = selectedRefCal,
                )
            }
            val recentMovements = trackedDayMovements.take(3)
            val relativeDayLabel = formatRelativeDayLabel(safeSelectedDayKey, todayKey)

            val salesById = remember(allSales) { allSales.associateBy { it.id } }
            val movementsById = remember(allMovements) { allMovements.associateBy { it.id } }
            val expensesById = remember(allExpenses) { allExpenses.associateBy { it.id } }
            val itemsById = remember(allItems) { allItems.associateBy { it.id } }

            val calendarBuckets = remember(allSales, allMovements, allExpenses, useSackUnit) {
                aggregateCalendarBuckets(
                    sales = allSales,
                    movements = allMovements,
                    expenses = allExpenses,
                    useSackUnit = useSackUnit,
                )
            }
            val selectedDayBucket = calendarBuckets[safeSelectedDayKey] ?: CalendarDayBucket(safeSelectedDayKey)
            val filteredDayActivities = selectedDayBucket.activities
            val dayStockSummary = remember(allItems, allMovements, safeSelectedDayKey, sackWeightKg, todayKey) {
                calculateStockSnapshotForDay(
                    items = allItems,
                    movements = allMovements,
                    targetDayKey = safeSelectedDayKey,
                    sackWeightKg = sackWeightKg,
                    todayKey = todayKey,
                )
            }
            val dayBannerSummary = if (safeSelectedDayKey >= todayKey) {
                summary
            } else {
                dayStockSummary.toInventorySummary()
            }
            val dayBannerItems = remember(dayStockSummary) {
                dayStockSummary.items.filter { it.existedOnDay }.map { it.item }
            }
            val dayBannerRawItems = remember(dayBannerItems) { dayBannerItems.filter { !it.isFinishedGood } }

            fun selectCalendarDay(key: CalendarDayKey) {
                val safeKey = if (key > todayKey) todayKey else key
                onSelectDayKey(safeKey)
            }

            fun editHandlerFor(activity: CalendarActivityItem): (() -> Unit)? = when {
                activity.id.startsWith("sale_") && onUpdateSale != null -> {
                    salesById[activity.id.removePrefix("sale_")]?.let { sale -> { editingSaleId = sale.id } }
                }
                activity.id.startsWith("exp_") && onUpdateExpense != null -> {
                    expensesById[activity.id.removePrefix("exp_")]?.let { exp ->
                        {
                            editingExpenseId = exp.id
                            showExpenseDialog = true
                        }
                    }
                }
                activity.id.startsWith("mov_") && onUpdateMovement != null -> {
                    movementsById[activity.id.removePrefix("mov_")]?.let { mov -> { editingMovementId = mov.id } }
                }
                else -> null
            }

            fun deleteHandlerFor(activity: CalendarActivityItem): (() -> Unit)? = when {
                activity.id.startsWith("sale_") && onDeleteSale != null -> {
                    salesById[activity.id.removePrefix("sale_")]?.let { sale -> { onDeleteSale(sale) } }
                }
                activity.id.startsWith("exp_") && onDeleteExpense != null -> {
                    expensesById[activity.id.removePrefix("exp_")]?.let { exp -> { onDeleteExpense(exp) } }
                }
                activity.id.startsWith("mov_") && onDeleteMovement != null -> {
                    movementsById[activity.id.removePrefix("mov_")]?.let { mov -> { onDeleteMovement(mov) } }
                }
                else -> null
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    WelcomeSummaryBanner(
                        userName = userName,
                        items = if (dayBannerRawItems.isNotEmpty()) dayBannerRawItems else dayBannerItems,
                        summary = dayBannerSummary,
                        sackWeightKg = sackWeightKg,
                        todayDateText = formatTodayShortDate(safeSelectedDayKey),
                        onOpenCalendar = onOpenCalendar,
                    )
                }

                item {
                    SideBySideMatchedHeightRow(
                        leftWidth = 68.dp,
                        horizontalSpacing = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_tracker_and_summary_row"),
                        leftContent = {
                            DashboardDateTrackerCard(
                                selectedDayKey = safeSelectedDayKey,
                                todayKey = todayKey,
                                dayBuckets = calendarBuckets,
                                onSelectDayKey = ::selectCalendarDay,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                        rightContent = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TodayRawUsageCard(
                                    usageList = trackedDayRawUsage,
                                    dayLabel = relativeDayLabel,
                                    onOpenRemainingStockInput = if (rawItems.isNotEmpty()) {
                                        { showRemainingStockDialog = true }
                                    } else {
                                        null
                                    },
                                )

                                DashboardDaySummaryCard(
                                    selectedDayKey = safeSelectedDayKey,
                                    todayKey = todayKey,
                                    daySummary = trackedDayFinancialSummary,
                                    salesCount = trackedDaySales.size,
                                )
                            }
                        },
                    )
                }

                if (filteredDayActivities.isEmpty()) {
                    item {
                        EmptyDayActivityCard(activeFilter = CalendarFilter.ALL)
                    }
                } else {
                    items(filteredDayActivities.take(3), key = { "dash_cal_${it.id}" }) { activity ->
                        CalendarActivityRowCard(
                            item = activity,
                            onEdit = editHandlerFor(activity),
                            onDelete = deleteHandlerFor(activity),
                        )
                    }
                }

                if (
                    safeSelectedDayKey != todayKey ||
                    filteredDayActivities.size > 3
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (safeSelectedDayKey != todayKey) {
                                FilledTonalButton(
                                    onClick = { selectCalendarDay(todayKey) },
                                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_calendar_today_button"),
                                ) {
                                    Text("Hari Ini")
                                }
                            }
                            if (filteredDayActivities.size > 3) {
                                Button(
                                    onClick = onOpenCalendar,
                                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dashboard_calendar_see_all_button"),
                                ) {
                                    Text("Lihat Semua (${filteredDayActivities.size})")
                                }
                            }
                        }
                    }
                }

                if (allItems.isEmpty()) {
                    item {
                        EmptyInventoryHeroCard(onAddNewItem = onAddNewItem)
                    }
                } else {
                    if (showLowStockAlerts && lowStockItems.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Perlu Segera Restok",
                                actionLabel = "Lihat Semua",
                                onAction = onOpenCatalogLowStock,
                            )
                        }

                        items(lowStockItems.take(3), key = { it.id }) { item ->
                            LowStockAlertCard(
                                item = item,
                                useSackUnit = useSackUnit,
                                sackWeightKg = sackWeightKg,
                                calculatedFinishedKg = calculatedFinishedKgExact,
                                calculatedFinishedKgLong = calculatedFinishedKgLong,
                                onRestockClick = { onQuickRestock(item) },
                                onCardClick = { onOpenItemDetail(item) },
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Aktivitas Stok • $relativeDayLabel",
                            actionLabel = "Riwayat",
                            onAction = {
                                if (onOpenHistoryForDay != null) {
                                    onOpenHistoryForDay(safeSelectedDayKey)
                                } else {
                                    onOpenHistory()
                                }
                            },
                        )
                    }

                    if (recentMovements.isEmpty()) {
                        item {
                            Text(
                                text = "Belum ada mutasi stok pada ${relativeDayLabel.lowercase()}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        items(recentMovements, key = { it.id }) { movement ->
                            MovementRowCard(
                                movement = movement,
                                useSackUnit = useSackUnit,
                            )
                        }
                    }
                }
            }

            if (showRemainingStockDialog && rawItems.isNotEmpty()) {
                ManualRawRemainingStockDialog(
                    rawItems = rawItems,
                    movements = trackedDayMovements,
                    sackWeightKg = sackWeightKg,
                    isSaving = isSaving,
                    initialDayKey = safeSelectedDayKey,
                    onDismiss = { showRemainingStockDialog = false },
                    onConfirm = { rawItem, remainingTotalKg, note, transactionDate ->
                        onUpdateRawRemainingStock(rawItem, remainingTotalKg, note, transactionDate) {
                            showRemainingStockDialog = false
                        }
                    },
                    onResetLastInput = { rawItem, movement ->
                        onResetRawRemainingStock(rawItem, movement) {}
                    },
                )
            }

            val activeEditSale = editingSaleId?.let { salesById[it] }
            if (activeEditSale != null && onUpdateSale != null) {
                EditSaleDialog(
                    sale = activeEditSale,
                    linkedItemUnitPrice = itemsById[activeEditSale.itemId]?.price ?: 0L,
                    totalRawKg = totalRawKg,
                    isSaving = isSaving,
                    onDismiss = { if (!isSaving) editingSaleId = null },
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
                val activeExpense = editingExpenseId?.let { expensesById[it] }
                ExpenseFormDialog(
                    existingExpense = activeExpense,
                    isSaving = isSaving,
                    initialDayKey = safeSelectedDayKey,
                    onDismiss = {
                        if (!isSaving) {
                            showExpenseDialog = false
                            editingExpenseId = null
                        }
                    },
                    onConfirm = { title, amount, note, transactionDate ->
                        if (activeExpense == null && onAddExpense != null) {
                            onAddExpense(title, amount, note, transactionDate) {
                                showExpenseDialog = false
                                editingExpenseId = null
                            }
                        } else if (activeExpense != null && onUpdateExpense != null) {
                            onUpdateExpense(activeExpense, title, amount, note, transactionDate) {
                                showExpenseDialog = false
                                editingExpenseId = null
                            }
                        }
                    },
                )
            }

            val activeEditMovement = editingMovementId?.let { movementsById[it] }
            if (activeEditMovement != null && onUpdateMovement != null) {
                EditMovementDialog(
                    movement = activeEditMovement,
                    linkedItem = itemsById[activeEditMovement.itemId],
                    useSackUnit = useSackUnit,
                    sackWeightKg = sackWeightKg,
                    isSaving = isSaving,
                    onDismiss = { if (!isSaving) editingMovementId = null },
                    onConfirm = { newType, newDelta, newNote, newCreatedAt, newUsedKg ->
                        onUpdateMovement(
                            activeEditMovement,
                            newType,
                            newDelta,
                            newNote,
                            newCreatedAt,
                            newUsedKg,
                        ) {
                            editingMovementId = null
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SideBySideMatchedHeightRow(
    leftWidth: Dp,
    horizontalSpacing: Dp,
    modifier: Modifier = Modifier,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(leftContent, rightContent),
        modifier = modifier,
    ) { (leftMeasurables, rightMeasurables), constraints ->
        val leftWidthPx = leftWidth.roundToPx().coerceAtMost(constraints.maxWidth)
        val spacingPx = horizontalSpacing.roundToPx()
        val rightMaxWidthPx = (constraints.maxWidth - leftWidthPx - spacingPx).coerceAtLeast(0)

        val rightConstraints = Constraints(
            minWidth = rightMaxWidthPx,
            maxWidth = rightMaxWidthPx,
            minHeight = 0,
            maxHeight = constraints.maxHeight,
        )
        val rightPlaceables = rightMeasurables.map { it.measure(rightConstraints) }
        val totalHeight = rightPlaceables.maxOfOrNull { it.height }
            ?.coerceIn(constraints.minHeight, constraints.maxHeight)
            ?: constraints.minHeight

        val leftConstraints = Constraints.fixed(
            width = leftWidthPx,
            height = totalHeight,
        )
        val leftPlaceables = leftMeasurables.map { it.measure(leftConstraints) }

        layout(constraints.maxWidth, totalHeight) {
            leftPlaceables.forEach { it.placeRelative(0, 0) }
            rightPlaceables.forEach { it.placeRelative(leftWidthPx + spacingPx, 0) }
        }
    }
}

@Composable
private fun WelcomeSummaryBanner(
    userName: String,
    items: List<StockItem>,
    summary: InventorySummary,
    sackWeightKg: Int,
    todayDateText: String,
    onOpenCalendar: () -> Unit,
) {
    val firstName = userName.trim().substringBefore(" ").ifBlank { "Pemilik Toko" }
    val alertCount = summary.lowStockCount + summary.outOfStockCount
    val sakLabel = "${formatCompactNumber(summary.totalUnits)} sak"
    val extraKgLabel = if (summary.totalExtraKg > 1e-6) {
        " + ${formatKgDecimal(summary.totalExtraKg)}"
    } else {
        ""
    }
    val totalWeightText = formatTotalWeightKg(summary.totalUnits, sackWeightKg, summary.totalExtraKg)

    val cardShape = fluentCardShape(defaultRadius = 24.dp, fluentRadius = 10.dp)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = R.drawable.img_stock_card_bg)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = cardShape)
            .border(
                border = fluentCardBorder(),
                shape = cardShape,
            )
            .testTag("dashboard_stock_header_card"),
    ) {
        AsyncImage(
            model = R.drawable.img_stock_card_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.46f,
            modifier = Modifier.matchParentSize(),
        )
        val scrimColor = if (isDarkAppTheme()) Color(0xFF0A0B0E) else Color(0xFF081220)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            scrimColor.copy(alpha = if (isDarkAppTheme()) 0.50f else 0.44f),
                            scrimColor.copy(alpha = if (isDarkAppTheme()) 0.64f else 0.56f),
                        )
                    )
                ),
        )
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Halo, $firstName",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                val dateBtnShape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(dateBtnShape)
                        .clickable(
                            onClick = onOpenCalendar,
                            role = Role.Button,
                            onClickLabel = "Buka kalender penuh",
                        )
                        .testTag("dashboard_calendar_button"),
                ) {
                    Surface(
                        shape = dateBtnShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_calendar),
                                contentDescription = "Buka kalender penuh",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = todayDateText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = formatStockHeaderTitle(items),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "$sakLabel$extraKgLabel",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
                Text(
                    text = "Total Berat: $totalWeightText",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.28f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Nilai Aset: ${formatRupiah(summary.totalValue)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.94f),
                )
                Text(
                    text = if (alertCount > 0) {
                        "$alertCount perlu restok"
                    } else {
                        "${summary.totalProducts} jenis barang"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.94f),
                )
            }
        }
    }
}

@Composable
private fun TodayRawUsageCard(
    usageList: List<RawMaterialUsageToday>,
    dayLabel: String = "Hari Ini",
    onOpenRemainingStockInput: (() -> Unit)? = null,
) {
    val isDark = isDarkAppTheme()
    val usageCardShape = fluentCardShape(defaultRadius = 24.dp, fluentRadius = 10.dp)
    val usageContainerModifier = if (isDark) {
        Modifier
            .fluentSurfaceBorder(usageCardShape)
            .background(
                color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                shape = usageCardShape,
            )
    } else {
        Modifier
            .fluentSurfaceBorder(usageCardShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        fluentGlassAlpha(MaterialTheme.colorScheme.primary, 0.80f),
                        fluentGlassAlpha(MaterialTheme.colorScheme.primary, 0.66f),
                    )
                ),
                shape = usageCardShape,
            )
    }
    val titleColor = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    val labelColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f)
    val numberColor = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
    val dividerColor = if (isDark) fluentHairlineDividerColor() else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f)
    val buttonContentColor = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(usageContainerModifier)
            .testTag("dashboard_today_usage_card")
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Bahan Baku Terpakai • $dayLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onOpenRemainingStockInput != null) {
                    Spacer(Modifier.width(6.dp))
                    TextButton(
                        onClick = onOpenRemainingStockInput,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = buttonContentColor,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_input_remaining_stock_button"),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_stock_adjust),
                            contentDescription = "Input sisa stok bahan baku",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Sisa Stok")
                    }
                }
            }

            if (usageList.isEmpty()) {
                Text(
                    text = "Belum ada bahan baku yang tercatat pada ${dayLabel.lowercase()}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor,
                )
            } else {
                usageList.forEachIndexed { index, usage ->
                    if (index > 0) {
                        HorizontalDivider(color = dividerColor)
                    }
                    val kgDisplay = if (usage.usedSacks > 0L && usage.remainingKg > 1e-6) {
                        usage.remainingKg
                    } else {
                        usage.totalUsedKg
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = usage.itemName,
                                style = MaterialTheme.typography.labelMedium,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (usage.totalUsedKg > 1e-6) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Total ${formatKgDecimal(usage.totalUsedKg)}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = formatCompactNumber(usage.usedSacks),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = numberColor,
                                    modifier = Modifier.alignByBaseline(),
                                )
                                Text(
                                    text = "sak",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = labelColor,
                                    modifier = Modifier.alignByBaseline(),
                                )
                            }

                            Text(
                                text = "•",
                                style = MaterialTheme.typography.titleMedium,
                                color = labelColor.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = 2.dp),
                            )

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = formatKgValue(kgDisplay),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = numberColor,
                                    modifier = Modifier.alignByBaseline(),
                                )
                                Text(
                                    text = "kg",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = labelColor,
                                    modifier = Modifier.alignByBaseline(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LowStockAlertCard(
    item: StockItem,
    useSackUnit: Boolean,
    sackWeightKg: Int,
    calculatedFinishedKg: Double,
    calculatedFinishedKgLong: Long,
    onRestockClick: () -> Unit,
    onCardClick: () -> Unit,
) {
    val cardShape = fluentCardShape(defaultRadius = 18.dp, fluentRadius = 8.dp)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = cardShape)
            .clickable(onClick = onCardClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StockStatusBadge(status = item.effectiveStockStatus(calculatedFinishedKgLong))
                    Text(
                        text = when {
                            item.isFinishedGood -> "${formatKgDecimal(calculatedFinishedKg)} / Min ${item.minStock} kg"
                            useSackUnit -> "${formatStockDisplay(item.quantity, item.extraKg, true)} (${formatTotalWeightKg(item.quantity, sackWeightKg, item.extraKg)}) / Min ${item.minStock}"
                            item.extraKg > 1e-6 -> "Stok ${item.quantity} + ${formatKgDecimal(item.extraKg)} / Min ${item.minStock}"
                            else -> "Stok ${item.quantity} / Min ${item.minStock}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!item.isFinishedGood) {
                FilledTonalButton(
                    onClick = onRestockClick,
                    shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restok")
                }
            }
        }
    }
}

@Composable
fun MovementRowCard(
    movement: StockMovement,
    useSackUnit: Boolean = false,
) {
    val (iconRes, bgColor) = when (movement.typeEnum) {
        MovementType.IN -> Pair(
            R.drawable.ic_flat_stock_in,
            MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        MovementType.OUT -> Pair(
            R.drawable.ic_flat_stock_out,
            MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        MovementType.ADJUST -> Pair(
            R.drawable.ic_flat_stock_adjust,
            MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
    val usedKgFromNote = extractMovementUsedKg(movement)
    val deltaText = if (movement.delta > 0) "+${movement.delta}" else "${movement.delta}"
    val deltaDisplay = when {
        movement.delta == 0L && usedKgFromNote != null -> "-${formatKgDecimal(usedKgFromNote)}"
        useSackUnit -> "$deltaText sak"
        else -> deltaText
    }

    val cardShape = fluentCardShape(defaultRadius = 16.dp, fluentRadius = 8.dp)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = cardShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = bgColor,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = movement.typeEnum.label,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = movement.itemName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = movement.note.ifBlank { movement.typeEnum.label },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatTimestamp(movement.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = deltaDisplay,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (movement.delta > 0) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
                Text(
                    text = "${movement.previousQty} → ${movement.newQty}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyInventoryHeroCard(onAddNewItem: () -> Unit) {
    val cardShape = fluentCardShape(defaultRadius = 24.dp, fluentRadius = 8.dp)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = cardShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.empty_items_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_items_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onAddNewItem,
                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_item_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tambah Barang Pertama")
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null) {
            TextButton(
                onClick = onAction,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(actionLabel)
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}


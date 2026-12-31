package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import com.example.ui.theme.clearOnPress
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.glassBlur
import com.example.ui.theme.glassTextFieldColors
import com.example.ui.theme.isDarkAppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StockHealthStatus
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.UiState
import com.example.data.roundKgValue
import com.example.ui.CatalogFilter
import com.example.ui.components.ManualRawRemainingStockDialog
import com.example.ui.components.StockStatusBadge
import com.example.ui.components.WorkingDateSelectorCard
import com.example.ui.components.formatCompactNumber
import com.example.ui.components.formatKgDecimal
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatStockDisplay
import com.example.ui.components.formatStockHeaderTitle
import com.example.ui.components.formatTotalWeightKg
import com.google.firebase.Timestamp
import kotlin.math.abs

@Composable
fun CatalogScreen(
    itemsState: UiState<List<StockItem>>,
    filteredItems: List<StockItem>,
    searchQuery: String,
    catalogFilter: CatalogFilter,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (CatalogFilter) -> Unit,
    onQuickDelta: (StockItem, Long) -> Unit,
    onOpenItemDetail: (StockItem) -> Unit,
    onAddNewItem: () -> Unit,
    onOpenProduction: () -> Unit = {},
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    isSaving: Boolean = false,
    movementsState: UiState<List<StockMovement>> = UiState.Success(emptyList()),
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
    modifier: Modifier = Modifier,
) {
    val todayKey = rememberCurrentDayKey()
    val activeDayKey = if (selectedDayKey > todayKey) todayKey else selectedDayKey
    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val liveItemsById = remember(allItems) { allItems.associateBy { it.id } }
    val allMovements = (movementsState as? UiState.Success)?.data.orEmpty()
    val dayMovements = remember(allMovements, activeDayKey, todayKey) {
        filterMovementsForDay(allMovements, activeDayKey, todayKey = todayKey)
    }
    val allRawItems = allItems.filter { !it.isFinishedGood }
    val dayStockSummary = remember(allItems, allMovements, activeDayKey, sackWeightKg, todayKey) {
        calculateStockSnapshotForDay(
            items = allItems,
            movements = allMovements,
            targetDayKey = activeDayKey,
            sackWeightKg = sackWeightKg,
            todayKey = todayKey,
        )
    }
    val calculatedFinishedKg = dayStockSummary.finishedStockKgExact
    val calculatedFinishedKgLong = dayStockSummary.finishedStockKgLong

    val dayFilteredSnapshots = remember(
        dayStockSummary,
        filteredItems,
        searchQuery,
        catalogFilter,
        activeDayKey,
        todayKey,
    ) {
        if (activeDayKey >= todayKey) {
            val snapshotById = dayStockSummary.items.associateBy { it.item.id }
            filteredItems.map { liveItem ->
                snapshotById[liveItem.id] ?: DayStockItemSnapshot(item = liveItem)
            }
        } else {
            val trimmed = searchQuery.trim().lowercase()
            dayStockSummary.items.filter { snap ->
                val item = snap.item
                val matchesQuery = trimmed.isEmpty() ||
                    item.name.lowercase().contains(trimmed) ||
                    item.sku.lowercase().contains(trimmed)
                val matchesFilter = when (catalogFilter) {
                    CatalogFilter.ALL -> true
                    CatalogFilter.LOW_STOCK ->
                        item.effectiveStockStatus(calculatedFinishedKgLong) != StockHealthStatus.HEALTHY
                }
                snap.existedOnDay && matchesQuery && matchesFilter
            }
        }
    }

    val dayFilteredItems = remember(dayFilteredSnapshots) { dayFilteredSnapshots.map { it.item } }
    val rawFilteredItems = dayFilteredItems.filter { !it.isFinishedGood }
    val totalSacks = rawFilteredItems.sumOf { it.quantity }
    val totalExtraKg = roundKgValue(rawFilteredItems.sumOf { it.extraKg })
    var showRemainingStockDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        if (itemsState is UiState.Success) {
            CatalogStockHeaderCard(
                items = if (rawFilteredItems.isNotEmpty()) rawFilteredItems else dayFilteredItems,
                totalSacks = totalSacks,
                totalExtraKg = totalExtraKg,
                sackWeightKg = sackWeightKg,
                todayDateText = formatTodayShortDate(activeDayKey),
                relativeDayPrefix = if (activeDayKey < todayKey) {
                    "Stok per ${formatRelativeDayLabel(activeDayKey, todayKey)}"
                } else {
                    null
                },
                onOpenCalendar = onOpenCalendar,
            )
        }

        val searchShape = fluentControlShape(defaultRadius = 16.dp, fluentRadius = 6.dp)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            shape = searchShape,
            colors = glassTextFieldColors(containerAlpha = 0.34f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .glassBlur(shape = searchShape)
                .clearOnPress(
                    value = searchQuery,
                    onClear = { onSearchChange("") },
                )
                .testTag("search_items_input"),
        )

        val isDarkChips = isDarkAppTheme()
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerLow, 0.56f),
            labelColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = if (isDarkChips) {
                fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.78f)
            } else {
                fluentGlassAlpha(MaterialTheme.colorScheme.primaryContainer, 0.82f)
            },
            selectedLabelColor = if (isDarkChips) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            selectedLeadingIconColor = if (isDarkChips) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = catalogFilter == CatalogFilter.ALL,
                onClick = { onSelectFilter(CatalogFilter.ALL) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = catalogFilter == CatalogFilter.ALL,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                label = { Text("Semua") },
            )
            FilterChip(
                selected = catalogFilter == CatalogFilter.LOW_STOCK,
                onClick = {
                    val next = if (catalogFilter == CatalogFilter.LOW_STOCK) {
                        CatalogFilter.ALL
                    } else {
                        CatalogFilter.LOW_STOCK
                    }
                    onSelectFilter(next)
                },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = catalogFilter == CatalogFilter.LOW_STOCK,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_flat_warning),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = { Text("Stok Menipis") },
            )
            if (itemsState is UiState.Success && itemsState.data.isNotEmpty()) {
                if (allRawItems.isNotEmpty()) {
                    FilterChip(
                        selected = false,
                        onClick = { showRemainingStockDialog = true },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        leadingIcon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_scale),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = { Text("Sisa Bahan Baku") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("catalog_remaining_stock_button"),
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onOpenProduction,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_production),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text("Input Bahan Jadi") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("catalog_production_button"),
                )
                FilterChip(
                    selected = false,
                    onClick = onAddNewItem,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text(stringResource(R.string.add_item)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("catalog_add_item_button"),
                )
            }
        }

        when (itemsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = itemsState.message,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            is UiState.Success -> {
                if (dayFilteredSnapshots.isEmpty()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            WorkingDateSelectorCard(
                                selectedDayKey = activeDayKey,
                                todayKey = todayKey,
                                onSelectDayKey = onSelectDayKey,
                                subtitleText = "${dayMovements.size} mutasi • ${dayFilteredSnapshots.size} barang",
                                onOpenCalendar = onOpenCalendar,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_stock),
                                    contentDescription = "Daftar barang kosong",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(fluentCardShape(defaultRadius = 20.dp, fluentRadius = 8.dp)),
                                )
                                Text(
                                    text = when {
                                        itemsState.data.isEmpty() -> stringResource(R.string.empty_items_title)
                                        activeDayKey < todayKey && searchQuery.isBlank() && catalogFilter == CatalogFilter.ALL ->
                                            "Belum Ada Barang pada Tanggal Ini"
                                        else -> "Barang Tidak Ditemukan"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = when {
                                        itemsState.data.isEmpty() -> stringResource(R.string.empty_items_desc)
                                        activeDayKey < todayKey && searchQuery.isBlank() && catalogFilter == CatalogFilter.ALL ->
                                            "Tambahkan stok bahan baku untuk ${formatTodayShortDate(activeDayKey)} atau pilih tanggal lain."
                                        else -> "Ubah kata kunci pencarian, filter stok, atau tanggal."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                if (itemsState.data.isEmpty() || (activeDayKey < todayKey && searchQuery.isBlank() && catalogFilter == CatalogFilter.ALL)) {
                                    Button(
                                        onClick = onAddNewItem,
                                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.add_item))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "catalog_date_selector") {
                            WorkingDateSelectorCard(
                                selectedDayKey = activeDayKey,
                                todayKey = todayKey,
                                onSelectDayKey = onSelectDayKey,
                                subtitleText = "${dayMovements.size} mutasi • ${dayFilteredSnapshots.size} barang",
                                onOpenCalendar = onOpenCalendar,
                            )
                        }
                        items(dayFilteredSnapshots, key = { it.item.id }) { snapshot ->
                            val liveItem = liveItemsById[snapshot.item.id] ?: snapshot.item
                            StockItemCard(
                                item = snapshot.item,
                                daySnapshot = snapshot,
                                liveQuantity = liveItem.quantity,
                                useSackUnit = useSackUnit,
                                sackWeightKg = sackWeightKg,
                                calculatedFinishedKg = calculatedFinishedKg,
                                calculatedFinishedKgLong = calculatedFinishedKgLong,
                                onDecrement = { onQuickDelta(liveItem, -1L) },
                                onIncrement = { onQuickDelta(liveItem, 1L) },
                                onClick = { onOpenItemDetail(liveItem) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRemainingStockDialog && allRawItems.isNotEmpty()) {
        ManualRawRemainingStockDialog(
            rawItems = allRawItems,
            movements = dayMovements,
            sackWeightKg = sackWeightKg,
            isSaving = isSaving,
            initialDayKey = activeDayKey,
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
}

@Composable
private fun CatalogStockHeaderCard(
    items: List<StockItem>,
    totalSacks: Long,
    totalExtraKg: Double,
    sackWeightKg: Int,
    todayDateText: String,
    relativeDayPrefix: String? = null,
    onOpenCalendar: () -> Unit,
) {
    val sakText = formatStockDisplay(totalSacks, totalExtraKg, useSackUnit = true)
    val totalWeightText = formatTotalWeightKg(totalSacks, sackWeightKg, totalExtraKg)

    val cardShape = fluentCardShape(defaultRadius = 20.dp, fluentRadius = 8.dp)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = R.drawable.img_stock_card_bg)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .glassBlur(shape = cardShape)
            .border(
                border = fluentCardBorder(),
                shape = cardShape,
            )
            .testTag("catalog_stock_header_card"),
    ) {
        AsyncImage(
            model = R.drawable.img_stock_card_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.34f,
            modifier = Modifier.matchParentSize(),
        )
        val scrimColor = if (isDarkAppTheme()) Color(0xFF0A0B0E) else Color(0xFF081220)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            scrimColor.copy(alpha = if (isDarkAppTheme()) 0.44f else 0.36f),
                            scrimColor.copy(alpha = if (isDarkAppTheme()) 0.58f else 0.50f),
                        )
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val metaText = if (relativeDayPrefix != null) {
                    "$relativeDayPrefix • ${items.size} jenis • 1 sak = $sackWeightKg kg"
                } else {
                    "${items.size} jenis • 1 sak = $sackWeightKg kg"
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.90f),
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
                        .testTag("catalog_calendar_button"),
                ) {
                    Surface(
                        shape = dateBtnShape,
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_scale),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Text(
                        text = formatStockHeaderTitle(items),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = sakText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = totalWeightText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StockItemCard(
    item: StockItem,
    daySnapshot: DayStockItemSnapshot,
    liveQuantity: Long,
    useSackUnit: Boolean,
    sackWeightKg: Int,
    calculatedFinishedKg: Double,
    calculatedFinishedKgLong: Long,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onClick: () -> Unit,
) {
    val effectiveStatus = item.effectiveStockStatus(calculatedFinishedKgLong)
    val itemCardShape = fluentCardShape(defaultRadius = 20.dp, fluentRadius = 8.dp)
    val deltaKg = roundKgValue(daySnapshot.dayNetDeltaKg)
    val dayDeltaText = when {
        daySnapshot.dayMovementCount == 0 -> null
        abs(deltaKg) < 1e-6 -> "${daySnapshot.dayMovementCount} mutasi"
        deltaKg > 0 -> "+${formatKgDecimal(deltaKg)}"
        else -> "-${formatKgDecimal(abs(deltaKg))}"
    }

    Card(
        shape = itemCardShape,
        colors = CardDefaults.cardColors(
            containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = itemCardShape)
            .clickable(onClick = onClick)
            .testTag("stock_item_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        color = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.56f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    id = if (item.isFinishedGood) {
                                        R.drawable.ic_flat_production
                                    } else {
                                        R.drawable.ic_flat_catalog
                                    }
                                ),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.sku.isNotBlank()) {
                            Text(
                                text = item.sku,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (item.isFinishedGood) {
                            Text(
                                text = "Bahan jadi • Kalkulasi bahan baku",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                StockStatusBadge(status = effectiveStatus)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = formatRupiah(item.price),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = when {
                            item.isFinishedGood -> "Stok: ${formatKgDecimal(calculatedFinishedKg)} (rasio 0,8:1)"
                            useSackUnit -> "${formatStockDisplay(item.quantity, item.extraKg, true)} (${formatTotalWeightKg(item.quantity, sackWeightKg, item.extraKg)}) • Min. ${item.minStock} sak"
                            item.extraKg > 1e-6 -> "${formatCompactNumber(item.quantity)} + ${formatKgDecimal(item.extraKg)} • Min. stok ${item.minStock}"
                            else -> "Min. stok ${item.minStock}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (dayDeltaText != null) {
                        Text(
                            text = "Mutasi tanggal ini: $dayDeltaText",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                deltaKg > 1e-6 -> MaterialTheme.colorScheme.tertiary
                                deltaKg < -1e-6 -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                if (item.isFinishedGood) {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        color = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.56f),
                    ) {
                        Text(
                            text = formatKgDecimal(calculatedFinishedKg),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        color = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.56f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = onDecrement,
                                enabled = liveQuantity > 0L,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Kurangi stok 1",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = formatCompactNumber(item.quantity),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            IconButton(onClick = onIncrement) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Tambah stok 1",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

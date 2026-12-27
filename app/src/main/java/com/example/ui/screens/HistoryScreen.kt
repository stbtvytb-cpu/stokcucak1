package com.example.ui.screens

import androidx.compose.foundation.Image
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MovementType
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.UiState
import com.example.data.extractMovementUsedKg
import com.example.ui.components.EditMovementDialog
import com.example.ui.components.WorkingDateSelectorCard
import com.example.ui.components.formatKgDecimal
import com.example.ui.components.formatTimestamp
import com.google.firebase.Timestamp

@Composable
fun HistoryScreen(
    movementsState: UiState<List<StockMovement>>,
    filteredMovements: List<StockMovement>,
    selectedFilter: MovementType?,
    onSelectFilter: (MovementType?) -> Unit,
    onDeleteMovement: (StockMovement) -> Unit,
    useSackUnit: Boolean = false,
    sackWeightKg: Int = 25,
    items: List<StockItem> = emptyList(),
    isSaving: Boolean = false,
    selectedDayKey: CalendarDayKey = todayCalendarDayKey(),
    onSelectDayKey: (CalendarDayKey) -> Unit = {},
    onUpdateMovement: (
        oldMovement: StockMovement,
        newType: MovementType,
        newDelta: Long,
        newNote: String,
        newCreatedAt: Timestamp?,
        newUsedKg: Double?,
        onComplete: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, onComplete -> onComplete() },
    onOpenCalendar: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val todayKey = rememberCurrentDayKey()
    val activeDayKey = if (selectedDayKey > todayKey) todayKey else selectedDayKey
    var showAllDates by rememberSaveable { mutableStateOf(false) }
    var editingMovement by remember { mutableStateOf<StockMovement?>(null) }

    val visibleMovements = remember(filteredMovements, activeDayKey, todayKey, showAllDates) {
        if (showAllDates) {
            filteredMovements
        } else {
            filterMovementsForDay(filteredMovements, activeDayKey, todayKey = todayKey)
        }
    }
    val itemsById = remember(items) { items.associateBy { it.id } }

    Column(modifier = modifier.fillMaxSize()) {
        val chipColors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            labelColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onOpenCalendar != null) {
                FilterChip(
                    selected = false,
                    onClick = onOpenCalendar,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_calendar),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text("Kalender • ${formatTodayShortDate(activeDayKey)}") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("history_open_calendar_chip"),
                )
            }
            FilterChip(
                selected = showAllDates,
                onClick = { showAllDates = !showAllDates },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = showAllDates,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                label = { Text("Semua Tanggal") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("history_all_dates_chip"),
            )
            FilterChip(
                selected = selectedFilter == null,
                onClick = { onSelectFilter(null) },
                colors = chipColors,
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedFilter == null,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                label = { Text("Semua") },
            )
            MovementType.entries.forEach { type ->
                FilterChip(
                    selected = selectedFilter == type,
                    onClick = { onSelectFilter(if (selectedFilter == type) null else type) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == type,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    label = { Text(type.label) },
                )
            }
        }

        if (!showAllDates) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                WorkingDateSelectorCard(
                    selectedDayKey = activeDayKey,
                    todayKey = todayKey,
                    onSelectDayKey = onSelectDayKey,
                    subtitleText = "${visibleMovements.size} mutasi",
                    onOpenCalendar = null,
                )
            }
        }

        when (movementsState) {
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
                        text = movementsState.message,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            is UiState.Success -> {
                if (visibleMovements.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_stock),
                                contentDescription = "Riwayat mutasi kosong",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(fluentCardShape(defaultRadius = 20.dp, fluentRadius = 8.dp)),
                            )
                            Text(
                                text = stringResource(R.string.empty_history_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (showAllDates) {
                                    stringResource(R.string.empty_history_desc)
                                } else {
                                    "Tidak ada mutasi stok pada ${formatFullIndonesianDate(activeDayKey)}."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 32.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(visibleMovements, key = { it.id }) { movement ->
                            HistoryMovementCard(
                                movement = movement,
                                useSackUnit = useSackUnit,
                                onEdit = { editingMovement = movement },
                                onDelete = { onDeleteMovement(movement) },
                            )
                        }
                    }
                }
            }
        }
    }

    val activeEditMovement = editingMovement
    if (activeEditMovement != null) {
        EditMovementDialog(
            movement = activeEditMovement,
            linkedItem = itemsById[activeEditMovement.itemId],
            useSackUnit = useSackUnit,
            sackWeightKg = sackWeightKg,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) editingMovement = null },
            onConfirm = { newType, newDelta, newNote, newCreatedAt, newUsedKg ->
                onUpdateMovement(
                    activeEditMovement,
                    newType,
                    newDelta,
                    newNote,
                    newCreatedAt,
                    newUsedKg,
                ) {
                    editingMovement = null
                }
            },
        )
    }
}

@Composable
private fun HistoryMovementCard(
    movement: StockMovement,
    useSackUnit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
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

    Card(
        shape = fluentCardShape(defaultRadius = 18.dp, fluentRadius = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = bgColor,
                modifier = Modifier.size(42.dp),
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
                verticalArrangement = Arrangement.spacedBy(3.dp),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${movement.typeEnum.label} • ${formatTimestamp(movement.createdAt)}",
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("history_edit_${movement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit catatan mutasi",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("history_delete_${movement.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Hapus catatan mutasi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SalesFinancialSummary
import com.example.ui.screens.CalendarDayBucket
import com.example.ui.screens.CalendarDayKey
import com.example.ui.screens.formatDayShortName
import com.example.ui.screens.formatFullIndonesianDate
import com.example.ui.screens.formatRelativeDayLabel
import com.example.ui.screens.shiftCalendarDay
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentSurfaceBorder

@Composable
fun DashboardDaySummaryCard(
    selectedDayKey: CalendarDayKey,
    todayKey: CalendarDayKey,
    daySummary: SalesFinancialSummary,
    salesCount: Int,
    modifier: Modifier = Modifier,
) {
    val isPast = selectedDayKey < todayKey
    val isSurplus = daySummary.profit >= 0L

    Card(
        shape = fluentCardShape(defaultRadius = 22.dp, fluentRadius = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPast) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (isPast) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
        } else {
            fluentCardBorder()
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_today_summary_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Ringkasan ${formatRelativeDayLabel(selectedDayKey, todayKey)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatFullIndonesianDate(selectedDayKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp),
                    color = if (isSurplus) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                ) {
                    Text(
                        text = if (isSurplus) "Surplus" else "Defisit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSurplus) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            SummaryMetricTile(
                label = "Penjualan",
                value = formatRupiah(daySummary.totalRevenue),
                subtitle = "$salesCount transaksi • ${formatKgDecimal(daySummary.totalSoldKg)}",
                valueColor = MaterialTheme.colorScheme.primary,
                valueStyle = MaterialTheme.typography.headlineMedium,
            )

            if (daySummary.rawMaterialUsages.isEmpty()) {
                SummaryMetricTile(
                    label = "Modal Bahan Baku",
                    value = formatRupiah(0L),
                    subtitle = "Belum ada bahan baku terpakai",
                    valueColor = MaterialTheme.colorScheme.error,
                    valueStyle = MaterialTheme.typography.headlineMedium,
                )
            } else {
                daySummary.rawMaterialUsages.forEach { usage ->
                    val usageSubtitle = when {
                        usage.usedSacks > 0L && usage.remainingKg > 1e-6 ->
                            "${usage.usedSacks} sak ${formatKgDecimal(usage.remainingKg)} • ${formatKgDecimal(usage.totalUsedKg)}"
                        usage.usedSacks > 0L ->
                            "${usage.usedSacks} sak • ${formatKgDecimal(usage.totalUsedKg)}"
                        else ->
                            "${formatKgDecimal(usage.totalUsedKg)} terpakai"
                    }
                    SummaryMetricTile(
                        label = "Modal ${usage.itemName}",
                        value = formatRupiah(usage.estimatedCostRupiah),
                        subtitle = usageSubtitle,
                        valueColor = MaterialTheme.colorScheme.error,
                        valueStyle = MaterialTheme.typography.headlineMedium,
                    )
                }
            }

            val profitSubtitle = when {
                daySummary.manualExpenseTotal > 0L && isSurplus ->
                    "Surplus • Biaya ${formatRupiah(daySummary.manualExpenseTotal)}"
                daySummary.manualExpenseTotal > 0L ->
                    "Defisit • Biaya ${formatRupiah(daySummary.manualExpenseTotal)}"
                isSurplus -> "Surplus bersih harian"
                else -> "Defisit harian"
            }

            SummaryMetricTile(
                label = "Laba Bersih",
                value = formatRupiah(daySummary.profit),
                subtitle = profitSubtitle,
                valueColor = if (isSurplus) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.error
                },
                valueStyle = MaterialTheme.typography.displaySmall,
                containerColor = if (isSurplus) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.40f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.40f)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardDateTrackerCard(
    selectedDayKey: CalendarDayKey,
    todayKey: CalendarDayKey,
    dayBuckets: Map<CalendarDayKey, CalendarDayBucket>,
    onSelectDayKey: (CalendarDayKey) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSalesForDay: (() -> Unit)? = null,
    onAddExpenseForDay: (() -> Unit)? = null,
    onOpenHistoryForDay: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val yesterdayKey = remember(todayKey) { shiftCalendarDay(todayKey, -1) }
    val isToday = selectedDayKey == todayKey
    val isYesterday = selectedDayKey == yesterdayKey
    val isPast = selectedDayKey < todayKey

    val windowEndDay = remember(selectedDayKey, todayKey) {
        val candidateEnd = shiftCalendarDay(selectedDayKey, 2)
        if (candidateEnd > todayKey) todayKey else candidateEnd
    }
    val trackingStripDays = remember(windowEndDay) {
        (-6..0).map { offset -> shiftCalendarDay(windowEndDay, offset) }
    }
    val stripListState = rememberLazyListState()
    LaunchedEffect(selectedDayKey, trackingStripDays) {
        val idx = trackingStripDays.indexOf(selectedDayKey)
        if (idx >= 0) {
            stripListState.animateScrollToItem(idx)
        }
    }

    val statusBadgeText = when {
        isToday -> "Hari Ini"
        isYesterday -> "Kemarin"
        else -> "Terdahulu"
    }

    Card(
        shape = fluentCardShape(defaultRadius = 22.dp, fluentRadius = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPast) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (isPast) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
        } else {
            fluentCardBorder()
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_date_tracker_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp),
                        color = if (isPast) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.EditCalendar,
                                contentDescription = "Tracking tanggal",
                                tint = if (isPast) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Tracking Tanggal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                shape = fluentControlShape(defaultRadius = 8.dp, fluentRadius = 4.dp),
                                color = if (isPast) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                            ) {
                                Text(
                                    text = statusBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPast) {
                                        MaterialTheme.colorScheme.onSecondary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isPast) {
                                "Menampilkan & mengedit data tanggal terpilih"
                            } else {
                                "Pantau aktivitas harian & tanggal sebelumnya"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TextButton(
                    onClick = onOpenCalendar,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_tracker_open_calendar"),
                ) {
                    Text("Kalender")
                }
            }

            // Active Date Navigator Row (< Tanggal >)
            Surface(
                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { onSelectDayKey(shiftCalendarDay(selectedDayKey, -1)) },
                        modifier = Modifier.testTag("dashboard_tracker_prev_day"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Tanggal sebelumnya",
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp))
                            .clickable { showDatePicker = true }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp)
                            .testTag("dashboard_tracker_pick_date"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Pilih tanggal di kalender",
                            tint = if (isPast) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatFullIndonesianDate(selectedDayKey),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = shiftCalendarDay(selectedDayKey, 1)
                            onSelectDayKey(if (next > todayKey) todayKey else next)
                        },
                        enabled = selectedDayKey < todayKey,
                        modifier = Modifier.testTag("dashboard_tracker_next_day"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Tanggal berikutnya",
                        )
                    }
                }
            }

            // 7-Day Visual Date Tracking Strip
            LazyRow(
                state = stripListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_tracker_week_strip"),
            ) {
                items(trackingStripDays, key = { "${it.year}_${it.month0}_${it.day}" }) { dayKey ->
                    val isSelected = dayKey == selectedDayKey
                    val isCurrentToday = dayKey == todayKey
                    val bucket = dayBuckets[dayKey]
                    val hasSales = (bucket?.salesCount ?: 0) > 0
                    val hasMovements = (bucket?.movementCount ?: 0) > 0
                    val hasExpenses = (bucket?.expenseCount ?: 0) > 0

                    val containerColor = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isCurrentToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    }
                    val contentColor = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isCurrentToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    val dayPillShape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp)
                    Surface(
                        shape = dayPillShape,
                        color = containerColor,
                        border = if (isCurrentToday && !isSelected) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            fluentCardBorder(selected = isSelected)
                        },
                        modifier = Modifier
                            .width(52.dp)
                            .heightIn(min = 64.dp)
                            .clip(dayPillShape)
                            .clickable { onSelectDayKey(dayKey) }
                            .testTag("dashboard_strip_day_${dayKey.year}_${dayKey.month0 + 1}_${dayKey.day}"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = formatDayShortName(dayKey),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = if (isSelected) 0.9f else 0.75f),
                                maxLines = 1,
                            )
                            Text(
                                text = dayKey.day.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(6.dp),
                            ) {
                                if (hasSales) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.primary
                                            ),
                                    )
                                }
                                if (hasMovements) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                else MaterialTheme.colorScheme.tertiary
                                            ),
                                    )
                                }
                                if (hasExpenses) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                                else MaterialTheme.colorScheme.error
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Date Chips
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = isToday,
                    onClick = { onSelectDayKey(todayKey) },
                    colors = chipColors,
                    label = { Text("Hari Ini") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_tracker_today_chip"),
                )
                FilterChip(
                    selected = isYesterday,
                    onClick = { onSelectDayKey(yesterdayKey) },
                    colors = chipColors,
                    label = { Text("Kemarin") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_tracker_yesterday_chip"),
                )
                FilterChip(
                    selected = !isToday && !isYesterday,
                    onClick = { showDatePicker = true },
                    colors = chipColors,
                    label = { Text("Pilih Tanggal") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_tracker_calendar_chip"),
                )
            }

            // Quick Action Buttons for Tracked Date
            if (selectedDayKey <= todayKey &&
                (onOpenSalesForDay != null || onAddExpenseForDay != null || onOpenHistoryForDay != null)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (onOpenSalesForDay != null) {
                        FilledTonalButton(
                            onClick = onOpenSalesForDay,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_tracker_sales_action"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PointOfSale,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Penjualan")
                        }
                    }
                    if (onAddExpenseForDay != null) {
                        OutlinedButton(
                            onClick = onAddExpenseForDay,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_tracker_add_expense_action"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Biaya")
                        }
                    }
                    if (onOpenHistoryForDay != null) {
                        OutlinedButton(
                            onClick = onOpenHistoryForDay,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_tracker_history_action"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Mutasi")
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        PastDatePickerDialog(
            initialDayKey = selectedDayKey,
            todayKey = todayKey,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                onSelectDayKey(picked)
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    valueStyle: TextStyle,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val cellShape = fluentCardShape(defaultRadius = 16.dp, fluentRadius = 6.dp)
    Surface(
        shape = cellShape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .fluentSurfaceBorder(cellShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = valueStyle,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

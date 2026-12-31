package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.screens.CalendarDayKey
import com.example.ui.screens.dayKeyToUtcDatePickerMillis
import com.example.ui.screens.formatFullIndonesianDate
import com.example.ui.screens.formatTodayShortDate
import com.example.ui.screens.shiftCalendarDay
import com.example.ui.screens.utcDatePickerMillisToDayKey
import com.example.ui.theme.LocalInsideOverlayWindow
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.isDarkAppTheme
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentDialogBorderModifier
import com.example.ui.theme.fluentDialogContainerColor
import com.example.ui.theme.fluentDialogElevation
import com.example.ui.theme.fluentDialogShape
import com.example.ui.theme.glassBlur
import androidx.compose.material3.DatePickerDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDatePickerDialog(
    initialDayKey: CalendarDayKey,
    todayKey: CalendarDayKey,
    onDismiss: () -> Unit,
    onConfirm: (CalendarDayKey) -> Unit,
) {
    val safeInitial = if (initialDayKey > todayKey) todayKey else initialDayKey
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = dayKeyToUtcDatePickerMillis(safeInitial),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcDatePickerMillisToDayKey(utcTimeMillis) <= todayKey
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year in 2000..todayKey.year
            }
        },
    )
    val dialogShape = fluentDialogShape(defaultRadius = 24.dp)
    val dialogContainer = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        tonalElevation = fluentDialogElevation(),
        colors = DatePickerDefaults.colors(containerColor = dialogContainer),
        modifier = Modifier.fluentDialogBorderModifier(dialogShape),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    val picked = if (millis != null) {
                        val candidate = utcDatePickerMillisToDayKey(millis)
                        if (candidate > todayKey) todayKey else candidate
                    } else {
                        safeInitial
                    }
                    onConfirm(picked)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("past_date_picker_confirm"),
            ) {
                Text("Pilih")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Batal")
            }
        },
    ) {
        CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(containerColor = dialogContainer),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDateField(
    selectedDayKey: CalendarDayKey,
    todayKey: CalendarDayKey,
    onSelectDayKey: (CalendarDayKey) -> Unit,
    label: String = "Tanggal Transaksi",
    enabled: Boolean = true,
    testTag: String = "transaction_date_picker",
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val yesterdayKey = remember(todayKey) { shiftCalendarDay(todayKey, -1) }
    val isToday = selectedDayKey == todayKey
    val isYesterday = selectedDayKey == yesterdayKey
    val dayBadge = when {
        isToday -> "Hari Ini"
        isYesterday -> "Kemarin"
        else -> "Terdahulu"
    }
    val isDark = isDarkAppTheme()
    val fieldShape = fluentCardShape(defaultRadius = 14.dp, fluentRadius = 8.dp)
    val rowShape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp)

    Surface(
        shape = fieldShape,
        color = if (!isToday && !isDark) {
            fluentGlassAlpha(MaterialTheme.colorScheme.secondaryContainer, 0.48f)
        } else {
            fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (!isToday) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = fieldShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .clickable(enabled = enabled) { showDatePicker = true }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditCalendar,
                        contentDescription = label,
                        tint = if (!isToday) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatFullIndonesianDate(selectedDayKey),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = fluentControlShape(defaultRadius = 8.dp, fluentRadius = 4.dp),
                    color = when {
                        isDark -> fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.72f)
                        !isToday -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = dayBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            isDark && !isToday -> MaterialTheme.colorScheme.secondary
                            isDark -> MaterialTheme.colorScheme.primary
                            !isToday -> MaterialTheme.colorScheme.onSecondary
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = isToday,
                    onClick = { if (enabled) onSelectDayKey(todayKey) },
                    enabled = enabled,
                    label = { Text("Hari Ini") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_today_chip"),
                )
                FilterChip(
                    selected = isYesterday,
                    onClick = { if (enabled) onSelectDayKey(yesterdayKey) },
                    enabled = enabled,
                    label = { Text("Kemarin") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_yesterday_chip"),
                )
                FilterChip(
                    selected = !isToday && !isYesterday,
                    onClick = { if (enabled) showDatePicker = true },
                    enabled = enabled,
                    label = { Text("Pilih Tanggal") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_calendar_chip"),
                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkingDateSelectorCard(
    selectedDayKey: CalendarDayKey,
    todayKey: CalendarDayKey,
    onSelectDayKey: (CalendarDayKey) -> Unit,
    subtitleText: String? = null,
    onOpenCalendar: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val yesterdayKey = remember(todayKey) { shiftCalendarDay(todayKey, -1) }
    val isToday = selectedDayKey == todayKey
    val isYesterday = selectedDayKey == yesterdayKey
    val isPast = selectedDayKey < todayKey

    val isDark = isDarkAppTheme()
    val selectorCardShape = fluentCardShape(defaultRadius = 18.dp, fluentRadius = 8.dp)
    Card(
        shape = selectorCardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPast && !isDark) {
                fluentGlassAlpha(MaterialTheme.colorScheme.secondaryContainer, 0.42f)
            } else {
                fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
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
            .glassBlur(shape = selectorCardShape)
            .testTag("working_date_selector_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { onSelectDayKey(shiftCalendarDay(selectedDayKey, -1)) },
                    modifier = Modifier.testTag("working_date_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Tanggal sebelumnya",
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp))
                        .clickable { showDatePicker = true }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("working_date_picker_button"),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Pilih tanggal",
                            tint = if (isPast) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = formatFullIndonesianDate(selectedDayKey),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!subtitleText.isNullOrBlank() || isPast) {
                        val infoText = when {
                            isYesterday -> "Mode edit kemarin • ${subtitleText ?: formatTodayShortDate(selectedDayKey)}"
                            isPast -> "Mode tanggal terdahulu • ${subtitleText ?: formatTodayShortDate(selectedDayKey)}"
                            else -> subtitleText.orEmpty()
                        }
                        if (infoText.isNotBlank()) {
                            Text(
                                text = infoText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPast) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        val next = shiftCalendarDay(selectedDayKey, 1)
                        onSelectDayKey(if (next > todayKey) todayKey else next)
                    },
                    enabled = selectedDayKey < todayKey,
                    modifier = Modifier.testTag("working_date_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Tanggal berikutnya",
                    )
                }
            }

            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainer, 0.56f),
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = if (isDark) {
                    fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.78f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                selectedLabelColor = if (isDark) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    FilterChip(
                        selected = isToday,
                        onClick = { onSelectDayKey(todayKey) },
                        colors = chipColors,
                        label = { Text("Hari Ini") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("working_date_today_chip"),
                    )
                    FilterChip(
                        selected = isYesterday,
                        onClick = { onSelectDayKey(yesterdayKey) },
                        colors = chipColors,
                        label = { Text("Kemarin") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("working_date_yesterday_chip"),
                    )
                }
                if (onOpenCalendar != null) {
                    TextButton(
                        onClick = onOpenCalendar,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("working_date_full_calendar_button"),
                    ) {
                        Text("Kalender")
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

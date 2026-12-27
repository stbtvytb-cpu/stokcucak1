package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppSettings
import com.example.data.ExpenseRecord
import com.example.data.GradientPreset
import com.example.data.ImageBackgroundPreset
import com.example.data.SaleRecord
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.StqBackupCodec
import com.example.data.StqBackupPayload
import com.example.data.ThemeMode
import com.example.ui.components.formatCompactNumber
import com.example.ui.components.formatKgDecimal
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatStockDisplay
import com.example.ui.components.formatTotalWeightKg
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkChampagnePrimary
import com.example.ui.theme.DarkSurfaceContainerHigh
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.WarmBackground
import com.example.ui.theme.WarmSurfaceContainer
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentDialogBorderModifier
import com.example.ui.theme.fluentDialogContainerColor
import com.example.ui.theme.fluentDialogElevation
import com.example.ui.theme.fluentDialogShape
import com.example.ui.theme.gradientColorsFor
import com.example.ui.theme.gradientGlowColorFor
import com.example.ui.theme.imageDrawableFor
import com.example.ui.theme.resolveManualPrimaryPair
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsSubMenu {
    MAIN,
    ACCOUNT_SYNC,
    APPEARANCE,
    SACK_UNIT,
    INVENTORY_PREFS,
    DATA_EXPORT,
    ABOUT,
}

@Composable
fun SettingsScreen(
    activeSubMenu: SettingsSubMenu,
    onNavigateSubMenu: (SettingsSubMenu) -> Unit,
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    pendingWritesCount: Int,
    localPendingSyncCount: Int,
    isSyncingLocal: Boolean,
    isMutating: Boolean = false,
    items: List<StockItem>,
    movements: List<StockMovement> = emptyList(),
    sales: List<SaleRecord> = emptyList(),
    expenses: List<ExpenseRecord> = emptyList(),
    settings: AppSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit = {},
    onSetImagePreset: (ImageBackgroundPreset) -> Unit = {},
    onSaveCustomBackgroundImage: suspend (Uri) -> Boolean = { false },
    onClearCustomBackgroundImage: () -> Unit = {},
    onSetManualPrimaryColor: (Int?) -> Unit = {},
    onSetDynamicColor: (Boolean) -> Unit,
    onSetFluentDesign: (ThemeMode, Boolean) -> Unit = { _, _ -> },
    onSetDefaultMinStock: (Long) -> Unit,
    onSetShowLowStockAlerts: (Boolean) -> Unit,
    onSetConfirmBeforeDelete: (Boolean) -> Unit,
    onSetUseSackUnit: (Boolean) -> Unit,
    onSetSackWeightKg: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onSwitchToCloud: () -> Unit,
    onSyncLocalToCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onClearLocalOfflineData: () -> Unit,
    onImportStqBackup: (StqBackupPayload, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = activeSubMenu != SettingsSubMenu.MAIN) {
        onNavigateSubMenu(SettingsSubMenu.MAIN)
    }

    AnimatedContent(
        targetState = activeSubMenu,
        transitionSpec = {
            if (targetState != SettingsSubMenu.MAIN) {
                (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(150)))
            } else {
                (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(150)))
            }
        },
        label = "SettingsSubMenuTransition",
        modifier = modifier.fillMaxSize(),
    ) { destination ->
        when (destination) {
            SettingsSubMenu.MAIN -> SettingsMainMenu(
                user = user,
                isLocalOfflineMode = isLocalOfflineMode,
                isOnline = isOnline,
                localPendingSyncCount = localPendingSyncCount,
                settings = settings,
                itemsCount = items.size,
                onOpenProfile = onOpenProfile,
                onSelectSubMenu = onNavigateSubMenu,
            )

            SettingsSubMenu.ACCOUNT_SYNC -> AccountSyncSubMenu(
                user = user,
                isLocalOfflineMode = isLocalOfflineMode,
                isOnline = isOnline,
                pendingWritesCount = pendingWritesCount,
                localPendingSyncCount = localPendingSyncCount,
                isSyncingLocal = isSyncingLocal,
                customProfileImagePath = settings.customProfileImagePath,
                customProfileImageVersion = settings.customProfileImageVersion,
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
                onSwitchToCloud = onSwitchToCloud,
                onSyncLocalToCloud = onSyncLocalToCloud,
                onRequestSignOut = onRequestSignOut,
            )

            SettingsSubMenu.APPEARANCE -> AppearanceSubMenu(
                settings = settings,
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
                onSetThemeMode = onSetThemeMode,
                onSetGradientPreset = onSetGradientPreset,
                onSetImagePreset = onSetImagePreset,
                onSaveCustomBackgroundImage = onSaveCustomBackgroundImage,
                onClearCustomBackgroundImage = onClearCustomBackgroundImage,
                onSetManualPrimaryColor = onSetManualPrimaryColor,
                onSetDynamicColor = onSetDynamicColor,
                onSetFluentDesign = onSetFluentDesign,
                onNotify = onNotify,
            )

            SettingsSubMenu.SACK_UNIT -> SackUnitSubMenu(
                settings = settings,
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
                onSetUseSackUnit = onSetUseSackUnit,
                onSetSackWeightKg = onSetSackWeightKg,
            )

            SettingsSubMenu.INVENTORY_PREFS -> InventoryPrefsSubMenu(
                settings = settings,
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
                onSetDefaultMinStock = onSetDefaultMinStock,
                onSetShowLowStockAlerts = onSetShowLowStockAlerts,
                onSetConfirmBeforeDelete = onSetConfirmBeforeDelete,
            )

            SettingsSubMenu.DATA_EXPORT -> DataExportSubMenu(
                isLocalOfflineMode = isLocalOfflineMode,
                isMutating = isMutating,
                items = items,
                movements = movements,
                sales = sales,
                expenses = expenses,
                settings = settings,
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
                onClearLocalOfflineData = onClearLocalOfflineData,
                onImportStqBackup = onImportStqBackup,
                onNotify = onNotify,
            )

            SettingsSubMenu.ABOUT -> AboutSubMenu(
                onBack = { onNavigateSubMenu(SettingsSubMenu.MAIN) },
            )
        }
    }
}

@Composable
private fun SettingsMainMenu(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    localPendingSyncCount: Int,
    settings: AppSettings,
    itemsCount: Int,
    onOpenProfile: () -> Unit,
    onSelectSubMenu: (SettingsSubMenu) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            val profileTitle = settings.ownerName.ifBlank {
                if (isLocalOfflineMode) "Pemilik Toko (Lokal)" else (user?.displayName ?: "Akun Google")
            }
            val profileSubtitle = buildString {
                if (settings.businessName.isNotBlank()) {
                    append(settings.businessName)
                    append(" • ")
                }
                append(
                    when {
                        isLocalOfflineMode -> "Mode Offline • Ketuk untuk buka profil"
                        isOnline -> user?.email ?: "Sinkronisasi Cloud Aktif"
                        else -> "Sedang Offline • Cache Lokal Aktif"
                    }
                )
            }
            Card(
                shape = fluentCardShape(defaultRadius = 22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = fluentCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfile)
                    .testTag("settings_profile_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    UserAvatarBadge(
                        user = user,
                        isLocalOfflineMode = isLocalOfflineMode,
                        sizeDp = 50,
                        customProfileImagePath = settings.customProfileImagePath,
                        customProfileImageVersion = settings.customProfileImageVersion,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profileTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = profileSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Buka profil pengguna",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Text(
                text = "Menu Pengaturan",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        item {
            Card(
                shape = fluentCardShape(defaultRadius = 22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = fluentCardBorder(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_account,
                        title = "Akun & Sinkronisasi",
                        subtitle = when {
                            isLocalOfflineMode -> "Mode Offline Lokal"
                            localPendingSyncCount > 0 -> "$localPendingSyncCount barang lokal belum disinkron"
                            isOnline -> "Cloud Google terhubung"
                            else -> "Offline • Cache cloud aktif"
                        },
                        testTag = "submenu_account_sync",
                        onClick = { onSelectSubMenu(SettingsSubMenu.ACCOUNT_SYNC) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_palette,
                        title = "Tampilan & Tema",
                        subtitle = buildString {
                            append(
                                when (settings.themeMode) {
                                    ThemeMode.LIGHT -> if (settings.dynamicColor) "Terang • Warna Dinamis" else "Terang"
                                    ThemeMode.DARK -> if (settings.dynamicColor) "Gelap • Warna Dinamis" else "Gelap"
                                    ThemeMode.GRADIENT -> "Gradient • ${settings.gradientPreset.label}"
                                    ThemeMode.IMAGE -> if (settings.customBackgroundImagePath.isNotBlank()) {
                                        "Gambar • Unggahan Perangkat"
                                    } else {
                                        "Gambar • ${settings.imagePreset.label}"
                                    }
                                }
                            )
                            if (settings.isFluentDesignActive) {
                                append(" • Fluent")
                            }
                        },
                        testTag = "submenu_appearance",
                        onClick = { onSelectSubMenu(SettingsSubMenu.APPEARANCE) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_scale,
                        title = "Satuan Sak",
                        subtitle = if (settings.useSackUnit) {
                            "Aktif • 1 sak = ${settings.sackWeightKg} kg"
                        } else {
                            "Nonaktif • Pilihan berat: ${settings.sackWeightKg} kg/sak"
                        },
                        testTag = "submenu_sack_unit",
                        onClick = { onSelectSubMenu(SettingsSubMenu.SACK_UNIT) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_stock_adjust,
                        title = "Preferensi Inventaris",
                        subtitle = "Batas min. default ${settings.defaultMinStock} • ${
                            if (settings.showLowStockAlerts) "Peringatan aktif" else "Peringatan nonaktif"
                        }",
                        testTag = "submenu_inventory_prefs",
                        onClick = { onSelectSubMenu(SettingsSubMenu.INVENTORY_PREFS) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_storage,
                        title = "Data & Ekspor",
                        subtitle = "$itemsCount barang tercatat • Cadangan .stq & laporan",
                        testTag = "submenu_data_export",
                        onClick = { onSelectSubMenu(SettingsSubMenu.DATA_EXPORT) },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsMenuRow(
                        iconRes = R.drawable.ic_flat_info,
                        title = "Tentang StokKu",
                        subtitle = "Versi 1.0 • Informasi aplikasi",
                        testTag = "submenu_about",
                        onClick = { onSelectSubMenu(SettingsSubMenu.ABOUT) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SubMenuHeader(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("submenu_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali ke menu pengaturan",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun AccountSyncSubMenu(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    pendingWritesCount: Int,
    localPendingSyncCount: Int,
    isSyncingLocal: Boolean,
    customProfileImagePath: String = "",
    customProfileImageVersion: Long = 0L,
    onBack: () -> Unit,
    onSwitchToCloud: () -> Unit,
    onSyncLocalToCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Akun & Sinkronisasi", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UserAvatarBadge(
                                user = user,
                                isLocalOfflineMode = isLocalOfflineMode,
                                sizeDp = 48,
                                customProfileImagePath = customProfileImagePath,
                                customProfileImageVersion = customProfileImageVersion,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isLocalOfflineMode) "Mode Offline Lokal" else (user?.displayName ?: "Akun Google"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isLocalOfflineMode) {
                                        "Penyimpanan perangkat (Room SQLite)"
                                    } else {
                                        user?.email ?: "Terhubung ke Firestore"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (!isLocalOfflineMode && isOnline) {
                                        R.drawable.ic_flat_cloud_sync
                                    } else {
                                        R.drawable.ic_flat_cloud_off
                                    }
                                ),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = when {
                                    isLocalOfflineMode -> "Mode offline aktif — tidak memerlukan koneksi internet."
                                    !isOnline -> "Koneksi terputus — perubahan disimpan di cache lokal ($pendingWritesCount tertunda)."
                                    pendingWritesCount > 0 -> "Sedang menyinkronkan $pendingWritesCount perubahan..."
                                    else -> "Terhubung ke internet dan tersinkron penuh."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (isLocalOfflineMode) {
                item {
                    Button(
                        onClick = onSwitchToCloud,
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Masuk dengan Google (Sinkron Cloud)")
                    }
                }
            } else {
                if (localPendingSyncCount > 0) {
                    item {
                        Button(
                            onClick = onSyncLocalToCloud,
                            enabled = isOnline && !isSyncingLocal,
                            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            if (isSyncingLocal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("Sinkronkan $localPendingSyncCount Barang Lokal")
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onRequestSignOut,
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSubMenu(
    settings: AppSettings,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetImagePreset: (ImageBackgroundPreset) -> Unit,
    onSaveCustomBackgroundImage: suspend (Uri) -> Boolean,
    onClearCustomBackgroundImage: () -> Unit,
    onSetManualPrimaryColor: (Int?) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetFluentDesign: (ThemeMode, Boolean) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isUploadingImage by remember { mutableStateOf(false) }
    var showCustomPrimaryDialog by remember { mutableStateOf(false) }

    fun handlePickedImage(uri: Uri?) {
        if (uri == null) return
        isUploadingImage = true
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val saved = onSaveCustomBackgroundImage(uri)
            isUploadingImage = false
            onNotify(
                if (saved) {
                    "Gambar latar berhasil dipasang."
                } else {
                    "Gagal memuat gambar dari perangkat."
                }
            )
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = ::handlePickedImage,
    )
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = ::handlePickedImage,
    )
    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = ::handlePickedImage,
    )

    fun launchFilePicker() {
        try {
            openDocumentLauncher.launch(arrayOf("image/*"))
        } catch (_: ActivityNotFoundException) {
            try {
                getContentLauncher.launch("image/*")
            } catch (_: ActivityNotFoundException) {
                onNotify("Tidak ditemukan pemilih berkas gambar di perangkat ini.")
            }
        } catch (_: SecurityException) {
            try {
                getContentLauncher.launch("image/*")
            } catch (_: Exception) {
                onNotify("Gagal membuka pemilih berkas gambar.")
            }
        }
    }

    fun launchGalleryOrFallback() {
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to OpenDocument / GetContent
            } catch (_: SecurityException) {
                // Fall back to OpenDocument / GetContent
            }
        }
        launchFilePicker()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Tampilan & Tema", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Pilih Tema Aplikasi",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemeChoiceCard(
                            mode = ThemeMode.LIGHT,
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            settings = settings,
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChoiceCard(
                            mode = ThemeMode.DARK,
                            selected = settings.themeMode == ThemeMode.DARK,
                            settings = settings,
                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemeChoiceCard(
                            mode = ThemeMode.GRADIENT,
                            selected = settings.themeMode == ThemeMode.GRADIENT,
                            settings = settings,
                            onClick = { onSetThemeMode(ThemeMode.GRADIENT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeChoiceCard(
                            mode = ThemeMode.IMAGE,
                            selected = settings.themeMode == ThemeMode.IMAGE,
                            settings = settings,
                            onClick = { onSetThemeMode(ThemeMode.IMAGE) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                val activeMode = settings.themeMode
                val isFluentForActive = settings.isFluentEnabledFor(activeMode)
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetFluentDesign(activeMode, !isFluentForActive) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("toggle_fluent_design"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Fluent Design System",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Surface(
                                        shape = fluentControlShape(defaultRadius = 6.dp, fluentRadius = 4.dp),
                                        color = if (isFluentForActive) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    ) {
                                        Text(
                                            text = if (isFluentForActive) "Aktif" else "Nonaktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isFluentForActive) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Tema diterapkan (${activeMode.label}): efek Acrylic & Mica, sudut presisi, dan garis tepi halus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = isFluentForActive,
                                onCheckedChange = { enabled -> onSetFluentDesign(activeMode, enabled) },
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Pengaturan Fluent per Tema",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                                ThemeMode.entries.forEach { mode ->
                                    val enabledForMode = settings.isFluentEnabledFor(mode)
                                    FilterChip(
                                        selected = enabledForMode,
                                        onClick = { onSetFluentDesign(mode, !enabledForMode) },
                                        colors = chipColors,
                                        label = {
                                            Text(
                                                text = if (enabledForMode) "${mode.label}: Aktif" else "${mode.label}: Nonaktif",
                                            )
                                        },
                                        modifier = Modifier.testTag("fluent_theme_chip_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (settings.themeMode == ThemeMode.GRADIENT) {
                item {
                    Card(
                        shape = fluentCardShape(defaultRadius = 20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = fluentCardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Pilihan Warna Gradient",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GradientPreset.entries.forEach { preset ->
                                    val selected = settings.gradientPreset == preset
                                    val presetShape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp)
                                    Surface(
                                        shape = presetShape,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(presetShape)
                                            .clickable { onSetGradientPreset(preset) }
                                            .testTag("gradient_preset_${preset.name.lowercase()}"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = gradientColorsFor(preset),
                                                        start = Offset.Zero,
                                                        end = Offset(240f, 160f),
                                                    )
                                                )
                                                .padding(horizontal = 10.dp, vertical = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ManualPrimaryColorCard(
                    manualColorArgb = settings.manualPrimaryColorArgb,
                    activePrimaryColor = MaterialTheme.colorScheme.primary,
                    onSelectColor = onSetManualPrimaryColor,
                    onOpenCustomPicker = { showCustomPrimaryDialog = true },
                )
            }

            item {
                val presetDrawable = imageDrawableFor(settings.imagePreset)
                val customFile = settings.customBackgroundImagePath
                    .takeIf { it.isNotBlank() }
                    ?.let { File(it) }
                    ?.takeIf { it.exists() }
                val isInspection = LocalInspectionMode.current
                val previewPainter = if (isInspection) painterResource(presetDrawable) else null
                val imageModel = if (customFile != null) {
                    ImageRequest.Builder(context)
                        .data(customFile)
                        .setParameter("bg_version", settings.customBackgroundVersion)
                        .crossfade(true)
                        .build()
                } else {
                    presetDrawable
                }

                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Pratinjau gambar latar tema",
                                placeholder = previewPainter,
                                error = painterResource(presetDrawable),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp)),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Latar Gambar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (customFile != null) {
                                        "Menggunakan gambar unggahan dari perangkat"
                                    } else {
                                        "Gambar bawaan aktif: ${settings.imagePreset.label}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            text = "Pilih Gambar Bawaan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageBackgroundPreset.entries.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowPresets.forEach { preset ->
                                        val isPresetSelected = customFile == null &&
                                            settings.themeMode == ThemeMode.IMAGE &&
                                            settings.imagePreset == preset
                                        val drawableRes = imageDrawableFor(preset)
                                        val presetPreviewPainter = if (isInspection) {
                                            painterResource(drawableRes)
                                        } else {
                                            null
                                        }
                                        val thumbShape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp)
                                        Surface(
                                            shape = thumbShape,
                                            border = BorderStroke(
                                                width = if (isPresetSelected) 2.dp else 1.dp,
                                                color = if (isPresetSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(92.dp)
                                                .clip(thumbShape)
                                                .clickable(enabled = !isUploadingImage) {
                                                    onSetImagePreset(preset)
                                                }
                                                .testTag("image_preset_${preset.name.lowercase()}"),
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                AsyncImage(
                                                    model = drawableRes,
                                                    contentDescription = "Gambar latar ${preset.label}",
                                                    placeholder = presetPreviewPainter,
                                                    error = painterResource(drawableRes),
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    Color.Transparent,
                                                                    Color.Black.copy(alpha = 0.72f),
                                                                ),
                                                            ),
                                                        ),
                                                )
                                                if (isPresetSelected) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color(0xD90A120E),
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                            .size(22.dp),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Filled.CheckCircle,
                                                                contentDescription = "Terpilih",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = preset.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = ::launchGalleryOrFallback,
                            enabled = !isUploadingImage,
                            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upload_theme_image_button"),
                        ) {
                            if (isUploadingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Memasang Gambar...")
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_flat_gallery),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Unggah Gambar dari Perangkat")
                            }
                        }

                        OutlinedButton(
                            onClick = ::launchFilePicker,
                            enabled = !isUploadingImage,
                            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("upload_theme_image_file_button"),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_folder),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Pilih dari File / Folder")
                        }

                        if (customFile != null) {
                            OutlinedButton(
                                onClick = {
                                    onClearCustomBackgroundImage()
                                    onNotify("Latar dikembalikan ke gambar bawaan.")
                                },
                                enabled = !isUploadingImage,
                                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_theme_image_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Gunakan Gambar Bawaan")
                            }
                        }
                    }
                }
            }

            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (settings.themeMode == ThemeMode.LIGHT || settings.themeMode == ThemeMode.DARK)
            ) {
                item {
                    Card(
                        shape = fluentCardShape(defaultRadius = 20.dp),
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
                                .clickable { onSetDynamicColor(!settings.dynamicColor) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Warna Dinamis (Material You)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Sesuaikan palet warna aplikasi dengan wallpaper perangkat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.dynamicColor,
                                onCheckedChange = onSetDynamicColor,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomPrimaryDialog) {
        val initialSeed = settings.manualPrimaryColorArgb
            ?: MaterialTheme.colorScheme.primary.toArgb()
        CustomPrimaryColorDialog(
            initialColorArgb = initialSeed,
            isLightTheme = settings.themeMode == ThemeMode.LIGHT,
            hasManualOverride = settings.manualPrimaryColorArgb != null,
            onDismiss = { showCustomPrimaryDialog = false },
            onResetAuto = {
                onSetManualPrimaryColor(null)
                showCustomPrimaryDialog = false
            },
            onApply = { chosenArgb ->
                onSetManualPrimaryColor(chosenArgb)
                showCustomPrimaryDialog = false
            },
        )
    }
}

private data class PrimaryColorSwatch(
    val label: String,
    val argb: Int,
)

private val PrimaryColorSwatches = listOf(
    PrimaryColorSwatch("Emas", 0xFFF0CA89.toInt()),
    PrimaryColorSwatch("Safir", 0xFF60A5FA.toInt()),
    PrimaryColorSwatch("Tembaga", 0xFFFF9866.toInt()),
    PrimaryColorSwatch("Rubi", 0xFFF43F5E.toInt()),
    PrimaryColorSwatch("Amethyst", 0xFFA78BFA.toInt()),
    PrimaryColorSwatch("Sian", 0xFF22D3EE.toInt()),
    PrimaryColorSwatch("Pinus", 0xFF2D6A4F.toInt()),
    PrimaryColorSwatch("Perak", 0xFFD6D8DE.toInt()),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualPrimaryColorCard(
    manualColorArgb: Int?,
    activePrimaryColor: Color,
    onSelectColor: (Int?) -> Unit,
    onOpenCustomPicker: () -> Unit,
) {
    val activeHex = remember(activePrimaryColor) {
        String.format("#%06X", 0xFFFFFF and activePrimaryColor.toArgb())
    }
    Card(
        shape = fluentCardShape(defaultRadius = 20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = activePrimaryColor,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp),
                ) {}
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Warna Primer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (manualColorArgb == null) {
                            "Otomatis menyesuaikan tema ($activeHex)"
                        } else {
                            "Diatur manual ($activeHex)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = manualColorArgb == null,
                    onClick = { onSelectColor(null) },
                    label = { Text("Otomatis") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("primary_color_auto_chip"),
                )
                FilterChip(
                    selected = manualColorArgb != null &&
                        PrimaryColorSwatches.none { it.argb == manualColorArgb },
                    onClick = onOpenCustomPicker,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text("Atur Sendiri") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("primary_color_custom_button"),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PrimaryColorSwatches.forEach { swatch ->
                    val isSelected = manualColorArgb == swatch.argb
                    val swatchColor = Color(swatch.argb)
                    val checkTint = if (swatchColor.luminance() > 0.35f) {
                        Color(0xFF141414)
                    } else {
                        Color.White
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectColor(swatch.argb) }
                            .testTag("primary_swatch_${swatch.label.lowercase()}"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = swatchColor,
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.size(34.dp),
                        ) {
                            if (isSelected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Warna ${swatch.label} terpilih",
                                        tint = checkTint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPrimaryColorDialog(
    initialColorArgb: Int,
    isLightTheme: Boolean,
    hasManualOverride: Boolean,
    onDismiss: () -> Unit,
    onResetAuto: () -> Unit,
    onApply: (Int) -> Unit,
) {
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColorArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.20f, 1f)) }
    var hexInput by remember {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and initialColorArgb))
    }
    var hexError by remember { mutableStateOf<String?>(null) }

    val rawSelectedArgb = remember(hue, saturation, value) {
        android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    }
    val (previewPrimary, previewOnPrimary) = remember(rawSelectedArgb, isLightTheme) {
        resolveManualPrimaryPair(rawSelectedArgb, isLightTheme)
    }

    fun syncHexFromHsv(h: Float, s: Float, v: Float) {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        hexInput = String.format("#%06X", 0xFFFFFF and argb)
        hexError = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = fluentDialogShape(),
        containerColor = fluentDialogContainerColor(),
        tonalElevation = fluentDialogElevation(),
        modifier = Modifier.fluentDialogBorderModifier(),
        title = { Text("Atur Warna Primer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    color = previewPrimary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Pratinjau Warna Primer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = previewOnPrimary,
                            )
                            Text(
                                text = String.format("#%06X", 0xFFFFFF and previewPrimary.toArgb()),
                                style = MaterialTheme.typography.labelSmall,
                                color = previewOnPrimary.copy(alpha = 0.88f),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(rawSelectedArgb),
                            border = BorderStroke(1.5.dp, previewOnPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.size(28.dp),
                        ) {}
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Corak (${hue.toInt()}°)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red,
                                    )
                                )
                            )
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            syncHexFromHsv(hue, saturation, value)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(rawSelectedArgb),
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("custom_primary_hue_slider"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saturasi (${(saturation * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            syncHexFromHsv(hue, saturation, value)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("custom_primary_sat_slider"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Kecerahan (${(value * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            syncHexFromHsv(hue, saturation, value)
                        },
                        valueRange = 0.20f..1f,
                        modifier = Modifier.testTag("custom_primary_val_slider"),
                    )
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().take(7)
                        hexInput = cleaned
                        val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                        if (normalized.matches(Regex("^#[0-9A-F]{6}$"))) {
                            val parsed = android.graphics.Color.parseColor(normalized)
                            val parsedHsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed, parsedHsv)
                            hue = parsedHsv[0]
                            saturation = parsedHsv[1]
                            value = parsedHsv[2].coerceAtLeast(0.20f)
                            hexError = null
                        } else {
                            hexError = "Gunakan format #RRGGBB"
                        }
                    },
                    label = { Text("Kode Hex") },
                    singleLine = true,
                    isError = hexError != null,
                    supportingText = hexError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_primary_hex_input"),
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasManualOverride) {
                    TextButton(onClick = onResetAuto) {
                        Text("Otomatis")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(rawSelectedArgb) },
                enabled = hexError == null,
                modifier = Modifier.testTag("custom_primary_apply_button"),
            ) {
                Text("Terapkan")
            }
        },
    )
}

@Composable
private fun ThemeChoiceCard(
    mode: ThemeMode,
    selected: Boolean,
    settings: AppSettings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val icon = when (mode) {
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
        ThemeMode.GRADIENT -> Icons.Filled.Gradient
        ThemeMode.IMAGE -> Icons.Filled.Image
    }

    val choiceCardShape = fluentCardShape(defaultRadius = 18.dp)
    Card(
        shape = choiceCardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(choiceCardShape)
            .clickable(onClick = onClick)
            .testTag("theme_option_${mode.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp)),
            ) {
                when (mode) {
                    ThemeMode.LIGHT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WarmBackground)
                                .padding(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(ForestPrimary),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(WarmSurfaceContainer),
                                )
                            }
                        }
                    }

                    ThemeMode.DARK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DarkBackground)
                                .padding(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(DarkChampagnePrimary),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(DarkSurfaceContainerHigh),
                                )
                            }
                        }
                    }

                    ThemeMode.GRADIENT -> {
                        val baseColors = gradientColorsFor(settings.gradientPreset)
                        val glowColor = gradientGlowColorFor(settings.gradientPreset)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = baseColors,
                                        start = Offset.Zero,
                                        end = Offset(320f, 160f),
                                    )
                                )
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(glowColor.copy(alpha = 0.35f), Color.Transparent),
                                        center = Offset(240f, 30f),
                                        radius = 180f,
                                    )
                                ),
                        )
                    }

                    ThemeMode.IMAGE -> {
                        val presetDrawable = imageDrawableFor(settings.imagePreset)
                        val customFile = settings.customBackgroundImagePath
                            .takeIf { it.isNotBlank() }
                            ?.let { File(it) }
                            ?.takeIf { it.exists() }
                        val previewPainter = if (isInspection) painterResource(presetDrawable) else null
                        val imageModel = if (customFile != null) {
                            ImageRequest.Builder(context)
                                .data(customFile)
                                .setParameter("bg_version", settings.customBackgroundVersion)
                                .crossfade(true)
                                .build()
                        } else {
                            presetDrawable
                        }
                        AsyncImage(
                            model = imageModel,
                            contentDescription = null,
                            placeholder = previewPainter,
                            error = painterResource(presetDrawable),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                if (settings.isFluentEnabledFor(mode)) {
                    Surface(
                        shape = fluentControlShape(defaultRadius = 6.dp, fluentRadius = 4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = "Fluent",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD90A120E),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Text(
                        text = mode.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SackUnitSubMenu(
    settings: AppSettings,
    onBack: () -> Unit,
    onSetUseSackUnit: (Boolean) -> Unit,
    onSetSackWeightKg: (Int) -> Unit,
) {
    val weightPresets = remember { listOf(5, 10, 20, 25, 40, 50) }
    val isCustomWeight = settings.sackWeightKg !in weightPresets
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Satuan Sak", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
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
                            .clickable { onSetUseSackUnit(!settings.useSackUnit) }
                            .padding(16.dp)
                            .testTag("toggle_sack_unit"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gunakan Satuan Sak",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Tampilkan stok dalam satuan sak dan hitung otomatis total berat (kg)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.useSackUnit,
                            onCheckedChange = onSetUseSackUnit,
                        )
                    }
                }
            }

            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Pilihan Berat Sak",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Pilih berat bersih per 1 sak untuk konversi berat total inventaris.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                            weightPresets.forEach { kg ->
                                FilterChip(
                                    selected = settings.sackWeightKg == kg,
                                    onClick = { onSetSackWeightKg(kg) },
                                    colors = chipColors,
                                    label = { Text("$kg kg") },
                                    modifier = Modifier.testTag("sack_weight_${kg}kg"),
                                )
                            }
                            FilterChip(
                                selected = isCustomWeight,
                                onClick = { showCustomDialog = true },
                                colors = chipColors,
                                label = {
                                    Text(
                                        if (isCustomWeight) {
                                            "Kustom (${settings.sackWeightKg} kg)"
                                        } else {
                                            "Kustom..."
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("sack_weight_custom"),
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (settings.useSackUnit) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        contentColor = if (settings.useSackUnit) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    ),
                    border = fluentCardBorder(selected = settings.useSackUnit),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (settings.useSackUnit) {
                                "Simulasi Konversi Aktif"
                            } else {
                                "Pratinjau Konversi Berat"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "1 sak = ${settings.sackWeightKg} kg",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "10 sak = ${formatTotalWeightKg(10L, settings.sackWeightKg)} • 100 sak = ${formatTotalWeightKg(100L, settings.sackWeightKg)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.useSackUnit) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var customWeightText by remember(settings.sackWeightKg) {
            mutableStateOf(settings.sackWeightKg.toString())
        }
        var customError by remember { mutableStateOf<String?>(null) }

        val dialogShape = fluentDialogShape()
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            shape = dialogShape,
            tonalElevation = fluentDialogElevation(),
            containerColor = fluentDialogContainerColor(),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fluentDialogBorderModifier(dialogShape),
            title = { Text("Berat Sak Kustom") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Masukkan berat bersih per 1 sak (1 – 500 kg).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = customWeightText,
                        onValueChange = { input ->
                            customWeightText = input.filter { it.isDigit() }
                            customError = null
                        },
                        label = { Text("Berat per sak (kg)") },
                        suffix = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_sack_weight_input"),
                    )
                    if (customError != null) {
                        Text(
                            text = customError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val kg = customWeightText.toIntOrNull()
                        if (kg == null || kg !in 1..500) {
                            customError = "Masukkan berat antara 1 hingga 500 kg."
                        } else {
                            onSetSackWeightKg(kg)
                            showCustomDialog = false
                        }
                    },
                    shape = fluentControlShape(defaultRadius = 20.dp, fluentRadius = 6.dp),
                    modifier = Modifier.testTag("confirm_custom_sack_weight"),
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InventoryPrefsSubMenu(
    settings: AppSettings,
    onBack: () -> Unit,
    onSetDefaultMinStock: (Long) -> Unit,
    onSetShowLowStockAlerts: (Boolean) -> Unit,
    onSetConfirmBeforeDelete: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Preferensi Inventaris", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Batas Minimum Stok Default",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Nilai awal batas stok minimum saat menambahkan barang baru.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                            listOf(1L, 3L, 5L, 10L, 20L, 50L).forEach { preset ->
                                FilterChip(
                                    selected = settings.defaultMinStock == preset,
                                    onClick = { onSetDefaultMinStock(preset) },
                                    colors = chipColors,
                                    label = { Text(preset.toString()) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetShowLowStockAlerts(!settings.showLowStockAlerts) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Peringatan Stok Menipis di Beranda",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Tampilkan daftar barang yang perlu segera di-restok di Beranda",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.showLowStockAlerts,
                                onCheckedChange = onSetShowLowStockAlerts,
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetConfirmBeforeDelete(!settings.confirmBeforeDelete) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Konfirmasi Sebelum Hapus",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Minta konfirmasi sebelum menghapus barang secara permanen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.confirmBeforeDelete,
                                onCheckedChange = onSetConfirmBeforeDelete,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataExportSubMenu(
    isLocalOfflineMode: Boolean,
    isMutating: Boolean,
    items: List<StockItem>,
    movements: List<StockMovement>,
    sales: List<SaleRecord>,
    expenses: List<ExpenseRecord>,
    settings: AppSettings,
    onBack: () -> Unit,
    onClearLocalOfflineData: () -> Unit,
    onImportStqBackup: (StqBackupPayload, Boolean, () -> Unit) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var showClearConfirm by remember { mutableStateOf(false) }
    var isExportingStq by remember { mutableStateOf(false) }
    var isReadingStq by remember { mutableStateOf(false) }
    var pendingImportFileName by remember { mutableStateOf<String?>(null) }
    var pendingImportPayload by remember { mutableStateOf<StqBackupPayload?>(null) }
    var replaceExistingOnImport by remember { mutableStateOf(false) }

    val hasAnyBackupData = items.isNotEmpty() ||
        movements.isNotEmpty() ||
        sales.isNotEmpty() ||
        expenses.isNotEmpty()

    val createStqLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isExportingStq = true
                val payload = withContext(Dispatchers.Default) {
                    StqBackupCodec.buildPayload(
                        items = items,
                        movements = movements,
                        sales = sales,
                        expenses = expenses,
                        settings = settings,
                    )
                }
                val result = withContext(Dispatchers.IO) {
                    StqBackupCodec.writeStqToUri(context, uri, payload)
                }
                isExportingStq = false
                result.onSuccess { (fileName, _) ->
                    onNotify("Cadangan \"$fileName\" berhasil disimpan ke perangkat.")
                }.onFailure { error ->
                    onNotify(error.localizedMessage ?: "Gagal menyimpan file cadangan .stq.")
                }
            }
        }
    }

    val openStqLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isReadingStq = true
                val result = withContext(Dispatchers.IO) {
                    StqBackupCodec.readStqFromUri(context, uri)
                }
                isReadingStq = false
                result.onSuccess { (fileName, payload) ->
                    pendingImportFileName = fileName
                    pendingImportPayload = payload
                    replaceExistingOnImport = !hasAnyBackupData
                }.onFailure { error ->
                    onNotify(error.localizedMessage ?: "Gagal membaca file cadangan .stq.")
                }
            }
        }
    }

    val summaryReport = remember(items, settings.useSackUnit, settings.sackWeightKg, settings.businessName) {
        val totalUnits = items.sumOf { it.quantity }
        val totalExtraKg = items.sumOf { it.extraKg }
        val storeHeader = settings.businessName.ifBlank { "StokKu" }
        buildString {
            appendLine("=== Laporan Stok Barang $storeHeader ===")
            appendLine("Total Jenis Barang: ${items.size}")
            if (settings.useSackUnit || totalExtraKg > 1e-6) {
                val qtyStr = formatStockDisplay(totalUnits, totalExtraKg, true)
                appendLine("Total Stok: $qtyStr (${formatTotalWeightKg(totalUnits, settings.sackWeightKg, totalExtraKg)})")
                appendLine("Standar Berat: ${settings.sackWeightKg} kg/sak")
            } else {
                appendLine("Total Unit: ${formatCompactNumber(totalUnits)}")
            }
            appendLine("Total Nilai Aset: ${formatRupiah(items.sumOf { it.totalValue })}")
            appendLine()
            items.forEachIndexed { idx, item ->
                val skuPart = if (item.sku.isNotBlank()) " [${item.sku}]" else ""
                val qtyLabel = when {
                    settings.useSackUnit -> "${formatStockDisplay(item.quantity, item.extraKg, true)} (${formatTotalWeightKg(item.quantity, settings.sackWeightKg, item.extraKg)})"
                    item.extraKg > 1e-6 -> "${item.quantity} + ${formatKgDecimal(item.extraKg)}"
                    else -> item.quantity.toString()
                }
                val minLabel = if (settings.useSackUnit) "${item.minStock} sak" else item.minStock.toString()
                appendLine(
                    "${idx + 1}. ${item.name}$skuPart — Stok: $qtyLabel (Min $minLabel) • ${formatRupiah(item.price)}"
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Data & Ekspor", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Ringkasan Data Saat Ini",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${items.size} barang • ${movements.size} mutasi • ${sales.size} penjualan • ${expenses.size} biaya",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Cadangan Perangkat (.stq)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Simpan seluruh stok barang, mutasi, penjualan, dan pengeluaran ke file .stq di perangkat, atau pulihkan kembali dari file .stq.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                if (!hasAnyBackupData) {
                                    onNotify("Belum ada data barang atau transaksi untuk diekspor.")
                                } else {
                                    try {
                                        createStqLauncher.launch(StqBackupCodec.suggestedStqFileName())
                                    } catch (_: ActivityNotFoundException) {
                                        onNotify("Pemilih file perangkat tidak tersedia.")
                                    }
                                }
                            },
                            enabled = !isExportingStq && !isReadingStq && !isMutating,
                            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("export_stq_button"),
                        ) {
                            if (isExportingStq) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (isExportingStq) "Menyiapkan File .stq..." else "Ekspor ke Perangkat (.stq)")
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    openStqLauncher.launch(arrayOf("*/*"))
                                } catch (_: ActivityNotFoundException) {
                                    onNotify("Pemilih file perangkat tidak tersedia.")
                                }
                            },
                            enabled = !isExportingStq && !isReadingStq && !isMutating,
                            shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("import_stq_button"),
                        ) {
                            if (isReadingStq) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (isReadingStq) "Membaca File .stq..." else "Impor dari Perangkat (.stq)")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Laporan Teks",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                Button(
                    onClick = {
                        if (items.isEmpty()) {
                            onNotify("Belum ada barang untuk dibagikan.")
                        } else {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Stok StokKu")
                                putExtra(Intent.EXTRA_TEXT, summaryReport)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan Stok"))
                        }
                    },
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bagikan Laporan Stok")
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        if (items.isEmpty()) {
                            onNotify("Belum ada barang untuk disalin.")
                        } else {
                            clipboard.setText(AnnotatedString(summaryReport))
                            onNotify("Laporan stok disalin ke papan klip.")
                        }
                    },
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Salin Ringkasan ke Clipboard")
                }
            }

            if (isLocalOfflineMode && hasAnyBackupData) {
                item {
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kosongkan Data Offline Lokal")
                    }
                }
            }
        }
    }

    val importPayload = pendingImportPayload
    if (importPayload != null) {
        val dialogShape = fluentDialogShape()
        val exportDateText = remember(importPayload.exportedAtMillis) {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
                .format(Date(importPayload.exportedAtMillis))
        }
        AlertDialog(
            onDismissRequest = {
                if (!isMutating) {
                    pendingImportPayload = null
                    pendingImportFileName = null
                }
            },
            shape = dialogShape,
            tonalElevation = fluentDialogElevation(),
            containerColor = fluentDialogContainerColor(),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fluentDialogBorderModifier(dialogShape),
            title = { Text("Impor Cadangan .stq") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = fluentCardShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = fluentCardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = pendingImportFileName ?: "cadangan.stq",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val storePart = importPayload.metadata.businessName
                                .takeIf { it.isNotBlank() }
                                ?.let { " • $it" }
                                .orEmpty()
                            Text(
                                text = "Dibuat $exportDateText$storePart",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${importPayload.items.size} barang • ${importPayload.movements.size} mutasi • ${importPayload.sales.size} penjualan • ${importPayload.expenses.size} biaya",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    Text(
                        text = "Pilih cara impor:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp))
                            .clickable(enabled = !isMutating) { replaceExistingOnImport = false }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("import_stq_merge_option"),
                    ) {
                        RadioButton(
                            selected = !replaceExistingOnImport,
                            onClick = { if (!isMutating) replaceExistingOnImport = false },
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Gabungkan dengan data saat ini",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Tambah data baru dan perbarui catatan yang sama",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp))
                            .clickable(enabled = !isMutating) { replaceExistingOnImport = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("import_stq_replace_option"),
                    ) {
                        RadioButton(
                            selected = replaceExistingOnImport,
                            onClick = { if (!isMutating) replaceExistingOnImport = true },
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Ganti seluruh data saat ini",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = "Hapus data lama lalu isi ulang dari file .stq",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportStqBackup(importPayload, replaceExistingOnImport) {
                            pendingImportPayload = null
                            pendingImportFileName = null
                        }
                    },
                    enabled = !isMutating,
                    shape = fluentControlShape(defaultRadius = 20.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_import_stq_button"),
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(if (isMutating) "Mengimpor..." else "Impor Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingImportPayload = null
                        pendingImportFileName = null
                    },
                    enabled = !isMutating,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Batal")
                }
            },
        )
    }

    if (showClearConfirm) {
        val dialogShape = fluentDialogShape()
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            shape = dialogShape,
            tonalElevation = fluentDialogElevation(),
            containerColor = fluentDialogContainerColor(),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fluentDialogBorderModifier(dialogShape),
            title = { Text("Kosongkan Data Lokal?") },
            text = {
                Text("Semua barang, mutasi, penjualan, dan biaya yang tersimpan di mode offline lokal akan dihapus permanen.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearLocalOfflineData()
                    },
                    shape = fluentControlShape(defaultRadius = 20.dp, fluentRadius = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun AboutSubMenu(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubMenuHeader(title = "Tentang StokKu", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = fluentCardShape(defaultRadius = 22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_flat_brand_box),
                                contentDescription = null,
                                modifier = Modifier.size(46.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Versi 1.0",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Text(
                            text = "Aplikasi manajemen stok barang untuk memantau jumlah persediaan, mencatat mutasi masuk/keluar/opname, bekerja offline di perangkat, dan menyinkronkan data aman ke cloud.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        AboutCheckItem("Pencatatan stok & SKU real-time")
                        AboutCheckItem("Riwayat mutasi masuk, keluar & opname")
                        AboutCheckItem("Mode offline lokal & sinkronisasi otomatis")
                    }
                }
            }

            item {
                PoweredByCard()
            }
        }
    }
}

@Composable
private fun PoweredByCard() {
    Card(
        shape = fluentCardShape(defaultRadius = 22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("about_powered_by_section"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    text = "Powered by",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PoweredByLogoTile(
                        logoRes = R.drawable.img_logo_aistudio,
                        name = "Google AI Studio",
                        modifier = Modifier.weight(1f),
                    )
                    PoweredByLogoTile(
                        logoRes = R.drawable.img_logo_android_studio,
                        name = "Android Studio",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PoweredByLogoTile(
                        logoRes = R.drawable.img_logo_github,
                        name = "GitHub",
                        modifier = Modifier.weight(1f),
                    )
                    PoweredByLogoTile(
                        logoRes = R.drawable.img_logo_ai,
                        name = "AI",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PoweredByLogoTile(
    logoRes: Int,
    name: String,
    modifier: Modifier = Modifier,
) {
    val isInspection = LocalInspectionMode.current
    val previewPainter = if (isInspection) painterResource(id = logoRes) else null

    Column(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AsyncImage(
            model = logoRes,
            contentDescription = "Logo $name",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(72.dp),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AboutCheckItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun UserAvatarBadge(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    sizeDp: Int,
    customProfileImagePath: String = "",
    customProfileImageVersion: Long = 0L,
) {
    val context = LocalContext.current
    val customFile = remember(customProfileImagePath, customProfileImageVersion) {
        customProfileImagePath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
    }
    val avatarModel: Any? = remember(
        customFile,
        customProfileImageVersion,
        isLocalOfflineMode,
        user?.photoUrl,
    ) {
        if (customFile != null) {
            ImageRequest.Builder(context)
                .data(customFile)
                .setParameter("v", customProfileImageVersion)
                .build()
        } else if (!isLocalOfflineMode) {
            user?.photoUrl?.toString()
        } else {
            null
        }
    }
    if (avatarModel != null) {
        AsyncImage(
            model = avatarModel,
            contentDescription = "Foto profil pengguna",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape),
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(sizeDp.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isLocalOfflineMode) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_flat_cloud_off),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size((sizeDp / 2 + 4).dp),
                    )
                } else {
                    val initial = (user?.displayName ?: user?.email ?: "U")
                        .trim()
                        .take(1)
                        .uppercase()
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

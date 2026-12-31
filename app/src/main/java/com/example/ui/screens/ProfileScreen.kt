package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppSettings
import com.example.data.SaleRecord
import com.example.data.UiState
import com.example.ui.InventorySummary
import com.example.ui.components.formatCompactNumber
import com.example.ui.components.formatTotalWeightKg
import com.example.ui.theme.LocalInsideOverlayWindow
import com.example.ui.theme.clearOnPress
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentSheetBorderModifier
import com.example.ui.theme.fluentSheetContainerColor
import com.example.ui.theme.fluentSheetShape
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.glassBlur
import com.example.ui.theme.glassTextFieldColors
import com.example.ui.theme.isDarkAppTheme
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ProfileScreen(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    pendingWritesCount: Int,
    localPendingSyncCount: Int,
    isSyncingLocal: Boolean,
    settings: AppSettings,
    summary: InventorySummary,
    salesState: UiState<List<SaleRecord>>,
    onBack: () -> Unit,
    onUpdateProfile: (
        ownerName: String,
        businessName: String,
        businessRole: String,
        phoneNumber: String,
        businessAddress: String,
    ) -> Unit,
    onSaveCustomProfileImage: suspend (Uri) -> Boolean = { false },
    onClearCustomProfileImage: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSwitchToCloudSignIn: () -> Unit,
    onSyncLocalToCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    var showEditSheet by rememberSaveable { mutableStateOf(false) }
    var isSavingAvatar by remember { mutableStateOf(false) }

    val pickProfilePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isSavingAvatar = true
                val saved = onSaveCustomProfileImage(uri)
                isSavingAvatar = false
                if (saved) {
                    onNotify("Foto profil berhasil diperbarui.")
                } else {
                    onNotify("Gagal memuat foto profil dari perangkat.")
                }
            }
        }
    }

    fun launchPhotoPicker() {
        try {
            pickProfilePhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            onNotify("Pemilih foto perangkat tidak tersedia.")
        }
    }

    val displayOwnerName = settings.ownerName.ifBlank {
        if (isLocalOfflineMode) "Pemilik Toko" else (user?.displayName?.takeIf { it.isNotBlank() } ?: "Pemilik Toko")
    }
    val displayBusinessName = settings.businessName.ifBlank { "Usaha StokKu" }
    val displayRole = settings.businessRole.ifBlank { "Pemilik Usaha" }
    val todayKey = rememberCurrentDayKey()
    val todaySales = remember(salesState, todayKey) {
        filterSalesForDay((salesState as? UiState.Success)?.data.orEmpty(), todayKey)
    }
    val salesCount = todaySales.size

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("profile_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.nav_profile),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ProfileHeroCard(
                    user = user,
                    isLocalOfflineMode = isLocalOfflineMode,
                    customProfileImagePath = settings.customProfileImagePath,
                    customProfileImageVersion = settings.customProfileImageVersion,
                    isSavingAvatar = isSavingAvatar,
                    displayOwnerName = displayOwnerName,
                    displayBusinessName = displayBusinessName,
                    displayRole = displayRole,
                    onPickPhotoClick = ::launchPhotoPicker,
                    onEditClick = { showEditSheet = true },
                )
            }

            item {
                ProfileActivitySummaryCard(
                    totalProducts = summary.totalProducts,
                    totalWeightText = formatTotalWeightKg(
                        quantity = summary.totalUnits,
                        sackWeightKg = settings.sackWeightKg,
                        extraKg = summary.totalExtraKg,
                    ),
                    salesCount = salesCount,
                )
            }

            item {
                Text(
                    text = "Informasi Usaha & Kontak",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                val detailsCardShape = fluentCardShape(defaultRadius = 22.dp, fluentRadius = 8.dp)
                Card(
                    shape = detailsCardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBlur(shape = detailsCardShape),
                ) {
                    Column {
                        ProfileDetailRow(
                            iconRes = R.drawable.ic_flat_account,
                            label = "Nama Pemilik",
                            value = displayOwnerName,
                            isPlaceholder = false,
                            onClick = { showEditSheet = true },
                        )
                        ProfileDivider()
                        ProfileDetailRow(
                            iconRes = R.drawable.ic_flat_store,
                            label = "Nama Toko / Usaha",
                            value = settings.businessName.ifBlank { "Ketuk untuk mengisi nama usaha" },
                            isPlaceholder = settings.businessName.isBlank(),
                            onClick = { showEditSheet = true },
                        )
                        ProfileDivider()
                        ProfileDetailRow(
                            iconRes = R.drawable.ic_flat_badge,
                            label = "Peran / Jabatan",
                            value = displayRole,
                            isPlaceholder = false,
                            onClick = { showEditSheet = true },
                        )
                        ProfileDivider()
                        ProfileDetailRow(
                            iconRes = R.drawable.ic_flat_phone,
                            label = "No. Telepon / WhatsApp",
                            value = settings.phoneNumber.ifBlank { "Belum diisi" },
                            isPlaceholder = settings.phoneNumber.isBlank(),
                            onClick = { showEditSheet = true },
                        )
                        ProfileDivider()
                        ProfileDetailRow(
                            iconRes = R.drawable.ic_flat_location,
                            label = "Alamat Usaha",
                            value = settings.businessAddress.ifBlank { "Belum diisi" },
                            isPlaceholder = settings.businessAddress.isBlank(),
                            onClick = { showEditSheet = true },
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Akun & Sinkronisasi",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                val accountCardShape = fluentCardShape(defaultRadius = 22.dp, fluentRadius = 8.dp)
                Card(
                    shape = accountCardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = fluentCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBlur(shape = accountCardShape),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
                                color = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.56f),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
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
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isLocalOfflineMode) {
                                        "Penyimpanan Lokal (Offline)"
                                    } else {
                                        user?.email ?: "Akun Cloud Google"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when {
                                        isLocalOfflineMode -> "Data tersimpan langsung di perangkat ini"
                                        !isOnline -> "Koneksi terputus • $pendingWritesCount perubahan tertunda"
                                        pendingWritesCount > 0 -> "Menyinkronkan $pendingWritesCount perubahan ke cloud..."
                                        else -> "Tersinkron otomatis dengan cloud Google"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!isLocalOfflineMode && user?.email != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_flat_email),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Terhubung sebagai ${user.email}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (isLocalOfflineMode) {
                            Button(
                                onClick = onSwitchToCloudSignIn,
                                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_switch_cloud_button"),
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Masuk dengan Google (Sinkron Cloud)")
                            }
                        } else {
                            if (localPendingSyncCount > 0) {
                                Button(
                                    onClick = onSyncLocalToCloud,
                                    enabled = isOnline && !isSyncingLocal,
                                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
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

                            OutlinedButton(
                                onClick = onRequestSignOut,
                                shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_sign_out_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.sign_out))
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("profile_open_settings_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_settings),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Pengaturan Aplikasi & Satuan Sak",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileSheet(
            user = user,
            isLocalOfflineMode = isLocalOfflineMode,
            customProfileImagePath = settings.customProfileImagePath,
            customProfileImageVersion = settings.customProfileImageVersion,
            isSavingAvatar = isSavingAvatar,
            initialOwnerName = settings.ownerName.ifBlank { user?.displayName.orEmpty() },
            initialBusinessName = settings.businessName,
            initialBusinessRole = settings.businessRole,
            initialPhoneNumber = settings.phoneNumber,
            initialBusinessAddress = settings.businessAddress,
            onPickPhotoClick = ::launchPhotoPicker,
            onClearPhotoClick = {
                onClearCustomProfileImage()
                onNotify("Foto profil perangkat dihapus.")
            },
            onDismiss = { showEditSheet = false },
            onSave = { ownerName, businessName, businessRole, phoneNumber, businessAddress ->
                onUpdateProfile(ownerName, businessName, businessRole, phoneNumber, businessAddress)
                showEditSheet = false
                onNotify("Profil berhasil diperbarui.")
            },
        )
    }
}

@Composable
private fun resolveProfileAvatarModel(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    customProfileImagePath: String,
    customProfileImageVersion: Long,
): Any? {
    val context = LocalContext.current
    val customFile = remember(customProfileImagePath, customProfileImageVersion) {
        customProfileImagePath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
    }
    return remember(customFile, customProfileImageVersion, isLocalOfflineMode, user?.photoUrl) {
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
}

@Composable
private fun ProfileHeroCard(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    customProfileImagePath: String,
    customProfileImageVersion: Long,
    isSavingAvatar: Boolean,
    displayOwnerName: String,
    displayBusinessName: String,
    displayRole: String,
    onPickPhotoClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val avatarModel = resolveProfileAvatarModel(
        user = user,
        isLocalOfflineMode = isLocalOfflineMode,
        customProfileImagePath = customProfileImagePath,
        customProfileImageVersion = customProfileImageVersion,
    )
    val initials = displayOwnerName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "SK" }

    val isDark = isDarkAppTheme()
    val heroShape = fluentCardShape(defaultRadius = 24.dp, fluentRadius = 10.dp)
    val heroBgModifier = if (isDark) {
        Modifier.background(
            color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
            shape = heroShape,
        )
    } else {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    fluentGlassAlpha(MaterialTheme.colorScheme.primaryContainer, 0.72f),
                    fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.62f),
                )
            ),
            shape = heroShape,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = heroShape)
            .then(heroBgModifier)
            .border(border = fluentCardBorder(), shape = heroShape)
            .padding(20.dp)
            .testTag("profile_hero_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isSavingAvatar, onClick = onPickPhotoClick)
                        .testTag("profile_avatar_picker"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarModel != null) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = "Foto profil, ketuk untuk ganti",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }

                    if (isSavingAvatar) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Ganti foto profil",
                                tint = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = displayOwnerName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = displayBusinessName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = fluentControlShape(defaultRadius = 8.dp, fluentRadius = 4.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = displayRole,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onPickPhotoClick,
                    enabled = !isSavingAvatar,
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("change_profile_photo_button"),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ganti Foto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onEditClick,
                    shape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_profile_button"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Profil", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ProfileActivitySummaryCard(
    totalProducts: Int,
    totalWeightText: String,
    salesCount: Int,
) {
    val summaryShape = fluentCardShape(defaultRadius = 18.dp, fluentRadius = 8.dp)
    Surface(
        shape = summaryShape,
        color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = fluentCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .glassBlur(shape = summaryShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileStatColumn(
                label = "Jenis Barang",
                value = formatCompactNumber(totalProducts.toLong()),
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(30.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            ProfileStatColumn(
                label = "Total Bahan",
                value = totalWeightText,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(30.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            ProfileStatColumn(
                label = "Penjualan",
                value = "$salesCount trx",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProfileStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileDetailRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    isPlaceholder: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = fluentControlShape(defaultRadius = 12.dp, fluentRadius = 6.dp),
            color = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainerHigh, 0.56f),
            modifier = Modifier.size(38.dp),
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
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.Medium,
                color = if (isPlaceholder) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileSheet(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    customProfileImagePath: String,
    customProfileImageVersion: Long,
    isSavingAvatar: Boolean,
    initialOwnerName: String,
    initialBusinessName: String,
    initialBusinessRole: String,
    initialPhoneNumber: String,
    initialBusinessAddress: String,
    onPickPhotoClick: () -> Unit,
    onClearPhotoClick: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        ownerName: String,
        businessName: String,
        businessRole: String,
        phoneNumber: String,
        businessAddress: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ownerName by rememberSaveable { mutableStateOf(initialOwnerName) }
    var businessName by rememberSaveable { mutableStateOf(initialBusinessName) }
    var businessRole by rememberSaveable { mutableStateOf(initialBusinessRole.ifBlank { "Pemilik Usaha" }) }
    var phoneNumber by rememberSaveable { mutableStateOf(initialPhoneNumber) }
    var businessAddress by rememberSaveable { mutableStateOf(initialBusinessAddress) }

    val avatarModel = resolveProfileAvatarModel(
        user = user,
        isLocalOfflineMode = isLocalOfflineMode,
        customProfileImagePath = customProfileImagePath,
        customProfileImageVersion = customProfileImageVersion,
    )
    val hasCustomPhoto = customProfileImagePath.isNotBlank() && File(customProfileImagePath).exists()
    val previewInitials = ownerName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "SK" }

    val rolePresets = remember {
        listOf("Pemilik Usaha", "Admin Gudang", "Kepala Produksi", "Kasir")
    }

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
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Edit Profil Usaha",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            Surface(
                shape = fluentCardShape(defaultRadius = 16.dp, fluentRadius = 8.dp),
                color = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
                border = fluentCardBorder(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (avatarModel != null) {
                        AsyncImage(
                            model = avatarModel,
                            contentDescription = "Pratinjau foto profil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = previewInitials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Foto Profil",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = onPickPhotoClick,
                                enabled = !isSavingAvatar,
                                shape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 6.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("edit_profile_pick_photo_button"),
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (hasCustomPhoto) "Ganti Foto" else "Pilih dari Perangkat")
                            }
                            if (hasCustomPhoto) {
                                IconButton(
                                    onClick = onClearPhotoClick,
                                    enabled = !isSavingAvatar,
                                    modifier = Modifier.testTag("edit_profile_clear_photo_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Hapus foto profil",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val fieldShape = fluentControlShape(defaultRadius = 14.dp, fluentRadius = 6.dp)
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Nama Pemilik / Pengguna") },
                placeholder = { Text("Contoh: Budi Santoso") },
                singleLine = true,
                shape = fieldShape,
                colors = glassTextFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearOnPress(
                        value = ownerName,
                        onClear = { ownerName = "" },
                    )
                    .testTag("profile_owner_name_input"),
            )

            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it },
                label = { Text("Nama Toko / Usaha") },
                placeholder = { Text("Contoh: Sumber Pangan Jaya") },
                singleLine = true,
                shape = fieldShape,
                colors = glassTextFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearOnPress(
                        value = businessName,
                        onClear = { businessName = "" },
                    )
                    .testTag("profile_business_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Peran / Jabatan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    rolePresets.forEach { preset ->
                        FilterChip(
                            selected = businessRole == preset,
                            onClick = { businessRole = preset },
                            label = { Text(preset) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("No. Telepon / WhatsApp") },
                placeholder = { Text("Contoh: 08123456789") },
                singleLine = true,
                shape = fieldShape,
                colors = glassTextFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearOnPress(
                        value = phoneNumber,
                        onClear = { phoneNumber = "" },
                    )
                    .testTag("profile_phone_input"),
            )

            OutlinedTextField(
                value = businessAddress,
                onValueChange = { businessAddress = it },
                label = { Text("Alamat Usaha") },
                placeholder = { Text("Contoh: Jl. Pasar Baru No. 12") },
                minLines = 2,
                maxLines = 3,
                shape = fieldShape,
                colors = glassTextFieldColors(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearOnPress(
                        value = businessAddress,
                        onClear = { businessAddress = "" },
                    )
                    .testTag("profile_address_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        onSave(
                            ownerName,
                            businessName,
                            businessRole,
                            phoneNumber,
                            businessAddress,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_profile_button"),
                ) {
                    Text("Simpan Profil")
                }
            }
        }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import java.io.File
import com.example.auth.signOutUser
import com.example.data.AppSettings
import com.example.data.GradientPreset
import com.example.data.ImageBackgroundPreset
import com.example.data.MovementType
import com.example.data.StockItem
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.calculateRawTotalKg
import com.example.ui.CatalogFilter
import com.example.ui.InventoryViewModel
import com.example.ui.components.ItemDetailSheet
import com.example.ui.components.ItemFormSheet
import com.example.ui.components.NotchedBottomNavBar
import com.example.ui.components.StockAdjustDialog
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.LocalInsideOverlayWindow
import com.example.ui.theme.ThemeBackdropBox
import com.example.ui.theme.fluentCardShape
import com.example.ui.theme.fluentControlShape
import com.example.ui.theme.fluentDialogBorderModifier
import com.example.ui.theme.fluentDialogContainerColor
import com.example.ui.theme.fluentDialogElevation
import com.example.ui.theme.fluentDialogShape
import com.example.ui.theme.fluentHairlineDividerColor
import com.example.ui.theme.fluentSurfaceBorder
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.glassBlur
import com.example.ui.theme.isDarkAppTheme
import androidx.compose.material3.VerticalDivider
import com.google.firebase.auth.FirebaseUser

enum class AppTab(
    val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val testTag: String,
) {
    DASHBOARD(R.string.nav_dashboard, R.drawable.ic_flat_dashboard, "tab_dashboard"),
    CATALOG(R.string.nav_catalog, R.drawable.ic_flat_catalog, "tab_catalog"),
    PRODUCTION(R.string.nav_production, R.drawable.ic_flat_production, "tab_production"),
    SALES(R.string.nav_sales, R.drawable.ic_flat_sales, "tab_sales"),
    HISTORY(R.string.nav_history, R.drawable.ic_flat_history, "tab_history"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StokKuApp(
    user: FirebaseUser?,
    isLocalOfflineMode: Boolean,
    viewModel: InventoryViewModel,
    settings: AppSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit = {},
    onSetImagePreset: (ImageBackgroundPreset) -> Unit = {},
    onSaveCustomBackgroundImage: suspend (Uri) -> Boolean = { false },
    onClearCustomBackgroundImage: () -> Unit = {},
    onSetManualPrimaryColor: (Int?) -> Unit = {},
    onSetDynamicColor: (Boolean) -> Unit,
    onSetDefaultMinStock: (Long) -> Unit,
    onSetShowLowStockAlerts: (Boolean) -> Unit,
    onSetConfirmBeforeDelete: (Boolean) -> Unit,
    onSetUseSackUnit: (Boolean) -> Unit,
    onSetSackWeightKg: (Int) -> Unit,
    onUpdateProfile: (
        ownerName: String,
        businessName: String,
        businessRole: String,
        phoneNumber: String,
        businessAddress: String,
    ) -> Unit,
    onSaveCustomProfileImage: suspend (Uri) -> Boolean = { false },
    onClearCustomProfileImage: () -> Unit = {},
    onSwitchToCloudSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val itemsState by viewModel.itemsState.collectAsStateWithLifecycle()
    val movementsState by viewModel.movementsState.collectAsStateWithLifecycle()
    val salesState by viewModel.salesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val filteredItems by viewModel.filteredItems.collectAsStateWithLifecycle()
    val filteredMovements by viewModel.filteredMovements.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val catalogFilter by viewModel.catalogFilter.collectAsStateWithLifecycle()
    val movementFilter by viewModel.movementFilter.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingWritesCount by viewModel.pendingWritesCount.collectAsStateWithLifecycle()
    val localPendingSyncCount by viewModel.localPendingSyncCount.collectAsStateWithLifecycle()
    val isSyncingLocal by viewModel.isSyncingLocal.collectAsStateWithLifecycle()
    val selectedDayKey by viewModel.selectedDayKey.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    var settingsSubMenu by rememberSaveable { mutableStateOf(SettingsSubMenu.MAIN) }
    var showCreateForm by rememberSaveable { mutableStateOf(false) }
    var editingItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var adjustTargetItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var adjustTargetTypeName by rememberSaveable { mutableStateOf<String?>(null) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    val tabs = AppTab.entries
    val initialInfinitePage = remember {
        val mid = Int.MAX_VALUE / 2
        mid - (mid % tabs.size)
    }
    val pagerState = rememberPagerState(initialPage = initialInfinitePage) { Int.MAX_VALUE }
    var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

    fun pageToTab(page: Int): AppTab = tabs[Math.floorMod(page, tabs.size)]

    fun nearestVirtualPage(fromPage: Int, targetTab: AppTab): Int {
        val count = tabs.size
        val currentIdx = Math.floorMod(fromPage, count)
        var delta = targetTab.ordinal - currentIdx
        if (delta > count / 2) delta -= count
        if (delta < -count / 2) delta += count
        return fromPage + delta
    }

    fun navigateToTab(targetTab: AppTab) {
        val wasOverlayOpen = showProfile || showSettings || showCalendar
        showProfile = false
        showSettings = false
        showCalendar = false
        currentTab = targetTab
        if (wasOverlayOpen) {
            programmaticTargetPage = null
        } else {
            val targetPage = nearestVirtualPage(pagerState.currentPage, targetTab)
            if (targetPage != pagerState.currentPage) {
                programmaticTargetPage = targetPage
            }
        }
    }

    val isMainPagerVisible = !showProfile && !showSettings && !showCalendar

    LaunchedEffect(isMainPagerVisible) {
        if (isMainPagerVisible && pageToTab(pagerState.currentPage) != currentTab) {
            pagerState.scrollToPage(nearestVirtualPage(pagerState.currentPage, currentTab))
        }
    }

    LaunchedEffect(programmaticTargetPage) {
        val target = programmaticTargetPage ?: return@LaunchedEffect
        try {
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        } finally {
            if (programmaticTargetPage == target) {
                programmaticTargetPage = null
            }
        }
    }

    LaunchedEffect(pagerState, isMainPagerVisible) {
        if (!isMainPagerVisible) return@LaunchedEffect
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                if (programmaticTargetPage == null) {
                    val tab = pageToTab(page)
                    if (currentTab != tab) {
                        currentTab = tab
                    }
                }
            }
    }

    LaunchedEffect(pagerState, isMainPagerVisible) {
        if (!isMainPagerVisible) return@LaunchedEffect
        snapshotFlow { pagerState.isScrollInProgress to pagerState.settledPage }
            .distinctUntilChanged()
            .collect { (scrolling, settled) ->
                if (!scrolling && programmaticTargetPage == null) {
                    val settledTab = pageToTab(settled)
                    if (currentTab != settledTab) {
                        currentTab = settledTab
                    }
                }
            }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val currentDayKey = rememberCurrentDayKey()

    LaunchedEffect(currentDayKey) {
        viewModel.onActiveDayChanged(currentDayKey)
    }

    LaunchedEffect(settings.sackWeightKg) {
        viewModel.updateSackWeightKg(settings.sackWeightKg)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = showProfile) {
        showProfile = false
    }

    BackHandler(enabled = !showProfile && !showSettings && showCalendar) {
        showCalendar = false
    }

    BackHandler(enabled = !showProfile && !showCalendar && showSettings && settingsSubMenu == SettingsSubMenu.MAIN) {
        showSettings = false
    }

    BackHandler(enabled = !showProfile && !showSettings && !showCalendar && currentTab != AppTab.DASHBOARD) {
        navigateToTab(AppTab.DASHBOARD)
    }

    val allItems = (itemsState as? UiState.Success)?.data.orEmpty()
    val editingItem = editingItemId?.let { id -> allItems.firstOrNull { it.id == id } }
    val selectedItem = selectedItemId?.let { id -> allItems.firstOrNull { it.id == id } }
    val adjustTarget = adjustTargetItemId?.let { id ->
        val item = allItems.firstOrNull { it.id == id }
        val type = adjustTargetTypeName?.let { name -> runCatching { MovementType.valueOf(name) }.getOrNull() }
        if (item != null && type != null) item to type else null
    }
    val isFullCalendarOpen = !showProfile && !showSettings && showCalendar

    ThemeBackdropBox(settings = settings, modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isFullCalendarOpen) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                                actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            modifier = Modifier.glassBlur(
                                shape = RoundedCornerShape(0.dp),
                                blurRadius = 26.dp,
                                tintColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(
                                    alpha = 0.36f
                                ),
                            ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_flat_brand_box),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                ConnectionPill(
                                    isLocalOfflineMode = isLocalOfflineMode,
                                    isOnline = isOnline,
                                    pendingWrites = pendingWritesCount,
                                )
                            }
                        },
                        actions = {
                            if (isLocalOfflineMode) {
                                TextButton(
                                    onClick = onSwitchToCloudSignIn,
                                    modifier = Modifier.testTag("switch_to_cloud_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cloud")
                                }
                            }

                            val customAvatarFile = remember(
                                settings.customProfileImagePath,
                                settings.customProfileImageVersion,
                            ) {
                                settings.customProfileImagePath
                                    .takeIf { it.isNotBlank() }
                                    ?.let(::File)
                                    ?.takeIf { it.exists() }
                            }
                            val avatarModel: Any? = remember(
                                customAvatarFile,
                                settings.customProfileImageVersion,
                                isLocalOfflineMode,
                                user?.photoUrl,
                            ) {
                                if (customAvatarFile != null) {
                                    ImageRequest.Builder(context)
                                        .data(customAvatarFile)
                                        .setParameter("v", settings.customProfileImageVersion)
                                        .build()
                                } else if (!isLocalOfflineMode) {
                                    user?.photoUrl?.toString()
                                } else {
                                    null
                                }
                            }
                            val effectiveName = settings.ownerName.ifBlank {
                                user?.displayName ?: user?.email.orEmpty()
                            }
                            val initials = effectiveName
                                .trim()
                                .take(1)
                                .uppercase()

                            val profileBadgeSize by animateDpAsState(
                                targetValue = if (showProfile) 36.dp else 30.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "profileNavSize",
                            )
                            val settingsIconSize by animateDpAsState(
                                targetValue = if (showSettings) 28.dp else 22.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "settingsNavSize",
                            )
                            val settingsIconAlpha by animateFloatAsState(
                                targetValue = if (showSettings) 1f else 0.72f,
                                label = "settingsNavAlpha",
                            )

                            IconButton(
                                onClick = {
                                    showSettings = false
                                    showCalendar = false
                                    showProfile = !showProfile
                                },
                                modifier = Modifier.testTag("tab_profile"),
                            ) {
                            if (avatarModel != null) {
                                Surface(
                                    shape = CircleShape,
                                    border = if (showProfile) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .size(profileBadgeSize)
                                        .testTag("tab_profile_icon"),
                                ) {
                                    AsyncImage(
                                        model = avatarModel,
                                        contentDescription = stringResource(R.string.nav_profile),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                    )
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (showProfile) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier
                                        .size(profileBadgeSize)
                                        .testTag("tab_profile_icon"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (initials.isNotEmpty()) {
                                            Text(
                                                text = initials,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (showProfile) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = stringResource(R.string.nav_profile),
                                                tint = if (showProfile) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                modifier = Modifier.size(if (showProfile) 20.dp else 17.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                showProfile = false
                                showCalendar = false
                                if (showSettings) {
                                    showSettings = false
                                    settingsSubMenu = SettingsSubMenu.MAIN
                                } else {
                                    settingsSubMenu = SettingsSubMenu.MAIN
                                    showSettings = true
                                }
                            },
                            modifier = Modifier.testTag("tab_settings"),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_flat_settings),
                                contentDescription = stringResource(R.string.nav_settings),
                                tint = Color.Unspecified,
                                modifier = Modifier
                                    .size(settingsIconSize)
                                    .alpha(settingsIconAlpha)
                                    .testTag("tab_settings_icon"),
                            )
                        }
                    },
                    )
                    }
                },
            bottomBar = {
                if (!useRail && !isFullCalendarOpen) {
                    val activeBottomTab = if (!showProfile && !showSettings && !showCalendar) {
                        currentTab
                    } else {
                        null
                    }
                    NotchedBottomNavBar(
                        tabs = tabs,
                        selectedTab = activeBottomTab,
                        onSelectTab = ::navigateToTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !isFullCalendarOpen) {
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxHeight()
                            .glassBlur(
                                shape = RoundedCornerShape(0.dp),
                                blurRadius = 28.dp,
                                tintColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(
                                    alpha = 0.38f
                                ),
                            ),
                    ) {
                        val isDarkRail = isDarkAppTheme()
                        val navRailColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = if (isDarkRail) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = if (isDarkRail) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(0.15f))
                        AppTab.entries.forEach { tab ->
                            val selected = !showProfile && !showSettings && !showCalendar && currentTab == tab
                            val railIconSize by animateDpAsState(
                                targetValue = if (selected) 30.dp else 20.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "navRailIconSize_${tab.name}",
                            )
                            val railIconAlpha by animateFloatAsState(
                                targetValue = if (selected) 1f else 0.65f,
                                label = "navRailIconAlpha_${tab.name}",
                            )
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navigateToTab(tab)
                                },
                                colors = navRailColors,
                                icon = {
                                    Icon(
                                        painter = painterResource(id = tab.iconRes),
                                        contentDescription = stringResource(tab.labelRes),
                                        tint = Color.Unspecified,
                                        modifier = Modifier
                                            .size(railIconSize)
                                            .alpha(railIconAlpha)
                                            .testTag("${tab.testTag}_icon"),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize(),
                    ) {
                        OfflineAndSyncBanner(
                            isLocalOfflineMode = isLocalOfflineMode,
                            isOnline = isOnline,
                            pendingWritesCount = pendingWritesCount,
                            localPendingSyncCount = localPendingSyncCount,
                            isSyncingLocal = isSyncingLocal,
                            onSyncLocalNow = viewModel::syncLocalOfflineToCloud,
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            if (showProfile) {
                                ProfileScreen(
                                    user = user,
                                    isLocalOfflineMode = isLocalOfflineMode,
                                    isOnline = isOnline,
                                    pendingWritesCount = pendingWritesCount,
                                    localPendingSyncCount = localPendingSyncCount,
                                    isSyncingLocal = isSyncingLocal,
                                    settings = settings,
                                    summary = summary,
                                    salesState = salesState,
                                    onBack = { showProfile = false },
                                    onUpdateProfile = onUpdateProfile,
                                    onSaveCustomProfileImage = onSaveCustomProfileImage,
                                    onClearCustomProfileImage = onClearCustomProfileImage,
                                    onOpenSettings = {
                                        showProfile = false
                                        settingsSubMenu = SettingsSubMenu.MAIN
                                        showSettings = true
                                    },
                                    onSwitchToCloudSignIn = onSwitchToCloudSignIn,
                                    onSyncLocalToCloud = viewModel::syncLocalOfflineToCloud,
                                    onRequestSignOut = { showSignOutDialog = true },
                                    onNotify = viewModel::showMessage,
                                )
                            } else if (showSettings) {
                                SettingsScreen(
                                    activeSubMenu = settingsSubMenu,
                                    onNavigateSubMenu = { settingsSubMenu = it },
                                    user = user,
                                    isLocalOfflineMode = isLocalOfflineMode,
                                    isOnline = isOnline,
                                    pendingWritesCount = pendingWritesCount,
                                    localPendingSyncCount = localPendingSyncCount,
                                    isSyncingLocal = isSyncingLocal,
                                    isMutating = isMutating,
                                    items = allItems,
                                    movements = (movementsState as? UiState.Success)?.data.orEmpty(),
                                    sales = (salesState as? UiState.Success)?.data.orEmpty(),
                                    expenses = (expensesState as? UiState.Success)?.data.orEmpty(),
                                    settings = settings,
                                    onSetThemeMode = onSetThemeMode,
                                    onSetGradientPreset = onSetGradientPreset,
                                    onSetImagePreset = onSetImagePreset,
                                    onSaveCustomBackgroundImage = onSaveCustomBackgroundImage,
                                    onClearCustomBackgroundImage = onClearCustomBackgroundImage,
                                    onSetManualPrimaryColor = onSetManualPrimaryColor,
                                    onSetDynamicColor = onSetDynamicColor,
                                    onSetDefaultMinStock = onSetDefaultMinStock,
                                    onSetShowLowStockAlerts = onSetShowLowStockAlerts,
                                    onSetConfirmBeforeDelete = onSetConfirmBeforeDelete,
                                    onSetUseSackUnit = onSetUseSackUnit,
                                    onSetSackWeightKg = onSetSackWeightKg,
                                    onOpenProfile = {
                                        showSettings = false
                                        showProfile = true
                                    },
                                    onSwitchToCloud = onSwitchToCloudSignIn,
                                    onSyncLocalToCloud = viewModel::syncLocalOfflineToCloud,
                                    onRequestSignOut = { showSignOutDialog = true },
                                    onClearLocalOfflineData = viewModel::clearLocalOfflineData,
                                    onImportStqBackup = viewModel::importStqBackup,
                                    onNotify = viewModel::showMessage,
                                )
                            } else if (showCalendar) {
                                CalendarScreen(
                                    movements = (movementsState as? UiState.Success)?.data.orEmpty(),
                                    sales = (salesState as? UiState.Success)?.data.orEmpty(),
                                    expenses = (expensesState as? UiState.Success)?.data.orEmpty(),
                                    useSackUnit = settings.useSackUnit,
                                    onBack = { showCalendar = false },
                                    items = allItems,
                                    sackWeightKg = settings.sackWeightKg,
                                    isSaving = isMutating,
                                    onUpdateSale = { oldSale, newQtyKg, newUnitPrice, newTotalPrice, newManualNote, newCreatedAt, onComplete ->
                                        viewModel.updateSale(
                                            oldSale = oldSale,
                                            newQuantityKg = newQtyKg,
                                            newUnitPrice = newUnitPrice,
                                            newTotalPrice = newTotalPrice,
                                            newManualNote = newManualNote,
                                            newCreatedAt = newCreatedAt,
                                            onComplete = onComplete,
                                        )
                                    },
                                    onDeleteSale = viewModel::deleteSale,
                                    onAddExpense = { title, amount, note, txDate, onComplete ->
                                        viewModel.recordExpense(
                                            title = title,
                                            amount = amount,
                                            note = note,
                                            transactionDate = txDate,
                                            onComplete = onComplete,
                                        )
                                    },
                                    onUpdateExpense = { oldExpense, title, amount, note, newCreatedAt, onComplete ->
                                        viewModel.updateExpense(
                                            oldExpense = oldExpense,
                                            title = title,
                                            amount = amount,
                                            note = note,
                                            newCreatedAt = newCreatedAt,
                                            onComplete = onComplete,
                                        )
                                    },
                                    onDeleteExpense = viewModel::deleteExpense,
                                    onUpdateMovement = { oldMov, newType, newDelta, newNote, newCreatedAt, newUsedKg, onComplete ->
                                        viewModel.updateMovement(
                                            oldMovement = oldMov,
                                            newType = newType,
                                            newDelta = newDelta,
                                            newNote = newNote,
                                            newCreatedAt = newCreatedAt,
                                            newUsedKg = newUsedKg,
                                            onComplete = onComplete,
                                        )
                                    },
                                    onDeleteMovement = viewModel::deleteMovement,
                                    onOpenSalesForDay = { dayKey ->
                                        viewModel.selectWorkingDay(dayKey)
                                        navigateToTab(AppTab.SALES)
                                    },
                                    onOpenHistoryForDay = { dayKey ->
                                        viewModel.selectWorkingDay(dayKey)
                                        navigateToTab(AppTab.HISTORY)
                                    },
                                )
                            } else {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("main_tab_pager"),
                                ) { virtualPage ->
                                    when (pageToTab(virtualPage)) {
                                        AppTab.DASHBOARD -> DashboardScreen(
                                        userName = settings.ownerName.ifBlank {
                                            if (isLocalOfflineMode) {
                                                "Pemilik Toko"
                                            } else {
                                                user?.displayName ?: user?.email.orEmpty()
                                            }
                                        },
                                        itemsState = itemsState,
                                        movementsState = movementsState,
                                        salesState = salesState,
                                        expensesState = expensesState,
                                        summary = summary,
                                        onAddNewItem = { showCreateForm = true },
                                        onOpenCatalogLowStock = {
                                            viewModel.selectCatalogFilter(CatalogFilter.LOW_STOCK)
                                            navigateToTab(AppTab.CATALOG)
                                        },
                                        onOpenCatalog = {
                                            viewModel.selectCatalogFilter(CatalogFilter.ALL)
                                            navigateToTab(AppTab.CATALOG)
                                        },
                                        onOpenHistory = { navigateToTab(AppTab.HISTORY) },
                                        onQuickRestock = { item ->
                                            adjustTargetItemId = item.id
                                            adjustTargetTypeName = MovementType.IN.name
                                        },
                                        onOpenItemDetail = { item -> selectedItemId = item.id },
                                        showLowStockAlerts = settings.showLowStockAlerts,
                                        useSackUnit = settings.useSackUnit,
                                        sackWeightKg = settings.sackWeightKg,
                                        isSaving = isMutating,
                                        onUpdateRawRemainingStock = viewModel::updateRawRemainingStock,
                                        onResetRawRemainingStock = viewModel::resetRawRemainingStock,
                                        selectedDayKey = selectedDayKey,
                                        onSelectDayKey = viewModel::selectWorkingDay,
                                        onOpenCalendar = { showCalendar = true },
                                        onOpenSalesForDay = { dayKey ->
                                            viewModel.selectWorkingDay(dayKey)
                                            navigateToTab(AppTab.SALES)
                                        },
                                        onOpenHistoryForDay = { dayKey ->
                                            viewModel.selectWorkingDay(dayKey)
                                            navigateToTab(AppTab.HISTORY)
                                        },
                                        onUpdateSale = { oldSale, newQtyKg, newUnitPrice, newTotalPrice, newManualNote, newCreatedAt, onComplete ->
                                            viewModel.updateSale(
                                                oldSale = oldSale,
                                                newQuantityKg = newQtyKg,
                                                newUnitPrice = newUnitPrice,
                                                newTotalPrice = newTotalPrice,
                                                newManualNote = newManualNote,
                                                newCreatedAt = newCreatedAt,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onDeleteSale = viewModel::deleteSale,
                                        onAddExpense = { title, amount, note, txDate, onComplete ->
                                            viewModel.recordExpense(
                                                title = title,
                                                amount = amount,
                                                note = note,
                                                transactionDate = txDate,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onUpdateExpense = { oldExpense, title, amount, note, newCreatedAt, onComplete ->
                                            viewModel.updateExpense(
                                                oldExpense = oldExpense,
                                                title = title,
                                                amount = amount,
                                                note = note,
                                                newCreatedAt = newCreatedAt,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onDeleteExpense = viewModel::deleteExpense,
                                        onUpdateMovement = { oldMov, newType, newDelta, newNote, newCreatedAt, newUsedKg, onComplete ->
                                            viewModel.updateMovement(
                                                oldMovement = oldMov,
                                                newType = newType,
                                                newDelta = newDelta,
                                                newNote = newNote,
                                                newCreatedAt = newCreatedAt,
                                                newUsedKg = newUsedKg,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onDeleteMovement = viewModel::deleteMovement,
                                    )
                                    AppTab.CATALOG -> CatalogScreen(
                                        itemsState = itemsState,
                                        filteredItems = filteredItems,
                                        searchQuery = searchQuery,
                                        catalogFilter = catalogFilter,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSelectFilter = viewModel::selectCatalogFilter,
                                        onQuickDelta = { item, delta ->
                                            val type = if (delta > 0) MovementType.IN else MovementType.OUT
                                            val note = if (delta > 0) "Tambah cepat" else "Kurang cepat"
                                            viewModel.adjustStock(
                                                item = item,
                                                type = type,
                                                delta = delta,
                                                note = note,
                                                transactionDate = resolveWriteTimestamp(selectedDayKey, currentDayKey),
                                            )
                                        },
                                        onOpenItemDetail = { item -> selectedItemId = item.id },
                                        onAddNewItem = { showCreateForm = true },
                                        onOpenProduction = {
                                            navigateToTab(AppTab.PRODUCTION)
                                        },
                                        useSackUnit = settings.useSackUnit,
                                        sackWeightKg = settings.sackWeightKg,
                                        isSaving = isMutating,
                                        movementsState = movementsState,
                                        onUpdateRawRemainingStock = viewModel::updateRawRemainingStock,
                                        onResetRawRemainingStock = viewModel::resetRawRemainingStock,
                                        selectedDayKey = selectedDayKey,
                                        onSelectDayKey = viewModel::selectWorkingDay,
                                        onOpenCalendar = { showCalendar = true },
                                    )
                                    AppTab.PRODUCTION -> ProductionScreen(
                                        itemsState = itemsState,
                                        isSaving = isMutating,
                                        sackWeightKg = settings.sackWeightKg,
                                        onSaveFinishedGood = { name, price, onComplete ->
                                            viewModel.createItem(
                                                name = name,
                                                sku = "",
                                                quantity = 0L,
                                                extraKg = 0.0,
                                                minStock = settings.defaultMinStock,
                                                price = price,
                                                notes = "Bahan jadi",
                                                onComplete = onComplete,
                                            )
                                        },
                                        onOpenItemDetail = { item -> selectedItemId = item.id },
                                    )
                                    AppTab.SALES -> SalesScreen(
                                        itemsState = itemsState,
                                        movementsState = movementsState,
                                        salesState = salesState,
                                        expensesState = expensesState,
                                        isSaving = isMutating,
                                        sackWeightKg = settings.sackWeightKg,
                                        selectedDayKey = selectedDayKey,
                                        onSelectDayKey = viewModel::selectWorkingDay,
                                        onOpenCalendar = { showCalendar = true },
                                        onRecordQuickSales = { item, unitPrices, transactionDate, onComplete ->
                                            viewModel.recordQuickSales(
                                                item = item,
                                                unitPrices = unitPrices,
                                                transactionDate = transactionDate,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onUpdateSale = { oldSale, newQtyKg, newUnitPrice, newTotalPrice, newManualNote, newCreatedAt, onComplete ->
                                            viewModel.updateSale(
                                                oldSale = oldSale,
                                                newQuantityKg = newQtyKg,
                                                newUnitPrice = newUnitPrice,
                                                newTotalPrice = newTotalPrice,
                                                newManualNote = newManualNote,
                                                newCreatedAt = newCreatedAt,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onDeleteSale = viewModel::deleteSale,
                                        onAddExpense = { title, amount, note, transactionDate, onComplete ->
                                            viewModel.recordExpense(
                                                title = title,
                                                amount = amount,
                                                note = note,
                                                transactionDate = transactionDate,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onUpdateExpense = { oldExpense, title, amount, note, newCreatedAt, onComplete ->
                                            viewModel.updateExpense(
                                                oldExpense = oldExpense,
                                                title = title,
                                                amount = amount,
                                                note = note,
                                                newCreatedAt = newCreatedAt,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onDeleteExpense = viewModel::deleteExpense,
                                        onGoToProduction = { navigateToTab(AppTab.PRODUCTION) },
                                    )
                                    AppTab.HISTORY -> HistoryScreen(
                                        movementsState = movementsState,
                                        filteredMovements = filteredMovements,
                                        selectedFilter = movementFilter,
                                        onSelectFilter = viewModel::selectMovementFilter,
                                        onDeleteMovement = viewModel::deleteMovement,
                                        useSackUnit = settings.useSackUnit,
                                        sackWeightKg = settings.sackWeightKg,
                                        items = allItems,
                                        isSaving = isMutating,
                                        selectedDayKey = selectedDayKey,
                                        onSelectDayKey = viewModel::selectWorkingDay,
                                        onUpdateMovement = { oldMov, newType, newDelta, newNote, newCreatedAt, newUsedKg, onComplete ->
                                            viewModel.updateMovement(
                                                oldMovement = oldMov,
                                                newType = newType,
                                                newDelta = newDelta,
                                                newNote = newNote,
                                                newCreatedAt = newCreatedAt,
                                                newUsedKg = newUsedKg,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onAdjustStock = { item, type, delta, note, transactionDate, onComplete ->
                                            viewModel.adjustStock(
                                                item = item,
                                                type = type,
                                                delta = delta,
                                                note = note,
                                                transactionDate = transactionDate,
                                                onComplete = onComplete,
                                            )
                                        },
                                        onOpenCalendar = { showCalendar = true },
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
    }

    if (showCreateForm || editingItem != null) {
        val currentEdit = editingItem
        ItemFormSheet(
            existingItem = currentEdit,
            isSaving = isMutating,
            defaultMinStock = settings.defaultMinStock,
            useSackUnit = settings.useSackUnit,
            sackWeightKg = settings.sackWeightKg,
            initialDayKey = selectedDayKey,
            onDismiss = {
                showCreateForm = false
                editingItemId = null
            },
            onSave = { name, sku, qty, extraKg, minStock, price, notes, transactionDate ->
                if (currentEdit == null) {
                    viewModel.createItem(
                        name = name,
                        sku = sku,
                        quantity = qty,
                        extraKg = extraKg,
                        minStock = minStock,
                        price = price,
                        notes = notes,
                        transactionDate = transactionDate,
                        onComplete = { showCreateForm = false },
                    )
                } else {
                    viewModel.updateItemDetails(
                        itemId = currentEdit.id,
                        name = name,
                        sku = sku,
                        minStock = minStock,
                        price = price,
                        notes = notes,
                        onComplete = { editingItemId = null },
                    )
                }
            },
        )
    }

    if (selectedItem != null) {
        ItemDetailSheet(
            item = selectedItem,
            totalRawKg = calculateRawTotalKg(allItems, settings.sackWeightKg),
            confirmBeforeDelete = settings.confirmBeforeDelete,
            useSackUnit = settings.useSackUnit,
            sackWeightKg = settings.sackWeightKg,
            onDismiss = { selectedItemId = null },
            onAdjustStock = { type ->
                adjustTargetItemId = selectedItem.id
                adjustTargetTypeName = type.name
            },
            onEditDetails = {
                editingItemId = selectedItem.id
                selectedItemId = null
            },
            onDeleteItem = {
                viewModel.deleteItem(selectedItem) {
                    selectedItemId = null
                }
            },
        )
    }

    val currentAdjust = adjustTarget
    if (currentAdjust != null) {
        StockAdjustDialog(
            item = currentAdjust.first,
            initialType = currentAdjust.second,
            isSaving = isMutating,
            useSackUnit = settings.useSackUnit,
            sackWeightKg = settings.sackWeightKg,
            initialDayKey = selectedDayKey,
            onDismiss = {
                adjustTargetItemId = null
                adjustTargetTypeName = null
            },
            onConfirm = { type, delta, note, transactionDate ->
                viewModel.adjustStock(
                    item = currentAdjust.first,
                    type = type,
                    delta = delta,
                    note = note,
                    transactionDate = transactionDate,
                    onComplete = {
                        adjustTargetItemId = null
                        adjustTargetTypeName = null
                    },
                )
            },
        )
    }

    if (showSignOutDialog && user != null) {
        val dialogShape = fluentDialogShape()
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            shape = dialogShape,
            tonalElevation = fluentDialogElevation(),
            containerColor = fluentDialogContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fluentDialogBorderModifier(dialogShape),
            title = { Text("Keluar dari StokKu?") },
            text = {
                CompositionLocalProvider(LocalInsideOverlayWindow provides true) {
                    Text("Anda masuk sebagai ${user.email ?: user.displayName ?: "Akun Google"}. Data stok tetap tersimpan aman di cloud.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        signOutUser(credentialManager, scope)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun ConnectionPill(
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    pendingWrites: Int,
) {
    val (label, iconRes, container, content) = when {
        isLocalOfflineMode -> Quad(
            "Lokal",
            R.drawable.ic_flat_cloud_off,
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        !isOnline -> Quad(
            "Offline",
            R.drawable.ic_flat_cloud_off,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        pendingWrites > 0 -> Quad(
            "Sinkron",
            R.drawable.ic_flat_cloud_sync,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        else -> Quad(
            "Online",
            R.drawable.ic_flat_cloud_sync,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }

    val pillShape = fluentControlShape(defaultRadius = 10.dp, fluentRadius = 4.dp)
    Surface(
        shape = pillShape,
        color = container.copy(alpha = 0.74f),
        modifier = Modifier.fluentSurfaceBorder(pillShape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = Color.Unspecified,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
            )
        }
    }
}

@Composable
private fun OfflineAndSyncBanner(
    isLocalOfflineMode: Boolean,
    isOnline: Boolean,
    pendingWritesCount: Int,
    localPendingSyncCount: Int,
    isSyncingLocal: Boolean,
    onSyncLocalNow: () -> Unit,
) {
    AnimatedVisibility(visible = !isLocalOfflineMode && (!isOnline || pendingWritesCount > 0 || localPendingSyncCount > 0)) {
        val isDark = isDarkAppTheme()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isOnline) {
                val bannerShape = fluentCardShape(defaultRadius = 14.dp, fluentRadius = 8.dp)
                Surface(
                    shape = bannerShape,
                    color = if (isDark) {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(bannerShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_cloud_off),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp),
                        )
                        val text = if (pendingWritesCount > 0) {
                            "Sedang Offline • $pendingWritesCount perubahan menunggu sinkronisasi otomatis"
                        } else {
                            "Sedang Offline • Data cache lokal aktif, perubahan akan tersinkron otomatis"
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }
            } else if (pendingWritesCount > 0) {
                val bannerShape = fluentCardShape(defaultRadius = 14.dp, fluentRadius = 8.dp)
                Surface(
                    shape = bannerShape,
                    color = if (isDark) {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(bannerShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_cloud_sync),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Menyinkronkan $pendingWritesCount perubahan ke cloud...",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                    }
                }
            }

            if (!isLocalOfflineMode && localPendingSyncCount > 0) {
                val bannerShape = fluentCardShape(defaultRadius = 14.dp, fluentRadius = 8.dp)
                Surface(
                    shape = bannerShape,
                    color = if (isDark) {
                        fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh)
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fluentSurfaceBorder(bannerShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flat_cloud_sync),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "$localPendingSyncCount barang dari Mode Offline siap disinkronkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = onSyncLocalNow,
                            enabled = !isSyncingLocal && isOnline,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sync_local_button"),
                        ) {
                            if (isSyncingLocal) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Sinkron")
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

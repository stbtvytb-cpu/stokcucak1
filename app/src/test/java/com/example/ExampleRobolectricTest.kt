package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.data.ExpenseRecord
import com.example.data.GradientPreset
import com.example.data.ImageBackgroundPreset
import com.example.data.LocalExpenseEntity
import com.example.data.LocalOfflineRepository
import com.example.data.LocalSaleEntity
import com.example.data.LocalStockItemEntity
import com.example.data.LocalStockMovementEntity
import com.example.data.MovementType
import com.example.data.NetworkMonitor
import com.example.data.SettingsStore
import com.example.data.StockItem
import com.example.data.StockMovement
import com.example.data.StokKuDatabase
import com.example.data.StqBackupCodec
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.ui.InventorySummary
import com.example.ui.InventoryViewModel
import com.example.ui.components.formatRupiah
import com.google.firebase.Timestamp
import com.example.ui.screens.CalendarDayKey
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.StokKuApp
import com.example.ui.screens.calculateStockSnapshotForDay
import com.example.ui.screens.dayKeyRangeMillis
import com.example.ui.screens.filterMovementsForDay
import com.example.ui.screens.filterSalesForDay
import com.example.ui.screens.resolveWriteTimestamp
import com.example.ui.screens.shiftCalendarDay
import com.example.ui.screens.timestampToDayKey
import com.example.ui.screens.todayCalendarDayKey
import com.example.ui.theme.DarkForestPrimary
import com.example.ui.theme.DarkOnForestPrimary
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.LocalGlassEnabled
import com.example.ui.theme.LocalHazeState
import com.example.ui.theme.OnForestPrimary
import com.example.ui.theme.StokKuTheme
import com.example.ui.theme.ThemeBackdropBox
import com.example.ui.theme.fluentCardContainerColor
import com.example.ui.theme.fluentGlassAlpha
import com.example.ui.theme.imageDrawableFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `SettingsStore persists selected theme mode across reloads`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SettingsStore(context)

    store.setThemeMode(ThemeMode.LIGHT)
    assertEquals(ThemeMode.LIGHT, store.settings.value.themeMode)

    store.setThemeMode(ThemeMode.GRADIENT)
    assertEquals(ThemeMode.GRADIENT, store.settings.value.themeMode)

    val reloadedStore = SettingsStore(context)
    assertEquals(ThemeMode.GRADIENT, reloadedStore.settings.value.themeMode)
  }

  @Test
  fun `clearTransactionsOutsideDay deletes previous-day transactions while preserving stock items`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.localInventoryDao()
      val repository = LocalOfflineRepository(dao)

      val utc = TimeZone.getTimeZone("UTC")
      val day1Millis = Calendar.getInstance(utc).apply {
        clear()
        set(2026, Calendar.DECEMBER, 26, 22, 30, 0)
      }.timeInMillis
      val day2Key = CalendarDayKey(2026, Calendar.DECEMBER, 27)
      val (day2Start, day3Start) = dayKeyRangeMillis(day2Key, utc)
      val day2Millis = day2Start + 60_000L

      dao.insertItem(
        LocalStockItemEntity(
          id = "raw_beras",
          name = "Beras",
          sku = "BRS-01",
          quantity = 12L,
          extraKg = 7.5,
          minStock = 3L,
          price = 300_000L,
          notes = "",
          createdAtMillis = day1Millis,
          updatedAtMillis = day1Millis,
        )
      )
      dao.insertMovement(
        LocalStockMovementEntity(
          id = "mov_old",
          itemId = "raw_beras",
          itemName = "Beras",
          type = MovementType.OUT.name,
          delta = -2L,
          previousQty = 14L,
          newQty = 12L,
          note = "Input sisa stok [-50 kg bahan baku]",
          createdAtMillis = day1Millis,
        )
      )
      dao.insertMovement(
        LocalStockMovementEntity(
          id = "mov_today",
          itemId = "raw_beras",
          itemName = "Beras",
          type = MovementType.IN.name,
          delta = 1L,
          previousQty = 11L,
          newQty = 12L,
          note = "Restok pagi",
          createdAtMillis = day2Millis,
        )
      )
      dao.insertSale(
        LocalSaleEntity(
          id = "sale_old",
          itemId = "raw_beras",
          itemName = "Tepung",
          quantity = 5L,
          unitPrice = 18_000L,
          totalPrice = 90_000L,
          note = "",
          createdAtMillis = day1Millis,
        )
      )
      dao.insertExpense(
        LocalExpenseEntity(
          id = "exp_old",
          title = "Plastik",
          amount = 15_000L,
          note = "",
          createdAtMillis = day1Millis,
        )
      )

      val result = repository.clearTransactionsOutsideDay(
        userId = LocalOfflineRepository.OFFLINE_USER_ID,
        dayStartMillis = day2Start,
        nextDayStartMillis = day3Start,
      )

      assertTrue(result.isSuccess)
      assertEquals(3, result.getOrNull())

      val remainingItems = repository.observeItems(LocalOfflineRepository.OFFLINE_USER_ID).first()
      assertEquals(1, remainingItems.size)
      assertEquals(12L, remainingItems.first().quantity)
      assertEquals(7.5, remainingItems.first().extraKg, 1e-6)

      val remainingMovements = repository.observeMovements(LocalOfflineRepository.OFFLINE_USER_ID).first()
      assertEquals(listOf("mov_today"), remainingMovements.map { it.id })

      val remainingSales = repository.observeSales(LocalOfflineRepository.OFFLINE_USER_ID).first()
      assertTrue(remainingSales.isEmpty())

      val remainingExpenses = repository.observeExpenses(LocalOfflineRepository.OFFLINE_USER_ID).first()
      assertTrue(remainingExpenses.isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun `backdated sale expense and movement creation and editing preserve past dates and reconcile stock`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.localInventoryDao()
      val repository = LocalOfflineRepository(dao)
      val uid = LocalOfflineRepository.OFFLINE_USER_ID

      val utc = TimeZone.getTimeZone("UTC")
      val yesterdayKey = CalendarDayKey(2026, Calendar.DECEMBER, 24)
      val twoDaysAgoKey = CalendarDayKey(2026, Calendar.DECEMBER, 23)
      val (yesterdayStart, yesterdayEnd) = dayKeyRangeMillis(yesterdayKey, utc)
      val (twoDaysAgoStart, twoDaysAgoEnd) = dayKeyRangeMillis(twoDaysAgoKey, utc)
      val yesterdayTs = com.google.firebase.Timestamp(java.util.Date(yesterdayStart + 12 * 3_600_000L))
      val twoDaysAgoTs = com.google.firebase.Timestamp(java.util.Date(twoDaysAgoStart + 14 * 3_600_000L))

      // Create raw and finished items
      assertTrue(
        repository.createItem(
          userId = uid,
          name = "Beras",
          sku = "BRS",
          quantity = 10L,
          extraKg = 0.0,
          minStock = 2L,
          price = 250_000L,
          notes = "",
        ).isSuccess
      )
      assertTrue(
        repository.createItem(
          userId = uid,
          name = "Tepung",
          sku = "TPG",
          quantity = 0L,
          extraKg = 0.0,
          minStock = 0L,
          price = 15_000L,
          notes = "Bahan jadi",
        ).isSuccess
      )

      val items = repository.observeItems(uid).first()
      val rawItem = items.first { it.name == "Beras" }
      val finItem = items.first { it.name == "Tepung" }

      // 1. Backdated stock adjustment (+2 sak on yesterday)
      assertTrue(
        repository.adjustStock(
          userId = uid,
          item = rawItem,
          type = MovementType.IN,
          delta = 2L,
          note = "Kiriman kemarin",
          transactionDate = yesterdayTs,
        ).isSuccess
      )

      // 2. Backdated expense on yesterday
      assertTrue(
        repository.recordExpense(
          userId = uid,
          title = "Bensin",
          amount = 25_000L,
          note = "Kirim kemarin",
          transactionDate = yesterdayTs,
        ).isSuccess
      )

      // 3. Backdated sale (10 kg finished = 8 kg raw) on yesterday
      assertTrue(
        repository.recordSale(
          userId = uid,
          item = finItem,
          quantity = 10L,
          unitPrice = 15_000L,
          note = "Pak Andi",
          rawItems = listOf(rawItem),
          sackWeightKg = 25,
          transactionDate = yesterdayTs,
        ).isSuccess
      )

      val afterCreateItems = repository.observeItems(uid).first()
      val rawAfterCreate = afterCreateItems.first { it.id == rawItem.id }
      // 10 + 2 = 12 sak = 300 kg; minus 8 kg = 292 kg (11 sak + 17 kg)
      assertEquals(11L, rawAfterCreate.quantity)
      assertEquals(17.0, rawAfterCreate.extraKg, 1e-6)

      val savedSale = repository.observeSales(uid).first().single()
      assertTrue(savedSale.createdAt!!.toDate().time in yesterdayStart until yesterdayEnd)

      val savedExpense = repository.observeExpenses(uid).first().single()
      assertTrue(savedExpense.createdAt!!.toDate().time in yesterdayStart until yesterdayEnd)

      // 4. Edit the backdated sale: change qty 10 -> 15 kg (-12 kg raw), note, and move to 2 days ago
      val currentMovements = repository.observeMovements(uid).first()
      assertTrue(
        repository.updateSale(
          userId = uid,
          oldSale = savedSale,
          newQuantityKg = 15.0,
          newUnitPrice = 15_000L,
          newTotalPrice = 225_000L,
          newManualNote = "Pak Andi Revisi",
          rawItems = listOf(rawAfterCreate),
          movements = currentMovements,
          sackWeightKg = 25,
          newCreatedAt = twoDaysAgoTs,
        ).isSuccess
      )

      val editedSale = repository.observeSales(uid).first().single()
      assertEquals(15L, editedSale.quantity)
      assertEquals(225_000L, editedSale.totalPrice)
      assertEquals("Pak Andi Revisi", editedSale.note)
      assertTrue(editedSale.createdAt!!.toDate().time in twoDaysAgoStart until twoDaysAgoEnd)

      val rawAfterSaleEdit = repository.observeItems(uid).first().first { it.id == rawItem.id }
      // 300 kg - 12 kg = 288 kg (11 sak + 13 kg)
      assertEquals(11L, rawAfterSaleEdit.quantity)
      assertEquals(13.0, rawAfterSaleEdit.extraKg, 1e-6)

      val saleMovementsAfterEdit = repository.observeMovements(uid).first()
        .filter { it.note.contains("Penjualan Tepung") }
      assertEquals(1, saleMovementsAfterEdit.size)
      assertTrue(saleMovementsAfterEdit.single().createdAt!!.toDate().time in twoDaysAgoStart until twoDaysAgoEnd)

      // 5. Edit backdated IN movement (+2 -> +4 sak) and move to 2 days ago
      val restockMov = repository.observeMovements(uid).first()
        .first { it.note == "Kiriman kemarin" }
      assertTrue(
        repository.updateMovement(
          userId = uid,
          oldMovement = restockMov,
          newType = MovementType.IN,
          newDelta = 4L,
          newNote = "Kiriman 2 hari lalu",
          newCreatedAt = twoDaysAgoTs,
        ).isSuccess
      )

      val rawAfterMovEdit = repository.observeItems(uid).first().first { it.id == rawItem.id }
      // +2 sak diff -> 13 sak + 13 kg
      assertEquals(13L, rawAfterMovEdit.quantity)
      assertEquals(13.0, rawAfterMovEdit.extraKg, 1e-6)

      val updatedMov = repository.observeMovements(uid).first().first { it.id == restockMov.id }
      assertEquals(4L, updatedMov.delta)
      assertEquals("Kiriman 2 hari lalu", updatedMov.note)
      assertTrue(updatedMov.createdAt!!.toDate().time in twoDaysAgoStart until twoDaysAgoEnd)
    } finally {
      db.close()
    }
  }

  @Test
  fun `stq export and import round-trips inventory data in replace and merge modes`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sourceDb = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val targetDb = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val uid = LocalOfflineRepository.OFFLINE_USER_ID
      val sourceRepo = LocalOfflineRepository(sourceDb.localInventoryDao())
      val targetRepo = LocalOfflineRepository(targetDb.localInventoryDao())

      assertTrue(
        sourceRepo.createItem(
          userId = uid,
          name = "Gula Pasir",
          sku = "GL-01",
          quantity = 10L,
          extraKg = 2.5,
          minStock = 3L,
          price = 400_000L,
          notes = "Bahan baku utama",
        ).isSuccess
      )
      assertTrue(
        sourceRepo.createItem(
          userId = uid,
          name = "Gula Halus",
          sku = "GH-01",
          quantity = 0L,
          extraKg = 0.0,
          minStock = 0L,
          price = 20_000L,
          notes = "Bahan jadi",
        ).isSuccess
      )
      val sourceItems = sourceRepo.observeItems(uid).first()
      val finishedItem = sourceItems.first { it.isFinishedGood }
      val rawItem = sourceItems.first { !it.isFinishedGood }
      assertTrue(
        sourceRepo.recordSale(
          userId = uid,
          item = finishedItem,
          quantity = 5L,
          unitPrice = 20_000L,
          note = "Pembeli A",
          rawItems = listOf(rawItem),
          sackWeightKg = 25,
        ).isSuccess
      )
      assertTrue(
        sourceRepo.recordExpense(
          userId = uid,
          title = "Kemasan",
          amount = 12_000L,
          note = "Plastik",
        ).isSuccess
      )

      val payload = StqBackupCodec.buildPayload(
        items = sourceRepo.observeItems(uid).first(),
        movements = sourceRepo.observeMovements(uid).first(),
        sales = sourceRepo.observeSales(uid).first(),
        expenses = sourceRepo.observeExpenses(uid).first(),
        settings = AppSettings(businessName = "Toko Uji", sackWeightKg = 25),
      )
      val stqText = StqBackupCodec.encodeToJsonString(payload)

      assertTrue(StqBackupCodec.decodeFromJsonString("{\"format\":\"OTHER\"}").isFailure)
      val decoded = StqBackupCodec.decodeFromJsonString(stqText).getOrThrow()
      assertEquals(2, decoded.items.size)
      assertEquals(2, decoded.movements.size)
      assertEquals(1, decoded.sales.size)
      assertEquals(1, decoded.expenses.size)
      assertTrue(StqBackupCodec.suggestedStqFileName().endsWith(".stq"))

      // Pre-populate target DB with an unrelated item to verify merge vs replace
      assertTrue(
        targetRepo.createItem(
          userId = uid,
          name = "Barang Lama",
          sku = "OLD",
          quantity = 4L,
          extraKg = 0.0,
          minStock = 1L,
          price = 50_000L,
          notes = "",
        ).isSuccess
      )

      val mergeSummary = targetRepo.importBackup(uid, decoded, replaceExisting = false).getOrThrow()
      assertEquals(2, mergeSummary.itemsCount)
      assertEquals(3, targetRepo.observeItems(uid).first().size)

      val replaceSummary = targetRepo.importBackup(uid, decoded, replaceExisting = true).getOrThrow()
      assertEquals(2, replaceSummary.itemsCount)
      val replacedItems = targetRepo.observeItems(uid).first()
      assertEquals(2, replacedItems.size)
      assertFalse(replacedItems.any { it.name == "Barang Lama" })
      assertEquals(1, targetRepo.observeSales(uid).first().size)
      assertEquals(1, targetRepo.observeExpenses(uid).first().size)
    } finally {
      sourceDb.close()
      targetDb.close()
    }
  }

  @Test
  fun `SettingsStore saves persists and clears custom profile image from device uri`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SettingsStore(context)

    val sourceFile = java.io.File(context.cacheDir, "sample_avatar_source.png")
    val bitmap = android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(android.graphics.Color.BLUE)
    java.io.FileOutputStream(sourceFile).use { out ->
      assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out))
    }
    bitmap.recycle()

    try {
      val saved = store.saveCustomProfileImage(android.net.Uri.fromFile(sourceFile))
      assertTrue(saved)

      val savedPath = store.settings.value.customProfileImagePath
      assertTrue(savedPath.isNotBlank())
      assertTrue(java.io.File(savedPath).exists())
      assertTrue(store.settings.value.customProfileImageVersion > 0L)

      val reloaded = SettingsStore(context)
      assertEquals(savedPath, reloaded.settings.value.customProfileImagePath)

      reloaded.clearCustomProfileImage()
      assertEquals("", reloaded.settings.value.customProfileImagePath)
      assertEquals(0L, reloaded.settings.value.customProfileImageVersion)
      assertFalse(java.io.File(savedPath).exists())
    } finally {
      sourceFile.delete()
    }
  }

  @Test
  fun `past date quick sales and raw remaining stock preserve historical timestamps and filter by day`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val uid = LocalOfflineRepository.OFFLINE_USER_ID
      val repo = LocalOfflineRepository(db.localInventoryDao())

      assertTrue(
        repo.createItem(
          userId = uid,
          name = "Kedelai",
          sku = "KD-01",
          quantity = 10L,
          extraKg = 0.0,
          minStock = 2L,
          price = 250_000L,
          notes = "Bahan baku",
        ).isSuccess
      )
      assertTrue(
        repo.createItem(
          userId = uid,
          name = "Tempe",
          sku = "TP-01",
          quantity = 0L,
          extraKg = 0.0,
          minStock = 0L,
          price = 20_000L,
          notes = "Bahan jadi",
        ).isSuccess
      )

      val items = repo.observeItems(uid).first()
      val rawItem = items.first { !it.isFinishedGood }
      val finishedItem = items.first { it.isFinishedGood }

      val todayKey = todayCalendarDayKey()
      assertNull(resolveWriteTimestamp(todayKey, todayKey))

      val historicalDayKey = CalendarDayKey(year = 2018, month0 = Calendar.MARCH, day = 15)
      val historicalTs = resolveWriteTimestamp(historicalDayKey, todayKey)
      assertNotNull(historicalTs)
      assertEquals(historicalDayKey, timestampToDayKey(historicalTs))

      val quickSaleResult = repo.recordQuickSales(
        userId = uid,
        item = finishedItem,
        unitPrices = listOf(40_000L),
        rawItems = listOf(rawItem),
        sackWeightKg = 25,
        transactionDate = historicalTs,
      )
      assertTrue(quickSaleResult.isSuccess)

      val yesterdayKey = shiftCalendarDay(todayKey, -1)
      val yesterdayTs = resolveWriteTimestamp(yesterdayKey, todayKey)
      assertNotNull(yesterdayTs)

      val updatedRawAfterSale = repo.observeItems(uid).first().first { it.id == rawItem.id }
      val remainingResult = repo.updateRawRemainingStock(
        userId = uid,
        rawItem = updatedRawAfterSale,
        remainingTotalKg = 200.0,
        sackWeightKg = 25,
        note = "Cek sisa kemarin",
        transactionDate = yesterdayTs,
      )
      assertTrue(remainingResult.isSuccess)

      val allSales = repo.observeSales(uid).first()
      val allMovements = repo.observeMovements(uid).first()

      val historicalSales = filterSalesForDay(allSales, historicalDayKey, todayKey = todayKey)
      assertEquals(1, historicalSales.size)
      assertEquals(40_000L, historicalSales.first().totalPrice)
      assertTrue(filterSalesForDay(allSales, todayKey, todayKey = todayKey).isEmpty())

      val historicalMovements = filterMovementsForDay(allMovements, historicalDayKey, todayKey = todayKey)
      assertEquals(1, historicalMovements.size)
      assertEquals(MovementType.OUT, historicalMovements.first().typeEnum)

      val yesterdayMovements = filterMovementsForDay(allMovements, yesterdayKey, todayKey = todayKey)
      assertEquals(1, yesterdayMovements.size)
      assertTrue(yesterdayMovements.first().note.contains("Cek sisa kemarin"))
    } finally {
      db.close()
    }
  }

  @Test
  fun `default primary color tokens are dark green with white foreground`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SettingsStore(context)
    assertNull(store.settings.value.manualPrimaryColorArgb)

    // Green channel dominates red and blue in both default Light and Dark primaries
    assertTrue(DarkForestPrimary.green > DarkForestPrimary.red)
    assertTrue(DarkForestPrimary.green > DarkForestPrimary.blue)
    assertTrue(ForestPrimary.green > ForestPrimary.red)
    assertTrue(ForestPrimary.green > ForestPrimary.blue)

    // Dark green lightness (green channel <= 0.55f) with crisp white onPrimary
    assertTrue(DarkForestPrimary.green <= 0.55f)
    assertTrue(ForestPrimary.green <= 0.35f)
    assertEquals(1f, DarkOnForestPrimary.red, 1e-4f)
    assertEquals(1f, DarkOnForestPrimary.green, 1e-4f)
    assertEquals(1f, DarkOnForestPrimary.blue, 1e-4f)
    assertEquals(1f, OnForestPrimary.red, 1e-4f)
  }

  @Test
  fun `all five built-in image presets resolve to distinct drawables and persist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SettingsStore(context)

    val presets = ImageBackgroundPreset.entries
    assertEquals(5, presets.size)

    val drawables = presets.map { imageDrawableFor(it) }
    assertEquals(5, drawables.distinct().size)
    drawables.forEach { resId ->
      assertNotNull(context.resources.getDrawable(resId, context.theme))
    }

    store.setImagePreset(ImageBackgroundPreset.GLASS_BLOCKS)
    assertEquals(ThemeMode.IMAGE, store.settings.value.themeMode)
    assertEquals(ImageBackgroundPreset.GLASS_BLOCKS, store.settings.value.imagePreset)

    val reloaded = SettingsStore(context)
    assertEquals(ThemeMode.IMAGE, reloaded.settings.value.themeMode)
    assertEquals(ImageBackgroundPreset.GLASS_BLOCKS, reloaded.settings.value.imagePreset)
  }

  @Test
  fun `backdated raw material appears on creation date stock cards and decreases across transactions`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val uid = LocalOfflineRepository.OFFLINE_USER_ID
      val repo = LocalOfflineRepository(db.localInventoryDao())

      val todayKey = todayCalendarDayKey()
      val fourDaysAgoKey = shiftCalendarDay(todayKey, -4)
      val threeDaysAgoKey = shiftCalendarDay(todayKey, -3)
      val twoDaysAgoKey = shiftCalendarDay(todayKey, -2)
      val yesterdayKey = shiftCalendarDay(todayKey, -1)

      val threeDaysAgoTs = resolveWriteTimestamp(threeDaysAgoKey, todayKey)!!
      val twoDaysAgoTs = resolveWriteTimestamp(twoDaysAgoKey, todayKey)!!
      val yesterdayTs = resolveWriteTimestamp(yesterdayKey, todayKey)!!

      // Create backdated raw material (10 sak + 5 kg = 255 kg) on 3 days ago
      assertTrue(
        repo.createItem(
          userId = uid,
          name = "Kedelai Impor",
          sku = "KD-IMP",
          quantity = 10L,
          extraKg = 5.0,
          minStock = 2L,
          price = 300_000L,
          notes = "Stok kiriman lampau",
          transactionDate = threeDaysAgoTs,
        ).isSuccess
      )
      assertTrue(
        repo.createItem(
          userId = uid,
          name = "Tempe",
          sku = "TP-01",
          quantity = 0L,
          extraKg = 0.0,
          minStock = 0L,
          price = 20_000L,
          notes = "Bahan jadi",
          transactionDate = threeDaysAgoTs,
        ).isSuccess
      )

      val initialItems = repo.observeItems(uid).first()
      val rawItem = initialItems.first { !it.isFinishedGood }
      val finishedItem = initialItems.first { it.isFinishedGood }
      assertEquals(threeDaysAgoKey, timestampToDayKey(rawItem.createdAt))

      val initialMov = repo.observeMovements(uid).first().single()
      assertEquals(threeDaysAgoKey, timestampToDayKey(initialMov.createdAt))
      assertTrue(initialMov.note.startsWith("Stok awal barang baru"))

      // 2 days ago: quick sale Rp 250.000 (12,5 -> 12 kg? Let's use explicit recordSale: 15 kg finished = 12 kg raw)
      assertTrue(
        repo.recordSale(
          userId = uid,
          item = finishedItem,
          quantity = 15L,
          unitPrice = 20_000L,
          note = "Pembeli Lampau",
          rawItems = listOf(rawItem),
          sackWeightKg = 25,
          transactionDate = twoDaysAgoTs,
        ).isSuccess
      )

      // 1 day ago: manual remaining stock update to 230 kg (uses 13 kg from 243 kg -> 9 sak + 5 kg)
      val rawAfterSale = repo.observeItems(uid).first().first { it.id == rawItem.id }
      assertEquals(9L, rawAfterSale.quantity)
      assertEquals(18.0, rawAfterSale.extraKg, 1e-6) // 255 - 12 = 243 kg = 9 sak + 18 kg

      assertTrue(
        repo.updateRawRemainingStock(
          userId = uid,
          rawItem = rawAfterSale,
          remainingTotalKg = 230.0,
          sackWeightKg = 25,
          note = "Cek sisa kemarin",
          transactionDate = yesterdayTs,
        ).isSuccess
      )

      val finalItems = repo.observeItems(uid).first()
      val finalMovements = repo.observeMovements(uid).first()

      // Before creation (4 days ago): did not exist yet, 0 kg
      val snapDayMinus4 = calculateStockSnapshotForDay(finalItems, finalMovements, fourDaysAgoKey, sackWeightKg = 25, todayKey = todayKey)
      assertFalse(snapDayMinus4.items.first { it.item.id == rawItem.id }.existedOnDay)
      assertEquals(0, snapDayMinus4.toInventorySummary().totalProducts)
      assertEquals(0.0, snapDayMinus4.rawTotalKg, 1e-6)

      // Creation date (3 days ago): recorded on stock card with full 255 kg (10 sak + 5 kg)
      val snapDayMinus3 = calculateStockSnapshotForDay(finalItems, finalMovements, threeDaysAgoKey, sackWeightKg = 25, todayKey = todayKey)
      val rawSnap3 = snapDayMinus3.items.first { it.item.id == rawItem.id }
      assertTrue(rawSnap3.existedOnDay)
      assertEquals(2, snapDayMinus3.toInventorySummary().totalProducts)
      assertEquals(10L, rawSnap3.item.quantity)
      assertEquals(5.0, rawSnap3.item.extraKg, 1e-6)
      assertEquals(255.0, snapDayMinus3.rawTotalKg, 1e-6)

      // 2 days ago: reduced by 12 kg sale -> 243 kg (9 sak + 18 kg)
      val snapDayMinus2 = calculateStockSnapshotForDay(finalItems, finalMovements, twoDaysAgoKey, sackWeightKg = 25, todayKey = todayKey)
      val rawSnap2 = snapDayMinus2.items.first { it.item.id == rawItem.id }
      assertEquals(9L, rawSnap2.item.quantity)
      assertEquals(18.0, rawSnap2.item.extraKg, 1e-6)
      assertEquals(243.0, snapDayMinus2.rawTotalKg, 1e-6)

      // 1 day ago & Today: reduced further by 13 kg remaining update -> 230 kg (9 sak + 5 kg)
      val snapDayMinus1 = calculateStockSnapshotForDay(finalItems, finalMovements, yesterdayKey, sackWeightKg = 25, todayKey = todayKey)
      assertEquals(9L, snapDayMinus1.rawTotalSacks)
      assertEquals(5.0, snapDayMinus1.rawTotalExtraKg, 1e-6)
      assertEquals(230.0, snapDayMinus1.rawTotalKg, 1e-6)

      val snapToday = calculateStockSnapshotForDay(finalItems, finalMovements, todayKey, sackWeightKg = 25, todayKey = todayKey)
      assertEquals(9L, snapToday.rawTotalSacks)
      assertEquals(5.0, snapToday.rawTotalExtraKg, 1e-6)
      assertEquals(230.0, snapToday.rawTotalKg, 1e-6)
    } finally {
      db.close()
    }
  }

  private fun assertNeutralDarkBoxColor(color: Color, expectedOpaque: Boolean) {
    if (expectedOpaque) {
      assertEquals("Expected opaque surface alpha", 1f, color.alpha, 0.001f)
    } else {
      assertTrue("Expected translucent glass alpha in 0.25..0.65 but was ${color.alpha}", color.alpha in 0.25f..0.65f)
    }
    val maxChannel = maxOf(color.red, color.green, color.blue)
    val minChannel = minOf(color.red, color.green, color.blue)
    assertTrue("Expected dark box channel <= 0.22f but was $maxChannel", maxChannel <= 0.22f)
    assertTrue("Expected neutral gray/charcoal tint (spread <= 0.05f) but was ${maxChannel - minChannel}", (maxChannel - minChannel) <= 0.05f)
  }

  @Test
  fun `Light and Dark modes disable glass blur and transparency while Dark keeps neutral charcoal boxes`() {
    var darkGlassEnabled: Boolean? = null
    var darkHazeNull = false
    var darkCardColor = Color.Transparent
    var darkLow = Color.Transparent
    var darkContainer = Color.Transparent
    var darkHigh = Color.Transparent
    var darkSubSurface = Color.Transparent

    var lightGlassEnabled: Boolean? = null
    var lightHazeNull = false
    var lightCardColor = Color.Transparent
    var lightSubSurface = Color.Transparent

    composeTestRule.setContent {
      StokKuTheme(themeMode = ThemeMode.DARK, dynamicColor = true) {
        ThemeBackdropBox(settings = AppSettings(themeMode = ThemeMode.DARK, dynamicColor = true)) {
          darkGlassEnabled = LocalGlassEnabled.current
          darkHazeNull = LocalHazeState.current == null
          darkLow = MaterialTheme.colorScheme.surfaceContainerLow
          darkContainer = MaterialTheme.colorScheme.surfaceContainer
          darkHigh = MaterialTheme.colorScheme.surfaceContainerHigh
          darkCardColor = fluentCardContainerColor(darkLow)
          darkSubSurface = fluentGlassAlpha(darkContainer, 0.56f)
        }
      }
      StokKuTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        ThemeBackdropBox(settings = AppSettings(themeMode = ThemeMode.LIGHT, dynamicColor = false)) {
          lightGlassEnabled = LocalGlassEnabled.current
          lightHazeNull = LocalHazeState.current == null
          lightCardColor = fluentCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
          lightSubSurface = fluentGlassAlpha(MaterialTheme.colorScheme.surfaceContainer, 0.56f)
        }
      }
    }

    composeTestRule.runOnIdle {
      assertEquals(false, darkGlassEnabled)
      assertTrue("Expected null HazeState in DARK mode", darkHazeNull)
      assertNeutralDarkBoxColor(darkLow, expectedOpaque = true)
      assertNeutralDarkBoxColor(darkContainer, expectedOpaque = true)
      assertNeutralDarkBoxColor(darkHigh, expectedOpaque = true)
      assertNeutralDarkBoxColor(darkCardColor, expectedOpaque = true)
      assertNeutralDarkBoxColor(darkSubSurface, expectedOpaque = true)

      assertEquals(false, lightGlassEnabled)
      assertTrue("Expected null HazeState in LIGHT mode", lightHazeNull)
      assertEquals(1f, lightCardColor.alpha, 0.001f)
      assertEquals(1f, lightSubSurface.alpha, 0.001f)
    }
  }

  @Test
  fun `Gradient and Image modes keep glass blur active with neutral dark glass boxes`() {
    var gradGlassEnabled: Boolean? = null
    var gradHasHaze = false
    var gradCardColor = Color.Transparent
    var gradLow = Color.Transparent

    var imgGlassEnabled: Boolean? = null
    var imgHasHaze = false
    var imgCardColor = Color.Transparent
    var imgLow = Color.Transparent

    composeTestRule.setContent {
      StokKuTheme(themeMode = ThemeMode.GRADIENT, gradientPreset = GradientPreset.EMERALD_PINE) {
        ThemeBackdropBox(settings = AppSettings(themeMode = ThemeMode.GRADIENT, gradientPreset = GradientPreset.EMERALD_PINE)) {
          gradGlassEnabled = LocalGlassEnabled.current
          gradHasHaze = LocalHazeState.current != null
          gradLow = MaterialTheme.colorScheme.surfaceContainerLow
          gradCardColor = fluentCardContainerColor(gradLow)
        }
      }
      StokKuTheme(themeMode = ThemeMode.IMAGE, imagePreset = ImageBackgroundPreset.OCEAN_AMBER) {
        ThemeBackdropBox(settings = AppSettings(themeMode = ThemeMode.IMAGE, imagePreset = ImageBackgroundPreset.OCEAN_AMBER)) {
          imgGlassEnabled = LocalGlassEnabled.current
          imgHasHaze = LocalHazeState.current != null
          imgLow = MaterialTheme.colorScheme.surfaceContainerLow
          imgCardColor = fluentCardContainerColor(imgLow)
        }
      }
    }

    composeTestRule.runOnIdle {
      assertEquals(true, gradGlassEnabled)
      assertTrue("Expected active HazeState in GRADIENT mode", gradHasHaze)
      assertNeutralDarkBoxColor(gradLow, expectedOpaque = false)
      assertTrue("Expected translucent glass card alpha in GRADIENT mode", gradCardColor.alpha in 0.28f..0.44f)

      assertEquals(true, imgGlassEnabled)
      assertTrue("Expected active HazeState in IMAGE mode", imgHasHaze)
      assertNeutralDarkBoxColor(imgLow, expectedOpaque = false)
      assertTrue("Expected translucent glass card alpha in IMAGE mode", imgCardColor.alpha in 0.28f..0.44f)
    }
  }

  @Test
  fun `Dashboard renders vertical date tracker on left of usage and summary cards and switches day`() {
    val todayKey = todayCalendarDayKey()
    val yesterdayKey = shiftCalendarDay(todayKey, -1)
    var currentSelectedDay by mutableStateOf(todayKey)

    val rawItem = StockItem(
      id = "raw_1",
      name = "Beras",
      sku = "BRS-01",
      quantity = 10L,
      extraKg = 0.0,
      minStock = 2L,
      price = 300_000L,
      notes = "",
    )

    composeTestRule.setContent {
      StokKuTheme(themeMode = ThemeMode.LIGHT) {
        DashboardScreen(
          userName = "Budi",
          itemsState = UiState.Success(listOf(rawItem)),
          movementsState = UiState.Success(emptyList()),
          summary = InventorySummary(totalProducts = 1, totalUnits = 10L, totalValue = 3_000_000L),
          onAddNewItem = {},
          onOpenCatalogLowStock = {},
          onOpenHistory = {},
          onQuickRestock = {},
          onOpenItemDetail = {},
          selectedDayKey = currentSelectedDay,
          onSelectDayKey = { currentSelectedDay = it },
        )
      }
    }

    composeTestRule.waitForIdle()

    val trackerBounds = composeTestRule.onNodeWithTag("dashboard_date_tracker_card").getBoundsInRoot()
    val usageBounds = composeTestRule.onNodeWithTag("dashboard_today_usage_card").getBoundsInRoot()
    val summaryBounds = composeTestRule.onNodeWithTag("dashboard_today_summary_card").getBoundsInRoot()

    // Tracker is vertical (taller than wide) and sits cleanly to the left of both cards
    assertTrue(
      "Expected vertical tracker (height > width) but got $trackerBounds",
      (trackerBounds.bottom - trackerBounds.top) > (trackerBounds.right - trackerBounds.left),
    )
    assertTrue(
      "Expected tracker left of usage card ($trackerBounds vs $usageBounds)",
      trackerBounds.right <= usageBounds.left,
    )
    assertTrue(
      "Expected tracker left of summary card ($trackerBounds vs $summaryBounds)",
      trackerBounds.right <= summaryBounds.left,
    )
    assertTrue(
      "Expected usage card above summary card ($usageBounds vs $summaryBounds)",
      usageBounds.bottom <= summaryBounds.top,
    )
    assertTrue(
      "Expected tracker top (${trackerBounds.top}) aligned with usage top (${usageBounds.top})",
      kotlin.math.abs((trackerBounds.top - usageBounds.top).value) <= 1f,
    )
    assertTrue(
      "Expected tracker bottom (${trackerBounds.bottom}) aligned with summary bottom (${summaryBounds.bottom})",
      kotlin.math.abs((trackerBounds.bottom - summaryBounds.bottom).value) <= 1f,
    )

    // Verify strip pills are ordered vertically from top to bottom and clicking switches selected day
    val yesterdayTag = "dashboard_strip_day_${yesterdayKey.year}_${yesterdayKey.month0 + 1}_${yesterdayKey.day}"
    val todayTag = "dashboard_strip_day_${todayKey.year}_${todayKey.month0 + 1}_${todayKey.day}"
    val yesterdayBounds = composeTestRule.onNodeWithTag(yesterdayTag).getBoundsInRoot()
    val todayPillBounds = composeTestRule.onNodeWithTag(todayTag).getBoundsInRoot()
    assertTrue(
      "Expected yesterday pill above today pill ($yesterdayBounds vs $todayPillBounds)",
      yesterdayBounds.bottom <= todayPillBounds.top,
    )

    composeTestRule.onNodeWithTag("dashboard_summary_total_expenses_tile").performScrollTo()
    composeTestRule.onNodeWithTag(yesterdayTag).performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(yesterdayKey, currentSelectedDay)
  }

  @Test
  fun `active menu icon is visibly larger than inactive menu icons when tab or top page is open`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val viewModel = InventoryViewModel(
      repository = LocalOfflineRepository(db.localInventoryDao()),
      currentUserId = LocalOfflineRepository.OFFLINE_USER_ID,
      isLocalOfflineMode = true,
      networkMonitor = NetworkMonitor(context),
    )

    try {
      composeTestRule.setContent {
        StokKuTheme(themeMode = ThemeMode.LIGHT) {
          StokKuApp(
            user = null,
            isLocalOfflineMode = true,
            viewModel = viewModel,
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            onSetThemeMode = {},
            onSetDynamicColor = {},
            onSetDefaultMinStock = {},
            onSetShowLowStockAlerts = {},
            onSetConfirmBeforeDelete = {},
            onSetUseSackUnit = {},
            onSetSackWeightKg = {},
            onUpdateProfile = { _, _, _, _, _ -> },
            onSwitchToCloudSignIn = {},
          )
        }
      }

      composeTestRule.waitForIdle()

      val initialDashboardIcon = composeTestRule
        .onNodeWithTag("tab_dashboard_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      val initialCatalogIcon = composeTestRule
        .onNodeWithTag("tab_catalog_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      val initialDashWidth = initialDashboardIcon.right - initialDashboardIcon.left
      val initialCatalogWidth = initialCatalogIcon.right - initialCatalogIcon.left
      assertTrue(
        "Expected active dashboard icon ($initialDashWidth) larger than inactive catalog icon ($initialCatalogWidth)",
        initialDashWidth > initialCatalogWidth + 6.dp,
      )
      assertTrue(
        "Expected active dashboard icon (${initialDashboardIcon.top}) lifted above inactive catalog icon (${initialCatalogIcon.top})",
        initialDashboardIcon.top + 12.dp < initialCatalogIcon.top,
      )

      // Switch to Catalog tab and confirm active icon prominence moves to Catalog
      composeTestRule.onNodeWithTag("tab_catalog").performClick()
      composeTestRule.waitForIdle()

      val afterDashboardIcon = composeTestRule
        .onNodeWithTag("tab_dashboard_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      val afterCatalogIcon = composeTestRule
        .onNodeWithTag("tab_catalog_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      assertTrue(
        "Expected active catalog icon (${afterCatalogIcon.right - afterCatalogIcon.left}) larger than inactive dashboard icon (${afterDashboardIcon.right - afterDashboardIcon.left})",
        (afterCatalogIcon.right - afterCatalogIcon.left) > (afterDashboardIcon.right - afterDashboardIcon.left) + 6.dp,
      )
      assertTrue(
        "Expected active catalog icon (${afterCatalogIcon.top}) lifted above inactive dashboard icon (${afterDashboardIcon.top})",
        afterCatalogIcon.top + 12.dp < afterDashboardIcon.top,
      )

      // Open Settings page and verify settings top icon grows while bottom tab icons shrink
      val settingsBefore = composeTestRule
        .onNodeWithTag("tab_settings_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      composeTestRule.onNodeWithTag("tab_settings").performClick()
      composeTestRule.waitForIdle()

      val settingsAfter = composeTestRule
        .onNodeWithTag("tab_settings_icon", useUnmergedTree = true)
        .getBoundsInRoot()
      assertTrue(
        "Expected active settings icon (${settingsAfter.right - settingsAfter.left}) larger than inactive (${settingsBefore.right - settingsBefore.left})",
        (settingsAfter.right - settingsAfter.left) > (settingsBefore.right - settingsBefore.left) + 3.dp,
      )
    } finally {
      db.close()
    }
  }

  @Test
  fun `infinite horizontal pager swipes smoothly wrap around from first to last tab and back`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val viewModel = InventoryViewModel(
      repository = LocalOfflineRepository(db.localInventoryDao()),
      currentUserId = LocalOfflineRepository.OFFLINE_USER_ID,
      isLocalOfflineMode = true,
      networkMonitor = NetworkMonitor(context),
    )

    try {
      composeTestRule.setContent {
        StokKuTheme(themeMode = ThemeMode.LIGHT) {
          StokKuApp(
            user = null,
            isLocalOfflineMode = true,
            viewModel = viewModel,
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            onSetThemeMode = {},
            onSetDynamicColor = {},
            onSetDefaultMinStock = {},
            onSetShowLowStockAlerts = {},
            onSetConfirmBeforeDelete = {},
            onSetUseSackUnit = {},
            onSetSackWeightKg = {},
            onUpdateProfile = { _, _, _, _, _ -> },
            onSwitchToCloudSignIn = {},
          )
        }
      }

      composeTestRule.waitForIdle()

      fun iconWidth(tag: String): Float {
        val bounds = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot()
        return (bounds.right - bounds.left).value
      }

      // Start on Dashboard
      assertTrue(iconWidth("tab_dashboard_icon") > iconWidth("tab_history_icon") + 6f)

      // Swipe right on first tab (Dashboard) -> wraps backward infinitely to History
      composeTestRule.onNodeWithTag("main_tab_pager").performTouchInput { swipeRight() }
      composeTestRule.waitForIdle()
      assertTrue(
        "Expected History tab active after swiping right from Dashboard",
        iconWidth("tab_history_icon") > iconWidth("tab_dashboard_icon") + 6f,
      )

      // Swipe left on last tab (History) -> wraps forward infinitely back to Dashboard
      composeTestRule.onNodeWithTag("main_tab_pager").performTouchInput { swipeLeft() }
      composeTestRule.waitForIdle()
      assertTrue(
        "Expected Dashboard tab active after swiping left from History",
        iconWidth("tab_dashboard_icon") > iconWidth("tab_history_icon") + 6f,
      )

      // Swipe left again -> Catalog
      composeTestRule.onNodeWithTag("main_tab_pager").performTouchInput { swipeLeft() }
      composeTestRule.waitForIdle()
      assertTrue(
        "Expected Catalog tab active after swiping left from Dashboard",
        iconWidth("tab_catalog_icon") > iconWidth("tab_dashboard_icon") + 6f,
      )
    } finally {
      db.close()
    }
  }

  @Test
  fun `typed input in add-item sheet survives configuration rotation restore`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val viewModel = InventoryViewModel(
      repository = LocalOfflineRepository(db.localInventoryDao()),
      currentUserId = LocalOfflineRepository.OFFLINE_USER_ID,
      isLocalOfflineMode = true,
      networkMonitor = NetworkMonitor(context),
    )

    try {
      val dao = db.localInventoryDao()
      runBlocking {
        dao.insertItem(
          LocalStockItemEntity(
            id = "raw_seed",
            name = "Beras",
            sku = "BRS-01",
            quantity = 5L,
            extraKg = 0.0,
            minStock = 1L,
            price = 250_000L,
            notes = "",
            createdAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_000_000_000L,
          )
        )
      }
      val restorationTester = StateRestorationTester(composeTestRule)
      restorationTester.setContent {
        StokKuTheme(themeMode = ThemeMode.LIGHT) {
          StokKuApp(
            user = null,
            isLocalOfflineMode = true,
            viewModel = viewModel,
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            onSetThemeMode = {},
            onSetDynamicColor = {},
            onSetDefaultMinStock = {},
            onSetShowLowStockAlerts = {},
            onSetConfirmBeforeDelete = {},
            onSetUseSackUnit = {},
            onSetSackWeightKg = {},
            onUpdateProfile = { _, _, _, _, _ -> },
            onSwitchToCloudSignIn = {},
          )
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5_000L) {
        viewModel.itemsState.value is UiState.Success
      }
      composeTestRule.waitForIdle()

      // 1. Open Catalog -> Add New Item sheet and type into multiple fields
      composeTestRule.onNodeWithTag("tab_catalog").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("catalog_add_item_button").performScrollTo().performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("item_name_input").performTextReplacement("Tepung Terigu")
      composeTestRule.onNodeWithTag("item_sku_input").performTextReplacement("TPG-099")
      composeTestRule.onNodeWithTag("item_notes_input").performScrollTo().performTextReplacement("Catatan sebelum rotasi")
      composeTestRule.waitForIdle()

      // Simulate Activity recreation / screen rotation
      restorationTester.emulateSavedInstanceStateRestore()
      composeTestRule.waitForIdle()

      // Verify sheet is still open and all typed text survived intact
      composeTestRule.onNodeWithTag("item_name_input").assertIsDisplayed().assertTextContains("Tepung Terigu")
      composeTestRule.onNodeWithTag("item_sku_input").assertTextContains("TPG-099")
      composeTestRule.onNodeWithTag("item_notes_input").performScrollTo().assertTextContains("Catatan sebelum rotasi")
    } finally {
      db.close()
    }
  }

  @Test
  fun `typed input in production sheet survives configuration rotation restore`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val viewModel = InventoryViewModel(
      repository = LocalOfflineRepository(db.localInventoryDao()),
      currentUserId = LocalOfflineRepository.OFFLINE_USER_ID,
      isLocalOfflineMode = true,
      networkMonitor = NetworkMonitor(context),
    )

    try {
      val restorationTester = StateRestorationTester(composeTestRule)
      restorationTester.setContent {
        StokKuTheme(themeMode = ThemeMode.LIGHT) {
          StokKuApp(
            user = null,
            isLocalOfflineMode = true,
            viewModel = viewModel,
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            onSetThemeMode = {},
            onSetDynamicColor = {},
            onSetDefaultMinStock = {},
            onSetShowLowStockAlerts = {},
            onSetConfirmBeforeDelete = {},
            onSetUseSackUnit = {},
            onSetSackWeightKg = {},
            onUpdateProfile = { _, _, _, _, _ -> },
            onSwitchToCloudSignIn = {},
          )
        }
      }

      composeTestRule.waitUntil(timeoutMillis = 5_000L) {
        viewModel.itemsState.value is UiState.Success
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("tab_production").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("add_finished_good_button").performScrollTo().performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("production_new_name_input").performTextReplacement("Gula Halus")
      composeTestRule.onNodeWithTag("production_new_price_input").performTextReplacement("19500")
      composeTestRule.waitForIdle()

      restorationTester.emulateSavedInstanceStateRestore()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("production_new_name_input").assertIsDisplayed().assertTextContains("Gula Halus")
      composeTestRule.onNodeWithTag("production_new_price_input").assertTextContains("19500")
    } finally {
      db.close()
    }
  }

  @Test
  fun `typed input in profile edit sheet survives configuration rotation restore`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, StokKuDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val viewModel = InventoryViewModel(
      repository = LocalOfflineRepository(db.localInventoryDao()),
      currentUserId = LocalOfflineRepository.OFFLINE_USER_ID,
      isLocalOfflineMode = true,
      networkMonitor = NetworkMonitor(context),
    )

    try {
      val restorationTester = StateRestorationTester(composeTestRule)
      restorationTester.setContent {
        StokKuTheme(themeMode = ThemeMode.LIGHT) {
          StokKuApp(
            user = null,
            isLocalOfflineMode = true,
            viewModel = viewModel,
            settings = AppSettings(themeMode = ThemeMode.LIGHT),
            onSetThemeMode = {},
            onSetDynamicColor = {},
            onSetDefaultMinStock = {},
            onSetShowLowStockAlerts = {},
            onSetConfirmBeforeDelete = {},
            onSetUseSackUnit = {},
            onSetSackWeightKg = {},
            onUpdateProfile = { _, _, _, _, _ -> },
            onSwitchToCloudSignIn = {},
          )
        }
      }

      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("tab_profile").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("edit_profile_button").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("profile_owner_name_input").performTextReplacement("Siti Rahmawati")
      composeTestRule.onNodeWithTag("profile_business_name_input").performTextReplacement("Toko Berkah Jaya")
      composeTestRule.waitForIdle()

      restorationTester.emulateSavedInstanceStateRestore()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("profile_owner_name_input").assertIsDisplayed().assertTextContains("Siti Rahmawati")
      composeTestRule.onNodeWithTag("profile_business_name_input").assertTextContains("Toko Berkah Jaya")
    } finally {
      db.close()
    }
  }

  @Test
  fun `DashboardDaySummaryCard displays total expenses including raw material capital and manual expenses`() {
    val todayKey = todayCalendarDayKey()
    val todayTs = Timestamp.now()

    val rawItem = StockItem(
      id = "raw_beras",
      name = "Beras",
      sku = "BRS-01",
      quantity = 9L,
      extraKg = 0.0,
      minStock = 2L,
      price = 250_000L, // Rp 10.000/kg at 25 kg/sak
      notes = "",
    )
    val movement = StockMovement(
      id = "mov_1",
      itemId = "raw_beras",
      itemName = "Beras",
      type = MovementType.OUT.name,
      delta = -1L,
      previousQty = 10L,
      newQty = 9L,
      note = "Produksi [-25 kg bahan baku]",
      createdAt = todayTs,
    )
    val expense = ExpenseRecord(
      id = "exp_1",
      title = "Bensin",
      amount = 35_000L,
      note = "Kirim",
      createdAt = todayTs,
    )

    composeTestRule.setContent {
      StokKuTheme(themeMode = ThemeMode.LIGHT) {
        DashboardScreen(
          userName = "Budi",
          itemsState = UiState.Success(listOf(rawItem)),
          movementsState = UiState.Success(listOf(movement)),
          expensesState = UiState.Success(listOf(expense)),
          summary = InventorySummary(totalProducts = 1, totalUnits = 9L, totalValue = 2_250_000L),
          onAddNewItem = {},
          onOpenCatalogLowStock = {},
          onOpenHistory = {},
          onQuickRestock = {},
          onOpenItemDetail = {},
          selectedDayKey = todayKey,
          onSelectDayKey = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    val tile = composeTestRule
      .onNodeWithTag("dashboard_summary_total_expenses_tile")
      .performScrollTo()
    tile.assertTextContains("Total Pengeluaran")
    tile.assertTextContains(formatRupiah(285_000L))
    tile.assertTextContains("Modal ${formatRupiah(250_000L)} + Biaya ${formatRupiah(35_000L)}")
  }
}

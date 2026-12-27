package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

const val STQ_FILE_EXTENSION = "stq"
const val STQ_FORMAT_ID = "STOKKU_STQ_BACKUP"
const val STQ_FORMAT_VERSION = 1
private const val STQ_MAX_FILE_BYTES = 25 * 1024 * 1024
private val STQ_VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

data class StqBackupMetadata(
    val exportedAtMillis: Long,
    val businessName: String,
    val ownerName: String,
    val useSackUnit: Boolean,
    val sackWeightKg: Int,
)

data class StqBackupItem(
    val id: String,
    val name: String,
    val sku: String,
    val quantity: Long,
    val extraKg: Double,
    val minStock: Long,
    val price: Long,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

data class StqBackupMovement(
    val id: String,
    val itemId: String,
    val itemName: String,
    val type: MovementType,
    val delta: Long,
    val previousQty: Long,
    val newQty: Long,
    val note: String,
    val createdAtMillis: Long,
)

data class StqBackupSale(
    val id: String,
    val itemId: String,
    val itemName: String,
    val quantity: Long,
    val unitPrice: Long,
    val totalPrice: Long,
    val note: String,
    val createdAtMillis: Long,
)

data class StqBackupExpense(
    val id: String,
    val title: String,
    val amount: Long,
    val note: String,
    val createdAtMillis: Long,
)

data class StqBackupPayload(
    val version: Int = STQ_FORMAT_VERSION,
    val exportedAtMillis: Long,
    val metadata: StqBackupMetadata,
    val items: List<StqBackupItem>,
    val movements: List<StqBackupMovement>,
    val sales: List<StqBackupSale>,
    val expenses: List<StqBackupExpense>,
)

data class StqImportSummary(
    val itemsCount: Int,
    val movementsCount: Int,
    val salesCount: Int,
    val expensesCount: Int,
)

object StqBackupCodec {

    fun buildPayload(
        items: List<StockItem>,
        movements: List<StockMovement>,
        sales: List<SaleRecord>,
        expenses: List<ExpenseRecord>,
        settings: AppSettings,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): StqBackupPayload {
        val backupItems = items.map { item ->
            val created = item.createdAt?.toDate()?.time ?: exportedAtMillis
            val updated = item.updatedAt?.toDate()?.time ?: created
            StqBackupItem(
                id = item.id.ifBlank { newValidStqId() },
                name = item.name.trim().take(100),
                sku = item.sku.trim().take(40),
                quantity = item.quantity.coerceIn(0L, 10_000_000L),
                extraKg = roundKgValue(item.extraKg).coerceIn(0.0, 10_000_000.0),
                minStock = item.minStock.coerceIn(0L, 1_000_000L),
                price = item.price.coerceIn(0L, 100_000_000_000L),
                notes = item.notes.trim().take(300),
                createdAtMillis = created,
                updatedAtMillis = updated,
            )
        }
        val backupMovements = movements.map { mov ->
            StqBackupMovement(
                id = mov.id.ifBlank { newValidStqId() },
                itemId = mov.itemId,
                itemName = mov.itemName.trim().ifBlank { "Barang" }.take(100),
                type = mov.typeEnum,
                delta = mov.delta,
                previousQty = mov.previousQty.coerceAtLeast(0L),
                newQty = mov.newQty.coerceAtLeast(0L),
                note = mov.note.trim().take(250),
                createdAtMillis = mov.createdAt?.toDate()?.time ?: exportedAtMillis,
            )
        }
        val backupSales = sales.map { sale ->
            val safeQty = sale.quantity.coerceIn(1L, 10_000_000L)
            val safeUnitPrice = sale.unitPrice.coerceIn(0L, 100_000_000_000L)
            val safeTotal = runCatching { Math.multiplyExact(safeQty, safeUnitPrice) }
                .getOrNull()
                ?.coerceIn(0L, 100_000_000_000L)
                ?: sale.totalPrice.coerceIn(0L, 100_000_000_000L)
            StqBackupSale(
                id = sale.id.ifBlank { newValidStqId() },
                itemId = sale.itemId,
                itemName = sale.itemName.trim().ifBlank { "Bahan Jadi" }.take(100),
                quantity = safeQty,
                unitPrice = safeUnitPrice,
                totalPrice = safeTotal,
                note = sale.note.trim().take(250),
                createdAtMillis = sale.createdAt?.toDate()?.time ?: exportedAtMillis,
            )
        }
        val backupExpenses = expenses.map { exp ->
            StqBackupExpense(
                id = exp.id.ifBlank { newValidStqId() },
                title = exp.title.trim().take(100),
                amount = exp.amount.coerceIn(1L, 100_000_000_000L),
                note = exp.note.trim().take(250),
                createdAtMillis = exp.createdAt?.toDate()?.time ?: exportedAtMillis,
            )
        }
        return StqBackupPayload(
            version = STQ_FORMAT_VERSION,
            exportedAtMillis = exportedAtMillis,
            metadata = StqBackupMetadata(
                exportedAtMillis = exportedAtMillis,
                businessName = settings.businessName.trim().take(100),
                ownerName = settings.ownerName.trim().take(100),
                useSackUnit = settings.useSackUnit,
                sackWeightKg = settings.sackWeightKg.coerceIn(1, 500),
            ),
            items = backupItems,
            movements = backupMovements,
            sales = backupSales,
            expenses = backupExpenses,
        )
    }

    fun encodeToJsonString(payload: StqBackupPayload): String {
        val root = JSONObject().apply {
            put("format", STQ_FORMAT_ID)
            put("version", payload.version)
            put("exportedAtMillis", payload.exportedAtMillis)
            put(
                "metadata",
                JSONObject().apply {
                    put("exportedAtMillis", payload.metadata.exportedAtMillis)
                    put("businessName", payload.metadata.businessName)
                    put("ownerName", payload.metadata.ownerName)
                    put("useSackUnit", payload.metadata.useSackUnit)
                    put("sackWeightKg", payload.metadata.sackWeightKg)
                }
            )
            put(
                "items",
                JSONArray().apply {
                    payload.items.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("id", item.id)
                                put("name", item.name)
                                put("sku", item.sku)
                                put("quantity", item.quantity)
                                put("extraKg", item.extraKg)
                                put("minStock", item.minStock)
                                put("price", item.price)
                                put("notes", item.notes)
                                put("createdAtMillis", item.createdAtMillis)
                                put("updatedAtMillis", item.updatedAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "movements",
                JSONArray().apply {
                    payload.movements.forEach { mov ->
                        put(
                            JSONObject().apply {
                                put("id", mov.id)
                                put("itemId", mov.itemId)
                                put("itemName", mov.itemName)
                                put("type", mov.type.name)
                                put("delta", mov.delta)
                                put("previousQty", mov.previousQty)
                                put("newQty", mov.newQty)
                                put("note", mov.note)
                                put("createdAtMillis", mov.createdAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "sales",
                JSONArray().apply {
                    payload.sales.forEach { sale ->
                        put(
                            JSONObject().apply {
                                put("id", sale.id)
                                put("itemId", sale.itemId)
                                put("itemName", sale.itemName)
                                put("quantity", sale.quantity)
                                put("unitPrice", sale.unitPrice)
                                put("totalPrice", sale.totalPrice)
                                put("note", sale.note)
                                put("createdAtMillis", sale.createdAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "expenses",
                JSONArray().apply {
                    payload.expenses.forEach { exp ->
                        put(
                            JSONObject().apply {
                                put("id", exp.id)
                                put("title", exp.title)
                                put("amount", exp.amount)
                                put("note", exp.note)
                                put("createdAtMillis", exp.createdAtMillis)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    fun decodeFromJsonString(
        rawText: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Result<StqBackupPayload> = runCatching {
        val cleanText = rawText.removePrefix("\uFEFF").trim()
        require(cleanText.isNotEmpty()) { "File .stq kosong." }

        val root = try {
            JSONObject(cleanText)
        } catch (_: JSONException) {
            throw IllegalArgumentException("Format file .stq tidak valid atau rusak.")
        }

        val formatId = root.optString("format", "")
        require(formatId == STQ_FORMAT_ID) {
            "File ini bukan cadangan StokKu (.stq) yang valid."
        }

        val version = root.optInt("version", 0)
        require(version in 1..STQ_FORMAT_VERSION) {
            "Versi cadangan .stq ($version) tidak didukung oleh aplikasi ini."
        }

        val safeNow = (nowMillis - 5_000L).coerceAtLeast(0L)
        val exportedAt = sanitizeMillis(root.optLong("exportedAtMillis", safeNow), safeNow)

        val metaObj = root.optJSONObject("metadata")
        val metadata = StqBackupMetadata(
            exportedAtMillis = sanitizeMillis(
                metaObj?.optLong("exportedAtMillis", exportedAt) ?: exportedAt,
                safeNow,
            ),
            businessName = metaObj?.optString("businessName", "").orEmpty().trim().take(100),
            ownerName = metaObj?.optString("ownerName", "").orEmpty().trim().take(100),
            useSackUnit = metaObj?.optBoolean("useSackUnit", true) ?: true,
            sackWeightKg = (metaObj?.optInt("sackWeightKg", 25) ?: 25).coerceIn(1, 500),
        )

        val usedItemIds = mutableSetOf<String>()
        val itemIdRemap = mutableMapOf<String, String>()
        val itemsArr = root.optJSONArray("items") ?: JSONArray()
        val parsedItems = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val cleanName = obj.optString("name", "").trim().take(100)
                if (cleanName.isEmpty()) continue

                val rawId = obj.optString("id", "").trim()
                val finalId = if (isValidStqId(rawId) && usedItemIds.add(rawId)) {
                    rawId
                } else {
                    newUniqueStqId(usedItemIds)
                }
                if (rawId.isNotEmpty()) {
                    itemIdRemap[rawId] = finalId
                }

                val extraRaw = obj.optDouble("extraKg", 0.0)
                val cleanExtraKg = if (extraRaw.isNaN() || extraRaw.isInfinite()) {
                    0.0
                } else {
                    roundKgValue(extraRaw).coerceIn(0.0, 10_000_000.0)
                }
                val created = sanitizeMillis(obj.optLong("createdAtMillis", safeNow), safeNow)
                val updated = sanitizeMillis(obj.optLong("updatedAtMillis", created), safeNow)

                add(
                    StqBackupItem(
                        id = finalId,
                        name = cleanName,
                        sku = obj.optString("sku", "").trim().take(40),
                        quantity = obj.optLong("quantity", 0L).coerceIn(0L, 10_000_000L),
                        extraKg = cleanExtraKg,
                        minStock = obj.optLong("minStock", 5L).coerceIn(0L, 1_000_000L),
                        price = obj.optLong("price", 0L).coerceIn(0L, 100_000_000_000L),
                        notes = obj.optString("notes", "").trim().take(300),
                        createdAtMillis = created,
                        updatedAtMillis = updated,
                    )
                )
            }
        }

        val usedMovementIds = mutableSetOf<String>()
        val movArr = root.optJSONArray("movements") ?: JSONArray()
        val parsedMovements = buildList {
            for (i in 0 until movArr.length()) {
                val obj = movArr.optJSONObject(i) ?: continue
                val rawItemId = obj.optString("itemId", "").trim()
                val mappedItemId = itemIdRemap[rawItemId] ?: rawItemId
                if (!isValidStqId(mappedItemId)) continue

                val type = MovementType.fromRaw(obj.optString("type", MovementType.ADJUST.name))
                val delta = obj.optLong("delta", 0L).coerceIn(-10_000_000L, 10_000_000L)
                val cleanNote = obj.optString("note", "").trim().take(250)
                if (delta == 0L && !(type == MovementType.OUT && cleanNote.isNotEmpty())) {
                    continue
                }

                val rawPrev = obj.optLong("previousQty", 0L).coerceIn(0L, 10_000_000L)
                val prevQty = if (rawPrev + delta in 0L..10_000_000L) {
                    rawPrev
                } else {
                    kotlin.math.max(0L, -delta).coerceIn(0L, 10_000_000L)
                }
                val newQty = (prevQty + delta).coerceIn(0L, 10_000_000L)
                val finalDelta = newQty - prevQty

                val rawId = obj.optString("id", "").trim()
                val finalId = if (isValidStqId(rawId) && usedMovementIds.add(rawId)) {
                    rawId
                } else {
                    newUniqueStqId(usedMovementIds)
                }

                add(
                    StqBackupMovement(
                        id = finalId,
                        itemId = mappedItemId,
                        itemName = obj.optString("itemName", "").trim().ifBlank { "Barang" }.take(100),
                        type = type,
                        delta = finalDelta,
                        previousQty = prevQty,
                        newQty = newQty,
                        note = cleanNote,
                        createdAtMillis = sanitizeMillis(obj.optLong("createdAtMillis", safeNow), safeNow),
                    )
                )
            }
        }

        val usedSaleIds = mutableSetOf<String>()
        val salesArr = root.optJSONArray("sales") ?: JSONArray()
        val parsedSales = buildList {
            for (i in 0 until salesArr.length()) {
                val obj = salesArr.optJSONObject(i) ?: continue
                val rawItemId = obj.optString("itemId", "").trim()
                val mappedItemId = itemIdRemap[rawItemId] ?: rawItemId
                if (!isValidStqId(mappedItemId)) continue

                val safeQty = obj.optLong("quantity", 0L)
                if (safeQty !in 1L..10_000_000L) continue
                val safeUnitPrice = obj.optLong("unitPrice", 0L).coerceIn(0L, 100_000_000_000L)
                val computedTotal = runCatching { Math.multiplyExact(safeQty, safeUnitPrice) }
                    .getOrNull()
                    ?.coerceIn(0L, 100_000_000_000L)
                    ?: continue

                val rawId = obj.optString("id", "").trim()
                val finalId = if (isValidStqId(rawId) && usedSaleIds.add(rawId)) {
                    rawId
                } else {
                    newUniqueStqId(usedSaleIds)
                }

                add(
                    StqBackupSale(
                        id = finalId,
                        itemId = mappedItemId,
                        itemName = obj.optString("itemName", "").trim().ifBlank { "Bahan Jadi" }.take(100),
                        quantity = safeQty,
                        unitPrice = safeUnitPrice,
                        totalPrice = computedTotal,
                        note = obj.optString("note", "").trim().take(250),
                        createdAtMillis = sanitizeMillis(obj.optLong("createdAtMillis", safeNow), safeNow),
                    )
                )
            }
        }

        val usedExpenseIds = mutableSetOf<String>()
        val expArr = root.optJSONArray("expenses") ?: JSONArray()
        val parsedExpenses = buildList {
            for (i in 0 until expArr.length()) {
                val obj = expArr.optJSONObject(i) ?: continue
                val cleanTitle = obj.optString("title", "").trim().take(100)
                if (cleanTitle.isEmpty()) continue
                val rawAmount = obj.optLong("amount", 0L)
                if (rawAmount < 1L) continue
                val safeAmount = rawAmount.coerceIn(1L, 100_000_000_000L)

                val rawId = obj.optString("id", "").trim()
                val finalId = if (isValidStqId(rawId) && usedExpenseIds.add(rawId)) {
                    rawId
                } else {
                    newUniqueStqId(usedExpenseIds)
                }

                add(
                    StqBackupExpense(
                        id = finalId,
                        title = cleanTitle,
                        amount = safeAmount,
                        note = obj.optString("note", "").trim().take(250),
                        createdAtMillis = sanitizeMillis(obj.optLong("createdAtMillis", safeNow), safeNow),
                    )
                )
            }
        }

        require(
            parsedItems.isNotEmpty() ||
                parsedMovements.isNotEmpty() ||
                parsedSales.isNotEmpty() ||
                parsedExpenses.isNotEmpty()
        ) {
            "File .stq tidak memiliki data barang atau transaksi untuk diimpor."
        }

        StqBackupPayload(
            version = version,
            exportedAtMillis = exportedAt,
            metadata = metadata,
            items = parsedItems,
            movements = parsedMovements,
            sales = parsedSales,
            expenses = parsedExpenses,
        )
    }

    fun suggestedStqFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMillis))
        return "stokku_backup_$stamp.$STQ_FILE_EXTENSION"
    }

    fun writeStqToUri(
        context: Context,
        uri: Uri,
        payload: StqBackupPayload,
    ): Result<Pair<String, Long>> = runCatching {
        val json = encodeToJsonString(payload)
        val bytes = json.toByteArray(Charsets.UTF_8)
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("Tidak dapat membuka lokasi tujuan file.")

        val displayName = queryDisplayName(context, uri) ?: suggestedStqFileName(payload.exportedAtMillis)
        displayName to bytes.size.toLong()
    }

    fun readStqFromUri(
        context: Context,
        uri: Uri,
    ): Result<Pair<String, StqBackupPayload>> = runCatching {
        val resolver = context.contentResolver
        val (displayName, reportedSize) = queryDisplayNameAndSize(context, uri)
        if (!displayName.isNullOrBlank() && displayName.contains('.')) {
            val lower = displayName.lowercase(Locale.US)
            require(lower.endsWith(".$STQ_FILE_EXTENSION")) {
                "Pilih file cadangan berekstensi .$STQ_FILE_EXTENSION."
            }
        }
        if (reportedSize != null && reportedSize > STQ_MAX_FILE_BYTES) {
            throw IllegalArgumentException("Ukuran file terlalu besar (maksimal 25 MB).")
        }

        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(16 * 1024)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > STQ_MAX_FILE_BYTES) {
                    throw IllegalArgumentException("Ukuran file melebihi batas maksimal 25 MB.")
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Tidak dapat membaca file yang dipilih.")

        val payload = decodeFromJsonString(rawBytes.toString(Charsets.UTF_8)).getOrThrow()
        val label = displayName?.takeIf { it.isNotBlank() } ?: "cadangan.$STQ_FILE_EXTENSION"
        label to payload
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? =
        queryDisplayNameAndSize(context, uri).first

    private fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String?, Long?> {
        var name: String? = null
        var size: Long? = null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return name to size
    }

    private fun isValidStqId(id: String): Boolean =
        id.length in 1..128 && STQ_VALID_ID_REGEX.matches(id)

    private fun newValidStqId(): String =
        UUID.randomUUID().toString().replace("-", "")

    private fun newUniqueStqId(used: MutableSet<String>): String {
        var candidate = newValidStqId()
        while (!used.add(candidate)) {
            candidate = newValidStqId()
        }
        return candidate
    }

    private fun sanitizeMillis(value: Long, maxAllowedMillis: Long): Long =
        value.coerceIn(0L, maxAllowedMillis)
}

package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class ThemeMode(val label: String, val description: String) {
    LIGHT("Terang", "Tampilan cerah dan bersih"),
    DARK("Gelap", "Latar gelap nyaman di mata"),
    GRADIENT("Gradient", "Gradasi warna lembut & modern"),
    IMAGE("Gambar", "Latar gambar bawaan atau galeri"),
}

enum class GradientPreset(val label: String) {
    EMERALD_PINE("Zamrud"),
    OCEAN_INDIGO("Samudra"),
    WARM_SUNSET("Senja"),
}

enum class ImageBackgroundPreset(val label: String) {
    PINE_GOLD("Pinus Emas"),
    MIDNIGHT_SAPPHIRE("Safir Malam"),
    WARM_TERRACOTTA("Tembaga"),
    OBSIDIAN_BRONZE("Obsidian"),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val gradientPreset: GradientPreset = GradientPreset.EMERALD_PINE,
    val imagePreset: ImageBackgroundPreset = ImageBackgroundPreset.PINE_GOLD,
    val customBackgroundImagePath: String = "",
    val customBackgroundVersion: Long = 0L,
    val customBackgroundSeedColor: Int? = null,
    val manualPrimaryColorArgb: Int? = null,
    val dynamicColor: Boolean = false,
    val defaultMinStock: Long = 5L,
    val showLowStockAlerts: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val useSackUnit: Boolean = false,
    val sackWeightKg: Int = 25,
    val ownerName: String = "",
    val businessName: String = "",
    val businessRole: String = "Pemilik Usaha",
    val phoneNumber: String = "",
    val businessAddress: String = "",
    val customProfileImagePath: String = "",
    val customProfileImageVersion: Long = 0L,
    val fluentByTheme: Map<ThemeMode, Boolean> = ThemeMode.entries.associateWith { false },
) {
    fun isFluentEnabledFor(mode: ThemeMode): Boolean = fluentByTheme[mode] == true

    val isFluentDesignActive: Boolean
        get() = isFluentEnabledFor(themeMode)
}

class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings {
        val rawTheme = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.DARK
        val rawGradient = prefs.getString(KEY_GRADIENT_PRESET, GradientPreset.EMERALD_PINE.name)
        val gradientPreset = GradientPreset.entries.firstOrNull { it.name == rawGradient }
            ?: GradientPreset.EMERALD_PINE
        val rawImagePreset = prefs.getString(KEY_IMAGE_PRESET, ImageBackgroundPreset.PINE_GOLD.name)
        val imagePreset = ImageBackgroundPreset.entries.firstOrNull { it.name == rawImagePreset }
            ?: ImageBackgroundPreset.PINE_GOLD
        val savedImagePath = prefs.getString(KEY_CUSTOM_BG_PATH, "").orEmpty()
        val validImagePath = if (savedImagePath.isNotBlank() && File(savedImagePath).exists()) {
            savedImagePath
        } else {
            ""
        }
        val customSeed = if (validImagePath.isNotBlank()) {
            if (prefs.contains(KEY_CUSTOM_BG_SEED)) {
                prefs.getInt(KEY_CUSTOM_BG_SEED, DEFAULT_CUSTOM_ACCENT_SEED)
            } else {
                extractSeedFromFile(File(validImagePath))?.also { extracted ->
                    prefs.edit().putInt(KEY_CUSTOM_BG_SEED, extracted).apply()
                }
            }
        } else {
            null
        }
        val manualPrimary = if (prefs.contains(KEY_MANUAL_PRIMARY_COLOR)) {
            prefs.getInt(KEY_MANUAL_PRIMARY_COLOR, 0)
        } else {
            null
        }
        val savedProfileImagePath = prefs.getString(KEY_CUSTOM_PROFILE_IMAGE_PATH, "").orEmpty()
        val validProfileImagePath = if (savedProfileImagePath.isNotBlank() && File(savedProfileImagePath).exists()) {
            savedProfileImagePath
        } else {
            ""
        }
        return AppSettings(
            themeMode = theme,
            gradientPreset = gradientPreset,
            imagePreset = imagePreset,
            customBackgroundImagePath = validImagePath,
            customBackgroundVersion = prefs.getLong(KEY_CUSTOM_BG_VERSION, 0L),
            customBackgroundSeedColor = customSeed,
            manualPrimaryColorArgb = manualPrimary,
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
            defaultMinStock = prefs.getLong(KEY_DEFAULT_MIN_STOCK, 5L).coerceIn(0L, 1_000_000L),
            showLowStockAlerts = prefs.getBoolean(KEY_SHOW_LOW_STOCK_ALERTS, true),
            confirmBeforeDelete = prefs.getBoolean(KEY_CONFIRM_BEFORE_DELETE, true),
            useSackUnit = prefs.getBoolean(KEY_USE_SACK_UNIT, false),
            sackWeightKg = prefs.getInt(KEY_SACK_WEIGHT_KG, 25).coerceIn(1, 500),
            ownerName = prefs.getString(KEY_OWNER_NAME, "").orEmpty(),
            businessName = prefs.getString(KEY_BUSINESS_NAME, "").orEmpty(),
            businessRole = prefs.getString(KEY_BUSINESS_ROLE, "Pemilik Usaha").orEmpty()
                .ifBlank { "Pemilik Usaha" },
            phoneNumber = prefs.getString(KEY_PHONE_NUMBER, "").orEmpty(),
            businessAddress = prefs.getString(KEY_BUSINESS_ADDRESS, "").orEmpty(),
            customProfileImagePath = validProfileImagePath,
            customProfileImageVersion = if (validProfileImagePath.isNotBlank()) {
                prefs.getLong(KEY_CUSTOM_PROFILE_IMAGE_VERSION, 0L)
            } else {
                0L
            },
            fluentByTheme = ThemeMode.entries.associateWith { mode ->
                prefs.getBoolean(fluentKeyFor(mode), false)
            },
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setGradientPreset(preset: GradientPreset) {
        prefs.edit()
            .putString(KEY_GRADIENT_PRESET, preset.name)
            .putString(KEY_THEME_MODE, ThemeMode.GRADIENT.name)
            .apply()
        _settings.value = _settings.value.copy(
            themeMode = ThemeMode.GRADIENT,
            gradientPreset = preset,
        )
    }

    fun setImagePreset(preset: ImageBackgroundPreset) {
        appContext.filesDir.listFiles()
            ?.filter { it.name.startsWith(CUSTOM_BG_FILE_PREFIX) || it.name == CUSTOM_BG_LEGACY_FILE_NAME }
            ?.forEach { it.delete() }
        prefs.edit()
            .putString(KEY_IMAGE_PRESET, preset.name)
            .putString(KEY_THEME_MODE, ThemeMode.IMAGE.name)
            .remove(KEY_CUSTOM_BG_PATH)
            .remove(KEY_CUSTOM_BG_VERSION)
            .remove(KEY_CUSTOM_BG_SEED)
            .apply()
        _settings.value = _settings.value.copy(
            themeMode = ThemeMode.IMAGE,
            imagePreset = preset,
            customBackgroundImagePath = "",
            customBackgroundVersion = 0L,
            customBackgroundSeedColor = null,
        )
    }

    suspend fun saveCustomBackgroundImage(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val tempInput = File(appContext.cacheDir, "picked_theme_bg_${System.currentTimeMillis()}.tmp")
        var bitmap: Bitmap? = null
        try {
            val resolver = appContext.contentResolver
            val copied = (
                resolver.openInputStream(uri)
                    ?: resolver.openAssetFileDescriptor(uri, "r")?.createInputStream()
                )?.use { input ->
                    FileOutputStream(tempInput).use { output ->
                        input.copyTo(output)
                    }
                    true
                } ?: false

            if (!copied || !tempInput.exists() || tempInput.length() <= 0L) {
                return@withContext false
            }

            val maxDimension = 1920
            bitmap = decodeScaledBitmap(tempInput, maxDimension) ?: return@withContext false
            val decodedBitmap = bitmap

            val version = System.currentTimeMillis()
            val outFile = File(appContext.filesDir, "${CUSTOM_BG_FILE_PREFIX}$version.jpg")
            val tempOut = File(appContext.filesDir, "${CUSTOM_BG_FILE_PREFIX}$version.jpg.tmp")
            FileOutputStream(tempOut).use { out ->
                val compressed = decodedBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                if (!compressed) return@withContext false
            }
            if (!tempOut.renameTo(outFile)) {
                tempOut.copyTo(outFile, overwrite = true)
                tempOut.delete()
            }

            appContext.filesDir.listFiles()
                ?.filter { file ->
                    file.name.startsWith(CUSTOM_BG_FILE_PREFIX) && file.name != outFile.name
                }
                ?.forEach { oldFile -> oldFile.delete() }

            val seedColor = extractAccentSeedColor(decodedBitmap)
            prefs.edit()
                .putString(KEY_CUSTOM_BG_PATH, outFile.absolutePath)
                .putLong(KEY_CUSTOM_BG_VERSION, version)
                .putInt(KEY_CUSTOM_BG_SEED, seedColor)
                .putString(KEY_THEME_MODE, ThemeMode.IMAGE.name)
                .apply()

            _settings.value = _settings.value.copy(
                themeMode = ThemeMode.IMAGE,
                customBackgroundImagePath = outFile.absolutePath,
                customBackgroundVersion = version,
                customBackgroundSeedColor = seedColor,
            )
            true
        } catch (_: Throwable) {
            false
        } finally {
            bitmap?.recycle()
            if (tempInput.exists()) {
                tempInput.delete()
            }
        }
    }

    private fun decodeScaledBitmap(sourceFile: File, maxDimension: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(sourceFile)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height)
                    if (longest > maxDimension && width > 0 && height > 0) {
                        val scale = maxDimension.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (width * scale).roundToInt().coerceAtLeast(1),
                            (height * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                }
            } catch (_: Throwable) {
                // Fall back to BitmapFactory below
            }
        }

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return null
        }

        var sampleSize = 1
        while (
            (boundsOptions.outWidth / sampleSize) > maxDimension ||
            (boundsOptions.outHeight / sampleSize) > maxDimension
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        return BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
    }

    fun clearCustomBackgroundImage() {
        appContext.filesDir.listFiles()
            ?.filter { it.name.startsWith(CUSTOM_BG_FILE_PREFIX) || it.name == CUSTOM_BG_LEGACY_FILE_NAME }
            ?.forEach { it.delete() }
        prefs.edit()
            .remove(KEY_CUSTOM_BG_PATH)
            .remove(KEY_CUSTOM_BG_VERSION)
            .remove(KEY_CUSTOM_BG_SEED)
            .apply()
        _settings.value = _settings.value.copy(
            customBackgroundImagePath = "",
            customBackgroundVersion = 0L,
            customBackgroundSeedColor = null,
        )
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _settings.value = _settings.value.copy(dynamicColor = enabled)
    }

    fun setManualPrimaryColor(colorArgb: Int?) {
        val editor = prefs.edit()
        if (colorArgb == null) {
            editor.remove(KEY_MANUAL_PRIMARY_COLOR)
        } else {
            editor.putInt(KEY_MANUAL_PRIMARY_COLOR, colorArgb)
        }
        editor.apply()
        _settings.value = _settings.value.copy(manualPrimaryColorArgb = colorArgb)
    }

    fun setFluentDesign(mode: ThemeMode, enabled: Boolean) {
        prefs.edit().putBoolean(fluentKeyFor(mode), enabled).apply()
        val updated = _settings.value.fluentByTheme.toMutableMap().apply {
            put(mode, enabled)
        }
        _settings.value = _settings.value.copy(fluentByTheme = updated)
    }

    fun setDefaultMinStock(value: Long) {
        val clamped = value.coerceIn(0L, 1_000_000L)
        prefs.edit().putLong(KEY_DEFAULT_MIN_STOCK, clamped).apply()
        _settings.value = _settings.value.copy(defaultMinStock = clamped)
    }

    fun setShowLowStockAlerts(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LOW_STOCK_ALERTS, enabled).apply()
        _settings.value = _settings.value.copy(showLowStockAlerts = enabled)
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONFIRM_BEFORE_DELETE, enabled).apply()
        _settings.value = _settings.value.copy(confirmBeforeDelete = enabled)
    }

    fun setUseSackUnit(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_SACK_UNIT, enabled).apply()
        _settings.value = _settings.value.copy(useSackUnit = enabled)
    }

    fun setSackWeightKg(weightKg: Int) {
        val clamped = weightKg.coerceIn(1, 500)
        prefs.edit().putInt(KEY_SACK_WEIGHT_KG, clamped).apply()
        _settings.value = _settings.value.copy(sackWeightKg = clamped)
    }

    fun updateProfile(
        ownerName: String,
        businessName: String,
        businessRole: String,
        phoneNumber: String,
        businessAddress: String,
    ) {
        val cleanOwner = ownerName.trim()
        val cleanBusiness = businessName.trim()
        val cleanRole = businessRole.trim().ifBlank { "Pemilik Usaha" }
        val cleanPhone = phoneNumber.trim()
        val cleanAddress = businessAddress.trim()
        prefs.edit()
            .putString(KEY_OWNER_NAME, cleanOwner)
            .putString(KEY_BUSINESS_NAME, cleanBusiness)
            .putString(KEY_BUSINESS_ROLE, cleanRole)
            .putString(KEY_PHONE_NUMBER, cleanPhone)
            .putString(KEY_BUSINESS_ADDRESS, cleanAddress)
            .apply()
        _settings.value = _settings.value.copy(
            ownerName = cleanOwner,
            businessName = cleanBusiness,
            businessRole = cleanRole,
            phoneNumber = cleanPhone,
            businessAddress = cleanAddress,
        )
    }

    suspend fun saveCustomProfileImage(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val tempInput = File(appContext.cacheDir, "picked_profile_avatar_${System.currentTimeMillis()}.tmp")
        var bitmap: Bitmap? = null
        try {
            val resolver = appContext.contentResolver
            val copied = (
                resolver.openInputStream(uri)
                    ?: resolver.openAssetFileDescriptor(uri, "r")?.createInputStream()
                )?.use { input ->
                    FileOutputStream(tempInput).use { output ->
                        input.copyTo(output)
                    }
                    true
                } ?: false

            if (!copied || !tempInput.exists() || tempInput.length() <= 0L) {
                return@withContext false
            }

            val maxDimension = 768
            bitmap = decodeScaledBitmap(tempInput, maxDimension) ?: return@withContext false
            val decodedBitmap = bitmap

            val version = System.currentTimeMillis()
            val outFile = File(appContext.filesDir, "${CUSTOM_PROFILE_FILE_PREFIX}$version.jpg")
            val tempOut = File(appContext.filesDir, "${CUSTOM_PROFILE_FILE_PREFIX}$version.jpg.tmp")
            FileOutputStream(tempOut).use { out ->
                val compressed = decodedBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                if (!compressed) return@withContext false
            }
            if (!tempOut.renameTo(outFile)) {
                tempOut.copyTo(outFile, overwrite = true)
                tempOut.delete()
            }

            appContext.filesDir.listFiles()
                ?.filter { file ->
                    file.name.startsWith(CUSTOM_PROFILE_FILE_PREFIX) && file.name != outFile.name
                }
                ?.forEach { oldFile -> oldFile.delete() }

            prefs.edit()
                .putString(KEY_CUSTOM_PROFILE_IMAGE_PATH, outFile.absolutePath)
                .putLong(KEY_CUSTOM_PROFILE_IMAGE_VERSION, version)
                .apply()

            _settings.value = _settings.value.copy(
                customProfileImagePath = outFile.absolutePath,
                customProfileImageVersion = version,
            )
            true
        } catch (_: Throwable) {
            false
        } finally {
            bitmap?.recycle()
            if (tempInput.exists()) {
                tempInput.delete()
            }
        }
    }

    fun clearCustomProfileImage() {
        appContext.filesDir.listFiles()
            ?.filter { it.name.startsWith(CUSTOM_PROFILE_FILE_PREFIX) }
            ?.forEach { it.delete() }
        prefs.edit()
            .remove(KEY_CUSTOM_PROFILE_IMAGE_PATH)
            .remove(KEY_CUSTOM_PROFILE_IMAGE_VERSION)
            .apply()
        _settings.value = _settings.value.copy(
            customProfileImagePath = "",
            customProfileImageVersion = 0L,
        )
    }

    private fun extractSeedFromFile(file: File): Int? {
        var sample: Bitmap? = null
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
            sample = BitmapFactory.decodeFile(file.absolutePath, opts)
            sample?.let(::extractAccentSeedColor)
        } catch (_: Throwable) {
            null
        } finally {
            sample?.recycle()
        }
    }

    private fun extractAccentSeedColor(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return DEFAULT_CUSTOM_ACCENT_SEED

        val stepX = max(1, width / 24)
        val stepY = max(1, height / 24)
        val binWeight = FloatArray(24)
        val binHueSin = DoubleArray(24)
        val binHueCos = DoubleArray(24)
        val binSat = DoubleArray(24)
        val hsv = FloatArray(3)
        var totalChromaticWeight = 0f

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) >= 128) {
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val h = hsv[0]
                    val s = hsv[1]
                    val v = hsv[2]
                    if (s >= 0.16f && v >= 0.14f) {
                        val lightnessScore = 1f - kotlin.math.abs(v - 0.62f)
                        val weight = s * s * lightnessScore.coerceAtLeast(0.25f)
                        val bin = (h / 15f).toInt().coerceIn(0, 23)
                        val rad = Math.toRadians(h.toDouble())
                        binWeight[bin] += weight
                        binHueSin[bin] += kotlin.math.sin(rad) * weight
                        binHueCos[bin] += kotlin.math.cos(rad) * weight
                        binSat[bin] += s * weight
                        totalChromaticWeight += weight
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (totalChromaticWeight < 0.05f) {
            return DEFAULT_CUSTOM_ACCENT_SEED
        }

        var bestBin = 0
        for (i in 1 until 24) {
            if (binWeight[i] > binWeight[bestBin]) {
                bestBin = i
            }
        }
        val w = binWeight[bestBin].coerceAtLeast(1e-5f)
        val avgRad = kotlin.math.atan2(binHueSin[bestBin] / w, binHueCos[bestBin] / w)
        var avgHue = Math.toDegrees(avgRad).toFloat()
        if (avgHue < 0f) avgHue += 360f
        val avgSat = (binSat[bestBin] / w).toFloat().coerceIn(0.45f, 0.80f)
        return android.graphics.Color.HSVToColor(floatArrayOf(avgHue, avgSat, 0.85f))
    }

    private companion object {
        const val PREFS_NAME = "stokku_settings_prefs"
        const val CUSTOM_BG_LEGACY_FILE_NAME = "custom_theme_bg.jpg"
        const val CUSTOM_BG_FILE_PREFIX = "custom_theme_bg_"
        const val CUSTOM_PROFILE_FILE_PREFIX = "custom_profile_avatar_"
        const val DEFAULT_CUSTOM_ACCENT_SEED = 0xFFD6D8DE.toInt()
        const val KEY_THEME_MODE = "theme_mode_v3"
        const val KEY_GRADIENT_PRESET = "theme_gradient_preset"
        const val KEY_IMAGE_PRESET = "theme_image_preset"
        const val KEY_CUSTOM_BG_PATH = "theme_custom_bg_path"
        const val KEY_CUSTOM_BG_VERSION = "theme_custom_bg_version"
        const val KEY_CUSTOM_BG_SEED = "theme_custom_bg_seed"
        const val KEY_MANUAL_PRIMARY_COLOR = "theme_manual_primary_color"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_DEFAULT_MIN_STOCK = "default_min_stock"
        const val KEY_SHOW_LOW_STOCK_ALERTS = "show_low_stock_alerts"
        const val KEY_CONFIRM_BEFORE_DELETE = "confirm_before_delete"
        const val KEY_USE_SACK_UNIT = "use_sack_unit"
        const val KEY_SACK_WEIGHT_KG = "sack_weight_kg_v2"
        const val KEY_OWNER_NAME = "profile_owner_name"
        const val KEY_BUSINESS_NAME = "profile_business_name"
        const val KEY_BUSINESS_ROLE = "profile_business_role"
        const val KEY_PHONE_NUMBER = "profile_phone_number"
        const val KEY_BUSINESS_ADDRESS = "profile_business_address"
        const val KEY_CUSTOM_PROFILE_IMAGE_PATH = "profile_custom_avatar_path"
        const val KEY_CUSTOM_PROFILE_IMAGE_VERSION = "profile_custom_avatar_version"
        const val KEY_FLUENT_PREFIX = "theme_fluent_design_"

        fun fluentKeyFor(mode: ThemeMode): String = "$KEY_FLUENT_PREFIX${mode.name}"
    }
}

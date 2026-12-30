package com.example.ui.theme

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppSettings
import com.example.data.GradientPreset
import com.example.data.ImageBackgroundPreset
import com.example.data.ThemeMode
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeSourceSelection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File

private val DarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkOnForestPrimary,
    primaryContainer = DarkForestContainer,
    onPrimaryContainer = DarkOnForestContainer,
    secondary = DarkAmberSecondary,
    onSecondary = DarkOnAmberSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = DarkOnAmberContainer,
    tertiary = DarkOliveTertiary,
    onTertiary = DarkOnOliveTertiary,
    tertiaryContainer = DarkOliveContainer,
    onTertiaryContainer = DarkOnOliveContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkAlertRed,
    onError = DarkOnAlertRed,
    errorContainer = DarkAlertRedContainer,
    onErrorContainer = DarkOnAlertRedContainer,
)

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = OnForestPrimary,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = OnSagePrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = OnTerracottaSecondary,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = OliveBronzeTertiary,
    onTertiary = OnOliveBronzeTertiary,
    tertiaryContainer = SandGoldTertiaryContainer,
    onTertiaryContainer = OnSandGoldTertiaryContainer,
    background = WarmBackground,
    onBackground = InkOnSurface,
    surface = WarmSurface,
    onSurface = InkOnSurface,
    surfaceVariant = WarmSurfaceContainer,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLow = WarmSurfaceContainerLow,
    surfaceContainer = WarmSurfaceContainer,
    surfaceContainerHigh = WarmSurfaceContainerHigh,
    outline = WarmOutline,
    outlineVariant = SoftOutlineVariant,
    error = AlertRed,
    onError = OnAlertRed,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer,
)

val StokKuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalInsideOverlayWindow = staticCompositionLocalOf { false }

@Composable
fun glassBorder(selected: Boolean = false): BorderStroke {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        isLight -> Color.White.copy(alpha = 0.80f)
        else -> Color.White.copy(alpha = 0.28f)
    }
    return BorderStroke(width = if (selected) 1.5.dp else 1.dp, color = borderColor)
}

@Composable
fun fluentCardBorder(selected: Boolean = false): BorderStroke = glassBorder(selected = selected)

@Composable
fun fluentDialogBorder(): BorderStroke {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val borderColor = if (isLight) {
        Color.Black.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    return BorderStroke(width = 1.dp, color = borderColor)
}

@Composable
fun fluentSheetBorder(): BorderStroke {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val borderColor = if (isLight) {
        Color.Black.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }
    return BorderStroke(width = 1.dp, color = borderColor)
}

@Composable
fun fluentCornerShape(
    defaultRadius: Dp,
    fluentRadius: Dp = 8.dp,
): RoundedCornerShape = RoundedCornerShape(defaultRadius)

@Composable
fun fluentCardShape(
    defaultRadius: Dp = 18.dp,
    fluentRadius: Dp = 8.dp,
): RoundedCornerShape = RoundedCornerShape(defaultRadius)

@Composable
fun fluentControlShape(
    defaultRadius: Dp = 12.dp,
    fluentRadius: Dp = 6.dp,
): RoundedCornerShape = RoundedCornerShape(defaultRadius)

@Composable
fun fluentDialogShape(defaultRadius: Dp = 24.dp): Shape = RoundedCornerShape(defaultRadius)

@Composable
fun fluentSheetShape(defaultTopRadius: Dp = 24.dp): Shape =
    RoundedCornerShape(topStart = defaultTopRadius, topEnd = defaultTopRadius)

@Composable
fun fluentCardContainerColor(baseColor: Color): Color {
    return baseColor.copy(alpha = (baseColor.alpha * 0.74f).coerceIn(0.28f, 0.44f))
}

@Composable
fun fluentDialogContainerColor(baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh): Color =
    baseColor.copy(alpha = 0.90f)

@Composable
fun fluentSheetContainerColor(baseColor: Color = MaterialTheme.colorScheme.surfaceContainerLow): Color =
    baseColor.copy(alpha = 0.90f)

@Composable
fun fluentCardElevation(defaultElevation: Dp = 0.dp): Dp = 0.dp

@Composable
fun fluentDialogElevation(defaultElevation: Dp = 6.dp): Dp = 0.dp

@Composable
fun Modifier.glassBlur(
    shape: Shape = fluentCardShape(),
    blurRadius: Dp = 24.dp,
    tintColor: Color? = null,
    border: BorderStroke? = null,
): Modifier {
    val hazeState = if (LocalInsideOverlayWindow.current) null else LocalHazeState.current
    val backdropBg = MaterialTheme.colorScheme.background
    val isLight = backdropBg.luminance() > 0.5f
    val fallbackTint = tintColor ?: MaterialTheme.colorScheme.surfaceContainerLow.copy(
        alpha = if (isLight) 0.54f else 0.48f,
    )
    val clipped = this.clip(shape)
    val blurred = if (hazeState != null) {
        val style = remember(blurRadius, backdropBg, fallbackTint) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(blurRadius)
                noiseFactor(0.08f)
                backgroundColor(backdropBg)
                fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
            }
        }
        clipped.hazeBlur(
            input = HazeInput.Sources(
                state = hazeState,
                selection = HazeSourceSelection.All,
            ),
            style = style,
        )
    } else {
        clipped
    }
    val tinted = if (tintColor != null) {
        blurred.background(color = tintColor, shape = shape)
    } else {
        blurred
    }
    return if (border != null) {
        tinted.border(border = border, shape = shape)
    } else {
        tinted
    }
}

@Composable
fun Modifier.glassBox(
    shape: Shape = fluentControlShape(),
    tintColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    border: BorderStroke? = glassBorder(),
    blurRadius: Dp = 22.dp,
): Modifier = this.glassBlur(
    shape = shape,
    blurRadius = blurRadius,
    tintColor = tintColor,
    border = border,
)

@Composable
fun glassTextFieldColors(
    containerAlpha: Float = 0.34f,
): TextFieldColors {
    val focusedContainer = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = (containerAlpha + 0.12f).coerceAtMost(0.64f))
    val unfocusedContainer = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = containerAlpha)
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = focusedContainer,
        unfocusedContainerColor = unfocusedContainer,
        disabledContainerColor = unfocusedContainer.copy(alpha = containerAlpha * 0.7f),
        errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f),
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun Modifier.clearOnPress(
    value: String,
    enabled: Boolean = true,
    onClear: () -> Unit,
): Modifier {
    val currentValue by rememberUpdatedState(value)
    val currentOnClear by rememberUpdatedState(onClear)
    var wasFocused by remember { mutableStateOf(false) }

    return this
        .onFocusChanged { focusState ->
            if (enabled && focusState.isFocused && !wasFocused && currentValue.isNotEmpty()) {
                currentOnClear()
            }
            wasFocused = focusState.isFocused
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                if (up != null && currentValue.isNotEmpty()) {
                    val distance = (up.position - down.position).getDistance()
                    if (distance <= viewConfiguration.touchSlop) {
                        currentOnClear()
                    }
                }
            }
        }
}

@Composable
fun Modifier.fluentSurfaceBorder(
    shape: Shape,
    selected: Boolean = false,
): Modifier {
    val border = fluentCardBorder(selected = selected)
    return this
        .glassBlur(shape = shape, blurRadius = 22.dp)
        .border(border = border, shape = shape)
}

@Composable
fun Modifier.fluentDialogBorderModifier(
    shape: Shape = fluentDialogShape(),
): Modifier {
    val border = fluentDialogBorder()
    return this.border(border = border, shape = shape)
}

@Composable
fun Modifier.fluentSheetBorderModifier(
    shape: Shape = fluentSheetShape(),
): Modifier {
    val border = fluentSheetBorder()
    return this.border(border = border, shape = shape)
}

@Composable
fun fluentHairlineDividerColor(): Color {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f)
}

@Composable
fun StokKuTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    gradientPreset: GradientPreset = GradientPreset.EMERALD_PINE,
    imagePreset: ImageBackgroundPreset = ImageBackgroundPreset.OCEAN_AMBER,
    customBackgroundSeedColor: Int? = null,
    manualPrimaryColorArgb: Int? = null,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseColorScheme = when (themeMode) {
        ThemeMode.LIGHT -> {
            val base = if (useDynamic) {
                dynamicLightColorScheme(context).copy(
                    background = WarmBackground,
                    surface = WarmSurface,
                    onBackground = InkOnSurface,
                    onSurface = InkOnSurface,
                    onSurfaceVariant = MutedOnSurfaceVariant,
                )
            } else {
                LightColorScheme
            }
            base.copy(
                outlineVariant = Color.Black.copy(alpha = 0.12f),
                surfaceContainerLow = Color.White.copy(alpha = 0.48f),
                surfaceContainer = base.surfaceContainer.copy(alpha = 0.56f),
                surfaceContainerHigh = base.surfaceContainerHigh.copy(alpha = 0.66f),
                surfaceVariant = base.surfaceVariant.copy(alpha = 0.52f),
            )
        }

        ThemeMode.DARK -> {
            val base = if (useDynamic) {
                dynamicDarkColorScheme(context).copy(
                    background = DarkBackground,
                    surface = DarkSurface,
                    onBackground = DarkOnSurface,
                    onSurface = DarkOnSurface,
                    onSurfaceVariant = DarkOnSurfaceVariant,
                )
            } else {
                DarkColorScheme
            }
            base.copy(
                outlineVariant = Color.White.copy(alpha = 0.18f),
                surfaceContainerLow = base.surfaceContainerLow.copy(alpha = 0.46f),
                surfaceContainer = base.surfaceContainer.copy(alpha = 0.54f),
                surfaceContainerHigh = base.surfaceContainerHigh.copy(alpha = 0.64f),
                surfaceVariant = base.surfaceVariant.copy(alpha = 0.50f),
            )
        }

        ThemeMode.GRADIENT -> when (gradientPreset) {
            GradientPreset.EMERALD_PINE -> DarkColorScheme.copy(
                primary = DarkForestPrimary,
                onPrimary = DarkOnForestPrimary,
                primaryContainer = DarkForestContainer,
                onPrimaryContainer = DarkOnForestContainer,
                background = Color(0xFF0C1F16),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF13221B),
                onSurface = Color(0xFFFFFFFF),
                onSurfaceVariant = Color(0xFFEAECE4),
                surfaceContainerLow = Color(0xFF121F18).copy(alpha = 0.42f),
                surfaceContainer = Color(0xFF192921).copy(alpha = 0.50f),
                surfaceContainerHigh = Color(0xFF22352B).copy(alpha = 0.60f),
                surfaceVariant = Color(0xFF192921).copy(alpha = 0.48f),
                outline = Color(0xFFA6ABA0),
                outlineVariant = Color.White.copy(alpha = 0.20f),
            )

            GradientPreset.OCEAN_INDIGO -> DarkColorScheme.copy(
                primary = Color(0xFF8FD6FF),
                onPrimary = Color(0xFF00263B),
                primaryContainer = Color(0xFF174463),
                onPrimaryContainer = Color(0xFFD7F0FF),
                secondary = Color(0xFFFFC196),
                onSecondary = Color(0xFF471F00),
                secondaryContainer = Color(0xFF5F3315),
                onSecondaryContainer = Color(0xFFFFE4D1),
                tertiary = Color(0xFFE6C58E),
                onTertiary = Color(0xFF2D1E04),
                tertiaryContainer = Color(0xFF483821),
                onTertiaryContainer = Color(0xFFFCE6C2),
                background = Color(0xFF0A1424),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF111D2D),
                onSurface = Color(0xFFFFFFFF),
                onSurfaceVariant = Color(0xFFE0EBF6),
                surfaceContainerLow = Color(0xFF101B2A).copy(alpha = 0.42f),
                surfaceContainer = Color(0xFF162436).copy(alpha = 0.50f),
                surfaceContainerHigh = Color(0xFF1E2F45).copy(alpha = 0.60f),
                surfaceVariant = Color(0xFF162436).copy(alpha = 0.48f),
                outline = Color(0xFF99ACC2),
                outlineVariant = Color.White.copy(alpha = 0.20f),
            )

            GradientPreset.WARM_SUNSET -> DarkColorScheme.copy(
                primary = Color(0xFFFFB98F),
                onPrimary = Color(0xFF451900),
                primaryContainer = Color(0xFF5E2D21),
                onPrimaryContainer = Color(0xFFFFE1D0),
                secondary = Color(0xFFFFCF86),
                onSecondary = Color(0xFF3E2200),
                secondaryContainer = Color(0xFF593613),
                onSecondaryContainer = Color(0xFFFFE7C4),
                tertiary = Color(0xFFE6C58E),
                onTertiary = Color(0xFF2D1E04),
                tertiaryContainer = Color(0xFF4E391A),
                onTertiaryContainer = Color(0xFFFCE8C7),
                background = Color(0xFF1C101B),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF23161B),
                onSurface = Color(0xFFFFFFFF),
                onSurfaceVariant = Color(0xFFF3E4E0),
                surfaceContainerLow = Color(0xFF22161A).copy(alpha = 0.42f),
                surfaceContainer = Color(0xFF2C1D22).copy(alpha = 0.50f),
                surfaceContainerHigh = Color(0xFF36242A).copy(alpha = 0.60f),
                surfaceVariant = Color(0xFF2C1D22).copy(alpha = 0.48f),
                outline = Color(0xFFBBA4A1),
                outlineVariant = Color.White.copy(alpha = 0.20f),
            )
        }

        ThemeMode.IMAGE -> if (customBackgroundSeedColor != null) {
            customImageColorScheme(seedArgb = customBackgroundSeedColor)
        } else {
            when (imagePreset) {
                ImageBackgroundPreset.OCEAN_AMBER -> DarkColorScheme.copy(
                    primary = DarkForestPrimary,
                    onPrimary = DarkOnForestPrimary,
                    primaryContainer = DarkForestContainer,
                    onPrimaryContainer = DarkOnForestContainer,
                    secondary = Color(0xFFF5AD5C),
                    onSecondary = Color(0xFF3A1D00),
                    secondaryContainer = Color(0xFF4A2E14),
                    onSecondaryContainer = Color(0xFFFFDFC0),
                    tertiary = Color(0xFF6DD6EE),
                    onTertiary = Color(0xFF002A36),
                    tertiaryContainer = Color(0xFF153D4D),
                    onTertiaryContainer = Color(0xFFCFF4FF),
                    background = Color(0xFF091423),
                    onBackground = Color(0xFFFFFFFF),
                    surface = Color(0xFF101C2E),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFE2EBF4),
                    surfaceContainerLow = Color(0xFF0F1B2C).copy(alpha = 0.38f),
                    surfaceContainer = Color(0xFF16253A).copy(alpha = 0.46f),
                    surfaceContainerHigh = Color(0xFF1F324D).copy(alpha = 0.56f),
                    surfaceVariant = Color(0xFF16253A).copy(alpha = 0.46f),
                    outline = Color(0xFF94A7BE),
                    outlineVariant = Color.White.copy(alpha = 0.22f),
                )

                ImageBackgroundPreset.DEEP_OCEAN -> DarkColorScheme.copy(
                    primary = Color(0xFF73C2FF),
                    onPrimary = Color(0xFF03233A),
                    primaryContainer = Color(0xFF143C5E),
                    onPrimaryContainer = Color(0xFFD6EEFF),
                    secondary = Color(0xFF9AD8FF),
                    onSecondary = Color(0xFF04263B),
                    secondaryContainer = Color(0xFF1C3A52),
                    onSecondaryContainer = Color(0xFFDCF2FF),
                    tertiary = Color(0xFFB3C7DF),
                    onTertiary = Color(0xFF182536),
                    tertiaryContainer = Color(0xFF23364B),
                    onTertiaryContainer = Color(0xFFE2ECF8),
                    background = Color(0xFF07131F),
                    onBackground = Color(0xFFFFFFFF),
                    surface = Color(0xFF0E1D2D),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFE0ECF6),
                    surfaceContainerLow = Color(0xFF0C1A29).copy(alpha = 0.38f),
                    surfaceContainer = Color(0xFF122438).copy(alpha = 0.46f),
                    surfaceContainerHigh = Color(0xFF1A314A).copy(alpha = 0.56f),
                    surfaceVariant = Color(0xFF122438).copy(alpha = 0.46f),
                    outline = Color(0xFF8FA7BE),
                    outlineVariant = Color.White.copy(alpha = 0.22f),
                )

                ImageBackgroundPreset.SILK_BLOOM -> DarkColorScheme.copy(
                    primary = Color(0xFFFFB87A),
                    onPrimary = Color(0xFF3E1A00),
                    primaryContainer = Color(0xFF5D2D19),
                    onPrimaryContainer = Color(0xFFFFE1CA),
                    secondary = Color(0xFF8FBFFF),
                    onSecondary = Color(0xFF092544),
                    secondaryContainer = Color(0xFF1D3856),
                    onSecondaryContainer = Color(0xFFDCEBFF),
                    tertiary = Color(0xFFF4929A),
                    onTertiary = Color(0xFF420D16),
                    tertiaryContainer = Color(0xFF591F29),
                    onTertiaryContainer = Color(0xFFFFDADE),
                    background = Color(0xFF11161F),
                    onBackground = Color(0xFFFFFFFF),
                    surface = Color(0xFF191F2B),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFECE6E6),
                    surfaceContainerLow = Color(0xFF171D28).copy(alpha = 0.38f),
                    surfaceContainer = Color(0xFF212836).copy(alpha = 0.46f),
                    surfaceContainerHigh = Color(0xFF2C3445).copy(alpha = 0.56f),
                    surfaceVariant = Color(0xFF212836).copy(alpha = 0.46f),
                    outline = Color(0xFFA7ACB8),
                    outlineVariant = Color.White.copy(alpha = 0.22f),
                )

                ImageBackgroundPreset.PRISM_WAVE -> DarkColorScheme.copy(
                    primary = Color(0xFF6CE0FF),
                    onPrimary = Color(0xFF002838),
                    primaryContainer = Color(0xFF13455C),
                    onPrimaryContainer = Color(0xFFD2F5FF),
                    secondary = Color(0xFFFFD166),
                    onSecondary = Color(0xFF382300),
                    secondaryContainer = Color(0xFF4E3911),
                    onSecondaryContainer = Color(0xFFFFECC2),
                    tertiary = Color(0xFFFF9885),
                    onTertiary = Color(0xFF41120A),
                    tertiaryContainer = Color(0xFF5C241B),
                    onTertiaryContainer = Color(0xFFFFDFD9),
                    background = Color(0xFF0D1426),
                    onBackground = Color(0xFFFFFFFF),
                    surface = Color(0xFF141D33),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFE5EAF6),
                    surfaceContainerLow = Color(0xFF121B30).copy(alpha = 0.38f),
                    surfaceContainer = Color(0xFF1A2540).copy(alpha = 0.46f),
                    surfaceContainerHigh = Color(0xFF243252).copy(alpha = 0.56f),
                    surfaceVariant = Color(0xFF1A2540).copy(alpha = 0.46f),
                    outline = Color(0xFF99A5C2),
                    outlineVariant = Color.White.copy(alpha = 0.22f),
                )

                ImageBackgroundPreset.GLASS_BLOCKS -> DarkColorScheme.copy(
                    primary = Color(0xFFFFB26B),
                    onPrimary = Color(0xFF3C1900),
                    primaryContainer = Color(0xFF5D3113),
                    onPrimaryContainer = Color(0xFFFFE2C7),
                    secondary = Color(0xFF7AD8FF),
                    onSecondary = Color(0xFF002638),
                    secondaryContainer = Color(0xFF163D52),
                    onSecondaryContainer = Color(0xFFD4F2FF),
                    tertiary = Color(0xFFFFDC7A),
                    onTertiary = Color(0xFF382700),
                    tertiaryContainer = Color(0xFF4F3B12),
                    onTertiaryContainer = Color(0xFFFFF0C7),
                    background = Color(0xFF101824),
                    onBackground = Color(0xFFFFFFFF),
                    surface = Color(0xFF182231),
                    onSurface = Color(0xFFFFFFFF),
                    onSurfaceVariant = Color(0xFFE8ECF2),
                    surfaceContainerLow = Color(0xFF16202E).copy(alpha = 0.38f),
                    surfaceContainer = Color(0xFF1E2B3D).copy(alpha = 0.46f),
                    surfaceContainerHigh = Color(0xFF28374D).copy(alpha = 0.56f),
                    surfaceVariant = Color(0xFF1E2B3D).copy(alpha = 0.46f),
                    outline = Color(0xFF9CA8B8),
                    outlineVariant = Color.White.copy(alpha = 0.22f),
                )
            }
        }
    }

    val colorScheme = if (manualPrimaryColorArgb != null) {
        applyManualPrimaryColor(
            base = baseColorScheme,
            seedArgb = manualPrimaryColorArgb,
            isLightTheme = themeMode == ThemeMode.LIGHT,
        )
    } else {
        baseColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StokKuShapes,
        content = content,
    )
}

fun gradientColorsFor(preset: GradientPreset): List<Color> = when (preset) {
    GradientPreset.EMERALD_PINE -> listOf(
        Color(0xFF0C1F16),
        Color(0xFF1A3A2B),
        Color(0xFF332D1E),
        Color(0xFF0D1712),
    )

    GradientPreset.OCEAN_INDIGO -> listOf(
        Color(0xFF0A1424),
        Color(0xFF12364F),
        Color(0xFF1D2948),
        Color(0xFF0D131F),
    )

    GradientPreset.WARM_SUNSET -> listOf(
        Color(0xFF1C101B),
        Color(0xFF42211D),
        Color(0xFF2B2228),
        Color(0xFF141115),
    )
}

fun gradientGlowColorFor(preset: GradientPreset): Color = when (preset) {
    GradientPreset.EMERALD_PINE -> Color(0xFF2E7A58)
    GradientPreset.OCEAN_INDIGO -> Color(0xFF4BA3D9)
    GradientPreset.WARM_SUNSET -> Color(0xFFE08B55)
}

@DrawableRes
fun imageDrawableFor(preset: ImageBackgroundPreset): Int = when (preset) {
    ImageBackgroundPreset.OCEAN_AMBER -> R.drawable.img_theme_bg
    ImageBackgroundPreset.DEEP_OCEAN -> R.drawable.img_theme_bg_ocean
    ImageBackgroundPreset.SILK_BLOOM -> R.drawable.img_theme_bg_silk
    ImageBackgroundPreset.PRISM_WAVE -> R.drawable.img_theme_bg_prism
    ImageBackgroundPreset.GLASS_BLOCKS -> R.drawable.img_theme_bg_glass
}

fun resolveManualPrimaryPair(
    seedArgb: Int,
    isLightTheme: Boolean,
): Pair<Color, Color> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedArgb, hsv)
    val hue = hsv[0]
    val r = android.graphics.Color.red(seedArgb) / 255f
    val g = android.graphics.Color.green(seedArgb) / 255f
    val b = android.graphics.Color.blue(seedArgb) / 255f
    val maxC = maxOf(r, g, b)
    val minC = minOf(r, g, b)
    val hslL = (maxC + minC) / 2f
    val delta = maxC - minC
    val hslS = if (delta == 0f) 0f else (delta / (1f - kotlin.math.abs(2f * hslL - 1f))).coerceIn(0f, 1f)
    val rawColor = Color(seedArgb)

    val primary = if (isLightTheme) {
        if (rawColor.luminance() <= 0.24f) {
            rawColor
        } else {
            val maxL = when {
                hue in 42f..185f -> 0.34f
                hslS < 0.14f -> 0.36f
                else -> 0.42f
            }
            Color.hsl(hue, hslS, minOf(hslL, maxL).coerceAtLeast(0.24f))
        }
    } else {
        if (rawColor.luminance() >= 0.22f) {
            rawColor
        } else {
            val minL = if (hue in 210f..280f) 0.72f else 0.64f
            Color.hsl(hue, hslS.coerceAtMost(0.85f), maxOf(hslL, minL))
        }
    }

    val onPrimary = if (primary.luminance() >= 0.22f) {
        if (hslS < 0.14f) Color(0xFF141619) else Color.hsl(hue, (hslS * 0.55f).coerceAtMost(0.50f), 0.10f)
    } else {
        Color.White
    }
    return primary to onPrimary
}

private fun applyManualPrimaryColor(
    base: ColorScheme,
    seedArgb: Int,
    isLightTheme: Boolean,
): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedArgb, hsv)
    val hue = hsv[0]
    val r = android.graphics.Color.red(seedArgb) / 255f
    val g = android.graphics.Color.green(seedArgb) / 255f
    val b = android.graphics.Color.blue(seedArgb) / 255f
    val maxC = maxOf(r, g, b)
    val minC = minOf(r, g, b)
    val hslL = (maxC + minC) / 2f
    val delta = maxC - minC
    val hslS = if (delta == 0f) 0f else (delta / (1f - kotlin.math.abs(2f * hslL - 1f))).coerceIn(0f, 1f)

    val (primary, onPrimary) = resolveManualPrimaryPair(seedArgb, isLightTheme)
    val primaryContainer = if (isLightTheme) {
        if (hslS < 0.14f) Color(0xFFE4E6EA) else Color.hsl(hue, (hslS * 0.65f).coerceAtMost(0.62f), 0.89f)
    } else {
        if (hslS < 0.14f) Color(0xFF34383E) else Color.hsl(hue, (hslS * 0.60f).coerceAtMost(0.55f), 0.24f)
    }
    val onPrimaryContainer = if (isLightTheme) {
        if (hslS < 0.14f) Color(0xFF17191C) else Color.hsl(hue, (hslS * 0.75f).coerceAtMost(0.65f), 0.14f)
    } else {
        if (hslS < 0.14f) Color(0xFFF0F2F5) else Color.hsl(hue, (hslS * 0.70f).coerceAtMost(0.68f), 0.91f)
    }

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
    )
}

private fun customImageColorScheme(
    seedArgb: Int,
): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedArgb, hsv)
    val hue = hsv[0]
    val rawSat = hsv[1]
    if (rawSat < 0.15f) {
        return DarkColorScheme.copy(
            primary = Color(0xFFD6D8DE),
            onPrimary = Color(0xFF17191C),
            primaryContainer = Color(0xFF363A40),
            onPrimaryContainer = Color(0xFFF0F1F4),
            secondary = Color(0xFFD5BFA3),
            onSecondary = Color(0xFF2C2011),
            secondaryContainer = Color(0xFF473A2C),
            onSecondaryContainer = Color(0xFFF2E4D2),
            tertiary = Color(0xFFAAB4C0),
            onTertiary = Color(0xFF192028),
            tertiaryContainer = Color(0xFF2E343B),
            onTertiaryContainer = Color(0xFFE6E9ED),
            background = Color(0xFF101214),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF171A1D),
            onSurface = Color(0xFFFFFFFF),
            onSurfaceVariant = Color(0xFFE4E6E8),
            surfaceContainerLow = Color(0xFF16191C).copy(alpha = 0.38f),
            surfaceContainer = Color(0xFF1E2226).copy(alpha = 0.46f),
            surfaceContainerHigh = Color(0xFF282D32).copy(alpha = 0.56f),
            surfaceVariant = Color(0xFF1E2226).copy(alpha = 0.46f),
            outline = Color(0xFFA0A5AC),
            outlineVariant = Color.White.copy(alpha = 0.22f),
        )
    }

    val sat = rawSat.coerceIn(0.46f, 0.78f)
    val primaryLightness = if (hue in 205f..295f) 0.78f else 0.74f
    val primary = Color.hsl(hue, sat, primaryLightness)
    val candidateOnPrimary = Color.hsl(hue, (sat * 0.65f).coerceAtMost(0.55f), 0.12f)
    val contrastRatio = (primary.luminance() + 0.05f) / (candidateOnPrimary.luminance() + 0.05f)
    val onPrimary = if (contrastRatio >= 7f) {
        candidateOnPrimary
    } else {
        Color.hsl(hue, 0.35f, 0.07f)
    }
    val primaryContainer = Color.hsl(hue, (sat * 0.58f).coerceAtMost(0.50f), 0.25f)
    val onPrimaryContainer = Color.hsl(hue, (sat * 0.68f).coerceAtMost(0.65f), 0.90f)

    val secHue = (hue + 28f) % 360f
    val secSat = (sat * 0.68f).coerceIn(0.36f, 0.68f)
    val secondary = Color.hsl(secHue, secSat, 0.77f)
    val onSecondary = Color.hsl(secHue, 0.45f, 0.11f)
    val secondaryContainer = Color.hsl(secHue, (secSat * 0.65f), 0.24f)
    val onSecondaryContainer = Color.hsl(secHue, secSat, 0.90f)

    val terHue = (hue + 332f) % 360f
    val terSat = (sat * 0.55f).coerceIn(0.30f, 0.58f)
    val tertiary = Color.hsl(terHue, terSat, 0.76f)
    val onTertiary = Color.hsl(terHue, 0.42f, 0.11f)
    val tertiaryContainer = Color.hsl(terHue, (terSat * 0.65f), 0.23f)
    val onTertiaryContainer = Color.hsl(terHue, terSat, 0.90f)

    val surfaceHueSat = 0.18f
    return DarkColorScheme.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = Color.hsl(hue, surfaceHueSat, 0.06f),
        onBackground = Color(0xFFFFFFFF),
        surface = Color.hsl(hue, surfaceHueSat, 0.09f),
        onSurface = Color(0xFFFFFFFF),
        onSurfaceVariant = Color.hsl(hue, 0.14f, 0.90f),
        surfaceContainerLow = Color.hsl(hue, surfaceHueSat, 0.08f).copy(alpha = 0.38f),
        surfaceContainer = Color.hsl(hue, surfaceHueSat, 0.12f).copy(alpha = 0.46f),
        surfaceContainerHigh = Color.hsl(hue, surfaceHueSat, 0.16f).copy(alpha = 0.56f),
        surfaceVariant = Color.hsl(hue, surfaceHueSat, 0.12f).copy(alpha = 0.46f),
        outline = Color.hsl(hue, 0.14f, 0.65f),
        outlineVariant = Color.White.copy(alpha = 0.22f),
    )
}

@Composable
fun ThemeBackdropBox(
    settings: AppSettings,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val hazeState = rememberHazeState()

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            when (settings.themeMode) {
                ThemeMode.LIGHT -> {
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary
                    val tertiary = MaterialTheme.colorScheme.tertiary
                    val bgColor = MaterialTheme.colorScheme.background
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = bgColor)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.30f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.14f),
                                radius = size.minDimension * 0.52f,
                            ),
                            radius = size.minDimension * 0.52f,
                            center = Offset(size.width * 0.85f, size.height * 0.14f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.16f, size.height * 0.44f),
                                radius = size.minDimension * 0.46f,
                            ),
                            radius = size.minDimension * 0.46f,
                            center = Offset(size.width * 0.16f, size.height * 0.44f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tertiary.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.78f),
                                radius = size.minDimension * 0.48f,
                            ),
                            radius = size.minDimension * 0.48f,
                            center = Offset(size.width * 0.78f, size.height * 0.78f),
                        )
                    }
                }

                ThemeMode.DARK -> {
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary
                    val tertiary = MaterialTheme.colorScheme.tertiary
                    val bgColor = MaterialTheme.colorScheme.background
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = bgColor)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(size.width * 0.84f, size.height * 0.15f),
                                radius = size.minDimension * 0.48f,
                            ),
                            radius = size.minDimension * 0.48f,
                            center = Offset(size.width * 0.84f, size.height * 0.15f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.14f, size.height * 0.48f),
                                radius = size.minDimension * 0.42f,
                            ),
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.14f, size.height * 0.48f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tertiary.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.82f),
                                radius = size.minDimension * 0.45f,
                            ),
                            radius = size.minDimension * 0.45f,
                            center = Offset(size.width * 0.78f, size.height * 0.82f),
                        )
                    }
                }

                ThemeMode.GRADIENT -> {
                    val baseColors = gradientColorsFor(settings.gradientPreset)
                    val glowColor = gradientGlowColorFor(settings.gradientPreset)
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = baseColors,
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            ),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor.copy(alpha = 0.44f), Color.Transparent),
                                center = Offset(size.width * 0.82f, size.height * 0.18f),
                                radius = size.minDimension * 0.50f,
                            ),
                            radius = size.minDimension * 0.50f,
                            center = Offset(size.width * 0.82f, size.height * 0.18f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(secondary.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(size.width * 0.16f, size.height * 0.62f),
                                radius = size.minDimension * 0.44f,
                            ),
                            radius = size.minDimension * 0.44f,
                            center = Offset(size.width * 0.16f, size.height * 0.62f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.72f, size.height * 0.86f),
                                radius = size.minDimension * 0.40f,
                            ),
                            radius = size.minDimension * 0.40f,
                            center = Offset(size.width * 0.72f, size.height * 0.86f),
                        )
                    }
                }

                ThemeMode.IMAGE -> {
                    val presetDrawable = imageDrawableFor(settings.imagePreset)
                    val customFile = settings.customBackgroundImagePath
                        .takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }

                    val previewPainter = if (isInspection) {
                        painterResource(presetDrawable)
                    } else {
                        null
                    }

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
                    val scrimBase = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        scrimBase.copy(alpha = 0.16f),
                                        scrimBase.copy(alpha = 0.28f),
                                    ),
                                ),
                            ),
                    )
                }
            }
        }

        CompositionLocalProvider(
            LocalHazeState provides hazeState,
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            content()
        }
    }
}

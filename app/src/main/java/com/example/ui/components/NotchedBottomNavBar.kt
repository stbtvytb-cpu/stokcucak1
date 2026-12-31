package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.ui.screens.AppTab
import com.example.ui.theme.LocalGlassEnabled
import com.example.ui.theme.fluentCardBorder
import com.example.ui.theme.glassBlur
import kotlin.math.roundToInt

private class NotchedNavBarShape(
    private val selectedFraction: Float,
    private val tabCount: Int,
    private val notchDepthFactor: Float,
    private val cornerRadius: Dp,
    private val cradleHalfWidth: Dp,
    private val cradleDepth: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(
        buildNotchedNavBarPath(
            width = size.width,
            height = size.height,
            selectedFraction = selectedFraction,
            tabCount = tabCount,
            notchDepthFactor = notchDepthFactor,
            cornerRadiusPx = with(density) { cornerRadius.toPx() },
            cradleHalfWidthPx = with(density) { cradleHalfWidth.toPx() },
            cradleDepthPx = with(density) { cradleDepth.toPx() },
            minLipPx = with(density) { 4.dp.toPx() },
        ),
    )
}

private fun buildNotchedNavBarPath(
    width: Float,
    height: Float,
    selectedFraction: Float,
    tabCount: Int,
    notchDepthFactor: Float,
    cornerRadiusPx: Float,
    cradleHalfWidthPx: Float,
    cradleDepthPx: Float,
    minLipPx: Float,
): Path {
    val path = Path()
    if (width <= 0f || height <= 0f) return path

    val r = minOf(cornerRadiusPx, height * 0.45f, width * 0.14f)
    val depth = (cradleDepthPx * notchDepthFactor).coerceIn(0f, height * 0.65f)
    if (tabCount <= 0 || depth <= 0.5f) {
        path.addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = width,
                bottom = height,
                cornerRadius = CornerRadius(r, r),
            ),
        )
        return path
    }

    val slotW = width / tabCount.toFloat()
    val centerX = (slotW * (selectedFraction + 0.5f)).coerceIn(r * 0.6f, width - r * 0.6f)
    val halfSpan = minOf(cradleHalfWidthPx, slotW * 0.58f)
    val rawLeft = centerX - halfSpan
    val rawRight = centerX + halfSpan

    val leftStartY = lerp(r * 0.65f, r, (rawLeft / r).coerceIn(0f, 1f))
    val leftJoinX = rawLeft.coerceAtLeast(minLipPx)
    val rightEndY = lerp(r * 0.65f, r, ((width - rawRight) / r).coerceIn(0f, 1f))
    val rightJoinX = rawRight.coerceAtMost(width - minLipPx)

    val sX = leftJoinX
    val eX = rightJoinX.coerceAtLeast(sX + 2f)
    val leftDx = (centerX - sX).coerceAtLeast(1f)
    val rightDx = (eX - centerX).coerceAtLeast(1f)

    // Start from top-left vertical tangent
    path.moveTo(0f, leftStartY)

    // Top-left corner to shoulder start
    if (rawLeft >= r) {
        path.cubicTo(
            0f,
            r * 0.45f,
            r * 0.45f,
            0f,
            r,
            0f,
        )
        path.lineTo(sX, 0f)
    } else {
        path.cubicTo(
            0f,
            leftStartY * 0.45f,
            sX * 0.45f,
            0f,
            sX,
            0f,
        )
    }

    // Concave cradle down into bottom center and back up to right shoulder
    path.cubicTo(
        sX + leftDx * 0.18f,
        0f,
        centerX - leftDx * 0.86f,
        depth,
        centerX,
        depth,
    )
    path.cubicTo(
        centerX + rightDx * 0.86f,
        depth,
        eX - rightDx * 0.18f,
        0f,
        eX,
        0f,
    )

    // Top-right shoulder to top-right corner
    if (rawRight <= width - r) {
        path.lineTo(width - r, 0f)
        path.cubicTo(
            width - r * 0.45f,
            0f,
            width,
            r * 0.45f,
            width,
            r,
        )
    } else {
        val rightRem = (width - eX).coerceAtLeast(minLipPx)
        path.cubicTo(
            width - rightRem * 0.45f,
            0f,
            width,
            rightEndY * 0.45f,
            width,
            rightEndY,
        )
    }

    // Right edge & bottom-right corner
    path.lineTo(width, height - r)
    path.cubicTo(
        width,
        height - r * 0.45f,
        width - r * 0.45f,
        height,
        width - r,
        height,
    )

    // Bottom edge & bottom-left corner
    path.lineTo(r, height)
    path.cubicTo(
        r * 0.45f,
        height,
        0f,
        height - r * 0.45f,
        0f,
        height - r,
    )

    path.close()
    return path
}

@Composable
fun NotchedBottomNavBar(
    tabs: List<AppTab>,
    selectedTab: AppTab?,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeIdx = selectedTab?.let { tabs.indexOf(it).takeIf { idx -> idx >= 0 } }
    var lastValidIndex by remember { mutableIntStateOf(activeIdx ?: 0) }
    if (activeIdx != null) {
        lastValidIndex = activeIdx
    }

    val animatedFraction by animateFloatAsState(
        targetValue = lastValidIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "notchedNavFraction",
    )
    val notchDepthFactor by animateFloatAsState(
        targetValue = if (activeIdx != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "notchedNavDepth",
    )

    val barHeight = 64.dp
    val overhangHeight = 26.dp
    val totalHeight = overhangHeight + barHeight // 90.dp
    val bubbleDiameter = 48.dp
    val barBorder = fluentCardBorder()
    val glassEnabled = LocalGlassEnabled.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    val dockTintColor = if (glassEnabled) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else if (isLight) {
        Color.White
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    val bubbleBgColor = when {
        glassEnabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
        isLight -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val bubbleBorder = fluentCardBorder()
    val crescentAccentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight),
        ) {
            val density = LocalDensity.current
            val barWidthPx = with(density) { maxWidth.toPx() }
            val slotWPx = if (tabs.isNotEmpty()) barWidthPx / tabs.size.toFloat() else barWidthPx
            val bubbleSizePx = with(density) { bubbleDiameter.toPx() }
            val centerXPx = (slotWPx * (animatedFraction + 0.5f))
                .coerceIn(bubbleSizePx * 0.56f, (barWidthPx - bubbleSizePx * 0.56f).coerceAtLeast(bubbleSizePx * 0.56f))

            val dockShape = NotchedNavBarShape(
                selectedFraction = animatedFraction,
                tabCount = tabs.size,
                notchDepthFactor = notchDepthFactor,
                cornerRadius = 22.dp,
                cradleHalfWidth = 37.dp,
                cradleDepth = 28.dp,
            )

            // 1. Floating notched dock surface (supports Light/Dark solid & Gradient/Image frosted glass)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .glassBlur(
                        shape = dockShape,
                        blurRadius = 28.dp,
                        tintColor = dockTintColor,
                        border = barBorder,
                    ),
            )

            // 2. Floating circular medallion & primary crescent arc inside the curved cradle
            if (notchDepthFactor > 0.02f) {
                val bubbleCenterX = centerXPx
                val bubbleCenterY = with(density) { 24.dp.toPx() }
                val bubbleRadiusPx = bubbleSizePx / 2f
                val crescentCenterOffsetYPx = with(density) { 2.5.dp.toPx() }
                val crescentRadiusPx = bubbleRadiusPx + with(density) { 1.5.dp.toPx() }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(notchDepthFactor),
                ) {
                    // Tapered primary crescent hugging the lower rim of the floating circle
                    drawCircle(
                        color = crescentAccentColor,
                        radius = crescentRadiusPx * notchDepthFactor,
                        center = Offset(
                            x = bubbleCenterX,
                            y = bubbleCenterY + crescentCenterOffsetYPx,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (bubbleCenterX - bubbleRadiusPx).roundToInt(),
                                y = (bubbleCenterY - bubbleRadiusPx).roundToInt(),
                            )
                        }
                        .size(bubbleDiameter)
                        .alpha(notchDepthFactor)
                        .glassBlur(
                            shape = CircleShape,
                            blurRadius = 20.dp,
                            tintColor = bubbleBgColor,
                            border = bubbleBorder,
                        ),
                )
            }

            // 3. Tab slots (each holds 1 single Icon & 1 Label; active icon lifts seamlessly into the circle)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Bottom,
            ) {
                tabs.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val iconSize by animateDpAsState(
                        targetValue = if (isSelected) 30.dp else 20.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "notchedNavIconSize_${tab.name}",
                    )
                    val iconAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.68f,
                        label = "notchedNavIconAlpha_${tab.name}",
                    )
                    val iconOffsetY by animateDpAsState(
                        targetValue = if (isSelected) (-23).dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "notchedNavIconLift_${tab.name}",
                    )
                    val interactionSource = remember(tab) { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = false, radius = 34.dp),
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(bottom = 8.dp)
                            .testTag(tab.testTag),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = stringResource(tab.labelRes),
                                tint = Color.Unspecified,
                                modifier = Modifier
                                    .offset(y = iconOffsetY)
                                    .size(iconSize)
                                    .alpha(iconAlpha)
                                    .testTag("${tab.testTag}_icon"),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

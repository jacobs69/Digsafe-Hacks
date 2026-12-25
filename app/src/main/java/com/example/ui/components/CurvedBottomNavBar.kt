package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoInk
import com.example.ui.theme.BentoVolt
import com.example.ui.theme.BentoWhite
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

data class CurvedNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Floating bottom navigation bar featuring a smoothly animated concave curved notch
 * and an elevated circular active icon bubble inspired by tactile modern mobile bars.
 */
@Composable
fun CurvedBottomNavBar(
    items: List<CurvedNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val isDark = LocalIsDarkTheme.current
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "notch_slide"
    )

    val barColor = if (isDark) Color(0xFF18181F) else Color(0xFF101014)
    val borderColor = if (isDark) Color(0xFF2D2D38) else Color(0xFF262630)
    val bubbleColor = if (isDark) BentoVolt else Color(0xFF101014)
    val activeIconTint = if (isDark) BentoInk else BentoWhite
    val inactiveTint = Color(0xFFA0A0B0)
    val activeLabelColor = if (isDark) BentoVolt else BentoWhite

    val totalHeight = 76.dp
    val barTopOffset = 18.dp
    val bubbleSize = 46.dp
    val notchHalfWidth = 35.dp
    val notchDepth = 31.dp
    val cornerRadius = 16.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val barTopPx = with(density) { barTopOffset.toPx() }
            val totalHeightPx = with(density) { totalHeight.toPx() }
            val bubbleSizePx = with(density) { bubbleSize.toPx() }
            val notchHalfPx = with(density) { notchHalfWidth.toPx() }
            val notchDepthPx = with(density) { notchDepth.toPx() }
            val cornerPx = with(density) { cornerRadius.toPx() }

            val slotWidthPx = widthPx / items.size.toFloat()
            val centerXPx = (animatedIndex + 0.5f) * slotWidthPx

            val barPath = remember { Path() }

            // Custom carved-notch floating bar body
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val safeLeft = (centerXPx - notchHalfPx).coerceAtLeast(cornerPx * 0.5f)
                val safeRight = (centerXPx + notchHalfPx).coerceAtMost(size.width - cornerPx * 0.5f)
                val scoopBottom = barTopPx + notchDepthPx
                val leftSpan = (centerXPx - safeLeft).coerceAtLeast(1f)
                val rightSpan = (safeRight - centerXPx).coerceAtLeast(1f)

                val path = barPath.apply {
                    reset()
                    if (safeLeft > cornerPx) {
                        moveTo(cornerPx, barTopPx)
                        lineTo(safeLeft, barTopPx)
                    } else {
                        moveTo(0f, barTopPx + cornerPx)
                        quadraticTo(0f, barTopPx, safeLeft, barTopPx)
                    }
                    // Smooth downward concave scoop centered strictly on centerXPx
                    cubicTo(
                        safeLeft + leftSpan * 0.45f, barTopPx,
                        centerXPx - leftSpan * 0.52f, scoopBottom,
                        centerXPx, scoopBottom
                    )
                    // Smooth upward concave exit centered strictly on centerXPx
                    cubicTo(
                        centerXPx + rightSpan * 0.52f, scoopBottom,
                        safeRight - rightSpan * 0.45f, barTopPx,
                        safeRight, barTopPx
                    )
                    if (safeRight < size.width - cornerPx) {
                        lineTo(size.width - cornerPx, barTopPx)
                        quadraticTo(size.width, barTopPx, size.width, barTopPx + cornerPx)
                    } else {
                        quadraticTo(size.width, barTopPx, size.width, barTopPx + cornerPx)
                    }
                    lineTo(size.width, totalHeightPx - cornerPx)
                    quadraticTo(size.width, totalHeightPx, size.width - cornerPx, totalHeightPx)
                    lineTo(cornerPx, totalHeightPx)
                    quadraticTo(0f, totalHeightPx, 0f, totalHeightPx - cornerPx)
                    if (safeLeft > cornerPx) {
                        lineTo(0f, barTopPx + cornerPx)
                        quadraticTo(0f, barTopPx, cornerPx, barTopPx)
                    } else {
                        lineTo(0f, barTopPx + cornerPx)
                    }
                    close()
                }

                drawPath(path = path, color = barColor)
                drawPath(path = path, color = borderColor, style = Stroke(width = 1.2f))
            }

            // Elevated sliding circular active bubble cradled inside the scoop
            val bubbleXPx = (centerXPx - bubbleSizePx / 2f).roundToInt()
            val selectedItem = items[selectedIndex]
            val iconScale = remember { Animatable(1f) }
            LaunchedEffect(selectedIndex) {
                iconScale.snapTo(0.72f)
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.50f,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(bubbleXPx, 0) }
                    .size(bubbleSize)
                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(bubbleColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(selectedItem.route) }
            ) {
                Icon(
                    imageVector = selectedItem.selectedIcon,
                    contentDescription = selectedItem.label,
                    tint = activeIconTint,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(iconScale.value)
                )
            }

            // Interactive tab slots & labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
            ) {
                items.forEachIndexed { idx, item ->
                    val isSelected = idx == selectedIndex
                    val iconAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 0f else 1f,
                        animationSpec = tween(durationMillis = 150),
                        label = "inactive_icon_alpha"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) activeLabelColor else inactiveTint,
                        animationSpec = tween(durationMillis = 180),
                        label = "tab_label_color"
                    )

                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(item.route) }
                            .padding(bottom = 7.dp)
                            .testTag("bottom_nav_${item.route}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (!isSelected) {
                                Icon(
                                    imageVector = item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = inactiveTint.copy(alpha = iconAlpha),
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.1.sp
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

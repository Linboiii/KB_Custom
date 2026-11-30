package com.example.keyconfig.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.model.*

@Composable
fun KeyboardCanvas(
    state: KeyboardUiState,
    onKeyClick: (KeyModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rgb_transition")

    val breathingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_alpha"
    )

    val rainbowShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainbow_shift"
    )

    val effectiveAlpha = when (state.rgbMode) {
        RgbMode.OFF -> 0f
        RgbMode.SOLID -> state.rgbBrightness
        RgbMode.BREATHING -> state.rgbBrightness * breathingAlpha
        RgbMode.RAINBOW_WAVE -> state.rgbBrightness
    }

    val rgbBrush = when (state.rgbMode) {
        RgbMode.OFF -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
        RgbMode.SOLID, RgbMode.BREATHING -> {
            val c = state.rgbColor.copy(alpha = effectiveAlpha)
            Brush.horizontalGradient(listOf(c, c))
        }
        RgbMode.RAINBOW_WAVE -> {
            val colors = (0..5).map { step ->
                val hue = (rainbowShift + step * 60f) % 360f
                Color.hsv(hue = hue, saturation = 0.85f, value = 1f).copy(alpha = effectiveAlpha)
            }
            Brush.horizontalGradient(colors)
        }
    }

    val scrollState = rememberScrollState()
    val unitWidth: Dp = 36.dp
    val keyHeight: Dp = 38.dp
    val keyGap: Dp = 4.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .shadow(elevation = 14.dp, shape = RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(state.caseColor)
                .border(
                    width = 2.dp,
                    brush = if (state.rgbMode == RgbMode.OFF) {
                        Brush.horizontalGradient(listOf(Color(0xFF2D3348), Color(0xFF2D3348)))
                    } else {
                        rgbBrush
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(rgbBrush)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(keyGap),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(6.dp)
            ) {
                state.rows.forEach { rowKeys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(keyGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowKeys.forEach { key ->
                            val keyWidth = (unitWidth * key.widthUnit) + (keyGap * (key.widthUnit - 1f).coerceAtLeast(0f))
                            val baseColor = when (key.category) {
                                KeyCategory.ALPHA -> state.alphaColor
                                KeyCategory.MODIFIER -> state.modifierColor
                                KeyCategory.ACCENT -> state.accentColor
                            }
                            val textColor = when (key.category) {
                                KeyCategory.ALPHA -> state.alphaTextColor
                                KeyCategory.MODIFIER -> state.modifierTextColor
                                KeyCategory.ACCENT -> state.accentTextColor
                            }

                            KeyCapItem(
                                key = key,
                                baseColor = baseColor,
                                textColor = textColor,
                                showFnLayer = state.isFnLayerActive,
                                isRemapMode = state.interactionMode == InteractionMode.REMAP,
                                width = keyWidth,
                                height = keyHeight,
                                onClick = { onKeyClick(key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyCapItem(
    key: KeyModel,
    baseColor: Color,
    textColor: Color,
    showFnLayer: Boolean,
    isRemapMode: Boolean,
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "key_press_scale"
    )

    val displayedLegend = if (showFnLayer && key.secondaryLegend.isNotBlank()) {
        key.secondaryLegend
    } else {
        key.primaryLegend
    }

    val topDishColor = baseColor.copy(
        red = (baseColor.red * 1.14f).coerceAtMost(1f),
        green = (baseColor.green * 1.14f).coerceAtMost(1f),
        blue = (baseColor.blue * 1.14f).coerceAtMost(1f)
    )

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(6.dp))
            .background(baseColor)
            .border(
                BorderStroke(
                    width = if (isRemapMode) 1.2.dp else 0.8.dp,
                    color = if (isRemapMode) Color(0xFFF59E0B) else Color.Black.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(start = 3.dp, end = 3.dp, top = 2.dp, bottom = 5.dp)
    ) {
        Surface(
            color = topDishColor,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Text(
                    text = displayedLegend,
                    color = textColor,
                    fontSize = if (displayedLegend.length > 3) 8.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                if (!showFnLayer && key.secondaryLegend.isNotBlank()) {
                    Text(
                        text = key.secondaryLegend,
                        color = textColor.copy(alpha = 0.55f),
                        fontSize = 7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }
        }
    }
}

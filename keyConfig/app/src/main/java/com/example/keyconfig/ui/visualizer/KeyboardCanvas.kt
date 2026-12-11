package com.example.keyconfig.ui.visualizer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.keyconfig.BoardGeometry
import com.example.keyconfig.KeyDef
import com.example.keyconfig.RenderStyle
import com.example.keyconfig.RgbMode
import com.example.keyconfig.renderKeyboard
import kotlinx.coroutines.launch

const val MIN_KEY_DP = 20f

fun boardWidthFor(keys: List<KeyDef>, available: Dp): Dp {
    val min = (BoardGeometry.widthUnits(keys) * MIN_KEY_DP).dp
    return if (available > min) available else min
}

@Composable
fun KeyboardCanvas(
    keys: List<KeyDef>,
    style: RenderStyle,
    primaryOf: (KeyDef) -> String,
    fnOf: (KeyDef) -> String,
    activeLayer: Int,
    selectedId: String?,
    capsLock: Boolean,
    rgbSpeed: Float,
    boardWidth: Dp,
    onKeyTap: (KeyDef) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var pressedId by remember { mutableStateOf<String?>(null) }
    var splashId by remember { mutableStateOf<String?>(null) }
    val press = remember { Animatable(0f) }
    val splash = remember { Animatable(1f) }
    val tapCallback by rememberUpdatedState(onKeyTap)
    val pressSpring = spring<Float>(dampingRatio = 0.5f, stiffness = 800f)

    val baseLoop = when (style.rgbMode) {
        RgbMode.BREATHING -> 4000
        RgbMode.PULSING -> 2400
        else -> 3000
    }
    val loopMs = (baseLoop / rgbSpeed.coerceAtLeast(0.1f)).toInt()
    val phase by rememberInfiniteTransition(label = "rgb").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(loopMs, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Canvas(
        modifier
            .width(boardWidth)
            .aspectRatio(BoardGeometry.aspect(keys))
            .pointerInput(keys) {
                detectTapGestures(
                    onPress = { offset ->
                        val key = BoardGeometry(keys, size.width.toFloat()).hitTest(offset.x, offset.y)
                            ?: return@detectTapGestures
                        pressedId = key.id
                        splashId = key.id
                        scope.launch { press.animateTo(1f, pressSpring) }
                        scope.launch { splash.snapTo(0f); splash.animateTo(1f, tween(650)) }
                        val released = tryAwaitRelease()
                        scope.launch { press.animateTo(0f, pressSpring) }
                        if (released) tapCallback(key)
                    }
                )
            }
    ) {
        val geo = BoardGeometry(keys, size.width)
        val offsetPx = 3.dp.toPx()
        drawIntoCanvas {
            renderKeyboard(
                canvas = it.nativeCanvas,
                geo = geo,
                style = style,
                phase = phase,
                primaryOf = primaryOf,
                fnOf = fnOf,
                activeLayer = activeLayer,
                selectedId = selectedId,
                pressedId = pressedId,
                pressProgress = press.value,
                pressOffsetPx = offsetPx,
                splashId = splashId,
                splashProgress = splash.value,
                capsLock = capsLock
            )
        }
    }
}

@Composable
fun KeyboardThumbnail(keys: List<KeyDef>, style: RenderStyle, primaryOf: (KeyDef) -> String, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().aspectRatio(BoardGeometry.aspect(keys))) {
        val geo = BoardGeometry(keys, size.width)
        drawIntoCanvas {
            renderKeyboard(it.nativeCanvas, geo, style, phase = 0.3f, primaryOf = primaryOf, fnOf = { "" })
        }
    }
}

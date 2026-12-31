package com.suda.colorlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val PRESSED = 0.92f

/** Press-to-shrink with a glowing edge and a spring release. */
fun Modifier.livingFlowPress(onClick: () -> Unit): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    val motion = remember { spring<Float>(dampingRatio = 0.62f, stiffness = 420f) }

    semantics {
        role = Role.Button
        onClick { click(); true }
    }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    scope.launch { scale.animateTo(PRESSED, motion) }
                    tryAwaitRelease()
                    scope.launch { scale.animateTo(1f, motion) }
                },
                onTap = { click() },
            )
        }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .drawWithContent {
            drawContent()
            val glow = ((1f - scale.value) / (1f - PRESSED)).coerceIn(0f, 1f)
            if (glow > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f * glow),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(1.5.dp.toPx()),
                )
            }
        }
}

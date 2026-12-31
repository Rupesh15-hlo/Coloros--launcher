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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch

private const val PRESSED = 0.88f

/** Shrinks on press with a radial glow behind, then springs back. */
fun Modifier.livingFlowPress(onClick: () -> Unit): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    val motion = remember { spring<Float>(dampingRatio = 0.58f, stiffness = 380f) }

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
        .drawBehind {
            val glow = ((1f - scale.value) / (1f - PRESSED)).coerceIn(0f, 1f)
            if (glow > 0f) {
                val radius = size.minDimension * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.45f * glow), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                )
            }
        }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}

package com.suda.colorlauncher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Drawer position: 0 = closed, 1 = open. Read [progress] only in draw or layer blocks. */
class DrawerController(private val scope: CoroutineScope) {
    private val position = Animatable(0f)
    val progress: Float get() = position.value

    /** Travel distance in pixels. */
    var height = 1f

    fun dragBy(deltaY: Float) {
        val target = (position.value - deltaY / height).coerceIn(0f, 1f)
        scope.launch { position.snapTo(target) }
    }

    /** [velocityY] is in px/s; negative means upward. */
    fun settle(velocityY: Float) {
        val open = when {
            velocityY < -FLING -> true
            velocityY > FLING -> false
            else -> position.value > 0.35f
        }
        scope.launch {
            position.animateTo(
                targetValue = if (open) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                initialVelocity = -velocityY / height,
            )
        }
    }

    suspend fun close() {
        position.animateTo(0f, spring(dampingRatio = 1f, stiffness = 420f))
    }

    /** Lets the app grid hand a downward pull to the drawer. */
    val nestedScroll = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            if (available.y >= 0f || progress >= 1f) return Offset.Zero
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (progress >= 1f) return Velocity.Zero
            settle(available.y)
            return available
        }
    }

    private companion object {
        const val FLING = 900f
    }
}

package com.suda.colorlauncher.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A full-screen layer dragged by the finger. 0 = closed, 1 = open.
 * [openSign] is -1 if swiping up opens it, +1 if swiping down does.
 * Read [progress] only in draw or layer blocks.
 */
class Sheet(private val scope: CoroutineScope, private val openSign: Float) {
    var progress by mutableFloatStateOf(0f)
        private set
    var height = 1f
    private var motion: Job? = null

    /** Applied immediately, so no finger movement is lost between frames. */
    fun dragBy(deltaY: Float) {
        motion?.cancel()
        progress = (progress + openSign * deltaY / height).coerceIn(0f, 1f)
    }

    fun settle(velocityY: Float) {
        val velocity = openSign * velocityY
        val open = when {
            velocity > FLING -> true
            velocity < -FLING -> false
            else -> progress > 0.35f
        }
        animateTo(if (open) 1f else 0f, velocity / height)
    }

    fun close() = animateTo(0f, 0f)

    private fun animateTo(target: Float, velocity: Float) {
        motion?.cancel()
        motion = scope.launch {
            animate(
                initialValue = progress,
                targetValue = target,
                initialVelocity = velocity,
                animationSpec = spring(0.82f, 380f, 0.001f),
            ) { value, _ -> progress = value.coerceIn(0f, 1f) }
        }
    }

    /** Hands a scrollable list's leftover drag to the sheet. */
    val nestedScroll = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            if (openSign * available.y <= 0f || progress >= 1f) return Offset.Zero
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            if (openSign * available.y >= 0f) return Offset.Zero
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

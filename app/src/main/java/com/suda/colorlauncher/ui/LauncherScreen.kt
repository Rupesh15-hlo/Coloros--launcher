package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.suda.colorlauncher.data.AppEntry
import com.suda.colorlauncher.data.LauncherState
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

@Composable
fun LauncherScreen(
    state: LauncherState,
    homeSignal: Int,
    onLaunch: (AppEntry, Rect) -> Unit,
    onDrawerBlur: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawer = remember { DrawerController(scope) }
    val back = remember { Animatable(0f) }
    val isOpen by remember { derivedStateOf { drawer.progress > 0.5f } }
    val isVisible by remember { derivedStateOf { drawer.progress > 0f } }

    LaunchedEffect(isOpen) { onDrawerBlur(isOpen) }
    LaunchedEffect(homeSignal) { drawer.close() }

    // Home screen swallows Back; the drawer handler below takes priority when visible.
    BackHandler {}
    PredictiveBackHandler(enabled = isVisible) { events ->
        try {
            events.collect { back.snapTo(it.progress) }
            drawer.close()
            back.snapTo(0f)
        } catch (cancelled: CancellationException) {
            scope.launch { back.animateTo(0f) }
            throw cancelled
        }
    }

    val dragState = rememberDraggableState { drawer.dragBy(it) }
    val swipe = Modifier.draggable(
        state = dragState,
        orientation = Orientation.Vertical,
        onDragStopped = { velocity -> drawer.settle(velocity) },
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        drawer.height = constraints.maxHeight.toFloat()

        HomeScreen(
            state = state,
            onLaunch = onLaunch,
            modifier = swipe.graphicsLayer {
                val p = drawer.progress * (1f - back.value)
                alpha = 1f - p
                scaleX = 1f - 0.06f * p
                scaleY = 1f - 0.06f * p
            },
        )
        // Always composed, so the first swipe frame has no composition spike.
        AppDrawer(
            apps = state.apps,
            isOpen = isVisible,
            onLaunch = onLaunch,
            modifier = Modifier
                .graphicsLayer {
                    val p = drawer.progress
                    val b = back.value
                    translationY = (1f - p) * size.height
                    alpha = if (p == 0f) 0f else 1f - 0.3f * b
                    scaleX = 1f - 0.08f * b
                    scaleY = 1f - 0.08f * b
                }
                .nestedScroll(drawer.nestedScroll)
                .then(swipe),
        )
    }
}

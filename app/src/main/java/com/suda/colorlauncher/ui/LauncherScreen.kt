package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suda.colorlauncher.data.AppEntry
import com.suda.colorlauncher.data.LauncherState
import com.suda.colorlauncher.system.NotificationHub
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

@Composable
fun LauncherScreen(
    state: LauncherState,
    homeSignal: Int,
    onLaunch: (AppEntry, Rect) -> Unit,
    onOverlayBlur: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val drawer = remember { Sheet(scope, openSign = -1f) }
    val shade = remember { Sheet(scope, openSign = 1f) }
    var folder by remember { mutableStateOf<Folder?>(null) }
    val folderProgress = remember { Animatable(0f) }
    val back = remember { Animatable(0f) }

    val notes by NotificationHub.notes.collectAsStateWithLifecycle()
    val media by NotificationHub.media.collectAsStateWithLifecycle()
    val badges = remember(notes) { notes.groupingBy { it.badgeKey }.eachCount() }

    val drawerVisible by remember { derivedStateOf { drawer.progress > 0f } }
    val shadeVisible by remember { derivedStateOf { shade.progress > 0f } }
    val blurred by remember {
        derivedStateOf { drawer.progress > 0.5f || shade.progress > 0.5f }
    }

    fun closeFolder() {
        scope.launch {
            folderProgress.animateTo(0f, spring(1f, 500f))
            folder = null
        }
    }

    fun openFolder(target: Folder) {
        folder = target
        scope.launch { folderProgress.animateTo(1f, spring(0.68f, 380f)) }
    }

    LaunchedEffect(blurred, folder != null) { onOverlayBlur(blurred || folder != null) }
    LaunchedEffect(homeSignal) {
        drawer.close()
        shade.close()
        closeFolder()
    }

    // Home swallows Back; the predictive handler wins while something is open.
    BackHandler {}
    PredictiveBackHandler(enabled = drawerVisible || shadeVisible || folder != null) { events ->
        try {
            events.collect { back.snapTo(it.progress) }
            when {
                folder != null -> closeFolder()
                shade.progress > 0f -> shade.close()
                else -> drawer.close()
            }
            back.animateTo(0f)
        } catch (cancelled: CancellationException) {
            scope.launch { back.animateTo(0f) }
            throw cancelled
        }
    }

    // One home gesture: up opens the drawer, down opens the control center.
    val homeDrag = rememberDraggableState { delta ->
        if (drawer.progress > 0f || (shade.progress == 0f && delta < 0f)) {
            drawer.dragBy(delta)
        } else {
            shade.dragBy(delta)
        }
    }
    val homeSwipe = Modifier.draggable(
        state = homeDrag,
        orientation = Orientation.Vertical,
        onDragStopped = { velocity ->
            if (shade.progress > 0f) shade.settle(velocity) else drawer.settle(velocity)
        },
    )
    val drawerDrag = rememberDraggableState { drawer.dragBy(it) }
    val shadeDrag = rememberDraggableState { shade.dragBy(it) }

    CompositionLocalProvider(LocalBadges provides badges) {
        BoxWithConstraints(
            Modifier.fillMaxSize().drawBehind {
                // Dims the wallpaper as any layer opens.
                val depth = maxOf(drawer.progress, shade.progress, folderProgress.value)
                drawRect(Color.Black, alpha = (0.45f * depth).coerceIn(0f, 1f))
            },
        ) {
            drawer.height = constraints.maxHeight.toFloat()
            shade.height = constraints.maxHeight.toFloat()

            Box(
                homeSwipe.fillMaxSize().graphicsLayer {
                    val layer = maxOf(drawer.progress, shade.progress)
                    val depth = maxOf(layer, folderProgress.value).coerceIn(0f, 1f)
                    alpha = 1f - layer
                    scaleX = 1f - 0.08f * depth
                    scaleY = 1f - 0.08f * depth
                },
            ) {
                HomeScreen(state, onLaunch, onOpenFolder = ::openFolder)
                media?.let {
                    FluidCloud(
                        it,
                        Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 4.dp),
                    )
                }
            }

            AppDrawer(
                apps = state.apps,
                isOpen = drawerVisible,
                onLaunch = onLaunch,
                modifier = Modifier
                    .graphicsLayer {
                        val p = drawer.progress
                        val b = back.value
                        val scale = (0.94f + 0.06f * p) * (1f - 0.08f * b)
                        translationY = (1f - p) * size.height
                        scaleX = scale
                        scaleY = scale
                        alpha = (p * 2f).coerceAtMost(1f) * (1f - 0.3f * b)
                    }
                    .nestedScroll(drawer.nestedScroll)
                    .draggable(
                        state = drawerDrag,
                        orientation = Orientation.Vertical,
                        onDragStopped = { drawer.settle(it) },
                    ),
            )

            ControlCenter(
                visible = shadeVisible,
                notes = notes,
                modifier = Modifier
                    .graphicsLayer {
                        val p = shade.progress
                        val b = back.value
                        translationY = (p - 1f) * size.height
                        scaleX = 1f - 0.08f * b
                        scaleY = 1f - 0.08f * b
                        alpha = (p * 2f).coerceAtMost(1f) * (1f - 0.3f * b)
                    }
                    .background(Color(0xB3101418))
                    .nestedScroll(shade.nestedScroll)
                    .draggable(
                        state = shadeDrag,
                        orientation = Orientation.Vertical,
                        onDragStopped = { shade.settle(it) },
                    ),
            )

            folder?.let {
                FolderPopup(
                    folder = it,
                    progress = { folderProgress.value * (1f - 0.3f * back.value) },
                    onLaunch = onLaunch,
                    onDismiss = ::closeFolder,
                )
            }
        }
    }
}

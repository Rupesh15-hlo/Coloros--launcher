package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.suda.colorlauncher.data.AppEntry
import com.suda.colorlauncher.data.LauncherState

private const val COLUMNS = 4
private const val ROWS = 6

@Composable
fun HomeScreen(
    state: LauncherState,
    onLaunch: (AppEntry, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = remember(state) {
        val docked = state.dock.mapTo(HashSet()) { it.key }
        state.apps.filterNot { it.key in docked }.chunked(COLUMNS * ROWS)
    }
    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })

    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            AppGridPage(pages.getOrElse(page) { emptyList() }, onLaunch)
        }
        Dock(state.dock, onLaunch)
    }
}

@Composable
private fun AppGridPage(apps: List<AppEntry>, onLaunch: (AppEntry, Rect) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        repeat(ROWS) { row ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                repeat(COLUMNS) { column ->
                    val cell = Modifier.weight(1f).fillMaxHeight()
                    val app = apps.getOrNull(row * COLUMNS + column)
                    if (app != null) AppIcon(app, onLaunch, cell) else Box(cell)
                }
            }
        }
    }
}

/** Frosted look from a translucent tint; no per-frame blur. */
@Composable
private fun Dock(apps: List<AppEntry>, onLaunch: (AppEntry, Rect) -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color.White.copy(alpha = 0.18f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        apps.forEach { AppIcon(it, onLaunch, showLabel = false) }
    }
}

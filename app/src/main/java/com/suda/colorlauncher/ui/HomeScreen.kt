package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.suda.colorlauncher.data.AppEntry
import com.suda.colorlauncher.data.LauncherState

private const val COLUMNS = 4
private const val ROWS = 6
private const val FIRST_PAGE_ROWS = 3

private class HomeLayout(
    val folders: List<Folder>,
    /** Fills the space of any missing folder, four apps per slot. */
    val beside: List<List<AppEntry>>,
    val first: List<AppEntry>,
    val rest: List<List<AppEntry>>,
)

private fun layoutHome(state: LauncherState): HomeLayout {
    val docked = state.dock.mapTo(HashSet()) { it.key }
    val free = state.apps.filterNot { it.key in docked }
    val folders = buildFolders(free)
    val foldered = folders.flatMapTo(HashSet()) { folder -> folder.apps.map { it.key } }
    val loose = free.filterNot { it.key in foldered }
    val besideCount = (2 - folders.size) * 4
    val beside = loose.take(besideCount).chunked(4)
    val below = loose.drop(besideCount)
    val firstCount = COLUMNS * FIRST_PAGE_ROWS
    return HomeLayout(
        folders,
        beside,
        below.take(firstCount),
        below.drop(firstCount).chunked(COLUMNS * ROWS),
    )
}

@Composable
fun HomeScreen(
    state: LauncherState,
    onLaunch: (AppEntry, Rect) -> Unit,
    onOpenFolder: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = remember(state) { layoutHome(state) }
    val pagerState = rememberPagerState(pageCount = { 1 + layout.rest.size })

    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Room for the Fluid Cloud capsule.
        Box(Modifier.height(44.dp))
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                if (page == 0) {
                    FirstPage(layout, onLaunch, onOpenFolder)
                } else {
                    AppRows(layout.rest.getOrElse(page - 1) { emptyList() }, ROWS, onLaunch)
                }
            }
        }
        Dock(state.dock, onLaunch)
    }
}

@Composable
private fun ColumnScope.FirstPage(
    layout: HomeLayout,
    onLaunch: (AppEntry, Rect) -> Unit,
    onOpenFolder: (Folder) -> Unit,
) {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        GlanceWidget()
    }
    Row(Modifier.weight(2f).fillMaxWidth()) {
        val half = Modifier.weight(1f).fillMaxHeight()
        layout.folders.forEach { LargeFolder(it, onLaunch, onOpenFolder, half) }
        repeat(2 - layout.folders.size) { slot ->
            val apps = layout.beside.getOrElse(slot) { emptyList() }
            Column(half) {
                repeat(2) { row ->
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        repeat(2) { column ->
                            val cell = Modifier.weight(1f).fillMaxHeight()
                            val app = apps.getOrNull(row * 2 + column)
                            if (app != null) AppIcon(app, onLaunch, cell) else Box(cell)
                        }
                    }
                }
            }
        }
    }
    AppRows(layout.first, FIRST_PAGE_ROWS, onLaunch)
}

/** Equal-height rows; each takes one share of the parent's height. */
@Composable
private fun ColumnScope.AppRows(
    apps: List<AppEntry>,
    rows: Int,
    onLaunch: (AppEntry, Rect) -> Unit,
) {
    repeat(rows) { row ->
        Row(Modifier.weight(1f).fillMaxWidth()) {
            repeat(COLUMNS) { column ->
                val cell = Modifier.weight(1f).fillMaxHeight()
                val app = apps.getOrNull(row * COLUMNS + column)
                if (app != null) AppIcon(app, onLaunch, cell) else Box(cell)
            }
        }
    }
}

@Composable
private fun Dock(apps: List<AppEntry>, onLaunch: (AppEntry, Rect) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .background(Color.White.copy(alpha = 0.18f), shape)
            .border(0.5.dp, Color.White.copy(alpha = 0.25f), shape)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        apps.forEach { AppIcon(it, onLaunch, showLabel = false) }
    }
}

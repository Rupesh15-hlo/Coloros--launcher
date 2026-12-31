package com.suda.colorlauncher.ui

import android.content.pm.ApplicationInfo
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.suda.colorlauncher.data.AppEntry

@Immutable
data class Folder(val name: String, val apps: List<AppEntry>)

/** Automatic folders; up to two, each needing at least four apps. */
fun buildFolders(apps: List<AppEntry>): List<Folder> {
    val google = apps.filter { it.component.packageName.startsWith("com.google.") }
    val rest = apps - google.toSet()
    val media = rest.filter {
        it.category == ApplicationInfo.CATEGORY_SOCIAL ||
            it.category == ApplicationInfo.CATEGORY_VIDEO ||
            it.category == ApplicationInfo.CATEGORY_AUDIO
    }
    val work = rest.filter { it.category == ApplicationInfo.CATEGORY_PRODUCTIVITY }
    return listOf(Folder("Google", google), Folder("Social", media), Folder("Work", work))
        .filter { it.apps.size >= 4 }
        .take(2)
}

/** 2x2 tile: three direct-launch icons and a mini grid that opens the folder. */
@Composable
fun LargeFolder(
    folder: Folder,
    onLaunch: (AppEntry, Rect) -> Unit,
    onOpen: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    val cell = Modifier.size(72.dp)
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            Modifier
                .background(Color.White.copy(alpha = 0.18f), shape)
                .border(0.5.dp, Color.White.copy(alpha = 0.25f), shape)
                .padding(8.dp),
        ) {
            Row {
                AppIcon(folder.apps[0], onLaunch, cell, showLabel = false)
                AppIcon(folder.apps[1], onLaunch, cell, showLabel = false)
            }
            Row {
                AppIcon(folder.apps[2], onLaunch, cell, showLabel = false)
                Column(
                    cell
                        .livingFlowPress { onOpen(folder) }
                        .semantics { contentDescription = "Open ${folder.name} folder" },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    folder.apps.drop(3).take(4).chunked(2).forEach { pair ->
                        Row {
                            pair.forEach {
                                Image(it.icon, null, Modifier.padding(2.dp).size(24.dp))
                            }
                        }
                    }
                }
            }
        }
        BasicText(folder.name, style = labelStyle, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Centered popup; [progress] drives the spring from the parent. */
@Composable
fun FolderPopup(
    folder: Folder,
    progress: () -> Float,
    onLaunch: (AppEntry, Rect) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(32.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val p = progress()
                    scaleX = 0.7f + 0.3f * p
                    scaleY = 0.7f + 0.3f * p
                    alpha = p.coerceIn(0f, 1f)
                }
                .background(Color(0xCC2A2E36), RoundedCornerShape(32.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(folder.name, style = labelStyle, modifier = Modifier.padding(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.heightIn(max = 360.dp),
            ) {
                items(folder.apps, key = { it.key }) { AppIcon(it, onLaunch) }
            }
        }
    }
}

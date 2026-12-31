package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suda.colorlauncher.data.AppEntry
import kotlinx.coroutines.launch

private val searchStyle = TextStyle(color = Color.White, fontSize = 16.sp)

@Composable
fun AppDrawer(
    apps: List<AppEntry>,
    isOpen: Boolean,
    onLaunch: (AppEntry, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val shown = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), true) }
    }

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            query = ""
            focusManager.clearFocus()
            gridState.scrollToItem(0)
        }
    }

    Box(modifier.fillMaxSize().background(Color(0xB3101418))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                state = gridState,
                contentPadding = PaddingValues(start = 8.dp, end = 32.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(shown, key = { it.key }) { AppIcon(it, onLaunch) }
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = searchStyle,
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                decorationBox = { field ->
                    Box {
                        if (query.isEmpty()) BasicText("Search apps", style = searchStyle)
                        field()
                    }
                },
            )
        }

        if (query.isBlank()) {
            val scope = rememberCoroutineScope()
            FastScroller(
                apps = apps,
                onJump = { index -> scope.launch { gridState.scrollToItem(index) } },
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun FastScroller(
    apps: List<AppEntry>,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = remember(apps) {
        apps.withIndex().distinctBy { it.value.letter }.map { it.value.letter to it.index }
    }
    val latest by rememberUpdatedState(sections)
    val jump by rememberUpdatedState(onJump)

    Column(
        modifier = modifier
            .width(24.dp)
            .pointerInput(Unit) {
                fun select(y: Float) {
                    if (latest.isEmpty()) return
                    val i = (y / size.height * latest.size).toInt().coerceIn(0, latest.lastIndex)
                    jump(latest[i].second)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    select(down.position.y)
                    drag(down.id) {
                        it.consume()
                        select(it.position.y)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        sections.forEach { (letter, _) ->
            BasicText(letter.toString(), style = TextStyle(color = Color.White, fontSize = 11.sp))
        }
    }
}

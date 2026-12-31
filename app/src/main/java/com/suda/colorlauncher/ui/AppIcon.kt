package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suda.colorlauncher.data.AppEntry
import kotlin.math.roundToInt

private val labelStyle = TextStyle(
    color = Color.White,
    fontSize = 12.sp,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f),
)

@Composable
fun AppIcon(
    app: AppEntry,
    onLaunch: (AppEntry, Rect) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    // A plain holder: position changes must not trigger recomposition.
    val bounds = remember { Rect() }
    Column(
        modifier = modifier
            .livingFlowPress { onLaunch(app, Rect(bounds)) }
            .semantics(mergeDescendants = true) { contentDescription = app.label }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            modifier = Modifier
                .size(60.dp)
                .onGloballyPositioned {
                    val box = it.boundsInRoot()
                    bounds.set(
                        box.left.roundToInt(), box.top.roundToInt(),
                        box.right.roundToInt(), box.bottom.roundToInt(),
                    )
                },
        )
        if (showLabel) {
            BasicText(
                text = app.label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

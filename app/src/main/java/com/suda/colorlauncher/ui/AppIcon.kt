package com.suda.colorlauncher.ui

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suda.colorlauncher.data.AppEntry
import kotlin.math.roundToInt

/** Notification count per [AppEntry.badgeKey]. */
val LocalBadges = compositionLocalOf<Map<String, Int>> { emptyMap() }

val labelStyle = TextStyle(
    color = Color.White,
    fontSize = 11.sp,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 8f),
)

private class Holder {
    var coordinates: LayoutCoordinates? = null

    /** Read at tap time, so layer translation and scale are included. */
    fun bounds(): Rect {
        val box = coordinates?.takeIf { it.isAttached }?.boundsInRoot() ?: return Rect()
        return Rect(
            box.left.roundToInt(), box.top.roundToInt(),
            box.right.roundToInt(), box.bottom.roundToInt(),
        )
    }
}

@Composable
fun AppIcon(
    app: AppEntry,
    onLaunch: (AppEntry, Rect) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    iconSize: Dp = 56.dp,
) {
    val holder = remember { Holder() }
    val badge = LocalBadges.current[app.badgeKey] ?: 0
    Column(
        modifier = modifier
            .livingFlowPress { onLaunch(app, holder.bounds()) }
            .semantics(mergeDescendants = true) { contentDescription = app.label }
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                modifier = Modifier
                    .size(iconSize)
                    .onGloballyPositioned { holder.coordinates = it },
            )
            if (badge > 0) {
                BasicText(
                    text = if (badge > 99) "99+" else badge.toString(),
                    style = TextStyle(Color.White, 10.sp, textAlign = TextAlign.Center),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(5.dp, (-5).dp)
                        .background(Color(0xFFFF3B30), CircleShape)
                        .defaultMinSize(minWidth = 18.dp)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
        if (showLabel) {
            BasicText(
                text = app.label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

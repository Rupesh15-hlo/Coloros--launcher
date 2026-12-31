package com.suda.colorlauncher.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suda.colorlauncher.system.Media
import kotlin.math.abs

/** Media capsule; tap to expand into a mini controller. */
@Composable
fun FluidCloud(media: Media, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier
            .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 380f))
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xF2101114))
            .clickable { expanded = !expanded }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            media.art?.let {
                val art = remember(it) { it.asImageBitmap() }
                Image(art, null, Modifier.size(if (expanded) 48.dp else 24.dp).clip(CircleShape))
            }
            if (expanded) {
                Column(Modifier.padding(horizontal = 12.dp).width(180.dp)) {
                    BasicText(
                        media.title,
                        style = TextStyle(Color.White, 14.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        media.artist,
                        style = TextStyle(Color.LightGray, 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                BasicText("", Modifier.width(56.dp))
            }
            if (media.playing) Equalizer()
        }
        if (expanded) {
            val controls = media.controller.transportControls
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Control("⏮") { controls.skipToPrevious() }
                Control(if (media.playing) "⏸" else "▶") {
                    if (media.playing) controls.pause() else controls.play()
                }
                Control("⏭") { controls.skipToNext() }
            }
        }
    }
}

@Composable
private fun Control(glyph: String, onClick: () -> Unit) {
    BasicText(
        glyph,
        style = TextStyle(Color.White, 22.sp),
        modifier = Modifier.clickable(onClick = onClick).padding(12.dp),
    )
}

/** Animates only while playing; the value is read in the draw phase. */
@Composable
private fun Equalizer() {
    val phase = rememberInfiniteTransition(label = "eq").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    Canvas(Modifier.size(20.dp, 16.dp)) {
        val bar = size.width / 7
        repeat(4) { i ->
            val wave = abs(((phase.value + i * 0.27f) % 1f) * 2f - 1f)
            val height = size.height * (0.25f + 0.75f * wave)
            drawRoundRect(
                color = Color(0xFF5CE1A5),
                topLeft = Offset(i * bar * 2, size.height - height),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

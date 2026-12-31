package com.suda.colorlauncher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    val category: Int,
) {
    /** Matches notifications to icons. */
    val badgeKey: String get() = "${component.packageName}/${user.hashCode()}"

    /** Section used by the A-Z scroller. */
    val letter: Char
        get() = label.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
}

@Immutable
data class LauncherState(
    val apps: List<AppEntry> = emptyList(),
    val dock: List<AppEntry> = emptyList(),
)

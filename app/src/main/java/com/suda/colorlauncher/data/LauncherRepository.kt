package com.suda.colorlauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.ui.graphics.asImageBitmap
import java.text.Collator
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LauncherRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val density = context.resources.displayMetrics.densityDpi
    private val renderer =
        IconRenderer(
            (ICON_DP * context.resources.displayMetrics.density).roundToInt(),
            context.resources.displayMetrics.density,
        )

    private val cache = object : LruCache<String, Bitmap>(
        minOf(Runtime.getRuntime().maxMemory() / 8, MAX_CACHE_BYTES).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Each item is a changed package name, or "" for the first load. */
    private val changes = Channel<String>(Channel.UNLIMITED)
    private val mutableState = MutableStateFlow(LauncherState())
    val state: StateFlow<LauncherState> = mutableState.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = packageNames.forEach(::changed)

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = packageNames.forEach(::changed)
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        changed("")
        // One consumer, so loads and cache invalidation never race.
        scope.launch {
            for (first in changes) {
                var next: String? = first
                while (next != null) {
                    invalidate(next)
                    next = changes.tryReceive().getOrNull()
                }
                mutableState.value = load()
            }
        }
    }

    private fun changed(packageName: String) {
        changes.trySend(packageName)
    }

    fun trimCache() = cache.evictAll()

    fun launch(app: AppEntry, sourceBounds: Rect, options: Bundle?) {
        launcherApps.startMainActivity(app.component, app.user, sourceBounds, options)
    }

    private fun invalidate(packageName: String) {
        cache.snapshot().keys
            .filter { it.startsWith("$packageName/") }
            .forEach { cache.remove(it) }
    }

    private fun load(): LauncherState {
        val collator = Collator.getInstance()
        val apps = launcherApps.profiles
            .flatMap { user -> launcherApps.getActivityList(null, user) }
            .filter { it.componentName.packageName != context.packageName }
            .map(::toEntry)
            .sortedWith(
                compareBy<AppEntry> { it.letter }
                    .thenComparator { a, b -> collator.compare(a.label, b.label) },
            )
        return LauncherState(apps, pickDock(apps))
    }

    private fun toEntry(info: LauncherActivityInfo): AppEntry {
        val component = info.componentName
        val key = "${component.packageName}/${component.className}/${info.user.hashCode()}"
        val bitmap = cache.get(key) ?: renderIcon(info).also { cache.put(key, it) }
        return AppEntry(
            key, info.label.toString(), component, info.user, bitmap.asImageBitmap(),
            info.applicationInfo.category,
        )
    }

    private fun renderIcon(info: LauncherActivityInfo): Bitmap {
        val masked = renderer.render(info.getIcon(density))
        if (info.user == Process.myUserHandle()) return masked
        // Work-profile and cloned apps keep the system badge.
        val badged = context.packageManager.getUserBadgedIcon(
            BitmapDrawable(context.resources, masked), info.user,
        )
        return Bitmap.createBitmap(masked.width, masked.height, Bitmap.Config.ARGB_8888).also {
            badged.setBounds(0, 0, it.width, it.height)
            badged.draw(android.graphics.Canvas(it))
        }
    }

    /** Phone, messages, browser, camera; falls back to the first apps. */
    private fun pickDock(apps: List<AppEntry>): List<AppEntry> {
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        val mine = apps.filter { it.user == Process.myUserHandle() }
        val preferred = intents.mapNotNull { intent ->
            val target = intent.resolveActivity(context.packageManager)?.packageName
            mine.firstOrNull { it.component.packageName == target }
        }
        return (preferred + mine).distinctBy { it.key }.take(DOCK_SIZE)
    }

    private companion object {
        const val ICON_DP = 56
        const val DOCK_SIZE = 4
        const val MAX_CACHE_BYTES = 48L * 1024 * 1024
    }
}

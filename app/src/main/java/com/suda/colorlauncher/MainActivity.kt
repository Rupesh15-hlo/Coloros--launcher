package com.suda.colorlauncher

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks2
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suda.colorlauncher.data.AppEntry
import com.suda.colorlauncher.ui.LauncherScreen

class MainActivity : ComponentActivity() {
    private val repository get() = (application as LauncherApplication).repository
    private val homeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        setContent {
            val state by repository.state.collectAsStateWithLifecycle()
            val view = LocalView.current
            LauncherScreen(
                state = state,
                homeSignal = homeSignal.intValue,
                onLaunch = { app, bounds -> launchApp(view, app, bounds) },
                onDrawerBlur = ::setDrawerBlur,
            )
        }
    }

    /** Pressing Home while already on the launcher closes the drawer. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeSignal.intValue++
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // UI_HIDDEN fires every time an app opens, so keep the icons then.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) repository.trimCache()
    }

    /** Called only when the drawer opens or closes, never per frame. */
    private fun setDrawerBlur(open: Boolean) {
        val radius = if (open && windowManager.isCrossWindowBlurEnabled) BLUR_RADIUS_PX else 0
        window.setBackgroundBlurRadius(radius)
    }

    /** [bounds] are relative to [view]. */
    private fun launchApp(view: View, app: AppEntry, bounds: Rect) {
        val options = ActivityOptions.makeScaleUpAnimation(
            view, bounds.left, bounds.top, bounds.width(), bounds.height(),
        )
        val origin = IntArray(2).also(view::getLocationOnScreen)
        val screenBounds = Rect(bounds).apply { offset(origin[0], origin[1]) }
        try {
            repository.launch(app, screenBounds, options.toBundle())
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "App is no longer available", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Not allowed to open this app", Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val BLUR_RADIUS_PX = 60
    }
}

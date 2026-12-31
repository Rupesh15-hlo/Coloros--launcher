package com.suda.colorlauncher

import android.app.Application
import com.suda.colorlauncher.data.LauncherRepository

/** Owns the repository so loaded icons outlive Activity recreation. */
class LauncherApplication : Application() {
    val repository by lazy { LauncherRepository(this) }
}

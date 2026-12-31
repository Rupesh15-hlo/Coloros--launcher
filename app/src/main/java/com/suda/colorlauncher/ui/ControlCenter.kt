package com.suda.colorlauncher.ui

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suda.colorlauncher.system.LauncherListener
import com.suda.colorlauncher.system.Note
import com.suda.colorlauncher.system.NotificationHub

private val glass = Color.White.copy(alpha = 0.14f)
private val accent = Color(0xFF2F7BFF)
private val card = RoundedCornerShape(24.dp)
private val title = TextStyle(Color.White, 14.sp)
private val detail = TextStyle(Color.LightGray, 12.sp)

private data class SystemState(
    val wifi: Boolean = false,
    val bluetooth: Boolean = false,
    val rotate: Boolean = false,
    val canWrite: Boolean = false,
    val notificationAccess: Boolean = false,
)

private fun readState(context: Context): SystemState {
    val resolver = context.contentResolver
    val manager = context.getSystemService(NotificationManager::class.java)
    return SystemState(
        wifi = Settings.Global.getInt(resolver, Settings.Global.WIFI_ON, 0) != 0,
        bluetooth = Settings.Global.getInt(resolver, Settings.Global.BLUETOOTH_ON, 0) != 0,
        rotate = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1,
        canWrite = Settings.System.canWrite(context),
        notificationAccess = manager.isNotificationListenerAccessGranted(
            ComponentName(context, LauncherListener::class.java),
        ),
    )
}

private fun Context.open(action: String, data: Uri? = null) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (data != null) intent.data = data
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

@Composable
fun ControlCenter(
    visible: Boolean,
    notes: List<Note>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat() }
    var system by remember { mutableStateOf(SystemState()) }
    var volume by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(128f) }
    var refresh by remember { mutableStateOf(0) }

    LaunchedEffect(visible, focused, refresh) {
        system = readState(context)
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
        brightness = Settings.System.getInt(
            context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128,
        ).toFloat()
    }

    val torch = rememberTorch()
    fun askToWrite() = context.open(
        Settings.ACTION_MANAGE_WRITE_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    )

    val grouped = remember(notes) { notes.groupBy { it.packageName }.values.toList() }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Toggle("Wi-Fi", system.wifi, Modifier.weight(1f)) {
                        context.open(Settings.Panel.ACTION_WIFI)
                    }
                    Toggle("Bluetooth", system.bluetooth, Modifier.weight(1f)) {
                        context.open(Settings.ACTION_BLUETOOTH_SETTINGS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Toggle("Flashlight", torch.on, Modifier.weight(1f), torch.toggle)
                    Toggle("Auto-rotate", system.rotate, Modifier.weight(1f)) {
                        if (system.canWrite) {
                            Settings.System.putInt(
                                context.contentResolver,
                                Settings.System.ACCELEROMETER_ROTATION,
                                if (system.rotate) 0 else 1,
                            )
                            refresh++
                        } else {
                            askToWrite()
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.background(glass, card).padding(16.dp)) {
                BasicText("Brightness", style = title)
                if (system.canWrite) {
                    Slider(
                        value = brightness,
                        valueRange = 1f..255f,
                        onValueChange = {
                            brightness = it
                            val resolver = context.contentResolver
                            Settings.System.putInt(
                                resolver,
                                Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                            )
                            Settings.System.putInt(
                                resolver, Settings.System.SCREEN_BRIGHTNESS, it.toInt(),
                            )
                        },
                    )
                } else {
                    BasicText(
                        "Tap to allow brightness control",
                        style = detail,
                        modifier = Modifier.clickable { askToWrite() }.padding(vertical = 12.dp),
                    )
                }
                BasicText("Media volume", style = title)
                Slider(
                    value = volume,
                    valueRange = 0f..maxVolume,
                    onValueChange = {
                        volume = it
                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
                    },
                )
            }
        }
        if (!system.notificationAccess) {
            item {
                BasicText(
                    "Tap to allow notification access (cards, badges and media capsule)",
                    style = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent, card)
                        .clickable {
                            context.open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        }
                        .padding(16.dp),
                )
            }
        } else if (notes.any { it.clearable }) {
            item {
                BasicText(
                    "Clear all",
                    style = title,
                    modifier = Modifier
                        .clickable { NotificationHub.dismissAll() }
                        .padding(8.dp),
                )
            }
        }
        items(grouped, key = { it.first().packageName }) { group -> NoteGroup(group) }
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .livingFlowPress(onClick)
            .background(if (on) accent else glass, card)
            .padding(16.dp),
    ) {
        BasicText(label, style = title)
        BasicText(if (on) "On" else "Off", style = detail)
    }
}

@Composable
private fun NoteGroup(group: List<Note>) {
    Column(Modifier.fillMaxWidth().background(glass, card).padding(16.dp)) {
        BasicText("${group.first().appName}  ·  ${group.size}", style = detail)
        group.take(4).forEach { note ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { NotificationHub.open(note) }
                        .padding(vertical = 8.dp),
                ) {
                    BasicText(
                        note.title, style = title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        note.text, style = detail, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (note.clearable) {
                    BasicText(
                        "✕",
                        style = detail,
                        modifier = Modifier
                            .clickable { NotificationHub.dismiss(note.key) }
                            .padding(12.dp),
                    )
                }
            }
        }
    }
}

private class Torch(val on: Boolean, val toggle: () -> Unit)

@Composable
private fun rememberTorch(): Torch {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(CameraManager::class.java) }
    val cameraId = remember {
        runCatching {
            manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var on by remember { mutableStateOf(false) }
    DisposableEffect(cameraId) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId2: String, enabled: Boolean) {
                if (cameraId2 == cameraId) on = enabled
            }
        }
        manager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { manager.unregisterTorchCallback(callback) }
    }
    return Torch(on) {
        if (cameraId != null) {
            try {
                manager.setTorchMode(cameraId, !on)
            } catch (_: CameraAccessException) {
                // Camera is in use by another app.
            }
        }
    }
}

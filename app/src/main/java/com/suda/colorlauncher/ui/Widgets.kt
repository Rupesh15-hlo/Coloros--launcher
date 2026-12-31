package com.suda.colorlauncher.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

private const val LOCATION = Manifest.permission.ACCESS_COARSE_LOCATION
private const val REFRESH_MS = 30 * 60 * 1000L

/** Clock, date and weather. Tapping grants location the first time. */
@Composable
fun GlanceWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        now = System.currentTimeMillis()
        onDispose { context.unregisterReceiver(receiver) }
    }

    var granted by remember {
        mutableStateOf(
            context.checkSelfPermission(LOCATION) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val request = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted = it }

    var weather by rememberSaveable { mutableStateOf("") }
    var fetchedAt by rememberSaveable { mutableStateOf(0L) }
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(granted, focused, now / REFRESH_MS) {
        val stale = System.currentTimeMillis() - fetchedAt >= REFRESH_MS
        if (granted && focused && stale) {
            fetchWeather(context)?.let {
                weather = it
                fetchedAt = System.currentTimeMillis()
            }
        }
    }

    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(Color.White.copy(alpha = 0.16f), shape)
            .border(0.5.dp, Color.White.copy(alpha = 0.25f), shape)
            .clickable(enabled = !granted) { request.launch(LOCATION) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            DateFormat.getTimeFormat(context).format(Date(now)),
            style = TextStyle(Color.White, 30.sp, FontWeight.Light),
        )
        Column(horizontalAlignment = Alignment.End) {
            val small = TextStyle(Color.White, 13.sp)
            BasicText(DateFormat.format("EEE, d MMM", now).toString(), style = small)
            BasicText(
                when {
                    !granted -> "Tap for weather"
                    weather.isEmpty() -> "Weather unavailable"
                    else -> weather
                },
                style = small,
            )
        }
    }
}

/** Open-Meteo needs no API key. */
@SuppressLint("MissingPermission")
private suspend fun fetchWeather(context: Context): String? {
    val manager = context.getSystemService(LocationManager::class.java)
    val location = withTimeoutOrNull(10_000) {
        suspendCancellableCoroutine<Location?> { continuation ->
            try {
                manager.getCurrentLocation(
                    LocationManager.FUSED_PROVIDER, null, context.mainExecutor,
                ) { continuation.resume(it) }
            } catch (_: SecurityException) {
                continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                continuation.resume(null)
            }
        }
    } ?: return null

    return withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                    "&current=temperature_2m,weather_code",
                location.latitude,
                location.longitude,
            )
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            try {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val current = JSONObject(body).getJSONObject("current")
                val degrees = Math.round(current.getDouble("temperature_2m"))
                "$degrees°C · ${describe(current.getInt("weather_code"))}"
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}

private fun describe(code: Int) = when (code) {
    0 -> "Clear"
    1, 2, 3 -> "Cloudy"
    45, 48 -> "Fog"
    in 51..67, in 80..82 -> "Rain"
    in 71..77, 85, 86 -> "Snow"
    in 95..99 -> "Storm"
    else -> "—"
}

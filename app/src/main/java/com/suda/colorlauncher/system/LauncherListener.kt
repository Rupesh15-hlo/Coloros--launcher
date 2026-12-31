package com.suda.colorlauncher.system

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow

@Immutable
data class Note(
    val key: String,
    val packageName: String,
    val badgeKey: String,
    val appName: String,
    val title: String,
    val text: String,
    val clearable: Boolean,
    val open: PendingIntent?,
)

@Immutable
data class Media(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val controller: MediaController,
)

/** What the service publishes and the UI reads. All in memory, nothing saved. */
object NotificationHub {
    val notes = MutableStateFlow<List<Note>>(emptyList())
    val media = MutableStateFlow<Media?>(null)
    private var service: LauncherListener? = null

    fun attach(listener: LauncherListener?) {
        service = listener
    }

    fun dismiss(key: String) {
        service?.cancelNotification(key)
    }

    fun dismissAll() {
        val keys = notes.value.filter { it.clearable }.map { it.key }
        if (keys.isNotEmpty()) service?.cancelNotifications(keys.toTypedArray())
    }

    fun open(note: Note) {
        val intent = note.open ?: return
        val options = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            options.setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
            )
        }
        try {
            intent.send(options.toBundle())
        } catch (_: PendingIntent.CanceledException) {
            dismiss(note.key)
        }
    }
}

class LauncherListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var controllers: List<MediaController> = emptyList()

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishMedia()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishMedia()
        override fun onSessionDestroyed() = publishMedia()
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }

    private val sessions get() = getSystemService(MediaSessionManager::class.java)

    override fun onListenerConnected() {
        NotificationHub.attach(this)
        publishNotes()
        val component = ComponentName(this, LauncherListener::class.java)
        sessions.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
        watch(sessions.getActiveSessions(component))
    }

    override fun onListenerDisconnected() {
        sessions.removeOnActiveSessionsChangedListener(sessionsListener)
        watch(emptyList())
        NotificationHub.notes.value = emptyList()
        NotificationHub.attach(null)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = publishNotes()

    override fun onNotificationRemoved(sbn: StatusBarNotification) = publishNotes()

    private fun publishNotes() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        NotificationHub.notes.value = active
            .filter { it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
            .filter { !it.isOngoing }
            .sortedByDescending { it.postTime }
            .map(::toNote)
    }

    private fun toNote(sbn: StatusBarNotification): Note {
        val extras = sbn.notification.extras
        val appName = runCatching {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(sbn.packageName, 0),
            ).toString()
        }.getOrDefault(sbn.packageName)
        return Note(
            key = sbn.key,
            packageName = sbn.packageName,
            badgeKey = "${sbn.packageName}/${sbn.user.hashCode()}",
            appName = appName,
            title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            clearable = sbn.isClearable,
            open = sbn.notification.contentIntent,
        )
    }

    private fun watch(active: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(mediaCallback) }
        controllers = active
        controllers.forEach { it.registerCallback(mediaCallback, handler) }
        publishMedia()
    }

    private fun publishMedia() {
        val current = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        }
        NotificationHub.media.value = current?.let { controller ->
            val data = controller.metadata
            Media(
                title = data?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = data?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                art = data?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: data?.getBitmap(MediaMetadata.METADATA_KEY_ART),
                playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING,
                controller = controller,
            )
        }
    }
}

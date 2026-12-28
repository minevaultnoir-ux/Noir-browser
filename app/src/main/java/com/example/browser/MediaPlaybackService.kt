package com.example.browser

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Lightweight foreground service used ONLY while HTML5 video or audio is actively playing.
 * Shows lock-screen / notification Play-Pause and Stop controls and stops immediately when ended.
 */
class MediaPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_STOP -> {
                lastTitle = null
                lastPlaying = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                sendBroadcast(Intent(BROADCAST_CONTROL).setPackage(packageName).putExtra(EXTRA_CMD, CMD_TOGGLE))
                return START_NOT_STICKY
            }
            ACTION_DISMISS -> {
                lastTitle = null
                lastPlaying = null
                sendBroadcast(Intent(BROADCAST_CONTROL).setPackage(packageName).putExtra(EXTRA_CMD, CMD_STOP))
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.media_now_playing)
                val playing = intent?.getBooleanExtra(EXTRA_PLAYING, true) ?: true
                val notification = buildNotification(title, playing)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(title: String, playing: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, MediaPlaybackService::class.java).setAction(ACTION_DISMISS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = getString(if (playing) R.string.media_now_playing else R.string.media_paused)
        val toggleLabel = getString(if (playing) R.string.cd_media_pause else R.string.cd_media_play)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(statusText)
            .setContentIntent(openIntent)
            .setOngoing(playing)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                toggleLabel,
                toggleIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.msg_close),
                stopIntent
            )
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.media_now_playing),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { setShowBadge(false) }
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "noir_media_playback"
        const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.action.MEDIA_START"
        const val ACTION_STOP = "com.example.action.MEDIA_STOP"
        const val ACTION_TOGGLE = "com.example.action.MEDIA_TOGGLE"
        const val ACTION_DISMISS = "com.example.action.MEDIA_DISMISS"
        const val BROADCAST_CONTROL = "com.example.broadcast.MEDIA_CONTROL"
        const val EXTRA_TITLE = "title"
        const val EXTRA_PLAYING = "playing"
        const val EXTRA_CMD = "cmd"
        const val CMD_TOGGLE = "toggle"
        const val CMD_STOP = "stop"

        @Volatile private var lastTitle: String? = null
        @Volatile private var lastPlaying: Boolean? = null

        fun update(context: Context, title: String, playing: Boolean) {
            if (lastTitle == title && lastPlaying == playing) return
            lastTitle = title
            lastPlaying = playing
            runCatching {
                val intent = Intent(context, MediaPlaybackService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_PLAYING, playing)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            if (lastTitle == null && lastPlaying == null) return
            lastTitle = null
            lastPlaying = null
            runCatching {
                context.stopService(Intent(context, MediaPlaybackService::class.java))
            }
        }
    }
}

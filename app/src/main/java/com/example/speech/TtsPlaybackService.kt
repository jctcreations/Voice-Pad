package com.example.speech

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object PlaybackNotificationBridge {
    interface Listener {
        fun onNotificationPlayPause()
        fun onNotificationNext()
        fun onNotificationStop()
    }

    @Volatile
    var listener: Listener? = null

    fun syncState(
        context: Context,
        isSpeaking: Boolean,
        isPaused: Boolean,
        subtitle: String
    ) {
        val intent = Intent(context, TtsPlaybackService::class.java).apply {
            action = when {
                isSpeaking -> TtsPlaybackService.ACTION_UPDATE_PLAYING
                isPaused -> TtsPlaybackService.ACTION_UPDATE_PAUSED
                else -> TtsPlaybackService.ACTION_STOP_SERVICE
            }
            putExtra(TtsPlaybackService.EXTRA_SUBTITLE, subtitle)
        }
        runCatching {
            if (isSpeaking || isPaused) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

class TtsPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSession(this, "VoicePadPlaybackSession")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> PlaybackNotificationBridge.listener?.onNotificationPlayPause()
            ACTION_NEXT -> PlaybackNotificationBridge.listener?.onNotificationNext()
            ACTION_STOP -> {
                PlaybackNotificationBridge.listener?.onNotificationStop()
                stopForegroundCompat()
                stopSelf()
            }
            ACTION_STOP_SERVICE -> {
                stopForegroundCompat()
                stopSelf()
            }
            ACTION_UPDATE_PLAYING -> {
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
                showPlaybackNotification(isPlaying = true, subtitle = subtitle)
            }
            ACTION_UPDATE_PAUSED -> {
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
                showPlaybackNotification(isPlaying = false, subtitle = subtitle)
            }
        }
        return START_NOT_STICKY
    }

    private fun showPlaybackNotification(isPlaying: Boolean, subtitle: String) {
        mediaSession?.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_STOP
                )
                .setState(
                    if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                    1.0f
                )
                .build()
        )

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TtsPlaybackService::class.java).setAction(ACTION_TOGGLE_PLAY_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, TtsPlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, TtsPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseLabel = if (isPlaying) getString(R.string.action_pause) else getString(R.string.action_resume)
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.playback_notif_title))
            .setContentText(subtitle.ifBlank { getString(R.string.tts_status_speaking) })
            .setContentIntent(openAppIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .addAction(
                Notification.Action.Builder(playPauseIcon, playPauseLabel, playPauseIntent).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    getString(R.string.action_next_sentence),
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    getString(R.string.action_stop),
                    stopIntent
                ).build()
            )
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )

        startForeground(NOTIFICATION_ID, builder.build())
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.playback_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "voicepad_playback"
        private const val NOTIFICATION_ID = 4092

        const val ACTION_UPDATE_PLAYING = "com.example.action.UPDATE_PLAYING"
        const val ACTION_UPDATE_PAUSED = "com.example.action.UPDATE_PAUSED"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.action.NEXT"
        const val ACTION_STOP = "com.example.action.STOP"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_SERVICE"
        const val EXTRA_SUBTITLE = "extra_subtitle"
    }
}

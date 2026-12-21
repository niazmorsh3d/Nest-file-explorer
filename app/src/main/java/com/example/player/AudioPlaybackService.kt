package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AudioPlaybackService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var audioPlayer: AudioPlayerManager
  private lateinit var notificationManager: NotificationManager
  private lateinit var mediaSession: MediaSession
  private var isForegroundStarted = false
  private var lastTrackPath: String? = null
  private var lastIsPlaying: Boolean? = null
  private var lastMetaDuration: Int = -1

  override fun onCreate() {
    super.onCreate()
    audioPlayer = AudioPlayerManager.getInstance(applicationContext)
    notificationManager = getSystemService(NotificationManager::class.java)
    createNotificationChannel()

    mediaSession = MediaSession(this, "FileManagerAudioSession").apply {
      setCallback(object : MediaSession.Callback() {
        override fun onPlay() {
          audioPlayer.play()
        }

        override fun onPause() {
          audioPlayer.pause()
        }

        override fun onSkipToNext() {
          audioPlayer.playNext()
        }

        override fun onSkipToPrevious() {
          audioPlayer.playPrevious()
        }

        override fun onSeekTo(pos: Long) {
          audioPlayer.seekTo(pos.toInt())
        }

        override fun onStop() {
          stopServiceAndPlayer()
        }
      })
      isActive = true
    }

    serviceScope.launch {
      audioPlayer.state.collect { state ->
        if (state.currentTrack == null) {
          if (isForegroundStarted) {
            stopForegroundSafely()
            stopSelf()
          }
          return@collect
        }

        updateMediaSession(state)

        val trackChanged = state.currentTrack?.path != lastTrackPath
        val playStateChanged = state.isPlaying != lastIsPlaying
        val durationChanged = state.durationMs != lastMetaDuration && state.durationMs > 0
        if (trackChanged || playStateChanged || durationChanged || !isForegroundStarted) {
          lastTrackPath = state.currentTrack?.path
          lastIsPlaying = state.isPlaying
          lastMetaDuration = state.durationMs
          postOrUpdateNotification(state)
        }
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_TOGGLE_PLAY_PAUSE -> {
        ensureForegroundImmediate()
        audioPlayer.togglePlayPause()
      }
      ACTION_NEXT -> {
        ensureForegroundImmediate()
        audioPlayer.playNext()
      }
      ACTION_PREVIOUS -> {
        ensureForegroundImmediate()
        audioPlayer.playPrevious()
      }
      ACTION_STOP -> {
        stopServiceAndPlayer()
        return START_NOT_STICKY
      }
      else -> {
        ensureForegroundImmediate()
      }
    }
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    mediaSession.isActive = false
    mediaSession.release()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun ensureForegroundImmediate() {
    val state = audioPlayer.state.value
    updateMediaSession(state)
    postOrUpdateNotification(state)
  }

  private fun stopServiceAndPlayer() {
    audioPlayer.stopAndDismiss()
    stopForegroundSafely()
    stopSelf()
  }

  private fun stopForegroundSafely() {
    isForegroundStarted = false
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    notificationManager.cancel(NOTIFICATION_ID)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "Music Player",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "Background audio playback controls"
        setShowBadge(false)
      }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun updateMediaSession(state: AudioPlayerState) {
    val track = state.currentTrack
    if (track != null) {
      val metadata = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, track.name.substringBeforeLast('.'))
        .putString(MediaMetadata.METADATA_KEY_ARTIST, track.file.parentFile?.name ?: "Nest")
        .putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs.toLong().coerceAtLeast(0L))
        .build()
      mediaSession.setMetadata(metadata)
    }

    val pbState = PlaybackState.Builder()
      .setActions(
        PlaybackState.ACTION_PLAY or
          PlaybackState.ACTION_PAUSE or
          PlaybackState.ACTION_PLAY_PAUSE or
          PlaybackState.ACTION_SKIP_TO_NEXT or
          PlaybackState.ACTION_SKIP_TO_PREVIOUS or
          PlaybackState.ACTION_SEEK_TO or
          PlaybackState.ACTION_STOP
      )
      .setState(
        if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
        state.positionMs.toLong().coerceAtLeast(0L),
        if (state.isPlaying) state.playbackSpeed else 0f,
      )
      .build()
    mediaSession.setPlaybackState(pbState)
  }

  private fun postOrUpdateNotification(state: AudioPlayerState) {
    val notification = buildNotification(state)
    if (!isForegroundStarted) {
      try {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
          0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        isForegroundStarted = true
      } catch (_: Exception) {
        notificationManager.notify(NOTIFICATION_ID, notification)
      }
    } else {
      notificationManager.notify(NOTIFICATION_ID, notification)
    }
  }

  private fun buildNotification(state: AudioPlayerState): Notification {
    val track = state.currentTrack
    val title = track?.name?.substringBeforeLast('.') ?: "Audio Player"
    val subtitle = track?.file?.parentFile?.name ?: "Playing in background"

    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPi = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val prevAction = Notification.Action.Builder(
      Icon.createWithResource(this, R.drawable.ic_notif_prev),
      "Previous",
      servicePendingIntent(ACTION_PREVIOUS, 1),
    ).build()

    val toggleAction = Notification.Action.Builder(
      Icon.createWithResource(
        this,
        if (state.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play,
      ),
      if (state.isPlaying) "Pause" else "Play",
      servicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 2),
    ).build()

    val nextAction = Notification.Action.Builder(
      Icon.createWithResource(this, R.drawable.ic_notif_next),
      "Next",
      servicePendingIntent(ACTION_NEXT, 3),
    ).build()

    val closeAction = Notification.Action.Builder(
      Icon.createWithResource(this, R.drawable.ic_notif_close),
      "Close",
      servicePendingIntent(ACTION_STOP, 4),
    ).build()

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(this)
    }

    val mediaStyle = Notification.MediaStyle()
      .setMediaSession(mediaSession.sessionToken)
      .setShowActionsInCompactView(0, 1, 2)

    return builder
      .setSmallIcon(R.drawable.ic_music_notification)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setContentIntent(contentPi)
      .setStyle(mediaStyle)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setOngoing(state.isPlaying)
      .setOnlyAlertOnce(true)
      .addAction(prevAction)
      .addAction(toggleAction)
      .addAction(nextAction)
      .addAction(closeAction)
      .build()
  }

  private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, AudioPlaybackService::class.java).apply {
      this.action = action
    }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  companion object {
    private const val CHANNEL_ID = "file_manager_audio_playback"
    private const val NOTIFICATION_ID = 4102

    const val ACTION_SYNC = "com.example.player.ACTION_SYNC"
    const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.player.ACTION_TOGGLE_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.player.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.example.player.ACTION_PREVIOUS"
    const val ACTION_STOP = "com.example.player.ACTION_STOP"
  }
}

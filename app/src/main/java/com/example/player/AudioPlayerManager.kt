package com.example.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.FileItem
import java.io.FileInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RepeatMode {
  OFF,
  ALL,
  ONE,
}

data class AudioPlayerState(
  val playlist: List<FileItem> = emptyList(),
  val currentIndex: Int = -1,
  val isPlaying: Boolean = false,
  val positionMs: Int = 0,
  val durationMs: Int = 0,
  val playbackSpeed: Float = 1.0f,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val isShuffle: Boolean = false,
  val isExpanded: Boolean = false,
  val errorMessage: String? = null,
) {
  val currentTrack: FileItem?
    get() = playlist.getOrNull(currentIndex)
}

class AudioPlayerManager private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

  private val _state = MutableStateFlow(AudioPlayerState())
  val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null
  private var focusRequest: AudioFocusRequest? = null
  private var pausedForTransientLoss = false
  private var headsetListenersRegistered = false
  private var lastHeadsetState: Int? = null
  private var audioDeviceBaselineReady = false
  private val mainHandler = Handler(Looper.getMainLooper())

  private val headsetReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      when (intent?.action) {
        AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
          pauseForHeadsetChange()
        }
        Intent.ACTION_HEADSET_PLUG -> {
          if (isInitialStickyBroadcast) {
            if (intent.hasExtra("state")) {
              lastHeadsetState = intent.getIntExtra("state", -1)
            }
            return
          }
          val state = intent.getIntExtra("state", -1)
          if (state == 0 || state == 1) {
            val prev = lastHeadsetState
            lastHeadsetState = state
            if (prev == null || prev != state) {
              pauseForHeadsetChange()
            }
          }
        }
      }
    }
  }

  private val audioDeviceCallback = object : AudioDeviceCallback() {
    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
      if (!audioDeviceBaselineReady) return
      if (addedDevices.orEmpty().any { isExternalHeadsetDevice(it) }) {
        pauseForHeadsetChange()
      }
    }

    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
      if (!audioDeviceBaselineReady) return
      if (removedDevices.orEmpty().any { isExternalHeadsetDevice(it) }) {
        pauseForHeadsetChange()
      }
    }
  }

  private fun isExternalHeadsetDevice(info: AudioDeviceInfo): Boolean {
    if (!info.isSink) return false
    return when (info.type) {
      AudioDeviceInfo.TYPE_WIRED_HEADSET,
      AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
      AudioDeviceInfo.TYPE_USB_HEADSET,
      AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
      AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
      else -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          info.type == AudioDeviceInfo.TYPE_BLE_HEADSET || info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        } else {
          false
        }
      }
    }
  }

  private fun pauseForHeadsetChange() {
    mainHandler.post {
      if (_state.value.isPlaying) {
        pausedForTransientLoss = false
        pausePlaybackOnly()
      }
    }
  }

  private fun registerHeadsetListeners() {
    if (headsetListenersRegistered) return
    headsetListenersRegistered = true
    lastHeadsetState = null
    audioDeviceBaselineReady = false
    try {
      val filter = IntentFilter().apply {
        addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        addAction(Intent.ACTION_HEADSET_PLUG)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        appContext.registerReceiver(headsetReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
      } else {
        @Suppress("UnspecifiedRegisterReceiverFlag")
        appContext.registerReceiver(headsetReceiver, filter)
      }
    } catch (_: Exception) {
    }
    try {
      audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
      mainHandler.postDelayed({ audioDeviceBaselineReady = true }, 400L)
    } catch (_: Exception) {
    }
  }

  private fun unregisterHeadsetListeners() {
    if (!headsetListenersRegistered) return
    headsetListenersRegistered = false
    audioDeviceBaselineReady = false
    lastHeadsetState = null
    try {
      appContext.unregisterReceiver(headsetReceiver)
    } catch (_: Exception) {
    }
    try {
      audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
    } catch (_: Exception) {
    }
  }

  private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
    when (change) {
      AudioManager.AUDIOFOCUS_LOSS -> {
        pausedForTransientLoss = false
        pausePlaybackOnly()
      }
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
        if (_state.value.isPlaying) {
          pausedForTransientLoss = true
          pausePlaybackOnly()
        }
      }
      AudioManager.AUDIOFOCUS_GAIN -> {
        if (pausedForTransientLoss) {
          pausedForTransientLoss = false
          resumePlaybackOnly()
        }
      }
    }
  }

  fun playTrack(track: FileItem, playlist: List<FileItem>, expandPlayer: Boolean = true) {
    val queue = if (playlist.any { it.path == track.path }) playlist else listOf(track)
    val index = queue.indexOfFirst { it.path == track.path }.coerceAtLeast(0)
    _state.update {
      it.copy(
        playlist = queue,
        currentIndex = index,
        isExpanded = expandPlayer,
        errorMessage = null,
      )
    }
    startMediaPlayer(track)
  }

  private fun startMediaPlayer(track: FileItem) {
    releasePlayerOnly()
    registerHeadsetListeners()
    requestAudioFocus()
    syncPlaybackService()
    try {
      val mp = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .build()
        )
        if (track.contentUri != null && (!track.file.exists() || !track.file.canRead())) {
          setDataSource(appContext, track.contentUri)
        } else {
          try {
            setDataSource(track.path)
          } catch (_: Exception) {
            try {
              if (track.contentUri != null) {
                setDataSource(appContext, track.contentUri)
              } else {
                FileInputStream(track.file).use { fis ->
                  setDataSource(fis.fd)
                }
              }
            } catch (_: Exception) {
              setDataSource(appContext, track.contentUri ?: Uri.fromFile(track.file))
            }
          }
        }
        setOnPreparedListener { player ->
          val speed = _state.value.playbackSpeed
          if (speed != 1.0f) {
            try {
              player.playbackParams = player.playbackParams.setSpeed(speed)
            } catch (_: Exception) {
            }
          }
          player.start()
          _state.update {
            it.copy(
              isPlaying = true,
              durationMs = player.duration.coerceAtLeast(0),
              positionMs = 0,
              errorMessage = null,
            )
          }
          startProgressTicker()
          syncPlaybackService()
        }
        setOnCompletionListener {
          handleTrackCompleted()
        }
        setOnErrorListener { _, what, extra ->
          _state.update {
            it.copy(
              isPlaying = false,
              errorMessage = "Unable to play ${track.name} (code $what/$extra)",
            )
          }
          true
        }
        prepareAsync()
      }
      mediaPlayer = mp
    } catch (e: Exception) {
      _state.update {
        it.copy(
          isPlaying = false,
          errorMessage = e.localizedMessage ?: "Failed to load audio file",
        )
      }
    }
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob = scope.launch {
      while (isActive) {
        val mp = mediaPlayer
        if (mp != null && _state.value.isPlaying) {
          try {
            _state.update {
              it.copy(
                positionMs = mp.currentPosition.coerceAtLeast(0),
                durationMs = mp.duration.coerceAtLeast(it.durationMs),
              )
            }
          } catch (_: Exception) {
          }
        }
        delay(250)
      }
    }
  }

  private fun handleTrackCompleted() {
    val cur = _state.value
    when (cur.repeatMode) {
      RepeatMode.ONE -> {
        cur.currentTrack?.let { startMediaPlayer(it) }
      }
      RepeatMode.ALL -> {
        playNext(forceWrap = true)
      }
      RepeatMode.OFF -> {
        if (cur.currentIndex + 1 < cur.playlist.size || cur.isShuffle) {
          playNext(forceWrap = false)
        } else {
          _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
        }
      }
    }
  }

  fun togglePlayPause() {
    val mp = mediaPlayer
    if (mp == null) {
      _state.value.currentTrack?.let { startMediaPlayer(it) }
      return
    }
    try {
      if (mp.isPlaying) {
        pausedForTransientLoss = false
        pausePlaybackOnly()
      } else {
        requestAudioFocus()
        resumePlaybackOnly()
      }
    } catch (_: Exception) {
    }
  }

  fun play() {
    if (_state.value.isPlaying) return
    val mp = mediaPlayer
    if (mp == null) {
      _state.value.currentTrack?.let { startMediaPlayer(it) }
    } else {
      requestAudioFocus()
      resumePlaybackOnly()
    }
  }

  fun pause() {
    if (_state.value.isPlaying) {
      pausedForTransientLoss = false
      pausePlaybackOnly()
    }
  }

  private fun pausePlaybackOnly() {
    try {
      mediaPlayer?.let { if (it.isPlaying) it.pause() }
      _state.update { it.copy(isPlaying = false) }
      syncPlaybackService()
    } catch (_: Exception) {
    }
  }

  private fun resumePlaybackOnly() {
    try {
      registerHeadsetListeners()
      mediaPlayer?.let {
        it.start()
        _state.update { s -> s.copy(isPlaying = true) }
        startProgressTicker()
        syncPlaybackService()
      }
    } catch (_: Exception) {
    }
  }

  fun seekTo(positionMs: Int) {
    val mp = mediaPlayer ?: return
    try {
      val clamped = positionMs.coerceIn(0, _state.value.durationMs)
      mp.seekTo(clamped)
      _state.update { it.copy(positionMs = clamped) }
    } catch (_: Exception) {
    }
  }

  fun playNext(forceWrap: Boolean = true) {
    val cur = _state.value
    if (cur.playlist.isEmpty()) return
    val nextIdx = if (cur.isShuffle && cur.playlist.size > 1) {
      val candidates = cur.playlist.indices.filter { it != cur.currentIndex }
      candidates.random()
    } else if (cur.currentIndex + 1 < cur.playlist.size) {
      cur.currentIndex + 1
    } else if (forceWrap || cur.repeatMode == RepeatMode.ALL) {
      0
    } else {
      return
    }
    val nextTrack = cur.playlist[nextIdx]
    _state.update { it.copy(currentIndex = nextIdx) }
    startMediaPlayer(nextTrack)
  }

  fun playPrevious() {
    val cur = _state.value
    if (cur.playlist.isEmpty()) return
    if (cur.positionMs > 3000) {
      seekTo(0)
      return
    }
    val prevIdx = if (cur.currentIndex - 1 >= 0) cur.currentIndex - 1 else cur.playlist.lastIndex
    val prevTrack = cur.playlist[prevIdx]
    _state.update { it.copy(currentIndex = prevIdx) }
    startMediaPlayer(prevTrack)
  }

  fun cycleRepeatMode() {
    _state.update {
      val next = when (it.repeatMode) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
      }
      it.copy(repeatMode = next)
    }
  }

  fun toggleShuffle() {
    _state.update { it.copy(isShuffle = !it.isShuffle) }
  }

  fun cyclePlaybackSpeed() {
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val cur = _state.value.playbackSpeed
    val nextIdx = (speeds.indexOfFirst { it == cur } + 1) % speeds.size
    val newSpeed = speeds[nextIdx]
    _state.update { it.copy(playbackSpeed = newSpeed) }
    try {
      mediaPlayer?.let { mp ->
        val wasPlaying = mp.isPlaying
        mp.playbackParams = mp.playbackParams.setSpeed(newSpeed)
        if (!wasPlaying) mp.pause()
      }
    } catch (_: Exception) {
    }
  }

  fun setExpanded(expanded: Boolean) {
    _state.update { it.copy(isExpanded = expanded) }
  }

  fun stopAndDismiss() {
    pausedForTransientLoss = false
    unregisterHeadsetListeners()
    releasePlayerOnly()
    abandonAudioFocus()
    _state.value = AudioPlayerState()
    try {
      appContext.stopService(Intent(appContext, AudioPlaybackService::class.java))
    } catch (_: Exception) {
    }
  }

  private fun syncPlaybackService() {
    if (_state.value.currentTrack == null) return
    val intent = Intent(appContext, AudioPlaybackService::class.java).apply {
      action = AudioPlaybackService.ACTION_SYNC
    }
    try {
      ContextCompat.startForegroundService(appContext, intent)
    } catch (_: Exception) {
    }
  }

  private fun requestAudioFocus() {
    val am = audioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setOnAudioFocusChangeListener(focusListener)
        .build()
        .also { focusRequest = it }
      am.requestAudioFocus(req)
    } else {
      @Suppress("DEPRECATION")
      am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
    }
  }

  private fun abandonAudioFocus() {
    val am = audioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { am.abandonAudioFocusRequest(it) }
    } else {
      @Suppress("DEPRECATION")
      am.abandonAudioFocus(focusListener)
    }
  }

  private fun releasePlayerOnly() {
    progressJob?.cancel()
    progressJob = null
    try {
      mediaPlayer?.stop()
    } catch (_: Exception) {
    }
    try {
      mediaPlayer?.release()
    } catch (_: Exception) {
    }
    mediaPlayer = null
  }

  companion object {
    @Volatile
    private var INSTANCE: AudioPlayerManager? = null

    fun getInstance(context: Context): AudioPlayerManager =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: AudioPlayerManager(context.applicationContext).also { INSTANCE = it }
      }
  }
}

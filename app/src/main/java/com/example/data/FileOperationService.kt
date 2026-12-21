package com.example.data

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
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Shared process-wide bridge between [com.example.ui.MainViewModel] and [FileOperationService]
 * so Copy/Move and ZIP progress stay live in notifications when minimized and reappear on tap.
 */
object FileOperationController {
  private val _transferProgress = MutableStateFlow<FileTransferProgress?>(null)
  val transferProgress: StateFlow<FileTransferProgress?> = _transferProgress.asStateFlow()

  private val _isTransferMinimized = MutableStateFlow(false)
  val isTransferMinimized: StateFlow<Boolean> = _isTransferMinimized.asStateFlow()

  private val _zipProgress = MutableStateFlow<FileTransferProgress?>(null)
  val zipProgress: StateFlow<FileTransferProgress?> = _zipProgress.asStateFlow()

  private val _isZipMinimized = MutableStateFlow(false)
  val isZipMinimized: StateFlow<Boolean> = _isZipMinimized.asStateFlow()

  @Volatile
  private var onCancelTransfer: (() -> Unit)? = null

  @Volatile
  private var onCancelZip: (() -> Unit)? = null

  fun registerCancelHandlers(
    cancelTransfer: () -> Unit,
    cancelZip: () -> Unit,
  ) {
    onCancelTransfer = cancelTransfer
    onCancelZip = cancelZip
  }

  fun updateTransfer(progress: FileTransferProgress?) {
    _transferProgress.value = progress
    if (progress == null) {
      _isTransferMinimized.value = false
    }
  }

  fun setTransferMinimized(context: Context, minimized: Boolean) {
    if (_transferProgress.value == null && minimized) return
    _isTransferMinimized.value = minimized
    if (minimized) {
      FileOperationService.sync(context)
    }
  }

  fun updateZip(progress: FileTransferProgress?) {
    _zipProgress.value = progress
    if (progress == null) {
      _isZipMinimized.value = false
    }
  }

  fun setZipMinimized(context: Context, minimized: Boolean) {
    if (_zipProgress.value == null && minimized) return
    _isZipMinimized.value = minimized
    if (minimized) {
      FileOperationService.sync(context)
    }
  }

  fun cancelTransfer() {
    onCancelTransfer?.invoke()
  }

  fun cancelZip() {
    onCancelZip?.invoke()
  }

  fun expandFromNotification(op: String?) {
    when (op) {
      FileOperationService.OP_TRANSFER -> _isTransferMinimized.value = false
      FileOperationService.OP_ZIP -> _isZipMinimized.value = false
    }
  }
}

class FileOperationService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var notificationManager: NotificationManager
  private var foregroundNotifId: Int? = null
  private var lastTransferPostMs = 0L
  private var lastZipPostMs = 0L
  private var transferShown = false
  private var zipShown = false

  override fun onCreate() {
    super.onCreate()
    notificationManager = getSystemService(NotificationManager::class.java)
    createChannels()

    serviceScope.launch {
      combine(
        FileOperationController.transferProgress,
        FileOperationController.isTransferMinimized,
        FileOperationController.zipProgress,
        FileOperationController.isZipMinimized,
      ) { transfer, transferMin, zip, zipMin ->
        Quad(transfer, transferMin, zip, zipMin)
      }.collect { (transfer, transferMin, zip, zipMin) ->
        val showTransfer = transfer != null && transferMin
        val showZip = zip != null && zipMin
        val now = System.currentTimeMillis()

        if (showTransfer && transfer != null) {
          val notif = buildProgressNotification(
            progress = transfer,
            opKey = OP_TRANSFER,
            cancelAction = ACTION_CANCEL_TRANSFER,
            requestCodeBase = 100,
          )
          if (foregroundNotifId == null) {
            startForegroundSafely(NOTIF_TRANSFER, notif)
            lastTransferPostMs = now
            transferShown = true
          } else if (!transferShown || now - lastTransferPostMs >= UPDATE_THROTTLE_MS || transfer.fraction >= 1f) {
            notifySafely(NOTIF_TRANSFER, notif)
            lastTransferPostMs = now
            transferShown = true
          }
        } else if (transferShown) {
          transferShown = false
          if (foregroundNotifId != NOTIF_TRANSFER) {
            notificationManager.cancel(NOTIF_TRANSFER)
          }
        }

        if (showZip && zip != null) {
          val notif = buildProgressNotification(
            progress = zip,
            opKey = OP_ZIP,
            cancelAction = ACTION_CANCEL_ZIP,
            requestCodeBase = 200,
          )
          if (foregroundNotifId == null) {
            startForegroundSafely(NOTIF_ZIP, notif)
            lastZipPostMs = now
            zipShown = true
          } else if (!zipShown || now - lastZipPostMs >= UPDATE_THROTTLE_MS || zip.fraction >= 1f) {
            notifySafely(NOTIF_ZIP, notif)
            lastZipPostMs = now
            zipShown = true
          }
        } else if (zipShown) {
          zipShown = false
          if (foregroundNotifId != NOTIF_ZIP) {
            notificationManager.cancel(NOTIF_ZIP)
          }
        }

        // If the notification acting as foreground anchor is no longer needed, swap or stop.
        if (!showTransfer && !showZip) {
          stopForegroundAndSelf()
        } else if (foregroundNotifId == NOTIF_TRANSFER && !showTransfer && showZip && zip != null) {
          val replacement = buildProgressNotification(zip, OP_ZIP, ACTION_CANCEL_ZIP, 200)
          startForegroundSafely(NOTIF_ZIP, replacement)
        } else if (foregroundNotifId == NOTIF_ZIP && !showZip && showTransfer && transfer != null) {
          val replacement = buildProgressNotification(transfer, OP_TRANSFER, ACTION_CANCEL_TRANSFER, 100)
          startForegroundSafely(NOTIF_TRANSFER, replacement)
        }
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_CANCEL_TRANSFER -> FileOperationController.cancelTransfer()
      ACTION_CANCEL_ZIP -> FileOperationController.cancelZip()
      ACTION_SYNC -> ensureForegroundIfMinimized()
    }
    return START_NOT_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun ensureForegroundIfMinimized() {
    val t = FileOperationController.transferProgress.value
    val tMin = FileOperationController.isTransferMinimized.value
    val z = FileOperationController.zipProgress.value
    val zMin = FileOperationController.isZipMinimized.value
    when {
      z != null && zMin -> {
        val notif = buildProgressNotification(z, OP_ZIP, ACTION_CANCEL_ZIP, 200)
        startForegroundSafely(NOTIF_ZIP, notif)
        zipShown = true
      }
      t != null && tMin -> {
        val notif = buildProgressNotification(t, OP_TRANSFER, ACTION_CANCEL_TRANSFER, 100)
        startForegroundSafely(NOTIF_TRANSFER, notif)
        transferShown = true
      }
      else -> stopForegroundAndSelf()
    }
  }

  private fun startForegroundSafely(id: Int, notification: Notification) {
    try {
      val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
      } else {
        0
      }
      ServiceCompat.startForeground(this, id, notification, fgsType)
      foregroundNotifId = id
    } catch (_: Exception) {
      notifySafely(id, notification)
    }
  }

  private fun notifySafely(id: Int, notification: Notification) {
    try {
      notificationManager.notify(id, notification)
    } catch (_: Exception) {
    }
  }

  private fun stopForegroundAndSelf() {
    if (foregroundNotifId != null) {
      foregroundNotifId = null
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
    notificationManager.cancel(NOTIF_TRANSFER)
    notificationManager.cancel(NOTIF_ZIP)
    stopSelf()
  }

  private fun buildProgressNotification(
    progress: FileTransferProgress,
    opKey: String,
    cancelAction: String,
    requestCodeBase: Int,
  ): Notification {
    val percent = (progress.fraction * 100f).toInt().coerceIn(0, 100)
    val titlePrefix = when (progress.kind) {
      FileOperationKind.ZIP -> if (progress.label.isNotBlank()) "Zipping ${progress.label}" else "Creating ZIP"
      FileOperationKind.MOVE -> "Moving files"
      FileOperationKind.COPY -> "Copying files"
    }
    val title = "$titlePrefix • $percent%"

    val sizePart = if (progress.totalBytes > 0L) {
      "${FileRepository.formatBytes(progress.copiedBytes)} / ${FileRepository.formatBytes(progress.totalBytes)}"
    } else {
      "${progress.completedFiles} / ${progress.totalFiles} file(s)"
    }
    val speedPart = FileRepository.formatSpeed(progress.speedBytesPerSec)
    val contentText = "$sizePart • $speedPart"

    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_EXPAND_OP, opKey)
    }
    val openPi = PendingIntent.getActivity(
      this,
      requestCodeBase + 1,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val cancelIntent = Intent(this, FileOperationService::class.java).apply {
      action = cancelAction
    }
    val cancelPi = PendingIntent.getService(
      this,
      requestCodeBase + 2,
      cancelIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val subText = if (progress.currentFileName.isNotBlank()) {
      "${progress.currentFileName} (${progress.completedFiles}/${progress.totalFiles})"
    } else {
      "${progress.completedFiles}/${progress.totalFiles} file(s)"
    }

    return NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
      .setSmallIcon(R.drawable.ic_file_op_notification)
      .setContentTitle(title)
      .setContentText(contentText)
      .setSubText("Tap to open")
      .setStyle(NotificationCompat.BigTextStyle().bigText("$contentText\n$subText"))
      .setProgress(100, percent, progress.totalBytes <= 0L && progress.completedFiles == 0)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_PROGRESS)
      .setContentIntent(openPi)
      .addAction(R.drawable.ic_notif_close, "Cancel", cancelPi)
      .build()
  }

  private fun createChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val progressChannel = NotificationChannel(
        CHANNEL_PROGRESS_ID,
        "File Operations",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = "Live progress for Copy, Move, and ZIP operations"
        setShowBadge(false)
      }
      val doneChannel = NotificationChannel(
        CHANNEL_DONE_ID,
        "Completed File Operations",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "Summary notifications when background file operations finish"
      }
      notificationManager.createNotificationChannel(progressChannel)
      notificationManager.createNotificationChannel(doneChannel)
    }
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

  companion object {
    private const val CHANNEL_PROGRESS_ID = "file_operations_progress"
    private const val CHANNEL_DONE_ID = "file_operations_done"
    private const val NOTIF_TRANSFER = 4201
    private const val NOTIF_ZIP = 4202
    private const val NOTIF_TRANSFER_DONE = 4203
    private const val NOTIF_ZIP_DONE = 4204
    private const val UPDATE_THROTTLE_MS = 300L

    const val ACTION_SYNC = "com.example.data.ACTION_OP_SYNC"
    const val ACTION_CANCEL_TRANSFER = "com.example.data.ACTION_CANCEL_TRANSFER"
    const val ACTION_CANCEL_ZIP = "com.example.data.ACTION_CANCEL_ZIP"

    const val EXTRA_EXPAND_OP = "extra_expand_file_op"
    const val OP_TRANSFER = "transfer"
    const val OP_ZIP = "zip"

    fun sync(context: Context) {
      val intent = Intent(context, FileOperationService::class.java).apply {
        action = ACTION_SYNC
      }
      try {
        ContextCompat.startForegroundService(context, intent)
      } catch (_: Exception) {
        try {
          context.startService(intent)
        } catch (_: Exception) {
        }
      }
    }

    fun postCompletionNotification(
      context: Context,
      isZip: Boolean,
      title: String,
      message: String,
    ) {
      val nm = context.getSystemService(NotificationManager::class.java) ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
          CHANNEL_DONE_ID,
          "Completed File Operations",
          NotificationManager.IMPORTANCE_DEFAULT,
        )
        nm.createNotificationChannel(channel)
      }
      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pi = PendingIntent.getActivity(
        context,
        if (isZip) 302 else 301,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      val notif = NotificationCompat.Builder(context, CHANNEL_DONE_ID)
        .setSmallIcon(R.drawable.ic_file_op_notification)
        .setContentTitle(title)
        .setContentText(message)
        .setAutoCancel(true)
        .setContentIntent(pi)
        .build()
      try {
        nm.notify(if (isZip) NOTIF_ZIP_DONE else NOTIF_TRANSFER_DONE, notif)
      } catch (_: Exception) {
      }
    }
  }
}

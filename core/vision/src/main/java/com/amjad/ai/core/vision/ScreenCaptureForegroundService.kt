package com.amjad.ai.core.vision

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.amjad.ai.core.common.AmjadConstants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** User-consented MediaProjection host required by Android 10+ foreground-service rules. */
@AndroidEntryPoint
class ScreenCaptureForegroundService : Service() {
    @Inject lateinit var captureManager: ScreenCaptureManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val command = intent ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        if (command.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (command.action != ACTION_START) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    AmjadConstants.NOTIFICATION_ID_CAPTURE,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(AmjadConstants.NOTIFICATION_ID_CAPTURE, notification)
            }
            val resultCode = command.getIntExtra(EXTRA_RESULT_CODE, 0)
            val resultData = getResultData(command)
            if (resultData == null || !captureManager.startProjectionFromService(resultCode, resultData)) {
                stopSelf()
            }
        } catch (_: SecurityException) {
            stopSelf()
        } catch (_: IllegalStateException) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun getResultData(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "AMJAD AI Screen Capture", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("AMJAD AI is analyzing the screen")
            .setContentText("Screen capture is active. Stop it from AMJAD AI at any time.")
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        captureManager.releaseProjectionResources(stopProjection = true)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.amjad.ai.action.START_SCREEN_CAPTURE"
        const val ACTION_STOP = "com.amjad.ai.action.STOP_SCREEN_CAPTURE"
        const val EXTRA_RESULT_CODE = "media_projection_result_code"
        const val EXTRA_RESULT_DATA = "media_projection_result_data"
        private const val CHANNEL_ID = "amjad_ai_screen_capture"
    }
}

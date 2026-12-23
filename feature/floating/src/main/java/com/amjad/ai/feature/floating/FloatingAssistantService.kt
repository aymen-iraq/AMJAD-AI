package com.amjad.ai.feature.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.amjad.ai.core.common.AmjadConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FloatingServiceState {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    @Volatile private var stopHandler: (() -> Unit)? = null

    internal fun setRunning(value: Boolean) {
        _running.value = value
    }

    internal fun clearError() {
        _lastError.value = null
    }

    internal fun setError(message: String) {
        _lastError.value = message
        _running.value = false
    }

    fun installStopHandler(handler: (() -> Unit)?) {
        stopHandler = handler
    }

    fun requestStop() {
        stopHandler?.invoke()
    }
}

class FloatingAssistantService : Service() {
    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var expanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        START_NOT_STICKY

    override fun onCreate() {
        super.onCreate()
        try {
            ensureChannel()
            startForeground(AmjadConstants.NOTIFICATION_ID_FLOATING, buildNotification())

            if (!Settings.canDrawOverlays(this)) {
                FloatingServiceState.setError("Android overlay permission is not granted.")
                stopSelf()
                return
            }

            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            showOverlay()
            FloatingServiceState.setRunning(true)
            FloatingServiceState.clearError()
        } catch (error: Exception) {
            FloatingServiceState.setError(
                error.message ?: error.javaClass.simpleName
            )
            rootView?.let { view -> runCatching { windowManager?.removeView(view) } }
            rootView = null
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                AmjadConstants.NOTIFICATION_CHANNEL_ASSISTANT,
                "AMJAD AI Floating Assistant",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, AmjadConstants.NOTIFICATION_CHANNEL_ASSISTANT)
            .setContentTitle("AMJAD AI Active")
            .setContentText("Use the floating orb or AMJAD AI dashboard to stop the assistant.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

    private fun showOverlay() {
        val manager = windowManager ?: error("Android WindowManager is unavailable")
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 260
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 64f
                setColor(Color.parseColor("#CC1B1033"))
                setStroke(3, Color.parseColor("#FFA855F7"))
            }
        }

        val orbLabel = TextView(this).apply {
            text = "✦ AMJAD"
            setTextColor(Color.WHITE)
            textSize = 13f
        }

        val stopLabel = TextView(this).apply {
            text = "  [Stop]"
            setTextColor(Color.parseColor("#FFEF4444"))
            textSize = 12f
            visibility = View.GONE
            setOnClickListener { FloatingServiceState.requestStop() }
        }

        val openAppLabel = TextView(this).apply {
            text = "  [Open]"
            setTextColor(Color.parseColor("#FFD8B4FE"))
            textSize = 12f
            visibility = View.GONE
            setOnClickListener {
                packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(this)
                }
            }
        }

        container.addView(orbLabel)
        container.addView(openAppLabel)
        container.addView(stopLabel)

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    manager.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        expanded = !expanded
                        val visibility = if (expanded) View.VISIBLE else View.GONE
                        openAppLabel.visibility = visibility
                        stopLabel.visibility = visibility
                    }
                    true
                }
                else -> false
            }
        }

        manager.addView(container, params)
        rootView = container
    }

    override fun onDestroy() {
        rootView?.let { view -> runCatching { windowManager?.removeView(view) } }
        rootView = null
        FloatingServiceState.setRunning(false)
        super.onDestroy()
    }
}

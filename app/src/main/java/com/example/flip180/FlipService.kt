package com.example.flip180

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager

class FlipService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set

        var onStateChanged: ((Boolean) -> Unit)? = null
        const val ACTION_STOP = "com.example.flip180.STOP"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        try {
            applyReversePortrait()
            isRunning = true
            onStateChanged?.invoke(true)
        } catch (_: Throwable) {
            isRunning = false
            stopSelf()
        }
    }

    private fun startForegroundNotification() {
        val channelId = "flip_180_channel"
        val channel = NotificationChannel(
            channelId,
            "180度倒轉服務",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val stopIntent = Intent(this, FlipService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("180° 倒轉中")
            .setContentText("點此即可恢復正常方向")
            .setSmallIcon(android.R.drawable.ic_menu_rotate)
            .setContentIntent(stopPendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    private fun applyReversePortrait() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayView = View(this)
        val params = WindowManager.LayoutParams(
            0,
            0,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            screenOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        }
        windowManager?.addView(overlayView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        overlayView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        overlayView = null
        onStateChanged?.invoke(false)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

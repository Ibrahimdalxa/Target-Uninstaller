package com.ibrahimdalxa.targetuninstaller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import kotlin.math.hypot

/**
 * The floating target pill.
 *
 * Drag it onto a home-screen icon and release: the accessibility
 * service identifies the icon under the pill centre and Android's
 * uninstall dialog opens. Tap = app-picker grid. Long-press, drop
 * on the ✕ zone, notification tap, or tapping the app icon again
 * dismisses the pill.
 */
class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var pill: ImageView? = null
    private var dismissZone: TextView? = null
    private lateinit var pillParams: WindowManager.LayoutParams
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startInForeground()
        if (pill == null) showPill()
        isRunning = true
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        removeView(pill); pill = null
        removeView(dismissZone); dismissZone = null
        isRunning = false
        super.onDestroy()
    }

    // ---- foreground notification -------------------------------------

    private fun startInForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, "Target pill", NotificationManager.IMPORTANCE_LOW
            )
        )
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_target)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(stopIntent)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // ---- pill window --------------------------------------------------

    private fun showPill() {
        val size = dp(PILL_DP)
        val view = ImageView(this).apply {
            setImageResource(R.drawable.ic_target)
            contentDescription = "Target pill. Drag onto an app icon to uninstall it."
            elevation = dp(8).toFloat()
        }
        val metrics = screenSize()
        pillParams = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.first - size - dp(16)
            y = metrics.second / 3
        }
        view.setOnTouchListener(PillTouchListener())
        windowManager.addView(view, pillParams)
        pill = view
    }

    private fun showDismissZone() {
        if (dismissZone != null) return
        val size = dp(64)
        val zone = TextView(this).apply {
            text = "✕"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(200, 40, 40, 40))
                setStroke(dp(2), Color.argb(160, 255, 255, 255))
            }
        }
        val metrics = screenSize()
        val params = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (metrics.first - size) / 2
            y = metrics.second - size - dp(48)
        }
        windowManager.addView(zone, params)
        dismissZone = zone
    }

    private fun hideDismissZone() {
        removeView(dismissZone)
        dismissZone = null
    }

    private fun removeView(view: View?) {
        if (view == null) return
        try {
            windowManager.removeView(view)
        } catch (e: IllegalArgumentException) {
            // Already detached; nothing to do.
        }
    }

    private fun screenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= 30) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun buzz() {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
                .defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator?.vibrate(
            VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }

    // ---- drop handling -------------------------------------------------

    private fun onDrop(centreX: Int, centreY: Int) {
        val service = TargetAccessibilityService.instance
        if (service == null) {
            Toast.makeText(
                this,
                "Accessibility is off — tap the pill to pick from the list",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        // The pill itself is an overlay window; the accessibility
        // root is the launcher underneath it, which is what we want.
        val match = service.identifyAt(centreX, centreY)
        if (match == null) {
            Toast.makeText(
                this,
                "No app found there — tap the pill to pick from the list",
                Toast.LENGTH_LONG
            ).show()
        } else {
            buzz()
            Toast.makeText(this, "Target: ${match.label}", Toast.LENGTH_SHORT).show()
            AppCatalog.requestUninstall(this, match.packageName)
        }
    }

    private fun openPicker() {
        startActivity(
            Intent(this, AppPickerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun snapToEdgeIfNear() {
        val view = pill ?: return
        val size = dp(PILL_DP)
        val width = screenSize().first
        val centreX = pillParams.x + size / 2
        val targetX = when {
            centreX < width / 4 -> dp(8)
            centreX > width * 3 / 4 -> width - size - dp(8)
            else -> return // dropped mid-screen on an icon: stay there
        }
        val startX = pillParams.x
        val startTime = System.currentTimeMillis()
        val duration = 220L
        handler.post(object : Runnable {
            override fun run() {
                val t = ((System.currentTimeMillis() - startTime).toFloat() / duration)
                    .coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                pillParams.x = (startX + (targetX - startX) * eased).toInt()
                if (pill != null) {
                    try {
                        windowManager.updateViewLayout(view, pillParams)
                    } catch (e: IllegalArgumentException) {
                        return
                    }
                }
                if (t < 1f) handler.postDelayed(this, 16)
            }
        })
    }

    // ---- touch: drag / tap / long-press --------------------------------

    private inner class PillTouchListener : View.OnTouchListener {
        private var downRawX = 0f
        private var downRawY = 0f
        private var startX = 0
        private var startY = 0
        private var moved = false
        private var longPressed = false
        private val longPressRunnable = Runnable {
            if (!moved) {
                longPressed = true
                buzz()
                Toast.makeText(
                    this@OverlayService, "Target pill dismissed", Toast.LENGTH_SHORT
                ).show()
                stopSelf()
            }
        }

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = pillParams.x
                    startY = pillParams.y
                    moved = false
                    longPressed = false
                    handler.postDelayed(longPressRunnable, LONG_PRESS_MS)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!moved && hypot(dx, dy) > dp(10)) {
                        moved = true
                        handler.removeCallbacks(longPressRunnable)
                        buzz()
                        view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120).start()
                        showDismissZone()
                    }
                    if (moved) {
                        val size = dp(PILL_DP)
                        val screen = screenSize()
                        pillParams.x = (startX + dx).toInt()
                            .coerceIn(-size / 2, screen.first - size / 2)
                        pillParams.y = (startY + dy).toInt()
                            .coerceIn(0, screen.second - size / 2)
                        windowManager.updateViewLayout(view, pillParams)
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressRunnable)
                    view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    hideDismissZone()
                    if (longPressed) return true
                    val size = dp(PILL_DP)
                    val centreX = pillParams.x + size / 2
                    val centreY = pillParams.y + size / 2
                    if (!moved) {
                        openPicker()
                    } else if (isOverDismissZone(centreX, centreY)) {
                        buzz()
                        stopSelf()
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        onDrop(centreX, centreY)
                        snapToEdgeIfNear()
                    }
                    return true
                }
            }
            return false
        }

        private fun isOverDismissZone(centreX: Int, centreY: Int): Boolean {
            val screen = screenSize()
            val zoneCentreX = screen.first / 2
            val zoneCentreY = screen.second - dp(48) - dp(32)
            return abs(centreX - zoneCentreX) < dp(56) &&
                abs(centreY - zoneCentreY) < dp(56)
        }
    }

    companion object {
        const val ACTION_STOP = "com.ibrahimdalxa.targetuninstaller.STOP"
        private const val CHANNEL_ID = "target_pill"
        private const val NOTIFICATION_ID = 1
        private const val PILL_DP = 72
        private const val LONG_PRESS_MS = 600L

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}

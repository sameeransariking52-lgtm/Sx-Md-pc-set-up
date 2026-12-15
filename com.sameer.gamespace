package com.sameer.gamespace

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GameService : Service() {

    companion object {
        @Volatile var running = false

        fun restore(ctx: Context) {
            val p = ctx.getSharedPreferences("gs", Context.MODE_PRIVATE)
            if (!p.getBoolean("pending", false)) return
            try {
                val dnd = p.getInt("prev_dnd", -1)
                val nm = ctx.getSystemService(NotificationManager::class.java)
                if (dnd > 0 && nm.isNotificationPolicyAccessGranted) nm.setInterruptionFilter(dnd)
            } catch (e: Exception) {}
            try {
                val bri = p.getInt("prev_bri", -1)
                if (bri >= 0 && Settings.System.canWrite(ctx)) {
                    val cr = ctx.contentResolver
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, bri)
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, p.getInt("prev_bri_mode", 0))
                }
            } catch (e: Exception) {}
            try {
                val vol = p.getInt("prev_vol", -1)
                if (vol >= 0) {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
                }
            } catch (e: Exception) {}
            p.edit().putBoolean("pending", false).apply()
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var gamePkg: String? = null
    private var lastPkg: String? = null
    private var lastQuery = 0L
    private var startTime = 0L
    private var gameSeen = false
    private var awayCount = 0
    private var active = false
    private var overlay: TextView? = null
    private var wm: WindowManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pkg = intent?.getStringExtra("pkg")
        goForeground()
        if (pkg == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (active) cleanup()
        gamePkg = pkg
        gameSeen = false
        awayCount = 0
        lastPkg = null
        startTime = System.currentTimeMillis()
        lastQuery = startTime - 1000
        applySettings(pkg)
        showOverlay()
        active = true
        handler.post(tick)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cleanup()
        running = false
        super.onDestroy()
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("gs", "Game Mode", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, "gs")
            .setContentTitle("GameSpace: Game Mode ON")
            .setContentText("Game band hote hi sab normal ho jayega")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    private fun applySettings(pkg: String) {
        val p = getSharedPreferences("gs", Context.MODE_PRIVATE)
        val e = p.edit()
        e.putInt("prev_dnd", -1).putInt("prev_bri", -1).putInt("prev_vol", -1)

        try {
            val nm = getSystemService(NotificationManager::class.java)
            if (p.getBoolean("d_$pkg", true) && nm.isNotificationPolicyAccessGranted) {
                e.putInt("prev_dnd", nm.currentInterruptionFilter)
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            }
        } catch (ex: Exception) {}

        try {
            val b = p.getInt("b_$pkg", -1)
            if (b >= 0 && Settings.System.canWrite(this)) {
                val cr = contentResolver
                e.putInt("prev_bri", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128))
                e.putInt("prev_bri_mode", Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0))
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0)
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, (b * 255 / 100).coerceIn(1, 255))
            }
        } catch (ex: Exception) {}

        try {
            val v = p.getInt("v_$pkg", -1)
            if (v >= 0) {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                e.putInt("prev_vol", am.getStreamVolume(AudioManager.STREAM_MUSIC))
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, v * max / 100, 0)
            }
        } catch (ex: Exception) {}

        e.putBoolean("pending", true).commit()
    }

    private fun showOverlay() {
        val p = getSharedPreferences("gs", Context.MODE_PRIVATE)
        if (!p.getBoolean("overlay", true) || !Settings.canDrawOverlays(this)) return
        val tv = TextView(this)
        tv.setTextColor(Color.WHITE)
        tv.textSize = 12f
        tv.setPadding(28, 8, 28, 8)
        tv.background = GradientDrawable().apply {
            setColor(Color.argb(150, 0, 0, 0))
            cornerRadius = 40f
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.y = 8
        try {
            wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm?.addView(tv, lp)
            overlay = tv
        } catch (e: Exception) {}
    }

    private fun statsText(): String {
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val mi = ActivityManager.MemoryInfo()
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        val freeMb = mi.availMem / 1048576
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return "Batt $pct%  " + String.format("%.1f", temp) + "C  RAM free " + freeMb + "MB  " + time
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            overlay?.text = statsText()
            checkForeground()
            if (active) handler.postDelayed(this, 2000)
        }
    }

    private fun checkForeground() {
        try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val ev = usm.queryEvents(lastQuery, now)
            val e = UsageEvents.Event()
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) lastPkg = e.packageName
            }
            lastQuery = now - 500
            val g = gamePkg ?: return
            if (lastPkg == g) {
                gameSeen = true
                awayCount = 0
            } else if (gameSeen) {
                awayCount++
                if (awayCount >= 3) stopGame()
            } else if (now - startTime > 30000) {
                stopGame()
            }
        } catch (e: Exception) {}
    }

    private fun stopGame() {
        cleanup()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanup() {
        active = false
        handler.removeCallbacksAndMessages(null)
        try {
            overlay?.let { wm?.removeView(it) }
        } catch (e: Exception) {}
        overlay = null
        restore(this)
    }
}

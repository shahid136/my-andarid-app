package com.example.floatvol

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.LinearLayout
import android.widget.TextView

class VolumeService : Service() {
    private var panel: LinearLayout? = null
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        if (panel == null) showPanel()
        return START_STICKY
    }

    private fun showNotification() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("vol", "Floating volume", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "vol")
            .setContentTitle("Floating volume is on")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentIntent(PendingIntent.getActivity(this, 0,
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(210, 30, 30, 30))
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 300 }

        fun label(s: String) = TextView(this).apply {
            text = s
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            val p = (12 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            box.addView(this)
        }
        fun change(direction: Int) = audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)

        val handle = label("✥")
        label("＋").setOnClickListener { change(AudioManager.ADJUST_RAISE) }
        label("－").setOnClickListener { change(AudioManager.ADJUST_LOWER) }
        label("🔇").setOnClickListener { change(AudioManager.ADJUST_TOGGLE_MUTE) }
        label("✕").setOnClickListener { stopSelf() }

        var startX = 0; var startY = 0
        var touchX = 0f; var touchY = 0f
        handle.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = e.rawX; touchY = e.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - touchX).toInt()
                    params.y = startY + (e.rawY - touchY).toInt()
                    wm.updateViewLayout(box, params)
                }
            }
            true
        }
        wm.addView(box, params)
        panel = box
    }

    override fun onDestroy() {
        panel?.let { wm.removeView(it) }
        panel = null
        super.onDestroy()
    }
}

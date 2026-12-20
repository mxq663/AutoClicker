package com.example.autoclicker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private var panelView: View? = null
    private var pickView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private val prefs by lazy { getSharedPreferences(AutoClickerService.PREF_NAME, MODE_PRIVATE) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startAsForeground()
        addPanel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        pickView?.let { runCatching { windowManager.removeView(it) } }
        AutoClickerService.instance?.stopClicking()
        super.onDestroy()
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun startAsForeground() {
        val channelId = "autoclicker_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "连点器", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("连点器运行中")
            .setContentText("悬浮控制面板已开启")
            .build()
        startForeground(1, notification)
    }

    private fun addPanel() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#DD212121"))
            setPadding(16, 12, 16, 12)
        }

        val handle = TextView(this).apply {
            text = "≡ 拖动"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(8, 4, 8, 12)
        }

        val toggle = Button(this).apply { text = "开始" }
        val pick = Button(this).apply { text = "拾取坐标" }
        val close = Button(this).apply { text = "退出" }

        container.addView(handle)
        container.addView(toggle)
        container.addView(pick)
        container.addView(close)

        fun refreshToggle() {
            toggle.text = if (AutoClickerService.instance?.isRunning() == true) "停止" else "开始"
        }
        refreshToggle()

        toggle.setOnClickListener {
            val svc = AutoClickerService.instance
            if (svc == null) {
                Toast.makeText(this, "请先在系统设置中开启无障碍服务", Toast.LENGTH_LONG).show()
            } else {
                svc.toggleClicking()
                refreshToggle()
            }
        }
        pick.setOnClickListener { addPickOverlay() }
        close.setOnClickListener { stopSelf() }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 200
        }
        panelParams = params

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { windowManager.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        panelView = container
        windowManager.addView(container, params)
    }

    private fun addPickOverlay() {
        if (pickView != null) return
        val view = View(this).apply {
            setBackgroundColor(Color.parseColor("#33000000"))
            setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val x = event.rawX.toInt()
                    val y = event.rawY.toInt()
                    prefs.edit()
                        .putInt(AutoClickerService.KEY_X, x)
                        .putInt(AutoClickerService.KEY_Y, y)
                        .apply()
                    Toast.makeText(this@FloatingControlService, "已拾取坐标 ($x, $y)", Toast.LENGTH_SHORT).show()
                    runCatching { windowManager.removeView(v) }
                    pickView = null
                }
                true
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        pickView = view
        windowManager.addView(view, params)
        Toast.makeText(this, "点击屏幕任意位置以拾取坐标", Toast.LENGTH_SHORT).show()
    }
}

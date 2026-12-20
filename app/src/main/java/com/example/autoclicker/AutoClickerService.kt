package com.example.autoclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AutoClickerService : AccessibilityService() {

    companion object {
        const val PREF_NAME = "autoclicker_prefs"
        const val KEY_X = "x"
        const val KEY_Y = "y"
        const val KEY_INTERVAL = "interval_ms"
        const val KEY_DURATION = "duration_ms"

        @Volatile
        var instance: AutoClickerService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    private val clickRunnable = object : Runnable {
        override fun run() {
            if (!running) return
            performClick()
            val interval = prefs.getLong(KEY_INTERVAL, 100L).coerceAtLeast(10L)
            handler.postDelayed(this, interval)
        }
    }

    private val prefs by lazy { getSharedPreferences(PREF_NAME, MODE_PRIVATE) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        stopClicking()
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        stopClicking()
    }

    fun isRunning(): Boolean = running

    fun startClicking() {
        if (running) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        running = true
        handler.removeCallbacks(clickRunnable)
        handler.post(clickRunnable)
    }

    fun stopClicking() {
        running = false
        handler.removeCallbacks(clickRunnable)
    }

    fun toggleClicking(): Boolean {
        if (running) stopClicking() else startClicking()
        return running
    }

    private fun performClick() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val x = prefs.getInt(KEY_X, 0).toFloat()
        val y = prefs.getInt(KEY_Y, 0).toFloat()
        val duration = prefs.getLong(KEY_DURATION, 30L).coerceIn(10L, 200L)

        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}

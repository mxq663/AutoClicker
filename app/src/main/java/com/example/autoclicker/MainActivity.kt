package com.example.autoclicker

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var etX: EditText
    private lateinit var etY: EditText
    private lateinit var etFreq: EditText
    private lateinit var etDuration: EditText

    private val prefs by lazy { getSharedPreferences(AutoClickerService.PREF_NAME, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        etX = findViewById(R.id.etX)
        etY = findViewById(R.id.etY)
        etFreq = findViewById(R.id.etFreq)
        etDuration = findViewById(R.id.etDuration)

        loadConfig()

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Android 6.0以下无需单独授权", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveConfig() }

        findViewById<Button>(R.id.btnStartFloating).setOnClickListener {
            if (!isAccessibilityEnabled()) {
                Toast.makeText(this, "请先开启无障碍服务", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
                return@setOnClickListener
            }
            startFloatingService()
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            startFloatingService()
        }
    }

    private fun startFloatingService() {
        val intent = Intent(this, FloatingControlService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        Toast.makeText(this, "悬浮面板已启动", Toast.LENGTH_SHORT).show()
    }

    private fun isAccessibilityEnabled(): Boolean {
        val manager = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
        return enabled.any { it.id.contains(packageName) && it.id.contains("AutoClickerService") }
    }

    private fun updateStatus() {
        val a11y = if (isAccessibilityEnabled()) "已开启" else "未开启"
        val overlay = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            "已开启"
        } else {
            "未开启"
        }
        tvStatus.text = "无障碍服务：$a11y\n悬浮窗权限：$overlay"
    }

    private fun loadConfig() {
        etX.setText(prefs.getInt(AutoClickerService.KEY_X, 500).toString())
        etY.setText(prefs.getInt(AutoClickerService.KEY_Y, 500).toString())
        val interval = prefs.getLong(AutoClickerService.KEY_INTERVAL, 100L)
        etFreq.setText((1000.0 / interval).toString())
        etDuration.setText(prefs.getLong(AutoClickerService.KEY_DURATION, 30L).toString())
    }

    private fun saveConfig() {
        val x = etX.text.toString().toIntOrNull() ?: 500
        val y = etY.text.toString().toIntOrNull() ?: 500
        val freq = etFreq.text.toString().toFloatOrNull() ?: 10f
        val duration = etDuration.text.toString().toLongOrNull() ?: 30L
        if (freq <= 0) {
            Toast.makeText(this, "频率必须大于0", Toast.LENGTH_SHORT).show()
            return
        }
        val interval = (1000.0 / freq).toLong().coerceAtLeast(10L)
        prefs.edit()
            .putInt(AutoClickerService.KEY_X, x)
            .putInt(AutoClickerService.KEY_Y, y)
            .putLong(AutoClickerService.KEY_INTERVAL, interval)
            .putLong(AutoClickerService.KEY_DURATION, duration.coerceIn(10L, 200L))
            .apply()
        Toast.makeText(this, "配置已保存：坐标($x, $y)，约${freq}次/秒", Toast.LENGTH_SHORT).show()
    }
}

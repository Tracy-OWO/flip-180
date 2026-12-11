package com.example.flip180

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private var toggleBtn: Button? = null
    private var statusText: TextView? = null
    private var subText: TextView? = null

    // 莫蘭迪藍紫色票
    private val bgColor = Color.parseColor("#F6F5FA")     // 淡紫白底
    private val blueColor = Color.parseColor("#7B92B3")   // 霧霾藍（正常狀態）
    private val purpleColor = Color.parseColor("#9B89B3") // 薰衣草紫（倒轉狀態）
    private val textDark = Color.parseColor("#3D3B4A")    // 深灰紫文字
    private val textMuted = Color.parseColor("#6E6B7B")   // 柔和副標文字

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            val serifNormal = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

            val rootLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(bgColor)
                setPadding(dp(32), dp(48), dp(32), dp(48))
            }

            // 標題
            val titleText = TextView(this).apply {
                text = "180° 螢幕倒轉"
                textSize = 26f
                typeface = serifBold
                setTextColor(textDark)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(40))
            }
            rootLayout.addView(titleText)

            // 圓角方形大按鈕
            val btn = Button(this).apply {
                textSize = 22f
                typeface = serifBold
                setTextColor(Color.WHITE)
                elevation = dp(8).toFloat()
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(dp(200), dp(200))
                setOnClickListener { handleToggle() }
            }
            toggleBtn = btn
            rootLayout.addView(btn)

            // 目前狀態文字
            val status = TextView(this).apply {
                textSize = 18f
                typeface = serifBold
                setTextColor(textDark)
                gravity = Gravity.CENTER
                setPadding(0, dp(36), 0, dp(8))
            }
            statusText = status
            rootLayout.addView(status)

            // 說明副標
            val sub = TextView(this).apply {
                textSize = 14f
                typeface = serifNormal
                setTextColor(textMuted)
                gravity = Gravity.CENTER
            }
            subText = sub
            rootLayout.addView(sub)

            setContentView(rootLayout)
            updateUI()

            // 必須在 setContentView 之後再設定狀態列外觀與請求通知權限，避免閃退
            rootLayout.post {
                applyLightStatusBar()
                requestNotificationPermissionIfNeeded()
            }
        } catch (t: Throwable) {
            showCrashFallback(t)
        }
    }

    private fun applyLightStatusBar() {
        try {
            window.statusBarColor = bgColor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.setSystemBarsAppearance(
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                )
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        } catch (_: Throwable) {
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun showCrashFallback(t: Throwable) {
        val scroll = ScrollView(this)
        val tv = TextView(this).apply {
            setPadding(dp(20), dp(40), dp(20), dp(20))
            setTextColor(Color.BLACK)
            textSize = 14f
            text = "啟動發生錯誤：\n${t::class.java.name}: ${t.message}\n\n${t.stackTraceToString()}"
        }
        scroll.addView(tv)
        setContentView(scroll)
    }

    override fun onStart() {
        super.onStart()
        FlipService.onStateChanged = { runOnUiThread { updateUI() } }
    }

    override fun onStop() {
        super.onStop()
        FlipService.onStateChanged = null
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    private fun handleToggle() {
        try {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
                return
            }

            val serviceIntent = Intent(this, FlipService::class.java)
            if (FlipService.isRunning) {
                stopService(serviceIntent)
            } else {
                startForegroundService(serviceIntent)
            }

            toggleBtn?.postDelayed({ updateUI() }, 180)
        } catch (t: Throwable) {
            Toast.makeText(this, "無法切換方向：${t.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun updateUI() {
        val btn = toggleBtn ?: return
        val status = statusText ?: return
        val sub = subText ?: return

        val isFlipped = FlipService.isRunning
        val btnShape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(32).toFloat()
            setColor(if (isFlipped) purpleColor else blueColor)
            setStroke(dp(3), Color.WHITE)
        }
        btn.background = btnShape

        if (isFlipped) {
            btn.text = "↻\n恢復正常方向"
            status.text = "目前狀態：已倒轉 180°"
            sub.text = "充電孔已在上方，下拉通知列也能點一下恢復"
        } else {
            btn.text = "180°\n啟動倒轉"
            status.text = "目前狀態：正常直立"
            sub.text = "點擊後將螢幕上下顛倒，方便插充電線使用"
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

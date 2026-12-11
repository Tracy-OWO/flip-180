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
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var toggleBtn: Button
    private lateinit var statusText: TextView
    private lateinit var subText: TextView

    // 莫蘭迪藍紫色票
    private val bgColor = Color.parseColor("#F6F5FA")     // 淡紫白底
    private val blueColor = Color.parseColor("#7B92B3")   // 霧霾藍（正常狀態）
    private val purpleColor = Color.parseColor("#9B89B3") // 薰衣草紫（倒轉狀態）
    private val textDark = Color.parseColor("#3D3B4A")    // 深灰紫文字
    private val textMuted = Color.parseColor("#6E6B7B")   // 柔和副標文字

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 狀態列顏色配合背景，並設為深色圖示避免白底白字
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

        // Android 13 以上請求通知權限，讓下拉通知列可以顯示「點此恢復正常方向」
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }

        // Android 內建沒有 Windows 標楷體，以系統最接近的襯線字體 (Serif) 呈現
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
        toggleBtn = Button(this).apply {
            textSize = 22f
            typeface = serifBold
            setTextColor(Color.WHITE)
            elevation = dp(8).toFloat()
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(dp(200), dp(200))
            setOnClickListener { handleToggle() }
        }
        rootLayout.addView(toggleBtn)

        // 目前狀態文字
        statusText = TextView(this).apply {
            textSize = 18f
            typeface = serifBold
            setTextColor(textDark)
            gravity = Gravity.CENTER
            setPadding(0, dp(36), 0, dp(8))
        }
        rootLayout.addView(statusText)

        // 說明副標
        subText = TextView(this).apply {
            textSize = 14f
            typeface = serifNormal
            setTextColor(textMuted)
            gravity = Gravity.CENTER
        }
        rootLayout.addView(subText)

        setContentView(rootLayout)
        updateUI()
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

        toggleBtn.postDelayed({ updateUI() }, 180)
    }

    private fun updateUI() {
        val isFlipped = FlipService.isRunning
        val btnShape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(32).toFloat()
            setColor(if (isFlipped) purpleColor else blueColor)
            setStroke(dp(3), Color.WHITE)
        }
        toggleBtn.background = btnShape

        if (isFlipped) {
            toggleBtn.text = "↻\n恢復正常方向"
            statusText.text = "目前狀態：已倒轉 180°"
            subText.text = "充電孔已在上方，下拉通知列也能點一下恢復"
        } else {
            toggleBtn.text = "180°\n啟動倒轉"
            statusText.text = "目前狀態：正常直立"
            subText.text = "點擊後將螢幕上下顛倒，方便插充電線使用"
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

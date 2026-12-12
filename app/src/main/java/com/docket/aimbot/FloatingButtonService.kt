package com.docket.aimbot

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat

class FloatingButtonService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: TextView
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        
        val channelId = "aimbot_float_ch"
        val channel = NotificationChannel(channelId, "Aimbot Overlay", NotificationManager.IMPORTANCE_MIN)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Aimbot Active")
            .setContentText("Tap kotak untuk ON/OFF")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        
        // Wajib buat Android 14
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(2, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(2, notification)
        }

        createFloatingButton()
    }

    private fun createFloatingButton() {
        // 🚨 KUNCI UTAMA BIAR GAK ABU-ABU: Pakai WindowContext buat Android 11+
        val windowContext: Context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else {
            this
        }

        windowManager = windowContext.getSystemService(WINDOW_SERVICE) as WindowManager

        // Buat TextView pakai windowContext, BUKAN 'this'
        floatingView = TextView(windowContext).apply {
            text = "AIM: ON"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#8000FF00")) // Hijau Transparan
            setPadding(16, 16, 16, 16) // Biar gak mepet
        }

        params = WindowManager.LayoutParams(
            150, // Lebarin dikit biar tulisan muat
            150,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0 
            y = 100 
        }

        try {
            windowManager.addView(floatingView, params)
            Toast.makeText(this, "Kotak AIM berhasil muncul!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal nampilin kotak: ${e.message}", Toast.LENGTH_LONG).show()
        }

        floatingView.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var isDragging = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isDragging = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) isDragging = true
                        
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(floatingView, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDragging) {
                            AimbotAccessibilityService.isTemporaryOff = !AimbotAccessibilityService.isTemporaryOff
                            beriGetaran()
                            updateUI()
                        }
                        return true
                    }
                }
                return false
            }
        })
    }
    
    private fun updateUI() {
        if (!AimbotAccessibilityService.isTemporaryOff) {
            floatingView.text = "AIM: ON"
            floatingView.setBackgroundColor(Color.parseColor("#8000FF00"))
        } else {
            floatingView.text = "AIM: OFF"
            floatingView.setBackgroundColor(Color.parseColor("#80FF0000"))
        }
    }

    private fun beriGetaran() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (vibrator.hasVibrator()) {
            if (!AimbotAccessibilityService.isTemporaryOff) {
                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 100, 100, 100), -1))
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

package com.docket.aimbot

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {
    private val REQUEST_CODE_CAPTURE = 100
    private val REQUEST_CODE_OVERLAY = 101
    private val REQUEST_CODE_NOTIF = 102
    
    private lateinit var statusText: TextView

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == ShizukuManager.REQUEST_CODE_SHIZUKU) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Shizuku Terhubung! Memaksa izin Overlay...", Toast.LENGTH_SHORT).show()
                ShizukuManager.forceOverlayPermission(this)
            } else {
                Toast.makeText(this, "Izin Shizuku Ditolak!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE_NOTIF)
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(50, 50, 50, 50)
        }
        
        statusText = TextView(this).apply {
            text = "Status: SIAP TES"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 50)
        }

        val btnTestOverlay = Button(this).apply {
            text = "1. Tampilkan Kotak AIM"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivityForResult(intent, REQUEST_CODE_OVERLAY)
                } else {
                    startService(Intent(this@MainActivity, FloatingButtonService::class.java))
                    Toast.makeText(this@MainActivity, "Kotak dinyalakan!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnStartAI = Button(this).apply {
            text = "2. Nyalakan AI"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Klik Tombol 1 dulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
                val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                val isServiceEnabled = enabled.any { it.resolveInfo.serviceInfo.packageName == packageName }

                if (!isServiceEnabled) {
                    Toast.makeText(this@MainActivity, "Aktifkan di Aksesibilitas!", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else {
                    mintaIzinCapture()
                }
            }
        }

        layout.addView(statusText)
        layout.addView(btnTestOverlay)
        layout.addView(btnStartAI)
        setContentView(layout)

        if (ShizukuManager.isShizukuAvailable() && !ShizukuManager.hasPermission()) {
            ShizukuManager.requestPermission(shizukuListener)
        } else if (ShizukuManager.hasPermission()) {
            ShizukuManager.forceOverlayPermission(this)
        }
    }

    private fun mintaIzinCapture() {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQUEST_CODE_CAPTURE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_OVERLAY) {
            Toast.makeText(this, "Izin selesai. Klik Tombol 1 lagi.", Toast.LENGTH_SHORT).show()
        } else if (requestCode == REQUEST_CODE_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            try {
                val intent = Intent(this, ScreenCaptureService::class.java).apply {
                    action = "START"
                    putExtra("RESULT_CODE", resultCode)
                    putExtra("DATA", data)
                }
                startForegroundService(intent)
                startService(Intent(this, FloatingButtonService::class.java))
                
                statusText.text = "Status: AI NYALA"
                Toast.makeText(this, "Aimbot AI Aktif!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal Start AI: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}

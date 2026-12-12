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
import rikka.shizuku.Shizuku // TAMBAHAN SHIZUKU

class MainActivity : AppCompatActivity() {
    private val REQUEST_CODE_CAPTURE = 100
    private val REQUEST_CODE_OVERLAY = 101
    private val REQUEST_CODE_NOTIF = 102
    private val REQUEST_CODE_SHIZUKU = 103 // TAMBAHAN SHIZUKU
    
    private lateinit var statusText: TextView
    private lateinit var masterBtn: Button
    private var isAimbotRunning = false

    // TAMBAHAN SHIZUKU: Listener buat nangkep hasil izin
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Shizuku Terhubung! Akses Shell Aktif.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Izin Shizuku Ditolak! Beberapa fitur mungkin gak jalan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // TAMBAHAN SHIZUKU: Daftarin listener pas activity dibuat
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)

        // Minta izin notifikasi Android 13+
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
            textSize = 18f
            gravity = Gravity.CENTER
        }

        masterBtn = Button(this).apply {
            setOnClickListener {
                if (isAimbotRunning) {
                    matikanAimbot()
                } else {
                    nyalakanAimbot()
                }
            }
        }

        layout.addView(statusText)
        layout.addView(masterBtn)
        setContentView(layout)

        updateUI()
        
        // TAMBAHAN SHIZUKU: Langsung cek izin pas aplikasi dibuka
        cekIzinShizuku()
    }

    // TAMBAHAN SHIZUKU: Fungsi buat minta izin
    private fun cekIzinShizuku() {
        if (Shizuku.isPreV11()) {
            Toast.makeText(this, "HP terlalu jadul buat Shizuku", Toast.LENGTH_SHORT).show()
        } else {
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                // Minta izin ke aplikasi Shizuku
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            } else {
                Toast.makeText(this, "Shizuku sudah aktif!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateUI() {
        if (isAimbotRunning) {
            statusText.text = "Status: NYALA (AI Berjalan)"
            masterBtn.text = "Matikan Aimbot"
        } else {
            statusText.text = "Status: MATI (Batre Aman)"
            masterBtn.text = "Nyalakan Aimbot"
        }
    }

    private fun nyalakanAimbot() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivityForResult(intent, REQUEST_CODE_OVERLAY)
            Toast.makeText(this, "Izinkan Overlay dulu", Toast.LENGTH_SHORT).show()
            return
        }

        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val isServiceEnabled = enabled.any { it.resolveInfo.serviceInfo.packageName == packageName }

        if (!isServiceEnabled) {
            Toast.makeText(this, "Aktifkan Aimbot di menu Aksesibilitas HP", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }

        // Kalau semua izin aman, minta rekam layar
        mintaIzinCapture()
    }

    private fun matikanAimbot() {
        stopService(Intent(this, ScreenCaptureService::class.java))
        stopService(Intent(this, FloatingButtonService::class.java))
        isAimbotRunning = false
        updateUI()
        Toast.makeText(this, "Aimbot dimatikan total", Toast.LENGTH_SHORT).show()
    }

    private fun mintaIzinCapture() {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQUEST_CODE_CAPTURE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_OVERLAY) {
            nyalakanAimbot()
        } else if (requestCode == REQUEST_CODE_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            try {
                // Start Screen Capture
                val intent = Intent(this, ScreenCaptureService::class.java).apply {
                    action = "START"
                    putExtra("RESULT_CODE", resultCode)
                    putExtra("DATA", data)
                }
                startForegroundService(intent)
                
                // Start Floating Button
                startService(Intent(this, FloatingButtonService::class.java))
                
                isAimbotRunning = true
                updateUI()
                Toast.makeText(this, "Aimbot Aktif! Cek kotak AIM.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal Start: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // TAMBAHAN SHIZUKU: Wajib dihapus pas activity mati biar gak memory leak
    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
    }
}

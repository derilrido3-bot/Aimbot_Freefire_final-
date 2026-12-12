package com.docket.aimbot

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val REQUEST_CODE_CAPTURE = 100
    private val REQUEST_CODE_OVERLAY = 101
    private var isMasterOn = false
    private lateinit var statusText: TextView
    private lateinit var masterBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(50, 50, 50, 50)
        }
        
        statusText = TextView(this).apply {
            text = "Status: MATI (Batre Aman)"
            textSize = 18f
            gravity = Gravity.CENTER
        }

        masterBtn = Button(this).apply {
            text = "Nyalakan Aimbot"
            setOnClickListener {
                toggleMaster()
            }
        }

        layout.addView(statusText)
        layout.addView(masterBtn)
        setContentView(layout)
    }

    private fun toggleMaster() {
        if (!isMasterOn) {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivityForResult(intent, REQUEST_CODE_OVERLAY)
                Toast.makeText(this, "Izinkan Overlay dulu", Toast.LENGTH_SHORT).show()
            } else {
                cekAksesibilitas()
            }
        } else {
            stopService(Intent(this, ScreenCaptureService::class.java))
            stopService(Intent(this, FloatingButtonService::class.java))
            isMasterOn = false
            statusText.text = "Status: MATI (Batre Aman)"
            masterBtn.text = "Nyalakan Aimbot"
            Toast.makeText(this, "Aimbot dimatikan total", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cekAksesibilitas() {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val isServiceEnabled = enabled.any { it.resolveInfo.serviceInfo.packageName == packageName }

        if (!isServiceEnabled) {
            Toast.makeText(this, "Aktifkan Aimbot di menu Aksesibilitas HP", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } else {
            mintaIzinCapture()
        }
    }

    private fun mintaIzinCapture() {
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQUEST_CODE_CAPTURE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_OVERLAY) {
            toggleMaster()
        } else if (requestCode == REQUEST_CODE_CAPTURE && resultCode == Activity.RESULT_OK && data != null) {
            val intent = Intent(this, ScreenCaptureService::class.java).apply {
                action = "START"
                putExtra("RESULT_CODE", resultCode)
                putExtra("DATA", data)
            }
            startForegroundService(intent)
            startService(Intent(this, FloatingButtonService::class.java))
            
            isMasterOn = true
            statusText.text = "Status: NYALA (AI Berjalan)"
            masterBtn.text = "Matikan Aimbot"
            Toast.makeText(this, "Aimbot Aktif!", Toast.LENGTH_SHORT).show()
        }
    }
}

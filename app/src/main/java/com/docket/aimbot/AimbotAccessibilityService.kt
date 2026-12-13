package com.docket.aimbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlin.math.pow
import kotlin.math.sqrt

class AimbotAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AimbotAccessibilityService? = null
        var isTemporaryOff = false
    }
    
    // KUNCI 1: Multiplier (Sesuaikan sensitivitas)
    // Kalau meleset ke samping (kurang jauh), naikin jadi 1.5f atau 2.0f
    // Kalau kebablasan, turunin jadi 0.8f
    private val DRAG_MULTIPLIER = 1.0f 
    
    // Jeda antar gesture biar ga spam
    private val MIN_DISPATCH_INTERVAL_MS = 16L 
    
    private var lastActionTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun dragToHead(targetX: Float, targetY: Float) {
        if (isTemporaryOff) return

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastActionTime < MIN_DISPATCH_INTERVAL_MS) return

        val metrics = resources.displayMetrics
        val centerX = metrics.widthPixels / 2f
        val centerY = metrics.heightPixels / 2f

        // ==========================================
        // INI BAGIAN YANG DIUBAH (RUMUS KEPALA)
        // ==========================================
        val deltaX = (targetX - centerX) * DRAG_MULTIPLIER
        
        // Kita kurangi 150f biar crosshair narik lebih ke atas (kepala)
        val deltaY = (targetY - centerY - 150f) * DRAG_MULTIPLIER

        val distance = sqrt(deltaX.pow(2) + deltaY.pow(2))
        
        // Kalau udah nempel (jarak di bawah 10px), biarin aja
        if (distance < 10f) return

        lastActionTime = currentTime

        // Titik akhir swipe
        val endX = centerX + deltaX
        val endY = centerY + deltaY

        // KUNCI 2: Garis Lurus (LineTo), bukan kurva
        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(endX, endY) 
        }

        // KUNCI 3: INSTANT SNAP (10ms)
        // Ini bikin crosshair langsung lompat ke target, bukan geser pelan
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 10L))
            .build()

        dispatchGesture(gesture, null, null)
    }
}

package com.docket.aimbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import kotlin.math.pow
import kotlin.math.sqrt

class AimbotAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AimbotAccessibilityService? = null
        var isTemporaryOff = false
    }
    
    // TUNING AREA
    private val DRAG_MULTIPLIER = 1.0f 
    
    // Set ke 40ms. Jangan diturunin lagi di bawah 30ms biar gak dianggap Tap.
    private val GESTURE_DURATION_MS = 40L 
    
    // KORDINAT TOMBOL TEMBAK (Sesuaikan sama layout FF lo)
    private val FIRE_BTN_X_RATIO = 0.90f 
    private val FIRE_BTN_Y_RATIO = 0.80f  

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
        
        val fireBtnX = metrics.widthPixels * FIRE_BTN_X_RATIO
        val fireBtnY = metrics.heightPixels * FIRE_BTN_Y_RATIO

        val deltaX = (targetX - fireBtnX) * DRAG_MULTIPLIER
        val deltaY = (targetY - fireBtnY) * DRAG_MULTIPLIER

        val distance = sqrt(deltaX.pow(2) + deltaY.pow(2))
        
        if (distance < 15f) return 

        lastActionTime = currentTime

        val endX = fireBtnX + deltaX
        val endY = fireBtnY + deltaY

        val path = Path().apply {
            moveTo(fireBtnX, fireBtnY) 
            lineTo(endX, endY)         
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, GESTURE_DURATION_MS))
            .build()

        try {
            dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    super.onCompleted(gestureDescription)
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    super.onCancelled(gestureDescription)
                    Log.e("Aimbot", "Gesture Cancelled oleh Sistem!")
                }
            }, null)
        } catch (e: Exception) {
            Log.e("Aimbot", "Gagal dispatch gesture: ${e.message}")
        }
    }
}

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
    
    private val DRAG_MULTIPLIER = 1.0f 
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

        val deltaX = (targetX - centerX) * DRAG_MULTIPLIER
        val deltaY = (targetY - centerY) * DRAG_MULTIPLIER

        val distance = sqrt(deltaX.pow(2) + deltaY.pow(2))
        
        if (distance < 10f) return

        lastActionTime = currentTime

        val endX = centerX + deltaX
        val endY = centerY + deltaY

        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(endX, endY) 
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 10L))
            .build()

        dispatchGesture(gesture, null, null)
    }
}

package com.docket.aimbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

class AimbotAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AimbotAccessibilityService? = null
        var isTemporaryOff = false
    }
    
    private val TRACKING_THRESHOLD = 10f 
    private val MIN_DISPATCH_INTERVAL_MS = 16L // 16ms = ~60 FPS
    
    private var lastActionTime = 0L
    private var lastTargetX = 0f
    private var lastTargetY = 0f
    private var hasTarget = false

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

        if (hasTarget) {
            val targetShift = sqrt((targetX - lastTargetX).pow(2) + (targetY - lastTargetY).pow(2))
            if (targetShift < TRACKING_THRESHOLD) return
        }

        val metrics = resources.displayMetrics
        val centerX = metrics.widthPixels / 2f
        val centerY = metrics.heightPixels / 2f

        val distance = sqrt((targetX - centerX).pow(2) + (targetY - centerY).pow(2))

        if (distance < 25f) {
            hasTarget = false
            return
        }

        lastActionTime = currentTime
        lastTargetX = targetX
        lastTargetY = targetY
        hasTarget = true

        val endX = targetX + Random.nextFloat() * 4f - 2f
        val endY = targetY + Random.nextFloat() * 4f - 2f

        val curveFactor = Random.nextFloat() * 20f - 10f
        val midX = (centerX + endX) / 2f + curveFactor
        val midY = (centerY + endY) / 2f + curveFactor

        val path = Path().apply {
            moveTo(centerX, centerY)
            quadTo(midX, midY, endX, endY) 
        }

        // 30ms - 50ms (Flick Manusiawi)
        val totalDuration = (distance / 25f).toLong().coerceIn(30L, 50L)

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, totalDuration))
            .build()

        dispatchGesture(gesture, null, null)
    }
}

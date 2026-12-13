package com.docket.aimbot

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var yolo: YoloV8Tflite? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val isProcessing = AtomicBoolean(false)

    private var reusableBitmap: Bitmap? = null
    private var reusableCroppedBitmap: Bitmap? = null
    private var reusablePixels: IntArray? = null

    private val tracker = TargetTracker()

    override fun onCreate() {
        super.onCreate()
        try {
            // NAMA FILE MODEL UDAH DIGANTI KE NANO
            yolo = YoloV8Tflite(assets, "yolov8n.tflite")
        } catch (e: Exception) {
            Log.e("Aimbot", "Model Gagal Load: ${e.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "START") {
            val resultCode = intent.getIntExtra("RESULT_CODE", Activity.RESULT_CANCELED)
            val data = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra("DATA", Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra("DATA")
            }
            if (data != null) {
                startForegroundService()
                startCapture(resultCode, data)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundService() {
        val channel = NotificationChannel("aimbot_ch", "Aimbot", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val notification = NotificationCompat.Builder(this, "aimbot_ch")
            .setContentTitle("Aimbot Engine")
            .setContentText("AI + Prediction aktif...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
        startForeground(1, notification)
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = mpm.getMediaProjection(resultCode, data)
        
        mediaProjection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {}
        }, Handler(Looper.getMainLooper()))
        
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        
        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "AimbotCapture",
            width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, null
        )

        imageReader?.setOnImageAvailableListener({ reader ->
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            if (!isProcessing.compareAndSet(false, true)) {
                image.close()
                return@setOnImageAvailableListener
            }
            try {
                val planes = image.planes
                val buffer = planes[0].buffer
                val pixelStride = planes[0].pixelStride
                val rowStride = planes[0].rowStride
                val rowPadding = rowStride - pixelStride * width
                
                val bmpWidth = width + rowPadding / pixelStride
                
                if (reusableBitmap == null) {
                    reusableBitmap = Bitmap.createBitmap(bmpWidth, height, Bitmap.Config.ARGB_8888)
                }
                reusableBitmap!!.copyPixelsFromBuffer(buffer)
                
                if (reusableCroppedBitmap == null) {
                    reusableCroppedBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    reusablePixels = IntArray(width * height)
                }
                
                reusableBitmap!!.getPixels(reusablePixels!!, 0, bmpWidth, 0, 0, width, height)
                reusableCroppedBitmap!!.setPixels(reusablePixels!!, 0, width, 0, 0, width, height)

                executor.execute {
                    try {
                        val target = yolo?.detect(reusableCroppedBitmap!!, width, height)
                        if (target != null) {
                            val (predX, predY) = tracker.predict(target.first, target.second)
                            AimbotAccessibilityService.instance?.dragToHead(predX, predY)
                        } else {
                            tracker.reset()
                        }
                    } finally {
                        isProcessing.set(false)
                    }
                }
            } catch (e: Exception) {
                Log.e("Aimbot", "Capture Error: ${e.message}")
                isProcessing.set(false)
            } finally {
                image.close()
            }
        }, null)
    }

    override fun onDestroy() {
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        executor.shutdown()
        reusableBitmap?.recycle()
        reusableCroppedBitmap?.recycle()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class TargetTracker {
    private var lastX = 0f
    private var lastY = 0f
    private var lastTime = 0L
    
    private var velocityX = 0f
    private var velocityY = 0f
    private var isTracking = false
    
    // Prediksi 25ms
    private val leadTimeMs = 25f 
    
    private val smoothingFactor = 0.6f 

    fun predict(currentX: Float, currentY: Float): Pair<Float, Float> {
        val currentTime = System.currentTimeMillis()
        
        if (!isTracking) {
            isTracking = true
            lastX = currentX
            lastY = currentY
            lastTime = currentTime
            return Pair(currentX, currentY)
        }

        val dt = (currentTime - lastTime).toFloat()
        if (dt > 0 && dt < 300) { 
            val rawVx = (currentX - lastX) / dt
            val rawVy = (currentY - lastY) / dt

            velocityX = (rawVx * (1f - smoothingFactor)) + (velocityX * smoothingFactor)
            velocityY = (rawVy * (1f - smoothingFactor)) + (velocityY * smoothingFactor)
        }

        lastX = currentX
        lastY = currentY
        lastTime = currentTime

        val predictedX = currentX + (velocityX * leadTimeMs)
        val predictedY = currentY + (velocityY * leadTimeMs)

        return Pair(predictedX, predictedY)
    }

    fun reset() {
        isTracking = false
        velocityX = 0f
        velocityY = 0f
    }
}

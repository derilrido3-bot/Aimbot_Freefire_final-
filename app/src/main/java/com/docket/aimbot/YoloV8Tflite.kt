package com.docket.aimbot

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.GpuDelegate
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class YoloV8Tflite(assets: AssetManager, modelPath: String) {
    private var interpreter: Interpreter? = null
    private val inputSize = 640
    
    init {
        try {
            val options = Interpreter.Options()
            // Coba pake GPU dulu
            try {
                val gpuDelegate = GpuDelegate()
                options.addDelegate(gpuDelegate)
            } catch (e: Exception) {
                Log.e("Aimbot", "GPU Gagal, pindah ke CPU: ${e.message}")
                options.setNumThreads(4) // Fallback ke CPU kalau Helio G99 nolak
            }
            interpreter = Interpreter(loadModel(assets, modelPath), options)
        } catch (e: Exception) {
            Log.e("Aimbot", "Gagal Load Model: ${e.message}")
        }
    }

    private fun loadModel(assets: AssetManager, path: String): MappedByteBuffer {
        val file = assets.openFd(path)
        val inputStream = FileInputStream(file.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, file.startOffset, file.declaredLength)
    }

    fun detect(bitmap: Bitmap, screenWidth: Int, screenHeight: Int): Pair<Float, Float>? {
        val currentInterpreter = interpreter ?: return null
        
        val resized = Bitmap.createScaledBitmap(bitmap, inputSize, inputSize, true)
        val inputBuffer = ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
        }
        
        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        for (p in pixels) {
            inputBuffer.putFloat(((p shr 16 and 0xFF) / 255.0f))
            inputBuffer.putFloat(((p shr 8 and 0xFF) / 255.0f))
            inputBuffer.putFloat(((p and 0xFF) / 255.0f))
        }

        // Deteksi bentuk output secara dinamis biar ga crash
        val outputShape = currentInterpreter.getOutputTensor(0).shape() 
        // Bentuk biasanya [1, 5, 8400] atau [1, 84, 8400]
        
        val outputBuffer = Array(outputShape[0]) { Array(outputShape[1]) { FloatArray(outputShape[2]) } }
        
        try {
            currentInterpreter.run(inputBuffer, outputBuffer)
        } catch (e: Exception) {
            return null
        }

        var bestConf = 0f
        var bestX = 0f
        var bestY = 0f

        for (i in 0 until outputShape[2]) {
            val conf = outputBuffer[0][4][i] // Confidence score
            if (conf > 0.55f && conf > bestConf) {
                bestConf = conf
                val xCenter = outputBuffer[0][0][i]
                val yCenter = outputBuffer[0][1][i]
                
                bestX = xCenter * (screenWidth.toFloat() / inputSize)
                bestY = yCenter * (screenHeight.toFloat() / inputSize)
            }
        }

        return if (bestConf > 0f) Pair(bestX, bestY) else null
    }
}

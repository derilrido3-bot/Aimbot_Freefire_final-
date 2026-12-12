package com.docket.aimbot

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.util.Log
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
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
            val options = Interpreter.Options().apply { setNumThreads(4) }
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
        
        val inputTensor = currentInterpreter.getInputTensor(0)
        val isFloat = inputTensor.dataType() == DataType.FLOAT32
        
        val inputBuffer = if (isFloat) {
            ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3 * 4).apply { order(ByteOrder.nativeOrder()) }
        } else {
            ByteBuffer.allocateDirect(1 * inputSize * inputSize * 3).apply { order(ByteOrder.nativeOrder()) }
        }
        
        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        
        for (p in pixels) {
            val r = (p shr 16 and 0xFF)
            val g = (p shr 8 and 0xFF)
            val b = (p and 0xFF)
            if (isFloat) {
                inputBuffer.putFloat(r / 255.0f)
                inputBuffer.putFloat(g / 255.0f)
                inputBuffer.putFloat(b / 255.0f)
            } else {
                inputBuffer.put(r.toByte())
                inputBuffer.put(g.toByte())
                inputBuffer.put(b.toByte())
            }
        }

        val outputShape = currentInterpreter.getOutputTensor(0).shape()
        var bestConf = 0f
        var bestX = 0f
        var bestY = 0f

        if (isFloat) {
            val outputBuffer = Array(outputShape[0]) { Array(outputShape[1]) { FloatArray(outputShape[2]) } }
            try { currentInterpreter.run(inputBuffer, outputBuffer) } catch (e: Exception) { return null }
            
            for (i in 0 until outputShape[2]) {
                val conf = outputBuffer[0][4][i]
                if (conf > 0.55f && conf > bestConf) {
                    bestConf = conf
                    bestX = outputBuffer[0][0][i] * (screenWidth.toFloat() / inputSize)
                    bestY = outputBuffer[0][1][i] * (screenHeight.toFloat() / inputSize)
                }
            }
        } else {
            val outputBuffer = Array(outputShape[0]) { Array(outputShape[1]) { ByteArray(outputShape[2]) } }
            try { currentInterpreter.run(inputBuffer, outputBuffer) } catch (e: Exception) { return null }
            
            val outputTensor = currentInterpreter.getOutputTensor(0)
            // FIX: quantizationParams()
            val scale = outputTensor.quantizationParams().scale
            val zeroPoint = outputTensor.quantizationParams().zeroPoint

            for (i in 0 until outputShape[2]) {
                // FIX: Casting ke Float biar ga Overload Ambiguity
                val conf = (outputBuffer[0][4][i].toFloat() - zeroPoint.toFloat()) * scale
                if (conf > 0.55f && conf > bestConf) {
                    bestConf = conf
                    val xRaw = (outputBuffer[0][0][i].toFloat() - zeroPoint.toFloat()) * scale
                    val yRaw = (outputBuffer[0][1][i].toFloat() - zeroPoint.toFloat()) * scale
                    bestX = xRaw * (screenWidth.toFloat() / inputSize)
                    bestY = yRaw * (screenHeight.toFloat() / inputSize)
                }
            }
        }

        return if (bestConf > 0f) Pair(bestX, bestY) else null
    }
}

package com.docket.aimbot

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import rikka.shizuku.Shizuku

object ShizukuManager {
    const val REQUEST_CODE_SHIZUKU = 103

    fun isShizukuAvailable(): Boolean {
        return try {
            !Shizuku.isPreV11() && Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    fun requestPermission(listener: Shizuku.OnRequestPermissionResultListener) {
        if (isShizukuAvailable() && !hasPermission()) {
            Shizuku.addRequestPermissionResultListener(listener)
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        }
    }

    fun forceOverlayPermission(context: Context) {
        if (!hasPermission()) return

        Thread {
            try {
                val process = Shizuku.newProcess(
                    arrayOf("pm", "grant", context.packageName, "android.permission.SYSTEM_ALERT_WINDOW"),
                    null, null
                )
                process.waitFor()
            } catch (e: Exception) {
                Log.e("Aimbot", "Gagal paksa izin Overlay: ${e.message}")
            }
        }.start()
    }
}

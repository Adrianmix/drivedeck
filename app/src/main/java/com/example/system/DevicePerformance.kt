package com.example.system

import android.app.ActivityManager
import android.content.Context
import com.example.data.PerformanceMode

object DevicePerformance {
    const val LOW_RAM_THRESHOLD_BYTES: Long = 2_700L * 1024L * 1024L

    @Volatile
    private var cachedLowRam: Boolean? = null

    fun isLowRamDevice(context: Context): Boolean {
        cachedLowRam?.let { return it }
        val detected = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am == null) {
                false
            } else if (am.isLowRamDevice) {
                true
            } else {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                info.totalMem in 1L..LOW_RAM_THRESHOLD_BYTES
            }
        }.getOrDefault(false)
        cachedLowRam = detected
        return detected
    }

    fun resolvePerformanceMode(mode: PerformanceMode, isLowRamDevice: Boolean): Boolean = when (mode) {
        PerformanceMode.ON -> true
        PerformanceMode.OFF -> false
        PerformanceMode.AUTO -> isLowRamDevice
    }
}

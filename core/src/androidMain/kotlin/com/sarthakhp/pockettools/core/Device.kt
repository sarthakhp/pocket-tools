package com.sarthakhp.pockettools.core

import android.content.Context
import android.os.BatteryManager
import android.os.Environment
import android.os.PowerManager

/** Why heavy work should wait, or null when the phone is fine. */
fun Context.busyReason(): String? {
    val power = getSystemService(PowerManager::class.java)
    val battery = getSystemService(BatteryManager::class.java)
    val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return when {
        power.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> "The phone is too hot."
        level in 1..14 && !battery.isCharging -> "The battery is low. Charge the phone."
        else -> null
    }
}

fun freeBytes(): Long = Environment.getExternalStorageDirectory().usableSpace

fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

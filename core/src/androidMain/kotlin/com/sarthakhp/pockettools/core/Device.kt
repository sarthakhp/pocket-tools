package com.sarthakhp.pockettools.core

import android.content.Intent
import android.content.IntentFilter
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

/** The battery temperature, the only one apps may read, and Android's own verdict on the heat. */
fun Context.heatText(): String? {
    val status = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val tenths = status?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    if (tenths <= 0) return null
    val level = getSystemService(PowerManager::class.java).currentThermalStatus
    val word = when {
        level >= PowerManager.THERMAL_STATUS_SEVERE -> "Hot"
        level >= PowerManager.THERMAL_STATUS_LIGHT -> "Warm"
        else -> "Normal"
    }
    return "Phone ${tenths / 10}.${tenths % 10} °C · $word"
}

fun freeBytes(): Long = Environment.getExternalStorageDirectory().usableSpace

fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

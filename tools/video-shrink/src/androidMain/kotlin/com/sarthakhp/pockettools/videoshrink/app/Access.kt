package com.sarthakhp.pockettools.videoshrink.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.sarthakhp.pockettools.core.hasAllFilesAccess

private val runtime = arrayOf(
    Manifest.permission.READ_MEDIA_VIDEO,
    Manifest.permission.ACCESS_MEDIA_LOCATION,
    Manifest.permission.POST_NOTIFICATIONS,
)

private fun Context.granted(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** What is still missing, in words. Null when the tool can work. */
fun Context.missingAccess(): String? = when {
    !granted(Manifest.permission.READ_MEDIA_VIDEO) -> "Allow access to your videos so the app can find them."
    !hasAllFilesAccess() ->
        "Turn on \"All files access\" so the small video can take the old one's place and name."
    else -> null
}

/** Asks for the next missing thing. */
@SuppressLint("BatteryLife")
fun Activity.requestNextAccess() {
    val app = Uri.parse("package:$packageName")
    val power = getSystemService(PowerManager::class.java)
    when {
        !granted(Manifest.permission.READ_MEDIA_VIDEO) -> requestPermissions(runtime, 1)
        !hasAllFilesAccess() ->
            startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, app))
        !power.isIgnoringBatteryOptimizations(packageName) ->
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, app))
    }
}

package com.sarthakhp.pockettools.core

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A small on-phone log, so bugs that only happen there can be read and shared. */
class AppLog(context: Context) {
    private val file = File(context.filesDir, "app.log")

    @Synchronized
    fun add(line: String, error: Throwable? = null) {
        val time = SimpleDateFormat("dd MMM HH:mm:ss", Locale.US).format(Date())
        val text = if (error == null) line else "$line: ${error.stackTraceToString().take(1500)}"
        Log.i("PocketTools", text)
        if (file.length() > MAX_BYTES) file.writeText(file.readText().takeLast(MAX_BYTES / 2))
        file.appendText("$time  $text\n")
    }

    @Synchronized
    fun read(): String = if (file.exists()) file.readText() else ""

    private companion object {
        const val MAX_BYTES = 200_000
    }
}

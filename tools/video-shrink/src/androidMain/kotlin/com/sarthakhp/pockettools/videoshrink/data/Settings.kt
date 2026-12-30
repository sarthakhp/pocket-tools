package com.sarthakhp.pockettools.videoshrink.data

import android.content.Context
import androidx.core.content.edit

class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("video-shrink", Context.MODE_PRIVATE)

    var weeklySuggestion: Boolean
        get() = prefs.getBoolean("weekly", false)
        set(value) = prefs.edit { putBoolean("weekly", value) }

    var lastPreset: String
        get() = prefs.getString("preset", "balanced")!!
        set(value) = prefs.edit { putString("preset", value) }
}

package com.example.othello.study.settings

import android.content.Context

internal class AudioSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("chanriva_audio_settings", Context.MODE_PRIVATE)

    var opponentSounds: Boolean
        get() = preferences.getBoolean("opponent_sounds", true)
        set(value) = preferences.edit().putBoolean("opponent_sounds", value).apply()
}

package com.parsludo.app.data

import android.content.Context
import android.content.SharedPreferences

data class AppSettings(
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val fast: Boolean = false
)

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("pars_ludo", Context.MODE_PRIVATE)

    var settings: AppSettings
        get() = AppSettings(
            sound = sp.getBoolean(KEY_SOUND, true),
            vibration = sp.getBoolean(KEY_VIBRATION, true),
            fast = sp.getBoolean(KEY_FAST, false)
        )
        set(value) {
            sp.edit()
                .putBoolean(KEY_SOUND, value.sound)
                .putBoolean(KEY_VIBRATION, value.vibration)
                .putBoolean(KEY_FAST, value.fast)
                .apply()
        }

    var savedGame: String?
        get() = sp.getString(KEY_GAME, null)
        set(value) {
            sp.edit().putString(KEY_GAME, value).apply()
        }

    var savedConfig: String?
        get() = sp.getString(KEY_CONFIG, null)
        set(value) {
            sp.edit().putString(KEY_CONFIG, value).apply()
        }

    fun clearSavedGame() {
        sp.edit().remove(KEY_GAME).remove(KEY_CONFIG).apply()
    }

    private companion object {
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATION = "vibration"
        const val KEY_FAST = "fast"
        const val KEY_GAME = "saved_game"
        const val KEY_CONFIG = "saved_config"
    }
}

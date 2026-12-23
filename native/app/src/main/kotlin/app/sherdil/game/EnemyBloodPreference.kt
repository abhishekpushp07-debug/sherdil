package app.sherdil.game

import android.content.SharedPreferences

internal class EnemyBloodPreference(private val settings: SharedPreferences) {
    var enabled: Boolean
        get() = settings.getBoolean(KEY, true)
        set(value) { settings.edit().putBoolean(KEY, value).apply() }

    private companion object {
        const val KEY = "enemy_blood_enabled"
    }
}

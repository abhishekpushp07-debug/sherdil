package app.sherdil.game

import android.content.SharedPreferences
import app.sherdil.game.words.GameLanguage

internal class ChapterLanguagePreference(private val settings: SharedPreferences) {
    var radioLanguage: GameLanguage
        get() = GameLanguage.read(settings.getString(KEY, null))
        set(value) { settings.edit().putString(KEY, value.id).apply() }

    private companion object {
        const val KEY = "chapter_03_radio_language"
    }
}

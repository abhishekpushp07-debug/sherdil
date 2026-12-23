package app.sherdil.game

import android.content.SharedPreferences
import app.sherdil.game.words.GameLanguage
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterLanguagePreferenceTest {
    @Test fun readsStableIdsAcrossInstancesAndDefaultsToHinglish() {
        val disk = TestPreferences()
        assertEquals(GameLanguage.HINGLISH, ChapterLanguagePreference(disk.open()).radioLanguage)

        for ((language, id) in listOf(
            GameLanguage.HINDI to "hindi",
            GameLanguage.ENGLISH to "english",
            GameLanguage.HINGLISH to "hinglish",
        )) {
            ChapterLanguagePreference(disk.open()).radioLanguage = language
            assertEquals(mapOf("chapter_03_radio_language" to id), disk.values)
            assertEquals(language, ChapterLanguagePreference(disk.open()).radioLanguage)
        }

        disk.values["chapter_03_radio_language"] = "future-language"
        assertEquals(GameLanguage.HINGLISH, ChapterLanguagePreference(disk.open()).radioLanguage)
    }

    private class TestPreferences {
        val values = mutableMapOf<String, String>()

        fun open(): SharedPreferences = proxy(SharedPreferences::class.java) { _, method, args ->
            when (method) {
                "getString" -> values[args[0] as String] ?: args[1]
                "edit" -> {
                    val pending = mutableMapOf<String, String>()
                    proxy(SharedPreferences.Editor::class.java) { editor, editMethod, editArgs ->
                        when (editMethod) {
                            "putString" -> editor.also { pending[editArgs[0] as String] = editArgs[1] as String }
                            "apply" -> { values.putAll(pending); null }
                            else -> error("Unexpected preference edit $editMethod")
                        }
                    }
                }
                else -> error("Unexpected preference method $method")
            }
        }

        private fun <T> proxy(type: Class<T>, call: (Any, String, Array<out Any?>) -> Any?): T =
            checkNotNull(type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { self, method, args ->
                call(self, method.name, args ?: emptyArray())
            }))
    }
}

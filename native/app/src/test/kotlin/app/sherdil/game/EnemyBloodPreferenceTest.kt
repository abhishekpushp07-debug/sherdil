package app.sherdil.game

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnemyBloodPreferenceTest {
    @Test fun enemyBloodDefaultsOnAndPersistsAcrossTitleRecreation() {
        val disk = FakePreferences()
        assertTrue(EnemyBloodPreference(disk.open()).enabled)

        EnemyBloodPreference(disk.open()).enabled = false
        assertFalse(EnemyBloodPreference(disk.open()).enabled)
        assertEquals(1, disk.writes)

        EnemyBloodPreference(disk.open()).enabled = true
        assertTrue(EnemyBloodPreference(disk.open()).enabled)
        assertEquals(2, disk.writes)
        assertEquals(mapOf("enemy_blood_enabled" to true), disk.values)
    }

    private class FakePreferences {
        val values = mutableMapOf<String, Boolean>()
        var writes = 0
            private set

        fun open(): SharedPreferences = proxy(SharedPreferences::class.java) { _, name, args ->
            when (name) {
                "getBoolean" -> values[args[0] as String] ?: args[1] as Boolean
                "edit" -> editor()
                else -> error("Unexpected preference operation $name")
            }
        }

        private fun editor(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Boolean>()
            return proxy(SharedPreferences.Editor::class.java) { self, name, args ->
                when (name) {
                    "putBoolean" -> self.also { pending[args[0] as String] = args[1] as Boolean }
                    "apply" -> { values.putAll(pending); writes++; null }
                    else -> error("Unexpected editor operation $name")
                }
            }
        }

        private fun <T> proxy(type: Class<T>, apply: (Any, String, Array<out Any>) -> Any?): T =
            requireNotNull(type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { self, method, args ->
                apply(self, method.name, args ?: emptyArray())
            }))
    }
}

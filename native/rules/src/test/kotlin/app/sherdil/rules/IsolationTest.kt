package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import java.io.File
import kotlin.io.path.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** A stand-in for a rule that reaches for a screen. */
private object Screen {
    val red: Int = java.awt.Color.RED.rgb
}

class IsolationTest {
    private val outside = listOf("android/", "androidx/", "com/google/android/", "java/awt/", "javax/swing/", "org/lwjgl/")

    /** A class file names everything it uses as plain text, so a forbidden package shows up in the bytes. */
    private fun used(classes: List<File>): List<String> {
        assertTrue(classes.isNotEmpty())
        val text = classes.joinToString { it.readText(Charsets.ISO_8859_1) }
        return outside.filter { it in text }
    }

    private fun classesBeside(type: Class<*>): List<File> =
        type.protectionDomain.codeSource.location.toURI().toPath().toFile().walk().filter { it.extension == "class" }.toList()

    @Test
    fun `Build · the rules use neither Android nor graphics`() {
        assertEquals(emptyList(), used(classesBeside(World::class.java)))
        assertEquals(listOf("java/awt/"), used(classesBeside(Screen::class.java).filter { it.name == "Screen.class" }))
        assertFailsWith<ClassNotFoundException> { Class.forName("android.app.Activity") }
    }

    @Test
    fun `World · two runs side by side stay apart`() {
        val range = SCENARIOS.getValue("range")()
        val rules = Rules.BASE.with(Stage.AI) { it.foes[0].heading += it.rng.next() }
        // The solo runs come first, so state that leaks between worlds cannot hide in both.
        val solo = listOf(3L, 4L).associateWith { range.run(it, rules, randomPilot(it), maxTicks = 300).fingerprint }
        val worlds = listOf(3L, 4L).map { it to range.world(it) }
        val pilots = listOf(randomPilot(3), randomPilot(4))
        repeat(300) { for ((index, pair) in worlds.withIndex()) rules.step(pair.second, pilots[index](pair.second)) }
        for ((seed, world) in worlds) assertEquals(solo[seed], world.fingerprint(), "seed $seed")
        assertEquals(2, worlds.map { it.second.fingerprint() }.toSet().size)
    }
}

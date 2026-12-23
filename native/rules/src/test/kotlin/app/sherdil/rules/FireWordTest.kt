package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FireWordTest {
    @Test
    fun `Strings · fire controls exist in three languages`() {
        val row = Regex("""^ *'(fire\.\w+)': \['(.+)', '(.+)', '(.+)'],$""", RegexOption.MULTILINE)
        val shared = row.findAll(Design.text("src/core/data/strings.ts")).map { it.destructured.toList() }.toList()
        assertEquals(listOf("fire.hold", "fire.free", "fire.single", "fire.burst", "fire.auto"), shared.map { it[0] })
        assertEquals(shared, FireWord.entries.map { listOf(it.key, it.hinglish, it.hindi, it.english) })
        assertTrue(FireWord.entries.all { word -> word.hindi.all { it in '\u0900'..'\u097F' || it in " -" } }, "Hindi is written in Devanagari")
    }
}

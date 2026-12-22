package app.sherdil.ai.minds

import app.sherdil.rules.Vec2
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Enemies know only what their own senses tell them. */
class HonestyTest {
    private val comments = Regex("""/\*.*?\*/|//[^\n]*""", RegexOption.DOT_MATCHES_ALL)

    /** Where the soldier is, whom he sees, what his player presses, and noises that a foe may not have heard. */
    private val secrets = Regex("""\b(soldier|visible|controls|lastControls|canSee|Step|Noise|Shot)\b""")

    private fun leaks(source: String) = secrets.findAll(source.replace(comments, "")).map { it.value }.toList()

    @Test
    fun `Honesty · the code of the minds never reads the soldier`() {
        val main = File(System.getProperty("repo"), "native/ai/n022/src/main")
        val sources = main.walk().filter { it.extension == "kt" }.toList()
        assertTrue(sources.any { it.name == "Minds.kt" }, "The scan found no code in $main")
        for (source in sources) assertEquals(emptyList(), leaks(source.readText()), "$source looks at the soldier")
    }

    @Test
    fun `Honesty · the scan catches a cheat and ignores a comment`() {
        assertEquals(listOf("soldier"), leaks("val at = world.soldier.pos // the soldier"))
        assertEquals(listOf("soldier"), leaks("with(world) { soldier.pos }"))
        assertEquals(listOf("Shot"), leaks("world.events.filterIsInstance<Event.Shot>()"))
        assertEquals(emptyList(), leaks("/** The soldier\n * is visible. */ val soldiers = 1"))
    }

    @Test
    fun `Honesty · a foe acts the same wherever an unseen silent soldier stands`() {
        val here = Vec2(5.0, 5.0)
        val states = listOf(State.Routine, State.Suspicious(here), State.Alert(here), State.Combat(here), State.Lost(here))
        val (near, away) = listOf(Vec2(20.0, 30.0), Vec2(59.0, 59.0)).map { soldier ->
            val world = field(*Array(states.size) { Vec2(10.0 + 8 * it, 20.0) }, soldier = soldier)
            world.foes.forEachIndexed { index, foe -> world.mind(foe).state = states[index] }
            List(1800) {
                val events = world.play()
                val men = world.foes.map { listOf(it.pos, it.heading, it.stance, world.mind(it).state, world.mind(it).pose) }
                Triple(events, men, world.rng.copy().next())
            }
        }
        assertEquals(near, away)
    }
}

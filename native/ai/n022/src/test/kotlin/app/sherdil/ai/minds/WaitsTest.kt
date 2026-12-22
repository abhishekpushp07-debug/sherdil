package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How long each state lasts. The men stand where the test puts them, unless it says otherwise. */
class WaitsTest {
    private val spot = Vec2(20.0, 20.0)

    /** A man who has just grown suspicious of the spot. */
    private fun suspicious(at: Vec2 = Vec2(21.0, 20.0), seed: Long = 7, blur: Double = 0.0): World {
        val world = field(at, seed = seed)
        world.sense().aware = 35.0
        world.sense().heard = Heard(spot, 0, 6.0, blur)
        world.play()
        assertEquals(State.Suspicious(spot, blur), world.mind().state)
        return world
    }

    /** Ticks until his next change, and the change itself. */
    private fun World.nextChange(limit: Int = 1800): Pair<Int, Changed>? {
        repeat(limit) { index -> play().firstNotNullOfOrNull { it as? Changed }?.let { return index + 1 to it } }
        return null
    }

    @Test
    fun `States · suspicion ends after the look`() {
        val ticks = (1L..200L).map { seed ->
            val world = suspicious(seed = seed)
            world.sense().aware = 0.0
            val (tick, change) = checkNotNull(world.nextChange(), { "He looks for ever" })
            assertEquals(Changed(1, State.Suspicious(spot), State.Routine, Why.NOTHING_THERE), change)
            assertEquals(0.0, world.sense().base, "A false alarm leaves him as he was")
            tick
        }
        assertTrue(ticks.min() in 240..255 && ticks.max() in 345..361, "The looks took from ${ticks.min()} to ${ticks.max()} ticks")
        assertEquals(ticks[6], suspicious(seed = 7).nextChange()?.first, "The same seed gives the same look")
    }

    @Test
    fun `States · the look begins only at the spot, or where the sound may have been`() {
        assertTrue(suspicious(Vec2(21.49, 20.0)).nextChange() != null)
        assertEquals(null, suspicious(Vec2(27.5, 20.0), blur = 7.0).nextChange())
        assertTrue(suspicious(Vec2(26.9, 20.0), blur = 7.0).nextChange() != null)
    }

    @Test
    fun `States · a new noise moves the spot and starts the look again`() {
        val world = suspicious()
        world.play(150)
        val other = Vec2(21.0, 21.0)
        world.sense().hear(world, other)
        assertEquals(emptyList(), world.play(1 + 239))
        assertEquals(State.Suspicious(other), world.mind().state)
        val (tick, change) = checkNotNull(world.nextChange())
        assertEquals(State.Routine, change.to)
        assertTrue(tick <= 122)
    }

    @Test
    fun `States · what is left of his awareness does not start a second look`() {
        val world = suspicious()
        world.sense().aware = 60.0
        assertTrue(world.nextChange() != null)
        assertEquals(null, world.nextChange(), "Nothing new happened")
        world.sense().hear(world, spot)
        assertEquals(Changed(1, State.Routine, State.Suspicious(spot), Why.HEARD), world.play().single())
    }

    @Test
    fun `States · a look waits while he is far and until he is back at the spot`() {
        val world = suspicious()
        val whole = checkNotNull(world.copy().nextChange()).first
        world.play(90)
        world.sense().far = true
        world.play(3600)
        world.foes[0].pos = Vec2(40.0, 40.0)
        world.sense().far = false
        world.play(1)
        assertEquals(State.Suspicious(spot), world.mind().state)
        world.foes[0].pos = Vec2(21.0, 20.0)
        assertEquals(whole - 90, world.nextChange()?.first)
    }
}

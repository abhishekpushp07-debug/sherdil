package app.sherdil.actors.walk

import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoweringTest {
    private class Seen(val tick: Int, val at: Double, val stance: Stance, val guard: Guard)

    /** Plays the rules and reads how low he is after every tick. The first entry is before the first tick. */
    private fun play(world: World, ticks: Int, input: (Int) -> Input): List<Seen> {
        val low = Lowering()
        fun seen(tick: Int): Seen {
            low.observe(world.soldier)
            return Seen(tick, low.at, world.soldier.stance, world.soldier.guard)
        }
        return listOf(seen(0)) + (1..ticks).map {
            Rules.BASE.step(world, input(it))
            seen(it)
        }
    }

    private fun wall(height: CoverKind = CoverKind.SANDBAG_WALL) = Scenario(
        "wall", Size(100.0, 100.0), Vec2(50.0, 50.6), cover = listOf(ScenarioCover(height, Shape.Box(45.0, 49.0, 10.0, 1.0))),
    ).world(seed = 7)

    private fun List<Seen>.show() = joinToString(" ") { "%d:%.2f".format(it.tick, it.at) }

    @Test
    fun `Lowering · he is down and up again on the tick the rules say`() {
        val seen = play(field(), 40) { Input(stance = if (it <= 20) Stance.CROUCH else Stance.STAND) }
        println(seen.show())
        val down = seen.first { it.stance == Stance.CROUCH }.tick
        val up = seen.first { it.tick > down && it.stance == Stance.STAND }.tick
        assertEquals(CROUCH_TICKS, down)
        assertEquals(1.0, seen[down].at)
        assertEquals(0.0, seen[up].at)
        for (i in 1..down) assertTrue(seen[i].at > seen[i - 1].at, "He does not sink on tick $i: ${seen.show()}")
        for (i in 21..up) assertTrue(seen[i].at < seen[i - 1].at, "He does not rise on tick $i: ${seen.show()}")
        assertTrue(seen.zipWithNext { a, b -> abs(b.at - a.at) }.max() < 0.25, seen.show())
    }

    @Test
    fun `Lowering · a change taken back at any tick returns to the start`() {
        for (tick in 1 until CROUCH_TICKS) {
            val seen = play(field(), 30) { Input(stance = if (it <= tick) Stance.CROUCH else Stance.STAND) }
            assertEquals(0.0, seen[tick + CROUCH_TICKS].at, "After $tick: ${seen.show()}")
            assertTrue(seen.all { it.at > -0.02 && it.at < 1.0 }, "After $tick: ${seen.show()}")
            assertTrue(seen.zipWithNext { a, b -> abs(b.at - a.at) }.max() < 0.30, "After $tick: ${seen.show()}")
        }
    }

    @Test
    fun `Lowering · protection and height change on the same tick`() {
        val seen = play(wall(), 60) { Input(aad = it in 1..20 || it > 40) }
        println(seen.show())
        assertTrue(seen.any { it.guard == Guard.PEEKING } && seen.count { it.guard == Guard.DUCKED } > 30)
        for ((before, now) in seen.zipWithNext()) {
            if (before.guard == Guard.DUCKED && now.guard == Guard.PEEKING) assertTrue(before.at > 1.4 && now.at < 1.15, "Tick ${now.tick}: ${seen.show()}")
            if (before.guard == Guard.PEEKING && now.guard == Guard.DUCKED) assertEquals(2.0, now.at)
        }
        // The rules protect him at once when he first ducks. A body needs its time.
        for (s in seen) if (s.guard == Guard.DUCKED && s.tick > DUCK_TICKS) assertTrue(s.at > 1.4, "Tick ${s.tick}: ${seen.show()}")
        // Up at last he keeps his knees bent, ready to drop again.
        assertEquals(0.3, seen[40].at)
    }

    @Test
    fun `Lowering · however he taps the button he never goes below the tuck or shows himself while he is protected`() {
        for (hold in 1..12) for (off in 1..14) {
            val seen = play(wall(), hold + off + 20) { Input(aad = it <= hold || it > hold + off) }
            assertTrue(seen.all { it.at <= 2.0 }, "$hold, $off: ${seen.show()}")
            var ducked = 0
            for (s in seen) {
                ducked = if (s.guard == Guard.DUCKED) ducked + 1 else 0
                if (ducked > DUCK_TICKS) assertTrue(s.at >= 1.44, "$hold, $off, tick ${s.tick}: ${seen.show()}")
            }
        }
    }
}

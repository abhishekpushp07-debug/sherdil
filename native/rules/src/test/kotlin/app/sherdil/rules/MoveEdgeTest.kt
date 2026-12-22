package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Awkward places and hasty thumbs. Every number here comes from the pocket cards. */
class MoveEdgeTest {
    private val rules = Rules.BASE

    private fun field(at: Vec2, vararg shapes: Shape) = World(
        seed = 7, size = Size(20.0, 20.0), soldier = Soldier(0, at, 100.0), nextId = 100,
        cover = shapes.mapIndexed { index, shape -> Cover(index + 1L, CoverKind.STONE_WALL_HIGH, shape, 0.0) },
    )

    @Test
    fun `Move · he cannot squeeze between a boulder and the edge of the map`() {
        for (side in listOf(1, -1)) for (degrees in -40..40 step 5) {
            // The gap at the edge is half a metre and he is 0.7 m wide.
            val world = field(Vec2(0.5, 10.0 + 3.0 * side), Shape.Circle(1.5, 10.0, 1.0))
            val turn = degrees * PI / 180
            repeat(60) {
                rules.step(world, Input(mx = StrictMath.sin(turn), my = -side * StrictMath.cos(turn), sprint = true))
                val at = world.soldier.pos
                val where = "Side $side, $degrees degrees, tick ${world.tick} at $at"
                assertTrue(at.x >= 0.35 && hypot(at.x - 1.5, at.y - 10.0) >= 1.35 - 1e-9, where)
                assertFalse(at.x < 1.5 && (at.y - 10.0) * side < 0.0, where)
            }
        }
    }

    @Test
    fun `Move · tapping crouch and stand in turn changes nothing`() {
        val world = field(Vec2(10.0, 10.0))
        repeat(60) { tick ->
            rules.step(world, Input(stance = if (tick % 8 < 7) Stance.CROUCH else Stance.STAND))
            assertEquals(Stance.STAND, world.soldier.stance)
            assertEquals(emptyList(), world.events.filterIsInstance<Event.StanceChanged>())
        }
        assertEquals(StanceChange(Stance.CROUCH, 4), world.soldier.change)
    }

    @Test
    fun `Move · a hasty thumb sprints only after a whole double push`() {
        /** Plays each set of controls for its number of ticks and tells how he moves at the end. */
        fun gait(vararg parts: Pair<Input, Int>): Gait {
            val world = field(Vec2(1.0, 10.0))
            for ((input, ticks) in parts) repeat(ticks) { rules.step(world, input) }
            return world.soldier.gait
        }
        val full = Input(mx = 1.0)
        val half = Input(mx = 0.5)
        assertEquals(Gait.SPRINT, gait(full to 6, Input() to 1, half to 2, full to 6), "One tick in the middle is a release")
        assertEquals(Gait.RUN, gait(full to 6, Input() to 2, Input(stance = Stance.CROUCH) to 1, Input(stance = Stance.STAND) to 1, full to 1), "He began to crouch")
        assertEquals(Gait.RUN, gait(full.copy(sprint = true) to 6, full to 1), "The button was let go")
    }

    @Test
    fun `Stamina · one empty bar tires him once and holds him for 45 ticks`() {
        val world = field(Vec2(1.0, 10.0)).also { it.soldier.stamina = 1.0 }
        val sprint = Input(mx = 1.0, sprint = true)
        var tired = 0
        val gaits = List(3 + 45 + 1) {
            rules.step(world, sprint)
            tired += world.events.count { it == Event.Tired }
            world.soldier.gait
        }
        // 0.4 a tick empties one point on the third.
        assertEquals(List(3) { Gait.SPRINT } + List(45) { Gait.RUN } + Gait.SPRINT, gaits)
        assertEquals(1, tired)
    }
}

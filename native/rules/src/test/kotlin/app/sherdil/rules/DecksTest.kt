package app.sherdil.rules

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A hut with a room, a roof and a stair along its east wall. */
class DecksTest {
    private val stair = Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17)
    private val landing = Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), height = 3.0, solid = true)
    private val roof = Deck.Floor(Shape.Box(81.0, 93.0, 6.0, 6.0), height = 3.0)

    /** North, west and south wall, and the east wall with its gap. The door is in the west. */
    private val walls = listOf(
        Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.3, 0.3, 2.1), Shape.Box(81.0, 96.9, 0.3, 1.8),
        Shape.Box(86.7, 93.3, 0.3, 4.1),
    )
    private val hut = Scenario(
        "hut", Size(100.0, 110.0), Vec2(87.65, 91.9),
        cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 110.0), Surface.GROUND, 4.0)),
        decks = listOf(stair, landing, roof),
    )
    private val north = Input(my = -1.0)
    private val south = Input(my = 1.0)
    private val west = Input(mx = -1.0)
    private val east = Input(mx = 1.0)

    private fun world(at: Vec2 = hut.soldier, raised: Double = 0.0) = hut.world(1).also {
        it.soldier.pos = at
        it.soldier.raised = raised
    }

    /** Holds the stick, and no tick may take him higher or lower than one tread. */
    private fun World.hold(input: Input, ticks: Int, until: (Soldier) -> Boolean = { false }) {
        repeat(ticks) {
            if (until(soldier)) return
            val before = soldier.raised
            Rules.BASE.step(this, input)
            assertTrue(abs(soldier.raised - before) <= stair.step + HAIR, "From $before to ${soldier.raised} at ${soldier.pos}")
        }
    }

    @Test
    fun `Stair · he walks up and down it, and no tick takes him farther than one tread`() {
        val world = world()
        world.hold(south, 200) { it.pos.y >= 94.85 }
        assertEquals(1.5, world.soldier.raised, 0.06)
        world.hold(south, 200) { it.pos.y >= 98.0 }
        assertEquals(3.0, world.soldier.raised)
        world.hold(west, 200) { it.pos.x <= 84.0 }
        assertTrue(world.soldier.pos.x <= 84.0, "He stands at ${world.soldier.pos}")
        assertEquals(3.0, world.soldier.raised)
        world.hold(east, 200) { it.pos.x >= 87.65 }
        world.hold(north, 300) { it.pos.y <= 91.9 }
        assertTrue(world.soldier.pos.y <= 91.9)
        assertEquals(0.0, world.soldier.raised)
    }
}

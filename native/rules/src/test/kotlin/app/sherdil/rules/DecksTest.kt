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

    /** Whether they see each other, and whether a round goes from the soldier to the foe and back. Always the same answer. */
    private fun World.open(me: Vec2, raised: Double, him: Vec2, hisRaised: Double, mine: Stance = Stance.STAND, his: Stance = Stance.STAND): Boolean {
        soldier.pos = me
        soldier.raised = raised
        soldier.stance = mine
        val foe = foes.firstOrNull() ?: foe(addFoe(FoeKind.PEHREDAR, him))!!
        foe.pos = him
        foe.raised = hisRaised
        foe.stance = his
        val answers = listOf(
            lineOfSight(this, soldier, foe), lineOfSight(this, foe, soldier),
            !bulletPath(this, soldier, foe, penetration = 0).blocked, !bulletPath(this, foe, soldier, penetration = 0).blocked,
        )
        assertEquals(1, answers.toSet().size, "$answers from $me at $raised to $him at $hisRaised, $mine and $his")
        return answers.first()
    }

    @Test
    fun `Floor · nobody sees or shoots through the ceiling between room and roof`() {
        val world = world()
        val places = listOf(Vec2(82.0, 94.0), Vec2(84.0, 96.0), Vec2(84.0, 96.5), Vec2(86.0, 98.0))
        for (room in places) for (above in places) for (mine in Stance.entries) for (his in Stance.entries) {
            assertEquals(false, world.open(room, 0.0, above, 3.0, mine, his))
            assertEquals(false, world.open(above, 3.0, room, 0.0, mine, his))
        }
        assertEquals(true, world.open(places[0], 0.0, places[3], 0.0), "Across the room")
        assertEquals(true, world.open(places[0], 3.0, places[3], 3.0), "Across the roof")
        assertEquals(true, world.open(Vec2(84.0, 96.0), 0.0, Vec2(75.0, 96.2), 0.0), "Out of the door")
    }

    @Test
    fun `Floor · the roof is defended as if it were not there`() {
        val world = world()
        val bare = hut.copy(decks = emptyList()).world(1)
        var open = 0
        for (x in 60..80 step 2) for (y in 88..104 step 4) for (edge in listOf(81.5, 82.0, 84.0)) for (stance in Stance.entries) {
            val sees = bare.open(Vec2(edge, 96.0), 3.0, Vec2(x.toDouble(), y.toDouble()), 0.0, stance)
            assertEquals(sees, world.open(Vec2(edge, 96.0), 3.0, Vec2(x.toDouble(), y.toDouble()), 0.0, stance))
            if (sees) open++
        }
        assertTrue(open > 100, "Only $open lines were open")
    }
}

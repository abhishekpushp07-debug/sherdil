package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TakeCoverTest {
    private fun world(at: Vec2, vararg cover: Pair<CoverKind, Shape>, foe: Vec2? = null) = Scenario(
        id = "cover", size = Size(60.0, 60.0), soldier = at,
        cover = cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, id = 1L + index) },
        foes = listOfNotNull(foe).map { ScenarioFoe(9, FoeKind.BANDOOKCHI, it) },
    ).world(seed = 7)

    private fun World.play(input: Input, ticks: Int = 1) = apply { repeat(ticks) { Rules.BASE.step(this, input) } }

    @Test
    fun `Cover · soldier has open, ducked and peeking states`() {
        val world = world(Vec2(30.0, 30.0))
        val neutral = Input()
        for (button in listOf(neutral.aad, neutral.blind, neutral.roll, neutral.climb)) assertFalse(button)
        assertEquals(Guard.OPEN, world.play(neutral).soldier.guard)

        for (guard in listOf(Guard.DUCKED, Guard.PEEKING)) {
            world.soldier.shelter = Shelter(cover = 1, heading = 0.0, guard)
            assertEquals(guard, world.soldier.guard)
            assertEquals(guard, world.copy().soldier.guard)
        }
        val prints = Guard.entries.map { guard ->
            world.soldier.shelter = if (guard == Guard.OPEN) null else Shelter(cover = 1, heading = 0.0, guard)
            world.fingerprint()
        }
        assertEquals(3, prints.toSet().size)
        for (pressed in listOf(Input(aad = true), Input(blind = true), Input(roll = true), Input(climb = true))) {
            assertNotEquals(world().fingerprintAfter(neutral), world().fingerprintAfter(pressed), "$pressed is missing from the fingerprint")
        }
    }

    @Test
    fun `Cover · nearest piece within 0,8 metres`() {
        val at = Vec2(9.2, 9.2)
        fun wall(gap: Double) = CoverKind.SANDBAG_WALL to Shape.Box(at.x - 2.0, at.y + gap, 4.0, 0.5)
        fun reach(vararg cover: Pair<CoverKind, Shape>) = coverInReach(world(Vec2(30.0, 30.0), *cover), at)

        val south = assertNotNull(reach(wall(0.7)))
        assertEquals(1L to Vec2(0.0, 1.0), south.piece.id to south.front)
        assertNotNull(reach(CoverKind.SANDBAG_WALL to Shape.Box(7.2, 10.0, 4.0, 0.5)), "The edge itself counts")
        assertNull(reach(wall(0.801)))
        assertNull(reach(wall(0.9)))
        assertNull(reach())
        assertNull(reach(CoverKind.SANDBAG_WALL to Shape.Box(at.x + 0.6, at.y + 0.6, 1.0, 1.0)), "A corner is measured straight, not along the axes")

        val boulder = CoverKind.BOULDER to Shape.Circle(at.x - 2.5, at.y, 2.0)
        assertEquals(2, reach(wall(0.7), boulder)?.piece?.id, "The nearer one wins")
        assertEquals(Vec2(-1.0, 0.0), reach(boulder)?.front)
        val west = CoverKind.CRATE to Shape.Box(at.x - 1.7, at.y - 0.5, 1.0, 1.0)
        val east = CoverKind.CRATE to Shape.Box(at.x + 0.7, at.y - 0.5, 1.0, 1.0)
        assertEquals(listOf(1L, 1L), listOf(reach(west, east)?.piece?.id, reach(east, west)?.piece?.id))
        val inside = assertNotNull(reach(CoverKind.CRATE to Shape.Box(at.x - 0.1, at.y - 0.5, 1.0, 1.0)))
        assertEquals(1.0, inside.front.x, 1e-9, "From inside, the front is towards the middle")
    }

    private fun world() = world(Vec2(30.0, 30.0))

    private fun World.fingerprintAfter(input: Input): String {
        Rules.EMPTY.step(this, input)
        return fingerprint()
    }
}

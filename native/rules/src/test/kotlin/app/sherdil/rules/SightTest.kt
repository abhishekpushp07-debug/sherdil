package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val STAND = 1.6
private const val CROUCH = 1.0
private const val PRONE = 0.3

class SightTest {
    private fun piece(kind: CoverKind, shape: Shape, id: Long = 1) = Cover(id, kind, shape, kind.hp)

    private fun field(vararg cover: Cover, zones: List<Zone> = emptyList()) =
        World(seed = 7, Size(60.0, 120.0), Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 1000, cover = cover.toList(), zones = zones)

    /** What the first man sees of the second, then the second of the first. */
    private fun bothWays(world: World, a: Vec2, heightA: Double, b: Vec2, heightB: Double) =
        lineOfSight(world, a, heightA, b, heightB) to lineOfSight(world, b, heightB, a, heightA)

    private data class Trace(val stoppedAt: Double?, val scale: Double, val crossed: List<Long>)

    private fun trace(path: BulletPath) = Trace(path.stoppedAt, path.scale, path.crossed.map { it.id })

    @Test
    fun `Los · heights are as designed`() {
        assertEquals(listOf(1.0, 2.2, 3.0), listOf(CoverHeight.LOW, CoverHeight.HIGH, CoverHeight.WALL).map { it.metres })
        val soldier = Soldier(0, Vec2(1.0, 1.0), 100.0)
        val foe = Foe(1, FoeKind.BANDOOKCHI, Vec2(2.0, 1.0), 100.0, Routine.Stand)
        for ((stance, eyes) in listOf(Stance.STAND to STAND, Stance.CROUCH to CROUCH, Stance.PRONE to PRONE)) {
            for (body in listOf(soldier, foe)) {
                body.stance = stance
                assertEquals(eyes, body.eyes, "$stance")
            }
        }
    }

    @Test
    fun `Los · segments cross circles and boxes`() {
        val circle = Shape.Circle(5.0, 4.0, 1.0)
        val box = Shape.Box(4.0, 3.0, 3.0, 2.0)
        val left = Vec2(0.0, 4.0)
        val right = Vec2(10.0, 4.0)
        val centre = Vec2(5.0, 4.0)
        val edge = Vec2(4.0, 4.0)
        for (shape in listOf(circle, box)) {
            assertEquals(0.4, crossing(left, right, shape))
            assertEquals(if (shape == circle) 0.4 else 0.3, crossing(right, left, shape))
            assertEquals(3.0 / 8, crossing(Vec2(5.0, 8.0), Vec2(5.0, 0.0), shape))
            // It ends on the edge, or starts on it or inside.
            assertEquals(1.0, crossing(left, edge, shape))
            for (start in listOf(edge, centre)) for (end in listOf(left, start)) assertEquals(0.0, crossing(start, end, shape))
            // Grazing one side counts.
            assertEquals(if (shape == circle) 0.5 else 0.4, crossing(Vec2(0.0, 3.0), Vec2(10.0, 3.0), shape))
            // It stops short, points away, passes beside, or has no length.
            assertNull(crossing(left, Vec2(3.99, 4.0), shape))
            assertNull(crossing(Vec2(3.0, 4.0), left, shape))
            assertNull(crossing(Vec2(0.0, 2.0), Vec2(10.0, 2.0), shape))
            assertNull(crossing(Vec2(3.0, 0.0), Vec2(3.0, 8.0), shape))
            assertNull(crossing(left, left, shape))
        }
        // This diagonal touches only the corner of the box, and the next one passes just outside it.
        assertEquals(0.5, crossing(Vec2(1.0, 6.0), Vec2(7.0, 0.0), box))
        assertNull(crossing(Vec2(1.0, 5.99), Vec2(7.0, -0.01), box))

        // A very long line still tells a graze from a miss.
        fun across(y: Double) = crossing(Vec2(5 - 1e6, y), Vec2(5 + 1e6, y), circle)
        assertNull(across(3 - 1e-8))
        assertEquals(0.5, across(3.0))
        assertTrue(checkNotNull(across(3 + 1e-8)) in 0.499999999..<0.5)
    }

    @Test
    fun `Los · a high boulder hides, a low rock seen over`() {
        val from = Vec2(10.0, 4.0)
        val to = Vec2(20.0, 4.0)
        fun middle(kind: CoverKind) = piece(kind, Shape.Circle(15.0, 4.0, 1.0))
        assertEquals(true to true, bothWays(field(), from, STAND, to, STAND))
        assertEquals(true to true, bothWays(field(middle(CoverKind.ROCK)), from, STAND, to, STAND))
        for (kind in listOf(CoverKind.BOULDER, CoverKind.BRICK_WALL)) {
            assertEquals(false to false, bothWays(field(middle(kind)), from, STAND, to, STAND))
            val top = kind.height.metres
            assertEquals(false to false, bothWays(field(middle(kind)), from, top, to, top), "A line level with the top is blocked")
            assertEquals(true to true, bothWays(field(middle(kind)), from, top + 0.01, to, top + 0.01))
        }
        // The line clears the near face of the third wall and comes down on its far edge.
        for ((x, clear) in listOf(12.0 to true, 13.0 to false, 14.0 to false, 17.0 to false)) {
            val world = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(x, 3.0, 2.0, 2.0)))
            assertEquals(clear to clear, bothWays(world, from, 1.5, to, 0.5), "Wall at $x")
        }
        // He looks out from his own boulder, but nobody sees in. Walls behind either man do not matter.
        val own = field(
            piece(CoverKind.BOULDER, Shape.Circle(10.0, 4.0, 1.0), id = 1),
            piece(CoverKind.BRICK_WALL, Shape.Box(6.0, 3.0, 2.0, 2.0), id = 2),
            piece(CoverKind.BRICK_WALL, Shape.Box(21.0, 3.0, 2.0, 2.0), id = 3),
        )
        assertEquals(true to false, bothWays(own, from, STAND, to, PRONE))
    }
}

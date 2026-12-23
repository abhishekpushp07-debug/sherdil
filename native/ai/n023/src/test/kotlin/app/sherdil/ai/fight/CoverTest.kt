package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val STAND = Stance.STAND.row.eyes
private val CROUCH = Stance.CROUCH.row.eyes

class CoverTest {
    private val threat = Vec2(30.0, 2.0)

    @Test
    fun `Combat · cover spots lie behind the cover`() {
        for (kind in CoverKind.entries) for (shape in listOf(Shape.Box(28.0, 30.0, 4.0, 0.6), Shape.Box(29.5, 28.0, 0.6, 4.0), Shape.Circle(30.0, 30.0, 1.0))) {
            val world = map(60.0, 60.0, kind to shape)
            val foe = world.bandookchi(31.0, 36.0)
            val before = world.fingerprint()
            val spots = coverSpots(world, foe, threat)
            assertTrue(spots.size in 1..2, "$kind $shape: $spots")
            for (spot in spots) {
                assertEquals(world.piece(kind).id, spot.cover)
                assertTrue(spot.at.y > 30, "$kind $shape: ${spot.at} is not on the far side")
                assertEquals(0.45, shape.gapTo(spot.at), 1e-9)
                assertFalse(lineOfSight(world, threat, STAND, spot.at, CROUCH), "$kind $shape: he is seen at ${spot.at}")
                assertTrue(gridOf(world).clear(spot.at, spot.peek))
                assertTrue(distance(spot.at, spot.peek) < 1.6, "$kind $shape: $spot")
                assertTrue(lineOfSight(world, threat, STAND, spot.peek, STAND), "$kind $shape: he sees nothing from ${spot.peek}")
                assertEquals(kind.height.metres < STAND, spot.at == spot.peek)
            }
            assertEquals(before, world.fingerprint())
        }
    }

    @Test
    fun `Combat · cover more than fifteen metres away gives no spot`() {
        for ((y, count) in listOf(14.9 to 1, 15.1 to 0, 20.0 to 0)) {
            val world = map(60.0, 60.0, CoverKind.SANDBAG_WALL to Shape.Box(28.0, 30.0, 4.0, 1.0))
            assertEquals(count, coverSpots(world, world.bandookchi(30.0, 31.0 + y), threat).size.coerceAtMost(1), "$y m")
        }
    }

    @Test
    fun `Combat · a spot that is blocked or taken is not offered`() {
        val world = map(60.0, 60.0, CoverKind.SANDBAG_WALL to Shape.Box(28.0, 30.0, 4.0, 1.0))
        val foe = world.bandookchi(30.0, 36.0)
        val other = world.bandookchi(40.0, 36.0)
        val spot = coverSpots(world, foe, threat).first()
        Fighting.attach(world)[other].spot = spot
        assertTrue(spot in coverSpots(world, other, threat), "His own claim does not stop him")
        for (left in coverSpots(world, foe, threat)) assertTrue(distance(left.at, spot.at) >= 0.7)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(27.0, 31.3, 6.0, 1.0))
        assertTrue(coverSpots(world, foe, threat).none { it.cover == spot.cover }, "There is no room left behind it")
    }

    @Test
    fun `Combat · the best spot protects and can shoot`() {
        // Stone and wood stand equally far away, and the far stone costs a longer walk.
        val world = map(
            60.0, 60.0,
            CoverKind.CRATE to Shape.Box(26.0, 30.0, 1.5, 1.0), CoverKind.ROCK to Shape.Box(32.5, 30.0, 1.5, 1.0),
            CoverKind.STONE_WALL_LOW to Shape.Box(40.0, 30.0, 1.5, 1.0),
        )
        val foe = world.bandookchi(30.0, 34.5)
        val before = world.fingerprint()
        val best = bestSpot(world, foe, threat)
        assertEquals(world.piece(CoverKind.ROCK).id, best?.cover)
        val scores = coverSpots(world, foe, threat).associateBy({ it.cover }, { coverScore(world, foe, threat, it) })
        // 3 for stone and 2 for a shot, less a tenth of the metres he walks there.
        val rock = coverSpots(world, foe, threat).first { it.cover == best?.cover }
        assertEquals(5 - gridOf(world).run { findPath(this, foe.pos, rock.at)!!.metres } / 10, coverScore(world, foe, threat, rock), 1e-9)
        assertTrue(scores.getValue(world.piece(CoverKind.CRATE).id) < scores.getValue(world.piece(CoverKind.STONE_WALL_LOW).id) + 0.5)
        assertEquals(before, world.fingerprint())
        // A place that shows him to the threat, one from which he sees nothing, and one that he cannot reach.
        val open = rock.copy(at = Vec2(33.0, 28.0), peek = Vec2(33.0, 28.0))
        assertEquals(2 - findPath(gridOf(world), foe.pos, open.at)!!.metres / 10, coverScore(world, foe, threat, open), 1e-9)
        assertTrue(coverScore(world, foe, threat, rock.copy(at = Vec2(33.2, 30.5))) == Double.NEGATIVE_INFINITY)
        // Nobody hides under the nose of the man he fights.
        assertEquals(null, bestSpot(world, foe, Vec2(33.0, 26.0))?.takeIf { it.cover == rock.cover })
        assertEquals(Double.NEGATIVE_INFINITY, coverScore(world, foe, Vec2(33.2, 26.0), rock))
    }

    @Test
    fun `Combat · the choice does not depend on the order of the cover`() {
        val pieces = arrayOf(CoverKind.ROCK to Shape.Box(26.0, 30.0, 1.0, 1.0), CoverKind.ROCK to Shape.Box(33.0, 30.0, 1.0, 1.0), CoverKind.CRATE to Shape.Box(29.0, 35.0, 2.0, 1.0))
        val one = map(60.0, 60.0, *pieces)
        val two = map(60.0, 60.0, *pieces)
        val order = two.cover.toList().reversed()
        (two.cover as MutableList).apply { clear(); addAll(order) }
        assertEquals(bestSpot(one, one.bandookchi(30.0, 40.0), threat), bestSpot(two, two.bandookchi(30.0, 40.0), threat))
    }
}

package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Zone
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.row
import app.sherdil.rules.headingOf
import kotlin.test.assertNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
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

    @Test
    fun `Combat · what stops the round counts, and not whose place it is`() {
        val from = Vec2(10.0, 20.0)
        val world = map(60.0, 60.0, CoverKind.STONE_WALL_LOW to Shape.Box(30.0, 30.0, 4.0, 0.5), CoverKind.CRATE to Shape.Box(28.2, 29.4, 1.0, 1.0))
        val foe = world.bandookchi(30.0, 33.5)
        val behindWood = Vec2(30.35, 30.95).let { Spot(world.piece(CoverKind.STONE_WALL_LOW).id, it, it) }
        assertFalse(lineOfSight(world, from, STAND, behindWood.at, CROUCH))
        assertEquals(1.5 + 2 - distance(foe.pos, behindWood.at) / 10, coverScore(world, foe, from, behindWood), 0.05)
        val best = assertNotNull(bestSpot(world, foe, from))
        assertTrue(bulletPath(world, from, STAND, best.at, CROUCH, Weapon.AK.penetration).blocked, "Only wood stands before $best")
    }

    @Test
    fun `Combat · a rock is worth more than a tree`() {
        val world = map(60.0, 60.0, CoverKind.TREE to Shape.Circle(28.0, 30.0, 0.6), CoverKind.ROCK to Shape.Circle(33.5, 30.0, 0.6))
        assertEquals(world.piece(CoverKind.ROCK).id, bestSpot(world, world.bandookchi(30.0, 34.0), threat)?.cover)
    }

    @Test
    fun `Combat · nobody chooses cover behind a long way round`() {
        val world = map(200.0, 60.0, CoverKind.BRICK_WALL to Shape.Box(0.0, 34.0, 190.0, 0.5), CoverKind.ROCK to Shape.Box(20.0, 30.0, 3.0, 1.0))
        val foe = world.bandookchi(21.5, 37.0)
        val threat = Vec2(21.5, 5.0)
        val rock = coverSpots(world, foe, threat).filter { it.cover == world.piece(CoverKind.ROCK).id }
        assertTrue(rock.isNotEmpty())
        for (spot in rock) assertEquals(Double.NEGATIVE_INFINITY, coverScore(world, foe, threat, spot))
        var spent = 0
        assertTrue(bestSpot(world, foe, threat) { spent += it } !in rock)
        assertTrue(spent in 1..1500, "One choice costs $spent nodes")
    }

    @Test
    fun `Combat · choices share the budget and a man who waits for his turn still fights`() {
        // Every rock has a wall in front of it, so every choice needs a search.
        val world = map(
            120.0, 60.0, *Array(12) { CoverKind.ROCK to Shape.Box(5.0 + 9 * it, 25.0, 2.0, 1.0) },
            *Array(12) { CoverKind.STONE_WALL_LOW to Shape.Box(3.0 + 9 * it, 29.0, 6.0, 0.4) },
        )
        val foes = List(60) { world.bandookchi(4.0 + 1.8 * it, 40.0) }
        val threat = Vec2(60.0, 5.0)
        val placed = mutableSetOf<Long>()
        val most = mutableListOf<Int>()
        repeat(200) { tick ->
            for (foe in foes) world.believes(foe, threat)
            fight.step(world, Input())
            most += Fighting.of(world).spentLastTick
            for (foe in foes) {
                assertNotNull(Fighting.of(world)[foe].plan, "He freezes at tick $tick")
                if (Fighting.of(world).spotOf(foe) != null) placed += foe.id
            }
        }
        assertTrue(most.max() <= 1500, "${most.max()} nodes")
        assertTrue(placed.size >= 20, "${placed.size} men found a place")
    }

    @Test
    fun `Combat · of two men without a place the one in the open looks round first`() {
        val world = map(60.0, 60.0, CoverKind.STONE_WALL_LOW to Shape.Box(18.0, 30.0, 4.0, 0.5))
        val (hidden, open) = world.bandookchi(20.0, 32.0) to world.bandookchi(40.0, 32.0)
        for (foe in listOf(hidden, open)) world.believes(foe, Vec2(20.0, 5.0))
        val fighting = Fighting.attach(world)
        for ((foe, tick) in listOf(hidden to 10L, open to 40L)) fighting[foe].run {
            plan = Plan(Step.DOWN, ready = 0)
            tried = Tried(tick, Vec2(20.0, 5.0))
        }
        assertTrue(fighting.turn(world, open) < fighting.turn(world, hidden))
        // But not for ever.
        fighting[open].tried = Tried(80, Vec2(20.0, 5.0))
        assertTrue(fighting.turn(world, open) > fighting.turn(world, hidden))
    }

    @Test
    fun `Combat · a high ridge gives no spot and a low one does`() {
        fun spots(height: Double): List<Spot> {
            val world = Scenario(
                "ridge", Size(60.0, 60.0), Vec2(0.5, 0.5), listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 30.0, 4.0, 1.0))),
                zones = listOf(Zone(Shape.Box(0.0, 20.0, 60.0, 2.0), Surface.GROUND, height)),
            ).world(seed = 1)
            return coverSpots(world, world.bandookchi(30.0, 36.0), Vec2(30.0, 5.0))
        }
        assertEquals(emptyList(), spots(3.0))
        assertTrue(spots(1.2).isNotEmpty())
    }

    @Test
    fun `Flank · once he is beside a man he does not go back to his front for cover`() {
        // The soldier looks north. One crate stands before him, and the other at the flanker's own height.
        val before = CoverKind.CRATE to Shape.Box(33.0, 22.0, 1.2, 1.2)
        val beside = CoverKind.CRATE to Shape.Box(37.0, 29.5, 1.2, 1.2)
        val at = Vec2(30.0, 30.0)
        val front = Avoid(at, headingOf(Vec2(0.0, -1.0)))
        val world = map(60.0, 60.0, before)
        val foe = world.bandookchi(38.0, 26.5)
        assertTrue(!front.isAhead(foe.pos) && bestSpot(world, foe, at) != null)
        assertNull(bestSpot(world, foe, at, front), "He would rather fight in the open")
        val both = map(60.0, 60.0, before, beside)
        val other = both.bandookchi(38.0, 26.5)
        val spot = bestSpot(both, other, at, front)!!
        assertTrue(!front.isAhead(spot.at) && !front.isAhead(spot.peek))
        // A man who still stands in front takes what he finds.
        assertTrue(bestSpot(world, world.bandookchi(33.5, 18.0), at, front) != null)
    }
}

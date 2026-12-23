package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Moved
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** N040.14. Pair with ArmouryPassageTest.crossingTheOpenYardSavesDistanceAtTheCostOfExposure
 * for the two real walks through this same mission. */
class ArmourySurveyTest {
    @Test fun aDisplacedTrenchFailsItsOriginalContactEvenWithEveryIdPresent() {
        val mission = chowki7().withArmouryDoor()
        val trench = mission.scenario.cover.single { it.id == 200L }
        val box = trench.shape as Shape.Box
        val moved = mission.scenario.cover.map {
            if (it.id == trench.id) it.copy(shape = box.copy(y = box.y + 1.0)) else it
        }
        val shifted = mission.copy(scenario = mission.scenario.copy(cover = moved)).start(7L)
        assertEquals(NightSession().world.cover.map { it.id }, shifted.cover.map { it.id })
        assertFalse("A metre of empty ground must not block the original probe", probe(shifted, box).bumped)
        assertTrue(probe(shifted, box.copy(y = box.y + 1.0)).bumped)
    }

    @Test fun thirtyAuthoredContactsAndTheAdditionalDoorEachBlockMovementIndependently() {
        val authored = chowki7().scenario.cover
        assertEquals(30, authored.size)
        assertEquals(30, authored.map { requireNotNull(it.id) }.distinct().size)
        assertEquals(30, authored.map { it.shape }.distinct().size)
        assertTrue(authored.none { it.id == ARMOURY_DOOR })
        val world = NightSession().world
        assertEquals(31, world.cover.size)
        fun check(id: Long, kind: CoverKind, shape: Shape) {
            val piece = world.cover.single { it.id == id }
            assertEquals("Material of $id", kind, piece.kind)
            assertEquals("Footprint of $id", shape, piece.shape)
            val hit = probe(world, shape)
            assertTrue("No physical contact with $id", hit.bumped)
            assertEquals("Contact distance at $id", .16, hit.metres, .00001)
            val without = world.copy().also { it.removeCover(id) }
            val clear = probe(without, shape)
            assertFalse("Another piece masked the missing $id", clear.bumped)
            assertEquals("Unobstructed travel without $id", .28, clear.metres, .00001)
        }
        for (piece in authored) check(requireNotNull(piece.id), requireNotNull(piece.kind), piece.shape)
        check(ARMOURY_DOOR, CoverKind.HUT_WALL, Shape.Box(53.5, 92.0, 1.6, .3))
    }

    /** Approach the middle of a long face, or the northern tangent of a round obstacle.
     * Start 16 cm clear of body contact and request another 12 cm through it. */
    private fun probe(world: World, shape: Shape): Moved {
        val (edge, inward) = when (shape) {
            is Shape.Circle -> Vec2(shape.x, shape.y - shape.r) to Vec2(0.0, 1.0)
            is Shape.Box -> if (shape.w >= shape.h) Vec2(shape.x + shape.w / 2, shape.y) to Vec2(0.0, 1.0)
                else Vec2(shape.x, shape.y + shape.h / 2) to Vec2(1.0, 0.0)
        }
        return slide(world, edge - inward * (BODY_RADIUS + .16), inward * .28)
    }
}

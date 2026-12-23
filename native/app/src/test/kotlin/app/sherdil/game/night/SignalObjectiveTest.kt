package app.sherdil.game.night

import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.Item
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import org.junit.Assert.*
import org.junit.Test

class SignalObjectiveTest {
    private val session = NightSession()
    private val night = Night.of(session.world)
    private val mark = session.view.copy(step = night.mark, target = STAIR_FOOT)

    @Test fun anOfferedCacheCannotReplaceAnyMissionMarkerEvenWhenMistakenForASupply() {
        val cache = session.world.items.single { it.id == night.mission.cache }
        assertEquals(310L, cache.id)
        for (step in night.mission.steps) {
            val view = session.view.copy(step = step, button = cache.id)
            val goal = fieldObjective(view, Floor.OUTSIDE, 0.0)
            assertEquals(goal, fieldObjective(view, Floor.OUTSIDE, 0.0, cache))
        }
    }

    @Test fun courtyardAndRoomPointToTheFootWhileOnlyTheRoofOffersTheSignal() {
        for (floor in listOf(Floor.OUTSIDE, Floor.ROOM)) {
            val approach = fieldObjective(mark, floor, 0.0)
            assertEquals("Reach the roof", approach.title)
            assertEquals(STAIR_FOOT, approach.at)
            assertEquals(0.0, approach.raised, 0.0)
        }
        val roof = fieldObjective(mark.copy(target = night.mark.at), Floor.ROOF, 3.0)
        assertEquals("Light the signal", roof.title)
        assertEquals(night.mark.at, roof.at)
        assertEquals(3.0, roof.raised, 0.0)
    }

    @Test fun stairsGuideTowardTheFireWithoutGrantingRoofActions() {
        val before = session.world.fingerprint()
        for (height in listOf(.05, 1.5, 2.95)) {
            val climbing = fieldObjective(mark, Floor.OUTSIDE, height)
            assertEquals("Reach the roof", climbing.title)
            assertEquals(night.mark.at, climbing.at)
            assertEquals(3.0, climbing.raised, 0.0)
        }
        assertEquals(STAIR_FOOT, mark.target)
        assertEquals(before, session.world.fingerprint())
    }

    @Test fun aGroundObjectiveAndSupplyUseTheirOwnElevationWhenTheSoldierClimbs() {
        val approach = fieldObjective(session.view, Floor.OUTSIDE, 2.5)
        assertEquals(session.view.target, approach.at)
        assertEquals(0.0, approach.raised, 0.0)
        val item = Item(303L, DEVICE, Vec2(54.0, 98.8), 1).apply { raised = .4 }
        val planting = session.view.copy(step = night.plant)
        val supply = fieldObjective(planting, Floor.ROOF, 3.0, item)
        assertEquals("Pick up claymores", supply.title)
        assertEquals(item.pos, supply.at)
        assertEquals(.4, supply.raised, 0.0)
    }
}

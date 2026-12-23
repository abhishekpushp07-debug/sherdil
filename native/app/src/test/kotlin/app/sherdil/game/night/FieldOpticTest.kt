package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class FieldOpticTest {
    private class Lane(val width: Int, val height: Int, val metres: Double, weapon: Weapon) {
        val world = Scenario("lens", Size(360.0, 200.0), Vec2(36.0, 95.0),
            foes = listOf(ScenarioFoe(30L, FoeKind.PEHREDAR, Vec2(36.0 + metres, 95.0)))).world(7L)
        val man = world.soldier
        val foe = world.foes.single()
        val camera = ChaseCamera().apply {
            resize(width, height)
            turn(90.0 - yawDegrees, .0)
            follow(world)
        }
        val initial = camera.fov
        val magnification get() = tan(Math.toRadians(initial / 2)) / tan(Math.toRadians(camera.fov / 2))
        val figureHeight get() = (camera.project(foe.pos.x, 4.0, 95.0).y -
            camera.project(foe.pos.x, 5.8, 95.0).y) * 720.0 / min(width, height)

        init {
            man[Slot.LONG0] = Gun(43L, weapon)
            man.hand = Slot.LONG0
        }

        fun draw(n: Int = 1, seen: Boolean = true, active: Boolean = true) {
            repeat(n) { Rules.BASE.step(world, Input(holdFire = true)) }
            // Isolate the lens from combat scoring, including a stale visible list.
            world.visible.clear()
            if (seen) world.visible.add(foe.id)
            man.aim.target = if (active) foe.id else null
            val before = world.fingerprint()
            camera.follow(world)
            val fov = camera.fov
            camera.follow(world)
            assertEquals(fov, camera.fov, .0)
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun aTwoHundredMetreFigureReachesTwentyEightUnitsInNineTicks() {
        for ((w, h) in listOf(1280 to 720, 864 to 720, 2160 to 1080, 1812 to 2176)) {
            val lane = Lane(w, h, 200.0, Weapon.SNIPER)
            val start = lane.figureHeight
            lane.draw(4)
            val middle = lane.figureHeight
            assertTrue("Intermediate height $middle at $w", middle > start + 1 && middle < 27)
            lane.draw(5)
            assertEquals(28.0, lane.figureHeight, 1.0)
            val mark = lane.camera.projectFigure(lane.foe)
            assertEquals(w / 2.0, mark.x.toDouble(), w * .04)
            assertEquals(h / 2.0, mark.y.toDouble(), h * .04)
            val delayed = Lane(w, h, 200.0, Weapon.SNIPER)
            delayed.draw(9)
            assertEquals(lane.camera.fov, delayed.camera.fov, 1e-9)
            println("$w x $h, 200 m, heights $start / $middle / ${lane.figureHeight}, gain ${lane.magnification}")
        }
    }

    @Test fun heldSightLimitsApplyEvenWhenASecondWeaponIsCarried() {
        for ((weapon, limit) in listOf(Weapon.INSAS to 80.0, Weapon.DMR to 140.0, Weapon.SNIPER to 220.0)) {
            val edge = Lane(864, 720, limit, weapon)
            edge.draw(9)
            assertTrue("No assist for $weapon", edge.magnification > 1.0)
            val beyond = Lane(864, 720, limit + .01, weapon)
            beyond.man[Slot.LONG1] = Gun(44L, Weapon.SNIPER)
            beyond.draw(9)
            assertEquals(1.0, beyond.magnification, 0.0)
        }
    }

    @Test fun onlyTheActiveSightCanGrantPowerEvenOnTheFirstFrameAfterASwap() {
        val lane = Lane(864, 720, 190.0, Weapon.SNIPER)
        lane.draw(9)
        assertTrue(lane.magnification > 4.0)
        lane.man[Slot.LONG1] = Gun(44L, Weapon.INSAS)
        lane.man.hand = Slot.LONG1
        lane.draw(1)
        assertTrue("Old optic still magnifying", lane.magnification <= 1.5)
        lane.draw(8)
        assertEquals(1.0, lane.magnification, .0)
    }

    @Test fun fittedPowerAndShortSideUnitsHaveClosedBoundaries() {
        for ((sight, maximum) in listOf(Sight.IRON to 1.5, Sight.REDDOT to 1.5,
            Sight.X2 to 3.0, Sight.X4 to 6.0)) {
            assertEquals(1.0, sight.assistedPower(40.0, 2.0), .0)
            assertEquals(maximum, sight.assistedPower(40.01, 2.0), .0)
            assertEquals(maximum, sight.assistedPower(sight.limit, 2.0), .0)
            assertEquals(1.0, sight.assistedPower(sight.limit + .01, 2.0), .0)
            assertEquals(1.0, sight.assistedPower(50.0, 29.0), .0)
        }
    }

    @Test fun aLookGestureReturnsControlUntilReselectionAndARetryResetsTheLens() {
        val lane = Lane(1280, 720, 170.0, Weapon.SNIPER)
        lane.draw(9)
        assertTrue(lane.magnification > 2.0)
        lane.camera.turn(.01, .0)
        lane.draw(9)
        assertEquals(1.0, lane.magnification, .0)
        lane.camera.select(lane.world, lane.foe)
        lane.draw(9)
        assertTrue(lane.magnification > 2.0)
        lane.camera.follow(Lane(1280, 720, 170.0, Weapon.INSAS).world)
        assertEquals(1.0, lane.magnification, .0)
    }

    @Test fun noMagnificationForCloseOrObstructedFiguresAndNoTrackingAfterLoss() {
        val near = Lane(864, 720, 40.0, Weapon.SNIPER)
        near.draw(9)
        assertEquals(1.0, near.magnification, .0)
        val lane = Lane(864, 720, 200.0, Weapon.SNIPER)
        lane.draw(9, active = false)
        lane.draw(9, seen = false)
        assertEquals(1.0, lane.magnification, .0)
        lane.draw(9)
        assertTrue(lane.magnification > 3.0)
        lane.world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(70.0, 84.0, 2.0, 20.0))
        lane.draw(9)
        assertEquals(1.0, lane.magnification, .0)
    }
}

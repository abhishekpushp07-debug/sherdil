package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class SteeringTest {
    private class Lane(degrees: Double = 28.0, reduced: Boolean = false) {
        val game: NightSession
        val lens = ChaseCamera()
        var t = 0L
        val input get() = game.world.controls
        var held = .6
        val target: Double
        init {
            val post = chowki7().withArmouryDoor()
            val r = Math.toRadians(degrees)
            val point = Vec2(15.0 + 22 * sin(r), 183.0 - 22 * cos(r))
            val lane = post.scenario.copy(soldier = Vec2(15.0, 183.0),
                foes = listOf(ScenarioFoe(101L, FoeKind.PEHREDAR, point)))
            game = NightSession(Attempt(post.copy(scenario = lane), NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L))
            game.toggleAutoFire()
            game.frame(t)
            lens.resize(1280, 720)
            lens.turn(-lens.yawDegrees, 0.0)
            lens.assistance.reducedMotion = reduced
            drag(.6)
            tick()
            assertNorth()
            val world = game.world
            val foe = world.foes.single()
            assertTrue(foe.id in world.visible)
            target = Math.toDegrees(atan2(foe.pos.x - world.soldier.pos.x, world.soldier.pos.y - foe.pos.y))
            val marker = lens.projectFigure(foe)
            assertTrue("guard x=${marker.x}", marker.x in 854f..1256f)
            game.selectFigure(lens, 1f, marker.x, marker.y)
        }
        fun drag(push: Double) {
            held = push
            game.steer(.0, push, lens, moved = true)
        }
        fun tick(n: Int = 1) {
            t += 33_333_334L * n
            assertEquals(n, game.frame(t))
            lens.follow(game.world)
            game.steer(.0, held, lens, moved = false)
        }
        fun assertNorth() {
            assertEquals(.0, input.mx, 1e-8)
            assertEquals(-.6, input.my, 1e-8)
        }
        fun assertToward(deg: Double) {
            assertEquals(.6 * sin(Math.toRadians(deg)), input.mx, 1e-8)
            assertEquals(-.6 * cos(Math.toRadians(deg)), input.my, 1e-8)
        }
        fun lift() {
            held = .0
            game.move(.0, .0, lens.yawDegrees)
        }
    }

    @Test fun aStationaryThumbFollowsTheFinalHeadingOnlyAfterTheAutomaticTurnCompletes() {
        for (reduced in listOf(false, true)) with(Lane(reduced = reduced)) {
            val count = ceil(target / if (reduced) 2 else 4).toInt()
            repeat(count) {
                tick()
                assertNorth()
            }
            assertEquals(target, lens.yawDegrees, 1e-7)
            tick()
            assertToward(target)
        }
    }

    @Test fun crossingTheDeadZoneWithTheSameFingerCannotChangeThePreturnFrame() = with(Lane()) {
        tick(2)
        assertEquals(8.0, lens.yawDegrees, .00001)
        drag(.06)
        tick()
        assertEquals(.0, hypot(input.mx, input.my), 0.0)
        drag(.6)
        tick()
        assertNorth()
    }

    @Test fun aManualLookInterruptKeepsTheOriginalHeadingUntilTheThumbIsCentred() = with(Lane()) {
        tick(2)
        lens.turn(37.0, .0)
        drag(.6)
        tick(4)
        assertEquals(45.0, lens.yawDegrees, 1e-7)
        assertNorth()
        drag(.0)
        drag(.6)
        tick()
        assertToward(45.0)
    }

    @Test fun losingSightCannotAdoptAPartialHeading() = with(Lane()) {
        tick(2)
        game.world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(9.0, 173.0, 20.0, 1.0))
        tick(4)
        assertTrue(game.world.visible.isEmpty())
        assertEquals(8.0, lens.yawDegrees, 1e-7)
        assertNorth()
    }

    @Test fun aNewFingerMayStartAlongThePartiallyTurnedView() = with(Lane()) {
        tick(2)
        lift()
        drag(.6)
        tick()
        assertToward(8.0)
    }

    @Test fun aStanceChangeDoesNotBreakTheHoldEvenWhenFramesAreSkipped() = with(Lane()) {
        game.toggleCrouch()
        tick(3)
        assertNorth()
        tick(3)
        assertNorth()
        tick(3)
        assertEquals(Stance.CROUCH, game.world.soldier.stance)
        assertEquals(target, lens.yawDegrees, 1e-7)
        tick()
        assertToward(target)
    }

    @Test fun blurCancelsBothTheTurnAndTheStick() = with(Lane()) {
        tick(2)
        lens.assistance.cancel()
        held = .0
        game.pause()
        game.frame(t)
        tick(4)
        assertEquals(.0, hypot(input.mx, input.my), .0)
        assertEquals(8.0, lens.yawDegrees, 1e-7)
        drag(.6)
        tick()
        assertToward(8.0)
    }
}

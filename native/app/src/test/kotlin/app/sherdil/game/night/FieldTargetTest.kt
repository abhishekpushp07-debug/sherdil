package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class FieldTargetTest {
    private val tick = 33_333_334L

    private fun twoGuards(): NightSession {
        val post = chowki7().withArmouryDoor()
        val lane = post.scenario.copy(soldier = Vec2(15.0, 183.0), foes = listOf(
            ScenarioFoe(101L, FoeKind.PEHREDAR, Vec2(14.4, 157.0)),
            ScenarioFoe(102L, FoeKind.PEHREDAR, Vec2(15.6, 157.0)),
        ))
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair()
        return NightSession(Attempt(post.copy(scenario = lane), rules, 7L)).apply {
            frame(0L)
            frame(tick)
            assertEquals(listOf(101L, 102L), world.visible)
        }
    }

    private fun camera(game: NightSession, width: Int, scale: Int) = ChaseCamera().apply {
        resize(width * scale, 720 * scale)
        turn(-yawDegrees, 0.0)
        follow(game.world)
    }

    @Test fun theCloserOfTwoVisibleGuardsGetsTheTapOnBothLayouts() {
        for ((width, scale) in listOf(864 to 3, 1280 to 1)) {
            val game = twoGuards()
            val camera = camera(game, width, scale)
            val left = camera.projectFigure(game.world.foes.first())
            val right = camera.projectFigure(game.world.foes.last())
            assertTrue(hypot(right.x - left.x, right.y - left.y) / scale < 49f)
            game.selectFigure(camera, scale.toFloat(), right.x / scale - 4f, right.y / scale)
            game.frame(2 * tick)
            assertEquals(Input(tap = 102L), game.world.controls)
            game.frame(3 * tick)
            assertEquals(Input(), game.world.controls)
        }
    }

    @Test fun emptyGroundLeavesBothTheLookAndInputAlone() {
        val game = twoGuards()
        val camera = camera(game, 1280, 1)
        val before = camera.revision
        game.selectFigure(camera, 1f, 200f, 350f)
        game.frame(2 * tick)
        assertEquals(Input(), game.world.controls)
        assertEquals(before, camera.revision)
    }

    @Test fun aFallenGuardAndOneWhoHasSurrenderedAreNoLongerTargets() {
        val game = twoGuards()
        val camera = camera(game, 1280, 1)
        val before = camera.revision
        val left = game.world.foes.first()
        val right = game.world.foes.last()
        val point = camera.projectFigure(left)
        left.hp = 0.0
        right.surrendered = true
        game.selectFigure(camera, 1f, point.x, point.y)
        game.frame(2 * tick)
        assertEquals(Input(), game.world.controls)
        assertEquals(before, camera.revision)
    }

    @Test fun aNewWallMakesThePreviousTicksVisibleListStale() {
        val game = twoGuards()
        val camera = camera(game, 864, 2)
        val before = camera.revision
        val guard = game.world.foes.first()
        val screen = camera.projectFigure(guard)
        game.world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(9.0, 169.0, 12.0, 1.0))
        assertTrue(guard.id in game.world.visible)
        assertFalse(canSee(game.world, game.world.soldier, guard))
        game.selectFigure(camera, 2f, screen.x / 2f, screen.y / 2f)
        game.frame(2 * tick)
        assertEquals(Input(), game.world.controls)
        assertEquals(before, camera.revision)
    }
}

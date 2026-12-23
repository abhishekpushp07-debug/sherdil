package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class StaleCueTest {
    private class Lane(val width: Int = 1280, val scale: Float = 1f) {
        private val tick = 33_333_334L
        private val post = chowki7()
        private val start = Vec2(15.0, 183.0)
        private val lane = post.scenario.copy(soldier = start, foes = listOf(
            ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(115.0, 183.0)),
            ScenarioFoe(102L, FoeKind.NISHANCHI, Vec2(115.0, 184.5)),
        ))
        private val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            if (world.tick == 0L) for (guard in world.foes)
                world.events += Event.Shot(guard.id, guard.kind.weapon, guard.pos, start, world.soldier.id)
        }
        val game = NightSession(Attempt(post.copy(scenario = lane), rules, 7L)).apply {
            frame(0L)
            frame(tick)
        }
        val world = game.world
        val first = world.foes.first()
        val second = world.foes.last()
        val camera = ChaseCamera().apply {
            resize((width * scale).toInt(), (720 * scale).toInt())
            turn(72.0 - yawDegrees, .0)
            follow(world)
        }
        val edges = EdgeWarnings()
        private val buttons = FieldControls(width.toFloat(), 720f)
        init {
            assertEquals(setOf(first.id, second.id), game.warnings)
            // At 100 m a crouched figure is under the 14-unit ring threshold on either lens.
            first.stance = Stance.CROUCH
            second.stance = Stance.CROUCH
            world.visible.clear()
            world.visible.addAll(listOf(first.id, second.id))
            assertTrue(canSee(world, world.soldier, first))
            assertTrue(canSee(world, world.soldier, second))
        }

        fun pressRing(): FieldTouch {
            val p = camera.projectFigure(first)
            val x = p.x / scale
            val y = p.y / scale
            assertTrue("not on screen at $x, $y", x in 24f..width - 24f && y in 94f..636f)
            assertTrue("need an outer-third tap for the turn check", x > width * 2f / 3)
            assertEquals(ThreatMark.RING, threatMark(true, first.id in game.warnings) {
                camera.figureHeight(first, scale)
            })
            return press(x, y)
        }

        fun press(x: Float, y: Float, busy: Boolean = false): FieldTouch {
            val area = checkNotNull(buttons.controlAt(x, y, game))
            assertTrue("unexpected control $area", area == Control.LOOK || area == Control.MOVE)
            val warning = edges.foeAt(x, y)
            val control = checkNotNull(pressControl(area, busy, warning?.id))
            return game.beginTouch(control, x, y, warning, scale, camera)
        }

        fun release(touch: FieldTouch, dx: Float = 0f): Long? {
            val x = touch.x + dx
            if (buttons.release(touch, x, touch.y, game, camera)) game.tapField(touch, camera, x, touch.y)
            game.frame(2 * tick)
            camera.follow(world)
            return world.controls.tap
        }
    }

    @Test fun aLiveRingSelectsTheIntendedGuardAndStartsTheTurn() {
        for (lane in listOf(Lane(), Lane(864, 2f))) with(lane) {
            val finger = pressRing()
            assertEquals(first.id, release(finger))
            assertTrue(camera.assistance.turning)
        }
    }

    @Test fun aFallenGuardsRingCannotSelectTheNextGuardOrStartAnAssistedTurn() {
        for (lane in listOf(Lane(), Lane(864, 2f))) with(lane) {
            val finger = pressRing()
            val yaw = camera.yawDegrees
            first.hp = .0
            world.visible.remove(first.id)
            second.pos = first.pos
            assertNull("transferred a removed ring", release(finger))
            assertFalse(camera.assistance.turning)
            assertEquals(yaw, camera.yawDegrees, .0)
        }
    }

    @Test fun whenTwoGuardsCrossThePressStillBelongsToTheOriginalVisibleGuard() = with(Lane()) {
        val finger = pressRing()
        val pos = first.pos
        first.pos = second.pos
        second.pos = pos
        assertEquals(first.id, release(finger))
        assertTrue(camera.assistance.turning)
    }

    @Test fun swipingAwayFromTheRingStillTurnsTheLensWithoutLocking() = with(Lane()) {
        val finger = pressRing()
        val yaw = camera.yawDegrees
        assertNull(release(finger, 36f))
        assertFalse(camera.assistance.turning)
        assertEquals(yaw + 9.0, camera.yawDegrees, .001)
    }

    @Test fun anEmptyPressCannotPickUpAnArrivingGuard() = with(Lane()) {
        val marker = camera.projectFigure(first)
        world.visible.clear()
        val finger = press(marker.x, marker.y)
        world.visible.add(first.id)
        assertNull(release(finger))
        assertFalse(camera.assistance.turning)
    }

    @Test fun aSecondThumbOnAnEdgeFollowsTheActorEvenWhenTheLaneIsReused() {
        for (replaceActor in listOf(false, true)) with(Lane()) {
            camera.turn(180.0 - camera.yawDegrees, .0)
            camera.follow(world)
            first.pos = Vec2(65.0, 183.0)
            fun show(foe: Foe) {
                edges.clear()
                edges.offer(foe, world.soldier.pos)
                edges.place(world.soldier.pos, camera.yawDegrees, width.toFloat(), 720f)
            }
            show(first)
            val finger = press(edges[0].x, edges[0].y, busy = true)
            assertEquals(Control.WARNING, finger.control)
            second.pos = first.pos
            show(second)
            assertEquals(second.id, edges.idAt(finger.x, finger.y))
            // Even an instance recreated with the same mission ID must not inherit a held finger.
            if (replaceActor) world.foes[0] = Foe(first.id, first.kind, first.pos, first.hp, Routine.Stand)
            assertEquals(if (replaceActor) null else first.id, release(finger))
            assertEquals(if (replaceActor) 180.0 else 90.0, camera.yawDegrees, .001)
        }
    }
}

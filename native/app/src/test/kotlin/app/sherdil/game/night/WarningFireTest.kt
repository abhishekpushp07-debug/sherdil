package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class WarningFireTest {
    @Test fun theClearSixtyMetreWarningAllowsRealShots() = checkFire(60, blocked = false, shouldFire = true)

    @Test fun aWallAfterTheWarningStopsBothTheTapAndTheShots() = checkFire(60, blocked = true, shouldFire = false)

    @Test fun aVisibleHundredMetreWarningTurnsWithoutSpendingARound() =
        checkFire(100, blocked = false, shouldFire = false)

    private fun checkFire(metres: Int, blocked: Boolean, shouldFire: Boolean) {
        val post = chowki7().withArmouryDoor()
        val shooter = ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(15.0 + metres, 183.0))
        val lane = post.scenario.copy(soldier = Vec2(15.0, 183.0), foes = listOf(shooter))
        // Only the opening miss is scripted. Sensing, aiming and firing run on every tick.
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.DAMAGE) { world ->
            if (world.tick == 0L) shootAt(world, world.foes.single(), shooter.kind.weapon, world.soldier, 0.0)
        }
        val session = NightSession(Attempt(post.copy(scenario = lane), rules, 7L))
        val tick = 33_333_334L
        session.frame(0L)
        session.frame(tick)
        val world = session.world
        val man = world.soldier
        val foe = world.foes.single()
        val gun = requireNotNull(man.gun)
        val before = gun.rounds
        assertEquals(Weapon.INSAS, gun.weapon)
        assertTrue(foe.id in session.warnings && foe.id in world.visible)
        assertEquals(0, session.playerShots)
        val camera = ChaseCamera().apply {
            resize(864, 720)
            turn(270.0 - yawDegrees, 0.0)
            follow(world)
        }
        assertTrue(camera.project(foe.pos.x, foe.eyes, foe.pos.y).depth < 0)
        val edge = EdgeWarnings()
        edge.offer(foe, man.pos)
        edge.place(man.pos, camera.yawDegrees, 864f, 720f)
        val down = requireNotNull(edge.idAt(edge[0].x, edge[0].y))
        // The previous tick still reports him visible when the obstruction appears.
        if (blocked) world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(45.0, 166.0, 1.0, 34.0))
        assertEquals(!blocked, lineOfSight(world, man, foe))
        session.faceWarning(down, camera)
        assertEquals(90.0, camera.yawDegrees, .5)

        val shots = mutableListOf<Event.Shot>()
        session.afterTick = { state ->
            for (event in state.events) if (event is Event.Shot && event.who == man.id) shots += event
        }
        for (frame in 2..37) {
            assertEquals(1, session.frame(frame * tick))
            assertFalse(world.controls.holdFire)
            assertEquals(if (shouldFire && frame == 2) foe.id else null, world.controls.tap)
            if (!shouldFire) assertEquals(!blocked, foe.id in world.visible)
        }
        assertEquals(shouldFire, shots.isNotEmpty())
        assertTrue(shots.all { it.target == foe.id })
        assertEquals(shots.size, session.playerShots)
        assertEquals(shots.size, before - gun.rounds)
    }
}

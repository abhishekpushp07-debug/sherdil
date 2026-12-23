package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

/** A controlled view of one distant guard on the actual southern approach.
 * Keep the fight on hold. Only the first bearing request is scripted. */
class DistantLookTest {
    @Test fun turnToTheOppositeBearingThenEaseIntoTheActiveSight() {
        val place = chowki7().withArmouryDoor()
        val guard = ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(140.0, 183.0))
        val lane = place.scenario.copy(soldier = Vec2(20.0, 183.0), foes = listOf(guard))
        val game = NightSession(Attempt(place.copy(scenario = lane),
            NIGHT_RULES.withArmouryDoor().withSignalStair().withPatrolClearance(), 7L))
        val world = game.world
        val man = world.soldier
        val foe = world.foes.single()
        man[Slot.LONG0] = Gun(409L, Weapon.DMR)
        man.hand = Slot.LONG0
        val patrol = PatrolStart(game)
        val recorder = NightRouteRecorder(patrol)
        val camera = ChaseCamera().apply {
            resize(1280, 720)
            turn(270.0 - yawDegrees, .0)
            follow(world)
        }
        game.frame(0L)
        if (game.autoFire) game.toggleAutoFire()
        val file = File("build/reports/distant-look.bin")
        requireNotNull(file.parentFile).mkdirs()
        DataOutputStream(file.outputStream().buffered()).use { out ->
            for (tick in 1..105) {
                if (tick == 22) {
                    assertTrue(foe.id in world.visible)
                    assertEquals(120.0, distance(man.pos, foe.pos), .10)
                    assertTrue(camera.projectFigure(foe).depth < .0)
                    game.target(foe.id)
                    camera.assistance.begin(world, foe)
                }
                assertEquals(1, game.frame(tick * 33_333_334L))
                val previous = camera.yawDegrees
                val before = world.fingerprint()
                camera.follow(world)
                assertEquals(before, world.fingerprint())
                assertTrue(abs(Math.IEEEremainder(camera.yawDegrees - previous, 360.0)) <= 4.00001)
                if (tick <= 65) assertEquals(46.0, camera.fov, .0)
                if (tick >= 74) {
                    assertEquals(foe.id, man.aim.target)
                    assertTrue(foe.hostile && foe.id in world.visible)
                    assertTrue(camera.fov in 19.0..22.0)
                    val mark = camera.projectFigure(foe)
                    assertTrue(mark.depth > .0 && mark.x in 595f..685f && mark.y in 320f..400f)
                }
                assertEquals(0, game.playerShots)
                out.writeFloat(camera.fov.toFloat())
                recorder.write(out, camera, tick)
            }
        }
        assertEquals(1L, camera.assistance.completedTurns)
    }
}

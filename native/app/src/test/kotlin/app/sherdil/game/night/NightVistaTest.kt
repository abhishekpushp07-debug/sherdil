package app.sherdil.game.night

import app.sherdil.rules.fingerprint
import java.io.DataOutputStream
import java.io.File
import kotlin.math.asin
import org.junit.Assert.*
import org.junit.Test

/** Four looks from the mission boot point. The record index orders stills, not simulation ticks. */
class NightVistaTest {
    @Test fun turningAtSpawnPreservesThePatrolAndKeepsTheFeetInBothWindows() {
        val patrol = PatrolStart()
        val world = patrol.session.world
        val before = world.fingerprint()
        val man = world.soldier
        assertTrue(world.visible.isEmpty())
        val pose = patrol.pose(man.id)
        val shade = PatrolShadow()
        // Let each layout choose the first view. Subsequent bearings are deliberate thumb turns.
        val views = listOf(null, 307.0 to 4.8, 357.0 to 3.8, 282.0 to 4.8)
        for (width in listOf(1280,864)) {
            val file = File("build/reports/vista-$width.bin")
            requireNotNull(file.parentFile).mkdirs()
            DataOutputStream(file.outputStream().buffered()).use { out ->
                for ((index, direction) in views.withIndex()) {
                    val camera = ChaseCamera()
                    camera.resize(width,720)
                    if (direction != null) camera.turn(direction.first - camera.yawDegrees, direction.second)
                    camera.follow(world)
                    val feet = camera.project(man.pos.x, snowHeight(man.pos.y), man.pos.y)
                    assertTrue(feet.depth > 0)
                    assertEquals(width * .5f, feet.x, .01f)
                    assertTrue(feet.y in 460f..705f)
                    out.writeInt(index + 1)
                    for (v in doubleArrayOf(camera.eyeX, camera.eyeY, camera.eyeZ, camera.yawDegrees,
                        Math.toDegrees(asin(camera.forwardY)), man.pos.x, man.pos.y)) out.writeFloat(v.toFloat())
                    out.writeInt(1)
                    out.write(shade.draw(world, pose))
                    out.writeUTF(requireNotNull(man.gun).weapon.id)
                    val bones = pose.matrices(world)
                    while (bones.hasRemaining()) out.writeFloat(bones.get())
                }
            }
        }
        assertEquals(before, world.fingerprint())
    }
}

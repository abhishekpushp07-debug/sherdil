package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.PI
import org.junit.Assert.*
import org.junit.Test

class LowSlopeTest {
    private fun FloatBuffer.aboveSnow(bone: Bone, at: Vec3): Double {
        fun axis(axis: Int): Double {
            val i = bone.joint * JOINT_FLOATS + axis
            return get(i) * at.x + get(i + 4) * at.y + get(i + 8) * at.z + get(i + 12)
        }
        return axis(1) - snowHeight(axis(2))
    }

    @Test fun bothBootsStayOnSnowAcrossTheGradeAndBothBreaks() {
        val world = Scenario("slope", Size(160.0, 180.0), Vec2(80.0, 143.0)).world(7L)
        val man = world.soldier
        man.stance = Stance.PRONE
        val report = File("build/reports/prone-slope.bin")
        requireNotNull(report.parentFile).mkdirs()
        DataOutputStream(report.outputStream().buffered()).use { out ->
            // A fresh observer at each position also covers checkpoint restore.
            fun sample(heading: Double, z: Double) {
                man.heading = heading
                man.pos = Vec2(80.0, z)
                val before = world.fingerprint()
                val actor = PatrolPose(man.id, true)
                actor.observe(world)
                val draw = actor.matrices(world)
                assertEquals(before, world.fingerprint())
                val head = draw.aboveSnow(Bone.HEAD, Bone.HEAD.rest)
                assertTrue("Head $head at ${man.pos} facing $heading", head in .30.. .50)
                val tips = Side.entries.map { draw.aboveSnow(toe(it), toeTip(it).rest.at) }
                for (height in tips) {
                    assertTrue("Toe $height at ${man.pos} facing $heading", height in .0.. .045)
                }
                for (v in listOf(man.pos.x, man.pos.y, snowHeight(man.pos.y), head, heading, tips[0], tips[1])) {
                    out.writeFloat(v.toFloat())
                }
                while (draw.hasRemaining()) out.writeFloat(draw.get())
            }
            for (heading in listOf(.0, PI, PI / 2, -PI / 2, PI / 4, -PI * .75)) {
                for (step in 0..100) sample(heading, 118.0 + .25 * step)
            }
            // The low elbow passes closest to the snow just either side of the break.
            for (heading in listOf(-PI / 4, PI * .75)) {
                for (step in -4..4) sample(heading, 142.5 + .05 * step)
            }
        }
    }
}

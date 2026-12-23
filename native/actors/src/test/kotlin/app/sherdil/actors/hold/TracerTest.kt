package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.exchange
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.rules.Feed
import app.sherdil.rules.Weapon
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertTrue

class TracerTest {
    private val guns = Weapon.entries.filter { it.rpm > 0 }

    /**
     * Seen in tight crops from his side and from behind him. A pixel there is 2 mm, so this is finer than any view of the
     * game. The tip is the middle of the front face of the barrel that the look tool draws.
     */
    @Test
    fun `Tracer · every one starts at the tip of the drawn barrel, also in a burst while the gun kicks`() {
        for (weapon in guns) for (crouch in listOf(0.0, 1.0)) {
            var kicked = 0
            var seen = 0
            exchange(weapon, crouch) { moment ->
                val tracers = moment.tracers
                if (tracers.isNotEmpty() && moment.kick.back > 0.001) kicked++
                for (tracer in tracers) for (camera in moment.crops(moment.tip)) {
                    seen++
                    val (x, y) = camera.pixel(tracer.from, WIDTH, HEIGHT)
                    val (tipX, tipY) = camera.pixel(moment.tip, WIDTH, HEIGHT)
                    val off = hypot(x - tipX, y - tipY)
                    assertTrue(off < 1.0, "$weapon, crouch $crouch, tick ${moment.tick}: the tracer starts $off pixels from the tip")
                }
            }
            assertTrue(seen > 0 && kicked > 0, "$weapon: $seen crops, $kicked of them while the gun kicks")
        }
    }

    @Test
    fun `Tracer · on the tick of the shot it goes on along the barrel to where the round went`() {
        for (weapon in guns) exchange(weapon, crouch = 0.0) { moment ->
            val shot = moment.shot ?: return@exchange
            val tracer = moment.tracers.last()
            assertTrue(hypot(tracer.to.x - shot.to.x, tracer.to.z - shot.to.y) < 1e-9, "$weapon ends at ${tracer.to}")
            val angle = Math.toDegrees(acos(((tracer.to - tracer.from).unit() dot (moment.gun.turn * Vec3.FORWARD)).coerceIn(-1.0, 1.0)))
            // The barrel is some 15 cm below and beside his eyes, from where the rules measure.
            assertTrue(angle < 3, "$weapon, tick ${moment.tick}: the tracer leaves the barrel at $angle degrees")
        }
    }

    private companion object {
        const val WIDTH = 440
        const val HEIGHT = 330
    }
}

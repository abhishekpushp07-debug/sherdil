package app.sherdil.game.night

import java.io.DataOutputStream
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.CheckedOutputStream

/** Keep the original route byte-for-byte compatible. The optional companion
 * carries only the two guard tiles, feet and a checksum of that exact route. */
internal class GuardRecorder(private val patrol: PatrolStart) {
    private val route = NightRouteRecorder(patrol)
    private val shade = GuardShadows()

    fun record(file: File, frames: (DataOutputStream, (ChaseCamera, Int) -> Unit) -> Unit) {
        val crc = CRC32()
        val extra = File(file.parentFile, file.nameWithoutExtension + "-guards.bin")
        val contact = file.name == "landing.bin" || file.name == "engagement.bin"
        val bounds = FloatArray(4)
        val buffer = ByteArrayOutputStream()
        val marks = DataOutputStream(buffer)
        DataOutputStream(extra.outputStream().buffered()).use { guards ->
            guards.writeBytes("SGR1")
            DataOutputStream(CheckedOutputStream(file.outputStream().buffered(), crc)).use { tape ->
                frames(tape) { lens, index ->
                    route.write(tape, lens, index)
                    val pixels = shade.draw(patrol)
                    shade.boots.forEach(guards::writeFloat)
                    val top = PatrolShadow.WIDTH * PatrolShadow.HEIGHT
                    guards.write(pixels, top, pixels.size - top)
                    if (contact) for (i in 0..1) {
                        patrol.falls.mark(i, patrol.session.bursts.bloodEnabled, bounds)
                        bounds.forEach(marks::writeFloat)
                    }
                }
            }
            guards.writeInt(crc.value.toInt())
            if (contact) {
                marks.writeInt(crc.value.toInt())
                File(file.parentFile, file.nameWithoutExtension + "-marks.bin").writeBytes(buffer.toByteArray())
            }
        }
    }
}

package app.sherdil.firstnight.loss

import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val BODY = Vec2(30.0, 30.0)
private const val DEGREES = PI / 180

private val fall = LossReport(
    Loss(3, listOf(LossCause.SoldierFell(BODY, FatalHit(5, FoeKind.BANDOOKCHI, null, Cause.BULLET, Vec2(10.0, 30.0), 20.0, seen = true), null))),
    viewHeading = PI / 4,
)

/** A camera behind the soldier, looking the way he looks. */
private fun behind(metres: Double, height: Double, pitch: Double, angle: Double, heading: Double = PI / 4) =
    View(BODY - forward(heading) * metres, height, heading, pitch * DEGREES, angle * DEGREES)

/** The three screen shapes, a camera close behind his shoulder, one below his eyes, and one zoomed in. */
private val cameras = listOf(
    behind(10.0, 4.6, pitch = -9.5, angle = 46.0),
    behind(10.0, 4.6, pitch = -9.5, angle = 54.0),
    behind(10.0, 4.6, pitch = -9.5, angle = 58.0),
    behind(3.0, 2.2, pitch = -5.0, angle = 58.0, heading = 4.0),
    behind(4.0, 1.2, pitch = 0.0, angle = 46.0, heading = 2.0),
    behind(10.0, 4.6, pitch = -15.0, angle = 8.0),
)

/** Where a point is in the picture: 0 in the middle, 1 at the upper edge and -1 at the lower one. Null when it is behind the camera. */
private fun View.rowOf(point: Vec2, up: Double): Double? {
    val ahead = forward(heading)
    val away = point - at
    val flat = away.x * ahead.x + away.y * ahead.y
    val rise = up - height
    val depth = flat * cos(pitch) + rise * sin(pitch)
    return if (depth <= 0) null else (rise * cos(pitch) - flat * sin(pitch)) / depth / tan(angle / 2)
}

/** Everything a man can cover while he falls: 1 m to every side of his feet, up to the top of his head. */
private val man = (0 until 360 step 5).flatMap { turn -> listOf(0.0, 0.9, 1.8).map { (BODY + forward(turn * DEGREES)) to it } }

private fun View.shows(points: List<Pair<Vec2, Double>>) = points.any { (at, up) -> rowOf(at, up)?.let { it > -1.0 && it < 1.0 } == true }

class LossViewTest {
    @Test
    fun `Loss view · the camera leaves the fallen man within half a second, a little later with less motion, and does not come back`() {
        for (camera in cameras) {
            assertTrue(camera.shows(man), "$camera must begin with him in the picture")
            for (tenths in 5..100) assertTrue(!fall.viewAfter(tenths / 10.0, camera).shows(man), "$camera shows him after $tenths tenths")
            for (tenths in 6..100) assertTrue(!fall.viewAfter(tenths / 10.0, camera, lessMotion = true).shows(man), "$camera, less motion, $tenths tenths")
        }
    }

    @Test
    fun `Loss view · it goes no nearer, and the arrow keeps pointing the right way`() {
        for (camera in cameras) {
            val pitches = (0..100).map { fall.viewAfter(it / 50.0, camera) }.onEach {
                assertEquals(camera, it.copy(pitch = camera.pitch)) // The place, the heading and the zoom stay.
            }.map { it.pitch }
            assertEquals(camera.pitch, pitches.first())
            assertEquals(pitches.sorted(), pitches)
        }
    }

    @Test
    fun `Loss view · it turns at 120 degrees a second, or at half that with less motion`() {
        val camera = cameras.first()
        assertEquals(camera.pitch + 12 * DEGREES, fall.viewAfter(0.1, camera).pitch, 1e-9)
        assertEquals(camera.pitch + 6 * DEGREES, fall.viewAfter(0.1, camera, lessMotion = true).pitch, 1e-9)
        assertEquals(fall.viewAfter(9.0, camera), fall.viewAfter(9.0, camera, lessMotion = true))
    }

    @Test
    fun `Loss view · it never turns over backwards, however close and low it was`() {
        for (metres in listOf(0.2, 0.9, 1.1, 1.5)) for (height in listOf(0.3, 1.2, 1.7)) {
            val last = fall.viewAfter(9.0, behind(metres, height, pitch = 0.0, angle = 58.0))
            assertTrue(last.pitch <= PI / 2, "$metres m behind him at $height m it ends at ${last.pitch / DEGREES} degrees")
        }
    }

    @Test
    fun `Loss view · a camera that already looks over him, and one at a lost post, stay as they are`() {
        val sky = behind(10.0, 4.6, pitch = 40.0, angle = 46.0)
        assertEquals(sky, fall.viewAfter(5.0, sky))
        val hut = LossReport(Loss(3, listOf(LossCause.PostFell(Post(90, "Signal hut", 0.0, 250.0)))), viewHeading = 0.0)
        assertEquals(cameras.first(), hut.viewAfter(5.0, cameras.first()))
    }

    @Test
    fun `Loss view · pictures of the turn are drawn for inspection`() {
        val times = listOf(0.0, 0.1, 0.2, 0.3, 0.5)
        val (width, height) = 568 to 320
        val image = BufferedImage((width + 8) * times.size, (height + 8) * cameras.size, BufferedImage.TYPE_INT_RGB)
        for ((row, camera) in cameras.withIndex()) for ((column, time) in times.withIndex()) {
            val view = fall.viewAfter(time, camera)
            val g = image.createGraphics().apply {
                translate(column * (width + 8), row * (height + 8))
                clipRect(0, 0, width, height)
                setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            }
            fun y(point: Vec2, up: Double) = view.rowOf(point, up)?.let { (height / 2 * (1 - it)).toInt() }
            g.color = Color(0x31445c)
            g.fillRect(0, 0, width, height)
            g.color = Color(0x56613f)
            val horizon = y(view.at + forward(view.heading) * 5000.0, view.height) ?: height
            g.fillRect(0, horizon, width, maxOf(0, height - horizon))
            // The space he can cover is drawn as a plain block.
            val side = forward(view.heading + PI / 2)
            val scale = height / 2 / tan(view.angle / 2)
            val near = man.mapNotNull { (at, up) ->
                val away = at - view.at
                val ahead = forward(view.heading)
                val depth = (away.x * ahead.x + away.y * ahead.y) * cos(view.pitch) + (up - view.height) * sin(view.pitch)
                y(at, up)?.let { ((away.x * side.x + away.y * side.y) / depth * scale + width / 2).toInt() to it }
            }
            g.color = Color(0xffc861)
            if (near.isNotEmpty()) g.fillRect(near.minOf { it.first }, near.minOf { it.second }, near.maxOf { it.first } - near.minOf { it.first }, near.maxOf { it.second } - near.minOf { it.second })
            g.color = Color.WHITE
            g.font = Font("FreeSans", Font.PLAIN, 24)
            g.drawString("$time s", 12, 30)
            g.dispose()
        }
        val file = File(System.getProperty("repo"), "native/firstnight/n044/build/pictures/view.png").apply { parentFile.mkdirs() }
        ImageIO.write(image, "png", file)
    }
}

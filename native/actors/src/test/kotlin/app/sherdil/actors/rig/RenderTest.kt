package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.draw
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class RenderTest {
    private val red = block(Vec3.ZERO, Vec3(0.1, 0.1, 0.1), Vec3(0.8, 0.0, 0.0))

    /** The middle of the red pixels. */
    private fun spot(items: List<Item>, camera: Camera): Pair<Double, Double> {
        val image = draw(items, camera, 200, 200)
        val hits = (0 until 200 * 200).map { it % 200 to it / 200 }.filter { (x, y) -> image.getRGB(x, y).let { (it shr 16 and 255) > 2.5 * (it shr 8 and 255) } }
        assertTrue(hits.isNotEmpty(), "nothing red in the picture")
        return hits.map { it.first + 0.5 }.average() to hits.map { it.second + 0.5 }.average()
    }

    @Test
    fun `seen from above the yard mark east of him lies to the right and south lies below`() {
        val above = Camera(Vec3(12.0, 9.0, 8.0), Vec3(12.0, 0.0, 8.0), 4.0, flat = true)
        val (x, y) = spot(listOf(red.at(Frame(Vec3(13.0, 0.05, 8.5)))), above)
        // Four metres fill 200 pixels.
        assertTrue(abs(x - 150) < 1 && abs(y - 125) < 1, "$x $y")
    }

    @Test
    fun `facing east his right palm is south of him on the picture`() {
        val palm = solve(Pose(), Placement(Vec3(12.0, 0.0, 8.0), PI / 2))[Socket.PALM_R]
        val above = Camera(Vec3(12.0, 9.0, 8.0), Vec3(12.0, 0.0, 8.0), 4.0, flat = true)
        val (x, y) = spot(listOf(red.at(palm)), above)
        assertTrue(abs(x - 100) < 2 && abs(y - 107) < 2, "$x $y")
    }

    @Test
    fun `meeting his face we see his right hand on our left`() {
        val palm = solve(Pose())[Socket.PALM_R]
        for (flat in listOf(true, false)) {
            val (x, _) = spot(listOf(red.at(palm)), Camera.around(Vec3(0.0, 0.8, 0.0), 0.0, 1.0, flat = flat))
            assertTrue(x < 85, "$x")
        }
    }

    @Test
    fun `the nearer of two blocks hides the farther one`() {
        val grey = block(Vec3.ZERO, Vec3(0.3, 0.3, 0.1), Vec3(0.4, 0.4, 0.4)).at(Frame(Vec3(0.0, 1.0, -0.5)))
        val camera = Camera.around(Vec3(0.0, 1.0, 0.0), 0.0, 1.0, 0.0)
        val image = draw(listOf(red.at(Frame(Vec3(0.0, 1.0, 0.0))), grey), camera, 100, 100)
        val middle = image.getRGB(50, 50)
        assertTrue(abs((middle shr 16 and 255) - (middle shr 8 and 255)) < 30)
    }
}

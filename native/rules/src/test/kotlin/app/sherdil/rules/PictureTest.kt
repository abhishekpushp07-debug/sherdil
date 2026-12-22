package app.sherdil.rules

import app.sherdil.rules.tools.Ink
import app.sherdil.rules.tools.Picture
import java.awt.Color
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PictureTest {
    private val scene = Scenario(
        "drawing", Size(60.0, 40.0), Vec2(30.0, 20.0), weather = Weather.NIGHT, lamps = listOf(Vec2(50.0, 8.0)),
        cover = listOf(
            ScenarioCover(CoverKind.BOULDER, Shape.Circle(22.0, 20.0, 2.0)),
            ScenarioCover(CoverKind.CRATE, Shape.Box(38.0, 28.0, 2.0, 2.0)),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(28.0, 30.0, 6.0, 0.6)),
        ),
        foes = listOf(
            ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(12.0, 20.0)),
            ScenarioFoe(2, FoeKind.PEHREDAR, Vec2(46.0, 10.0)),
            ScenarioFoe(3, FoeKind.NISHANCHI, Vec2(44.0, 34.0)),
            ScenarioFoe(4, FoeKind.SARDAR, Vec2(30.0, 36.0)),
        ),
        zones = listOf(Zone(Shape.Box(2.0, 2.0, 16.0, 10.0), Surface.SNOW, 6.0)),
    ).world(seed = 1).apply {
        foe(1)!!.heading = headingOf(Vec2(1.0, 0.0))
        foe(3)!!.stance = Stance.PRONE
        foe(4)!!.stance = Stance.CROUCH
    }

    private fun Picture.at(x: Double, y: Double) = Color(image.getRGB(x(Vec2(x, y)).toInt(), y(Vec2(x, y)).toInt()))

    /** Whether a colour appears between two places, sampled every few centimetres. */
    private fun Picture.shows(ink: Color, from: Vec2, to: Vec2) =
        (0..400).any { val at = between(from, to, it / 400.0); at(at.x, at.y) == ink }

    @Test
    fun `Picture · a seen foe has a solid line and a hidden one a cross at the cover`() {
        val picture = Picture(scene).sightLines()
        val soldier = scene.soldier.pos
        assertTrue(picture.shows(Ink.CLEAR, soldier, Vec2(46.0, 10.0)))
        assertTrue(!picture.shows(Ink.BLOCKED, soldier, Vec2(46.0, 10.0)))
        assertTrue(picture.shows(Ink.BLOCKED, soldier, Vec2(12.0, 20.0)))
        assertTrue(!picture.shows(Ink.CLEAR, soldier, Vec2(12.0, 20.0)))
        // The cross stands on the near face of the boulder, off the line itself.
        assertTrue(picture.shows(Ink.BLOCKED, Vec2(23.8, 19.6), Vec2(24.2, 19.9)))
    }

    @Test
    fun `Picture · north is up, east is right and a cone opens where the foe looks`() {
        val picture = Picture(scene)
        assertTrue(picture.y(Vec2(5.0, 1.0)) < picture.y(Vec2(5.0, 2.0)))
        assertTrue(picture.x(Vec2(1.0, 5.0)) < picture.x(Vec2(2.0, 5.0)))
        val east = picture.at(16.0, 21.0)
        val west = picture.at(8.0, 21.0)
        picture.cones(listOf(scene.foe(1)!!))
        assertTrue(picture.at(16.0, 21.0) != east)
        assertEquals(west, picture.at(8.0, 21.0))
    }

    @Test
    fun `Picture · a cone is as wide as the foe's view`() {
        // 110 degrees, so 55 to each side of east.
        val foe = scene.foe(1)!!
        val plain = Picture(scene)
        val cone = Picture(scene).cones(listOf(foe))
        for ((degrees, inside) in listOf(52.0 to true, -52.0 to true, 58.0 to false, -58.0 to false)) {
            val at = foe.pos + forward(foe.heading + degrees * PI / 180) * 6.0
            assertEquals(inside, plain.at(at.x, at.y) != cone.at(at.x, at.y), "$degrees degrees off")
        }
    }

    @Test
    fun `Picture · a crop does not name what lies outside it`() {
        fun crop(world: World, name: String) = ImageIO.read(Picture(world, Shape.Box(0.0, 14.0, 20.0, 12.0), "crop").write(File("build/$name.png")))
        val bare = scene.copy().apply { cover.map { it.id }.forEach(::removeCover) }
        val a = crop(scene, "crop")
        val b = crop(bare, "crop-bare")
        // The strip along the east edge, where a label for the wall or the crate used to be pinned.
        for (y in 0 until a.height) for (x in 1000 until 1390) assertEquals(b.getRGB(x, y), a.getRGB(x, y), "$x, $y")
    }

    @Test
    fun `Picture · a foe beside a lamp still looks into the dark at half range`() {
        // This lookout stands in lamplight and sees 17.5 m at night, not 35.
        val lookout = scene.foe(2)!!.apply { heading = headingOf(Vec2(-1.0, 0.0)) }
        val picture = Picture(scene)
        val near = picture.at(30.0, 8.0)
        val far = picture.at(26.0, 14.0)
        picture.cones(listOf(lookout))
        assertTrue(picture.at(30.0, 8.0) != near)
        assertEquals(far, picture.at(26.0, 14.0))
    }

    @Test
    fun `Picture · a foe looking the other way gets a grey line and a dead one gets none`() {
        val soldier = scene.soldier
        val lookout = scene.foe(2)!!.apply { pos = Vec2(44.0, 12.0) }
        val away = Picture(scene).sightLine(lookout, soldier)
        assertTrue(away.shows(Ink.FAR, lookout.pos, soldier.pos))
        lookout.heading = headingOf(soldier.pos - lookout.pos)
        assertTrue(Picture(scene).sightLine(lookout, soldier).shows(Ink.CLEAR, lookout.pos, soldier.pos))
        lookout.hp = 0.0
        val others = Picture(scene).cones(scene.foes - lookout).at(37.0, 16.0)
        val dead = Picture(scene).cones().sightLines().people()
        assertEquals(others, dead.at(37.0, 16.0))
        assertTrue(!dead.shows(Ink.CLEAR, lookout.pos, soldier.pos))
    }

    @Test
    fun `Picture · a cone never changes the shade of cover`() {
        val picture = Picture(scene)
        val boulder = picture.at(22.0, 21.0)
        assertEquals(boulder, picture.cones().at(22.0, 21.0))
    }

    @Test
    fun `Picture · drawing changes nothing and the file opens again`() {
        val before = scene.fingerprint()
        val soldier = scene.soldier
        val file = Picture(scene).cones().sightLines().bullet(soldier, scene.foe(1)!!, 3).bullet(soldier, scene.foe(3)!!, 3)
            .people().write(File("build/drawing.png"))
        assertEquals(before, scene.fingerprint())
        val opened = ImageIO.read(file)
        assertEquals(1400, opened.width)
        assertTrue(file.length() < 300_000)
    }
}

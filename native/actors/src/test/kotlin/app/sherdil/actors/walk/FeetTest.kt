package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a man sets his feet when he stands. Everybody here faces north, so ahead is less z. */
class FeetTest {
    /** The left ankle ahead of the right one, the distance between them and how far each toe points out, in metres and degrees. */
    private fun Figure.stance(): List<Double> {
        fun out(heel: Joint, toe: Joint) = (this[toe] - this[heel]).let { Math.toDegrees(atan2(it.x, -it.z)) }
        return listOf(this[RIGHT_ANKLE].z - this[LEFT_ANKLE].z, this[RIGHT_ANKLE].x - this[LEFT_ANKLE].x, -out(LEFT_HEEL, LEFT_TOE), out(RIGHT_HEEL, RIGHT_TOE))
    }

    private fun foe(id: Long, seed: Long = 7): Figure {
        val world = field(foes = listOf(ScenarioFoe(id, FoeKind.PEHREDAR, Vec2(60.0, 20.0))))
        world.foe(id)!!.heading = 0.0
        return figure(Walker(id, seed).also { it.observe(world) }.sample(1.0))
    }

    @Test fun `the soldier stands with his left foot 20 cm ahead, upright and crouched, on both heels`() {
        for (stance in listOf(Stance.STAND, Stance.CROUCH)) {
            val take = film(field(), 40) { Input(stance = stance) }.figures
            for (figure in take) {
                assertEquals(0.20, figure.stance()[0], 0.03, "$stance")
                assertEquals(6, figure.loaded.size, "$stance")
            }
        }
    }

    @Test fun `on level ground between hills he stands the same way`() {
        val hills = object : Terrain {
            override fun height(at: Vec2) = 0.4 * max(0.0, abs(at.x - 50) - 10)
            override fun surface(at: Vec2) = Surface.GROUND
        }
        fun stands(x: Double) = film(World(7, Size(100.0, 100.0), Soldier(0, Vec2(x, 50.0), 100.0), nextId = 1, terrain = hills), 2) { Input() }.figures.last().stance()[0]
        assertEquals(0.20, stands(50.0), 0.03)
    }

    @Test fun `sheet of the ways to stand`() {
        val soldier = listOf(Stance.STAND, Stance.CROUCH).map { stance -> "$stance" to film(field(), 40) { Input(stance = stance) }.figures.last() }
        sheet("feet", soldier + (2L..7L).map { "man $it" to foe(it) }, View.entries, columns = 8)
    }

    @Test fun `he puts his left foot ahead again after a walk`() {
        val end = film(field(), 90) { stick(if (it < 40) Gait.WALK else Gait.STILL, Vec2(0.0, -1.0)) }.figures.last()
        assertEquals(0.20, end.stance()[0], 0.07)
        assertEquals(6, end.loaded.size)
    }

    @Test fun `ten men side by side each set their feet their own way`() {
        val men = (2L..11L).map { foe(it).stance() }
        for ((ahead, wide, left, right) in men) {
            assertTrue(ahead in 0.14..0.26 && wide in 0.16..0.32 && left in 4.0..21.0 && right in 4.0..21.0, "$ahead m ahead, $wide wide, $left and $right out")
        }
        // Two men differ when an ankle is 15 mm or a toe 3 degrees elsewhere.
        for (a in men) for (b in men) if (a !== b) assertTrue(abs(a[0] - b[0]) > 0.015 || abs(a[1] - b[1]) > 0.015 || abs(a[2] - b[2]) > 3 || abs(a[3] - b[3]) > 3, "$a and $b")
    }

    @Test fun `a man keeps his own way to stand for ever`() {
        for (id in 2L..11L) assertEquals(foe(id), foe(id))
        val world = field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(60.0, 20.0))))
        val foe = world.foe(5)!!.also { it.heading = 0.0 }
        val walker = Walker(5, 7).also { it.observe(world) }
        val before = figure(walker.sample(1.0)).stance()
        for (tick in 1..80) {
            Rules.BASE.step(world, Input(holdFire = true))
            if (tick <= 30) foe.pos = Vec2(foe.pos.x, foe.pos.y - 0.05)
            walker.observe(world)
        }
        val after = figure(walker.sample(1.0)).stance()
        assertTrue(abs(before[0] - after[0]) < 0.07 && abs(before[1] - after[1]) < 0.07, "$before, then $after")
    }

    @Test fun `every man stands on both feet again after he turned about, crouched too`() {
        for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (id in 2L..11L) for (degrees in 30 until 360 step 30) {
            val world = field(foes = listOf(ScenarioFoe(id, FoeKind.PEHREDAR, Vec2(60.0, 20.0))))
            val foe = world.foe(id)!!.also { it.heading = 0.0 }
            val walker = Walker(id, 7).also { it.observe(world) }
            for (tick in 1..80) {
                Rules.BASE.step(world, Input(holdFire = true))
                foe.stance = stance
                if (tick == 20) foe.heading += degrees * PI / 180
                walker.observe(world)
            }
            assertTrue(Side.entries.all { walker.sample(1.0).loaded(it).size == 3 }, "$stance, man $id turned by $degrees")
        }
    }
}

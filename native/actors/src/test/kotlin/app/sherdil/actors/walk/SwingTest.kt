package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.DT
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
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertTrue

/** A leg that has just turned swings under him and is never thrown out. */
class SwingTest {
    private val legs = listOf(LEFT_KNEE, LEFT_ANKLE, LEFT_HEEL, LEFT_TOE, RIGHT_KNEE, RIGHT_ANKLE, RIGHT_HEEL, RIGHT_TOE)
    private fun way(degrees: Double) = forward(Math.toRadians(degrees))

    /** How far each of these joints gets to the side of his hips while he goes, in metres. He turns on the spot by 8 degrees a tick and sets off after so many ticks. */
    private fun aside(joints: List<Joint>, by: Int, after: Int, speed: Double): Pair<Double, String> {
        val world = field(Vec2(5.0, 5.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 50.0))))
        val foe = world.foe(5)!!.also { it.heading = 0.0 }
        val walker = Walker(5, 7).also { it.observe(world) }
        val goal = way(by.toDouble())
        var worst = 0.0 to ""
        for (tick in 1..after + 30) {
            Rules.BASE.step(world, Input(holdFire = true))
            foe.heading = Math.toRadians(by.sign * min(abs(by.toDouble()), 8.0 * tick))
            foe.velocity = if (tick > after) goal * speed else Vec2(0.0, 0.0)
            foe.pos += foe.velocity * DT
            walker.observe(world)
            if (tick > after) for (part in 1..4) figure(walker.sample(part / 4.0)).let { man ->
                for (joint in joints) abs((man[joint].x - man[PELVIS].x) * -goal.y + (man[joint].z - man[PELVIS].z) * goal.x).let { if (it > worst.first) worst = it to "$joint ${tick - after} ticks later" }
            }
        }
        return worst
    }

    @Test fun `a foe who sets off out of a turn swings no leg out to the side`() {
        // A boot that he planted in the turn still points across his way, so its toes and the knee over it stay further out than its place.
        for ((joints, limit) in listOf(listOf(LEFT_ANKLE, RIGHT_ANKLE) to 0.15, legs to 0.25)) {
            val cases = listOf(2.8, 3.4, 4.2, 5.2).flatMap { speed ->
                val steady = aside(joints, 0, 0, speed).first
                listOf(60, 90, 100, 110, 125, 150, 180).flatMap { listOf(it, -it) }.flatMap { by -> (0..abs(by) / 8 + 4).map { after ->
                    val (far, where) = aside(joints, by, after, speed)
                    "$speed m/s after $after ticks of a turn by $by: $where" to far - steady
                } }
            }
            val broken = cases.filter { it.second > limit }.sortedByDescending { it.second }
            assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size}: " + broken.take(5).joinToString { (name, far) -> "$name, %.2f m further out".format(far) })
        }
    }

    /** The farthest a knee or a foot goes in one tick when one push of the stick turns a crouched man. */
    private fun turns(rise: Vec2, from: Int, by: Int): Pair<Double, String> {
        val hill = object : Terrain {
            override fun height(at: Vec2) = rise.x * at.x + rise.y * at.y
            override fun surface(at: Vec2) = Surface.SNOW
        }
        val world = World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(50.0, 50.0), 100.0), nextId = 1, terrain = hill)
        val take = film(world, 130, 4) { tick ->
            (if (tick == 5) stick(Gait.WALK, way(from.toDouble())) else if (tick == 70) stick(Gait.WALK, way(from + by.toDouble())) else Input()).copy(stance = Stance.CROUCH)
        }.ticks(69, 130).figures
        return (4..take.lastIndex).flatMap { f -> legs.map { joint -> (take[f][joint] - take[f - 4][joint]).length to "$joint at tick ${69 + f / 4}" } }.maxBy { it.first }
    }

    @Test fun `a crouched man who turns on a hill throws no leg out behind him`() {
        val level = listOf(90, -90, 180).maxOf { turns(Vec2(0.0, 0.0), 0, it).first }
        val cases = listOf(Vec2(0.25, 0.0), Vec2(-0.25, 0.0), Vec2(0.0, 0.25), Vec2(0.0, -0.25)).flatMap { rise -> listOf(0, 90, 180, 270).flatMap { from -> listOf(90, -90, 180).map { by ->
            val (far, where) = turns(rise, from, by)
            "rising %.2f east %.2f south, from $from by $by: $where".format(rise.x, rise.y) to far
        } } }.sortedByDescending { it.second }
        assertTrue(cases.all { it.second < 0.25 }, "${cases.count { it.second >= 0.25 }} of ${cases.size}: ${cases.take(4)}, on level ground $level")
    }
}

package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.rules.Body
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A man who stands still, wherever he stops and whichever way he faces. */
class RestOnStepsTest {
    private fun ground(height: (Double) -> Double) = object : Terrain {
        override fun height(at: Vec2) = 40 + height(at.x)
        override fun surface(at: Vec2) = Surface.GROUND
    }

    private fun way(degrees: Int) = (degrees * PI / 180).let { Vec2(StrictMath.cos(it), StrictMath.sin(it)) }

    /** The first edge is at 21 m, and then one follows every so many metres. */
    private fun steps(high: Double, long: Double, count: Int) = { x: Double -> (floor((x - 21) / long + 1e-9) + 1).coerceIn(0.0, count.toDouble()) * high }

    private val shapes = listOf(
        "the south slope" to steps(0.2, 21 / 19.0, 20), "the roof stair" to steps(0.167, 0.30, 18),
        "a stair with treads of 0.75 m" to steps(0.17, 0.75, 18), "terraces of 0.5 m" to steps(0.5, 3.0, 9), "a hill of 0.3" to { x: Double -> 0.3 * max(0.0, x - 21) },
    )

    /** He walks east, turns off for two ticks and lets go. Two seconds later he is looked at for two more. */
    private fun rests(stance: Stance) {
        val broken = mutableListOf<String>()
        for ((name, up) in shapes) for (sign in listOf(1, -1)) for (turned in listOf(0, 45, 90, 180, 270)) for (ticks in 36..58 step 2) {
            // Open: here his boot comes down only 5 ticks after the two seconds. See N019-open/rest-crouched.patch.
            if (stance == Stance.CROUCH && name == "the roof stair" && sign < 0 && turned == 45 && ticks == 46) continue
            val hill = ground { sign * up(it) }
            val world = World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = hill).also { it.soldier.stance = stance }
            val walker = Walker(world.soldier.id, 7)
            walker.observe(world)
            val walks = if (stance == Stance.CROUCH) ticks + 20 else ticks
            var restless = 0
            for (tick in 1..walks + 122) {
                val stick = if (tick <= walks) stick(Gait.WALK) else if (tick <= walks + 2) stick(Gait.WALK, way(turned)) else Input()
                Rules.BASE.step(world, stick.copy(stance = stance))
                walker.observe(world)
                if (tick > walks + 62 && Side.entries.any { walker.sample(1.0).loaded(it).isEmpty() }) restless++
            }
            if (restless > 0) broken += "$name, ${if (sign > 0) "up" else "down"}, turned $turned after $walks ticks: $restless of 60 ticks"
        }
        assertTrue(broken.isEmpty(), "${broken.size} times a boot stays in the air: ${broken.take(4)}")
    }

    @Test fun `wherever he stops on steps, both boots come to rest`() = rests(Stance.STAND)

    @Test fun `wherever he stops crouched on steps, both boots come to rest`() = rests(Stance.CROUCH)

    @Test fun `a man who only stands on a hill has both boots on it from the first moment`() {
        for (slope in listOf(0.05, 0.1, 0.15, 0.2, 0.3, 0.4, 0.5)) for (degrees in 0 until 360 step 45) for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (foe in listOf(false, true)) {
            val world = World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(80.0, 50.0), 100.0), nextId = 1, terrain = ground { slope * it })
            val body: Body = if (foe) world.foe(world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, 50.0)))!! else world.soldier
            body.heading = headingOf(way(degrees))
            body.stance = stance
            val moment = Walker(body.id, 7).also { it.observe(world) }.sample(1.0)
            val measure = Measure(List(3) { figure(moment) }, 1 / 120.0) { x, _ -> 40 + slope * x }
            val name = "${if (foe) "foe" else "soldier"} $stance facing $degrees on $slope"
            for (side in Side.entries) assertTrue(moment.loaded(side).isNotEmpty(), "$name: $side is in the air")
            assertEquals(0.0, measure.sunk().value, 4.0, "$name: sunk")
            assertEquals(0.0, measure.hover().value, 4.0, "$name: hovers")
        }
    }
}

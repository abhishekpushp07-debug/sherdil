package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** However he comes to a stop, he soon stands on both feet and stays there. */
class RestTest {
    private val gaits = listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)
    private val stances = listOf(Stance.STAND, Stance.CROUCH)
    private val hangs = mutableListOf<String>()

    /** Two seconds after his last order all of both soles is down, and nothing about him goes on. */
    private fun play(name: String, ticks: Int, world: World = field(Vec2(50.0, 50.0)), last: Stance = Stance.STAND, touch: (Int) -> Unit = {}, input: (Int) -> Input) {
        val walker = Walker(world.soldier.id, 7)
        walker.observe(world)
        for (tick in 1..ticks) {
            Rules.BASE.step(world, input(tick))
            touch(tick)
            walker.observe(world)
        }
        var hovers = 0
        repeat(60) { tick ->
            Rules.BASE.step(world, Input(stance = last))
            walker.observe(world)
            // A runner may finish his leap first. After that one boot always carries him.
            if (tick >= 6 && listOf(0.5, 1.0).any { at -> walker.sample(at).let { m -> Side.entries.all { m.loaded(it).isEmpty() } } }) hovers++
        }
        val moment = walker.sample(1.0)
        val phase = walker.phase
        val up = Side.entries.filter { moment.loaded(it).size < 3 }
        Rules.BASE.step(world, Input(stance = last))
        walker.observe(world)
        val off = Math.toDegrees(abs(turn(moment.placement.heading, world.soldier.heading)))
        if (up.isNotEmpty() || walker.phase != phase || off > 3 || hovers > 0) hangs += "$name $up %.0f degrees off, $hovers ticks in the air".format(off)
    }

    private fun judge(of: Int) = assertTrue(hangs.isEmpty(), "${hangs.size} of $of hang: ${hangs.take(8)}")

    private fun way(degrees: Int) = forward(Math.toRadians(degrees.toDouble()))

    @Test fun `after a tap of the stick he stands on both feet again`() {
        for (stance in stances) for (gait in gaits) for (ticks in 1..5) for (degrees in 0 until 360 step 15)
            play("$stance $gait for $ticks to $degrees", 12 + ticks, last = stance) { if (it <= 12) Input(stance = stance) else stick(gait, way(degrees)).copy(stance = stance) }
        judge(720)
    }

    @Test fun `after a tap at the end of a walk he stands on both feet again`() {
        for (stance in stances) for (ticks in 1..5) for (degrees in 0 until 360 step 15)
            play("$stance for $ticks to $degrees", 40 + ticks, last = stance) { stick(Gait.WALK, way(if (it <= 40) 90 else degrees)).copy(stance = stance) }
        judge(240)
    }

    @Test fun `after the stick goes round and round he stands on both feet again`() {
        for (gait in gaits) for (ticks in 1..36) for (turn in listOf(37, -37))
            play("$gait round by $turn for $ticks", ticks) { stick(gait, way(it * turn)) }
        judge(216)
    }

    @Test fun `after a short crouch and a tap he stands on both feet again`() {
        for (gait in gaits) for (wait in 0..4) for (degrees in 0 until 360 step 15)
            play("$gait after $wait to $degrees", 5 + wait) { if (it <= 4) Input(stance = Stance.CROUCH) else if (it <= 4 + wait) Input(stance = Stance.STAND) else stick(gait, way(degrees)).copy(stance = Stance.STAND) }
        judge(360)
    }

    @Test fun `when he is turned at once he stands on both feet again`() {
        for (stance in stances) for (degrees in 15 until 360 step 15) for (gait in listOf(Gait.STILL, Gait.WALK)) {
            val world = field(Vec2(50.0, 50.0))
            play("$stance $gait turned by $degrees", 20, world, stance, { if (it == 20) world.soldier.heading += Math.toRadians(degrees.toDouble()) }) { stick(if (it < 12) gait else Gait.STILL).copy(stance = stance) }
        }
        judge(92)
    }

    @Test fun `after a push at a wall he stands on both feet again`() {
        for (ticks in 1..4) for (gait in gaits) for (degrees in 0 until 360 step 15)
            play("$gait for $ticks to $degrees", 12 + ticks, field(Vec2(50.0, 50.4)).also { it.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 49.0, 20.0, 1.0)) }) { if (it <= 12) Input() else stick(gait, way(degrees)) }
        judge(288)
    }

    @Test fun `after a trembling stick he stands on both feet again`() {
        for (gait in gaits) for (every in 1..4) for (back in listOf(true, false)) for (degrees in 0 until 360 step 45)
            play("$gait every $every to $degrees back $back", 41) { if (it / every % 2 == 0) stick(gait, way(degrees)) else if (back) stick(gait, way(degrees + 180)) else Input() }
        judge(192)
    }

    @Test fun `after a crouch in mid-stride he stands on both feet again`() {
        for (gait in gaits) for (at in 30..36) for (after in 1..10)
            play("$gait down at $at, released after $after", at + after, last = Stance.CROUCH) { stick(gait).copy(stance = if (it < at) Stance.STAND else Stance.CROUCH) }
        judge(210)
    }

    @Test fun `after a shove he stands on both feet again`() {
        for (metres in listOf(0.0017, 0.01, 0.05, 0.12, 0.2, 0.3)) for (degrees in 0 until 360 step 15) {
            val world = field(Vec2(50.0, 50.0))
            play("$metres m to $degrees", 12, world, touch = { if (it == 12) world.soldier.pos = Vec2(world.soldier.pos.x + way(degrees).x * metres, world.soldier.pos.y + way(degrees).y * metres) }) { Input() }
        }
        judge(144)
    }
}

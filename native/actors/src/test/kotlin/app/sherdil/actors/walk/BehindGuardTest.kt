package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.solve
import app.sherdil.rules.*
import app.sherdil.rules.Shape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a man behind cover has to keep, and no other test noticed when it was taken away. */
class BehindGuardTest {
    private fun wall(kind: CoverKind = CoverKind.SANDBAG_WALL, from: Double = 40.0, to: Double = 60.0, at: Vec2 = Vec2(50.0, 50.5), foe: Double? = null) = Scenario(
        "wall", Size(100.0, 100.0), at, cover = listOf(ScenarioCover(kind, Shape.Box(from, 49.4, to - from, 0.6))),
        foes = listOfNotNull(foe?.let { ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(it, 30.0)) }),
    ).world(seed = 7)

    private fun edge() = wall(CoverKind.STONE_WALL_HIGH, 46.0, 50.3, foe = 50.6)

    private class Seen(val tick: Int, val guard: Guard, val at: Double)

    private fun lower(world: World, ticks: Int, input: (Int) -> Input): List<Seen> {
        val lowering = Lowering().also { it.observe(world.soldier) }
        return (1..ticks).map {
            Rules.BASE.step(world, input(it))
            lowering.observe(world.soldier)
            Seen(it, world.soldier.guard, lowering.at)
        }
    }

    private fun List<Seen>.lastHidden() = zipWithNext().first { (a, b) -> a.guard == Guard.DUCKED && b.guard == Guard.PEEKING }.first.at

    @Test
    fun `Lowering · however he taps the button he neither sinks below the tuck nor comes over the edge while he is protected`() {
        for (side in listOf(false, true)) for (hold in 1..12) for (release in 1..9) {
            val seen = lower(if (side) edge() else wall(), 60) { Input(aad = it % (hold + release) in 1..hold, holdFire = true) }
            var hidden = false
            for (now in seen) {
                hidden = now.guard == Guard.DUCKED && (hidden || now.at >= 1.45)
                assertTrue(now.at <= 2.0 && (!hidden || now.at >= 1.45), "Side $side, hold $hold, release $release, tick ${now.tick}: ${now.at}")
            }
        }
    }

    @Test
    fun `Lowering · beside high cover he is on his way up exactly when the rules show him`() {
        assertEquals(1.45, lower(edge(), 50) { Input(aad = it <= 20, holdFire = true) }.lastHidden(), 1e-9)
    }

    @Test
    fun `Lowering · he answers the button on the first tick and never waits on his way up`() {
        for (side in listOf(false, true)) {
            val seen = lower(if (side) edge() else wall(), 40) { Input(aad = it <= 20, holdFire = true) }
            val way = seen.drop(19).takeWhile { it.guard == Guard.DUCKED }.map { it.at }
            for ((before, now) in way.zipWithNext()) assertTrue(now <= before - if (side) 1e-3 else 0.019, "Side $side: $way")
        }
    }

    @Test
    fun `Lowering · somebody else leaves him in his stance, and in the tuck only if the rules protect him`() {
        val world = wall()
        repeat(20) { Rules.BASE.step(world, Input(aad = true, stance = Stance.CROUCH)) }
        assertEquals(Guard.DUCKED, world.soldier.guard)
        assertEquals(2.0, Lowering().also { it.leftAt(world.soldier) }.at)
        world.soldier.shelter = null
        for ((stance, low) in listOf(Stance.STAND to 0.0, Stance.CROUCH to 1.0)) {
            world.soldier.stance = stance
            assertEquals(low, Lowering().also { it.leftAt(world.soldier) }.at)
        }
    }

    @Test
    fun `Lowering · he stays under the edge although he came from nearer or slides a little away`() {
        val from = wall(at = Vec2(50.0, 50.4))
        val seen = lower(from, 70) { (if (it < 5) stick(Gait.WALK, Vec2(0.0, 1.0)) else Input()).copy(aad = it in 14..40) }
        assertTrue(from.soldier.pos.y > 50.5, "${from.soldier.pos}")
        assertEquals(1.85, seen.lastHidden(), 1e-9)
        // He goes on along the wall, but not quite along it.
        val slides = lower(wall(), 60) { (if (it > 12) stick(Gait.WALK, forward(95 * PI / 180)) else Input()).copy(aad = it <= 30) }
        assertEquals(1.85, slides.lastHidden(), 1e-9)
    }

    @Test
    fun `Lowering · a man first seen in the middle of a peek is hidden until the rules show him`() {
        val world = wall()
        repeat(20) { Rules.BASE.step(world, Input(aad = true)) }
        Rules.BASE.step(world, Input())
        for (late in 0..3) {
            val copy = wall()
            repeat(20) { Rules.BASE.step(copy, Input(aad = true)) }
            repeat(1 + late) { Rules.BASE.step(copy, Input()) }
            val lowering = Lowering().also { it.observe(copy.soldier) }
            while (copy.soldier.guard == Guard.DUCKED) {
                assertTrue(lowering.at >= 1.849, "Seen after $late ticks: ${lowering.at}")
                Rules.BASE.step(copy, Input())
                lowering.observe(copy.soldier)
            }
        }
    }

    /** The feet behind cover alone, so that a test sees whether they hold him. */
    private fun play(world: World, ticks: Int, input: (Int) -> Input, each: (Int, Behind, Walker) -> Unit) {
        val own = Behind()
        val walker = Walker(world.soldier.id, 7) { own }.also { it.observe(world) }
        for (tick in 1..ticks) {
            Rules.BASE.step(world, input(tick))
            walker.observe(world)
            each(tick, own, walker)
        }
    }

    private fun Moment.solved() = solve(pose, placement)

    @Test
    fun `Cover · on every step along the wall his boot clears the ground`() {
        for (way in listOf(-0.5, 0.5)) {
            val low = mutableMapOf<Side, Double>()
            val lifts = mutableListOf<Double>()
            play(wall(from = 30.0, to = 70.0), 80, { Input(aad = true, mx = if (it > 10) way else 0.0) }) { tick, _, walker ->
                if (tick > 20) for (part in 1..4) for (side in Side.entries) {
                    val moment = walker.sample(part / 4.0)
                    val toe = moment.solved().let { it[if (side == Side.LEFT) Bone.TOE_L else Bone.TOE_R].at.y }
                    if (moment.loaded(side).isEmpty()) low[side] = maxOf(low[side] ?: 0.0, toe) else low.remove(side)?.let { lifts += it - toe }
                }
            }
            assertTrue(lifts.size >= 8 && lifts.min() > 0.02, "$way: $lifts")
        }
    }

    @Test
    fun `Peek · round the edge he leans out with his trunk`() {
        for (right in listOf(true, false)) {
            val side = if (right) 1.0 else -1.0
            var lean = 0.0
            play(if (right) edge() else wall(CoverKind.STONE_WALL_HIGH, 49.7, 54.0, foe = 49.4), 60, { Input(aad = it <= 20, holdFire = true) }) { _, _, walker ->
                val man = walker.sample(1.0).solved()
                val way = man[Bone.CHEST].at - man[Bone.PELVIS].at
                lean = Math.toDegrees(StrictMath.atan2(way.x * side, way.y))
            }
            assertTrue(lean in 6.0..14.0, "Right $right: $lean")
        }
    }

    @Test
    fun `Cover · who goes to the ground or rolls while he gets up is no longer held on his feet`() {
        for (name in listOf("Prone", "Rolls")) {
            var seen = 0
            for (at in 21..30) {
                val world = wall()
                var mine = false
                play(world, 45, {
                    val go = if (it > 20) stick(if (name == "Prone") Gait.WALK else Gait.RUN, Vec2(0.0, 1.0)) else Input()
                    go.copy(aad = it <= 20, roll = name == "Rolls" && it == at, stance = if (name == "Prone" && it >= at) Stance.PRONE else null)
                }) { tick, own, _ ->
                    val soldier = world.soldier
                    val gone = soldier.change?.to == Stance.PRONE || soldier.stance == Stance.PRONE || soldier.action is Action.Roll
                    if (gone && soldier.shelter == null) {
                        if (mine) seen++
                        assertTrue(!own.owns, "$name at $at, tick $tick: ${soldier.action} ${soldier.change}")
                    }
                    mine = own.owns
                }
            }
            assertTrue(seen > 0, "$name never happens while he is held")
        }
    }

    @Test
    fun `Cover · the boot that carries him keeps its place`() {
        fun miss(name: String, world: World, input: (Int) -> Input) = play(world, 50, input) { tick, own, walker ->
            if (own.owns) for (part in 1..4) walker.sample(part / 4.0).miss.let { assertTrue(it < 0.008, "$name, tick $tick.$part: $it m") }
        }
        // With his back to the wall, or walking in from the west, he still misses by more. That is a fault of its own.
        for (facing in -75..75 step 15) miss("Facing $facing", wall().also { it.soldier.heading = facing * PI / 180 }) { Input(aad = it >= 10) }
        for (at in 12..18) miss("Walks in, ducks at $at", wall(at = Vec2(50.0 + 2.2 * (at - 1) / 30, 50.5)).also { it.soldier.heading = -PI / 2 }) { Input(mx = -0.5, aad = it >= at) }
        for (way in listOf(-0.5, 0.5)) for (ticks in 1..12) miss("Goes $way for $ticks", wall()) { Input(aad = true, mx = if (it in 14 until 14 + ticks) way else 0.0) }
    }

    @Test
    fun `Cover · his hips never spin faster than his feet can follow`() {
        for (facing in listOf(120, 150, 180, 210, 240)) {
            var old: Double? = null
            var most = 0.0
            play(wall().also { it.soldier.heading = facing * PI / 180 }, 40, { Input(aad = it > 5) }) { _, own, walker ->
                val now = walker.sample(1.0).placement.heading
                if (own.owns) old?.let { most = maxOf(most, abs(turn(it, now))) }
                old = now
            }
            assertTrue(most <= 0.5 + 1e-9, "$facing: $most")
        }
    }

    @Test
    fun `Cover · his trunk goes on where the walk left it when he ducks`() {
        for (gait in listOf(Gait.RUN, Gait.SPRINT)) for (way in listOf(1.0, -1.0)) for (at in 14..26) {
            var old: Pair<Vec3, Vec3>? = null
            var was = Vec2(0.0, 0.0)
            val world = wall(from = 30.0, to = 70.0, at = Vec2(50.0 - way * (at - 1) * 0.15, 50.5))
            play(world, at + 2, { (if (it < at) stick(gait, Vec2(way, 0.0)) else Input()).copy(aad = it >= at) }) { tick, _, walker ->
                val man = walker.sample(1.0).solved()
                val now = man[Bone.PELVIS].at to man[Bone.CHEST].at
                val step = Vec3(world.soldier.pos.x - was.x, 0.0, world.soldier.pos.y - was.y)
                if (tick >= at) old?.let { (hips, chest) ->
                    val hip = (now.first - hips - step).let { Vec3(it.x, 0.0, it.z).length }
                    val trunk = (now.second - chest - step).let { Vec3(it.x, 0.0, it.z).length }
                    assertTrue(hip < (if (tick == at) 0.02 else 0.10) && trunk < 0.05, "$gait $way, ducks at $at, tick $tick: his hips jump by $hip m and his chest by $trunk m")
                }
                old = now
                was = world.soldier.pos
            }
        }
    }

    private fun Solved.faces(bone: Bone) = (this[bone].turn * Vec3(0.0, 0.0, -1.0)).let { StrictMath.atan2(it.x, -it.z) }

    @Test
    fun `Cover · chest and head turn on from where the walk left them when he ducks`() {
        for (way in listOf(1.0, -1.0)) for (gait in listOf(Gait.WALK, Gait.RUN)) for (at in 14..26) {
            var old: Pair<Double, Double>? = null
            var most = 0.0 to 0.0
            val world = wall(from = 30.0, to = 70.0, at = Vec2(50.0 - way * (at - 1) * 0.12, 50.5)).also { it.soldier.heading = way * PI / 2 }
            play(world, at + 20, { (if (it < at) stick(gait, Vec2(way, 0.0)) else Input()).copy(aad = it >= at) }) { tick, _, walker ->
                val man = walker.sample(1.0).solved()
                val now = man.faces(Bone.CHEST) to man.faces(Bone.HEAD)
                if (tick >= at) old?.let { most = maxOf(most.first, abs(turn(it.first, now.first))) to maxOf(most.second, abs(turn(it.second, now.second))) }
                old = now
            }
            assertTrue(most.first < 0.34 && most.second < 0.40, "$gait $way, ducks at $at: $most radians in one tick")
        }
    }

    @Test
    fun `Cover · along the wall his chest turns a little into his way and swings against his hips`() {
        for (way in listOf(-0.5, 0.5)) {
            val chest = mutableListOf<Double>(); val head = mutableListOf<Double>()
            play(wall(from = 30.0, to = 70.0), 80, { Input(aad = true, mx = if (it > 10) way else 0.0) }) { tick, _, walker ->
                if (tick > 30) walker.sample(1.0).solved().let { chest += Math.toDegrees(it.faces(Bone.CHEST)) * way * 2; head += Math.toDegrees(it.faces(Bone.HEAD)) * way * 2 }
            }
            assertTrue(chest.min() > 12 && chest.max() < 24 && chest.max() - chest.min() > 4, "$way: his chest turns from ${chest.min()} to ${chest.max()} degrees")
            assertTrue(head.average() in 7.0..12.0, "$way: his head turns by ${head.average()} degrees")
        }
    }

    @Test
    fun `Cover · every boot that lands behind cover is heard`() {
        val world = wall(from = 30.0, to = 70.0)
        var lands = 0; var heard = 0
        var was = Side.entries.associateWith { true }
        play(world, 80, { Input(aad = true, mx = if (it > 10) 0.5 else 0.0) }) { tick, own, walker ->
            val now = Side.entries.associateWith { walker.sample(1.0).loaded(it).isNotEmpty() }
            if (tick > 8) { lands += Side.entries.count { now.getValue(it) && !was.getValue(it) }; heard += walker.contacts.size }
            was = now
        }
        assertTrue(lands > 5 && heard == lands, "$heard of $lands")
    }

    @Test
    fun `Cover · he is let go once he has risen, faces his way and has both boots down`() {
        var most = 0.0
        for (way in listOf(90, 135, 180, 225, 270)) for (after in 0..6) {
            val world = wall()
            var mine = false
            play(world, 60, { (if (it >= 20 + after) stick(Gait.WALK, forward(way * PI / 180)) else Input()).copy(aad = it < 20) }) { tick, own, _ ->
                if (mine && !own.owns) {
                    val left = own.handover
                    val off = abs(turn(left.heading, world.soldier.heading))
                    val at = "To $way after $after, tick $tick"
                    assertTrue(left.left.planted && left.right.planted, "$at: a boot is in the air")
                    assertTrue(left.hips.y in 0.75..0.93 && off <= 0.70 + 1e-9, "$at: hips at ${left.hips.y} m and $off radians off his way")
                    most = maxOf(most, off)
                }
                mine = own.owns
            }
        }
        assertTrue(most > 0.4, "He is held until he faces his way: $most")
    }

    @Test
    fun `Cover · his shoulders breathe while he waits`() {
        val heights = mutableListOf<Double>()
        play(wall(), 190, { Input(aad = true) }) { tick, _, walker -> if (tick > 40) heights += walker.sample(1.0).solved()[Bone.FOREARM_R].at.y }
        // His back is nearly flat there, so most of a breath goes forward and not up.
        assertTrue(heights.max() - heights.min() > 0.002, "They move by ${heights.max() - heights.min()} m")
    }
}

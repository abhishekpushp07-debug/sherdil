package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.solve
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.minus
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** His feet behind cover. */
class BehindTest {
    private fun wall(kind: CoverKind, from: Double, to: Double, foe: Vec2? = null) = Scenario(
        "wall", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOf(ScenarioCover(kind, Shape.Box(from, 49.4, to - from, 0.6))),
        foes = listOfNotNull(foe?.let { ScenarioFoe(9, FoeKind.PEHREDAR, it) }),
    ).world(7)

    private val all = mutableListOf<String>()

    @kotlin.test.AfterTest fun `nothing was wrong`() = assertTrue(all.isEmpty(), "${all.size} faults:\n" + (all.groupBy { it.substringAfter(": ").replace(Regex("-?[0-9.E-]+ m"), "") }.map { (kind, list) -> "${list.size} x $kind, as ${list.first()}, ${list.last()}" }).joinToString("\n"))

    private fun check(name: String, world: World, ticks: Int = 90, input: (Int) -> Input) {
        val walker = Walker(world.soldier.id).also { it.observe(world) }
        var old: Map<Joint, P3>? = null
        var worst = 0.0
        var ducked = 0
        val low = world.cover.single().kind == CoverKind.SANDBAG_WALL
        val faults = mutableListOf<String>()
        for (tick in 1..ticks) {
            Rules.BASE.step(world, input(tick))
            // Who ducks is protected at once, and his head follows within the five ticks of a duck.
            ducked = if (world.soldier.guard == Guard.DUCKED && world.soldier.shelter?.ticks == 0) ducked + 1 else 0
            walker.observe(world)
            if (world.soldier.shelter == null) { old = null; continue }
            for (part in 1..4) {
                val moment = walker.sample(part / 4.0)
                val at = "$name, tick $tick.$part"
                worst = maxOf(worst, moment.miss)
                if (moment.miss > 0.008) faults += "$at: a loaded boot misses its place by ${moment.miss} m"
                if (Side.entries.all { moment.loaded(it).isEmpty() }) faults += "$at: no boot carries him"
                val skeleton = solve(moment.pose, moment.placement)
                fun place(side: Side) = skeleton[if (side == Side.LEFT) app.sherdil.actors.rig.Bone.FOOT_L else app.sherdil.actors.rig.Bone.FOOT_R].at
                val apart = place(Side.RIGHT) - place(Side.LEFT)
                val across = Vec2(apart.x, apart.z) dot right(moment.placement.heading)
                if (across < 0.03) faults += "$at: his feet cross, $across m apart"
                val crown = if (low && ducked > 5) helmetTop(skeleton) else 0.0
                if (crown > 1.0) faults += "$at: his helmet is at $crown m"
            }
            val joints = figure(walker.sample(1.0)).joints
            old?.let { before -> for ((joint, place) in joints) (place - before.getValue(joint)).length.let { if (it > if (joint in TRUNK) 0.26 else 0.42) faults += "$name, tick $tick: his $joint moves $it m in one tick" } }
            old = joints
        }
        println("    $name: boots miss by ${"%.1f".format(worst * 1000)} mm")
        all += faults
    }

    @Test fun `Cover · along the wall one boot always carries him and his feet never cross`() {
        for (way in listOf(-1.0, -0.5, 0.5, 1.0)) for (first in 7..12)
            check("Along $way from $first", wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)) { Input(aad = true, mx = if (it in first until first + 25) way else 0.0) }
        check("To and fro", wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)) { Input(aad = true, mx = if (it < 8) 0.0 else if (it / 6 % 2 == 0) 0.8 else -0.8) }
    }

    @Test fun `Peek · round either edge he steps out and back on a boot that carries him`() {
        for ((name, from, to, foe) in listOf(Edge("Right", 46.0, 50.3, 50.6), Edge("Left", 49.7, 54.0, 49.4))) for (up in 8..12) for (long in listOf(3, 7, 20))
            check("$name after $up for $long", wall(CoverKind.STONE_WALL_HIGH, from, to, Vec2(foe, 30.0))) { Input(aad = it <= up || it > up + long, holdFire = true) }
    }

    @Test fun `Peek · over a low wall he rises and drops on boots that stay`() {
        for (long in listOf(2, 5, 12)) check("Over for $long", wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)) { Input(aad = it <= 10 || it > 10 + long) }
    }

    @Test fun `Cover · he leaves it on boots that carry him and never spins in the air`() {
        for (degrees in 0 until 360 step 45) for (push in listOf(0.5, 0.9)) for (leave in 14..19) {
            val name = "Leaves at $leave to $degrees with $push"
            val world = wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            val way = app.sherdil.rules.forward(Math.toRadians(degrees.toDouble())) * push
            var old: Double? = null
            var aloft = 0
            for (tick in 1..leave + 25) {
                Rules.BASE.step(world, if (tick < leave) Input(aad = true) else Input(mx = way.x, my = way.y))
                walker.observe(world)
                for (part in 1..4) {
                    val moment = walker.sample(part / 4.0)
                    val at = "$name, tick $tick.$part"
                    aloft = if (Side.entries.all { moment.loaded(it).isEmpty() }) aloft + 1 else 0
                    // A runner may fly once he is up and away.
                    if (tick >= leave && aloft > 1 && (push < 0.7 || tick < leave + 11)) all += "$at: no boot carries him"
                    if (moment.miss > 0.008) all += "$at: a loaded boot misses its place by ${moment.miss} m"
                    val hips = moment.placement.heading
                    old?.let { if (abs(app.sherdil.rules.turn(it, hips)) > Math.toRadians(9.0)) all += "$at: his hips spin by ${Math.toDegrees(abs(app.sherdil.rules.turn(it, hips)))} m a quarter tick" }
                    old = hips
                    val low = figure(moment).joints.filterKeys { "TOE" in it.name || "HEEL" in it.name || "BALL" in it.name }.minOf { it.value.y }
                    if (low < -0.012) all += "$at: a boot is under the ground at $low m"
                }
            }
        }
    }

    @Test fun `Cover · his knees stay up whenever he sets off along the wall`() {
        for (way in listOf(-0.5, 0.5)) for (first in 6..20) {
            val world = wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            var old: Figure? = null
            for (tick in 1..first + 14) {
                Rules.BASE.step(world, Input(aad = true, mx = if (tick >= first) way else 0.0))
                walker.observe(world)
                val now = figure(walker.sample(1.0))
                if (tick > 6) for (knee in listOf(Joint.LEFT_KNEE, Joint.RIGHT_KNEE)) {
                    val at = "Sets off $way at $first, tick $tick"
                    if (now[knee].y < 0.31) all += "$at: a knee is at ${now[knee].y} m"
                    val far = (now[knee] - old!![knee]).length
                    if (far > 0.18) all += "$at: a knee moves $far m in one tick"
                }
                old = now
            }
        }
    }

    @Test fun `Cover · along the wall he walks low with calm feet and calm knees`() {
        for (way in listOf(-1.0, 1.0)) {
            val world = wall(CoverKind.SANDBAG_WALL, 30.0, 70.0)
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            val name = "Way $way"
            val seen = (1..90).map { tick ->
                Rules.BASE.step(world, Input(aad = true, mx = if (tick >= 12) way else 0.0))
                walker.observe(world)
                val moment = walker.sample(1.0)
                Triple(figure(moment) to helmetTop(solve(moment.pose, moment.placement)), Side.entries.map { moment.loaded(it).isNotEmpty() }, app.sherdil.rules.turn(world.soldier.heading, moment.placement.heading))
            }.drop(30)
            val falls = seen.zipWithNext().sumOf { (a, b) -> (0..1).count { !a.second[it] && b.second[it] } }
            // Two seconds. A quick low walk has about five footfalls in one.
            assertTrue(falls in 8..12, "$name: $falls footfalls in two seconds")
            val knees = seen.zipWithNext().maxOf { (a, b) -> listOf(Joint.LEFT_KNEE, Joint.RIGHT_KNEE).maxOf { (b.first.first[it] - a.first.first[it]).length } }
            assertTrue(knees < 0.12, "$name: a knee moves $knees m in one tick")
            val crowns = seen.map { it.first.second }
            assertTrue(crowns.max() < 1.0 && crowns.max() - crowns.min() > 0.012, "$name: his helmet goes from ${crowns.min()} to ${crowns.max()} m")
            assertTrue(seen.all { Math.toDegrees(it.third) * way in 45.0..62.0 }, "$name: his hips do not face the way he goes")
            println("    heads $name: $falls falls, knees $knees, helmet ${crowns.min()} to ${crowns.max()}")
        }
    }

    @Test fun `Cover · he looks at the wall or where he goes, never away from both`() {
        val drives = mapOf<String, (Int) -> Double>(
            "Off and stop, right" to { if (it in 12..38) 1.0 else 0.0 }, "Off and stop, left" to { if (it in 12..40) -1.0 else 0.0 },
            "Right then left" to { if (it < 12) 0.0 else if (it < 30) 1.0 else if (it < 50) -1.0 else 0.0 }, "Left then right" to { if (it < 12) 0.0 else if (it < 30) -1.0 else if (it < 50) 1.0 else 0.0 },
        )
        for ((name, drive) in drives) {
            val world = wall(CoverKind.SANDBAG_WALL, 30.0, 70.0)
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            for (tick in 1..70) {
                Rules.BASE.step(world, Input(aad = true, mx = drive(tick)))
                walker.observe(world)
                val moment = walker.sample(1.0)
                val skeleton = solve(moment.pose, moment.placement)
                val face = skeleton[app.sherdil.actors.rig.Bone.HEAD].turn * app.sherdil.actors.rig.Vec3(0.0, 0.0, -1.0)
                val off = Math.toDegrees(app.sherdil.rules.turn(world.soldier.heading, StrictMath.atan2(face.x, -face.z)))
                if (tick > 8) {
                    if (abs(off) > 15) all += "$name, tick $tick: he looks away from the wall by $off m"
                    // For three ticks after a turn he may still look the old way.
                    val way = drive(tick)
                    if (way != 0.0 && (1..5).all { drive(tick - it) == way } && off * way < -3) all += "$name, tick $tick: he looks back by $off m"
                }
            }
        }
    }

    @Test fun `Cover · a boot in the air does not fly back when he stops`() {
        for (way in listOf(-1.0, 1.0)) for (stop in 30..42) {
            val world = wall(CoverKind.SANDBAG_WALL, 30.0, 70.0)
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            var old: Figure? = null
            var most = 0.0
            for (tick in 1..stop + 12) {
                Rules.BASE.step(world, Input(aad = true, mx = if (tick in 12 until stop) way else 0.0))
                walker.observe(world)
                val now = figure(walker.sample(1.0))
                if (tick >= stop) for (ankle in listOf(Joint.LEFT_ANKLE, Joint.RIGHT_ANKLE)) most = maxOf(most, -(now[ankle].x - old!![ankle].x) * way)
                old = now
            }
            println("    heads back $way $stop: %.3f".format(most))
            if (most > 0.12) all += "Way $way, stops at $stop: a boot flies back by $most m"
        }
    }

    @Test fun `Cover · his back takes the end of the drop`() {
        val world = wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)
        val walker = Walker(world.soldier.id).also { it.observe(world) }
        val heads = (1..25).map {
            Rules.BASE.step(world, Input(aad = true))
            walker.observe(world)
            figure(walker.sample(1.0))[Joint.HEAD].y
        }
        println("    heads " + heads.joinToString(" ") { "%.3f".format(it) })
        // He is hidden on tick 5 and sinks a little further, more slowly in every tick.
        assertTrue(heads[4] < 0.83 && heads[4] - heads.last() in 0.03..0.08, "$heads")
        for (tick in 5..14) assertTrue(heads[tick] <= heads[tick - 1] + 1e-3, "$heads")
        assertTrue(heads[4] - heads[5] > 0.007, "He stops dead: $heads")
    }

    @Test fun `Cover · on a roof he does all of it as on the ground, only higher`() {
        fun take(up: Double): List<Figure> {
            val world = wall(CoverKind.SANDBAG_WALL, 40.0, 60.0)
            val walker = Walker(world.soldier.id)
            // The rules give no cover on a roof yet, so they see him on the ground and only the picture sees him up there.
            fun observe() { world.soldier.raised = up; walker.observe(world); world.soldier.raised = 0.0 }
            observe()
            var behind = 0
            return (1..70).map { tick ->
                Rules.BASE.step(world, Input(aad = tick !in 25..35, mx = if (tick in 45..60) 1.0 else 0.0))
                observe()
                if (world.soldier.shelter != null) behind++
                figure(walker.sample(1.0))
            }.also { assertTrue(behind > 50, "Only $behind ticks behind cover") }
        }
        for ((low, high) in take(0.0).zip(take(3.0))) for (joint in Joint.entries) {
            val off = high[joint] - low[joint]
            assertTrue(abs(off.x) + abs(off.y - 3.0) + abs(off.z) < 1e-6, "$joint is off by $off")
        }
    }

    private data class Edge(val name: String, val from: Double, val to: Double, val foe: Double)

    private companion object {
        /** The rules give him five ticks to duck, so his head has to come down this fast. */
        val TRUNK = listOf(Joint.PELVIS, Joint.CHEST, Joint.HEAD, Joint.CROWN, Joint.FACE)
    }
}

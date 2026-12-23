package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Helper
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.palm
import app.sherdil.actors.rig.palette
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.toeTip
import app.sherdil.actors.rig.upperArm
import app.sherdil.actors.rig.tools.HELMET
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.merged
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import app.sherdil.actors.rig.Measure as RigMeasure
import app.sherdil.actors.rig.Side as BodySide

/** The worst value found, with the frame and the part of him to look at. */
data class Fault(val value: Double, val frame: Int, val part: String) {
    override fun toString() = "%.2f at frame %d, %s".format(value, frame, part)
}

/**
 * Measures a take of a man on the rig, as [Walker.sample] draws him, [dt] seconds a frame, over a ground given as height at x and z.
 * [ticks] holds for each frame the rules' tick it was drawn from, so that a jump where two ticks meet can be told from any other.
 * Lengths are in millimetres, angles in degrees, speeds in metres per second, times in milliseconds.
 * A change between two frames is reported at the later one. Skin is always the whole dressed soldier.
 */
class StillMeasure(
    private val take: List<Moment>, private val dt: Double, private val ticks: List<Long>,
    private val ground: (Double, Double) -> Double = { _, _ -> 0.0 },
) {
    private val solved = take.map { solve(it.pose, it.placement) }
    private val points = solved.map { man -> POINTS.map { (_, at) -> at(man) } }
    /** The places that carry him in each frame. A prop says where it rests, and a boot where the skeleton has that part of its sole. */
    private val carrying = take.mapIndexed { f, it ->
        val soles = BodySide.entries.flatMap { side -> it.loaded(side).map { sole -> Part(sole, side) to sole.on(solved[f], side) } }
        (soles + it.props.map { (load, at) -> Part(load.prop, load.side) to at }).toMap()
    }
    private val palettes = take.map { palette(it.pose, it.placement) }
    private val skins by lazy { take.indices.map(::look) }

    init {
        require(take.size >= 3) { "A take needs three frames to show an acceleration" }
        require(ticks.size == take.size) { "${take.size} frames need as many ticks, not ${ticks.size}" }
        require(ticks.zipWithNext().all { (a, b) -> a <= b }) { "The ticks run backwards" }
        // A broken number would win no comparison and so would pass every check.
        for (f in take.indices) {
            for ((i, at) in points[f].withIndex()) require(at.length.isFinite()) { "${POINTS[i].first} is nowhere at frame $f" }
            for ((load, at) in carrying[f]) require(at.length.isFinite()) { "The load on ${load.label} is nowhere at frame $f" }
        }
    }

    // Contact

    /** The furthest apart one load's place has been from itself while it carried. A back may roll, see [contactSpeed]. */
    fun slide() = overLoads({ it.what != Prop.BACK }) { f, load ->
        val at = place(f, load)
        carried(f, load).maxOf { (at - place(it, load)).length * 1000 }
    }

    /**
     * How fast the cloth that touches the ground moves along it. Rolling gives next to nothing, dragging gives the speed of the drag.
     * Unlike [slide] this looks at the skin, so a place that stays while the body slips over it is found too.
     */
    fun contactSpeed(vararg parts: Enum<*> = arrayOf(Prop.BACK)) = overLoads({ it.what in parts }) { f, load ->
        if (f == 0 || load !in carrying[f - 1]) return@overLoads 0.0
        val skin = skins[f].loads.getValue(load).nearest
        val moved = skin(palettes[f], skin) - skin(palettes[f - 1], skin)
        hypot(moved.x, moved.z) / dt
    }

    /** From the place of a load to the nearest skin of the part it names. For a boot the skeleton gives the place, so there it only says that boot and bones agree. */
    fun offPart() = overLoads { f, load -> skins[f].loads.getValue(load).away * 1000 }

    /** The room under the lowest skin of a part that is said to carry. */
    fun hover() = overLoads { f, load -> max(0.0, skins[f].loads.getValue(load).clear) * 1000 }

    /** The place of a prop that is not on the ground itself, above or below. A boot may lie on its upper, so [hover] and [sunk] judge its skin. */
    fun offGround() = overLoads({ it.what is Prop }) { f, load -> place(f, load).let { abs(it.y - ground(it.x, it.z)) * 1000 } }

    /** The deepest skin below ground, and the joint it hangs on most. */
    fun sunk() = skins.withIndex().map { (f, it) -> Fault(max(0.0, -it.lowest) * 1000, f, jointName(SKIN.owner[it.lowestAt])) }.worst()

    /** How high the lowest skin of a boot is above the ground in the last frame. */
    fun lowestBoot(side: BodySide): Double {
        val skin = SKIN.posed(palettes.last())
        return (0 until SKIN.vertices).filter { v -> boneOf(SKIN.owner[v]).let { it == foot(side) || it == toe(side) } }
            .minOf { v -> skin.at(v).let { it.y - ground(it.x, it.z) } }
    }

    /** The deepest skin of the [parts] inside something solid. [depth] says how many metres a place in the world lies inside it, and less than 0 outside. */
    fun into(parts: (String) -> Boolean = { true }, depth: (Vec3) -> Double) = take.indices.map { f ->
        val skin = SKIN.posed(palettes[f])
        var worst = 0.0
        var at = 0
        for (v in 0 until SKIN.vertices) if (parts(jointName(SKIN.owner[v]))) depth(skin.at(v)).let { if (it > worst) { worst = it; at = v } }
        Fault(worst * 1000, f, if (worst > 0) jointName(SKIN.owner[at]) else "nothing")
    }.worst()

    /** How far a standing boot is from its place because a joint can go no further, by his own account. */
    fun missed() = take.withIndex().map { (f, it) -> Fault(it.miss * 1000, f, "boot") }.worst()

    // Balance

    /**
     * How far his centre of mass lies outside the loads' outline, seen from above. Each load is a patch of its real size, not a point.
     * A step or a roll goes outside for a while, a man who stays there falls. Frames without a load are left to [aloft].
     */
    fun unsupported() = take.indices.filter { carrying[it].isNotEmpty() }.map { Fault(outside(it) * 1000, it, "centre of mass") }.worst()

    /** The longest time his centre of mass was outside by more than [slack] millimetres, or nothing carried him. */
    fun tipping(slack: Double = 20.0) = longest("centre of mass") { carrying[it].isEmpty() || outside(it) * 1000 > slack }

    /** The longest time with nothing loaded. */
    fun aloft() = longest("nothing") { carrying[it].isEmpty() }

    /**
     * How far the hips had already left the old outline toward a hand, elbow, knee, seat or boot on the frame before that part took weight.
     * A man reaches first and leans after.
     */
    fun early() = (1..take.lastIndex).flatMap { f ->
        val old = carrying[f - 1]
        if (old.isEmpty()) return@flatMap emptyList()
        val hips = flat(solved[f - 1][Bone.PELVIS].at)
        val edge = nearestIn(outline(old), hips)
        (carrying[f].keys - old.keys).filter { it.what != Prop.BACK }.map {
            val way = flat(place(f, it)) - edge
            Fault(max(0.0, (hips - edge) dot way) / max(way.length, 1e-9) * 1000, f, it.label)
        }
    }.worstOr("nothing")

    // Movement

    /** Of every joint, fingertip knuckles included, and of the sockets that show how head, hands and boots turn. */
    fun speed(inWorld: Boolean = false) = overPoints(1..take.lastIndex) { f, i -> velocity(f, i, inWorld).length }

    /** Metres per second squared. A pop shows as a spike that grows as the frames get closer. */
    fun acceleration(inWorld: Boolean = false) = overPoints(2..take.lastIndex) { f, i ->
        (velocity(f, i, inWorld) - velocity(f - 1, i, inWorld)).length / dt
    }

    /**
     * The jump itself: the part of a change of step that does not shrink as smooth movement does when frames get closer.
     * About three quarters of a sudden displacement, half of the first step after a sudden change of speed, and next to nothing for smooth movement.
     * The first and last two frames have too few neighbours to be judged by themselves.
     */
    fun pop(inWorld: Boolean = false): Fault {
        require(take.size >= 5) { "A pop needs five frames" }
        fun bend(f: Int, i: Int, step: Int) = (at(f + step, i, inWorld) - at(f, i, inWorld) * 2.0 + at(f - step, i, inWorld)).length
        // Over twice the time a smooth bend is four times as large, and a jump is not.
        val worst = overPoints(2..take.size - 3) { f, i -> max(0.0, bend(f, i, 1) - bend(f, i, 2) / 4) * 1000 }
        // The bend is at a frame, but the jump is one of the two steps beside it: the one less like the step before or after.
        val i = POINTS.indexOfFirst { it.first == worst.part }
        fun odd(step: Int, like: Int) = (velocity(step, i, inWorld) - velocity(like, i, inWorld)).length
        val f = worst.frame
        return if (odd(f + 1, f + 2) >= odd(f, f - 1)) worst.copy(frame = f + 1) else worst
    }

    /**
     * The largest step into a new tick that the steps on both sides do not explain. Draw at least three frames a tick, or there is nothing to compare with.
     */
    fun seam(inWorld: Boolean = true): Fault {
        val seams = (2 until take.lastIndex).filter { ticks[it] != ticks[it - 1] && ticks[it - 1] == ticks[it - 2] && ticks[it] == ticks[it + 1] }
        check(seams.isNotEmpty()) { "No two ticks with two frames each meet in this take" }
        return overPoints(seams) { f, i ->
            val around = (velocity(f - 1, i, inWorld) + velocity(f + 1, i, inWorld)) * 0.5
            (velocity(f, i, inWorld) - around).length * dt * 1000
        }
    }

    // Body

    /** How far the joint limits would turn each bone back. */
    fun beyondLimits() = take.withIndex().flatMap { (f, it) ->
        val held = it.pose.copy().apply { clamp() }
        Bone.entries.map { bone -> Fault(it.pose[bone].degreesTo(held[bone]), f, bone.name) }
    }.worst()

    /** The head joint over the ground under it, in metres, for every frame. */
    fun headHeights() = solved.map { it[Bone.HEAD].at }.map { it.y - ground(it.x, it.z) }

    /** The highest skin of the helmet over the ground under it, in metres, for every frame. */
    fun helmetHeights() = skins.map { it.helmet }

    /** The deepest that forearm goes into trunk, thigh into trunk, or one leg into the other. The limbs are round and the trunk oval, as thick as his clothes at rest. */
    fun crossed() = solved.withIndex().flatMap { (f, man) -> CROSSINGS.map { (name, depth) -> Fault(max(0.0, depth(man)) * 1000, f, name) } }.worst()

    // Inside

    private class Touch(val away: Double, val nearest: Int, val clear: Double)
    private class Skin(val lowest: Double, val lowestAt: Int, val helmet: Double, val loads: Map<Part, Touch>)

    /** Skins one frame and keeps only what the measures ask for. */
    private fun look(f: Int): Skin {
        val skin = SKIN.posed(palettes[f])
        fun clear(v: Int) = skin[v * 3 + 1] - ground(skin[v * 3].toDouble(), skin[v * 3 + 2].toDouble())
        var lowest = Double.MAX_VALUE
        var at = 0
        var helmet = -Double.MAX_VALUE
        for (v in 0 until SKIN.vertices) {
            val height = clear(v)
            if (height < lowest) { lowest = height; at = v }
            if (v >= SKIN.helmetFrom) helmet = max(helmet, height)
        }
        return Skin(lowest, at, helmet, carrying[f].mapValues { (load, place) ->
            val part = PATCHES.getValue(load)
            fun from(v: Int) = (skin.at(v) - place).length
            Touch(RigMeasure.distance(skin, part.triangles, doubleArrayOf(place.x, place.y, place.z)), part.vertices.minBy(::from), part.vertices.minOf(::clear))
        })
    }

    private fun place(f: Int, load: Part) = carrying[f].getValue(load)

    /** This frame and the ones before it in which the load carried without a break. */
    private fun carried(f: Int, load: Part) = (f downTo 0).asSequence().takeWhile { load in carrying[it] }

    private fun outside(f: Int): Double {
        val mass = flat(centreOfMass(solved[f]))
        return (mass - nearestIn(outline(carrying[f]), mass)).length
    }

    private fun longest(part: String, holds: (Int) -> Boolean): Fault {
        var frames = 0
        return take.indices.map { f ->
            frames = if (holds(f)) frames + 1 else 0
            Fault(frames * dt * 1000, f, part)
        }.worst()
    }

    private fun at(f: Int, i: Int, inWorld: Boolean) = if (inWorld) points[f][i] else points[f][i] - points[f][Bone.PELVIS.ordinal]
    private fun velocity(f: Int, i: Int, inWorld: Boolean) = (at(f, i, inWorld) - at(f - 1, i, inWorld)) * (1 / dt)

    private fun overPoints(frames: Iterable<Int>, value: (Int, Int) -> Double) =
        frames.flatMap { f -> POINTS.indices.map { Fault(value(f, it), f, POINTS[it].first) } }.worst()

    private fun overLoads(which: (Part) -> Boolean = { true }, value: (Int, Part) -> Double): Fault {
        check(carrying.any { it.isNotEmpty() }) { "Nothing was ever loaded, so there is no contact to measure" }
        return carrying.flatMapIndexed { f, it -> it.keys.filter(which).map { Fault(value(f, it), f, it.label) } }.worstOr("no such load")
    }
}

private fun List<Fault>.worst() = maxBy { it.value }
private fun List<Fault>.worstOr(none: String) = maxByOrNull { it.value } ?: Fault(0.0, 0, none)
/** A [Sole] or a [Prop], and whose side it is on. */
private data class Part(val what: Enum<*>, val side: BodySide?) {
    val label get() = if (side == null) what.name else "${what.name} ${side.name}"
}

private fun Sole.on(man: Solved, side: BodySide) = when (this) {
    Sole.HEEL -> man[heel(side)].at
    // Under the joint that bends the toes.
    Sole.BALL -> man[toe(side)] * Vec3(0.0, -toe(side).rest.y, 0.0)
    Sole.TOE -> man[toeTip(side)].at
}

private val POINTS: List<Pair<String, (Solved) -> Vec3>> =
    Bone.entries.map { bone -> bone.name to { man: Solved -> man[bone].at } } + Socket.entries.map { it.name + " socket" to { man: Solved -> man[it].at } }

/** The whole dressed soldier as plain arrays, the helmet last. */
private object SKIN {
    private val mesh = merged(SOLDIER)
    val vertices = mesh.vertices
    val helmetFrom = vertices - HELMET.vertices
    val indices = mesh.parts.values.flatMap { it.asList() }.toIntArray()

    /** The joint that pulls each vertex most. */
    val owner = IntArray(vertices) { v -> (0..3).maxBy { mesh.weights[v * 4 + it] }.let { mesh.joints[v * 4 + it] } }

    fun posed(palette: FloatArray) = FloatArray(vertices * 3).also { out ->
        for (v in 0 until vertices) {
            val p = skin(palette, v)
            out[v * 3] = p.x.toFloat()
            out[v * 3 + 1] = p.y.toFloat()
            out[v * 3 + 2] = p.z.toFloat()
        }
    }

    fun one(palette: FloatArray, v: Int): Vec3 {
        var x = 0.0
        var y = 0.0
        var z = 0.0
        val (px, py, pz) = mesh.places.at(v)
        for (k in 0..3) {
            val w = mesh.weights[v * 4 + k]
            if (w == 0f) continue
            val m = mesh.joints[v * 4 + k] * JOINT_FLOATS
            x += w * (palette[m] * px + palette[m + 4] * py + palette[m + 8] * pz + palette[m + 12])
            y += w * (palette[m + 1] * px + palette[m + 5] * py + palette[m + 9] * pz + palette[m + 13])
            z += w * (palette[m + 2] * px + palette[m + 6] * py + palette[m + 10] * pz + palette[m + 14])
        }
        return Vec3(x, y, z)
    }

    /** Standing straight with his arms hanging, where the parts are easiest to name. */
    val rest = posed(palette(Pose()))
}

private fun skin(palette: FloatArray, vertex: Int) = SKIN.one(palette, vertex)
private fun FloatArray.at(v: Int) = Vec3(this[v * 3].toDouble(), this[v * 3 + 1].toDouble(), this[v * 3 + 2].toDouble())
private fun jointName(joint: Int) = if (joint < Bone.entries.size) Bone.entries[joint].name else Helper.entries[joint - Bone.entries.size].name
private fun boneOf(joint: Int) = if (joint < Bone.entries.size) Bone.entries[joint] else Helper.entries[joint - Bone.entries.size].at

private class Patch(val vertices: IntArray, val triangles: IntArray)

private val PARTS = (Sole.entries + Prop.entries).flatMap { what ->
    if (what == Prop.SEAT || what == Prop.BACK) listOf(Part(what, null)) else BodySide.entries.map { Part(what, it) }
}

/** The skin that each part may rest on, chosen on the man at rest. He faces -Z, and his palms face his thighs. */
private val PATCHES: Map<Part, Patch> by lazy {
    require(SKIN.owner.all { it < JOINTS })
    PARTS.associateWith { load ->
        val inside = BooleanArray(SKIN.vertices) { v -> v < SKIN.helmetFrom && load.holds(boneOf(SKIN.owner[v]), SKIN.rest.at(v)) }
        val triangles = SKIN.indices.asList().chunked(3).filter { corners -> corners.all { inside[it] } }.flatten()
        check(triangles.isNotEmpty()) { "${load.label} has no skin" }
        Patch(triangles.distinct().toIntArray(), triangles.toIntArray())
    }
}

private fun Part.holds(bone: Bone, p: Vec3): Boolean {
    if (side != null && bone.side != side) return false
    val out = p.x * (side?.sign ?: 1.0)
    return when (what) {
        // The boot behind the ankle, and the boot ahead of the ball, whose upper carries a man lying on his front.
        Sole.HEEL -> bone == foot(side!!) && p.y < 0.07 && p.z > 0.045
        Sole.TOE -> bone == toe(side!!) && p.z < -0.09
        Sole.BALL -> (bone == foot(side!!) || bone == toe(side)) && p.y < 0.05 && abs(p.z - toe(side).rest.z) < 0.04
        Prop.KNEE -> (bone == shin(side!!) || bone == thigh(side)) && p.y in 0.43..0.58 && p.z < shin(side).rest.z - 0.02
        Prop.SEAT -> (bone == Bone.PELVIS || bone == Bone.THIGH_R || bone == Bone.THIGH_L) && p.y in 0.76..1.02 && p.z > 0.04
        Prop.BACK -> (bone == Bone.WAIST || bone == Bone.SPINE || bone == Bone.CHEST || bone == Bone.CLAVICLE_R || bone == Bone.CLAVICLE_L) && p.y in 1.0..1.47 && p.z > 0.06
        // All round the joint but the crook, for the forearm rolls.
        Prop.ELBOW -> (bone == forearm(side!!) || bone == upperArm(side)) && abs(p.y - forearm(side).rest.y) < 0.075 && p.z > forearm(side).rest.z - 0.01
        Prop.PALM -> generateSequence(bone) { it.parent }.any { it == hand(side!!) } && bone.name.none { it == '3' } && p.y in 0.71..0.86 && out < 0.172
        else -> false
    }
}

/** Half the size of what each part presses on the ground. */
private val Part.pad get() = when (what) {
    Prop.KNEE, Prop.ELBOW -> 0.05
    Prop.SEAT, Prop.BACK -> 0.14
    else -> 0.045
}

/** Shares of the whole weight after Dempster and Winter, with the place of each along its segment. */
private val MASSES: List<Pair<Double, (Solved) -> Vec3>> = buildList {
    fun part(share: Double, along: Double, from: (Solved) -> Vec3, to: (Solved) -> Vec3) { add(share to { man: Solved -> mix(from(man), to(man), along) }) }
    fun joint(bone: Bone) = { man: Solved -> man[bone].at }
    fun socket(socket: Socket) = { man: Solved -> man[socket].at }
    part(0.081, 0.9, joint(Bone.NECK), socket(Socket.HEAD))
    part(0.142, 0.3, joint(Bone.PELVIS), joint(Bone.WAIST))
    part(0.139, 0.5, joint(Bone.WAIST), joint(Bone.CHEST))
    part(0.216, 0.4, joint(Bone.CHEST), joint(Bone.NECK))
    for (side in BodySide.entries) {
        part(0.028, 0.436, joint(upperArm(side)), joint(forearm(side)))
        part(0.016, 0.430, joint(forearm(side)), joint(hand(side)))
        part(0.006, 1.0, joint(hand(side)), socket(palm(side)))
        part(0.100, 0.433, joint(thigh(side)), joint(shin(side)))
        part(0.0465, 0.433, joint(shin(side)), joint(foot(side)))
        part(0.0145, 0.5, joint(foot(side)), socket(toeTip(side)))
    }
}

private fun centreOfMass(man: Solved) = MASSES.fold(Vec3.ZERO) { sum, (share, at) -> sum + at(man) * share } * (1 / MASSES.sumOf { it.first })

private data class Flat(val x: Double, val z: Double) {
    val length get() = hypot(x, z)
    operator fun plus(o: Flat) = Flat(x + o.x, z + o.z)
    operator fun minus(o: Flat) = Flat(x - o.x, z - o.z)
    operator fun times(s: Double) = Flat(x * s, z * s)
    infix fun dot(o: Flat) = x * o.x + z * o.z
    infix fun cross(o: Flat) = x * o.z - z * o.x
}

private fun flat(p: Vec3) = Flat(p.x, p.z)

/** The convex outline round every loaded patch, counter-clockwise. */
private fun outline(loads: Map<Part, Vec3>): List<Flat> {
    val all = loads.flatMap { (load, at) -> (0 until 16).map { flat(at) + Flat(cos(it * PI / 8), sin(it * PI / 8)) * load.pad } }.sortedWith(compareBy({ it.x }, { it.z }))
    fun half(points: List<Flat>) = ArrayList<Flat>().also { hull ->
        for (p in points) {
            while (hull.size > 1 && (hull.last() - hull[hull.size - 2] cross p - hull.last()) <= 0) hull.removeAt(hull.lastIndex)
            hull += p
        }
        hull.removeAt(hull.lastIndex)
    }
    return half(all) + half(all.reversed())
}

/** The point itself when it lies within the outline. */
private fun nearestIn(outline: List<Flat>, p: Flat): Flat {
    val edges = outline.indices.map { outline[it] to outline[(it + 1) % outline.size] }
    if (edges.all { (a, b) -> (b - a cross p - a) >= 0 }) return p
    return edges.map { (a, b) -> (b - a).let { a + it * (((p - a) dot it) / (it dot it)).coerceIn(0.0, 1.0) } }.minBy { (p - it).length }
}

/** A round limb between two points, drawn from [from] to [to] of the way along. */
private class Limb(val name: String, val radius: Double, private val a: (Solved) -> Vec3, private val b: (Solved) -> Vec3, private val from: Double, private val to: Double) {
    fun samples(man: Solved) = a(man).let { start -> b(man).let { end -> (0..8).map { mix(start, end, from + (to - from) * it / 8) } } }
}

/** An oval piece of the trunk that moves with [bone], measured on the man at rest. */
private class Trunk(val name: String, private val bone: Bone, private val low: Double, private val high: Double, owners: Set<Bone>) {
    private val skin = (0 until SKIN.helmetFrom).filter { boneOf(SKIN.owner[it]) in owners }.map { SKIN.rest.at(it) }.filter { it.y in low..high }
    private val wide = skin.map { abs(it.x) }.share(0.95)
    private val front = skin.map { it.z }.share(0.05)
    private val back = skin.map { it.z }.share(0.95)

    /** How far a ball of this [radius] at [p] goes into the trunk. */
    fun depth(man: Solved, p: Vec3, radius: Double): Double {
        val here = man[bone].inverse() * p + bone.rest
        val z = here.z - (front + back) / 2
        val rim = hypot(here.x / wide, z / ((back - front) / 2))
        val off = if (rim < 1e-6) -(back - front) / 2 else hypot(here.x, z) * (1 - 1 / rim)
        val past = max(0.0, max(low - here.y, here.y - high))
        return radius - if (past > 0) hypot(max(0.0, off), past) else off
    }
}

private fun List<Double>.share(part: Double) = sorted()[(lastIndex * part).toInt()]

private val CROSSINGS: List<Pair<String, (Solved) -> Double>> by lazy {
    fun joint(bone: Bone) = { man: Solved -> man[bone].at }
    /** The usual distance of the skin from the line between two joints at rest. */
    fun girth(bone: Bone, end: Vec3) = (0 until SKIN.helmetFrom).filter { boneOf(SKIN.owner[it]) == bone }.map { SKIN.rest.at(it) }.mapNotNull { p ->
        val line = end - bone.rest
        val along = ((p - bone.rest) dot line) / (line dot line)
        if (along in 0.3..0.9) (p - bone.rest - line * along).length else null
    }.share(0.5)
    val chest = Trunk("CHEST", Bone.CHEST, 1.18, 1.42, setOf(Bone.CHEST))
    val belly = Trunk("BELLY", Bone.WAIST, 0.98, 1.18, setOf(Bone.PELVIS, Bone.WAIST, Bone.SPINE))
    fun legs(side: BodySide) = listOf(
        Limb(thigh(side).name, girth(thigh(side), shin(side).rest), joint(thigh(side)), joint(shin(side)), 0.35, 1.0),
        Limb(shin(side).name, girth(shin(side), foot(side).rest), joint(shin(side)), joint(foot(side)), 0.0, 1.0),
        Limb(foot(side).name, 0.045, joint(foot(side)), { man -> man[toeTip(side)].at }, 0.0, 1.0),
    )
    buildList {
        for (side in BodySide.entries) {
            val arm = Limb(forearm(side).name, girth(forearm(side), hand(side).rest), joint(forearm(side)), joint(hand(side)), 0.2, 1.0)
            // The root of the thigh is part of the belly, so only its far half can cross it.
            val leg = Limb(thigh(side).name, girth(thigh(side), shin(side).rest), joint(thigh(side)), joint(shin(side)), 0.5, 1.0)
            for (limb in listOf(arm, leg)) for (trunk in listOf(chest, belly)) {
                add("${limb.name} through ${trunk.name}" to { man: Solved -> limb.samples(man).maxOf { trunk.depth(man, it, limb.radius) } })
            }
        }
        for (a in legs(BodySide.RIGHT)) for (b in legs(BodySide.LEFT)) add("${a.name} through ${b.name}" to { man: Solved ->
            val other = b.samples(man)
            a.radius + b.radius - a.samples(man).minOf { p -> other.minOf { q -> (p - q).length } }
        })
    }
}

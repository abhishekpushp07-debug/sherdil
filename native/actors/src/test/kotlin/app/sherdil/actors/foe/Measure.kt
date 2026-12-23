package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Helper
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.upperArm
import app.sherdil.rules.Cover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import app.sherdil.actors.rig.Measure as Mesh

/** The worst value found, with the frame and the part to look at. */
data class Worst(val value: Double, val frame: Int, val part: String) {
    override fun toString() = "%.1f at frame %d, %s".format(value, frame, part)
}

/**
 * One measure of a fall beside the most it should be. The limits are a first proposal, to be moved by what the pictures show.
 * A foot of a runner reaches 12 m/s, kicks by 9 m/s and slides by 17 mm, all on level ground, in the walk as it stands.
 */
class Finding(val name: String, val worst: Worst, val limit: Double) {
    val bad get() = worst.value > limit
    override fun toString() = "%s%s %s, limit %.0f".format(if (bad) "BAD " else "", name, worst, limit)
}

/** When knees, hips and trunk give way and when trunk and hands lie where they stay, in seconds. */
data class Order(val knees: Double, val hips: Double, val trunk: Double, val trunkRests: Double, val handsRest: Double) {
    /** What is out of order the most, and by how much. Knees and hips give way first, the trunk follows, and the hands arrive last. */
    val late get() = listOf("KNEES" to knees - trunk, "HIPS" to hips - trunk, "HANDS" to trunkRests - handsRest).maxBy { it.second }
}

private const val GUN = "GUN"
private const val MUZZLE = "MUZZLE"
private val GUN_ENDS = setOf(GUN, MUZZLE)
private val LEGS = Side.entries.flatMap { listOf(shin(it), foot(it), toe(it)) }.map { it.name }.toSet()
private const val DISPLAY = 1 / 60.0

/** Skin this close to the ground bears on it, in metres. A roll moves a point by about a millimetre within it. */
private const val TOUCH = 0.01

/** Cloth and flesh give this much, so a part that lies this close to something rests on it. */
private const val RESTS = 0.03

/** The piece of a man that a bone belongs to, named after its first bone. */
private fun pieceOf(bone: Bone): Bone = when {
    bone == Bone.WAIST -> Bone.PELVIS
    bone == Bone.SPINE || bone == Bone.CLAVICLE_R || bone == Bone.CLAVICLE_L -> Bone.CHEST
    bone == Bone.NECK -> Bone.HEAD
    bone == Bone.TOE_R || bone == Bone.TOE_L -> bone.parent!!
    bone.digit != null -> hand(bone.side!!)
    else -> bone
}

/** From the trunk outward. What lies beyond the last part that rests on something hangs in the air. */
private val CHAINS = listOf(listOf(Bone.PELVIS), listOf(Bone.CHEST), listOf(Bone.HEAD)) +
    Side.entries.flatMap { listOf(listOf(upperArm(it), forearm(it), hand(it)), listOf(thigh(it), shin(it), foot(it))) }

private fun boneOf(joint: Int) = if (joint < Bone.entries.size) Bone.entries[joint] else Helper.entries[joint - Bone.entries.size].at

/** The piece that carries most of each corner of the skin. */
private val PIECES: Array<Bone> by lazy {
    Array(BODY.vertices) { v ->
        (0..3).groupBy({ pieceOf(boneOf(BODY.joints[v * 4 + it])) }, { BODY.weights[v * 4 + it] }).maxBy { it.value.sum() }.key
    }
}

private val OF: Map<Bone, List<Int>> by lazy { PIECES.indices.groupBy { PIECES[it] } }
private val SLIPS = Side.entries.flatMap { listOf(thigh(it), foot(it)) }
private val TRUNK = listOf(Bone.PELVIS, Bone.CHEST, Bone.HEAD)

private val TRIANGLES: IntArray by lazy { BODY.parts.values.reduce(IntArray::plus) }

private val WAYS = List(8) { (it * PI / 8).let { turn -> cos(turn) to sin(turn) } }

/** Where every corner of a mesh is in the world. */
private fun Item.points() = FloatArray(mesh.places.size).also { out ->
    for (v in 0 until mesh.vertices) for (k in 0..3) {
        val weight = mesh.weights[v * 4 + k]
        if (weight == 0f) continue
        val j = mesh.joints[v * 4 + k] * JOINT_FLOATS
        for (row in 0..2) {
            out[v * 3 + row] += weight * (palette[j + row] * mesh.places[v * 3] + palette[j + 4 + row] * mesh.places[v * 3 + 1] +
                palette[j + 8 + row] * mesh.places[v * 3 + 2] + palette[j + 12 + row])
        }
    }
}

private fun FloatArray.at(v: Int) = Vec3(this[v * 3].toDouble(), this[v * 3 + 1].toDouble(), this[v * 3 + 2].toDouble())
private fun FloatArray.all() = (0 until size / 3).asSequence().map(::at)

/**
 * Measures drawn moments of one foe [dt] seconds apart, over a ground given as height at a place on the map.
 * It works on the skin that is drawn, not only on the joints. Lengths are in millimetres, angles in degrees, speeds in metres per second.
 * A change between two frames is reported at the later one, as if every frame lasted a sixtieth of a second.
 */
class Measure(
    private val take: List<FoeMoment>, private val dt: Double = DISPLAY,
    private val ground: (Vec2) -> Double = { 0.0 }, private val cover: List<Cover> = emptyList(), private val size: Size? = null,
) {
    private val men = take.map { solve(it.pose, it.placement) }
    private val skins by lazy { take.map { BODY.posed(it.pose, it.placement).points() } }
    private val guns by lazy { take.map { moment -> moment.gun?.let { gun -> blockGun(gun.weapon, gun.frame) }.orEmpty() } }
    private val gunPoints by lazy { guns.map { bars -> bars.flatMap { it.points().all().toList() } } }

    init {
        require(take.isNotEmpty()) { "There is nothing to measure" }
        // A broken number would win no comparison and so would pass every check.
        for ((f, man) in men.withIndex()) for (bone in Bone.entries) {
            require(man[bone].let { it.at.length + it.turn.vector.length + it.turn.w }.isFinite()) { "$bone is nowhere at frame $f" }
        }
        for ((f, moment) in take.withIndex()) moment.gun?.let { require((it.frame.at.length + it.frame.turn.w).isFinite()) { "The gun is nowhere at frame $f" } }
    }

    /** How far a joint is past the end of its travel. */
    fun pastLimits(): Worst = worst(take.indices) { f ->
        val held = take[f].pose.copy().apply { clamp() }
        Bone.entries.map { it.name to take[f].pose[it].degreesTo(held[it]) }
    }

    /** The deepest point of skin or gun below the ground. */
    fun sunk(frames: IntRange = take.indices): Worst = worst(frames) { f -> points(f).map { (part, p) -> part to -above(p) * 1000 } }

    /** The deepest point of skin or gun inside a piece of cover or outside the map. Without [gun] it asks only for the man. */
    fun inside(gun: Boolean = true, frames: IntRange = take.indices): Worst = worst(frames) { f ->
        points(f).filter { gun || it.first != GUN }.map { (part, p) -> part to max(outside(p), cover.maxOfOrNull { it.depth(p) } ?: 0.0) * 1000 }
    }

    /**
     * The farthest any point of skin or gun moves along the ground while it touches it. A rolling body passes,
     * because the point of it that touches stands still. A gun counts from the frame [gunFrom], when it has left his hands.
     * [parts] chooses among the pieces of him, and nothing before the first of [frames] counts.
     */
    fun slide(gunFrom: Int = take.size, frames: IntRange = take.indices, parts: (Bone) -> Boolean = { true }): Worst {
        val skin = PIECES.indices.asSequence().filter { parts(PIECES[it]) }.map { v -> PIECES[v].name to creep(frames) { f -> skins[f].at(v) } }
        val gun = if (gunFrom > take.lastIndex) emptySequence() else gunPoints[gunFrom].indices.asSequence().map { i -> GUN to creep(gunFrom..take.lastIndex) { f -> gunPoints[f][i] } }
        return (skin + gun).map { (part, far) -> Worst(far.first * 1000, far.second, part) }.maxByOrNull { it.value } ?: Worst(0.0, take.lastIndex, GUN)
    }

    /** The first frame with his hips on the ground, or the last one when they never come down. */
    fun hipsDown(): Int = take.indices.firstOrNull { f -> OF.getValue(Bone.PELVIS).minOf { above(skins[f].at(it)) } < RESTS } ?: take.lastIndex

    /** The fastest joint or end of the gun. */
    fun speed(): Worst = worst(1..take.lastIndex) { f -> marks(f).keys.intersect(marks(f - 1).keys).map { it to (velocity(f, it)).length } }

    /**
     * The largest change of speed from one frame to the next. A pop shows here even when it is small, and so does a hard stop.
     * With [legs] it asks for knees and feet, which kick much harder in any run, and without it for the rest and the [gun].
     */
    fun kick(legs: Boolean = false, gun: Boolean = true): Worst = worst(2..take.lastIndex) { f ->
        listOf(f, f - 1, f - 2).map { marks(it).keys }.reduce(Set<String>::intersect).filter { (it in LEGS) == legs && (gun || it !in GUN_ENDS) }
            .map { it to (velocity(f, it) - velocity(f - 1, it)).length * DISPLAY / dt }
    }

    /** The largest turn of a bone or the gun in one frame. */
    fun turn(): Worst = worst(1..take.lastIndex) { f -> turns(f).keys.intersect(turns(f - 1).keys).map { it to spin(f, it).length } }

    /** The largest change of turning speed from one frame to the next, in degrees per frame. */
    fun twitch(): Worst = worst(2..take.lastIndex) { f ->
        listOf(f, f - 1, f - 2).map { turns(it).keys }.reduce(Set<String>::intersect).map { it to (spin(f, it) - spin(f - 1, it)).length }
    }

    /** The farthest any point of skin or gun is from its last place, at or after this many seconds. */
    fun stirs(after: Double): Worst {
        val from = Math.ceil(after / dt - 1e-9).toInt()
        require(from < take.lastIndex) { "The take has to go on after he lies still" }
        return worst(from until take.lastIndex) { f -> stir(f) }
    }

    /** The seconds until nothing moves by more than a millimetre any more. The end of the take when it never settles. */
    fun settles(): Double = ((take.lastIndex - 1 downTo 0).firstOrNull { f -> stir(f).any { it.second > 1.0 } }?.plus(1) ?: 0) * dt

    /** How far hips, chest or head leave the ground again once they have come down on it. A roll passes, because some skin stays down. */
    fun bounces(): Worst = TRUNK.map { piece ->
        var least = Double.MAX_VALUE
        take.indices.map { f ->
            val gap = OF.getValue(piece).minOf { above(skins[f].at(it)) }
            if (least < Double.MAX_VALUE || gap < RESTS) least = min(least, gap)
            Worst(if (least < Double.MAX_VALUE) (gap - max(least, 0.0)) * 1000 else 0.0, f, piece.name)
        }.maxBy { it.value }
    }.maxBy { it.value }.let { it.copy(value = max(0.0, it.value)) }

    /** When each part gives way or comes to rest, in seconds. Null when his hips had less than 20 cm to fall. */
    fun order(): Order? {
        fun height(f: Int, bone: Bone) = above(men[f][bone].at)
        fun first(ok: (Int) -> Boolean) = (take.indices.firstOrNull(ok) ?: take.size) * dt
        fun rests(bones: List<Bone>) = ((take.indices.lastOrNull { f -> bones.any { (men[f][it].at - men.last()[it].at).length > 0.05 } } ?: -1) + 1) * dt
        fun bend(f: Int, side: Side) = take[f].pose[shin(side)].degreesTo(Quat.IDENTITY)
        val hips = height(0, Bone.PELVIS)
        if (hips - height(take.lastIndex, Bone.PELVIS) < 0.2) return null
        val trunk = height(0, Bone.CHEST) - hips
        return Order(
            knees = first { f -> Side.entries.any { bend(f, it) - bend(0, it) > 15 } },
            hips = first { f -> hips - height(f, Bone.PELVIS) > 0.05 },
            // The chest comes down with the hips. It gives way itself when it sinks toward them.
            trunk = first { f -> trunk - (height(f, Bone.CHEST) - height(f, Bone.PELVIS)) > 0.05 },
            trunkRests = rests(TRUNK), handsRest = rests(Side.entries.map(::hand)),
        )
    }

    /** The frame in which the gun has left his right hand. The end of the take when he never lets go. */
    fun letsGo(): Int {
        fun gap(f: Int) = take[f].gun?.let { (men[f][Socket.PALM_R].at - it.frame.at).length } ?: 0.0
        val held = gap(0)
        return if (held > 0.3) 0 else take.indices.firstOrNull { gap(it) > held + 0.05 } ?: take.size
    }

    /** The highest of the joints of hips, chest and head above the ground. On his back it is about 150, on his side about 250. */
    fun height(frame: Int = take.lastIndex): Worst = worst(frame..frame) { f ->
        TRUNK.map { it.name to above(men[f][it].at) * 1000 }
    }

    /**
     * The highest part of him or of his gun that rests on nothing: not on the ground, on cover, or on another part of him.
     * A raised knee is held by its foot, but a foot in the air is held by nothing. It is meant for a man who lies still.
     */
    fun floats(frame: Int = take.lastIndex): Worst = worst(frame..frame) { f ->
        val pieces = PIECES.indices.groupBy({ PIECES[it] }, { skins[f].at(it) })
        val tops = pieces.mapValues { (_, points) -> points.groupBy { cell(it) } }
        fun gap(points: List<Vec3>, others: List<Bone>) = points.minOf { p ->
            val below = others.maxOfOrNull { other -> tops.getValue(other)[cell(p)]?.filter { it.y < p.y }?.maxOfOrNull { it.y } ?: -1e9 } ?: -1e9
            minOf(above(p), p.y - below, cover.minOfOrNull { -it.depth(p) } ?: 1e9)
        }
        CHAINS.flatMap { chain ->
            val gaps = chain.map { piece -> piece.name to max(0.0, gap(pieces.getValue(piece), pieces.keys.filter { it !in chain && !joined(it, piece) })) }
            gaps.drop(gaps.indexOfLast { it.second <= RESTS } + 1).ifEmpty { listOf(chain[0].name to 0.0) }
        }.map { it.first to it.second * 1000 } + if (gunPoints[f].isEmpty()) emptyList() else listOf(GUN to max(0.0, gap(gunPoints[f], pieces.keys.toList())) * 1000)
    }

    /** How deep the gun and the man are in each other. While he holds it his gloves are, so ask only when he has let go. */
    fun gunInMan(frame: Int = take.lastIndex): Worst {
        val skin = skins[frame]
        fun FloatArray.depth(triangles: IntArray, p: Vec3) = doubleArrayOf(p.x, p.y, p.z).let { if (Mesh.winding(this, triangles, it) > 0.5) Mesh.distance(this, triangles, it) else 0.0 }
        val inGun = guns[frame].maxOfOrNull { part ->
            val (box, half) = part.box()
            val near = skin.all().filter { p -> (box.inverse() * p).let { Math.abs(it.x) < half.x && Math.abs(it.y) < half.y && Math.abs(it.z) < half.z } }.toList()
            // The box round a gun is mostly air, so ask the gun itself.
            if (near.isEmpty()) 0.0 else part.points().let { gun -> near.maxOf { gun.depth(part.mesh.parts.values.reduce(IntArray::plus), it) } }
        } ?: 0.0
        // Barrel, stock and magazine pass between two corners of the skin, so ask one corner of the gun in every 2 cm, and the middle of the barrel.
        val barrel = take[frame].gun?.let { gun -> SOCKETS.getValue(gun.weapon).muzzle.let { muzzle -> (0..12).map { gun.frame * Vec3(0.0, muzzle.y, muzzle.z * it / 12) } } }.orEmpty()
        val corners = gunPoints[frame].distinctBy { Triple(floor(it.x / 0.02), floor(it.y / 0.02), floor(it.z / 0.02)) }
        val inMan = (barrel + corners).filter { p -> skin.all().any { (it - p).length < 0.15 } }.maxOfOrNull { skin.depth(TRIANGLES, it) } ?: 0.0
        return Worst(max(0.0, max(inGun, inMan)) * 1000, frame, GUN)
    }

    /** Metres between the nearest points of man and gun. Null when he has none. */
    fun gunAway(frame: Int = take.lastIndex): Double? = gunPoints[frame].takeIf { it.isNotEmpty() }?.let { gun ->
        skins[frame].all().minOf { p -> gun.minOf { (it - p).length } }
    }

    /** How steeply the barrel stands to the ground under it. */
    fun gunTilt(frame: Int = take.lastIndex): Double? = take[frame].gun?.let { gun ->
        val way = gun.frame.turn * Vec3.FORWARD
        val (back, front) = gun.frame.at to gun.frame.at + way
        val slope = Vec3(way.x, ground(Vec2(front.x, front.z)) - ground(Vec2(back.x, back.z)), way.z)
        90 - Math.toDegrees(Math.acos((way dot (Vec3.UP - slope * (slope.y / max(slope dot slope, 1e-9))).unit()).coerceIn(-1.0, 1.0))).let { if (it > 90) 180 - it else it }
    }

    /** Every measure of a motion that ends lying still [still] seconds after its first frame. */
    fun findings(still: Double): List<Finding> = buildList {
        add(Finding("limits", pastLimits(), 1.0))
        add(Finding("sunk", sunk(), 15.0))
        add(Finding("inside", inside(), 15.0))
        // While he goes down his boots and thighs may slip a little farther.
        val down = hipsDown()
        add(Finding("slide", maxOf(slide { it !in SLIPS }, slide(frames = down..take.lastIndex) { it in SLIPS }, compareBy { it.value }), 20.0))
        add(Finding("leg slide", slide(frames = 0..down) { it in SLIPS }, 30.0))
        if (take.last().gun != null) add(Finding("gun slide", slide(letsGo()) { false }, 20.0))
        add(Finding("bounces", bounces(), 20.0))
        add(Finding("order", order()?.late?.let { (part, late) -> Worst(late * 1000, take.lastIndex, part) } ?: Worst(0.0, 0, "HIPS"), 50.0))
        add(Finding("speed", speed(), 13.0))
        // A rifle that he drops hits the ground at 3 to 4 m/s, and that stop is right.
        add(Finding("kick", kick(gun = false), 2.5))
        add(Finding("leg kick", kick(legs = true), 9.0))
        add(Finding("turn", turn(), 25.0))
        add(Finding("twitch", twitch(), 12.0))
        add(Finding("stirs", stirs(still), 1.0))
        add(Finding("height", height(), 350.0))
        add(Finding("floats", floats(), 60.0))
        if (take.last().gun != null) {
            fun gun(value: Double) = Worst(value, take.lastIndex, GUN)
            add(Finding("gun in him", gunInMan(), 10.0))
            add(Finding("gun away", gun(gunAway()!! * 1000), 1500.0))
            add(Finding("gun tilt", gun(gunTilt()!!), 25.0))
        }
    }

    private fun worst(frames: IntRange, values: (Int) -> List<Pair<String, Double>>): Worst {
        require(!frames.isEmpty()) { "The take is too short for this" }
        return frames.map { f -> values(f).maxBy { it.second }.let { Worst(max(0.0, it.second), f, it.first) } }.maxBy { it.value }
    }

    private fun points(f: Int): List<Pair<String, Vec3>> = PIECES.indices.map { PIECES[it].name to skins[f].at(it) } + gunPoints[f].map { GUN to it }

    private fun above(p: Vec3) = p.y - ground(Vec2(p.x, p.z))

    private fun outside(p: Vec3) = size?.let { maxOf(-p.x, -p.z, p.x - it.w, p.z - it.h) } ?: 0.0

    /** How far inside a piece of cover, or below 0 the way to it. */
    private fun Cover.depth(p: Vec3): Double {
        val top = kind.height.metres - above(p)
        val side = when (val s = shape) {
            is Shape.Circle -> s.r - hypot(p.x - s.x, p.z - s.y)
            is Shape.Box -> {
                val dx = Math.abs(p.x - s.x - s.w / 2) - s.w / 2
                val dz = Math.abs(p.z - s.y - s.h / 2) - s.h / 2
                -(if (dx > 0 && dz > 0) hypot(dx, dz) else max(dx, dz))
            }
        }
        return min(top, side)
    }

    /** The widest span along the ground of one point in one touch, with the frame that completed it. */
    private inline fun creep(frames: IntRange, at: (Int) -> Vec3): Pair<Double, Int> {
        var most = 0.0 to frames.first
        val low = DoubleArray(WAYS.size)
        val high = DoubleArray(WAYS.size)
        var touching = false
        for (f in frames) {
            val p = at(f)
            val touches = above(p) < TOUCH
            if (touches) for ((i, way) in WAYS.withIndex()) {
                val along = p.x * way.first + p.z * way.second
                low[i] = if (touching) min(low[i], along) else along
                high[i] = if (touching) max(high[i], along) else along
                if (high[i] - low[i] > most.first) most = high[i] - low[i] to f
            }
            touching = touches
        }
        return most
    }

    private fun stir(f: Int): List<Pair<String, Double>> {
        val (now, last) = skins[f] to skins.last()
        val skin = PIECES.indices.map { PIECES[it].name to (now.at(it) - last.at(it)).length * 1000 }
        if (gunPoints[f].size != gunPoints.last().size) return skin + (GUN to 1e9)
        return skin + gunPoints[f].zip(gunPoints.last()) { a, b -> GUN to (a - b).length * 1000 }
    }

    /** Every joint and both ends of the gun. */
    private val marked = HashMap<Int, Map<String, Vec3>>()
    private fun marks(f: Int) = marked.getOrPut(f) {
        Bone.entries.associate { it.name to men[f][it].at } + take[f].gun?.let { mapOf(GUN to it.frame.at, MUZZLE to it.frame * SOCKETS.getValue(it.weapon).muzzle) }.orEmpty()
    }

    private fun turns(f: Int): Map<String, Quat> = Bone.entries.associate { it.name to men[f][it].turn } + take[f].gun?.let { mapOf(GUN to it.frame.turn) }.orEmpty()

    private fun velocity(f: Int, mark: String) = (marks(f).getValue(mark) - marks(f - 1).getValue(mark)) * (1 / dt)

    private fun spin(f: Int, part: String) = (turns(f).getValue(part) * turns(f - 1).getValue(part).inverse()).toRotationVector() * (180 / PI * DISPLAY / dt)

    private fun cell(p: Vec3) = floor(p.x / 0.03).toInt() to floor(p.z / 0.03).toInt()

    /** Neighbours always touch, so a thigh does not rest on the hips. */
    private fun joined(a: Bone, b: Bone) = pieceOf(a.parent ?: a) == b || pieceOf(b.parent ?: b) == a || a.parent?.let(::pieceOf) == b.parent?.let(::pieceOf)
}

/** The frame in the middle of a block and half its size. */
private fun Item.box(): Pair<Frame, Vec3> {
    val spots = mesh.places.all().toList()
    val low = Vec3(spots.minOf { it.x }, spots.minOf { it.y }, spots.minOf { it.z })
    val high = Vec3(spots.maxOf { it.x }, spots.maxOf { it.y }, spots.maxOf { it.z })
    fun column(i: Int) = Vec3(palette[i * 4].toDouble(), palette[i * 4 + 1].toDouble(), palette[i * 4 + 2].toDouble())
    val frame = Frame(column(3), Quat.ofAxes(column(0), column(1), column(2)))
    return Frame(frame * ((low + high) * 0.5), frame.turn) to (high - low) * 0.5
}

private val TELLING = listOf(
    Bone.PELVIS, Bone.CHEST, Bone.HEAD, Bone.FOREARM_R, Bone.FOREARM_L, Bone.HAND_R, Bone.HAND_L, Bone.SHIN_R, Bone.SHIN_L, Bone.FOOT_R, Bone.FOOT_L,
)

/**
 * How different two motions look: the distance between the same joints in centimetres, averaged over joints and frames, each seen from
 * where the man stood first. The same motion in another place is 0. The shorter one holds its last frame.
 */
fun difference(a: List<FoeMoment>, b: List<FoeMoment>): Double {
    fun seen(take: List<FoeMoment>): List<List<Vec3>> {
        val home = take[0].placement.frame.inverse()
        return take.map { moment -> solve(moment.pose, moment.placement).let { man: Solved -> TELLING.map { home * man[it].at } } }
    }
    val (one, two) = seen(a) to seen(b)
    return (0 until max(one.size, two.size)).map { f ->
        one[min(f, one.lastIndex)].zip(two[min(f, two.lastIndex)]) { p, q -> (p - q).length }.average()
    }.average() * 100
}

/** For all men together, on one thread of this machine. */
data class Cost(val startMicros: Double, val frameMicros: Double, val frameBytes: Long) {
    override fun toString() = "start %.0f us, frame %.0f us and %d bytes".format(startMicros, frameMicros, frameBytes)
}

/** What [men] motions cost. [start] makes one, as on the tick he dies, and what it answers with is asked for every frame of [seconds]. */
fun cost(men: Int = 30, seconds: Double = 1.6, start: (Int) -> (Double) -> FoeMoment): Cost {
    val frames = (seconds * 60).toInt()
    val thread = ManagementFactory.getThreadMXBean() as ThreadMXBean
    var kept = 0.0
    fun round(): Cost {
        val t0 = System.nanoTime()
        val motions = List(men, start)
        val t1 = System.nanoTime()
        val bytes = thread.currentThreadAllocatedBytes
        for (f in 1..frames) for (i in 0 until men) kept += motions[i](f / 60.0).placement.feet.x
        return Cost((t1 - t0) / 1e3, (System.nanoTime() - t1) / 1e3 / frames, (thread.currentThreadAllocatedBytes - bytes) / frames)
    }
    repeat(20) { round() }
    val rounds = List(9) { round() }
    check(kept.isFinite())
    return Cost(rounds.map { it.startMicros }.sorted()[4], rounds.map { it.frameMicros }.sorted()[4], rounds.last().frameBytes)
}

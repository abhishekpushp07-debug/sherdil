package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.overhead
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Wide nets under the finished mesh: his two sides, his sizes, his cloth, his shading, and how he folds. */
class SculptureTest {
    private fun at(of: FloatArray, i: Int) = Vec3(of[i * 3].toDouble(), of[i * 3 + 1].toDouble(), of[i * 3 + 2].toDouble())

    /** Every cloth of every part by itself, so that eyes inside a skull and a sole under a boot are seen too. */
    private val cloths = PARTS.flatMap { (name, mesh) -> mesh.parts.keys.map { "$name ${it.name.lowercase()}" to mesh.shape(setOf(it)) } }.toMap()

    /** Arms and legs of both sides bent alike. */
    private fun folded(share: Double) = Pose().apply {
        for (side in Side.entries) {
            bend(upperArm(side), flex = 25 * share, aside = 14 + 40 * share)
            bend(forearm(side), flex = 145 * share)
            bend(hand(side), flex = 20 * share)
            for (digit in Digit.entries) curl(side, digit, 40 * share)
            bend(thigh(side), flex = 75 * share, aside = 4.0)
            bend(shin(side), flex = 140 * share)
            bend(foot(side), flex = 15 * share)
            bend(toe(side), flex = 30 * share)
        }
    }

    @Test
    fun `folded up or reaching high, his left is the mirror of his right`() {
        mirrored(folded(1.0), cloths)
        mirrored(overhead(1.0), cloths.filterKeys { "jacket" in it })
    }

    private fun mirrored(pose: Pose, cloths: Map<String, Shape>) {
        val skin = palette(pose)
        val moved = cloths.mapValues { Measure.skin(it.value, skin) }
        // The buckle sits on one side only.
        for ((name, here) in moved) if (name != "helmet rubber") {
            val there = moved.getValue(if ("right" in name) name.replace("right", "left") else name.replace("left", "right"))
            val far = here.indices.distinct().filterIndexed { i, _ -> i % 4 == 0 }.parallelStream()
                .mapToDouble { v -> at(here.positions, v).let { Measure.distance(there.positions, there.indices, it.mirrored().array()) } }.toArray()
            val off = sqrt(far.sumOf { it * it } / far.size)
            // Folds are drawn anew on each side, deepest on the trousers.
            assertTrue(off < if ("trousers" in name) 0.0038 else 0.0028, "$name differs from its mirror by ${"%.1f".format(off * 1000)} mm")
        }
    }

    @Test
    fun `every shell is whole, faces outward and is there`() {
        assertEquals(setOf("jacket", "trousers", "boot right", "boot left", "glove right", "glove left", "head", "gaiter", "helmet"), PARTS.keys)
        for ((name, cloth) in cloths) {
            val shells = Measure.shells(cloth.positions, cloth.indices).map { Measure.closure(cloth.positions, it) }
            assertTrue(shells.isNotEmpty() && shells.all { it.watertight }, "$name has a shell that is open or inside out: ${shells.firstOrNull { !it.watertight }}")
            val used = cloth.indices.distinct()
            assertTrue(used.all { abs(at(cloth.normals, it).length - 1) < 1e-3 }, "$name has normals that are not unit")
            assertTrue(Measure.inverted(cloth).let { it.share < 0.02 && ("webbing" !in name || it.count == 0) }, "$name is lit from inside: ${Measure.inverted(cloth)}")
            if (cloth.triangles > 500 && "webbing" !in name) assertTrue(needles(cloth) < cloth.triangles * 0.03, "$name has ${needles(cloth)} needles among ${cloth.triangles} triangles")
        }
        // One mesh out of many must still point at its own corners.
        assertEquals(PARTS.filterKeys { it != "gaiter" && it != "helmet" }.values.sumOf { it.triangles }, BODY.triangles)
        Measure.closure(BODY.places, BODY.shape().indices).let { assertTrue(it.watertight, "the merged body $it") }
        // The lid of the trousers under the jacket is all that may be lit wrongly.
        Measure.inverted(BODY.shape()).let { assertTrue(it.share < 0.003, "the merged body $it") }
    }

    /** Triangles less than a twelfth as tall as they are long. They shimmer and shade badly. */
    private fun needles(cloth: Shape) = (cloth.indices.indices step 3).count { t ->
        val (a, b, c) = (0..2).map { at(cloth.positions, cloth.indices[t + it]) }
        val longest = maxOf((b - a).length, (c - b).length, (a - c).length)
        ((b - a) cross (c - a)).length < 0.08 * longest * longest
    }

    @Test
    fun `a metre of print covers a metre of cloth and no triangle is smeared across a seam`() {
        for ((name, mesh) in PARTS) for ((surface, part) in mesh.parts) {
            fun print(v: Int) = Vec3(mesh.uvs[v * 2].toDouble(), mesh.uvs[v * 2 + 1].toDouble(), 0.0)
            val edges = part.indices.map { i -> part[i] to part[if (i % 3 == 2) i - 2 else i + 1] }.map { (a, b) -> (print(a) - print(b)).length to (at(mesh.places, a) - at(mesh.places, b)).length }
            val scale = edges.map { (flat, real) -> flat / real }.sorted()
            fun part(share: Double) = scale[((scale.size - 1) * share).toInt()]
            val longest = edges.maxOf { it.first }
            if (surface == Surface.CAMOUFLAGE) println("Print on the %s: %.2f of its length in the middle, 5 in 100 edges under %.2f, 5 in 100 over %.2f, longest edge %.0f mm".format(name, part(0.5), part(0.05), part(0.95), longest * 1000))
            assertTrue(part(0.5) in 0.90..1.20 && part(0.05) > 0.5 && part(0.95) < 2.4, "$name $surface: ${part(0.05)} ${part(0.5)} ${part(0.95)}")
            assertTrue(longest < 0.7, "$name $surface has a triangle with $longest m of print")
        }
    }

    @Test
    fun `all skin and hair left out of the dressed man lies out of sight`() {
        fun middles(of: Shape) = (of.indices.indices step 3).map { t -> (0..2).map { at(of.positions, of.indices[t + it]) }.reduce(Vec3::plus) * (1 / 3.0) }
        val kept = SOLDIER.flatMap { middles(it.shape()) }.toHashSet()
        val gone = middles(PARTS.getValue("head").shape()).filter { it !in kept }
        val over = listOf("gaiter", "helmet", "jacket").map { PARTS.getValue(it).shape() }
        val bare = gone.parallelStream().filter { p -> over.none { Measure.winding(it.positions, it.indices, p.array()) > 0.5 } }.toList()
        println("Triangles of the head left out: ${gone.size}, of them in plain sight: ${bare.size}")
        assertTrue(bare.isEmpty(), "${bare.size} holes in his head, the first at ${bare.firstOrNull()}")
    }

    @Test
    fun `cloth is dark where cloth covers it and light in the open`() {
        for ((name, mesh) in PARTS) assertTrue(mesh.colours.all { it in 0f..1.4f }, "$name has colours out of range")
        val trousers = PARTS.getValue("trousers")
        fun tint(where: (Vec3) -> Boolean) = (0 until trousers.vertices).filter { where(at(trousers.places, it)) }.map { trousers.colours[it * 3 + 1].toDouble() }.average()
        val hidden = tint { it.y > 0.91 }
        val open = tint { it.y in 0.6..0.8 && it.z < -0.05 }
        assertTrue(hidden < 0.5 && open in 0.75..1.05, "under the jacket $hidden, in the open $open")
        assertTrue(tint { it.y in 0.75..0.87 && abs(it.x) < 0.02 } < open - 0.1, "between the legs")
    }

    @Test
    fun `hips, knees, elbows and toes fold without tearing or losing cloth`() {
        fun folds(name: String, bend: Pose.(Side) -> Unit): Pair<Double, Double> {
            val bind = PARTS.getValue(name).shape()
            val moved = Measure.skin(bind, palette(Pose().apply { for (side in Side.entries) bend(side) }))
            val kept = Measure.closure(moved.positions, moved.indices).volume / Measure.closure(bind.positions, bind.indices).volume
            return (kept to Measure.stretch(bind, moved, 0.008).high99).also { println("$name keeps %.3f of its volume and stretches %.2f times".format(it.first, it.second)) }
        }
        val hips = folds("trousers") { bend(thigh(it), flex = 90.0) }
        // Without the joint that turns by halves the seat sinks to 0.975.
        assertTrue(hips.first > 0.983, "sitting down flattens the seat to ${hips.first}")
        for (fold in listOf(hips, folds("trousers") { bend(shin(it), flex = 120.0) }, folds("jacket") { bend(upperArm(it), aside = 40.0); bend(forearm(it), flex = 130.0) })) assertTrue(fold.second < 3.0, "cloth stretches ${fold.second} times")
        for (side in Side.entries) {
            val sole = cloths.getValue("boot ${side.name.lowercase()} rubber")
            val pushing = Pose().apply { pelvis = Vec3(0.0, -0.08, 0.0); plantFoot(side, Frame(Vec3(0.1 * side.sign, 0.0, 0.0)), heelUp = 35.0) }
            val stands = Measure.sole(Measure.skin(sole, palette(Pose())), Measure.skin(sole, palette(pushing)))
            assertTrue(abs(stands.lowest) < 0.002 && stands.heel > 0.05, "a boot that pushes off lies wrong: $stands")
        }
    }

    /** The least and the most that the outside of a bending elbow or knee stands off its joint, against the sculpture. */
    private fun round(name: String, side: Side, bones: List<Bone>, spoil: (FloatArray) -> Unit = {}): Pair<Double, Double> {
        val sculpture = solve(BIND)
        val bind = PARTS.getValue(name).shape()
        val stands = listOf(-40.0, 0.0, 40.0).flatMap { tilt ->
            val round = outward(bind, sculpture, side, bones, 0.0, tilt)
            // Everything below is measured against the sculpture, so the sculpture itself must have an elbow and a knee.
            assertTrue(round in if (name == "jacket") 0.055..0.070 else 0.070..0.088, "$name $side: the joint itself stands out $round")
            listOf(0.4, 0.7, 1.0).flatMap { share ->
                val pose = folded(share)
                val moved = Measure.skin(bind, palette(pose).also(spoil))
                val man = solve(pose)
                listOf(-0.9, -0.6, -0.3, 0.0, 0.3, 0.6, 0.9).map { along -> outward(moved, man, side, bones, along, tilt) / round }
            }
        }
        println("%s %s: the outside of the bend stands at %.2f to %.2f of the sculpture".format(name, side, stands.min(), stands.max()))
        return stands.min() to stands.max()
    }

    @Test
    fun `elbow and knee stay round over the whole outside of a bend on both sides`() {
        fun leg(side: Side) = listOf(thigh(side), shin(side), foot(side))
        for (side in Side.entries) for ((name, bones) in listOf("jacket" to listOf(upperArm(side), forearm(side), hand(side)), "trousers" to leg(side))) {
            val (least, most) = round(name, side, bones)
            assertTrue(least > 0.72 && most < 1.22, "$name $side: $least to $most")
        }
        // Without a joint that bends by halves the cloth between thigh and shin follows both by plain averaging: the knee must be seen to collapse.
        val flat = round("trousers", Side.RIGHT, leg(Side.RIGHT)) { palette ->
            for (i in 0 until JOINT_FLOATS) palette[Helper.KNEE_R.joint * JOINT_FLOATS + i] = (palette[Bone.THIGH_R.joint * JOINT_FLOATS + i] + palette[Bone.SHIN_R.joint * JOINT_FLOATS + i]) / 2
        }
        assertTrue(flat.first < 0.72, "a collapsed knee must be caught: $flat")
    }

    /** From a joint out to the cloth. [along] runs over the outside of the bend from the bone above, -1, to the bone below, 1, and [tilt] leans the way to either side. */
    private fun outward(shape: Shape, man: Solved, side: Side, bones: List<Bone>, along: Double, tilt: Double): Double {
        val (a, b, c) = bones.map { man[it].at }
        val hinge = man[bones[0]].turn * Vec3.RIGHT
        val down = ((b - a).unit() + (c - b).unit()).unit()
        val out = (hinge cross down).unit() * (if (bones[1] == shin(side)) 1.0 else -1.0)
        val half = acos(((b - a).unit() dot (c - b).unit()).coerceIn(-1.0, 1.0)) / 2 * along
        val lean = tilt * PI / 180
        val way = (out * cos(half) + down * sin(half)) * cos(lean) + hinge * sin(lean)
        return (shape.indices.indices step 3).mapNotNull { t ->
            val (p, q, r) = (0..2).map { at(shape.positions, shape.indices[t + it]) - b }
            val face = (q - p) cross (r - p)
            val steep = way dot face
            val far = (p dot face) / steep
            val hit = way * far
            far.takeIf { steep > 0 && it in 0.0..0.20 && listOf(p to q, q to r, r to p).all { (s, e) -> (((e - s) cross (hit - s)) dot face) >= 0 } }
        }.minOrNull() ?: 9.0
    }
}

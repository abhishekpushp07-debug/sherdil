package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.palette

/**
 * Triangles in the sculpted attitude, counter-clockwise from outside. Three floats a vertex for place, normal and linear colour,
 * two for UV in metres, four joints and four weights. A rigid thing hangs wholly on joint 0.
 */
class Mesh(
    val places: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val colours: FloatArray,
    val joints: IntArray,
    val weights: FloatArray,
    val parts: Map<Surface, IntArray>,
) {
    val vertices get() = places.size / 3
    val triangles get() = parts.values.sumOf { it.size } / 3
}

/** Several meshes on one skeleton as a single mesh. */
fun merged(meshes: Collection<Mesh>): Mesh {
    val parts = LinkedHashMap<Surface, IntArray>()
    var base = 0
    for (mesh in meshes) {
        for ((surface, indices) in mesh.parts) parts[surface] = (parts[surface] ?: IntArray(0)) + IntArray(indices.size) { indices[it] + base }
        base += mesh.vertices
    }
    fun floats(of: (Mesh) -> FloatArray) = FloatArray(meshes.sumOf { of(it).size }).also { out ->
        var o = 0
        for (mesh in meshes) o = of(mesh).let { it.copyInto(out, o); o + it.size }
    }
    return Mesh(floats { it.places }, floats { it.normals }, floats { it.uvs }, floats { it.colours }, meshes.flatMap { it.joints.asList() }.toIntArray(), floats { it.weights }, parts)
}

/** A mesh and the matrices that place it, ready to draw. */
class Item(val mesh: Mesh, val palette: FloatArray)

fun Mesh.posed(pose: Pose, placement: Placement = Placement()) = Item(this, palette(pose, placement))
fun List<Mesh>.posed(pose: Pose, placement: Placement = Placement()) = palette(pose, placement).let { shared -> map { Item(it, shared) } }

/** Puts a rigid mesh somewhere: `rifle.at(solve(pose, placement)[Socket.PALM_R])`. */
fun Mesh.at(frame: Frame) = Item(this, FloatArray(JOINT_FLOATS).also { out ->
    val axes = listOf(Vec3.RIGHT, Vec3.UP, -Vec3.FORWARD).map { frame.turn * it } + frame.at
    for ((column, v) in axes.withIndex()) {
        out[column * 4] = v.x.toFloat()
        out[column * 4 + 1] = v.y.toFloat()
        out[column * 4 + 2] = v.z.toFloat()
    }
    out[15] = 1f
})

/** Collects triangles. Surfaces and colours may change from corner to corner. */
class MeshBuilder {
    private val places = Floats()
    private val normals = Floats()
    private val uvs = Floats()
    private val colours = Floats()
    private val joints = ArrayList<Int>()
    private val weights = Floats()
    private val parts = LinkedHashMap<Surface, ArrayList<Int>>()

    fun vertex(at: Vec3, normal: Vec3, u: Double, v: Double, colour: Vec3, skin: List<Pair<Int, Double>> = RIGID): Int {
        for (axis in 0..2) {
            places += at.axis(axis)
            normals += normal.axis(axis)
            colours += colour.axis(axis)
        }
        uvs += u
        uvs += v
        for (i in 0..3) {
            joints += skin.getOrNull(i)?.first ?: 0
            weights += skin.getOrNull(i)?.second ?: 0.0
        }
        return joints.size / 4 - 1
    }

    fun triangle(surface: Surface, a: Int, b: Int, c: Int) {
        parts.getOrPut(surface) { ArrayList() }.apply { add(a); add(b); add(c) }
    }

    fun build() = Mesh(
        places.toArray(), normals.toArray(), uvs.toArray(), colours.toArray(), joints.toIntArray(), weights.toArray(),
        parts.mapValues { it.value.toIntArray() },
    )

    private class Floats {
        private var data = FloatArray(1024)
        private var size = 0
        operator fun plusAssign(x: Double) {
            if (size == data.size) data = data.copyOf(size * 2)
            data[size++] = x.toFloat()
        }
        fun toArray() = data.copyOf(size)
    }

    private companion object {
        val RIGID = listOf(0 to 1.0)
    }
}

fun Vec3.axis(i: Int) = when (i) { 0 -> x; 1 -> y; else -> z }

/** A plain block, for steps, walls and crates. */
fun block(centre: Vec3, size: Vec3, colour: Vec3, surface: Surface = Surface.RUBBER) = MeshBuilder().apply {
    for (axis in 0..2) for (sign in listOf(-1.0, 1.0)) {
        fun unit(i: Int) = Vec3(if (i % 3 == 0) 1.0 else 0.0, if (i % 3 == 1) 1.0 else 0.0, if (i % 3 == 2) 1.0 else 0.0)
        val normal = unit(axis) * sign
        val across = unit(axis + 1)
        val along = unit(axis + 2) * sign
        val corners = listOf(-1.0 to -1.0, 1.0 to -1.0, 1.0 to 1.0, -1.0 to 1.0).map { (a, b) ->
            val d = normal + across * a + along * b
            val at = centre + Vec3(d.x * size.x / 2, d.y * size.y / 2, d.z * size.z / 2)
            vertex(at, normal, at dot across, at dot along, colour)
        }
        triangle(surface, corners[0], corners[1], corners[2])
        triangle(surface, corners[0], corners[2], corners[3])
    }
}.build()

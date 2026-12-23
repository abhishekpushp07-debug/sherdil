package app.sherdil.watch

import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.axis
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.util.concurrent.ConcurrentHashMap
import java.util.stream.IntStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private const val SAMPLES = 2
private const val BANDS = 16
private const val NEAR = 0.1

/** A place in front of the camera and a screen colour. */
private const val CORNER = 6

/** [sun] points toward the light. Colours are linear. */
class Lighting(val sun: Vec3, val sunColour: Vec3, val sky: Vec3, val bounce: Vec3, val backdrop: Vec3)

/** An item that is ready to draw: where its vertices are in the world and how they are lit. */
private class Shape3(val places: FloatArray, val colours: FloatArray, val corners: List<IntArray>)

/**
 * Draws whole scenes many times faster than the renderer of the actors, which is made for one man at rest: every vertex is lit
 * once, and shadows fall only on the ground. That is enough to judge how men move, but not how cloth or skin looks.
 */
class Canvas(private val camera: Camera, private val width: Int, private val height: Int, private val light: Lighting) {
    private val w = width * SAMPLES
    private val h = height * SAMPLES
    private val scale = h / camera.height
    private val depth = FloatArray(w * h)
    private val colour = FloatArray(w * h * 3)

    init {
        val low = screen(light.backdrop)
        val high = screen(light.backdrop * 0.5)
        for (y in 0 until h) for (x in 0 until w) {
            val c = mix(high, low, y.toDouble() / h)
            val o = (y * w + x) * 3
            colour[o] = c.x.toFloat(); colour[o + 1] = c.y.toFloat(); colour[o + 2] = c.z.toFloat()
        }
    }

    /** What never moves goes first, because shadows fall on whatever is there already. */
    fun paint(items: List<Item>) {
        val faces = parallel(items.size) { i -> lit(items[i]).let { faces(it, it.places, culled = true) } }
        bands { from, to -> for (face in faces) fill(face, from, to, null) }
    }

    /** Darkens the ground where the sun does not reach it past the items. [ground] gives its height at an x and a z. */
    fun shade(items: List<Item>, ground: (Double, Double) -> Double) {
        val shadows = parallel(items.size) { i ->
            val shape = lit(items[i])
            val flat = FloatArray(shape.places.size)
            for (o in flat.indices step 3) {
                var x = shape.places[o].toDouble()
                var z = shape.places[o + 2].toDouble()
                // On a slope the shadow lands higher or lower than right below him, so the landing is looked up a few times.
                repeat(3) {
                    val drop = max(0.0, shape.places[o + 1] - ground(x, z)) / light.sun.y
                    x = shape.places[o] - light.sun.x * drop
                    z = shape.places[o + 2] - light.sun.z * drop
                }
                flat[o] = x.toFloat()
                flat[o + 1] = (ground(x, z) + 0.01).toFloat()
                flat[o + 2] = z.toFloat()
            }
            faces(shape, flat, culled = false)
        }
        val dark = BooleanArray(w * h)
        bands { from, to -> for (shadow in shadows) fill(shadow, from, to, dark) }
        for (o in dark.indices) if (dark[o]) for (c in 0..2) colour[o * 3 + c] *= 0.6f
    }

    fun image(): BufferedImage {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val pixels = (image.raster.dataBuffer as DataBufferInt).data
        parallel(height) { y ->
            for (x in 0 until width) {
                var rgb = 0
                for (c in 0..2) {
                    var sum = 0f
                    for (sy in 0 until SAMPLES) for (sx in 0 until SAMPLES) sum += colour[((y * SAMPLES + sy) * w + x * SAMPLES + sx) * 3 + c]
                    rgb = rgb shl 8 or (sum / (SAMPLES * SAMPLES)).toInt().coerceIn(0, 255)
                }
                pixels[y * width + x] = rgb
            }
        }
        return image
    }

    private fun lit(item: Item): Shape3 {
        val mesh = item.mesh
        val cloth = if (Surface.CAMOUFLAGE in mesh.parts) PRINTED.computeIfAbsent(mesh) { it.printed() } else mesh.colours
        val m = item.palette
        val places = FloatArray(mesh.places.size)
        val colours = FloatArray(places.size)
        for (i in 0 until mesh.vertices) {
            val o = i * 3
            var nx = 0.0; var ny = 0.0; var nz = 0.0
            for (k in i * 4 until i * 4 + 4) {
                val weight = mesh.weights[k]
                if (weight == 0f) continue
                val j = mesh.joints[k] * JOINT_FLOATS
                fun turned(of: FloatArray, row: Int) = m[j + row] * of[o] + m[j + 4 + row] * of[o + 1] + m[j + 8 + row] * of[o + 2]
                for (row in 0..2) places[o + row] += weight * (turned(mesh.places, row) + m[j + 12 + row])
                nx += weight * turned(mesh.normals, 0); ny += weight * turned(mesh.normals, 1); nz += weight * turned(mesh.normals, 2)
            }
            val normal = Vec3(nx, ny, nz).unit()
            val power = mix(light.bounce, light.sky, 0.5 + 0.5 * normal.y) + light.sunColour * max(0.0, normal dot light.sun)
            val seen = screen(Vec3(cloth[o] * power.x, cloth[o + 1] * power.y, cloth[o + 2] * power.z))
            colours[o] = seen.x.toFloat(); colours[o + 1] = seen.y.toFloat(); colours[o + 2] = seen.z.toFloat()
        }
        return Shape3(places, colours, mesh.parts.values.toList())
    }

    /** The triangles on the picture, cut off where they come too near to the camera. */
    private fun faces(shape: Shape3, places: FloatArray, culled: Boolean): FloatArray {
        val seen = FloatArray(places.size / 3 * CORNER)
        for (i in 0 until places.size / 3) {
            val d = Vec3(places[i * 3].toDouble(), places[i * 3 + 1].toDouble(), places[i * 3 + 2].toDouble()) - camera.eye
            seen[i * CORNER] = (d dot camera.right).toFloat()
            seen[i * CORNER + 1] = (d dot camera.up).toFloat()
            seen[i * CORNER + 2] = (d dot camera.ahead).toFloat()
            shape.colours.copyInto(seen, i * CORNER + 3, i * 3, i * 3 + 3)
        }
        var out = FloatArray(4096 * CORNER)
        var size = 0
        val whole = FloatArray(3 * CORNER)
        val cut = FloatArray(4 * CORNER)
        for (corners in shape.corners) for (t in corners.indices step 3) {
            for (c in 0..2) seen.copyInto(whole, c * CORNER, corners[t + c] * CORNER, (corners[t + c] + 1) * CORNER)
            val left = clip(whole, cut)
            for (c in 0 until left) project(cut, c * CORNER)
            for (c in 2 until left) {
                if (size + 3 * CORNER > out.size) out = out.copyOf(out.size * 2)
                cut.copyInto(out, size, 0, CORNER)
                cut.copyInto(out, size + CORNER, (c - 1) * CORNER, (c + 1) * CORNER)
                if (shows(out, size, culled)) size += 3 * CORNER
            }
        }
        return out.copyOf(size)
    }

    private fun clip(whole: FloatArray, cut: FloatArray): Int {
        var left = 0
        for (c in 0..2) {
            val a = c * CORNER
            val b = (c + 1) % 3 * CORNER
            val inside = whole[a + 2] >= NEAR
            if (inside) whole.copyInto(cut, left++ * CORNER, a, a + CORNER)
            if (inside != whole[b + 2] >= NEAR) {
                val share = ((NEAR - whole[a + 2]) / (whole[b + 2] - whole[a + 2])).toFloat()
                for (k in 0 until CORNER) cut[left * CORNER + k] = whole[a + k] + (whole[b + k] - whole[a + k]) * share
                left++
            }
        }
        return left
    }

    private fun project(p: FloatArray, o: Int) {
        val nearness = camera.distance / p[o + 2]
        p[o] = (w / 2.0 + p[o] * scale * nearness).toFloat()
        p[o + 1] = (h / 2.0 - p[o + 1] * scale * nearness).toFloat()
        // This is linear across the picture and less for whatever is nearer. Nothing drawn yet counts as 0.
        p[o + 2] = (-nearness).toFloat()
    }

    private fun shows(p: FloatArray, o: Int, culled: Boolean): Boolean {
        fun outside(axis: Int, size: Int) = (0..2).all { p[o + it * CORNER + axis] < 0 } || (0..2).all { p[o + it * CORNER + axis] > size }
        if (outside(0, w) || outside(1, h)) return false
        return if (culled) area(p, o) < 0 else area(p, o) != 0f
    }

    private fun area(p: FloatArray, a: Int): Float {
        val b = a + CORNER
        val c = b + CORNER
        return (p[b] - p[a]) * (p[c + 1] - p[a + 1]) - (p[c] - p[a]) * (p[b + 1] - p[a + 1])
    }

    /** With [dark] it only notes which samples the faces cover. */
    private fun fill(p: FloatArray, from: Int, to: Int, dark: BooleanArray?) {
        for (a in p.indices step 3 * CORNER) {
            val b = a + CORNER
            val c = b + CORNER
            val top = max(from, ceil(min(p[a + 1], min(p[b + 1], p[c + 1])) - 0.5f).toInt())
            val bottom = min(to - 1, (max(p[a + 1], max(p[b + 1], p[c + 1])) - 0.5f).toInt())
            if (top > bottom) continue
            val left = max(0, ceil(min(p[a], min(p[b], p[c])) - 0.5f).toInt())
            val right = min(w - 1, (max(p[a], max(p[b], p[c])) - 0.5f).toInt())
            val area = area(p, a)
            for (y in top..bottom) for (x in left..right) {
                val px = x + 0.5f
                val py = y + 0.5f
                val wa = ((p[b] - px) * (p[c + 1] - py) - (p[c] - px) * (p[b + 1] - py)) / area
                val wb = ((p[c] - px) * (p[a + 1] - py) - (p[a] - px) * (p[c + 1] - py)) / area
                val wc = 1 - wa - wb
                if (wa < 0 || wb < 0 || wc < 0) continue
                val z = wa * p[a + 2] + wb * p[b + 2] + wc * p[c + 2]
                val o = y * w + x
                if (z >= depth[o]) continue
                if (dark != null) {
                    dark[o] = true
                    continue
                }
                depth[o] = z
                for (k in 0..2) colour[o * 3 + k] = wa * p[a + 3 + k] + wb * p[b + 3 + k] + wc * p[c + 3 + k]
            }
        }
    }

    private fun bands(work: (Int, Int) -> Unit) = IntStream.range(0, BANDS).parallel().forEach { work(h * it / BANDS, h * (it + 1) / BANDS) }
}

private val PRINTED = ConcurrentHashMap<Mesh, FloatArray>()

/** The print of the cloth as colours of the corners, because the canvas knows only those. */
private fun Mesh.printed() = colours.copyOf().also {
    for ((surface, corners) in parts) for (i in corners.distinct()) {
        val print = surface.colour(uvs[i * 2].toDouble(), uvs[i * 2 + 1].toDouble())
        for (axis in 0..2) it[i * 3 + axis] *= print.axis(axis).toFloat()
    }
}

private fun <T> parallel(count: Int, work: (Int) -> T): List<T> = IntStream.range(0, count).parallel().mapToObj(work).toList()

/** From linear light to what a screen shows, from 0 to 255. Bright light runs into white gently. */
private fun screen(light: Vec3): Vec3 {
    fun channel(x: Double) = 255 * (x / (x + 0.35) * 1.2).coerceIn(0.0, 1.0).pow(1 / 1.6)
    return Vec3(channel(light.x), channel(light.y), channel(light.z))
}

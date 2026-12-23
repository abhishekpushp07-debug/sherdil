package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.smooth
import java.awt.image.BufferedImage
import java.util.stream.IntStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

private const val SAMPLES = 2
private const val BANDS = 32
private const val SUN_MAP = 2048
private const val SKY_MAP = 384

/**
 * Draws a picture in software. It stands in for Filament when a pose or a shape has to be judged, and it proves nothing about a phone.
 * Back faces are left out, as on the phone, so an inside-out triangle shows as a hole.
 */
fun draw(items: List<Item>, camera: Camera, width: Int, height: Int, light: Light = Light()): BufferedImage {
    val scene = Scene(items)
    val w = width * SAMPLES
    val h = height * SAMPLES
    val screen = Raster(w, h)
    val scale = h / camera.height
    screen.fill(scene) { x, y, z, out, o ->
        val dx = x - camera.eye.x
        val dy = y - camera.eye.y
        val dz = z - camera.eye.z
        val depth = dx * camera.ahead.x + dy * camera.ahead.y + dz * camera.ahead.z
        val nearness = if (camera.flat) 1.0 else camera.distance / depth
        out[o] = (w / 2.0 + (dx * camera.right.x + dy * camera.right.y + dz * camera.right.z) * scale * nearness).toFloat()
        out[o + 1] = (h / 2.0 - (dx * camera.up.x + dy * camera.up.y + dz * camera.up.z) * scale * nearness).toFloat()
        // Both forms are linear across the screen, so the raster can interpolate them directly.
        out[o + 2] = (if (camera.flat) depth else if (depth < 0.05) Double.NaN else -camera.distance / depth).toFloat()
    }

    val shade = Shader(scene, light)
    val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val linear = FloatArray(w * h * 3)
    parallel(h) { y -> for (x in 0 until w) shade.sample(screen, camera, x, y, linear) }
    parallel(height) { y ->
        for (x in 0 until width) {
            var r = 0.0; var g = 0.0; var b = 0.0
            for (sy in 0 until SAMPLES) for (sx in 0 until SAMPLES) {
                val o = ((y * SAMPLES + sy) * w + x * SAMPLES + sx) * 3
                r += film(linear[o]); g += film(linear[o + 1]); b += film(linear[o + 2])
            }
            val n = 255.0 / (SAMPLES * SAMPLES)
            image.setRGB(x, y, ((r * n + 0.5).toInt() shl 16) or ((g * n + 0.5).toInt() shl 8) or (b * n + 0.5).toInt())
        }
    }
    return image
}

private fun parallel(count: Int, work: (Int) -> Unit) = IntStream.range(0, count).parallel().forEach { work(it) }

/** A filmic curve, then the screen's gamma. */
private fun film(x: Float): Double {
    val v = x * 0.62
    val toned = ((v * (2.51 * v + 0.03)) / (v * (2.43 * v + 0.59) + 0.14)).coerceIn(0.0, 1.0)
    return if (toned < 0.0031308) toned * 12.92 else 1.055 * toned.pow(1 / 2.4) - 0.055
}

/** Every item skinned into the world as one list of triangles. */
private class Scene(items: List<Item>) {
    val places: FloatArray
    val normals: FloatArray
    val uvs: FloatArray
    val colours: FloatArray
    val corners: IntArray
    val surfaces: ByteArray
    val centre: Vec3
    val radius: Double

    init {
        val vertices = items.sumOf { it.mesh.vertices }
        val triangles = items.sumOf { it.mesh.triangles }
        places = FloatArray(vertices * 3)
        normals = FloatArray(vertices * 3)
        uvs = FloatArray(vertices * 2)
        colours = FloatArray(vertices * 3)
        corners = IntArray(triangles * 3)
        surfaces = ByteArray(triangles)
        var base = 0
        var t = 0
        for (item in items) {
            val mesh = item.mesh
            skin(item, base)
            mesh.uvs.copyInto(uvs, base * 2)
            mesh.colours.copyInto(colours, base * 3)
            for ((surface, indices) in mesh.parts) for (i in indices.indices step 3) {
                for (c in 0..2) corners[t * 3 + c] = indices[i + c] + base
                surfaces[t++] = surface.ordinal.toByte()
            }
            base += mesh.vertices
        }
        val low = DoubleArray(3) { a -> (a until places.size step 3).minOfOrNull { places[it].toDouble() } ?: 0.0 }
        val high = DoubleArray(3) { a -> (a until places.size step 3).maxOfOrNull { places[it].toDouble() } ?: 0.0 }
        val from = Vec3(low[0], min(low[1], 0.0), low[2])
        val to = Vec3(high[0], high[1], high[2])
        centre = (from + to) * 0.5
        radius = (to - from).length / 2 + 0.05
    }

    private fun skin(item: Item, base: Int) {
        val mesh = item.mesh
        val m = item.palette
        parallel(mesh.vertices) { i ->
            val o = (base + i) * 3
            for (k in 0..3) {
                val weight = mesh.weights[i * 4 + k]
                if (weight == 0f) continue
                val j = mesh.joints[i * 4 + k] * JOINT_FLOATS
                for (row in 0..2) {
                    places[o + row] += weight * (m[j + row] * mesh.places[i * 3] + m[j + 4 + row] * mesh.places[i * 3 + 1] + m[j + 8 + row] * mesh.places[i * 3 + 2] + m[j + 12 + row])
                    normals[o + row] += weight * (m[j + row] * mesh.normals[i * 3] + m[j + 4 + row] * mesh.normals[i * 3 + 1] + m[j + 8 + row] * mesh.normals[i * 3 + 2])
                }
            }
        }
    }

    fun place(vertex: Int) = Vec3(places[vertex * 3].toDouble(), places[vertex * 3 + 1].toDouble(), places[vertex * 3 + 2].toDouble())
}

/** Remembers which triangle is nearest at every sample. */
private class Raster(val w: Int, val h: Int) {
    val depth = FloatArray(w * h) { Float.POSITIVE_INFINITY }
    val triangle = IntArray(w * h) { -1 }
    lateinit var points: FloatArray

    inline fun fill(scene: Scene, crossinline project: (Double, Double, Double, FloatArray, Int) -> Unit) {
        val at = scene.places
        points = FloatArray(at.size)
        for (o in at.indices step 3) project(at[o].toDouble(), at[o + 1].toDouble(), at[o + 2].toDouble(), points, o)
        parallel(BANDS) { band -> band(scene.corners, h * band / BANDS, h * (band + 1) / BANDS) }
    }

    fun band(corners: IntArray, from: Int, to: Int) {
        val p = points
        for (t in 0 until corners.size / 3) {
            val a = corners[t * 3] * 3
            val b = corners[t * 3 + 1] * 3
            val c = corners[t * 3 + 2] * 3
            val ay = p[a + 1]; val by = p[b + 1]; val cy = p[c + 1]
            val top = max(from, ceil(min(ay, min(by, cy)) - 0.5f).toInt())
            val bottom = min(to - 1, (max(ay, max(by, cy)) - 0.5f).toInt())
            if (top > bottom) continue
            val ax = p[a]; val bx = p[b]; val cx = p[c]
            // The screen's y runs down, so a front face turns the other way there.
            val area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
            if (!(area < 0) || (p[a + 2] + p[b + 2] + p[c + 2]).isNaN()) continue
            val left = max(0, ceil(min(ax, min(bx, cx)) - 0.5f).toInt())
            val right = min(w - 1, (max(ax, max(bx, cx)) - 0.5f).toInt())
            for (y in top..bottom) for (x in left..right) {
                val px = x + 0.5f
                val py = y + 0.5f
                val wa = ((bx - px) * (cy - py) - (cx - px) * (by - py)) / area
                val wb = ((cx - px) * (ay - py) - (ax - px) * (cy - py)) / area
                val wc = 1 - wa - wb
                if (wa < 0 || wb < 0 || wc < 0) continue
                val z = wa * p[a + 2] + wb * p[b + 2] + wc * p[c + 2]
                val o = y * w + x
                if (z < depth[o]) {
                    depth[o] = z
                    triangle[o] = t
                }
            }
        }
    }
}

/** What a distant light sees. */
private class ShadowMap(scene: Scene, private val toward: Vec3, private val size: Int) {
    private val raster = Raster(size, size)
    private val side = (if (abs(toward.y) > 0.99) Vec3.RIGHT else toward cross Vec3.UP).unit()
    private val up = side cross toward
    private val scale = size / 2 / scene.radius
    private val centre = scene.centre

    init {
        raster.fill(scene) { x, y, z, out, o -> project(Vec3(x, y, z), out, o) }
    }

    private fun project(p: Vec3, out: FloatArray, o: Int) {
        val d = p - centre
        // Seen from the light, right is right only when we look down its axis.
        out[o] = (size / 2 - (d dot side) * scale).toFloat()
        out[o + 1] = (size / 2 - (d dot up) * scale).toFloat()
        out[o + 2] = -(d dot toward).toFloat()
    }

    /** The share of light that arrives, averaged over a square [reach] texels each way. */
    fun lit(p: Vec3, slack: Double, reach: Int): Double {
        val d = p - centre
        val x = size / 2 - (d dot side) * scale
        val y = size / 2 - (d dot up) * scale
        val z = -(d dot toward) - slack
        var open = 0
        for (dy in -reach..reach) for (dx in -reach..reach) {
            val sx = (x + dx).toInt()
            val sy = (y + dy).toInt()
            if (sx < 0 || sy < 0 || sx >= size || sy >= size || raster.depth[sy * size + sx] >= z) open++
        }
        return open.toDouble() / ((2 * reach + 1) * (2 * reach + 1))
    }
}

private class Shader(private val scene: Scene, private val light: Light) {
    private val sun = ShadowMap(scene, light.sun, SUN_MAP)

    /** Shadow maps from all over the sky. Together they darken armpits, crotch and the ground beneath the boots. */
    private val dome = IntStream.range(0, 20).parallel().mapToObj { i ->
        val y = sqrt((i + 0.5) / 20)
        val turn = i * PI * (3 - sqrt(5.0))
        val toward = Vec3(sqrt(1 - y * y) * kotlin.math.cos(turn), y, sqrt(1 - y * y) * kotlin.math.sin(turn))
        toward to ShadowMap(scene, toward, SKY_MAP)
    }.toList()

    fun sample(screen: Raster, camera: Camera, x: Int, y: Int, out: FloatArray) {
        val o = y * screen.w + x
        val px = (x + 0.5 - screen.w / 2.0) / screen.h * camera.height
        val py = -(y + 0.5 - screen.h / 2.0) / screen.h * camera.height
        val across = camera.right * px + camera.up * py
        val start = if (camera.flat) camera.eye + across else camera.eye
        val ray = if (camera.flat) camera.ahead else (camera.ahead * camera.distance + across).unit()
        val t = screen.triangle[o]
        val colour = if (t >= 0) body(screen, t, x + 0.5f, y + 0.5f, camera, ray) else backdrop(start, ray, camera)
        out[o * 3] = colour.x.toFloat()
        out[o * 3 + 1] = colour.y.toFloat()
        out[o * 3 + 2] = colour.z.toFloat()
    }

    private fun backdrop(start: Vec3, ray: Vec3, camera: Camera): Vec3 {
        val far = light.backdrop * (0.8 + 0.5 * smooth(-0.3, 0.5, ray.y))
        if (ray.y > -0.01) return far
        val at = start - ray * (start.y / ray.y)
        val fade = smooth(1.2, 4.5, (at - Vec3(scene.centre.x, 0.0, scene.centre.z)).length / scene.radius)
        if (fade == 1.0) return far
        val pixel = camera.height / 1000
        val grain = 1 + 90 * Surface.CANVAS.height(at.x / 6, at.z / 6, pixel / 6)
        return mix(lit(at, Vec3.UP, light.ground * grain, ray, 0.9, 0.0), far, fade)
    }

    private fun body(screen: Raster, t: Int, px: Float, py: Float, camera: Camera, ray: Vec3): Vec3 {
        val a = scene.corners[t * 3]
        val b = scene.corners[t * 3 + 1]
        val c = scene.corners[t * 3 + 2]
        val p = screen.points
        fun edge(i: Int, j: Int) = ((p[i * 3] - px) * (p[j * 3 + 1] - py) - (p[j * 3] - px) * (p[i * 3 + 1] - py)).toDouble()
        fun nearness(i: Int) = if (camera.flat) 1.0 else -p[i * 3 + 2].toDouble()
        val wa = edge(b, c) * nearness(a)
        val wb = edge(c, a) * nearness(b)
        val wc = edge(a, b) * nearness(c)
        val sum = wa + wb + wc
        fun value(of: FloatArray, stride: Int, i: Int) = (wa * of[a * stride + i] + wb * of[b * stride + i] + wc * of[c * stride + i]) / sum
        fun vector(of: FloatArray) = Vec3(value(of, 3, 0), value(of, 3, 1), value(of, 3, 2))

        val at = vector(scene.places)
        val smooth = vector(scene.normals).unit()
        val surface = SURFACES[scene.surfaces[t].toInt()]
        val pixel = camera.height / screen.h * SAMPLES * (if (camera.flat) 1.0 else (at - camera.eye).length / camera.distance)
        val normal = relief(t, smooth, surface, value(scene.uvs, 2, 0), value(scene.uvs, 2, 1), pixel)
        return lit(at, normal, vector(scene.colours).tinted(surface.colour(value(scene.uvs, 2, 0), value(scene.uvs, 2, 1))), ray, surface.roughness, surface.metal, smooth)
    }

    /** Tilts the normal by the slope of the material's own fine relief. */
    private fun relief(t: Int, normal: Vec3, surface: Surface, u: Double, v: Double, pixel: Double): Vec3 {
        val a = scene.corners[t * 3]
        val b = scene.corners[t * 3 + 1]
        val c = scene.corners[t * 3 + 2]
        val e1 = scene.place(b) - scene.place(a)
        val e2 = scene.place(c) - scene.place(a)
        val u1 = (scene.uvs[b * 2] - scene.uvs[a * 2]).toDouble()
        val v1 = (scene.uvs[b * 2 + 1] - scene.uvs[a * 2 + 1]).toDouble()
        val u2 = (scene.uvs[c * 2] - scene.uvs[a * 2]).toDouble()
        val v2 = (scene.uvs[c * 2 + 1] - scene.uvs[a * 2 + 1]).toDouble()
        val spread = u1 * v2 - u2 * v1
        if (abs(spread) < 1e-12) return normal
        val alongU = (e1 * v2 - e2 * v1) * (1 / spread)
        val alongV = (e2 * u1 - e1 * u2) * (1 / spread)
        val step = max(0.0003, pixel / 2)
        val here = surface.height(u, v, pixel)
        val du = (surface.height(u + step, v, pixel) - here) / step
        val dv = (surface.height(u, v + step, pixel) - here) / step
        return (normal - alongU * (du / (alongU dot alongU)) - alongV * (dv / (alongV dot alongV))).unit()
    }

    private fun lit(at: Vec3, n: Vec3, colour: Vec3, ray: Vec3, roughness: Double, metal: Double, smooth: Vec3 = n): Vec3 {
        val view = -ray
        val nv = max(1e-3, n dot view)
        val diffuse = colour * (1 - metal)
        val shine = mix(Vec3(0.04, 0.04, 0.04), colour, metal)
        val lifted = at + smooth * 0.004

        fun direct(toward: Vec3, power: Vec3): Vec3 {
            val nl = n dot toward
            if (nl <= 0) return Vec3.ZERO
            val half = (toward + view).unit()
            val nh = max(0.0, n dot half)
            val alpha = roughness * roughness
            val spread = nh * nh * (alpha * alpha - 1) + 1
            val glints = alpha * alpha / (PI * spread * spread)
            val masking = 0.5 / (nl * sqrt(nv * nv * (1 - alpha * alpha) + alpha * alpha) + nv * sqrt(nl * nl * (1 - alpha * alpha) + alpha * alpha))
            val fresnel = (1 - max(0.0, view dot half)).pow(5)
            val gloss = mix(shine, Vec3(1.0, 1.0, 1.0), fresnel) * (glints * masking * PI)
            return ((diffuse + gloss) * nl).tinted(power)
        }

        var open = 0.0
        var whole = 0.0
        for ((toward, map) in dome) {
            val facing = 0.35 + (smooth dot toward)
            if (facing <= 0) continue
            whole += facing
            open += facing * map.lit(lifted, 0.006, 0)
        }
        val air = if (whole == 0.0) 1.0 else 0.15 + 0.85 * open / whole
        val mirror = ray - n * (2 * (ray dot n))
        fun around(d: Vec3) = mix(light.bounce, light.sky, smooth(-0.8, 0.8, d.y))
        val grazing = (1 - nv).pow(5) * (1 - roughness)
        var sum = (diffuse.tinted(around(n)) + mix(shine, Vec3(1.0, 1.0, 1.0), grazing).tinted(around(mirror)) * (1 - 0.6 * roughness)) * air
        val shadow = if ((smooth dot light.sun) > 0) sun.lit(lifted, 0.003, 1) else 0.0
        if (shadow > 0) sum += direct(light.sun, light.sunColour) * shadow
        light.flare?.let {
            val d = it.at - at
            sum += direct(d.unit(), it.power * (1 / (d dot d)))
        }
        return sum
    }

    private fun Vec3.tinted(o: Vec3) = Vec3(x * o.x, y * o.y, z * o.z)

    private companion object {
        val SURFACES = Surface.entries.toTypedArray()
    }
}

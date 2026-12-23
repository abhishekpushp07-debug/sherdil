package app.sherdil.game.bake

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.MeshBuilder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Three additions in bind space. The Android renderer draws a prefix of the combined mesh. */
internal fun fieldPack(level: Int): Mesh {
    val mesh = MeshBuilder()
    val cloth = Vec3(.120, .119, .058)
    val edge = Vec3(.042, .044, .021)
    val web = Vec3(.179, .157, .081)
    val metal = Vec3(.054, .056, .050)

    // Lift the yoke with the shoulders. A little spine motion keeps the bottom of the
    // pack against the tunic during a turn. Stitching uses the same weights as the fabric.
    fun point(p: Vec3, n: Vec3, c: Vec3): Int {
        val flex = .32 * smooth(1.31, 1.03, p.y)
        val skin = listOf(Bone.CHEST.ordinal to 1.0 - flex, Bone.SPINE.ordinal to flex)
        return mesh.vertex(p, n, p.x, p.y, c, skin)
    }

    fun join(a: IntArray, b: IntArray, material: Surface) {
        for (i in a.indices) {
            val j = (i + 1) % a.size
            mesh.triangle(material, a[i], a[j], b[j])
            mesh.triangle(material, a[i], b[j], b[i])
        }
    }

    fun caps(a: IntArray, b: IntArray, material: Surface) {
        for (i in 1 until a.lastIndex) {
            mesh.triangle(material, a[0], a[i + 1], a[i])
            mesh.triangle(material, b[0], b[i], b[i + 1])
        }
    }

    // Padded panels have a wide folded edge and narrower light-catching outer seam.
    fun pad(x: Double, y: Double, z: Double, w: Double, h: Double, d: Double, dye: Vec3) {
        fun layer(scale: Double, depth: Double, tilt: Double, shade: Double): IntArray {
            val corners = listOf(-.70 to -1.0, .70 to -1.0, 1.0 to -.74, 1.0 to .74,
                .70 to 1.0, -.70 to 1.0, -1.0 to .74, -1.0 to -.74)
            return IntArray(8) { i ->
                val (u, v) = corners[i]
                val p = Vec3(x + u * w * .5 * scale, y + v * h * .5 * scale, z + d * depth)
                point(p, Vec3(u * u * u, v * v * v, tilt).unit(), dye * (shade + .06 * v))
            }
        }
        val inside = layer(.81, .0, -.65, .46)
        val hem = layer(1.0, .44, .15, .76)
        val rim = layer(.96, .86, .7, 1.18)
        val outside = layer(.80, 1.0, 3.4, .86)
        join(inside, hem, Surface.CANVAS)
        join(hem, rim, Surface.CANVAS)
        join(rim, outside, Surface.CANVAS)
        caps(inside, outside, Surface.CANVAS)
    }

    fun tab(x: Double, y: Double, z: Double, width: Double, height: Double, c: Vec3) {
        fun loop(at: Double) = IntArray(4) { i ->
            val dx = if (i == 0 || i == 3) -width / 2 else width / 2
            val dy = if (i < 2) -height / 2 else height / 2
            point(Vec3(x + dx, y + dy, at), -Vec3.FORWARD, c * if (dy > .0) 1.14 else .84)
        }
        val a = loop(z - .012)
        val b = loop(z)
        join(a, b, Surface.WEBBING)
        caps(a, b, Surface.WEBBING)
    }

    when (level) {
        1 -> {
            pad(.0, 1.242, .123, .310, .358, .118, cloth)
            pad(.0, 1.333, .188, .296, .136, .073, web)
            pad(.0, 1.169, .191, .218, .139, .091, cloth)
            tab(.0, 1.203, .284, .174, .011, edge)
            tab(-.064, 1.185, .286, .012, .035, metal)
            for (side in listOf(-1, 1)) {
                val strap = side * .088
                tab(strap, 1.318, .266, .025, .121, edge)
                tab(strap, 1.277, .274, .040, .042, metal)
                tab(strap, 1.277, .277, .020, .028, web)
                tab(strap, 1.248, .277, .023, .035, edge)
                pad(side * .091, 1.397, .110, .058, .091, .056, edge)
            }
        }
        2 -> for (side in listOf(-1, 1)) {
            val x = side * .165
            pad(x, 1.193, .159, .091, .238, .091, cloth)
            pad(x, 1.254, .158, .094, .075, .098, web)
            tab(x, 1.222, .261, .022, .086, edge)
            tab(x, 1.20, .265, .028, .021, metal)
        }
        3 -> {
            // A horizontal bedroll clipped under the bottom webbing, with two cinch bands.
            fun loop(x: Double, radius: Double, c: Vec3) = IntArray(12) { i ->
                val angle = i * PI / 6
                val n = Vec3(.0, cos(angle), sin(angle))
                point(Vec3(x, 1.027, .204) + n * radius, n, c)
            }
            val wool = Vec3(.112, .128, .114)
            val a = loop(-.225, .053, edge)
            var ring = a
            for (x in listOf(-.212, -.149, -.148, -.120, -.119, .119, .120, .148, .149, .212)) {
                val band = kotlin.math.abs(x) in .120.. .148
                val next = loop(x, if (band) .075 else .071, if (band) edge else wool)
                join(ring, next, Surface.CANVAS)
                ring = next
            }
            val b = loop(.225, .053, edge)
            join(ring, b, Surface.CANVAS)
            caps(a, b, Surface.CANVAS)
            for (side in listOf(-1, 1)) tab(side * .134, 1.092, .239, .024, .093, edge)
        }
        else -> error("Unknown pack component $level")
    }
    return mesh.build()
}

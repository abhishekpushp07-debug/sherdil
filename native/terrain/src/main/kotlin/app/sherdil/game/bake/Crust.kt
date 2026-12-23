package app.sherdil.game.bake

import java.util.Random
import kotlin.math.ceil
import kotlin.math.sin

/** Pieces of the raised snow edge left by boots, wheels and wind, in one static draw. */
internal fun trailCrust(): Geometry {
    val mesh = Geometry(153)
    fun drift(side: Int, start: Double, end: Double, depth: Double) {
        // The flat tongue on the meadow side blends back beneath the ground.
        // Each patch closes below the incline on all four edges.
        val random = Random((start * 100).toLong() * 31013L + side)
        val steps = ceil((end - start) / .18).toInt()
        val origin = mesh.size
        for (i in 0..steps) {
            val z = start + (end - start) * i / steps
            val x = nightRoute(z)
            val taper = minOf(1.0, i * .39, (steps - i) * .39)
            val toe = 1.15 + .103 * sin(z * 3.2) + .15 * random.nextDouble()
            val width = (.38 + .28 * random.nextDouble()) * (.57 + .43 * taper)
            val rise = if (taper == 0.0) -.018
                else depth * taper * (.59 + .20 * sin(z * 4.8) + .31 * random.nextDouble())
            fun ridge(u: Double, height: Double, tint: Int) {
                mesh.vertex((x + side * (toe + u * width)).toFloat(),
                    (nightLevel(z) + height).toFloat(), z.toFloat(), tint)
            }
            // Share the terrain shader and the same world-space scans. The sun from
            // the west grazes opposite faces on the two banks. The centre keeps frost.
            ridge(.0, -.022, 0x68665F)
            ridge(.12, rise * .33, if (side > 0) 0x988E98 else 0x706A79)
            ridge(.26 + random.nextDouble() * .23, rise, 0xABCDE7)
            ridge(.73, rise * .37, if (side > 0) 0x8798AE else 0xACBCDA)
            ridge(1.0, -.021, 0x939EAD)
            if (i == 0) continue
            for (j in 0..3) {
                val a = origin + (i - 1) * 5 + j
                val b = if (side > 0) a + 5 else a + 1
                val c = if (side > 0) a + 1 else a + 5
                mesh.face(a, b, c)
                mesh.face(a + 6, c, b)
            }
        }
    }
    drift(1,121.1,122.67,.047)
    drift(-1,124.15,125.77,.053)
    drift(1,125.08,125.96,.035)
    drift(-1,127.3,129.25,.065)
    drift(1,129.65,132.62,.063)
    drift(-1,132.88,134.72,.058)
    drift(1,134.07,135.38,.043)
    drift(-1,137.01,139.74,.069)
    drift(1,138.93,141.57,.054)
    return mesh
}

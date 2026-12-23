package app.sherdil.game.bake

import app.sherdil.game.ridges.RidgeMesh
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Distant firs face the basin. No camera tracking or per-frame work. */
internal fun treeline(foothills: RidgeMesh): Geometry {
    val trees = Geometry(232)
    val p = foothills.positions
    val faces = foothills.indices
    val random = Random(16054L)
    // KashmirRidges joins successive rings with pairs of triangles. The third
    // index of the first face starts ring 1, and the last ring is a buried skirt.
    val columns = faces[2].toInt() and 65535
    val crest = p.size / (3 * columns) - 2
    for (cell in (crest / 4 * columns) until crest * columns) {
        val face = 6 * cell + if (random.nextBoolean()) 3 else 0
        val a = 3 * (faces[face].toInt() and 65535)
        val b = 3 * (faces[face + 1].toInt() and 65535)
        val c = 3 * (faces[face + 2].toInt() and 65535)
        // Barycentric anchors follow the same diagonal as the rendered slope.
        val u = .09f + .74f * random.nextFloat()
        val v = .08f + (.84f - u) * random.nextFloat()
        val w = 1f - u - v
        fun point(axis: Int) = u * p[a + axis] + v * p[b + axis] + w * p[c + axis]
        val x = point(0)
        val z = point(2)
        val grove = .60f * sin(.13f * x + sin(.18f * z)) + .54f * cos(.17f * z + sin(.23f * x)) +
            .35f * sin(.39f * x + .31f * z)
        val r = hypot(x - 80f, z - 110f)
        val tx = (110f - z) / r
        val tz = (x - 80f) / r
        // Sheltered stands continue down into the gullies. Gaps on exposed
        // spurs extend up to the skyline, breaking up both forest edges.
        val shelter = .54f * sin(18f * tx + 10f * tz) + .47f * cos(19f * tz - 15f * tx) +
            .35f * sin(51f * tx + 34f * tz)
        val uphill = (cell / columns + v) / crest
        val cover = ((uphill - .23f) * 2.25f).coerceIn(0f, 1f)
        if (random.nextFloat() > cover * (.60f + .43f * grove + .55f * shelter)) continue

        val height = (3.15f + 3.8f * random.nextFloat() + .6f * grove) * (.77f + .23f * cover)
        val width = height * (.18f + .14f * random.nextFloat())
        val lean = height * .13f * (random.nextFloat() - .5f)
        val base = point(1) - maxOf(.35f, .11f * height)
        val flip = random.nextBoolean()

        // The ridge's green channel carries slope light. West-facing needles
        // pick up a warmer rim while the foot stays in the collective shade.
        val green = foothills.colors
        val light = u * green[a + 1] + v * green[b + 1] + w * green[c + 1]
        val sun = ((light - .046f) * 13f + .14f * tz + .25f * random.nextFloat()).coerceIn(0f, 1f)
        val start = trees.size
        for (corner in 0..3) {
            val crown = corner >= 2
            val right = corner % 2 == 1
            val side = if (right) 1f else -1f
            val offset = side * width + if (crown) lean else 0f
            val edge = side * (-.88f * tx - .20f * tz)
            val tint = if (crown) .28f + .62f * sun + .20f * edge else .21f * sun
            val red = (26f + 65f * tint).toInt()
            val g = (46f + 68f * tint).toInt()
            val blue = (45f + 29f * tint).toInt()
            trees.vertex(
                x + offset * tx, if (crown) base + height else base, z + offset * tz,
                (red shl 16) or (g shl 8) or blue,
                if (right == flip) 0f else 1f, if (crown) 0f else 1f,
            )
        }
        trees.face(start, start + 1, start + 2)
        trees.face(start + 1, start + 3, start + 2)
    }
    return trees
}

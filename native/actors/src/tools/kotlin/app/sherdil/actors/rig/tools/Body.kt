package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*

/** The parts of the dressed man by name, each a set of closed surfaces in the sculpted attitude. They are sculpted side by side. */
val PARTS: Map<String, Mesh> by lazy {
    mapOf<String, () -> Mesh>(
        "jacket" to { sculpted(listOf(JACKET_PIECE)) },
        "trousers" to { sculpted(listOf(TROUSERS_PIECE)) },
        "boot right" to { sculpted(BOOT_PIECES.filter { it.name.endsWith("right") }) { bootTrim(Side.RIGHT) } },
        "boot left" to { sculpted(BOOT_PIECES.filter { it.name.endsWith("left") }) { bootTrim(Side.LEFT) } },
        "glove right" to { sculpted(GLOVE_PIECES.take(1)) },
        "glove left" to { sculpted(GLOVE_PIECES.drop(1)) },
        "head" to { sculpted(HEAD_PIECES) },
        "gaiter" to { sculpted(listOf(GAITER_PIECE)) },
        "helmet" to { sculpted(listOf(HELMET_PIECE)) { helmetTrim() } },
    ).entries.parallelStream().map { it.key to it.value() }.toList().toMap()
}

private val WORN_OVER = setOf("gaiter", "helmet")

/** The dressed man, bareheaded. */
val BODY: Mesh by lazy { merged(PARTS.filterKeys { it !in WORN_OVER }.values) }
val GAITER: Mesh by lazy { PARTS.getValue("gaiter") }
val HELMET: Mesh by lazy { PARTS.getValue("helmet") }

/**
 * What every soldier wears before he picks anything up, without the skin and hair under his helmet and gaiter.
 * A phone gets 18,000 triangles for him with all his kit: about 14,000 for these clothes and 4,000 for carrier, belt, pouches and pack.
 */
val SOLDIER: List<Mesh> by lazy {
    val head = PARTS.getValue("head").without { p -> minOf(GAITER_FIELD.at(p), HELMET_PIECE.field.at(p), JACKET.at(p)) < -0.0015 }
    listOf(merged(PARTS.filterKeys { it != "head" && it !in WORN_OVER }.values + head), GAITER, HELMET)
}

/** Leaves out the triangles whose three corners are all [hidden]. */
fun Mesh.without(hidden: (Vec3) -> Boolean): Mesh {
    val gone = BooleanArray(vertices) { hidden(Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble())) }
    val left = parts.mapValues { (_, all) -> (all.indices step 3).filter { t -> (0..2).any { !gone[all[t + it]] } }.flatMap { t -> (0..2).map { all[t + it] } } }
    val old = left.values.flatten().distinct()
    val new = old.withIndex().associate { (i, v) -> v to i }
    fun floats(of: FloatArray, n: Int) = FloatArray(old.size * n) { of[old[it / n] * n + it % n] }
    return Mesh(
        floats(places, 3), floats(normals, 3), floats(uvs, 2), floats(colours, 3), IntArray(old.size * 4) { joints[old[it / 4] * 4 + it % 4] }, floats(weights, 4),
        left.filterValues { it.isNotEmpty() }.mapValues { (_, all) -> IntArray(all.size) { new.getValue(all[it]) } },
    )
}

private val BODY_PIECES = listOf(JACKET_PIECE, TROUSERS_PIECE) + BOOT_PIECES + GLOVE_PIECES + HEAD_PIECES

internal fun sculpted(pieces: List<Piece>, trim: MeshBuilder.() -> Unit = {}) = MeshBuilder().apply {
    val near = (BODY_PIECES + pieces).distinct()
    for (piece in pieces) sculpt(piece) { at, normal -> openness(near, at, normal) }
    trim()
}.build()

/** How open a place is to the sky around it, from the cloth close by. */
private fun openness(near: List<Piece>, p: Vec3, normal: Vec3): Double {
    var closed = 0.0
    var share = 0.5
    for (step in STEPS) {
        val at = p + normal * step
        var room = step
        for (piece in near) if (piece.holds(at, step)) room = minOf(room, piece.field.at(at))
        closed += share * (1 - (room / step).coerceIn(0.0, 1.0))
        share *= 0.6
    }
    return 1 - 0.7 * closed.coerceAtMost(1.0)
}

private val STEPS = doubleArrayOf(0.008, 0.02, 0.05)

private fun Piece.holds(p: Vec3, margin: Double) =
    p.x > low.x - margin && p.y > low.y - margin && p.z > low.z - margin && p.x < high.x + margin && p.y < high.y + margin && p.z < high.z + margin

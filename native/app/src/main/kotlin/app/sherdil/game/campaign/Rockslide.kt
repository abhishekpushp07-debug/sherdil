package app.sherdil.game.campaign

import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The east spur sheds a face across the road. Time is the chapter's fixed 30 Hz clock. */
internal object Rockslide {
    const val LEDGE = 2.85
    const val IMPACT = 37

    private data class Place(val x: Double, val north: Double)
    private data class Piece(
        val start: Place,
        val strike: Place,
        val rest: Place,
        val scale: Double,
        val aboveGround: Double,
        val release: Int,
        val drop: Int,
        val rollOut: Int,
        val tilt: Double,
    )

    // The buttress is east of the road. The lower stones leave the top of the ledge exposed.
    private val cliffRocks = listOf(
        Triple(11.8, 41.6, 3.47), Triple(13.6, 43.1, 2.58), Triple(12.4, 45.1, 2.19),
        Triple(9.45, 44.17, 2.40), Triple(7.52, 43.65, 1.31), Triple(9.3, 46.0, 1.63),
    )
    private val pieces = listOf(
        Piece(Place(10.1, 40.9), Place(2.55, 39.45), Place(.0, 39.0), 3.1, 4.1, 3, IMPACT - 3, 32, .93),
        Piece(Place(10.85, 42.3), Place(4.85, 40.28), Place(3.0, 40.0), 1.8, 4.75, 10, 33, 32, 1.34),
        Piece(Place(9.65, 40.15), Place(4.1, 38.7), Place(2.22, 37.76), .68, 3.54, 0, 26, 24, 1.65),
        Piece(Place(10.25, 39.85), Place(1.8, 38.6), Place(-2.0, 38.35), .52, 3.82, 4, 29, 29, 1.91),
        Piece(Place(11.14, 42.95), Place(6.24, 40.94), Place(4.82, 41.1), .79, 4.48, 16, 34, 24, 1.24),
    )
    private val rim by lazy {
        val mesh = airborneRock()
        val vertices = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
        List(mesh.count) { index ->
            val offset = index * 20
            vertices.getFloat(offset) to vertices.getFloat(offset + 4)
        }.distinct()
    }

    fun cliff(out: SceneSink) {
        for ((x, north, scale) in cliffRocks) out.put(Feature.ROCK, x, north, scale)
    }

    fun scene(ticks: Int, out: SceneSink) {
        cliff(out)
        for (piece in pieces) draw(piece, ticks.coerceAtLeast(0), out)
    }

    private fun draw(piece: Piece, tick: Int, out: SceneSink) {
        val age = tick - piece.release
        if (age >= piece.drop + piece.rollOut) {
            out.put(Feature.ROCK, piece.rest.x, piece.rest.north, piece.scale)
            return
        }
        val position: Place
        val roll: Double
        val clearance: Double
        if (age < piece.drop) {
            val t = age.coerceAtLeast(0).toDouble() / piece.drop
            // The plate peels away before accelerating down the face.
            val travel = t * (.35 + .65 * t)
            position = mix(piece.start, piece.strike, travel)
            roll = piece.tilt * t * (.5 + .5 * t)
            clearance = piece.aboveGround * (1.0 - t * t)
        } else {
            val t = (age - piece.drop).toDouble() / piece.rollOut
            val remaining = (1.0 - t) * (1.0 - t)
            position = mix(piece.strike, piece.rest, 1.0 - remaining)
            roll = piece.tilt * remaining * cos(1.35 * PI * t)
            clearance = .2 * piece.scale * remaining * abs(sin(2 * PI * t))
        }
        // Match rockTransform's pivot and let the lowest point on the actual mesh meet the ground.
        out.elevated(Feature.ROCK, position.x, position.north, piece.scale, clearance + support(piece.scale, roll), roll)
    }

    private fun support(scale: Double, roll: Double): Double {
        if (roll == .0) return .0
        val c = cos(roll)
        val s = sin(roll)
        val bottom = .58 * (1.0 - c) + rim.minOf { (x, y) -> x * s + y * c }
        return scale * (-bottom).coerceAtLeast(0.0)
    }

    private fun mix(from: Place, to: Place, t: Double) = Place(
        from.x + (to.x - from.x) * t,
        from.north + (to.north - from.north) * t,
    )
}

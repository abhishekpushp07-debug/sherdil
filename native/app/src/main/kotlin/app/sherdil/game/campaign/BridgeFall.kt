package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

internal enum class BridgePiece { BANKS, SOUTH_HALF, NORTH_HALF, CABLE, SOUTH_TAIL, NORTH_TAIL, LAMP, GLOW, GLASS, SCREE }

private const val HINGE_HEIGHT = .22
private const val HALF_SPAN = (BRIDGE_NORTH_BANK - BRIDGE_SOUTH_BANK) / 2.0
private const val SPAN_CENTRE = (BRIDGE_NORTH_BANK + BRIDGE_SOUTH_BANK) / 2.0
private const val GLASS_TICKS = 20
private val oak = Ink(0x725139, 40)
private val oldWood = Ink(0x51392b, 40)
private val paleWood = Ink(0xae794e, 40)
private val stone = Ink(0x544c44, 60)
private val band = Ink(0x373032)
private val rope = Ink(0xb48b5f)
private val brightGlass = Ink(0xffcd78)
private val shardGlass = Ink(0xffdda5)
private val lampKey = Ink(0xff9e42)
private val wickLight = Ink(0xffefb8)

private val bridgeMeshes by lazy {
    Array(BridgePiece.entries.size) { index ->
        PropMesh().apply {
            when (BridgePiece.entries[index]) {
                BridgePiece.BANKS -> banks()
                BridgePiece.SOUTH_HALF -> deck(-1.0)
                BridgePiece.NORTH_HALF -> deck(1.0)
                BridgePiece.CABLE -> cable()
                BridgePiece.SOUTH_TAIL -> tails(-1.0)
                BridgePiece.NORTH_TAIL -> tails(1.0)
                BridgePiece.LAMP -> lantern()
                BridgePiece.GLOW -> glow()
                BridgePiece.GLASS -> shard()
                BridgePiece.SCREE -> scree()
            }
        }.batch()
    }
}

internal fun bridgePiece(kind: BridgePiece): Batch = bridgeMeshes[kind.ordinal]

/** Age is in simulation ticks. The caller consumes the column-major matrix before the next draw. */
internal inline fun forEachBridgePart(age: Int, matrix: FloatArray, draw: (BridgePiece) -> Unit) {
    bridgeMatrix(matrix, .0, SPAN_CENTRE, .0)
    draw(BridgePiece.BANKS)
    draw(BridgePiece.SCREE)

    bridgeMatrix(matrix, .0, BRIDGE_SOUTH_BANK, HINGE_HEIGHT, -fallAngle(age, 19, 79.0))
    draw(BridgePiece.SOUTH_HALF)
    if (age >= ROPE_TICK) draw(BridgePiece.SOUTH_TAIL)
    bridgeMatrix(matrix, .0, BRIDGE_NORTH_BANK, HINGE_HEIGHT, fallAngle(age, 20, 82.0))
    draw(BridgePiece.NORTH_HALF)
    if (age >= ROPE_TICK) draw(BridgePiece.NORTH_TAIL)
    if (age < ROPE_TICK) {
        bridgeMatrix(matrix, .0, SPAN_CENTRE, .0)
        draw(BridgePiece.CABLE)
    }

    bridgeMatrix(matrix, LAMP_EAST, LAMP_NORTH, .0)
    draw(BridgePiece.LAMP)
    if (age < LAMP_TICK) {
        draw(BridgePiece.GLOW)
    } else if (age - LAMP_TICK < GLASS_TICKS) {
        for (fragment in 0 until 7) {
            scatter(matrix, fragment, age - LAMP_TICK)
            draw(BridgePiece.GLASS)
        }
    }
}

private fun bridgeMatrix(matrix: FloatArray, east: Double, north: Double, height: Double, pitch: Double = .0) {
    val c = cos(pitch).toFloat()
    val s = sin(pitch).toFloat()
    matrix.fill(0f)
    matrix[0] = 1f
    matrix[5] = c
    matrix[6] = s
    matrix[9] = -s
    matrix[10] = c
    matrix[12] = (80.0 + east).toFloat()
    matrix[13] = height.toFloat()
    matrix[14] = (430.0 - north).toFloat()
    matrix[15] = 1f
}

private fun fallAngle(age: Int, fallTicks: Int, restDegrees: Double): Double {
    val ageSinceCut = age - ROPE_TICK
    if (ageSinceCut <= 0) return .0
    val nearVertical = Math.toRadians(86.0)
    if (ageSinceCut <= fallTicks) {
        val t = ageSinceCut.toDouble() / fallTicks
        return nearVertical * t * t * (3.0 - 2.0 * t)
    }
    val rest = Math.toRadians(restDegrees)
    val seconds = (ageSinceCut - fallTicks) / 30.0
    if (seconds >= 2.6) return rest
    val frequency = if (fallTicks == 19) 6.0 else 6.8
    val damping = 1.85
    val phase = seconds * frequency
    // Start the return with zero angular velocity, like the end of the falling arc.
    val swing = cos(phase) + damping / frequency * sin(phase)
    return rest + (nearVertical - rest) * exp(-damping * seconds) * swing
}

private fun scatter(matrix: FloatArray, fragment: Int, age: Int) {
    val side = fragment - 3
    val seconds = age / 30.0
    val east = LAMP_EAST + .045 * side + .34 * side * seconds
    val north = LAMP_NORTH + .10 * sin(fragment * 2.2) + .93 * sin(fragment * 2.0) * seconds
    val height = LAMP_HEIGHT + (.58 + .14 * fragment) * seconds - 4.9 * seconds * seconds
    bridgeMatrix(matrix, east, north, height, .79 * fragment + seconds * (4.9 + .59 * fragment))
}

private fun PropMesh.banks() {
    for (bank in listOf(-1.0, 1.0)) {
        for (course in 0..2) {
            val z = bank * (HALF_SPAN + .15 + .26 * course)
            for (pier in listOf(-1.32, 1.32)) {
                box(pier, .008, z, .52 + .08 * course, .17, .28, stone.shade(.94 + .035 * course))
            }
        }
        val anchor = bank * (HALF_SPAN + .11)
        box(.0, .08, anchor, 3.00, .16, .25, oldWood)
        for (board in 0..3) {
            box(.0, .143, bank * (HALF_SPAN + .27 + .20 * board), 2.86, .083, .176,
                oak.shade(if (board % 2 == 0) 1.08 else .94))
        }
        for (east in listOf(-1.43, 1.43)) {
            box(east, .19, anchor, .157, 1.04, .16, oak)
            box(east, 1.23, anchor, .194, .06, .19, paleWood)
            val inner = Point(east * .98, .28, anchor + bank * .48)
            shaft(inner, Point(east, .83, anchor), .039, .043, oldWood, 5)
            box(east, .12, bank * HALF_SPAN, .22, .19, .18, band)
        }
    }
}

private fun PropMesh.scree() {
    val texture = Random(691)
    val slate = Ink(0x666e70, 80)
    val riverStone = Ink(0x827568, 80)
    for (bank in listOf(-1.0, 1.0)) for (end in listOf(-1.0, 1.0)) {
        // Leave the deck approach clear. Gather smaller stones among the
        // chipped shoulders and continue them down the short ends of the cut.
        for (i in 0..5) {
            val x = end * (2.15 + .48 * i + texture.nextDouble(-.09, .09))
            val z = bank * (HALF_SPAN + texture.nextDouble(.02, .28))
            val width = (.17 + .038 * i) * texture.nextDouble(.8, 1.1)
            val colour = (if (i % 2 == 0) slate else riverStone).shade(texture.nextDouble(.80, 1.14))
            rockChip(x, -.13, z, width, texture.nextDouble(.18, .41), colour)
        }
        for (i in 0..3) {
            val x = end * (5.02 + texture.nextDouble(-.07, .06))
            val z = bank * (.32 + .45 * i + texture.nextDouble(-.12, .12))
            val radius = texture.nextDouble(.16, .30)
            val colour = (if (i % 3 == 0) stone else slate).shade(texture.nextDouble(.86, 1.22))
            rockChip(x, texture.nextDouble(-.26, -.12), z, radius, texture.nextDouble(.24, .39), colour)
        }
    }
}

private fun PropMesh.rockChip(x: Double, base: Double, z: Double, radius: Double, height: Double, colour: Ink) {
    val skirt = arrayOf(
        Point(x - radius, base, z - .34 * radius),
        Point(x + .42 * radius, base, z - .88 * radius),
        Point(x + .92 * radius, base, z + .19 * radius),
        Point(x - .33 * radius, base, z + .71 * radius),
    )
    val brow = arrayOf(
        Point(x - .62 * radius, base + height * .52, z - .20 * radius),
        Point(x + .26 * radius, base + height * .65, z - .54 * radius),
        Point(x + .57 * radius, base + height * .71, z + .18 * radius),
        Point(x - .19 * radius, base + height * .44, z + .55 * radius),
    )
    val crown = Point(x + .18 * radius, base + height, z - .14 * radius)
    for (i in skirt.indices) {
        val next = (i + 1) % skirt.size
        quad(skirt[i], brow[i], brow[next], skirt[next], colour.shade(.76 + .054 * i))
        triangle(brow[i], crown, brow[next], colour.shade(.92 + .052 * i))
    }
}

private fun PropMesh.deck(direction: Double) {
    for (east in listOf(-.99, .99)) {
        box(east, -.16, direction * HALF_SPAN / 2.0, .172, .15, HALF_SPAN - .06, oldWood)
    }
    for (i in 0..9) {
        val z = direction * (i + .5) * HALF_SPAN / 10
        val deckColour = oak.shade(.88 + (i * 7 % 11) * .034)
        box(.0, -.04, z, BRIDGE_HALF_WIDTH * 2, .09, .166, deckColour)
        box(.17 * sin(i * 4.0), .05, z, 1.55, .006, .012, paleWood.shade(.83))
        for (east in listOf(-.99, .99)) box(east, .05, z, .026, .011, .026, band)
    }
    for (east in listOf(-ROPE_EAST, ROPE_EAST)) {
        box(east, -.068, direction * .99, .124, .13, 1.93, oldWood)
        box(east, .025, direction * .88, .102, .86, .114, oak)
        box(east, .79, direction * .88, .127, .057, .131, band)
    }
    shaft(Point(-1.00, -.133, direction * .17), Point(1.0, -.133, direction * 1.79), .046, .04, oak, 5)
}

private fun cableHeight(z: Double) = ROPE_HEIGHT + .19 * (z / HALF_SPAN) * (z / HALF_SPAN)

private fun PropMesh.cable() {
    for (east in listOf(-ROPE_EAST, ROPE_EAST)) for (n in 0 until 12) {
        val z = -HALF_SPAN + n * HALF_SPAN / 6
        val end = z + HALF_SPAN / 6
        shaft(Point(east, cableHeight(z), z), Point(east, cableHeight(end), end), .027, .027, rope, 6)
    }
}

private fun PropMesh.tails(direction: Double) {
    for (east in listOf(-ROPE_EAST, ROPE_EAST)) {
        val at = Point(east, cableHeight(HALF_SPAN) - HINGE_HEIGHT, .0)
        val waist = Point(east, cableHeight(1.10) - HINGE_HEIGHT, direction * .90)
        val end = Point(east + .078, .58, direction * 1.74)
        shaft(at, waist, .028, .026, rope, 6)
        shaft(waist, end, .026, .024, rope, 6)
        shaft(end, Point(end.x + .12, .46, direction * 1.81), .019, .009, paleWood, 5)
    }
}

private fun PropMesh.lantern() {
    val mast = -1.63
    box(mast, .0, .0, .36, .17, .34, stone)
    box(mast, .11, .0, .135, 2.59, .139, oldWood)
    box(mast / 2.0, 2.62, .0, 1.78, .103, .115, oak)
    shaft(Point(mast, 2.18, .0), Point(mast + .59, 2.65, .0), .044, .044, oak, 5)
    shaft(Point(.0, 2.63, .0), Point(.0, LAMP_HEIGHT + .19, .0), .024, .019, band, 6)
    box(.0, LAMP_HEIGHT + .146, .0, .39, .069, .34, band)
    box(.0, LAMP_HEIGHT - .218, .0, .345, .078, .304, band)
    for (east in listOf(-.143, .143)) for (z in listOf(-.125, .125)) {
        shaft(Point(east, LAMP_HEIGHT - .175, z), Point(east, LAMP_HEIGHT + .16, z), .020, .015, band, 5)
    }
}

private fun PropMesh.glow() {
    box(.0, LAMP_HEIGHT - .155, .0, .255, .302, .229, lampKey)
    box(.0, LAMP_HEIGHT - .108, .0, .268, .208, .246, brightGlass)
    box(.0, LAMP_HEIGHT - .046, .0, .152, .145, .254, wickLight)
}

private fun PropMesh.shard() {
    val a = Point(-.041, -.024, .004)
    val b = Point(.037, -.038, -.005)
    val c = Point(.012, .064, .018)
    val tip = Point(-.012, .003, -.020)
    triangle(a, b, c, shardGlass)
    triangle(b, tip, c, brightGlass)
    triangle(tip, a, c, brightGlass.shade(.82))
}

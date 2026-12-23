package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun villagerMesh(index: Int, phase: Double?): Batch {
    val wear = villagers[index]
    return PropMesh(yaw = wear.turn).apply { family(wear) }.batch()
}

private enum class Headwear { CAP, WRAP, HAIR }

private data class Wear(
    val height: Double, val width: Double, val stride: Double, val turn: Double, val hem: Double,
    val wool: Int, val trousers: Int, val scarf: Int, val skin: Int, val head: Int, val headwear: Headwear,
)

private val villagers = listOf(
    Wear(1.00, 1.00, .067, .08, .01, 0x736154, 0x474848, 0x865b42, 0xac876e, 0x444547, Headwear.CAP),
    Wear(.91, .92, -.045, -.12, -.06, 0x8c7b61, 0x544b44, 0x66594d, 0x99775d, 0xb9a28a, Headwear.WRAP),
    Wear(.96, .91, .103, -.15, .06, 0x596468, 0x524e4a, 0xa37b52, 0xaa856c, 0x534942, Headwear.HAIR),
    Wear(1.04, 1.05, -.083, .16, -.045, 0x6b7055, 0x454947, 0x575644, 0x93715a, 0x817263, Headwear.CAP),
    Wear(.94, 1.07, .034, .04, -.06, 0x785a58, 0x5b544c, 0x91705c, 0xa47e63, 0x726057, Headwear.WRAP),
    Wear(1.02, .88, -.115, -.06, .12, 0x807561, 0x4c5555, 0x626a63, 0xb38a6b, 0x625e57, Headwear.HAIR),
)

private fun PropMesh.family(wear: Wear) {
    val wool = Ink(wear.wool)
    val trousers = Ink(wear.trousers)
    val scarf = Ink(wear.scarf)
    val skin = Ink(wear.skin)
    val headcloth = Ink(wear.head)
    fun at(x: Double, y: Double, z: Double) = Point(x * wear.width, y * wear.height, z)
    fun pad(x: Double, z: Double) {
        val center = Point(x, .018, z)
        fun edge(index: Int, radius: Double): Point {
            val angle = 2 * PI * index / 10
            return center + Point(.105 * radius * cos(angle), 0.0, .152 * radius * sin(angle))
        }
        repeat(10) { i ->
            triangle(center, edge(i + 1, .67), edge(i, .67), Ink(0x565548))
            quad(edge(i, .67), edge(i + 1, .67), edge(i + 1, 1.0), edge(i, 1.0), Ink(0x817762))
        }
    }
    for (side in listOf(-1, 1)) {
        val x = side * .113
        val stride = side * wear.stride
        val ankle = at(x * 1.1, .137, stride)
        val knee = at(x, .414, stride - .028)
        val thigh = at(x * .84, .762, .012)
        pad(ankle.x, stride - .052)
        shaft(ankle, knee, .066, .089, trousers, 9)
        shaft(knee, thigh, .088, .108, trousers.shade(1.07), 9)
        oval(Point(ankle.x, .082, stride - .057), Point(.089, .069, .155), Ink(0x483d34), 10, 5)
        oval(Point(ankle.x, .035, stride - .058), Point(.090, .024, .157), rubber, 10, 4)

        val shoulder = at(side * .202, 1.353, .019)
        val elbow = at(side * .290, 1.116, -stride * .39)
        val cuff = at(side * .278, .877 + side * .027, -stride * 1.05 - .066)
        shaft(shoulder, elbow, .105, .086, wool, 10)
        shaft(elbow, cuff, .090, .065, wool.shade(.94), 10)
        shaft(cuff + (elbow - cuff) * .13, cuff, .067, .066, wool.shade(.78), 10)
        oval(Point(cuff.x, cuff.y - .048, cuff.z - .006), Point(.048, .083, .043), skin, 8, 5)
        oval(Point(cuff.x - side * .032, cuff.y - .036, cuff.z - .025),
            Point(.024, .045, .028), skin.shade(.92), 7, 4)
    }

    // The wool coat hangs from the shoulder, with alternating folds around the open hem.
    val rings = listOf(
        Point(.289, .558 + wear.hem, .181), Point(.276, .667 + .8 * wear.hem, .166), Point(.219, .99, .154),
        Point(.236, 1.235, .162), Point(.233, 1.367, .133), Point(.101, 1.453, .098),
    )
    fun fold(row: Int, column: Int): Point {
        val ring = rings[row]
        val angle = 2 * PI * column / 16
        val pleat = if (column % 2 == 0) 1.06 else .94
        val gather = if (row < 3) pleat else 1.0
        val hem = if (row == 0) .031 * sin(5 * angle + wear.turn * 8) else 0.0
        val swing = if (row < 3) wear.stride * (.81 - .24 * row) * cos(angle) else 0.0
        return at(ring.x * cos(angle) * gather, ring.y + hem, ring.z * sin(angle) * gather + .019 + swing)
    }
    repeat(16) { index ->
        val variation = .92 + .11 * sin(index * .97) + if (index % 2 == 0) .04 else -.04
        for (row in 0 until rings.lastIndex) {
            val tone = wool.shade(variation * if (row == 0) .91 else 1.0)
            quad(fold(row, index), fold(row + 1, index), fold(row + 1, index + 1),
                fold(row, index + 1), tone)
        }
        triangle(at(0.0, .569 + wear.hem, .019), fold(0, index + 1), fold(0, index), wool.shade(.6))
    }
    shaft(at(.007, 1.018, -.139), at(.007, 1.408, -.098), .012, .011, wool.shade(.64), 5)
    shaft(at(-.167, 1.021, .113), at(-.185, 1.357, .107), .011, .009, wool.shade(1.13), 5)

    val side = if (wear.stride < 0) -1 else 1
    val drape = if (wear.headwear == Headwear.WRAP) .88 else 1.08 + wear.hem
    val loose = if (wear.headwear == Headwear.WRAP) .18 else .117
    oval(at(.0, 1.431, -.006), Point(.132, .094, .120), scarf, 12, 6)
    quad(at(side * .024, 1.463, .111), at(side * (.024 + loose), 1.411, .121),
        at(side * (.064 + loose), drape, .177), at(side * .073, drape + .034, .205), scarf)
    quad(at(side * (.004 + loose), 1.42, .124), at(side * (.024 + loose), 1.411, .125),
        at(side * (.064 + loose), drape, .181), at(side * (.044 + loose), drape + .004, .184), scarf.shade(1.22))
    quad(at(-.081, 1.485, -.075), at(.069, 1.442, -.122), at(.033, 1.204, -.159),
        at(-.081, 1.235, -.166), scarf.shade(1.06))

    oval(at(.0, 1.576, -.013), Point(.111, .147 * wear.height, .116), skin, 13, 8)
    oval(at(.0, 1.564, -.125), Point(.025, .041, .028), skin.shade(1.08), 8, 5)
    for (side in listOf(-1, 1)) {
        if (wear.headwear != Headwear.WRAP) {
            oval(at(side * .112, 1.569, -.014), Point(.021, .039, .034), skin.shade(.9), 8, 5)
        }
        oval(at(side * .051, 1.606, -.114), Point(.021, .007, .011), headcloth.shade(.72), 7, 4)
    }
    when (wear.headwear) {
        Headwear.CAP -> {
            val tall = .069 + wear.width * .006
            oval(at(.0, 1.683, -.002), Point(.123, tall, .122), headcloth, 13, 6)
            oval(at(.0, 1.654, -.003), Point(.127, .025, .124), headcloth.shade(1.17), 13, 5)
        }
        Headwear.WRAP -> {
            oval(at(.0, 1.586, .065), Point(.133, .166, .082), headcloth, 13, 7)
            oval(at(.0, 1.686, .008), Point(.131, .078, .125), headcloth.shade(1.07), 13, 6)
            quad(at(-.111, 1.647, .040), at(-.085, 1.672, -.013),
                at(-.063, 1.412, -.106), at(-.113, 1.42, .047), headcloth.shade(.89))
        }
        Headwear.HAIR -> {
            oval(at(.0, 1.611, .029), Point(.116, .121, .093), headcloth, 13, 7)
            oval(at(-.018, 1.683, -.018), Point(.102, .055, .108), headcloth.shade(1.10), 13, 5)
        }
    }
}

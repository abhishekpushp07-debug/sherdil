package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

internal fun muleMesh(phase: Double?): Batch = PropMesh().apply { mule(MuleMotion(phase)) }.batch()

private const val STANCE = .54
private const val STRIDE = 2.05 / .84

private class MuleMotion(phase: Double?) {
    val cycle = phase?.let { it - floor(it) }
    private val beat = 2 * PI * (cycle ?: .0)
    private val bob = if (cycle == null) .0 else .021 * cos(2 * beat - .75)
    private val shift = .017 * sin(beat)
    private val pitch = if (cycle == null) .0 else .035 * cos(2 * beat + .28)
    private val rock = .032 * sin(beat)
    private val nod = if (cycle == null) .0 else .074 * sin(2 * beat - .58)
    private val c = cos(pitch)
    private val s = sin(pitch)
    private val rc = cos(rock)
    private val rs = sin(rock)
    val tail get() = if (cycle == null) .0 else .14 * sin(beat - .42)

    fun body(at: Point): Point {
        val y = (at.y - .95) * c - (at.z - .10) * s
        val z = .10 + (at.y - .95) * s + (at.z - .10) * c
        return Point(at.x * rc - y * rs + shift, .95 + y * rc + at.x * rs + bob, z)
    }

    fun head(at: Point): Point {
        val y = at.y - 1.28
        val z = at.z + .52
        return body(Point(at.x, 1.28 + y * cos(nod) - z * sin(nod), -.52 + y * sin(nod) + z * cos(nod)))
    }

    fun hoof(side: Int, rear: Boolean): Point {
        val baseZ = if (rear) .44 else -.42
        val baseX = side * if (rear) .219 else .175
        val phase = cycle ?: return Point(baseX, .0, baseZ)
        val offset = if ((side < 0) != rear) .0 else .5
        val p = phase + offset - floor(phase + offset)
        val half = STANCE * STRIDE / 2
        if (p < STANCE) return Point(baseX, .0, baseZ - half + STRIDE * p)

        val t = (p - STANCE) / (1 - STANCE)
        val lift = sin(PI * t).let { it * it }
        // Match the backwards stance velocity on both ends of the airborne return.
        val returnZ = half - 2 * half * t * t * (3 - 2 * t) +
            STRIDE * (1 - STANCE) * t * (1 - t) * (1 - 2 * t)
        return Point(baseX + side * .042 * lift, lift * if (rear) .23 else .26, baseZ + returnZ)
    }
}

private fun PropMesh.mule(motion: MuleMotion) {
    contact(.64, 1.10, .045, -.04, .94)
    val hide = Ink(0x756658)
    val dark = Ink(0x4d433b)
    val muzzle = Ink(0x978e7e)
    fun body(x: Double, y: Double, z: Double) = motion.body(Point(x, y, z))
    fun head(x: Double, y: Double, z: Double) = motion.head(Point(x, y, z))
    oval(body(.0, .99, .10), Point(.321, .344, .67), hide, 13, 7)
    oval(body(.0, 1.025, .49), Point(.32, .33, .32), hide.shade(.89))
    oval(body(.0, 1.01, -.373), Point(.262, .32, .34), hide.shade(1.02))
    shaft(body(.0, 1.05, -.36), head(.0, 1.46, -.66), .22, .128, hide, 10)
    oval(head(.0, 1.47, -.795), Point(.14, .196, .238), hide, 10, 6)
    oval(head(.0, 1.337, -.986), Point(.126, .116, .149), muzzle)
    shaft(body(.0, 1.29, -.383), head(.0, 1.624, -.73), .082, .039, dark)
    for (side in listOf(-1, 1)) {
        shaft(head(side * .083, 1.573, -.74), head(side * .139, 1.876, -.739), .052, .014, dark, 6)
        shaft(head(side * .092, 1.618, -.773), head(side * .137, 1.849, -.757), .025, .009, muzzle, 5)
        oval(head(side * .124, 1.504, -.852), Point(.025, .027, .030), rubber, 6, 4)
        oval(head(side * .09, 1.356, -1.08), Point(.018, .023, .039), dark, 6, 3)
        leg(motion, side, rear = false, hide, dark)
        leg(motion, side, rear = true, hide, dark)
        oval(body(side * .343, 1.014, .16), Point(.174, .256, .33), Ink(0x9b886c), 9, 6)
        for (z in listOf(.04, .29)) {
            shaft(body(side * .446, .835, z), body(side * .389, 1.277, z), .021, .021, dark, 6)
        }
        oval(body(side * .476, 1.045, .19), Point(.029, .031, .041), Ink(0x988974), 6, 3)
    }
    val tail = body(.11 + motion.tail * .45, .77, .86)
    shaft(body(.0, 1.12, .648), tail, .043, .023, dark)
    shaft(tail, body(.155 + motion.tail, .49, .80), .026, .049, dark)
    val saddle = body(.0, 1.25, .156)
    box(saddle.x, saddle.y, saddle.z, .62, .07, .67, Ink(0x766457))
    shaft(body(-.32, 1.355, .242), body(.32, 1.355, .242), .106, .106, Ink(0x86836c), 10)
    shaft(head(-.135, 1.362, -.886), head(.135, 1.362, -.886), .027, .027, cedar.shade(.67))
}

private fun PropMesh.leg(motion: MuleMotion, side: Int, rear: Boolean, hide: Ink, dark: Ink) {
    val foot = motion.hoof(side, rear)
    val z = if (rear) .44 else -.42
    val x = side * if (rear) .199 else .171
    val reach = foot.z - z
    val root = motion.body(Point(x, if (rear) 1.02 else .96, z))
    val upper = motion.body(Point(x, .81 - .094 * abs(reach), z + .56 * reach + if (rear) -.11 else .059))
    val ankle = foot + Point(.0, .131, .035)
    val joint = if (motion.cycle == null) Point(x, .48, z + if (rear) -.14 else .044)
        else bend(upper, ankle, rear)
    limb(root, upper, if (rear) .124 else .108, .076, hide.shade(.94))
    limb(upper, joint, .076, .047, hide.shade(.88))
    limb(joint, ankle, .047, .033, dark)
    oval(upper, Point(.073, .077, .081), hide.shade(.90), 7, 4)
    oval(joint, Point(.046, .052, .055), dark, 7, 4)

    fun ring(i: Int, top: Boolean): Point {
        val turn = 2 * PI * i / 8
        return foot + Point(cos(turn) * if (top) .045 else .058, if (top) .134 else .0,
            sin(turn) * if (top) .053 else .082)
    }
    repeat(8) { i ->
        quad(ring(i, false), ring(i + 1, false), ring(i + 1, true), ring(i, true), rubber)
        triangle(foot, ring(i + 1, false), ring(i, false), rubber.shade(.83))
        triangle(foot + Point(.0, .134, .0), ring(i, true), ring(i + 1, true), rubber.shade(1.14))
    }
}

private fun bend(from: Point, to: Point, rear: Boolean): Point {
    val dy = to.y - from.y
    val dz = to.z - from.z
    val along = hypot(dy, dz)
    val thigh = if (rear) .445 else .431
    val shin = if (rear) .411 else .398
    val reach = along.coerceIn(.01, thigh + shin)
    val distance = (reach * reach + thigh * thigh - shin * shin) / (2 * reach)
    val flex = sqrt((thigh * thigh - distance * distance).coerceAtLeast(.0)) * if (rear) 1 else -1
    return Point((from.x + to.x) * .5, from.y + (dy * distance + dz * flex) / along,
        from.z + (dz * distance - dy * flex) / along)
}

private fun PropMesh.limb(start: Point, stop: Point, top: Double, bottom: Double, ink: Ink) {
    // Keep the ring's basis on the same side when the leg swings through vertical.
    val axis = (stop - start).unit()
    val across = axis.cross(Point(1.0, .0, .0)).unit()
    val side = axis.cross(across)
    fun rim(i: Int): Point {
        val angle = 2 * PI * i / 7
        return across * cos(angle) + side * sin(angle)
    }
    repeat(7) { i ->
        val a = rim(i)
        val b = rim(i + 1)
        quad(start + a * top, start + b * top, stop + b * bottom, stop + a * bottom,
            ink.shade(.89 + .16 * (1 + a.x) / 2))
    }
}

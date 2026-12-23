package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun muleMesh(phase: Double?): Batch = PropMesh().apply { mule() }.batch()

private fun PropMesh.mule() {
    shadow(.64, 1.13, 0.0, -.04)
    val hide = Ink(0x756658)
    val dark = Ink(0x4d433b)
    val muzzle = Ink(0x978e7e)
    oval(Point(0.0, .99, .10), Point(.321, .344, .67), hide, 13, 7)
    oval(Point(0.0, 1.025, .49), Point(.32, .33, .32), hide.shade(.89))
    oval(Point(0.0, 1.01, -.373), Point(.262, .32, .34), hide.shade(1.02))
    shaft(Point(0.0, 1.05, -.36), Point(0.0, 1.46, -.66), .22, .128, hide, 10)
    oval(Point(0.0, 1.47, -.795), Point(.14, .196, .238), hide, 10, 6)
    oval(Point(0.0, 1.337, -.986), Point(.126, .116, .149), muzzle)
    shaft(Point(0.0, 1.29, -.383), Point(0.0, 1.624, -.73), .082, .039, dark)
    for (side in listOf(-1, 1)) {
        shaft(Point(side * .083, 1.573, -.74), Point(side * .139, 1.876, -.739), .052, .014, dark, 6)
        shaft(Point(side * .092, 1.618, -.773), Point(side * .137, 1.849, -.757), .025, .009, muzzle, 5)
        oval(Point(side * .124, 1.504, -.852), Point(.025, .027, .030), rubber, 6, 4)
        for (end in listOf(-1, 1)) {
            val dz = end * .42
            val dx = side * .181
            val knee = Point(dx * .98, .48, dz + (if (end > 0) -.14 else .044))
            val ankle = Point(dx, .101, dz + side * .028)
            shaft(Point(dx, .92, dz), knee, .105, .057, hide.shade(.90))
            shaft(knee, ankle, .059, .043, dark)
            oval(ankle, Point(.073, .079, .091), rubber, 8, 4)
        }
        oval(Point(side * .343, 1.014, .16), Point(.174, .256, .33), Ink(0x9b886c), 9, 6)
        shaft(Point(side * .368, .827, .16), Point(side * .356, 1.278, .16), .032, .032, cedar.shade(.71), 6)
    }
    shaft(Point(0.0, 1.12, .648), Point(.11, .77, .86), .043, .023, dark)
    shaft(Point(.11, .77, .86), Point(.155, .49, .80), .026, .049, dark)
    box(0.0, 1.25, .156, .62, .07, .67, Ink(0x766457))
    shaft(Point(-.32, 1.355, .242), Point(.32, 1.355, .242), .106, .106, Ink(0x86836c), 10)
    shaft(Point(-.135, 1.362, -.886), Point(.135, 1.362, -.886), .027, .027, cedar.shade(.67))
}

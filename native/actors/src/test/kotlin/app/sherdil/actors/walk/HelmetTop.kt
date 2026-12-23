package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.tools.HELMET
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3

/** The upper half of the helmet as the head carries it. A point over the head joint is not enough: he bows, and then its back is on top. */
private val SHELL: List<Vec3> = HELMET.places.toList().chunked(3) { (x, y, z) -> Vec3(x.toDouble(), y.toDouble(), z.toDouble()) - Bone.HEAD.rest }.filter { it.y > 0.05 }

/** The height of the highest point of the helmet that is drawn, in metres. */
internal fun helmetTop(man: Solved) = SHELL.maxOf { (man[Bone.HEAD] * it).y }

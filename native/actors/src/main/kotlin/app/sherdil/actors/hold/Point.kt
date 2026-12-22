package app.sherdil.actors.hold

/**
 * Metres, right-handed, with y up. In the scene x points east and -z north. On a weapon -z points where it is aimed
 * and x to its right, so a weapon held by a soldier who faces north needs no turn.
 */
data class Point(val x: Double, val y: Double, val z: Double)

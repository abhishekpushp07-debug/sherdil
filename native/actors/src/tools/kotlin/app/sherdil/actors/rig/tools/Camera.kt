package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.Vec3
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Looks from [eye] at [target]. [height] is how many metres fit from top to bottom at the target. Flat drawings have no perspective. */
class Camera(val eye: Vec3, val target: Vec3, val height: Double, val flat: Boolean = false) {
    val distance = (target - eye).length
    val ahead = (target - eye).unit()
    val right = (if (ahead.x * ahead.x + ahead.z * ahead.z < 1e-6) Vec3.RIGHT else ahead cross Vec3.UP).unit()
    val up = right cross ahead

    /** The same view with everything carried along by [by], to follow a walking man. */
    fun moved(by: Vec3) = Camera(eye + by, target + by, height, flat)

    /** Where a point falls on a picture of that many pixels. */
    fun pixel(p: Vec3, width: Int, height: Int): Pair<Double, Double> {
        val d = p - eye
        val scale = height / this.height * (if (flat) 1.0 else distance / (d dot ahead))
        return width / 2.0 + (d dot right) * scale to height / 2.0 - (d dot up) * scale
    }

    companion object {
        /**
         * Circles a man who faces north. [from] counts degrees clockwise seen from above: 0 meets his face, 90 his right side, 180 his back.
         * [lens] is the vertical angle of view in degrees.
         */
        fun around(target: Vec3, from: Double, height: Double, above: Double = 5.0, lens: Double = 24.0, flat: Boolean = false): Camera {
            val turn = Math.toRadians(from)
            val lift = Math.toRadians(above)
            val away = Vec3(sin(turn) * cos(lift), sin(lift), -cos(turn) * cos(lift))
            return Camera(target + away * (height / 2 / tan(Math.toRadians(lens / 2))), target, height, flat)
        }
    }
}

/** [sun] points toward the sun. Colours are linear and may exceed 1. */
class Light(
    val sun: Vec3 = Vec3(0.55, 0.75, -0.6).unit(),
    val sunColour: Vec3 = Vec3(2.9, 2.65, 2.3),
    val sky: Vec3 = Vec3(0.62, 0.74, 0.95),
    val bounce: Vec3 = Vec3(0.42, 0.40, 0.38),
    val ground: Vec3 = Vec3(0.30, 0.30, 0.29),
    val backdrop: Vec3 = Vec3(0.36, 0.40, 0.45),
    val flare: Flare? = null,
)

/** A burning light at a point. [power] is its colour one metre away. */
class Flare(val at: Vec3, val power: Vec3)

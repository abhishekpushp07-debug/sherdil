package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.AIMING_EYE
import app.sherdil.actors.hold.BUTT_REST
import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.shoulder
import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.plantFoot
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.rig.tools.watch
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import kotlin.math.hypot

/** Legs to judge a hold on, with the left foot forward. The walk brings its own. */
fun stand(): Pose = AT_EASE.copy().apply {
    pelvis = Vec3(0.0, -0.03, 0.0)
    this[Bone.PELVIS] = turnY(-20.0)
    plantFoot(Side.LEFT, Frame(Vec3(-0.12, 0.0, -0.16)))
    plantFoot(Side.RIGHT, Frame(Vec3(0.13, 0.0, 0.14), turnY(-40.0)))
}

/** How far the solved man is from the gun: millimetres, and degrees for a hand. */
class Misses(weapon: Weapon, hold: Hold) {
    private val sockets = SOCKETS.getValue(weapon)
    private val man = solve(hold.pose)
    private val right = hold.gun * sockets.grip
    private val left = hold.gun * sockets.support!!
    val rightMm = (man[Socket.PALM_R].at - right.at).length * 1000
    val rightDegrees = man[Socket.PALM_R].turn.degreesTo(right.turn)
    val leftMm = (man[Socket.PALM_L].at - left.at).length * 1000
    val leftDegrees = man[Socket.PALM_L].turn.degreesTo(left.turn)
    val buttMm = sockets.butt?.let { (man[Bone.CHEST] * BUTT_REST - hold.gun * it).length * 1000 } ?: 0.0
    private val eye = hold.gun.inverse() * (man[Bone.HEAD] * AIMING_EYE) - sockets.sight!!.rear
    val eyeMm = hypot(eye.x, eye.y) * 1000

    /** How far his eye is behind the rear sight, and how far his face is turned from the aim. */
    val relief = eye.z
    val faceDegrees = man[Bone.HEAD].turn.degreesTo(hold.gun.turn)

    override fun toString() = "butt %.1f mm, right %.1f mm %.0f°, left %.1f mm %.0f°, eye %.1f mm, %.2f m behind, face %.0f°"
        .format(buttMm, rightMm, rightDegrees, leftMm, leftDegrees, eyeMm, relief, faceDegrees)
}

fun turntable(name: String, weapon: Weapon, hold: Hold) {
    val items = listOf(BODY.posed(hold.pose)) + blockGun(weapon, hold.gun)
    val chest = Vec3(0.05, 1.40, -0.15)
    fun close(from: Int) = Cell("$from°", draw(items, Camera.around(chest, from.toDouble(), 0.95), 460, 560))
    fun whole(from: Int) = Cell("$from°", draw(items, Camera.around(Vec3(0.0, 0.88, -0.1), from.toDouble(), 1.95), 460, 560))
    val top = Cell("top", draw(items, Camera(Vec3(0.05, 3.4, -0.2), Vec3(0.05, 1.4, -0.21), 1.2), 460, 560))
    sheet(name, 4, listOf(whole(0), whole(90), whole(270), top, close(30), close(90), close(180), close(290)))
}

val SHOULDERED = Weapon.entries.filter { it != Weapon.ROCKET && SOCKETS.getValue(it).butt != null }

/** The bearings he can cover without moving his feet, in degrees. Beyond them the legs have to turn. */
val SWEEP = -50.0..30.0
private const val SWEEP_SECONDS = 4.0

private val LOOKS: Map<String, () -> Unit> = mapOf(
    "table" to {
        for (weapon in SHOULDERED) for (pitch in listOf(-40.0, 0.0, 40.0)) {
            println("M %-8s %3.0f° %s".format(weapon, pitch, Misses(weapon, shoulder(weapon, stand(), Stance.STAND, pitch, 0.0))))
        }
    },
    "sweep" to {
        val front = Camera.around(Vec3(0.05, 1.40, -0.1), 40.0, 1.05)
        watch("hold-sweep", SWEEP_SECONDS, 10, columns = 5, width = 360, camera = { front }) { time ->
            val bearing = SWEEP.start + time / SWEEP_SECONDS * (SWEEP.endInclusive - SWEEP.start)
            val hold = shoulder(Weapon.INSAS, stand(), Stance.STAND, 0.0, bearing)
            listOf(BODY.posed(hold.pose)) + blockGun(Weapon.INSAS, hold.gun)
        }
    },
    "stand" to { turntable("hold-stand", Weapon.INSAS, shoulder(Weapon.INSAS, stand(), Stance.STAND, 0.0, 0.0)) },
)

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) requireNotNull(LOOKS[name]) { "No look called $name. There are ${LOOKS.keys}" }()
}

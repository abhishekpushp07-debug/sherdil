package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.AIMING_EYE
import app.sherdil.actors.hold.AIM_RANGES
import app.sherdil.actors.hold.BUTT_REST
import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pistol
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.bend
import app.sherdil.actors.hold.prone
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.shoulder
import app.sherdil.actors.hold.with
import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.plantFoot
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.rig.tools.watch
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.DT
import app.sherdil.rules.Feed
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.reloadTicks
import app.sherdil.rules.scenarios.range
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.hypot

/** Legs to judge a hold on, with the left foot forward and the hips turned to the right. Crouch goes from 0 to 1. The walk brings its own. */
fun stand(crouch: Double = 0.0, hips: Double = 20.0): Pose = AT_EASE.copy().apply {
    pelvis = Vec3(0.0, -0.03 - 0.42 * crouch, 0.08 * crouch)
    this[Bone.PELVIS] = turnY(-hips)
    plantFoot(Side.LEFT, Frame(Vec3(-0.12, 0.0, -0.16 - 0.10 * crouch)))
    plantFoot(Side.RIGHT, Frame(Vec3(0.13, 0.10 * crouch, 0.14 + 0.12 * crouch), turnY(-40.0) * turnX(-45.0 * crouch)))
}

/**
 * A man on his belly on ground that rises by so many degrees ahead of him, until N019 has a pose for it. His hips are 12 cm
 * over the ground and his legs lie straight behind him, a little apart, with the toes out.
 */
fun lying(slope: Double = 0.0): Pose = AT_EASE.copy().apply {
    this[Bone.PELVIS] = turnX(slope - 90.0)
    pelvis = turnX(slope) * Vec3(0.0, 0.125, 0.45) - Bone.PELVIS.rest
    for (side in Side.entries) {
        bend(thigh(side), aside = 14.0, twist = -35.0)
        bend(shin(side), flex = 3.0)
        bend(foot(side), flex = -45.0, twist = -15.0)
    }
}

/** How high a point is over that ground, in metres. */
fun over(slope: Double, at: Vec3) = (turnX(-slope) * at).y

/** Hips square to the model, turned either way, and tilted a little to each side as in a step. */
val HIPS = listOf(-60.0, 0.0, 20.0, 60.0).map { stand(hips = it) } +
    listOf(turnX(5.0), turnX(-5.0), turnZ(5.0), turnZ(-5.0)).map { tilt -> stand(hips = 0.0).also { it[Bone.PELVIS] = tilt } }

/** The bearing from the hips of stand() that points straight ahead of the model. */
const val AHEAD = -20.0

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

    /** How far his eye is behind the rear sight, and how far his nose points below the barrel and beside it. */
    val relief = eye.z
    private val nose = level(hold.gun).inverse() * (man[Bone.HEAD].turn * Vec3.FORWARD)
    val faceDown = -Math.toDegrees(asin(nose.y))
    val faceAside = abs(Math.toDegrees(atan2(nose.x, -nose.z)))

    /** How straight each arm is. 180 is a locked elbow. */
    val leftElbow = elbow(Bone.UPPER_ARM_L, Bone.FOREARM_L, Bone.HAND_L)
    val rightElbow = elbow(Bone.UPPER_ARM_R, Bone.FOREARM_R, Bone.HAND_R)

    private fun elbow(shoulder: Bone, elbow: Bone, wrist: Bone): Double {
        val (a, b) = listOf(shoulder, wrist).map { (man[it].at - man[elbow].at).unit() }
        return Math.toDegrees(acos((a dot b).coerceIn(-1.0, 1.0)))
    }

    override fun toString() = "butt %.1f mm, right %.1f mm %.0f°, left %.1f mm %.0f°, eye %.1f mm, %.2f m behind, nose %.0f° down and %.0f° aside"
        .format(buttMm, rightMm, rightDegrees, leftMm, leftDegrees, eyeMm, relief, faceDown, faceAside)
}

/** In degrees. */
fun noseBelowAim(hold: Hold, pitch: Double) = pitch - Math.toDegrees(asin((solve(hold.pose)[Bone.HEAD].turn * Vec3.FORWARD).y))

/** Where the player's camera stands (N029.01), when the man has turned this far from the way it looks. */
fun playerEye(turned: Double) = turnY(turned) * Vec3(0.0, 4.65, 10.1)

/** The share of the face turned to [eye], from brow to chin, that the stock or the receiver covers. */
fun faceHidden(hold: Hold, weapon: Weapon, eye: Vec3): Double {
    val head = hold.pose.frame(Bone.HEAD)
    val eyes = Socket.EYES.local.at
    val face = facesOf(hold.pose, setOf(Bone.HEAD)).filter {
        val at = head.inverse() * it.middle.at - eyes
        at.y in -0.12..0.04 && at.z < 0.06 && (it.middle.out dot (eye - it.middle.at)) > 0
    }
    val sockets = SOCKETS.getValue(weapon)
    val gun = hold.gun
    val butt = sockets.butt ?: return 0.0
    val bore = sockets.muzzle.y
    // The same boxes as blockGun draws: the stock from the butt to the receiver, and the receiver.
    val stock = Frame(gun * ((butt + Vec3(0.0, bore - 0.015, 0.05)) * 0.5), gun.turn * Quat.aligning(Vec3.FORWARD, Vec3.UP, Vec3(0.0, bore - 0.015, 0.05) - butt, Vec3.UP))
    val boxes = listOf(stock to Vec3(0.0175, 0.025, (Vec3(0.0, bore - 0.015, 0.05) - butt).length / 2),
        gun * Frame(Vec3(0.0, bore - 0.01, -0.065)) to Vec3(0.02, 0.03, 0.115))
    fun covered(p: Vec3) = boxes.any { (box, half) -> crosses(box.inverse() * p, box.inverse() * eye, half) }
    return face.filter { covered(it.middle.at) }.sumOf { it.area } / face.sumOf { it.area }
}

/** Whether the line from a to b meets a box around zero. */
private fun crosses(a: Vec3, b: Vec3, half: Vec3): Boolean {
    var (enter, leave) = 0.0 to 1.0
    for ((from, to, size) in listOf(Triple(a.x, b.x, half.x), Triple(a.y, b.y, half.y), Triple(a.z, b.z, half.z))) {
        val (p, q) = listOf((-size - from) / (to - from), (size - from) / (to - from)).sorted()
        enter = maxOf(enter, p)
        leave = minOf(leave, q)
    }
    return enter < leave
}

/** The gun's aim without its lean to the side. */
private fun level(gun: Frame) = (gun.turn * Vec3.FORWARD).let { Quat.aligning(Vec3.FORWARD, Vec3.UP, it, Vec3.UP) }

fun turntable(name: String, weapon: Weapon, hold: Hold) {
    val items = listOf(BODY.posed(hold.pose)) + blockGun(weapon, hold.gun)
    val chest = solve(hold.pose)[Socket.EYES].at + Vec3(0.0, -0.18, -0.1)
    fun close(from: Int) = Cell("$from°", draw(items, Camera.around(chest, from.toDouble(), 0.95), 460, 560))
    fun whole(from: Int) = Cell("$from°", draw(items, Camera.around(Vec3(0.0, 0.88, -0.1), from.toDouble(), 1.95), 460, 560))
    val top = Cell("top", draw(items, Camera(Vec3(0.05, 3.4, -0.2), Vec3(0.05, 1.4, -0.21), 1.2), 460, 560))
    sheet(name, 4, listOf(whole(0), whole(90), whole(270), top, close(30), close(90), close(180), close(290)))
}

val SHOULDERED = Weapon.entries.filter { it != Weapon.ROCKET && SOCKETS.getValue(it).butt != null }

/** The bearings from the hips that every shouldered gun can cover without moving his feet, in degrees. */
val SWEEP = -80.0..10.0
private const val SWEEP_SECONDS = 4.0

/** The steepest he aims up or down, in degrees. No ground a man can walk is steeper. */
val STEEPEST = 45.0

private fun sweep(name: String, weapon: Weapon, from: Double) {
    fun bearing(time: Double) = SWEEP.start + time / SWEEP_SECONDS * (SWEEP.endInclusive - SWEEP.start)
    // The camera turns with the gun and looks at the middle of it, so both hands stay in view.
    fun camera(time: Double) = turnY(AHEAD - bearing(time)).let { Camera.around(it * Vec3(0.05, 0.0, -0.32) + Vec3(0.0, 1.36, 0.0), from + bearing(time) - AHEAD, 1.15) }
    watch(name, SWEEP_SECONDS, 10, columns = 5, width = 360, camera = ::camera) { time ->
        val hold = shoulder(weapon, stand(), 0.0, 0.0, bearing(time))
        listOf(BODY.posed(hold.pose)) + blockGun(weapon, hold.gun)
    }
}

/** The whole reload by the real rules, from the request to the hand back on the gun: first standing, then the same moments crouched. */
private fun load(name: String, weapon: Weapon, from: Double, rounds: Int = 5, shown: List<Int>? = null, stop: Int? = null) {
    // With chosen ticks there is a man 8 metres ahead, so that he fires as soon as he can. A roll stops him before that.
    val foes = if (shown == null || stop != null) emptyList() else range().foes.take(1).map { it.copy(pos = Vec2(30.0, 102.0)) }
    val world = range().copy(foes = foes).world(seed = 7, Options(autoReload = false))
    world.foes.forEach { it.hp = 1e6 }
    world.soldier.hand = Slot.entries.first { it.fits(weapon) }
    world.soldier[world.soldier.hand] = world.newGun(weapon, rounds)
    world.soldier.ammo.add(weapon.calibre!!, weapon.magazine)
    val recent = Recent(world.soldier.id)
    val last = reloadTicks(weapon) * (if (weapon.feed == Feed.PER_ROUND) weapon.magazine - rounds else 1) + 8
    val drawn = shown ?: (0 until LOAD_FRAMES).map { 1 + it * (last - 1) / (LOAD_FRAMES - 1) }
    val cells = listOf(0.0, 1.0).associateWith { mutableListOf<Cell>() }
    for (tick in 1..drawn.last()) {
        Rules.BASE.step(world, Input(reload = tick == 1, roll = tick == stop, mx = if (tick == stop) 1.0 else 0.0))
        recent.observe(world)
        if (tick !in drawn) continue
        val fired = if (recent.sinceShot == 0L) ", shot" else ""
        for ((crouch, row) in cells) {
            val held = hold(weapon, stand(crouch), crouch, 0.0, AHEAD, dip = recent.dip())
            val hands = recent.hands(held.pouch)!!
            val man = held.with(weapon, hands)
            if (man.left.metres > 0.001) println("M $weapon tick $tick, crouch $crouch: the left hand is ${man.left} off")
            val items = listOf(BODY.posed(man.pose)) + blockGun(weapon, man.gun, hands)
            val middle = Vec3(0.0, 1.38 - 0.42 * crouch, -0.25)
            row += Cell("%.2f s".format(tick * DT) + fired, draw(items, Camera.around(middle, from, 0.95), 300, 340))
        }
    }
    sheet(name, drawn.size / 2, cells.values.flatten())
}
private const val LOAD_FRAMES = 12

/**
 * The first shot of a real exchange and the ticks after it. The white post stands where the muzzle was on the tick of the
 * shot.
 */
private fun recoil(weapon: Weapon, after: List<Int>, from: Double, distance: Double, crouch: Double = 0.0): List<Cell> {
    val foes = range().foes.take(1).map { it.copy(pos = Vec2(30.0, 102.0)) }
    val world = range().copy(foes = foes).world(seed = 7, Options(autoReload = false))
    world.foes.forEach { it.hp = 1e6 }
    world.soldier.hand = Slot.entries.first { it.fits(weapon) }
    world.soldier[world.soldier.hand] = world.newGun(weapon, weapon.burstRounds)
    val recent = Recent(world.soldier.id)
    do {
        Rules.BASE.step(world, Input())
        recent.observe(world)
    } while (recent.sinceShot != 0L)
    fun held() = hold(weapon, stand(crouch), crouch, 0.0, AHEAD, kick = recent.kick())
    val muzzle = held().gun * SOCKETS.getValue(weapon).muzzle
    val post = block(Vec3(muzzle.x + 0.12, muzzle.y, muzzle.z), Vec3(0.004, 0.5, 0.004), Vec3(1.0, 1.0, 1.0)).at(Frame(Vec3.ZERO))
    var tick = 0
    return after.map { wanted ->
        while (tick < wanted) {
            Rules.BASE.step(world, Input())
            recent.observe(world)
            tick++
        }
        val man = held()
        val items = listOf(BODY.posed(man.pose), post) + blockGun(weapon, man.gun)
        Cell("$weapon +$wanted" + if (recent.sinceShot == 0L) ", shot" else "", draw(items, Camera.around(Vec3(0.0, 1.42 - 0.42 * crouch, -0.3), from, distance), 330, 260))
    }
}

private val LOOKS: Map<String, () -> Unit> = mapOf(
    "others" to {
        for (weapon in listOf(Weapon.ROCKET, Weapon.UBGL, Weapon.KHUKRI)) {
            val h = hold(weapon, stand(), 0.0, 0.0, AHEAD)
            val items = listOf(BODY.posed(h.pose)) + blockGun(weapon, h.gun)
            val at = solve(h.pose)[Socket.EYES].at + Vec3(0.05, -0.15, -0.1)
            sheet("hold-$weapon", 4, listOf(0.0, 60.0, 180.0, 290.0).map { Cell("$weapon $it", draw(items, Camera.around(at, it, 1.1), 300, 320)) })
        }
    },
    "rifle load" to { load("hold-load-rifle", Weapon.INSAS, from = 320.0) },
    "ak load" to { load("hold-load-ak", Weapon.AK, from = 320.0) },
    "smg load" to { load("hold-load-smg", Weapon.SMG, from = 320.0) },
    "pistol load" to { load("hold-load-pistol", Weapon.PISTOL, from = 320.0) },
    "shotgun load" to { load("hold-load-shotgun", Weapon.SHOTGUN, from = 320.0, rounds = 3) },
    "shell shot" to { load("hold-shell-shot", Weapon.SHOTGUN, from = 320.0, rounds = 0, shown = listOf(9, 12, 14, 16, 17, 18, 19, 20, 21, 24, 28, 34)) },
    "shell stopped" to { load("hold-shell-stopped", Weapon.SHOTGUN, from = 320.0, rounds = 0, stop = 14, shown = (13..24).toList()) },
    "belt start" to { load("hold-belt-start", Weapon.LMG, from = 320.0, stop = 999, shown = (2..24 step 2).toList()) },
    "belt stopped" to { load("hold-belt-stopped", Weapon.LMG, from = 320.0, stop = 60, shown = listOf(59, 62, 64, 66, 67, 68, 69, 70, 71, 72, 73, 75)) },
    "sniper shot" to { load("hold-sniper-shot", Weapon.SNIPER, from = 40.0, rounds = 0, shown = (42..53).toList()) },
    "sniper load" to { load("hold-load-sniper", Weapon.SNIPER, from = 40.0, rounds = 3) },
    "sniper left" to { load("hold-load-sniper-left", Weapon.SNIPER, from = 320.0, rounds = 3) },
    "belt load" to { load("hold-load-belt", Weapon.LMG, from = 320.0) },
    // The bearings that keep both hands on, from the hips, whatever the pitch and however the hips stand.
    "range" to {
        for (weapon in Weapon.entries) {
            val ok = (-110..70).filter { bearing ->
                HIPS.all { legs -> listOf(-STEEPEST, -20.0, 0.0, 20.0, STEEPEST).all { hold(weapon, legs, 0.0, it, bearing.toDouble()).palmGap < 0.001 } }
            }
            println("M %-8s from %d to %d, %s".format(weapon, ok.first(), ok.last(), AIM_RANGES[weapon]))
        }
    },
    "stock" to {
        sheet("hold-stock", 6, listOf(Weapon.INSAS to 0.0, Weapon.SHOTGUN to 0.0, Weapon.AK to -STEEPEST).flatMap { (w, pitch) ->
            val hold = shoulder(w, stand(), 0.0, pitch, AHEAD)
            val items = listOf(BODY.posed(hold.pose)) + blockGun(w, hold.gun)
            val at = solve(hold.pose)[Socket.SHOULDER_POCKET].at + Vec3(0.0, 0.06, -0.05)
            listOf(0.0, 40.0, 90.0, 140.0, 200.0, 290.0).map { Cell("$it", draw(items, Camera.around(at, it, 0.6), 260, 300)) }
        })
    },
    "gloves" to {
        for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) {
            println("M crouch %.0f %3.0f° up: %s".format(crouch, pitch, Gloves(pistol(stand(crouch), crouch, pitch, AHEAD))))
        }
    },
    // How far his nose points below the aim while the stock comes up.
    "nose" to {
        for (weapon in listOf(Weapon.INSAS, Weapon.SHOTGUN)) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-20.0, 0.0, 20.0)) {
            val down = listOf(0.0, 0.25, 0.5, 0.75, 1.0).map { raised -> "%.0f".format(noseBelowAim(shoulder(weapon, stand(crouch), crouch, pitch, AHEAD, raised), pitch)) }
            println("M $weapon crouch $crouch aim $pitch: nose below the aim $down")
        }
    },
    // The player's own camera (N029.01), ten metres behind him, enlarged. Each column turns him farther away from the way it looks.
    "player" to {
        sheet("hold-player", 6, listOf(Weapon.INSAS to 1.0, Weapon.SHOTGUN to 1.0, Weapon.INSAS to 0.0).flatMap { (weapon, raised) ->
            val hold = shoulder(weapon, stand(), 0.0, 0.0, AHEAD, raised)
            val items = SOLDIER.posed(hold.pose) + blockGun(weapon, hold.gun)
            val eyes = solve(hold.pose)[Socket.EYES].at
            listOf(0.0, 45.0, 90.0, 135.0, 180.0, 270.0).map { turned ->
                Cell("$weapon turned %.0f°".format(turned), draw(items, Camera(playerEye(turned), eyes - Vec3(0.0, 0.1, 0.0), 0.75), 300, 300))
            }
        })
        for (weapon in SHOULDERED) {
            val hold = shoulder(weapon, stand(), 0.0, 0.0, AHEAD)
fun hidden(eye: (Double) -> Vec3) = listOf(45.0, 90.0, 135.0, 180.0).joinToString { "%.0f%%".format(100 * faceHidden(hold, weapon, eye(it))) }
            println("M $weapon hides of his face, turned 45, 90, 135 and 180: ${hidden(::playerEye)}, and seen level ${hidden { turnY(it) * Vec3(0.0, 1.5, 10.1) }}")
        }
    },
    "cost" to {
        val legs = stand()
        fun solves(count: Int) = repeat(count) { shoulder(Weapon.INSAS, legs, 0.0, it % 40 - 20.0, it % 80 - 75.0) }
        solves(20_000)
        val start = System.nanoTime()
        solves(20_000)
        println("M one shoulder solve takes %.0f us on this machine".format((System.nanoTime() - start) / 20e6))
    },
    "table" to {
        for (weapon in SHOULDERED) for (pitch in listOf(-40.0, 0.0, 40.0)) {
            println("M %-8s %3.0f° %s".format(weapon, pitch, Misses(weapon, shoulder(weapon, stand(), 0.0, pitch, AHEAD))))
        }
    },
    "behind" to { sheet("hold-behind", 7, behind(Weapon.INSAS, listOf(1, 3, 5, 8, 20, 29, 31, 33, 36, 40, 45, 60, 71, 73, 75, 78, 86, 95, 110, 125, 140))) },
    // As near as he may stand, at rest, on his way up and while he loads, from both sides and from behind.
    "close" to { sheet("hold-close", 7, listOf(Weapon.INSAS, Weapon.SNIPER, Weapon.PISTOL).flatMap { gun -> listOf(90.0, 215.0).flatMap { behind(gun, listOf(20, 34, 36, 38, 45, 73, 110), 0.5, it) } }) },
    "sweep" to { sweep("hold-sweep", Weapon.INSAS, from = 40.0) },
    // The support arm is seen from his left, on the gun that asks most of it.
    "elbow" to { sweep("hold-elbow", Weapon.SHOTGUN, from = 300.0) },
    "pitch" to {
        sheet("hold-pitch", 5, listOf(0.0, 1.0).flatMap { crouch ->
            listOf(-STEEPEST, -20.0, 0.0, 20.0, STEEPEST).map { pitch ->
                val hold = shoulder(Weapon.AK, stand(crouch), crouch, pitch, AHEAD)
                val eye = solve(hold.pose)[Socket.EYES].at
                Cell("%.0f°".format(pitch), draw(listOf(BODY.posed(hold.pose)) + blockGun(Weapon.AK, hold.gun), Camera.around(eye - Vec3(0.0, 0.2, 0.2), 90.0, 1.3), 360, 420))
            }
        })
    },
    "hands" to {
        val hold = shoulder(Weapon.INSAS, stand(), 0.0, 0.0, AHEAD)
        val items = listOf(BODY.posed(hold.pose)) + blockGun(Weapon.INSAS, hold.gun)
        fun close(at: Vec3, from: Double, above: Double) = Cell("%.0f°".format(from), draw(items, Camera.around(at, from, 0.32, above), 400, 400))
        val left = hold.gun * SOCKETS.getValue(Weapon.INSAS).support!!.at
        sheet("hold-hands", 4, listOf(20.0, 90.0, 200.0, 270.0).flatMap { from -> listOf(close(left, from, 5.0)) } +
            listOf(close(left, 90.0, -50.0), close(left, 270.0, 60.0), close(hold.gun.at, 90.0, 5.0), close(hold.gun.at, 270.0, 5.0)))
    },
    "raise" to {
        sheet("hold-raise", 6, listOf(0.0, 1.0).flatMap { crouch ->
            (0..5).map { i ->
                val hold = shoulder(Weapon.INSAS, stand(crouch), crouch, 0.0, AHEAD, i / 5.0)
                val eye = Vec3(0.05, 1.57 - 0.42 * crouch, -0.25)
                Cell("%.2f s".format(i / 5.0 * Weapon.INSAS.settle), draw(listOf(BODY.posed(hold.pose)) + blockGun(Weapon.INSAS, hold.gun), Camera.around(eye - Vec3(0.0, 0.25, 0.1), 60.0, 1.25), 300, 380))
            }
        })
    },
    // What he sees along the sights. The front marker has to stand exactly behind the rear one.
    "eye" to {
        sheet("hold-eye", 4, listOf(0.0, 1.0).flatMap { crouch ->
            listOf(0.6, 0.9, 1.0).map { raised -> "%.0f%% up".format(raised * 100) to shoulder(Weapon.INSAS, stand(crouch), crouch, 0.0, AHEAD, raised) } +
                ("pistol" to pistol(stand(crouch), crouch, 0.0, AHEAD))
        }.map { (label, hold) ->
            val weapon = if (label == "pistol") Weapon.PISTOL else Weapon.INSAS
            val eye = solve(hold.pose)[Bone.HEAD] * AIMING_EYE
            Cell(label, draw(blockGun(weapon, hold.gun), Camera(eye, eye + Vec3.FORWARD, 0.6), 400, 400))
        })
    },
    "pistol" to {
        val hold = pistol(stand(), 0.0, 0.0, AHEAD)
        turntable("hold-pistol", Weapon.PISTOL, hold)
        val items = listOf(BODY.posed(hold.pose)) + blockGun(Weapon.PISTOL, hold.gun)
        fun close(label: String, from: Double, above: Double) = Cell(label, draw(items, Camera.around(hold.gun.at, from, 0.32, above), 400, 400))
        sheet("hold-pistol-hands", 3, listOf(close("top", 180.0, 80.0), close("right", 90.0, 5.0), close("left", 270.0, 5.0),
            close("front", 0.0, 5.0), close("left, from above", 230.0, 35.0), close("under", 60.0, -40.0)))
        for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-STEEPEST, 0.0, STEEPEST)) for (bearing in listOf(-30.0, 0.0, 30.0)) {
            println("M PISTOL crouch %.0f %3.0f° up %3.0f° right: %s".format(crouch, pitch, bearing, Misses(Weapon.PISTOL, pistol(stand(crouch), crouch, pitch, bearing + AHEAD))))
        }
    },
    "crouch" to { turntable("hold-crouch", Weapon.INSAS, shoulder(Weapon.INSAS, stand(1.0), 1.0, 0.0, AHEAD)) },
    "worst" to {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) {
            val all = (-9..9).flatMap { p -> (-16..2).map { b -> Misses(weapon, shoulder(weapon, stand(crouch), crouch, p * 5.0, b * 5.0)) } }
            println("M %-8s crouch %.0f right %.1f mm %.0f°, left %.1f mm %.0f°, eye %.1f mm, nose %.0f° down and %.0f° aside, elbows %.0f° and %.0f°".format(weapon, crouch,
                all.maxOf { it.rightMm }, all.maxOf { it.rightDegrees }, all.maxOf { it.leftMm }, all.maxOf { it.leftDegrees },
                all.maxOf { it.eyeMm }, all.maxOf { it.faceDown }, all.maxOf { it.faceAside }, all.maxOf { it.rightElbow }, all.maxOf { it.leftElbow }))
        }
    },
    "tracer" to {
        val cells = listOf(Weapon.PISTOL, Weapon.AK, Weapon.SHOTGUN).flatMap { weapon ->
            val shown = mutableListOf<Cell>()
            // Every paused moment with a tracer in view, until there are three: the shot, the kick after it, and the next one.
            exchange(weapon, crouch = 0.0) { moment ->
                if (moment.tracers.isNotEmpty() && shown.size < 6) for ((view, camera) in listOf("side", "rear").zip(moment.crops(moment.tip))) {
                    shown += Cell("$weapon $view, tick ${moment.tick}" + if (moment.shot != null) ", shot" else "", draw(moment.items(), camera, 480, 360))
                }
            }
            shown
        }
        sheet("hold-tracer", 6, cells)
    },
    "recoil" to {
        val guns = listOf(Weapon.PISTOL, Weapon.INSAS, Weapon.AK, Weapon.LMG, Weapon.SHOTGUN, Weapon.SNIPER)
        sheet("hold-recoil", 6, guns.flatMap { recoil(it, listOf(0, 1, 2, 3, 6, 12), from = 270.0, distance = 1.25) })
        sheet("hold-recoil-crouched", 6, guns.flatMap { recoil(it, listOf(0, 1, 2, 3, 6, 12), from = 300.0, distance = 1.25, crouch = 1.0) })
    },
    "prone" to {
        val cells = listOf(-10.0, 0.0, 10.0).flatMap { slope ->
            val hold = prone(Weapon.INSAS, lying(slope), 0.0)
            val items = listOf(BODY.posed(hold.pose), block(Vec3(0.0, -0.05, 0.0), Vec3(1.6, 0.1, 3.4), Vec3(0.16, 0.15, 0.12)).at(Frame(Vec3.ZERO, turnX(slope)))) + blockGun(Weapon.INSAS, hold.gun)
            val at = Vec3(0.0, 0.25, 0.1)
            listOf(Camera.around(at, 90.0, 2.4), Camera.around(at, 270.0, 1.2), Camera.around(at + Vec3(0.0, 0.0, -0.3), 25.0, 1.1), Camera.around(at, 180.0, 1.4, above = 25.0)).map { Cell("slope %.0f°".format(slope), draw(items, it, 440, 330)) }
        }
        sheet("hold-prone", 4, cells)
    },
    "prone table" to {
        for (weapon in SHOULDERED) for (slope in listOf(-10.0, 0.0, 10.0)) {
            val hold = prone(weapon, lying(slope), 0.0)
            val man = solve(hold.pose)
            println("M %-8s slope %3.0f: palms %s %s, eye %.1f mm, nose %.0f° down %.0f° aside, muzzle %.2f, eye %.2f, elbows %.2f and %.2f m up".format(weapon, slope, hold.right, hold.left,
                Misses(weapon, hold).eyeMm, Misses(weapon, hold).faceDown, Misses(weapon, hold).faceAside, over(slope, hold.gun * SOCKETS.getValue(weapon).muzzle), over(slope, man[Bone.HEAD] * AIMING_EYE), over(slope, man[Bone.FOREARM_R].at), over(slope, man[Bone.FOREARM_L].at)))
        }
    },
    "flinch" to {
        val stand = { _: Int -> Input(holdFire = true) }
        val walk = { _: Int -> Input(holdFire = true, my = -0.5) }
        flinches("hold-flinch-aims", { yard(foe = true) }, stand, from = 60.0)
        flinches("hold-flinch-walks", { yard() }, walk, from = 60.0)
        flinches("hold-flinch-crouches", { yard(foe = true) }, { Input(holdFire = true, stance = if (it == 1) Stance.CROUCH else null) }, from = 60.0)
        flinchesFromBehind("hold-flinch-player", mapOf("stands" to stand, "walks" to walk))
    },
    "stand" to { turntable("hold-stand", Weapon.INSAS, shoulder(Weapon.INSAS, stand(), 0.0, 0.0, AHEAD)) },
)

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) requireNotNull(LOOKS[name.replace('-', ' ')]) { "No look called $name. There are ${LOOKS.keys}" }()
}

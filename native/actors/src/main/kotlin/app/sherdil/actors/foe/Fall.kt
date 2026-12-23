package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.Rng
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.length
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** What killed him. [from] points from him to where it came from. */
class Blow(val from: Vec2, val head: Boolean, val cause: Cause)

/** The ground and what stands on it round a man who falls. */
class Yard(val height: (Vec2) -> Double, val cover: List<Cover>, val size: Size)

private const val GRAVITY = 9.81
/** A sprinting man is not carried farther than this speed would take him. */
private const val FASTEST = 5.0
private const val STEP = 1 / 240.0

/** For this long his legs still slow him down. */
private const val GIVES_WAY = 0.28

/** A part of him that can lie on the ground: an egg that rides on a bone. */
private class Egg(val bone: Bone, val at: Vec3, val half: Vec3)

private val TRUNK = listOf(
    Egg(Bone.PELVIS, Vec3(0.0, -0.045, 0.01), Vec3(0.216, 0.13, 0.142)),
    Egg(Bone.SPINE, Vec3(0.0, 0.06, -0.02), Vec3(0.175, 0.14, 0.135)),
    Egg(Bone.CHEST, Vec3(0.0, 0.07, -0.025), Vec3(0.175, 0.13, 0.142)),
    Egg(Bone.UPPER_ARM_R, Vec3(-0.01, -0.02, 0.0), Vec3(0.08, 0.08, 0.08)),
    Egg(Bone.UPPER_ARM_L, Vec3(0.01, -0.02, 0.0), Vec3(0.08, 0.08, 0.08)),
)
private val HEAD = Egg(Bone.HEAD, Vec3(0.0, 0.057, -0.008), Vec3(0.083, 0.124, 0.112))
/** The hips roll like a wheel of this radius. */
private const val ROLLS = 0.04
/** So far a boot is off the ground while it turns over. */
/** The upper arm sets off so long before the hips are down, or the trunk would swing it up as it goes over. */
private const val ARM_EARLY = 0.2
private const val CLEAR = 0.03
/** An ankle this close to its place is there. */
private const val REACHED = 0.002
private val STEPS = doubleArrayOf(0.04, 0.08, 0.12, 0.16, 0.20, 0.24)
private val SIGNS = doubleArrayOf(1.0, -1.0)
/** So far an ankle trails behind its hip, for every metre that it is lower. */
private const val TRAILS = 0.35
/** What the gun must not lie on, with half its thickness. */
private val LIMBS = listOf(Triple(Bone.PELVIS, Bone.CHEST, 0.17), Triple(Bone.CHEST, Bone.HEAD, 0.14)) + Side.entries.flatMap {
    listOf(
        Triple(upperArm(it), forearm(it), 0.06), Triple(forearm(it), hand(it), 0.09), Triple(thigh(it), shin(it), 0.09),
        Triple(shin(it), foot(it), 0.07), Triple(foot(it), toe(it), 0.10),
    )
}

/** Fingers and the tips of the boots. Only for a man who falls from his feet: one who lies already has hardly any room beside him. */
private val TIP_LIMBS = Side.entries.flatMap { side ->
    listOf(Triple(foot(side), toe(side), 0.15)) + listOf(Bone.MIDDLE_3_R, Bone.LITTLE_3_R).map { Triple(hand(side), if (side == Side.RIGHT) it else it.twin, 0.065) }
}
/** Their magazine, sight or belt stands out to the left, so they lie on the right side. */
private val LOPSIDED = setOf(Weapon.SMG, Weapon.LMG, Weapon.ROCKET)
private val TURNS = doubleArrayOf(0.0, 30.0, -30.0, 60.0, -60.0, 90.0, -90.0)
private val SPREADS = doubleArrayOf(0.0, 0.3, 0.6, 1.0, 1.5)
private val SLIGHT = doubleArrayOf(0.0, 12.0, -12.0, 25.0, -25.0)
private val SHARES = doubleArrayOf(0.25, 0.5, 0.75, 1.0)
private val BOXED = setOf(Weapon.PISTOL, Weapon.SMG, Weapon.INSAS, Weapon.AK, Weapon.CARBINE, Weapon.LMG, Weapon.DMR, Weapon.SNIPER, Weapon.UBGL)
/** An arm folds no further than this, from shoulder to wrist. */
private const val FOLDED = 0.28
/** So far his hips lie ahead of his knees when he is down on his belly. */
private const val OVER_KNEES = 0.45
private const val RISES = 0.3
private const val HEEL_UP = 34.0
private const val KNEE = 0.078
private const val ELBOW = 0.062
private const val WRIST = 0.050
private val PALM = listOf(0.035, -0.035).map { Vec3(0.0, -0.08, it) }
private val TIPS = listOf(Bone.MIDDLE_3_R to Bone.MIDDLE_3_L, Bone.THUMB_3_R to Bone.THUMB_3_L)
private val FINGERTIP = Vec3(0.0, -0.022, 0.0)

/** The corners of a boot, on the foot and on its toes. */
private val HEEL_POINTS = listOf(-0.045, 0.045).flatMap { x -> listOf(Vec3(x, -0.10, 0.065), Vec3(x, -0.10, -0.12), Vec3(x, 0.0, 0.07)) }
private val TOE_POINTS = listOf(-0.05, 0.05).flatMap { x -> listOf(Vec3(x, -0.04, -0.075), Vec3(x, 0.03, -0.07)) }

/** One way to go down, in his own axes at the moment he dies: +x to his right and -z ahead. */
private class Way(
    /** Where the hips come down, from where they are now. */
    val hips: Vec3,
    /** The way his back points as he lies, from hips to head. */
    val spine: Vec3,
    /** 0 on his back, 90 on his right side, 180 on his chest, -90 on his left side. */
    val roll: Double,
) {
    /** He lies on his chest, with his face to one side. */
    val prone get() = abs(roll) > 120
}

/**
 * How one man falls. All of it is settled when he dies, so any moment can be asked for in any order.
 * His boots stay in their prints, his hips drop between them and the place where he will lie, and the trunk topples after them.
 * Everything is reckoned in the model space of the start, where the ground is a height over x and z.
 */
class Fall(private val start: FoeMoment, velocity: Vec2, stance: Stance, blow: Blow?, private val yard: Yard, seed: Long) {
    // Neighbouring seeds would begin alike.
    private val rng = Rng(seed * -0x61c8864680b583ebL)
    private val home = start.placement.frame
    private val speed = (home.turn.inverse() * Vec3(velocity.x, 0.0, velocity.y)).let { it * min(1.0, FASTEST / max(it.length, 1e-9)) }

    /** The balls of his boots, right then left, and where they come to rest. */
    private val balls = Side.entries.map { start.pose.frame(foot(it)) * toe(it).offset }
    /** He is on his belly already or on his way there, so he stays ahead of his boots. */
    private val lay: Boolean = start.pose.frame(Bone.PELVIS).let { it.at.y - ground(it.at.x, it.at.z) < 0.7 && (it.turn * Vec3.UP).y < if (stance == Stance.PRONE) 0.87 else 0.75 }
    /** His hips are down too, so not even they move. */
    private val flat: Boolean = lay && start.pose.frame(Bone.PELVIS).at.let { it.y - ground(it.x, it.z) } < 0.24
    private val rests = if (lay) balls else gathered()
    private val way = if (lay) sinking() else choose()
    private val from = start.pose
    private val lower = if (way.roll > 0) Side.RIGHT else Side.LEFT
    private val limp = limp()
    private val hipsFrom = from.frame(Bone.PELVIS)
    private val normal = normal(hipsFrom.at + way.hips)
    private val feet = Side.entries.map { Foot(it) }
    private val end = lie()
    private val hipsTo = end.frame(Bone.PELVIS)

    /** When his hips, his shoulders and at last his head and hands are down. */
    private val hipsDown = fallTime(hipsFrom.at.y - hipsTo.at.y)
    private val shouldersDown = hipsDown + if (lay) 0.17 else 0.24
    val seconds = shouldersDown + 0.20

    private val loosens = 0.16 + 0.08 * rng.next()
    private val gun = start.gun?.let { Dropped(it) }
    private val still = moment(seconds)

    fun at(seconds: Double) = when {
        seconds <= 0.0 -> start
        seconds >= this.seconds -> still
        else -> moment(seconds)
    }

    private fun moment(t: Double): FoeMoment {
        val pose = pose(t)
        return FoeMoment(pose, start.placement, gun?.at(t, pose))
    }

    /** His speed takes him so far while he goes down. */
    private fun carry() = speed * (fallTime(from().y - 0.15) / 3)
    private fun from() = start.pose.frame(Bone.PELVIS).at

    /** Legs that have given way drag the boots of a stride together. */
    private fun gathered(): List<Vec3> {
        val middle = mix(balls[0], balls[1], 0.5)
        return balls.map { ball ->
            val apart = ball - middle
            middle + carry() + Vec3(apart.x.coerceIn(-0.16, 0.16), 0.0, apart.z.coerceIn(-0.08, 0.08))
        }
    }

    /** Only what he held up comes down: his chest, his head and his arms. */
    private fun sinking(): Way {
        val along = (start.pose.frame(Bone.CHEST).at - from()).let { Vec3(it.x, 0.0, it.z).unit() }
        // Hips that are still up go forward over his knees.
        val onward = if (flat) 0.0 else max(0.0, OVER_KNEES - ahead(along))
        return Way(along * onward, along, if (rng.next() < 0.5) 180.0 else -180.0)
    }

    /** How far his hips are ahead of the knee that is farther back. */
    private fun ahead(along: Vec3) = Side.entries.maxOf { (from() - start.pose.frame(shin(it)).at) dot along }

    /** Hips that go down over a knee on the ground have to go forward so much of their way, or the thigh has no room. */
    private fun tipped(height: Double): Double {
        val onward = way.hips.length
        if (!lay || onward < 0.01) return 0.0
        val thigh = shin(Side.RIGHT).offset.length
        val up = ((height - ground(hipsFrom.at.x, hipsFrom.at.z) - KNEE) / (thigh + 0.05)).coerceIn(0.0, 1.0)
        return ((OVER_KNEES * sqrt(1 - up * up) - ahead(way.spine)) / onward).coerceIn(0.0, 1.0)
    }

    private fun choose(): Way {
        // With one knee on the ground he tips to the other side, so that this leg rolls free.
        val down = Side.entries.filter { side -> start.pose.frame(shin(side)).at.let { it.y - ground(it.x, it.z) } < KNEE + 0.06 }
        val either = if (rng.next() < 0.5) 1.0 else -1.0
        val side = if (down.size == 1) -down[0].sign.toDouble() else either
        val spine = Vec3(side, 0.0, -0.25 + 0.3 * rng.next()).unit()
        // Far enough from the nearer boot for that knee to fold.
        val near = if (side > 0) rests.maxOf { it.x } else rests.minOf { it.x }
        val hips = from()
        val at = Vec3(near + side * (0.50 + 0.05 * rng.next()), 0.0, (rests[0].z + rests[1].z) / 2 + 0.18 + 0.08 * rng.next())
        return Way(Vec3(at.x - hips.x, 0.0, at.z - hips.z), spine, side * (80 + 10 * rng.next()))
    }

    /** The ground in model space. */
    private fun ground(x: Double, z: Double) = (home * Vec3(x, 0.0, z)).let { yard.height(Vec2(it.x, it.z)) - home.at.y }

    private fun normal(at: Vec3): Vec3 {
        val reach = 0.3
        return Vec3(ground(at.x - reach, at.z) - ground(at.x + reach, at.z), 2 * reach, ground(at.x, at.z - reach) - ground(at.x, at.z + reach)).unit()
    }

    /** How far the lowest point of a part is above the ground. */
    private fun gap(frame: Frame, egg: Egg): Double {
        val n = frame.turn.inverse() * normal
        val low = Vec3(egg.half.x * egg.half.x * n.x, egg.half.y * egg.half.y * n.y, egg.half.z * egg.half.z * n.z)
        return gap(frame * (egg.at - low * (1 / sqrt(low dot n))))
    }

    private fun gap(p: Vec3, radius: Double = 0.0) = p.y - radius / normal.y - ground(p.x, p.z)

    /** The same for a hand without its wrist: the edges of the palm and the tips of the bent fingers. */
    private fun Pose.gap(side: Side): Double {
        val hand = frame(hand(side))
        val tips = TIPS.minOf { tip -> gap((if (side == Side.RIGHT) tip.first else tip.second).let { frame(it) } * FINGERTIP, 0.008) }
        return min(tips, PALM.minOf { gap(hand * it, 0.018) })
    }

    private fun Pose.trunkGap() = TRUNK.minOf { gap(frame(it.bone), it) }

    /** The attitude of a body whose strength has gone: bowed, chin down, arms hanging. */
    private fun limp() = from.copy().apply {
        // Lying down he has nothing left to bow.
        if (lay) return@apply Side.entries.forEach { relax(it) }
        val aside = Math.toDegrees((way.spine.x)) / 57.3
        for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) bend(bone, flex = 13.0, aside = 6 * aside)
        bend(Bone.NECK, flex = 22.0, aside = 8 * aside)
        bend(Bone.HEAD, flex = 14.0, aside = 6 * aside)
        for (side in Side.entries) {
            this[clavicle(side)] = Quat.IDENTITY
            bend(upperArm(side), flex = 22.0 + 12 * rng.next(), aside = 14.0 + 8 * rng.next())
            bend(forearm(side), flex = 30.0 + 15 * rng.next(), twist = 20.0)
            bend(hand(side), flex = 12.0)
            relax(side)
        }
    }

    private fun Pose.relax(side: Side) {
        curl(side, Digit.THUMB, 10.0)
        for (digit in Digit.entries.drop(1)) curl(side, digit, 18.0 + 3 * digit.ordinal, 28.0, 16.0)
    }

    /** How he lies in the end. */
    private fun lie(): Pose {
        val pose = limp.copy()
        for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) pose.bend(bone, flex = if (way.prone) 1.0 else 9.0, twist = if (way.prone) 0.0 else -lower.sign * 8.0)
        val along = (way.spine - normal * (way.spine dot normal)).unit()
        val across = along cross normal
        val roll = way.roll * PI / 180
        // On his right side his front looks to the left of the way his back points.
        val front = normal * cos(roll) - across * sin(roll)
        var tilt = 0.0
        val spot = hipsFrom.at + way.hips
        pose.pelvis = spot - Bone.PELVIS.rest
        if (flat) pose.sink() else repeat(6) {
            val turn = Quat.about(across, tilt) * Quat.aligning(Vec3.UP, Vec3.FORWARD, along, front)
            pose[Bone.PELVIS] = turn
            val hips = gap(pose.frame(Bone.PELVIS), TRUNK[0])
            val chest = TRUNK.drop(2).minOf { gap(pose.frame(it.bone), it) }
            tilt -= (chest - hips) / 0.42
            pose.pelvis -= Vec3(0.0, pose.trunkGap(), 0.0)
        }
        // The head sinks until it touches the ground.
        layHead(pose)
        for (side in Side.entries) {
            val shoulder = pose.frame(upperArm(side)).at
            val under = side == lower
            val out = across * side.sign.toDouble()
            if (lay) {
                pose.settle(side, shoulder, out)
                continue
            }
            val spread = if (under) front * 0.42 + along * 0.18 else front * (0.21 + 0.05 * rng.next()) - along * (0.17 + 0.06 * rng.next())
            val hand = shoulder + spread
            val wrist = Vec3(hand.x, ground(hand.x, hand.z) + WRIST / normal.y, hand.z)
            pose.rest(side, wrist, (front * 0.2 - along * 0.8).unit())
            pose.layHand(side)
        }
        for (foot in feet) foot.lie(pose, front)
        return pose
    }

    /** His chest comes down as far as the ground lets it, over hips that lie there already. */
    private fun Pose.sink() {
        pelvis = from.pelvis
        this[Bone.PELVIS] = from[Bone.PELVIS]
        var low = -15.0
        var high = 25.0
        repeat(12) {
            val flex = (low + high) / 2
            for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) bend(bone, flex = flex)
            if (TRUNK.drop(1).minOf { gap(frame(it.bone), it) } > 0) low = flex else high = flex
        }
    }

    /** The arm goes flat round the place where his elbow was, and the hand falls a little away from the gun. */
    private fun Pose.settle(side: Side, shoulder: Vec3, out: Vec3) {
        fun level(v: Vec3) = Vec3(v.x, 0.0, v.z)
        // They come along with a shoulder that still goes forward.
        val moved = if (this@Fall.flat) Vec3.ZERO else level(shoulder - from.frame(upperArm(side)).at)
        val folded = if (this@Fall.flat) 0.0 else FOLDED
        val bent = from.frame(forearm(side)).at + moved
        val hand = from.frame(hand(side)).at + moved
        val open = 0.8 + 0.6 * rng.next()
        val gun = start.gun?.let { home.inverse() * it.frame }
        // The gun comes down between his hands.
        fun crowded(p: Vec3) = if (gun == null) 0.0 else max(0.0, 0.17 - ((p - gun.at) dot (level(gun.turn * Vec3.FORWARD).unit() cross Vec3.UP)) * side.sign)
        /** Lays the arm with elbow and hand so far out, and answers how badly it lies. */
        fun lay(aside: Double, away: Double): Double {
            val elbow = shoulder + (level(bent - shoulder).unit() + out * aside).unit() * (forearm(side).offset.length * 0.95)
            val spot = elbow + (level(hand - bent).unit() + out * away).unit() * (hand(side).offset.length * 0.98)
            val wrist = Vec3(spot.x, ground(spot.x, spot.z) + WRIST / normal.y, spot.z)
            rest(side, wrist, elbow - mix(shoulder, spot, 0.5))
            return 4 * (frame(hand(side)).at - wrist).length + 2 * abs(gap(frame(forearm(side)).at, ELBOW)) + 0.05 * abs(away - open) + 0.05 * aside + 3 * max(0.0, folded - (wrist - shoulder).length) + crowded(wrist) + crowded(elbow)
        }
        val (aside, away) = SPREADS.flatMap { a -> SPREADS.map { a to it } }.minBy { (a, b) -> lay(a, b) }
        lay(aside, away)
        // His hand turns from the grip as it opens.
        this[forearm(side)] = this[forearm(side)].let { it * it.twistAbout(Vec3.UP).inverse() }
        layHand(side)
    }

    private fun layHead(pose: Pose) {
        var low = -1.0
        var high = 1.0
        repeat(12) {
            val droop = (low + high) / 2
            if (way.prone) {
                // His face is turned to the side that is up.
                pose.bend(Bone.NECK, flex = droop * 25, twist = -lower.sign * 35.0)
                pose.bend(Bone.HEAD, flex = droop * 20, twist = -lower.sign * 35.0)
            } else {
                pose.bend(Bone.NECK, flex = 10.0, aside = droop * 20 * lower.sign)
                pose.bend(Bone.HEAD, flex = 6.0, aside = droop * 20 * lower.sign)
            }
            if (gap(pose.frame(Bone.HEAD), HEAD) > 0) low = droop else high = droop
        }
    }

    /** Rolls the forearm until the hand lies flat, and bends the wrist until it touches the ground, as far as they go. */
    private fun Pose.layHand(side: Side) {
        val straight = this[forearm(side)]
        fun edge(roll: Double): Double {
            this[forearm(side)] = straight * turnY(roll)
            clamp(forearm(side))
            return abs((frame(hand(side)).turn * Vec3.FORWARD) dot normal)
        }
        var roll = 0.0
        for (step in doubleArrayOf(20.0, 5.0, 1.0)) roll = (-4..4).map { roll + it * step }.minBy(::edge)
        edge(roll)
        var low = -70.0
        var high = 70.0
        fun tips(flex: Double): Double {
            bend(hand(side), flex = flex)
            return gap(side)
        }
        // Which way brings the tips up depends on how the palm lies.
        val sign = if (tips(20.0) > tips(-20.0)) 1 else -1
        repeat(12) { ((low + high) / 2).let { if (tips(sign * it) < 0) low = it else high = it } }
        tips(sign * high)
    }

    /** Puts a wrist somewhere with the elbow toward [pole], or as much higher as the ground asks. */
    private fun Pose.rest(side: Side, wrist: Vec3, pole: Vec3) {
        reachWrist(side, wrist, pole)
        liftJoint({ gap(frame(forearm(side)).at, ELBOW) }) { reachWrist(side, wrist, pole + normal * it) }
    }

    /** Turns an elbow or a knee up just so far that it clears the ground. */
    private inline fun liftJoint(gap: () -> Double, turnUp: (Double) -> Unit) {
        if (gap() >= 0) return
        var low = 0.0
        var high = 4.0
        repeat(12) {
            val middle = (low + high) / 2
            turnUp(middle)
            if (gap() < 0) low = middle else high = middle
        }
        turnUp(high)
    }

    /** Lifts an arm that would enter the ground. The shoulder stays as it is, so an arm that is just clear does not move. */
    private fun Pose.liftArm(side: Side, clear: Double) {
        val elbow = frame(forearm(side)).at
        val hand = frame(hand(side))
        val under = min(gap(hand.at, WRIST), gap(side)) - clear
        val lift = eased(-under, clear)
        if (lift <= 0 && gap(elbow, ELBOW) >= clear) return
        val girdle = frame(clavicle(side))
        val shoulder = girdle * upperArm(side).offset
        val aim = hand.at + Vec3(0.0, lift, 0.0) - shoulder
        val pole = elbow - mix(shoulder, hand.at, 0.5)
        fold(side, girdle.turn, aim, pole)
        liftJoint({ gap(frame(forearm(side)).at, ELBOW) - clear }) { fold(side, girdle.turn, aim, pole + normal * (it * 0.2)) }
    }

    /** Folds the arm so that the wrist is at [aim] from the shoulder. The forearm keeps its roll and the hand its bend. */
    private fun Pose.fold(side: Side, girdle: Quat, aim: Vec3, pole: Vec3) {
        val upper = forearm(side).offset
        val lower = hand(side).offset
        val square = (aim dot aim).coerceAtMost(ARM_REACH * ARM_REACH * 0.999)
        val flex = acos(((square - (upper dot upper) - (lower dot lower)) / (2 * upper.length * lower.length)).coerceIn(-1.0, 1.0))
        val hinge = turnX(Math.toDegrees(flex))
        this[forearm(side)] = hinge * this[forearm(side)].twistAbout(Vec3.UP)
        this[upperArm(side)] = girdle.inverse() * Quat.aligning(upper + hinge * lower, -Vec3.FORWARD, aim, pole)
        clamp(upperArm(side))
    }

    /** One leg. The ball of the boot keeps its place while the boot rolls over onto its side. */
    private inner class Foot(val side: Side) {
        private val shin = from.frame(shin(side))
        private val boot = from.frame(foot(side))
        private val ball = balls[side.ordinal]
        private val rest = rests[side.ordinal]
        private val under = normal(rest)

        /** A boot that was in the air, or not flat on the ground, comes down from there. */
        private val lifted = boot.at - ankle(boot.turn, from[toe(side)], ball)

        /** 0 for a boot that stands, 1 for one in the air, which goes on with him. */
        private val trails = (boot.at - hipsFrom * thigh(side).offset).let { max(TRAILS, it.z / -it.y) }
        private val free = smooth(0.02, 0.08, lifted.y)
        private val pole = from.frame(thigh(side)).turn * Vec3.FORWARD
        private val straight = max(LEG_REACH * 0.998, (boot.at - hipsFrom * thigh(side).offset).length)
        private var restPole = pole
        private var restTurn = boot.turn

        /** Finds how the leg rests: the knee on the ground in front of him, the boot rolled over with the shin. */
        fun lie(pose: Pose, front: Vec3) {
            if (lay) return stay(pose)
            pose.bend(toe(side))
            repeat(5) {
                val hip = pose.frame(Bone.PELVIS) * thigh(side).offset
                val axis = (ankle(restTurn, pose[toe(side)], rest) - hip).unit()
                val out = (front - axis * (front dot axis)).unit()
                val down = (axis cross out).let { if (it dot normal > 0) -it else it }
                val print = ankle(restTurn, pose[toe(side)], rest)
                fun knee(angle: Double): Double {
                    restPole = out * cos(angle) + down * sin(angle)
                    val miss = pose.reachAnkle(side, print, restPole)
                    val gap = gap(pose.frame(shin(side)).at, KNEE)
                    return 4 * miss + if (gap < 0) -3 * gap else gap
                }
                var best = 0.0
                for (step in doubleArrayOf(PI / 8, PI / 32, PI / 128)) best = (-4..4).map { best + it * step }.minBy(::knee)
                knee(best)
                pose.bend(foot(side), flex = -22.0)
                restTurn = pose.frame(foot(side)).turn
            }
            put(pose, restTurn, restPole)
        }

        /** Sets the leg with the boot turned like this, resting on whatever point of it is lowest. */
        fun put(pose: Pose, turn: Quat, pole: Vec3, ball: Vec3 = rest, clear: Vec3 = Vec3.ZERO) {
            var boot = turn
            repeat(2) {
                val hip = pose.frame(Bone.PELVIS) * thigh(side).offset
                val leg = if (lay) ankle(boot, pose[toe(side)], ball) + clear - hip else pulled(ankle(boot, pose[toe(side)], ball) + clear - hip)
                val ankle = if (leg.length > straight) hip + leg.unit() * straight else hip + leg
                val way = pose.reachable(hip, ankle, pole)
                liftJoint({ gap(pose.frame(shin(side)).at, KNEE) }) { pose.reachAnkle(side, ankle, way + normal * it) }
                pose[foot(side)] = pose.frame(shin(side)).turn.inverse() * turn
                pose.clamp(foot(side))
                // An ankle that could not turn so far leaves the boot otherwise, and it has to stand on another point.
                boot = pose.frame(foot(side)).turn
            }
        }

        /** A hip goes only so far back. Then he pulls the boot along, a little off the ground. */
        private fun pulled(leg: Vec3): Vec3 {
            val over = leg.z + leg.y * trails
            return if (over <= 0) leg else Vec3(leg.x, leg.y + min(0.04, over * 0.5), leg.z - over)
        }

        /** Sets the leg and answers with the knee's direction: [pole], or the nearest one to it with which the hip lets the ankle get there. */
        private fun Pose.reachable(hip: Vec3, ankle: Vec3, pole: Vec3): Vec3 {
            val before = reachAnkle(side, ankle, pole)
            if (before < REACHED) return pole
            val axis = (ankle - hip).unit()
            fun turned(angle: Double) = Quat.about(axis, angle) * pole
            var best = 0.0
            var least = before
            for (step in 1..8) for (sign in SIGNS) {
                if (least < REACHED) break
                val miss = reachAnkle(side, ankle, turned(sign * step * 0.2))
                if (miss < least) { least = miss; best = sign * step * 0.2 }
            }
            if (least < REACHED) {
                var near = best - best.sign * 0.2
                repeat(8) { ((near + best) / 2).let { if (reachAnkle(side, ankle, turned(it)) > REACHED) near = it else best = it } }
            }
            return turned(best).also { reachAnkle(side, ankle, it) }
        }

        /** Where the ankle is when the boot rests on its lowest point with the ball over its print. */
        private fun ankle(turn: Quat, toes: Quat, ball: Vec3): Vec3 {
            val offset = toe(side).offset
            val low = min(HEEL_POINTS.minOf { (turn * (it - offset)) dot under }, TOE_POINTS.minOf { (turn * (toes * it)) dot under })
            return Vec3(ball.x, ground(ball.x, ball.z) - low / under.y, ball.z) - turn * offset
        }

        /** His boot and his knee stay as near their places as they can. A boot that stood under him is drawn along behind. */
        private fun stay(pose: Pose, share: Double = 1.0) {
            if (flat) return
            val behind = ((hipsFrom.at + way.hips - boot.at) dot way.spine) + thigh(side).offset.y
            val short = if (behind > 0.72) 0.0 else LEG_REACH - 0.02 - behind
            pose[toe(side)] = from[toe(side)]
            // The knee of a leg that is drawn along points to the ground.
            val bent = shin.at - mix(pose.frame(Bone.PELVIS) * thigh(side).offset, boot.at, 0.5)
            val pole = if (short > 0) mix(bent.unit(), pose.frame(Bone.PELVIS).turn * Vec3.FORWARD, share) else bent
            val turn = if (short > 0) slerp(boot.turn, pose.frame(Bone.PELVIS).turn, share) else boot.turn
            put(pose, turn, pole, ball - way.spine * (short * share), lifted * (1 - share))
        }

        fun move(pose: Pose, t: Double) {
            if (lay) return stay(pose, smooth(0.08, hipsDown, t))
            val roll = smooth(hipsDown - 0.25, shouldersDown, t)
            val swing = smooth(0.0, hipsDown, t)
            // A boot that rolls over comes off the ground a little, or its toe would scrape. His heels
            // come up as the knees give way, and the toes stay flat until then.
            val heel = HEEL_UP * smooth(0.0, 0.7 * hipsDown, t)
            val turn = slerp(boot.turn * turnX(-heel), restTurn, roll)
            pose[toe(side)] = slerp(from[toe(side)] * turnX(heel), end[toe(side)], roll)
            pose.clamp(toe(side))
            val drawn = smooth(0.05, hipsDown, t)
            val far = (rest - ball).let { sqrt(it.x * it.x + it.z * it.z) }
            val up = min(0.06, far * 0.3) * 4 * drawn * (1 - drawn) + CLEAR * sin(PI * roll)
            // The knee on the side he falls to swings out of the way of the other.
            val out = if (way.spine.x * side.sign > 0) way.spine * (sin(PI * swing) * 0.7) else Vec3.ZERO
            put(pose, turn, mix(pole, restPole, swing) + out, mix(ball, rest - carried(hipsDown) * free, drawn) + carried(t) * free, Vec3.UP * up + lifted * (1 - smooth(0.0, 0.25, t)))
        }
    }

    private fun dropped(t: Double): Double {
        val jerk = GRAVITY / GIVES_WAY
        if (t < GIVES_WAY) return jerk * t * t * t / 6
        val on = t - GIVES_WAY
        return jerk * GIVES_WAY.pow(3) / 6 + GRAVITY * GIVES_WAY / 2 * on + GRAVITY * on * on / 2
    }

    private fun fallTime(drop: Double): Double {
        var t = 0.0
        while (dropped(t) < drop) t += 1.0 / 240
        return max(t, 0.25)
    }

    private fun pose(t: Double): Pose {
        val gives = smooth(0.0, 0.35, t)
        // The trunk topples faster and faster, and the ground stops it.
        val topple = toppled((t - 0.12) / (shouldersDown - 0.12))
        val last = if (lay) smooth(0.0, shouldersDown, t) else smooth(hipsDown, seconds, t)
        // Head and hands arrive last, but the arm he falls on goes down with the trunk.
        val arm = smooth(hipsDown - ARM_EARLY, seconds, t)
        // It reaches out a little before the shoulders land, and so it does not stop with a jerk.
        val under = topple * (2 - topple)
        val shares = Mask { if (it == Bone.NECK || it == Bone.HEAD) last else if (it.side == null) topple else if (it.side == lower) under else arm }
        val pose = from.blend(limp, gives)
        pose.blend(end, 1.0, shares, into = pose)
        pose[Bone.PELVIS] = slerp(hipsFrom.turn, hipsTo.turn, topple)

        val u = (t / hipsDown).coerceIn(0.0, 1.0)
        // Once down he rolls over the ground, so the hips still travel as far as they have to turn.
        val toTurn = (hipsTo.turn * pose[Bone.PELVIS].inverse()).toRotationVector()
        val rolls = (toTurn cross normal) * (ROLLS * smooth(0.0, hipsDown, t))
        val height = hipsFrom.at.y - dropped(t)
        val share = max(smooth(0.0, 1.0, u.pow(1.4)), tipped(height) * smooth(0.0, 0.2, t))
        val across = mix(hipsFrom.at, hipsTo.at - carried(hipsDown), share) + carried(t) - rolls
        pose.pelvis = if (flat) from.pelvis else Vec3(across.x, softMax(height, hipsTo.at.y), across.z) - Bone.PELVIS.rest
        if (!flat) pose.pelvis -= Vec3(0.0, min(0.0, pose.trunkGap()), 0.0)
        if (!flat) for (foot in feet) foot.move(pose, t)
        // The arms come down from above. They would scrape over the ground otherwise.
        if (lay) for (side in Side.entries) pose.lower(side, smooth(0.0, shouldersDown + 0.08, t), t) else for (side in Side.entries) pose.liftArm(side, if (side == lower) min(0.04, 0.2 * (1 - under)) else min(0.10, 0.3 * (1 - arm)))
        return pose
    }

    /** Lets an arm that lay ahead of him down by the short way. What was too low already comes up slowly. */
    private fun Pose.lower(side: Side, share: Double, t: Double) {
        val (first, last) = listOf(from, end).map { it.frame(hand(side)) }
        val (bent, straight) = listOf(from, end).map { it.frame(forearm(side)).at }
        val late = 1 - smooth(0.0, 0.25, t)
        val spare = min(0.0, gap(first.at, WRIST)) * late
        val low = min(0.0, gap(bent, ELBOW)) * late
        val path = mix(first.at, last.at, share)
        // An elbow that comes down from higher up is on its way out before it meets the ground.
        val early = if (this@Fall.flat) 0.0 else 0.10 * smooth(0.05, 0.6 * hipsDown, t) * (1 - smooth(0.7 * hipsDown, shouldersDown + 0.08, t))
        val shoulder = frame(upperArm(side)).at
        val near = (path - shoulder).length
        val wide = if (near < FOLDED && !this@Fall.flat) shoulder + (path - shoulder) * (1 + (FOLDED / near - 1) * smooth(0.0, 0.2, t)) else path
        val wrist = wide + Vec3(0.0, max(0.0, spare - gap(wide, WRIST)), 0.0)
        val outward = (straight - mix(end.frame(upperArm(side)).at, last.at, 0.5)).unit()
        val pole = if (this@Fall.flat) {
            val elbow = mix(bent, straight, share)
            elbow + Vec3(0.0, max(0.0, low - gap(elbow, ELBOW)), 0.0) - mix(shoulder, wrist, 0.5)
        } else mix((bent - mix(from.frame(upperArm(side)).at, first.at, 0.5)).unit(), outward, smooth(0.0, hipsDown, t))
        reachWrist(side, wrist, pole)
        // The elbow slips outward as his shoulder comes down on it.
        liftJoint({ gap(frame(forearm(side)).at, ELBOW) - low - early }) { reachWrist(side, wrist, pole + (outward + normal * 0.3) * it) }
        // The reach forgets how the forearm was rolled.
        val rolled = slerp(from[forearm(side)].twistAbout(Vec3.UP), end[forearm(side)].twistAbout(Vec3.UP), share)
        this[forearm(side)] = this[forearm(side)] * this[forearm(side)].twistAbout(Vec3.UP).inverse() * rolled
        this[hand(side)] = slerp(from[hand(side)], end[hand(side)], share)
    }

    /** How far his speed has taken him. It dies away until the hips are down. */
    private fun carried(t: Double) = (t / hipsDown).coerceAtMost(1.0).let { u -> speed * (hipsDown * (u - u * u + u * u * u / 3)) }

    private fun toppled(u: Double) = when {
        u <= 0 -> 0.0
        u >= 1 -> 1.0
        else -> u * u * (1 + 0.5 * (1 - u))
    }

    /** The larger of [a] and 0, but it leaves 0 gently, from [soft] before it to [soft] after it. */
    private fun eased(a: Double, soft: Double) = if (a <= -soft) 0.0 else if (a >= soft) a else (a + soft) * (a + soft) / (4 * soft)

    private fun softMax(a: Double, b: Double, soft: Double = 0.02) = (a + b + sqrt((a - b) * (a - b) + soft * soft)) / 2

    /** The gun: in his right hand at first, then falling freely, and from the first touch it tips over that point until it lies flat. */
    private inner class Dropped(val carried: Carried) {
        private val local = from.frame(Bone.HAND_R).inverse() * (home.inverse() * carried.frame)
        private val thick = when (carried.weapon) { Weapon.ROCKET -> 0.07; Weapon.LMG -> 0.055; else -> 0.036 }

        /** The points that can touch the ground: muzzle, stock, grip, sights and magazine. */
        private val points = SOCKETS.getValue(carried.weapon).let {
            val box = it.feed?.takeIf { carried.weapon in BOXED }?.let { well -> Vec3(0.0, well.y - 0.16, well.z - 0.03) }
            val back = if (carried.weapon == Weapon.ROCKET) it.feed else it.butt?.plus(Vec3(0.0, -0.06, 0.0))
            listOfNotNull(it.muzzle, back, it.butt?.plus(Vec3(0.0, 0.07, 0.0)), Vec3(0.0, -0.05, 0.0), it.sight?.front, it.sight?.rear, box)
        }

        /** Held by one hand only, it tips over by so many degrees until he lets go. */
        private val tips = (15 + 25 * rng.next()) * if (lay) 0.4 else 1.0

        /** He lets go at the latest when some point of it meets the ground. */
        private val slips = STEPS.firstOrNull { it < loosens + 0.04 && under(held(it)) < 0 }?.let { low ->
            (1..4).map { low - 0.01 * it }.firstOrNull { under(held(it)) >= 0 } ?: 0.0
        }?.coerceAtMost(loosens) ?: loosens
        private val loose = held(slips)

        /** It leaves his hand with the speed and the spin that the hand gave it. */
        private val speed: Vec3
        private val spin: Vec3

        /** How far it drifts away from him as it falls, and how it turns. */
        private var yaw = (if (lay) 30 else 70) * (rng.next() - 0.5)
        private var drift = Vec3.ZERO
        private var touches = slips

        /** The share of its turn that it makes in the air. One that stands on its end turns as it tips over, but one that lands flat would scrape. */
        private var early = 0.0
        private val pivot: Vec3
        private val touched: Frame
        private val flat: Frame
        private val lies: Double

        init {
            val before = held(slips - STEP)
            speed = (loose.at - before.at) * (1 / STEP)
            spin = (loose.turn * before.turn.inverse()).toRotationVector() * ((if (lay) 0.4 else 1.0) / STEP)
            touch()
            early = 1 - smooth(0.2, 0.7, abs((falling(touches).turn * Vec3.FORWARD).y))
            val body = (if (lay) LIMBS else LIMBS + TIP_LIMBS).map { (a, b, thick) -> Triple(end.frame(a).at, end.frame(b).at, thick + this.thick) }
            val ahead = (loose.turn * Vec3.FORWARD).let { Vec3(it.x, 0.0, it.z) }
            // It tips over to where he leaves room for it, and drifts there a little if he leaves none.
            val aside = way.spine cross Vec3.UP
            val ways = (if (lay && !this@Fall.flat) listOf(ahead, aside, -aside, ahead + aside, ahead - aside) else listOf(ahead - way.spine * 0.7, ahead, -way.spine)).map { it.unit() }
            val drifts = listOf(Vec3.ZERO) + listOf(0.08, 0.16, 0.24, 0.32).flatMap { far -> ways.map { it * far } }
            val mine = yaw
            val air = touches - slips
            val tries = drifts.filter { it.length <= max(1.5 * air, if (this@Fall.flat) 0.24 else if (lay) 0.32 else 0.0) }.flatMap { to -> (if (lay) SLIGHT else TURNS).map { to to mine + it } }
                .filter { (_, turn) -> abs(turn) * early <= 900 * air }.ifEmpty { listOf(Vec3.ZERO to 0.0) }
            fun room(to: Pair<Vec3, Double>): Double {
                drift = to.first
                yaw = to.second
                return free(laid(falling(touches)), body)
            }
            room(tries.firstOrNull { room(it) > 0 } ?: tries.maxBy(::room))
            touch()
            touched = falling(touches)
            pivot = lowest(touched)
            flat = laid(touched)
            lies = touches + max(0.08, touched.turn.degreesTo(flat.turn) / if (lay) 380 else 480)
        }

        private fun touch() {
            var t = slips
            while (t < slips + 0.6 && under(falling(t)) > 0) t += STEP
            touches = max(t, slips + STEP)
        }

        private fun falling(t: Double): Frame {
            val on = t - slips
            val aside = if (touches > slips) smooth(slips, touches, t) else 1.0
            return Frame(loose.at + speed * on + drift * aside - Vec3(0.0, GRAVITY * on * on / 2, 0.0), turnY(yaw * early * aside) * Quat.ofRotationVector(spin * on) * loose.turn)
        }

        /** Flat on the ground, with the point that touched first still in its place. */
        private fun laid(touched: Frame): Frame {
            val point = lowest(touched)
            val spot = touched * point
            val n = normal(spot)
            val ahead = (touched.turn * Vec3.FORWARD).let { Vec3(it.x, 0.0, it.z) }.let { if (it.length < 0.1) Vec3.FORWARD else it.unit() }
            val along = turnY(yaw * (1 - early)) * ahead
            val side = if (carried.weapon in LOPSIDED || (touched.turn * Vec3.RIGHT).y < 0) -1.0 else 1.0
            val turn = Quat.aligning(Vec3.FORWARD, Vec3.RIGHT * side, (along - n * (along dot n)).unit(), n)
            return Frame(Vec3(spot.x, ground(spot.x, spot.z) + thick / n.y, spot.z) - turn * point, turn)
        }

        /** How much room there is between the gun and the nearest limb, seen from above. */
        private fun free(gun: Frame, body: List<Triple<Vec3, Vec3, Double>>): Double {
            val spots = points.flatMap { point -> SHARES.map { gun * (point * it) } }
            return body.minOf { (from, to, thick) -> spots.minOf { apart(it, from, to) } - thick }
        }

        /** How far a point is from the line between two others, seen from above. */
        private fun apart(p: Vec3, a: Vec3, b: Vec3): Double {
            val (x, z) = b.x - a.x to b.z - a.z
            val u = (((p.x - a.x) * x + (p.z - a.z) * z) / max(1e-9, x * x + z * z)).coerceIn(0.0, 1.0)
            return hypot(p.x - a.x - x * u, p.z - a.z - z * u)
        }

        private fun held(t: Double) = held(t, pose(t))
        private fun held(t: Double, pose: Pose) = (pose.frame(Bone.HAND_R) * local).let { Frame(it.at, it.turn * turnX(-tips * smooth(0.0, 2 * loosens, t))) }

        private fun lowest(gun: Frame) = points.minBy { gap(gun * it, thick) }
        private fun under(gun: Frame) = gap(gun * lowest(gun), thick)

        /** A gun that is in the ground when he dies comes up out of it gently. */
        private val rises = under(home.inverse() * carried.frame) < -0.03

        fun at(t: Double, pose: Pose): Carried {
            val frame = when {
                rises -> smooth(0.0, RISES, t).let { u -> (home.inverse() * carried.frame).let { Frame(mix(it.at, flat.at, u), slerp(it.turn, flat.turn, u)) } }
                t <= slips -> held(t, pose)
                t <= touches -> falling(t)
                t >= lies -> flat
                else -> {
                    // It swivels on its end first and then goes down.
                    val part = (t - touches) / (lies - touches)
                    val u = part * (1 + part) / 2
                    val late = yaw * (1 - early)
                    val turn = turnY(late * smooth(0.0, 0.8, part)) * slerp(touched.turn, turnY(-late) * flat.turn, u)
                    val tipping = Frame(mix(touched * pivot, flat * pivot, u) - turn * pivot, turn)
                    Frame(tipping.at - Vec3(0.0, min(0.0, under(tipping)), 0.0), turn)
                }
            }
            return Carried(carried.weapon, home * frame)
        }
    }
}

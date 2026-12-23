package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.Cover
import app.sherdil.rules.DT
import app.sherdil.rules.Feed
import app.sherdil.rules.Foe
import app.sherdil.rules.Item
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.minus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val GRAVITY = 9.81

/** Seconds in which his right arm takes the gun down, when he lets go of it, and when each hand is up. */
private const val LOWERED = 0.44
private const val LETS_GO = 0.38
private const val RIGHT_LEAVES = 0.40
private const val RIGHT_UP = 1.10
private const val LEFT_UP = 0.75

/** What his trunk and his hips did before is over after so many seconds. */
private const val SETTLES = 0.55

/** So many seconds after he stops, his body is over his boots again. A sprinting man is not carried farther than from this speed. */
private const val BRAKES = 0.20
private const val SLOWS = 0.12
private const val FASTEST = 5.0

/** Seconds in which his hands go behind him and he kneels, and in which he takes up arms again. */
private const val HANDS_BEHIND = 1.10
private const val KNEELS = 1.40
private const val ARMS_AGAIN = 0.60

/** Long after anything he does. For a man whose beginning nobody saw. */
private const val LONG_AGO = 1000.0

/** The gun lies this far to his side, clear of his boots. */
private const val BESIDE = 0.34

/** How far the middle of the grip is above the ground when the gun lies on its side. */
private val Weapon.lies get() = when (this) {
    Weapon.ROCKET -> 0.13
    Weapon.LMG -> 0.095
    Weapon.INSAS, Weapon.UBGL, Weapon.SMG -> 0.05
    else -> 0.035
}

/** A box reaches this far out of the gun. */
private const val BOX = 0.22

private const val KNEE_RADIUS = 0.078
private const val KNEELING_HEEL = 62.0

/** The thigh of a man who sits on his heels goes back from the knee by so much. */
private const val SITS_BACK = 0.29
private const val APART = 0.115

private val TRUNK = listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)
private val ARMS = Side.entries.map { side -> Bone.entries.filter { bone -> generateSequence(bone) { it.parent }.any { it == clavicle(side) } } }
private val ONLY_ARM = ARMS.map { arm -> Mask { if (it in arm) 1.0 else 0.0 } }

/**
 * How a man gives up, stands with his hands beside his head, is tied, and takes up arms again. The rules stand him up when he
 * gives up, and let a tied man be as low as a crouched one, so he kneels only then. His legs stay those of the walk until he is tied.
 * The gun he lets go of is the one that the rules lay at his feet, and it is drawn here for as long as it lies there.
 */
internal class Yield(private val seed: Long) {
    private var tick = 0L
    private var surrender: Surrender? = null
    private var tied: Tie? = null
    private var again: Again? = null

    /** The ticks in which each began, or null when nobody saw it. */
    private var gaveUp: Long? = null
    private var bound: Long? = null
    private var rose = 0L

    /** Where the rules had him after the last tick, and how far he came in it. */
    private var place = Vec2(0.0, 0.0)
    private var step = Vec2(0.0, 0.0)

    /** Whether he is drawn from here, and not only by his walk and his arms. */
    val shows get() = surrender != null || tied != null || again != null

    /** Whether he will be drawn differently after this tick, so his last moment is needed. */
    fun turns(foe: Foe) = foe.surrendered != (surrender != null) || tied != null

    /** [last] is what was drawn at the end of the tick before, or null when nobody saw that. [base] answers with walk and arms at a fraction. */
    fun observe(world: World, foe: Foe, last: FoeMoment?, base: (Double) -> FoeMoment) {
        val stepped = if (world.tick == tick + 1) foe.pos - place else Vec2(0.0, 0.0)
        val speed = step * (1 / DT)
        if (world.tick != tick) {
            place = foe.pos
            step = stepped
        }
        tick = world.tick
        if (tied != null) clear()
        val gives = surrender
        if (foe.surrendered) {
            again = null
            if (gives == null) {
                gaveUp = if (last != null) tick else null
                surrender = Surrender(last, speed, base(if (last != null) 0.0 else 1.0), world, foe)
            } else gives.look(world)
            surrender!!.hold(since(gaveUp, 1.0), base(1.0), base(0.5))
        } else if (gives != null) {
            again = if (last != null) Again(last, base(0.0)) else null
            rose = tick
            surrender = null
        } else if (again != null && since(rose, 0.0) > ARMS_AGAIN) again = null
    }

    /** He is tied and no longer among the foes of the world, so he keeps the last place he stood in. */
    fun tie(world: World, last: FoeMoment?, place: Placement?) {
        tick = world.tick
        surrender?.look(world)
        if (tied != null) return
        val stands = last ?: FoeMoment(AT_EASE.copy(), place ?: return, null)
        bound = if (last != null) tick else null
        tied = Tie(stands, world.terrain::height)
    }

    private fun clear() {
        surrender = null
        tied = null
        again = null
    }

    private fun since(from: Long?, fraction: Double) = if (from == null) LONG_AGO + (tick + fraction) * DT else (tick - from + fraction) * DT

    fun sample(fraction: Double, base: () -> FoeMoment): FoeMoment {
        tied?.let { return FoeMoment(it.at(since(bound, fraction)), it.start.placement, surrender?.lying(since(bound, fraction) + LONG_AGO)) }
        surrender?.let { return it.at(since(gaveUp, fraction), base()) }
        return again!!.at(since(rose, fraction), base())
    }

    /** His gun that has left his hand. A dead man's body still has it beside him. Null while he holds it and when somebody took it. */
    fun lying(fraction: Double) = if (surrender?.holds == false) surrender?.lying(since(gaveUp, fraction)) else null

    fun look(world: World) {
        tick = world.tick
        surrender?.look(world)
    }

    /** From any pose to standing with both hands up. */
    private inner class Surrender(private val start: FoeMoment?, speed: Vec2, base: FoeMoment, world: World, foe: Foe) {
        private val rng = Rng((seed xor foe.id) * -0x61c8864680b583ebL)
        private val from = (start ?: base).pose
        private val settle = Settle(from, base.pose)
        private val home = base.placement.frame
        private val up = raised()
        private val slow = 5.0 + 2 * rng.next()
        private val phase = 2 * PI * rng.next()

        /** The rules stop him dead. His hips go on with the speed he had, slow down, and come back over his boots. */
        private val runs = Vec3(speed.x, 0.0, speed.y).let { it * min(1.0, FASTEST / max(it.length, 1e-9)) }
        private val brakes = mix(SETTLES, BRAKES, min(1.0, runs.length / 3))
        private val hips = home * (Bone.PELVIS.rest + from.pelvis)

        /** From where the base has his hips to where they are. The height is left to [settle]. */
        private fun carried(t: Double, base: Pose, at: Frame): Vec3 {
            val rest = 1 - smooth(0.0, brakes, t)
            if (start == null || rest <= 0) return Vec3.ZERO
            val on = min(t, SLOWS)
            val free = hips + runs * (on - on * on / (2 * SLOWS))
            val far = (at.turn.inverse() * (free - at * (Bone.PELVIS.rest + base.pelvis))).copy(y = 0.0) * rest
            return far - Vec3(0.0, far.length * far.length * 2.0, 0.0)
        }

        /** The hand that held the gun goes down with it first. */
        private val low = AT_EASE.copy()
        private val local: Frame? = start?.gun?.let { from.frame(Bone.HAND_R).inverse() * (home.inverse() * it.frame) }

        init {
            if (local != null) lower(low, local) else low.bend(Bone.UPPER_ARM_R, flex = 5.0, aside = 14.0)
        }

        private val place = foe.pos
        private val gun = lies(world, foe)?.let { Let(it, world) } ?: start?.gun?.let { Let(null, world) }

        private fun lower(pose: Pose, local: Frame) {
            val inGun = local.inverse() * palm(Side.RIGHT).local
            pose.reachHand(Side.RIGHT, Frame(Vec3(0.33, 0.84, -0.02), turnY(-6.0) * turnX(-38.0)) * inGun, Vec3(0.5, -0.1, 1.0))
        }

        private fun raised() = AT_EASE.copy().also { pose ->
            for (side in Side.entries) {
                val lift = 24.0 + 8 * rng.next()
                val chest = pose.frame(Bone.CHEST)
                val shoulder = chest * Vec3(side.sign * 0.177, 0.12, -0.01)
                val out = Math.toRadians(lift).let { Vec3(side.sign * StrictMath.cos(it), StrictMath.sin(it), -0.22).unit() }
                val elbow = shoulder + out * Bone.FOREARM_R.offset.length
                val wrist = elbow + Vec3(side.sign * (-0.04 + 0.10 * rng.next()), 1.0, -0.10).unit() * Bone.HAND_R.offset.length
                val turn = Quat.aligning(-Vec3.UP, Vec3.RIGHT * -side.sign, Vec3(side.sign * 0.10, 1.0, -0.02), Vec3.FORWARD)
                val palm = palm(side).local
                pose.reachHand(side, Frame(wrist + turn * palm.at, turn * palm.turn), Vec3(side.sign, -0.5, 0.0))
                pose.open(side)
            }
        }

        fun look(world: World) { gun?.look(world) }
        fun hold(t: Double, base: FoeMoment, half: FoeMoment) { gun?.hold(t, base, half) }
        val holds get() = gun?.holds
        fun lying(t: Double) = gun?.at(t, null, home)
        fun at(t: Double, base: FoeMoment) = body(t, base.pose, base.placement.frame).let { FoeMoment(it, base.placement, gun?.at(t, it, base.placement.frame)) }

        fun body(t: Double, base: Pose, at: Frame): Pose {
            val pose = settle.at(smooth(0.0, SETTLES, t), base, carried(t, base, at))
            val calm = smooth(0.0, 0.8, t)
            pose[Bone.HEAD] = pose[Bone.HEAD] * turnX(-5 * calm)
            for (side in Side.entries) {
                val right = side == Side.RIGHT
                val lowers = if (right) smooth(0.0, LOWERED, t) else 0.0
                val rises = if (right) smooth(RIGHT_LEAVES, RIGHT_UP, t) else smooth(0.04, LEFT_UP, t)
                pose.arm(side, from, low, lowers)
                pose.arm(side, pose, up, rises)
                // Arms that are held up are never quite still.
                pose[upperArm(side)] = pose[upperArm(side)] * turnX(1.2 * rises * sin(2 * PI * t / slow + phase + side.ordinal))
                pose.clamp(upperArm(side))
            }
            return pose
        }

        /** The gun: in his right hand, then falling, then beside him where the rules have laid it. */
        private inner class Let(private val item: Item?, world: World) {
            private var there = true
            private val weapon = item?.gun?.weapon ?: start!!.gun!!.weapon
            private val height = world.terrain::height
            private val ends = SOCKETS.getValue(weapon).let { listOf(it.muzzle, it.butt ?: Vec3.ZERO) }

            /** Where its box goes in. That of the machine pistol goes in from the left, so this gun lies with its left side up. */
            private val feed = SOCKETS.getValue(weapon).feed?.takeIf { weapon.feed == Feed.CLOSED_BOLT }
            private val sideways = feed != null && feed.x < -0.02

            /** Its ends, the foot of its grip and the foot of its box. */
            private val corners = ends + Vec3(0.0, -0.10, 0.0) + listOfNotNull(feed?.let { it - (if (sideways) Vec3.RIGHT else Vec3.UP) * BOX })
            private val flat = flat(item?.pos ?: place, world.cover.toList())

            /** Where the hand had it at the end of the last tick and half a tick before that. */
            private var last = start?.gun?.frame
            private var before = last
            private var left = 0.0
            private var speed = Vec3.ZERO
            private var spin = Vec3.ZERO
            private var lands = 0.0
            var holds = local != null
                private set

            fun look(world: World) {
                if (item != null) there = world.items.any { it.id == item.id }
            }

            /** One more tick in his hand, up to [t]. He lets go in time, and earlier when an end of the gun would meet the ground. */
            fun hold(t: Double, base: FoeMoment, half: FoeMoment) {
                if (!holds) return
                val next = hand(body(t, base.pose, base.placement.frame), base.placement.frame)
                val loose = last!!
                if (t < LETS_GO && above(next) > 0.0) {
                    before = hand(body(t - DT / 2, half.pose, half.placement.frame), half.placement.frame)
                    last = next
                    return
                }
                holds = false
                left = t - DT
                speed = (loose.at - before!!.at) * (2 / DT)
                spin = (loose.turn * before!!.turn.inverse()).toRotationVector() * (2 / DT)
                lands = left + (speed.y + sqrt(speed.y * speed.y + 2 * GRAVITY * max(0.05, loose.at.y - flat.at.y))) / GRAVITY
            }

            private fun hand(pose: Pose, home: Frame) = home * (pose.frame(Bone.HAND_R) * local!!)

            /** How far its lowest point is above the ground. */
            private fun above(gun: Frame) = corners.minOf { end -> (gun * end).let { it.y - weapon.lies - height(Vec2(it.x, it.z)) } }

            private fun flat(at: Vec2, cover: List<Cover>): Frame {
                val middle = (ends[0] + ends[1]) * 0.5
                fun lying(right: Double, ahead: Double, turn: Double): Frame {
                    val spot = home.turn * Vec3(right, 0.0, -ahead) + Vec3(at.x, 0.0, at.y)
                    val n = normal(spot)
                    val way = home.turn * turnY(turn) * Vec3.FORWARD
                    val attitude = Quat.aligning(Vec3.FORWARD, if (sideways) -Vec3.RIGHT else Vec3.RIGHT, (way - n * (way dot n)).unit(), n)
                    val grip = spot - attitude * middle
                    return Frame(Vec3(grip.x, height(Vec2(grip.x, grip.z)) + weapon.lies, grip.z), attitude)
                }
                val spots = listOf(lying(BESIDE, 0.05, -8.0), lying(BESIDE, -0.15, -8.0), lying(0.0, 0.42, 80.0), lying(0.0, -0.45, 80.0), lying(-BESIDE, 0.0, 8.0))
                return spots.firstOrNull { spot -> (0..4).none { i -> cover.any { it.shape.has((spot * mix(ends[0], ends[1], i / 4.0)).let { p -> Vec2(p.x, p.z) }) } } } ?: spots[0]
            }

            private fun normal(at: Vec3) = 0.3.let { r ->
                Vec3(height(Vec2(at.x - r, at.z)) - height(Vec2(at.x + r, at.z)), 2 * r, height(Vec2(at.x, at.z - r)) - height(Vec2(at.x, at.z + r))).unit()
            }

            fun at(t: Double, pose: Pose?, home: Frame): Carried? {
                if (!there) return null
                if (holds) return Carried(start!!.gun!!.weapon, hand(pose!!, home))
                val loose = last
                if (loose == null || t >= lands) return Carried(weapon, flat)
                val on = t - left
                val u = on / (lands - left)
                val still = on * (1 - u) * (1 - u)
                val across = mix(loose.at, flat.at, u * u * (3 - 2 * u)) + speed * still
                val frame = Frame(
                    Vec3(across.x, loose.at.y + speed.y * on - GRAVITY * on * on / 2, across.z),
                    slerp(Quat.ofRotationVector(spin * still) * loose.turn, flat.turn, u * u * (3 - 2 * u)),
                )
                // The end that comes down first stays on the ground while the rest follows.
                return Carried(weapon, frame.copy(at = frame.at - Vec3(0.0, min(0.0, above(frame)), 0.0)))
            }
        }
    }

    /** What the rules laid at his feet when he gave up. */
    private fun lies(world: World, foe: Foe) = world.items.lastOrNull { it.gun != null && it.pos == foe.pos }

    /** He takes his hands behind him and kneels where he stood. */
    private inner class Tie(val start: FoeMoment, height: (Vec2) -> Double) {
        private val from = start.pose
        private val home = start.placement.frame
        private val ground = { p: Vec3 -> (home * p).let { height(Vec2(it.x, it.z)) } - home.at.y }
        private val rng = Rng((seed + 77) * -0x61c8864680b583ebL)
        private val phase = 2 * PI * rng.next()
        private val bow = 3 * rng.next()
        private val balls = Side.entries.map { from.frame(foot(it)) * toe(it).offset }
        private val yaws = Side.entries.map { side -> (from.frame(foot(side)).turn * Vec3.FORWARD).let { Math.toDegrees(atan2(it.x, -it.z)) } }
        private val rests = ((balls[0] + balls[1]) * 0.5).let { middle -> Side.entries.map { Vec3(it.sign * APART, 0.0, middle.z) } }
        private val end = Side.entries.map { side -> knee(side) }

        /** His hips when he sits on his heels, level with his knees. */
        private val sits = Vec3(0.0, end.map { it.y }.average() + sqrt(square(Bone.SHIN_R.offset.length) - square(SITS_BACK)) + Bone.PELVIS.rest.y - Bone.THIGH_R.rest.y, end.map { it.z }.average() + SITS_BACK)
        private val roll = Quat.arc(Vec3.RIGHT, (end[0] - end[1]).let { Vec3(it.x, it.y, 0.0) }.unit())
        private val kneeling = AT_EASE.copy().apply {
            bend(Bone.WAIST, flex = 5.0 + bow)
            bend(Bone.SPINE, flex = 4.0)
            bend(Bone.CHEST, flex = 3.0)
            bend(Bone.NECK, flex = 13.0 + bow)
            bend(Bone.HEAD, flex = 11.0)
        }
        private val aside = AT_EASE.copy().apply {
            for (side in Side.entries) {
                bend(upperArm(side), flex = -8.0, aside = 34.0)
                bend(forearm(side), flex = 30.0, twist = 10.0)
            }
        }
        private val behind = AT_EASE.copy().also { pose ->
            for (side in Side.entries) {
                val right = side == Side.RIGHT
                val turn = Quat.aligning(-Vec3.UP, Vec3.RIGHT * -side.sign, Vec3(-side.sign * 0.75, -0.62, 0.10), Vec3(-side.sign * 0.1, 0.0, 1.0))
                val palm = palm(side).local
                pose.reachHand(side, Frame(Vec3(side.sign * 0.02, if (right) 1.03 else 0.985, if (right) 0.235 else 0.205), turn * palm.turn), Vec3(side.sign * 0.8, 0.0, 0.7))
                pose.relax(side)
            }
        }

        private fun square(a: Double) = a * a

        /** Where a knee comes down when the boot stands on its toes. */
        private fun knee(side: Side): Vec3 {
            val ankle = sole(side, rests[side.ordinal], 0.0).let { print -> (print * (toe(side).offset + Vec3(0.0, foot(side).rest.y, 0.0))) - (print.turn * turnX(-KNEELING_HEEL)) * toe(side).offset }
            var ahead = Bone.FOOT_R.offset.length
            var at = ankle
            repeat(3) {
                at = Vec3(ankle.x, 0.0, ankle.z - ahead).let { it.copy(y = ground(it) + KNEE_RADIUS) }
                ahead = sqrt(square(Bone.FOOT_R.offset.length) - square(ankle.y - at.y))
            }
            return at
        }

        /** The print of a boot whose ball is over [ball]. */
        private fun sole(side: Side, ball: Vec3, yaw: Double): Frame {
            val slope = { way: Vec3 -> ground(ball + way * 0.1) - ground(ball - way * 0.1) }
            val n = Vec3(-slope(Vec3.RIGHT) / 0.2, 1.0, -slope(Vec3(0.0, 0.0, 1.0)) / 0.2).unit()
            val way = turnY(-yaw) * Vec3.FORWARD
            val turn = Quat.aligning(Vec3.UP, Vec3.FORWARD, n, way)
            return Frame(ball.copy(y = ground(ball)) - turn * Vec3(toe(side).offset.x, 0.0, toe(side).offset.z), turn)
        }

        fun at(t: Double): Pose {
            val down = smooth(0.10, KNEELS, t)
            val back = smooth(0.0, HANDS_BEHIND, t)
            val pose = from.copy()
            for (bone in TRUNK) pose[bone] = slerp(from[bone], kneeling[bone], down)
            val breath = smooth(0.5, KNEELS, t) * sin(2 * PI * t / 3.7 + phase)
            pose[Bone.WAIST] = pose[Bone.WAIST] * turnX(-9 * sin(PI * down))
            pose[Bone.CHEST] = pose[Bone.CHEST] * turnX(1.3 * breath)
            pose[Bone.HEAD] = pose[Bone.HEAD] * turnX(-0.9 * breath) * turnY(down * 4 * sin(2 * PI * t / 11 + phase))
            for (side in Side.entries) {
                val out = smooth(0.0, 0.55, back)
                val into = smooth(0.35, 1.0, back)
                pose.arm(side, from, aside, out)
                pose.arm(side, pose, behind, into)
                pose.clamp(upperArm(side))
            }
            pose[Bone.PELVIS] = slerp(from[Bone.PELVIS], roll, down)
            val hips = Bone.PELVIS.rest + from.pelvis
            pose.pelvis = Vec3(mix(hips.x, sits.x, down), mix(hips.y, sits.y, down), mix(hips.z, sits.z, smooth(0.0, 0.85, down))) - Bone.PELVIS.rest
            val heel = KNEELING_HEEL * smooth(0.0, 0.75, down)
            repeat(3) {
                val deep = Side.entries.minOf { side ->
                    val drawn = smooth(0.05, 0.8, down)
                    val was = balls[side.ordinal]
                    val far = (rests[side.ordinal] - was).let { sqrt(it.x * it.x + it.z * it.z) }
                    val print = sole(side, mix(was, rests[side.ordinal], drawn), yaws[side.ordinal] * (1 - drawn))
                    val lift = Vec3.UP * (min(0.05, far * 0.4) * 4 * drawn * (1 - drawn))
                    pose.plantFoot(side, print.copy(at = print.at + lift), heel, pole = Vec3(side.sign * 0.04, -0.15 * down, -1.0))
                    pose.frame(shin(side)).at.let { it.y - ground(it) - KNEE_RADIUS }
                }
                if (deep > -0.0005) return pose
                pose.pelvis -= Vec3(0.0, deep, 0.0)
            }
            return pose
        }
    }

    /** From standing with his hands up to what the living body shows. The gun comes up from the ground into his hands. */
    private class Again(private val last: FoeMoment, base: FoeMoment) {
        private val settle = Settle(last.pose, base.pose)

        fun at(t: Double, base: FoeMoment): FoeMoment {
            val share = smooth(0.0, ARMS_AGAIN, t)
            if (share >= 1.0) return base
            val pose = settle.at(share, base.pose)
            for (side in Side.entries) pose.arm(side, last.pose, base.pose, share)
            val gun = base.gun?.let { now ->
                val lay = last.gun?.frame ?: now.frame
                Carried(now.weapon, Frame(mix(lay.at, now.frame.at, share), slerp(lay.turn, now.frame.turn, share)))
            }
            return FoeMoment(pose, base.placement, gun)
        }
    }
}

/** Trunk and hips go over from where they were to what the base shows, and the boots stay in the prints of the base. */
private class Settle(private val from: Pose, base: Pose) {
    private val turns = (TRUNK + Bone.PELVIS).filter { from[it].degreesTo(base[it]) > 1e-6 }
    private val hips = from.pelvis - base.pelvis
    private val none = hips.length < 1e-9 && turns.isEmpty()

    /** [carried] moves his hips instead of what they were beside at first. */
    fun at(share: Double, base: Pose, carried: Vec3? = null): Pose {
        val pose = base.copy()
        if ((none || share >= 1.0) && (carried == null || carried == Vec3.ZERO)) return pose
        for (bone in TRUNK + Bone.PELVIS) pose[bone] = slerp(from[bone], base[bone], share)
        pose.pelvis = base.pelvis + (hips * (1 - share)).let { if (carried == null) it else carried + Vec3(0.0, it.y, 0.0) }
        for (side in Side.entries) {
            val boot = base.frame(foot(side))
            val hip = base.frame(thigh(side)).at
            val toTurn = pose[Bone.PELVIS] * base[Bone.PELVIS].inverse()
            val out = base.frame(shin(side)).at - (hip + boot.at) * 0.5
            pose.reachAnkle(side, boot.at, slerp(Quat.IDENTITY, toTurn, 0.5) * out)
            pose[foot(side)] = pose.frame(shin(side)).turn.inverse() * boot.turn
        }
        return pose
    }
}

/** Sets one arm to a share of the way between those of two poses. */
private fun Pose.arm(side: Side, a: Pose, b: Pose, share: Double) {
    if (a !== this) for (bone in ARMS[side.ordinal]) this[bone] = a[bone]
    if (share > 0) blend(b, share, ONLY_ARM[side.ordinal], into = this)
}

private fun Pose.open(side: Side) {
    curl(side, Digit.THUMB, -6.0)
    for (digit in Digit.entries.drop(1)) curl(side, digit, 6.0, 10.0, 6.0)
}

private fun Pose.relax(side: Side) {
    curl(side, Digit.THUMB, 12.0)
    for (digit in Digit.entries.drop(1)) curl(side, digit, 22.0 + 3 * digit.ordinal, 30.0, 16.0)
}

private fun Shape.has(p: Vec2) = when (this) {
    is Shape.Box -> p.x in x..x + w && p.y in y..y + h
    is Shape.Circle -> (p.x - x) * (p.x - x) + (p.y - y) * (p.y - y) < r * r
}

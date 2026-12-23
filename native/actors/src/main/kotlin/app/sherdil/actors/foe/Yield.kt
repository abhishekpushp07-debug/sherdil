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
import kotlin.math.abs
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

/** Seconds in which his hands go behind him, he sits down and lays one leg down, and in which he takes up arms again. */
private const val HANDS_BEHIND = 1.10
private const val SITS_FROM = 0.35
private const val SITS = 1.70
private const val LIES_LEG = 2.20
private const val ARMS_AGAIN = 0.60

/** Long after anything he does. For a man whose beginning nobody saw. */
private const val LONG_AGO = 1000.0

/** The gun lies this far to his side, clear of his boots. */
private const val BESIDE = 0.34
private const val LEFT_BESIDE = 0.42

/** How far the middle of the grip is above the ground when the gun lies on its side. */
private val Weapon.lies get() = when (this) {
    Weapon.ROCKET -> 0.13
    Weapon.LMG -> 0.095
    Weapon.INSAS, Weapon.UBGL, Weapon.SMG -> 0.05
    else -> 0.035
}

/** A box reaches this far out of the gun. */
private const val BOX = 0.22

/** The leg that lies: how far its ankle is from the hip and how many degrees it points outward. */
private const val LIES_AHEAD = 0.79
private const val OUTWARD = 14.0

/** With his gun beside him the leg goes almost straight ahead. */
private const val STRAIGHT = 7.0
private val ALONG = listOf(0.35, 0.55, 0.75, 0.9, 1.0)
private val HEEL = listOf(-0.045, 0.045).flatMap { x -> listOf(Vec3(x, -0.10, 0.065), Vec3(x, 0.0, 0.075)) }
private const val SEAT_HEIGHT = 0.172

/** The knee that is up rises square to the ground under its boot, so that the ankle can lie flat. */
private const val KNEE_RISES = 1.2

/** The hips of a sitting man are so far behind the balls of his boots, and these so far from the middle. */
private const val SITS_BEHIND = 0.59
private const val APART = 0.115

/** Places under his seat for the ground, and round it for whatever is in the way. All seen from where he stood. */
private val SEAT_SPOTS = listOf(Vec3.ZERO, Vec3(0.09, 0.0, 0.0), Vec3(-0.09, 0.0, 0.0))
/** His elbows go so far to either side, but above a gun on the ground. */
private const val ELBOW = 0.3
private val SEAT = listOf(0.0, 0.2, -0.2, ELBOW, -ELBOW).flatMap { x -> listOf(0.3, 0.5, 0.65, 0.8).map { x to it } }.filter { (x, z) -> abs(x) < 0.25 || z > 0.45 }
private val BOOTS = listOf(-0.22, -0.12, 0.12, 0.22).flatMap { x -> listOf(x to -0.2, x to -0.3) }
private val GUN_SPOTS = listOf(-0.4, 0.0, 0.5, 1.0)

private val TRUNK = listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)
private val ARMS = Side.entries.map { side -> Bone.entries.filter { bone -> generateSequence(bone) { it.parent }.any { it == clavicle(side) } } }
private val ONLY_ARM = ARMS.map { arm -> Mask { if (it in arm) 1.0 else 0.0 } }

/**
 * How a man gives up, stands with his hands beside his head, is tied, and takes up arms again. The rules stand him up when he
 * gives up, and let a tied man be as low as a crouched one, so he sits only then. His legs stay those of the walk until he is tied.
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
    private var dropped: Dropped? = null
    private var fell = 0L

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
        dropped = null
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
        tied = Tie(stands, world.terrain::height, world.cover.toList(), lying(1.0))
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
    fun lying(fraction: Double) = dropped?.at(since(fell, fraction)) ?: if (surrender?.holds == false) surrender?.lying(since(gaveUp, fraction)) else null

    /** Where that gun comes to rest. */
    fun rests() = dropped?.at(LONG_AGO) ?: if (surrender?.holds == false) surrender?.lying(LONG_AGO) else null

    /** He dies after [last]. A gun on its way up to his hands falls back to the ground. */
    fun dies(world: World, last: FoeMoment) {
        val lay = again?.takeIf { since(rose, 1.0) < ARMS_AGAIN }?.lay ?: return
        dropped = Dropped(last.gun ?: return, lay.frame.turn, last.placement.frame.turn * Vec3(0.2, 0.0, -0.3), world.terrain::height)
        fell = world.tick
    }

    fun look(world: World) {
        tick = world.tick
        surrender?.look(world)
    }

    /** From any pose to standing with both hands up. */
    private inner class Surrender(private val start: FoeMoment?, speed: Vec2, base: FoeMoment, world: World, foe: Foe) {
        private val rng = Rng((seed xor foe.id) * -0x61c8864680b583ebL)
        private val from = (start ?: base).pose

        /** On a side where cover stands close he keeps his elbow before him instead of outward. */
        private val near = Side.entries.map { near(it, base.placement.frame, world.cover.toList()) }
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
        private val who = foe.id
        private val gun = lies(world, foe)?.let { Let(it, world) } ?: start?.gun?.let { Let(null, world) }

        private fun lower(pose: Pose, local: Frame) {
            val inGun = local.inverse() * palm(Side.RIGHT).local
            pose.reachHand(Side.RIGHT, (if (near[Side.RIGHT.ordinal]) Frame(Vec3(0.12, 0.92, -0.30), turnY(25.0) * turnX(-48.0)) else Frame(Vec3(0.33, 0.84, -0.02), turnY(-6.0) * turnX(-38.0))) * inGun, Vec3(0.5, -0.1, 1.0))
        }

        private fun raised() = AT_EASE.copy().also { pose ->
            for (side in Side.entries) {
                val lift = 24.0 + 8 * rng.next()
                val chest = pose.frame(Bone.CHEST)
                val shoulder = chest * Vec3(side.sign * 0.177, 0.12, -0.01)
                val out = if (near[side.ordinal]) Vec3(side.sign * 0.12, 0.35, -1.0).unit() else Math.toRadians(lift).let { Vec3(side.sign * StrictMath.cos(it), StrictMath.sin(it), -0.22).unit() }
                val elbow = shoulder + out * Bone.FOREARM_R.offset.length
                val wrist = elbow + Vec3(side.sign * (if (near[side.ordinal]) -0.1 else -0.04 + 0.10 * rng.next()), 1.0, -0.10).unit() * Bone.HAND_R.offset.length
                val turn = Quat.aligning(-Vec3.UP, Vec3.RIGHT * -side.sign, Vec3(side.sign * 0.10, 1.0, -0.02), Vec3.FORWARD)
                val palm = palm(side).local
                pose.reachHand(side, Frame(wrist + turn * palm.at, turn * palm.turn), if (near[side.ordinal]) Vec3(side.sign * 0.1, -1.0, -0.6) else Vec3(side.sign, -0.5, 0.0))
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
                val far = BESIDE + 0.14 * Rng((seed xor who) * 0x2545f4914f6cdd1dL).next()
                val spots = listOf(lying(far, 0.05, -8.0), lying(far, -0.15, -8.0), lying(far, 0.38, -8.0), lying(-LEFT_BESIDE, 0.0, 8.0), lying(-LEFT_BESIDE, 0.38, 8.0), lying(0.0, 0.42, 80.0), lying(0.0, -0.45, 80.0))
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

    /** He takes his hands behind him, sits down where he stood, and lays one leg out in front of him. */
    private inner class Tie(val start: FoeMoment, height: (Vec2) -> Double, private val cover: List<Cover>, gun: Carried?) {
        private val from = start.pose
        private val home = start.placement.frame
        private val ground = { p: Vec3 -> (home * p).let { height(Vec2(it.x, it.z)) } - home.at.y }
        private val rng = Rng(((seed + 77) * 0x2545f4914f6cdd1dL).let { it xor (it ushr 32) })
        private val phase = 2 * PI * rng.next()
        private val balls = Side.entries.map { from.frame(foot(it)) * toe(it).offset }
        private val yaws = Side.entries.map { side -> (from.frame(foot(side)).turn * Vec3.FORWARD).let { Math.toDegrees(atan2(it.x, -it.z)) } }

        /** What he must not sit on or lay his leg over: cover, and the gun if it lies there. */
        private val barrel = gun?.let { lies -> (GUN_SPOTS.map { SOCKETS.getValue(lies.weapon).muzzle * it } + Vec3(0.0, -0.15, -0.1)).map { home.inverse() * (lies.frame * it) } }.orEmpty()
        private fun cover(x: Double, z: Double) = (home * Vec3(x, 0.0, z)).let { Vec2(it.x, it.z) }.let { at -> cover.any { it.shape.has(at) } }
        private fun taken(x: Double, z: Double) = Vec3(x, 0.0, z).let { spot ->
            cover(x, z) || abs(x) != ELBOW && barrel.any { (it - spot).copy(y = 0.0).length < 0.10 }
        }

        /** With no room behind him he first steps forward. */
        private val ahead = (0..5).map { it * 0.1 }.minBy { step -> (SEAT + BOOTS).count { (x, z) -> taken(x, z - step) } }

        /** With cover close round him he sits straight. */
        private val tight = (SEAT + BOOTS).any { (x, z) -> cover(x * 1.25, z * 1.25 - ahead) }
        private val rests = ((balls[0] + balls[1]) * 0.5).let { middle ->
            val before = if (tight) 0.0 else 0.09 * rng.next() - 0.045
            Side.entries.map { Vec3(it.sign * (APART + 0.05 * rng.next()), 0.0, middle.z - ahead + it.sign * before) }
        }

        /** The leg he lays down, and how many degrees it points outward. One man in five keeps both knees up, and so does everyone without room on either side. */
        private val lays = (if (rng.next() < 0.5) Side.entries else Side.entries.reversed()).let { sides ->
            val wide = OUTWARD + 12 * rng.next()
            val folds = rng.next() < 0.2
            sides.flatMap { listOf(it to wide, it to STRAIGHT) }.firstOrNull { (side, outward) ->
                !folds && ALONG.none { far ->
                    val spot = Vec3(side.sign * 0.1, 0.0, rests[0].z + SITS_BEHIND) + way(side, outward) * far
                    taken(spot.x, spot.z) || cover(spot.x - 0.08, spot.z) || cover(spot.x + 0.08, spot.z)
                }
            }
        }
        private val laid = lays?.first
        private val leg = laid ?: Side.LEFT
        private val outward = lays?.second ?: STRAIGHT
        private fun way(side: Side, outward: Double) = Math.toRadians(outward).let { Vec3(side.sign * StrictMath.sin(it), 0.0, -StrictMath.cos(it)) }

        /** Two men side by side must not sit alike: how he leans back, turns, holds his head, and how far his leg is out. Neighbours look to different sides. */
        private val behindBoots = SITS_BEHIND + 0.08 * rng.next()
        private val leans = 6 * rng.next()
        private val turned = if (tight) 0.0 else -leg.sign * 9 * rng.next()
        private val gaze = (12 + 20 * rng.next()) * if (seed % 2 == 0L) 1 else -1
        private val nods = 8 * rng.next()
        private val reach = LIES_AHEAD - 0.03 * rng.next()
        private val slow = 0.85 + 0.4 * rng.next()
        private val away = -leg.sign

        /** His hips on the ground, behind his boots. */
        private val sits = Vec3(away * 0.02, 0.0, (rests[0].z + rests[1].z) / 2 + behindBoots).let { it.copy(y = seat(it)) }
        private val tilt = (ground(sits + Vec3.RIGHT * 0.2) - ground(sits - Vec3.RIGHT * 0.2)) / 0.4

        /** How far the ground rises before him, in degrees. He leans back with it a little, but no farther than he can hold his back upright. */
        private val rises = Math.toDegrees(atan2(ground(rests[0]) + ground(rests[1]) - 2 * (sits.y - SEAT_HEIGHT), 2 * behindBoots)).coerceIn(-10.0, 10.0)
        private val sitting = AT_EASE.copy().apply {
            this[Bone.PELVIS] = Quat.arc(Vec3.RIGHT, Vec3(1.0, tilt, 0.0).unit()) * turnY(turned) * turnX(14.0 + leans + rises)
            this[Bone.WAIST] = turnZ(-Math.toDegrees(tilt) * 0.5)
            this[Bone.SPINE] = turnZ(-Math.toDegrees(tilt) * 0.5)
            pelvis = sits - Bone.PELVIS.rest
            this[Bone.WAIST] = this[Bone.WAIST] * turnX(-6.0 - rises / 2)
            this[Bone.SPINE] = this[Bone.SPINE] * turnX(-5.0 - rises / 2)
            bend(Bone.CHEST, flex = 4.0)
            bend(Bone.NECK, flex = 3.0, twist = gaze * 0.4)
            bend(Bone.HEAD, flex = nods, twist = gaze * 0.6)
        }
        private val aside = AT_EASE.copy().apply {
            for (side in Side.entries) {
                val near = near(side, home, cover)
                bend(upperArm(side), flex = if (near) 10.0 else -8.0, aside = if (near) 8.0 else 34.0)
                bend(forearm(side), flex = if (near) 60.0 else 30.0, twist = 10.0)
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

        /** The leg that lies goes a little outward, on the heel of its boot. */
        private val boot = turnY(-leg.sign * (outward + 12)) * turnX(62.0)
        private val ankle = sitting.copy().frame(thigh(leg)).at.let { hip ->
            (hip + way(leg, outward) * reach).let { at -> at.copy(y = HEEL.maxOf { ground(at + boot * it) - (boot * it).y }) }
        }
        private val still = moved(1.0, 1.0, 1.0)

        /** How high the joint of his hips is when he sits there. */
        private fun seat(at: Vec3) = SEAT_SPOTS.maxOf { ground(at + it) } + SEAT_HEIGHT

        /** The print of a boot whose ball is over [ball]. */
        private fun sole(side: Side, ball: Vec3, yaw: Double): Frame {
            val slope = { way: Vec3 -> ground(ball + way * 0.1) - ground(ball - way * 0.1) }
            val n = Vec3(-slope(Vec3.RIGHT) / 0.2, 1.0, -slope(Vec3(0.0, 0.0, 1.0)) / 0.2).unit()
            val turn = Quat.aligning(Vec3.UP, Vec3.FORWARD, n, turnY(-yaw) * Vec3.FORWARD)
            return Frame(ball.copy(y = ground(ball)) - turn * Vec3(toe(side).offset.x, 0.0, toe(side).offset.z), turn)
        }

        /** Hips and legs: [drawn] is how far his boots are in place, [down] his hips, and [folded] the leg that lies. */
        private fun moved(drawn: Double, down: Double, folded: Double): Pose {
            val pose = from.copy()
            for (bone in TRUNK) pose[bone] = slerp(from[bone], sitting[bone], down)
            pose[Bone.PELVIS] = slerp(from[Bone.PELVIS], sitting[Bone.PELVIS], down)
            // On the way down he leans forward over his boots.
            val lean = sin(PI * down)
            pose[Bone.PELVIS] = turnX(-22 * lean) * pose[Bone.PELVIS]
            pose[Bone.WAIST] = pose[Bone.WAIST] * turnX(-8 * lean)
            val hips = Bone.PELVIS.rest + from.pelvis
            val over = hips.z - ahead * drawn
            pose.pelvis = Vec3(mix(hips.x, sits.x, down), mix(hips.y, sits.y, down), mix(over, sits.z, 0.35 * down + 0.65 * down * down)) - Bone.PELVIS.rest
            for (side in Side.entries) {
                val i = side.ordinal
                // One boot after the other.
                val step = if (side == laid) smooth(0.0, 0.55, drawn) else smooth(0.45, 1.0, drawn)
                val far = (rests[i] - balls[i]).let { sqrt(it.x * it.x + it.z * it.z) }
                val print = sole(side, mix(balls[i], rests[i], step), mix(yaws[i], side.sign * 6.0, step))
                val lift = Vec3.UP * (min(0.05, far * 0.4) * 4 * step * (1 - step))
                pose.plantFoot(side, print.copy(at = print.at + lift), 16 * lean * lean, pole = Vec3(side.sign * 0.12, 0.0, -1.0) + print.turn * Vec3.UP * (KNEE_RISES * down))
                if (side == laid && folded > 0) lay(pose, folded)
            }
            return pose
        }

        private fun lay(pose: Pose, share: Double) {
            val was = pose.frame(foot(leg))
            val at = mix(was.at, ankle, share)
            pose.reachAnkle(leg, at.copy(y = at.y + 0.03 * 4 * share * (1 - share)), mix(Vec3(leg.sign * 0.12, KNEE_RISES, -1.0).unit(), Vec3(leg.sign * 0.45, 1.0, -0.2).unit(), share))
            pose[foot(leg)] = pose.frame(shin(leg)).turn.inverse() * slerp(was.turn, boot, share)
            pose.clamp(foot(leg))
            pose[toe(leg)] = slerp(pose[toe(leg)], Quat.IDENTITY, share)
        }

        fun at(t: Double): Pose {
            val back = smooth(0.0, HANDS_BEHIND, t)
            val down = smooth(SITS_FROM, SITS, t)
            val pose = if (t >= LIES_LEG) still.copy() else moved(smooth(0.0, SITS_FROM + 0.25, t), down, smooth(SITS - 0.12, LIES_LEG, t))
            // Signs of life: he breathes, shifts his weight and looks round now and then.
            val calm = smooth(SITS, SITS + 1.2, t)
            val breath = calm * sin(2 * PI * t / (3.7 * slow) + phase)
            val shift = calm * sin(2 * PI * t / (8.9 * slow) + phase)
            val look = calm * sin(2 * PI * t / (12.7 * slow) + 2 * phase).let { it * it * it }
            pose[Bone.WAIST] = pose[Bone.WAIST] * turnZ(1.8 * shift)
            pose[Bone.CHEST] = pose[Bone.CHEST] * turnX(1.3 * breath)
            pose[Bone.NECK] = pose[Bone.NECK] * turnY(9 * look)
            pose[Bone.HEAD] = pose[Bone.HEAD] * turnX(-0.9 * breath) * turnZ(-1.0 * shift) * turnY(15 * look)
            for (side in Side.entries) {
                pose.arm(side, from, aside, smooth(0.0, 0.55, back))
                pose.arm(side, pose, behind, smooth(0.35, 1.0, back))
                pose.clamp(upperArm(side))
            }
            return pose
        }
    }

    /** From standing with his hands up to what the living body shows. The gun comes up from the ground into his hands. */
    private class Again(private val last: FoeMoment, base: FoeMoment) {
        private val settle = Settle(last.pose, base.pose)
        val lay = last.gun

        fun at(t: Double, base: FoeMoment): FoeMoment {
            val share = smooth(0.0, ARMS_AGAIN, t)
            if (share >= 1.0) return base
            val pose = settle.at(share, base.pose)
            for (side in Side.entries) pose.arm(side, last.pose, base.pose, share)
            val gun = base.gun?.let { now ->
                val lay = lay?.frame ?: now.frame
                Carried(now.weapon, Frame(mix(lay.at, now.frame.at, share), slerp(lay.turn, now.frame.turn, share)))
            }
            return FoeMoment(pose, base.placement, gun)
        }
    }
}

private fun near(side: Side, home: Frame, cover: List<Cover>) = listOf(0.35, 0.48, 0.6).any { x ->
    listOf(-0.05, -0.4).any { z -> (home * Vec3(side.sign * x, 0.0, z)).let { Vec2(it.x, it.z) }.let { at -> cover.any { it.shape.has(at) } } }
}

/** A gun that falls out of his hands, goes on by up to [away] and comes to lie on its side. */
private class Dropped(private val gun: Carried, private val turn: Quat, away: Vec3, height: (Vec2) -> Double) {
    private val from = gun.frame
    private val drift = away * ((from.at.y - height(Vec2(from.at.x, from.at.z))) / 0.7).coerceIn(0.0, 1.0)
    private val low = height(Vec2(from.at.x + drift.x, from.at.z + drift.z)) + gun.weapon.lies
    private val lands = sqrt(2 * max(0.0, from.at.y - low) / GRAVITY)

    fun at(t: Double): Carried {
        val u = if (lands > 0) min(1.0, t / lands) else 1.0
        return Carried(gun.weapon, Frame((from.at + drift * u).copy(y = mix(from.at.y, low, u * u)), slerp(from.turn, turn, u)))
    }
}

private val LIMBS = Side.entries.flatMap { listOf(Triple(thigh(it), shin(it), 0.10), Triple(shin(it), foot(it), 0.08), Triple(foot(it), toe(it), 0.14), Triple(upperArm(it), forearm(it), 0.07), Triple(forearm(it), hand(it), 0.09)) } +
    listOf(Triple(Bone.PELVIS, Bone.CHEST, 0.19), Triple(Bone.CHEST, Bone.HEAD, 0.17), Triple(Bone.HAND_R, Bone.MIDDLE_3_R, 0.07), Triple(Bone.HAND_L, Bone.MIDDLE_3_L, 0.07))

/** Metres of room between a gun on the ground and the man, seen from above. Below 0 he lies on it. */
internal fun roomBeside(gun: Carried, man: FoeMoment): Double {
    val sockets = SOCKETS.getValue(gun.weapon)
    val back = sockets.butt ?: Vec3.ZERO
    val spots = (0..8).map { gun.frame * mix(back, sockets.muzzle, it / 8.0) } + listOfNotNull(sockets.feed?.let { gun.frame * (it - Vec3.UP * 0.12) })
    val body = solve(man.pose, man.placement)
    return LIMBS.minOf { (one, two, thick) ->
        val a = body[one].at
        val way = (body[two].at - a).copy(y = 0.0)
        spots.minOf { spot ->
            val to = (spot - a).copy(y = 0.0)
            (to - way * ((to dot way) / max(1e-9, way dot way)).coerceIn(0.0, 1.0)).length
        } - thick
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

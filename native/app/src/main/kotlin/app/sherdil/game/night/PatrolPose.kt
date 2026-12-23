package app.sherdil.game.night

import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.walk.Walker
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Pose as GuardPose
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Guard
import app.sherdil.rules.Stance
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.sign

/** An occupant owns its pose history. Never carry it across a checkpoint restore. */
internal class PatrolPose(private val id: Long, private val player: Boolean) {
    private val walker = Walker(id)
    private val warning = if (player) null else GuardTell()
    private val lowStance = if (player) LowStancePose() else null
    private val recent = if (player) Recent(id) else null
    private val dressing = if (player) DressingMotion() else null
    val dressingOpacity get() = dressing?.opacity ?: 0f
    val dressingLength get() = dressing?.length ?: 0f
    private val solved = Solved()
    private val skin = FloatArray(PALETTE_FLOATS)
    private val bones = ByteBuffer.allocateDirect(64 * (JOINTS + 1))
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var packed = false
    private val movingBox = if (player) FloatArray(16) else null
    private val movingAction = if (player) FloatArray(4) else null
    var magazineDelta: FloatArray? = null
        private set
    var mechanism: FloatArray? = null
        private set
    private var weaponFrame: Frame? = null
    private var sentry: GuardSample? = null
    private var reaction: GuardImpact? = null
    private var gait: World? = null
    private var liftTick = -1L
    private var liftGun: Long? = null
    private var previousRaise = .0
    private var reloadLift = .0

    // Walker plants heels and toes separately, before it solves the knees and hips.
    // Give only that read-only observer the visible incline. Reuse its small view of
    // the current bodies and resume from the source clock, never step this world.
    private fun onSnow(world: World): World {
        val guard = if (player) null else world.foe(id)
        var view = gait
        if (view == null || view.soldier !== world.soldier || view.foes.firstOrNull() !== guard) {
            val ground = world.terrain
            val snow = object : Terrain {
                override fun height(at: Vec2) = snowHeight(at.y)
                override fun surface(at: Vec2) = ground.surface(at)
            }
            view = World(world.seed, world.size, world.soldier, world.nextId, listOfNotNull(guard), terrain = snow)
            gait = view
        }
        view.resumeAt(world.moment)
        return view
    }

    fun observe(world: World) {
        packed = false
        magazineDelta = null
        mechanism = null
        walker.observe(onSnow(world))
        warning?.observe(world, id)
        recent?.observe(world)
        lowStance?.observe(world)
        if (player && world.tick != liftTick) {
            liftTick = world.tick
            val body = world.soldier
            val serial = body.gun?.serial
            if (serial != liftGun) {
                previousRaise = .0
                reloadLift = .0
                liftGun = serial
            }
            val history = checkNotNull(recent)
            dressing?.observe(world, history.sinceShot == 0L)
            // Advance on rules ticks even when rendering skips a frame. The
            // shoulder solver eases this share and applies its own loading dip.
            val pose = upperPose(body, history.sinceShot, history.sinceHurt)
            reloadLift = when (pose) {
                UpperPose.LOADING -> minOf(1.0, previousRaise + .10)
                UpperPose.IDLE -> maxOf(.0, reloadLift - .10)
                else -> .0
            }
            previousRaise = when (pose) {
                UpperPose.SHOOTING, UpperPose.HURT -> 1.0
                UpperPose.IDLE -> maxOf(reloadLift, release(history.sinceShot))
                else -> reloadLift
            }
        }
    }

    private fun release(sinceShot: Long?) = if (sinceShot == null) .0 else
        (1 - (sinceShot + 1 - FLASH_TICKS) / 7.0).coerceIn(.0, 1.0)

    /** The flash and the renderer share one solve, even when a frame covers several ticks. */
    fun muzzle(world: World): Vec3? {
        val weapon = if (player) world.soldier.gun?.weapon else world.foe(id)?.kind?.weapon
        if (weapon == null) return null
        if (!packed) matrices(world)
        return weaponFrame?.times(SOCKETS.getValue(weapon).muzzle)
    }

    fun matrices(world: World): FloatBuffer {
        if (packed) {
            bones.rewind()
            return bones
        }
        val moment = walker.sample(1.0)
        if (!player) return guard(world, moment.pose, moment.placement)
        val body = world.soldier
        check(id == body.id)
        val place = if (body.raised == 0.0) moment.placement else
            moment.placement.copy(feet = moment.placement.feet + Vec3.UP * body.raised)
        val posture = checkNotNull(lowStance)
        val base = signalClimbPose(moment.pose, place, body)
        val pose = posture.apply(base, body, place.heading, moment.placement.feet.y)
        val weapon = body.gun?.weapon
        val history = recent!!
        val sinceShot = history.sinceShot
        val upper = upperPose(body, sinceShot, history.sinceHurt)
        if (upper == UpperPose.ROLLING) {
            val tuck = shoulderRoll(body, weapon, posture.prone, history.aim()?.heading)
            return pack(tuck.pose, tuck.place, tuck.gun?.let { tuck.place.frame * it })
        }
        if (weapon == null) return pack(pose, place, null)
        // A kill can clear the target on the shot tick. Follow through on the
        // last bearing while the flash is visible, then lower over seven ticks.
        val release = if (upper == UpperPose.IDLE && body.action == null) release(sinceShot) else .0
        val posted = body.shelter?.let { it.guard == Guard.PEEKING && it.ticks == 0 } == true &&
            (weapon == Weapon.INSAS || weapon == Weapon.AK) && body.action == null &&
            body.hp > .0 && body.stance == Stance.STAND && sinceShot != null
        // The next shot always starts on its true sight line. Let the stock
        // move against the shoulder during the intervening ticks, then lower
        // from that hold rather than dipping between rounds of one burst.
        val reaction = if (!posted) .0 else when (sinceShot) {
            1L -> if (weapon == Weapon.AK) 3.25 else 2.65
            2L -> 1.18
            3L -> .34
            else -> .0
        }
        val brace = if (posted) (1.0 - ((sinceShot ?: 0L) - 4L) / 9.0).coerceIn(.0, 1.0) else .0
        val raised = maxOf(brace, when (upper) {
            UpperPose.IDLE -> maxOf(release, reloadLift)
            UpperPose.LOADING -> reloadLift
            UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> 0.0
            UpperPose.SETTLING -> (1 - body.aim.settle / ceil(weapon.settle / DT).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            else -> 1.0
        })
        val low = if (body.hp <= 0 || upper == UpperPose.ROLLING || upper == UpperPose.CLIMBING) .0 else posture.prone
        // Share a prone pistol turn over four of its six settling ticks.
        // Both hands can then follow the sights with two ticks left to aim.
        val trail = if (weapon == Weapon.PISTOL && upper == UpperPose.SETTLING)
            low * minOf(.75, 1.5 * raised) else release
        val aim = history.aim(1.0 - trail)
        val heading = aim?.heading ?: Math.toDegrees(body.heading)
        val stance = if (body.stance == Stance.STAND) 0.0 else 1.0
        val pitch = (aim?.pitch ?: .0) + reaction
        val direction = heading - Math.toDegrees(place.heading)
        val dip = history.dip()
        val shelter = body.shelter?.takeIf { edge ->
            weapon == Weapon.INSAS && body.action == null && low == .0 &&
                (upper == UpperPose.IDLE || upper == UpperPose.SETTLING ||
                    upper == UpperPose.SHOOTING && sinceShot != null && sinceShot >= FLASH_TICKS) &&
                world.cover.any { it.id == edge.cover && it.kind == CoverKind.SANDBAG_WALL }
        }
        val bearing = Math.IEEEremainder(direction - moment.pose.hips, 360.0)
        val upright = when {
            low >= 1.0 -> null
            shelter == null -> hold(weapon, pose, stance, pitch, bearing, raised, dip)
            else -> behindBags(pose, shelter, place.heading) {
                // The barrel clears the top before turning out to meet the sights.
                hold(weapon, pose, stance, pitch, bearing, maxOf(.60, raised), dip)
            }
        }
        val hold = if (low == .0) checkNotNull(upright)
            else bracedHold(pose, weapon, low, direction, pitch, raised, dip, upright, posture.crawl, posture.slope)
        val hands = history.hands(hold.pouch)
        if (hands != null) weaponParts(weapon, hands)
        val held = if (hands == null) hold else hold.with(weapon, hands)
        val man = checkNotNull(dressing).apply(held, weapon, direction, low)
        val gun = if (upper == UpperPose.SHOOTING && (sinceShot ?: Long.MAX_VALUE) >= FLASH_TICKS &&
            body.action == null && body.raised == 0.0 && body.stance == Stance.STAND &&
            SOCKETS.getValue(weapon).butt != null
        ) stairCarry(body.pos, place, man.pose, man.gun, weapon) else man.gun
        return pack(man.pose, place, place.frame * gun)
    }

    private fun weaponParts(weapon: Weapon, hands: Handling) {
        val feed = SOCKETS.getValue(weapon).feed ?: return
        val loose = weapon == Weapon.SHOTGUN || weapon == Weapon.SNIPER || weapon == Weapon.LMG
        val box = hands.box
        if (box != null && (loose || weapon == Weapon.INSAS || weapon == Weapon.AK || weapon == Weapon.PISTOL)) {
            if (loose || box.at != feed || box.place.turn != Quat.IDENTITY) {
                magazineDelta = magazine(box.place, feed, loose)
            }
        }
        // A bolt or lid can move while the other hand carries a round.
        // In grip space the motion stays in the YZ plane. Four scalars
        // suffice for rotation about the hinge plus translation.
        if (weapon == Weapon.SNIPER && hands.bolt != .0) {
            val action = checkNotNull(movingAction)
            action.fill(0f)
            action[3] = (BOLT_TRAVEL * hands.bolt).toFloat()
            mechanism = action
        } else if (weapon == Weapon.LMG && hands.lid != .0) {
            val (pivot, end) = lidEnds(feed, hands.lid)
            val axis = (end - pivot).unit()
            val c = axis.z - 1.0
            val s = -axis.y
            val action = checkNotNull(movingAction)
            action[0] = c.toFloat()
            action[1] = s.toFloat()
            action[2] = (s * pivot.z - c * pivot.y).toFloat()
            action[3] = (-s * pivot.y - c * pivot.z).toFloat()
            mechanism = action
        }
    }

    // The box is baked seated. Rotate about the lip, then take the lip to
    // the palm. A zero delta leaves an inactive or slung weapon unchanged.
    private fun magazine(to: Frame, well: Vec3, loose: Boolean): FloatArray {
        val delta = checkNotNull(movingBox)
        fun put(i: Int, v: Vec3) {
            delta[i] = v.x.toFloat()
            delta[i + 1] = v.y.toFloat()
            delta[i + 2] = v.z.toFloat()
        }
        put(0, to.turn * Vec3.RIGHT - Vec3.RIGHT)
        put(4, to.turn * Vec3.UP - Vec3.UP)
        put(8, Vec3.FORWARD - to.turn * Vec3.FORWARD)
        put(12, to.at - to.turn * well)
        // Only the three spatial components act on a point. W enables
        // loose rounds, which disappear once inside the closed action.
        delta[15] = if (loose) 1f else 0f
        return delta
    }

    // The sloping rails start 56 cm either side of the approach. When the
    // sights point diagonally across one, lean inside it before the first
    // tread. Ease out at the foot, leaving the climbing pose and legs alone.
    private fun stairCarry(at: Vec2, place: Placement, pose: Pose, gun: Frame, weapon: Weapon): Frame {
        val east = at.x - STAIR_FOOT.x
        val edge = maxOf(abs(at.y - STAIR_FOOT.y), east - BODY_RADIUS)
        if (east <= .0 || edge >= 1.25) return gun
        val axis = gun.turn * Vec3.FORWARD
        val forward = place.frame.turn * axis
        val diagonal = smooth(.60, .94, -2 * forward.x * abs(forward.z))
        if (diagonal == .0) return gun
        // The right shoulder makes the two diagonals asymmetric. A short
        // lean can clear a glancing muzzle, not a barrel far over the rail.
        val tip = place.frame * (gun * SOCKETS.getValue(weapon).muzzle)
        val reach = abs(tip.z - at.y)
        val skim = smooth(.40, .53, reach) * smooth(.75, .64, reach)
        if (skim == .0) return gun
        // Limit the approach by the available reach. Multiplying the two
        // ramps amplified shoulder sway as the walker turned onto the stair.
        val approach = minOf(smooth(1.25, BODY_RADIUS, edge), skim)
        val lean = approach * smooth(.0, 2 * BODY_RADIUS, east) * diagonal * sign(forward.z)
        // Rotate about the barrel direction. Move both hands, sight and
        // shoulder together, keeping the gun fixed relative to the chest.
        val grip = pose.frame(Bone.CHEST).inverse() * gun
        val roll = Quat.about(axis, Math.toRadians(13.0 * lean))
        fun bend(bone: Bone) {
            val parent = pose.frame(bone.parent!!).turn
            pose[bone] = parent.inverse() * roll * parent * pose[bone]
        }
        bend(Bone.WAIST)
        bend(Bone.SPINE)
        bend(Bone.CHEST)
        return pose.frame(Bone.CHEST) * grip
    }

    // Use FoeBody's walker and grip solver directly so an N022 search has
    // a distinct ready position without solving either arm a second time.
    fun lastGuard(world: World): GuardSample {
        check(!player)
        if (!packed) matrices(world)
        return checkNotNull(sentry)
    }

    fun flinch(hit: GuardImpact) {
        reaction = hit
    }

    fun settle(sample: GuardSample) {
        pack(sample.pose, sample.place, sample.gun)
    }

    private fun guard(world: World, pose: Pose, ground: Placement): FloatBuffer {
        val foe = checkNotNull(world.foe(id))
        val place = if (foe.raised == 0.0) ground else ground.copy(feet = ground.feet + Vec3.UP * foe.raised)
        if (foe.surrendered) {
            sentry = GuardSample(pose, place, null)
            return pack(pose, place, null)
        }
        val weapon = foe.kind.weapon
        val tell = checkNotNull(warning)
        val raised = when {
            foe.aiming -> .5 + .5 * tell.ready
            Minds.of(world)[foe].pose == GuardPose.AIM -> .5
            else -> 0.0
        }
        // Only a firing solution follows the player's elevation. Pistols
        // have no shoulder stock, so their solver uses pitch for low ready.
        val pitch = when {
            foe.aiming -> {
                val man = world.soldier
                val rise = snowHeight(man.pos.y) + man.eyes - snowHeight(foe.pos.y) - foe.eyes
                val target = Math.toDegrees(atan2(rise, distance(foe.pos, man.pos)))
                mix(if (weapon == Weapon.PISTOL) -12.0 else .0, target, tell.ready)
            }
            weapon == Weapon.PISTOL -> -24.0 * (1.0 - raised)
            else -> 0.0
        }
        val bearing = Math.toDegrees(Math.IEEEremainder(foe.heading - place.heading, 2 * Math.PI)) - pose.hips
        val held = hold(weapon, pose, if (foe.stance == Stance.STAND) 0.0 else 1.0, pitch, bearing, raised)
        val braced = tell.brace(held.pose)
        val hit = reaction
        val live = if (hit == null) braced else hit.recoil(braced, (world.tick - hit.tick).toInt())
        val gun = if (live === held.pose) held.gun else
            live.frame(Bone.CHEST) * held.pose.frame(Bone.CHEST).inverse() * held.gun
        sentry = GuardSample(live, place, place.frame * gun)
        return pack(live, place, place.frame * gun)
    }

    private fun pack(pose: Pose, place: Placement, gun: Frame?): FloatBuffer {
        palette(solve(pose, place, solved), skin)
        bones.clear()
        bones.put(skin)
        // The last rigid joint is in hand space already. Collapse a missing rifle to a point.
        column(gun?.turn?.times(Vec3.RIGHT) ?: Vec3.ZERO)
        column(gun?.turn?.times(Vec3.UP) ?: Vec3.ZERO)
        column(gun?.turn?.times(-Vec3.FORWARD) ?: Vec3.ZERO)
        column(gun?.at ?: place.feet, 1f)
        bones.flip()
        weaponFrame = gun
        packed = true
        return bones
    }

    private fun column(v: Vec3, w: Float = 0f) {
        bones.put(v.x.toFloat()).put(v.y.toFloat()).put(v.z.toFloat()).put(w)
    }
}

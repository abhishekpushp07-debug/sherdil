package app.sherdil.game.night

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.palm
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.toeTip
import app.sherdil.actors.rig.upperArm
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.gap
import kotlin.math.abs

/** A render-only handoff. The simulation can drop the target immediately. */
internal class FallenGuard(
    val foe: Foe,
    val rig: PatrolPose,
    val impact: GuardImpact,
    val style: FallStyle,
    private val source: GuardSample,
    cover: List<Cover> = emptyList(),
) {
    private val duration = impact.duration(style)
    private val side = when (style) {
        FallStyle.LEFT -> -.98
        FallStyle.RIGHT -> .98
        else -> impact.side
    }
    private var packedTick = -1
    var age = 0
        private set
    private val sourceFeet = Vec2(source.place.feet.x, source.place.feet.z)
    private val walls = cover.asSequence()
        .filter { it.kind == CoverKind.BRICK_WALL || it.kind == CoverKind.SANDBAG_WALL }
        .mapNotNull { wall ->
            val gap = wall.shape.gap(sourceFeet)
            if (gap <= 2.1) gap to wall else null
        }
        .sortedBy { it.first }
        .take(4)
        .map { FallWall(it.second) }
        .toList()

    private val drop = source.gun?.let { GuardWeaponDrop(it, foe.kind.weapon, source.place, side, walls) }
    private val plan = if (walls.isEmpty()) FallPlan(BodyFall.NORMAL)
        else plan(BodyFall.NORMAL) ?: plan(BodyFall.REVERSE) ?: plan(BodyFall.KNEEL)
            ?: FallPlan(BodyFall.KNEEL, LEFT_ARM or RIGHT_ARM)
    private val landing = sample(duration)
    private val wound = if (plan.path == BodyFall.KNEEL) source.place.feet else impact.onBody(landing)
    val contact = Vec3(wound.x, snowHeight(wound.z) + foe.raised, wound.z)
    private var touched = -1
    // The terrain material reserves 0 for an empty slot and 1..16 for dry ground.
    // Once fully grown its fade uses wall time, even after an especially slow fall.
    val markClock: Int get() = when {
        touched < 0 || age < touched || age >= 900 -> 0
        age >= 60 -> age + 1
        else -> 17 + age - touched
    }
    val drying: Boolean get() = touched >= 0 && age - touched < 11

    private fun nearLanding(placed: GuardSample): Boolean {
        if (plan.path == BodyFall.KNEEL) {
            for (limb in Side.entries) {
                val knee = placed.place.frame * placed.pose.frame(shin(limb)).at
                if (knee.y - snowHeight(knee.z) - foe.raised <= .115) return true
            }
            return false
        }
        val p = impact.onBody(placed)
        val dx = p.x - wound.x
        val dz = p.z - wound.z
        return dx * dx + dz * dz <= .11 * .11 && p.y <= wound.y + .045
    }

    private fun body(frame: Int, path: BodyFall): GuardSample {
        if (frame == 0) return source
        val elapsed = (frame.toDouble() / duration).coerceIn(.0,1.0)
        val t = when (style) {
            FallStyle.STUMBLE -> elapsed * (.57 + .43 * elapsed)
            FallStyle.BUCKLE -> elapsed + .28 * elapsed * (1.0 - elapsed)
            else -> elapsed
        }
        if (path == BodyFall.KNEEL) return kneeDrop(t, frame)
        val reverse = path == BodyFall.REVERSE
        val place = if (reverse) source.place else impact.placement(source.place, style, t)
        val start = impact.recoil(source.pose, frame)
        val pose = fallenGuardPose(start, place, t, if (reverse) -side else side, impact.forward != reverse, impact.zone)
        return GuardSample(pose, place, source.gun)
    }

    private fun kneeDrop(t: Double, frame: Int): GuardSample {
        // Keep the horizontal root fixed if neither full-length fall fits.
        // Both knees fold behind the thigh. The boots carry the load until
        // the knee pads meet the ground, then the head rolls to the hit side.
        val drop = smooth(.0, .83, t)
        val slump = smooth(.41, .98, t)
        val target = AT_EASE.copy()
        target.bend(Bone.WAIST, flex = 8.0, aside = 5.0 * side)
        target.bend(Bone.CHEST, flex = 12.0 * slump, twist = 10.0 * side)
        target.bend(Bone.NECK, flex = 21.0 * slump, aside = 14.0 * side * slump)
        for (limb in Side.entries) {
            target.bend(thigh(limb), flex = 42.0, aside = 7.0)
            target.bend(shin(limb), flex = 145.0)
            target.bend(foot(limb), flex = 38.0)
            target.bend(toe(limb), flex = 21.0)
            target.bend(upperArm(limb), flex = 12.0, aside = 17.0)
            target.bend(forearm(limb), flex = 21.0 + 9.0 * limb.sign * side)
        }
        val pose = impact.recoil(source.pose, frame).blend(target, drop)
        val rig = solve(pose, source.place)
        val raised = source.place.feet.y - snowHeight(source.place.feet.z)
        var gap = Double.POSITIVE_INFINITY
        fun rest(point: Vec3, radius: Double) {
            gap = minOf(gap, point.y - raised - snowHeight(point.z) - radius)
        }
        for (limb in Side.entries) {
            rest(rig[heel(limb)].at, .007 * drop)
            rest(rig[toeTip(limb)].at, .012 * drop)
            rest(rig[foot(limb)].at, .085)
            rest(rig[shin(limb)].at, .085)
        }
        pose.pelvis -= Vec3.UP * (gap * smooth(.0, .11, t))
        return GuardSample(pose, source.place, source.gun)
    }

    private fun plan(path: BodyFall): FallPlan? {
        val clean = FallPlan(path)
        val blocked = obstruction(clean)
        if (blocked == TORSO) return null
        if (blocked == 0) return clean
        val tucked = FallPlan(path, blocked)
        return tucked.takeIf { obstruction(it) == 0 }
    }

    /** Preflight the two forearms along with the torso. No wall queries on animation ticks. */
    private fun obstruction(plan: FallPlan): Int {
        var arms = 0
        var prior = footprint(source)
        for (step in 1..8) {
            val next = footprint(bodyAlong((duration * step + 7) / 8, plan))
            for (i in TORSO_PROBES.indices) {
                if (walls.any { it.crosses(prior[i], next[i], TORSO_PROBES[i].second) }) return TORSO
            }
            for (index in 0..1) {
                val flag = if (index == 0) LEFT_ARM else RIGHT_ARM
                if (arms and flag != 0) continue
                val elbow = TORSO_PROBES.size + 3 * index
                val wrist = elbow + 1
                val hand = wrist + 1
                val hit = walls.any { wall ->
                    wall.crosses(next[elbow], next[wrist], .060) ||
                        wall.crosses(next[wrist], next[hand], .050) ||
                        wall.crosses(prior[elbow], next[elbow], .060) ||
                        wall.crosses(prior[wrist], next[wrist], .054) ||
                        wall.crosses(prior[hand], next[hand], .050)
                }
                if (hit) arms = arms or flag
            }
            prior = next
        }
        return arms
    }

    private fun footprint(sample: GuardSample): List<Vec3> {
        val rig = solve(sample.pose, sample.place)
        fun grade(p: Vec3) = p.copy(y = p.y - snowHeight(p.z))
        val points = ArrayList<Vec3>(9)
        for ((bone, _) in TORSO_PROBES) points.add(grade(rig[bone].at))
        for (side in listOf(Side.LEFT, Side.RIGHT)) {
            points.add(grade(rig[forearm(side)].at))
            points.add(grade(rig[hand(side)].at))
            points.add(grade(rig[palm(side)].at))
        }
        return points
    }

    private fun bodyAlong(frame: Int, plan: FallPlan): GuardSample {
        val placed = body(frame, plan.path)
        if (frame == 0 || plan.arms == 0) return placed
        val pose = placed.pose
        val weight = smooth(.0, .20, frame.toDouble() / duration)
        for (side in Side.entries) {
            val flag = if (side == Side.LEFT) LEFT_ARM else RIGHT_ARM
            if (plan.arms and flag == 0) continue
            val upper = upperArm(side)
            val lower = forearm(side)
            val armTurn = pose[upper]
            val elbowTurn = pose[lower]
            // Fold the forearm toward the chest with the elbow close to the ribs.
            pose.bend(upper, flex = 7.0, aside = 6.0)
            pose.bend(lower, flex = 97.0)
            pose[upper] = slerp(armTurn, pose[upper], weight)
            pose[lower] = slerp(elbowTurn, pose[lower], weight)
        }
        return placed
    }

    internal fun sample(frame: Int): GuardSample {
        val placed = bodyAlong(frame, plan)
        if (frame == 0) return placed
        val gun = drop?.sample(frame)
        return placed.copy(gun = gun)
    }

    fun advance(tick: Long) {
        age = (tick - impact.tick).coerceIn(0L, 901L).toInt()
        val next = minOf(duration, age)
        if (packedTick == next) return
        val placed = if (next == duration) landing else sample(next)
        if (touched < 0 && next >= duration / 3 && (next == duration || nearLanding(placed))) touched = next
        rig.settle(placed)
        packedTick = next
    }
}

private enum class BodyFall { NORMAL, REVERSE, KNEEL }

private data class FallPlan(val path: BodyFall, val arms: Int = 0)

private const val LEFT_ARM = 1
private const val RIGHT_ARM = 2
private const val TORSO = 4
private val TORSO_PROBES = listOf(Bone.PELVIS to .15, Bone.CHEST to .16, Bone.HEAD to .13)

/** Shape bounds expanded by the body probe. Heights are relative to the terrain. */
internal class FallWall(wall: Cover) {
    private val x: ClosedFloatingPointRange<Double>
    private val z: ClosedFloatingPointRange<Double>
    private val height = wall.kind.height.metres

    init {
        when (val shape = wall.shape) {
            is Shape.Box -> {
                x = shape.x..shape.x + shape.w
                z = shape.y..shape.y + shape.h
            }
            is Shape.Circle -> {
                x = shape.x - shape.r..shape.x + shape.r
                z = shape.y - shape.r..shape.y + shape.r
            }
        }
    }

    fun crosses(from: Vec3, to: Vec3, radius: Double): Boolean {
        var entry = .0
        var exit = 1.0
        fun clip(a: Double, b: Double, low: Double, high: Double): Boolean {
            val change = b - a
            if (abs(change) < 1e-8) return a in low..high
            val near = (low - a) / change
            val far = (high - a) / change
            entry = maxOf(entry, minOf(near, far))
            exit = minOf(exit, maxOf(near, far))
            return entry <= exit
        }
        return clip(from.x, to.x, x.start - radius, x.endInclusive + radius) &&
            clip(from.y, to.y, -radius, height + radius) &&
            clip(from.z, to.z, z.start - radius, z.endInclusive + radius)
    }
}

/** Bounded cache, independent of living actors and aim. Concealed hits never create markers. */
internal class GuardFalls {
    private val recent = ArrayList<FallenGuard>(4)
    val bodies: List<FallenGuard> get() = recent
    private var last: FallStyle? = null
    // The draw pool can only consume the latest LIMIT impacts in one tick.
    private val contacts = arrayOfNulls<GuardImpact>(ShotMesh.LIMIT)
    private var strikes = 0
    private var observed = -1L
    fun point(hit: Event.Hit): Vec3? {
        for (i in 0 until minOf(strikes, contacts.size)) {
            val contact = contacts[i] ?: continue
            if (contact.hit === hit) return contact.point
        }
        return null
    }

    private fun resetContacts() {
        contacts.fill(null, 0, minOf(strikes, contacts.size))
        strikes = 0
    }

    fun clear() {
        recent.clear()
        resetContacts()
        last = null
        observed = -1L
    }

    fun observe(world: World, actors: MutableMap<Long, PatrolPose>) {
        if (observed == world.tick) return
        observed = world.tick
        resetContacts()
        for (i in recent.lastIndex downTo 0) {
            val dead = recent[i]
            val current = world.foe(dead.foe.id)
            // Preserve a body through list cleanup. An id recycled into a live guard
            // must never inherit the old pose, equipment, mark or animation clock.
            if ((current != null && current !== dead.foe) || dead.foe.hp > .0 ||
                (dead.age >= 900 && !canSee(world, world.soldier, dead.foe))) recent.removeAt(i)
        }
        for (event in world.events) {
            if (event !is Event.Hit || event.target == world.soldier.id || event.damage <= .0) continue
            val foe = world.foe(event.target) ?: continue
            if (foe.surrendered) continue
            val killed = foe.hp <= .0
            if (killed) {
                if (world.events.none { it is Event.Kill && it.target == foe.id } ||
                    !canSee(world, world.soldier, foe)) continue
            } else if (foe.id !in world.visible) continue
            val rig = actors.getOrPut(foe.id) { PatrolPose(foe.id, false).also { it.observe(world) } }
            val source = rig.lastGuard(world)
            val impact = GuardImpact(event, world.tick, source, foe.velocity)
            contacts[strikes++ % contacts.size] = impact
            if (!killed) {
                rig.flinch(impact)
                continue
            }
            // If a burst scored multiple hits on this tick, only the fatal one wins.
            if (world.events.lastOrNull { it is Event.Hit && it.target == foe.id } !== event) continue
            val style = impact.style(last)
            if (recent.size == 4) recent.removeAt(0)
            recent.add(FallenGuard(foe, rig, impact, style, source, world.cover))
            last = style
        }
        for (i in recent.indices) recent[i].advance(world.tick)
    }

    fun mark(slot: Int, enabled: Boolean, out: FloatArray) {
        val body = recent.getOrNull(recent.lastIndex - slot)
        if (!enabled || body == null || body.markClock == 0) {
            out.fill(0f)
            return
        }
        val p = body.contact
        out[0] = p.x.toFloat()
        out[1] = p.y.toFloat()
        out[2] = p.z.toFloat()
        out[3] = body.markClock.toFloat()
    }
}

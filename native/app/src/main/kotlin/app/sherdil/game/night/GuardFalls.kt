package app.sherdil.game.night

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.canSee

/** A render-only handoff. The simulation can drop the target immediately. */
internal class FallenGuard(
    val foe: Foe,
    val rig: PatrolPose,
    val impact: GuardImpact,
    val style: FallStyle,
    private val source: GuardSample,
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
    private val landing = sample(duration)
    private val wound = landing.place.frame * landing.pose.frame(impact.zone.bone).at
    val contact = Vec3(wound.x, snowHeight(wound.z) + foe.raised, wound.z)

    private fun sample(frame: Int): GuardSample {
        if (frame == 0) return source
        val elapsed = (frame.toDouble() / duration).coerceIn(.0,1.0)
        val t = when (style) {
            FallStyle.STUMBLE -> elapsed * (.57 + .43 * elapsed)
            FallStyle.BUCKLE -> elapsed + .28 * elapsed * (1.0 - elapsed)
            else -> elapsed
        }
        val place = impact.placement(source.place, style, t)
        val start = impact.recoil(source.pose, frame)
        val pose = fallenGuardPose(start, place, t, side, impact.forward)
        val gun = source.gun?.let { droppedWeapon(it, foe.kind.weapon, source.place, frame, side) }
        return GuardSample(pose, place, gun)
    }

    fun advance(tick: Long) {
        age = (tick - impact.tick).coerceIn(0L, 901L).toInt()
        val next = minOf(duration, age)
        if (packedTick == next) return
        rig.settle(if (next == duration) landing else sample(next))
        packedTick = next
    }
}

/** Bounded cache, independent of living actors and aim. Concealed hits never create markers. */
internal class GuardFalls {
    private val recent = ArrayList<FallenGuard>(4)
    val bodies: List<FallenGuard> get() = recent
    private var last: FallStyle? = null
    private val contacts = ArrayList<GuardImpact>()
    private var observed = -1L
    fun point(hit: Event.Hit) = contacts.firstOrNull { it.hit === hit }?.point

    fun clear() {
        recent.clear()
        contacts.clear()
        last = null
        observed = -1L
    }

    fun observe(world: World, actors: MutableMap<Long, PatrolPose>) {
        if (observed == world.tick) return
        observed = world.tick
        contacts.clear()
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
            contacts += impact
            if (!killed) {
                rig.flinch(impact)
                continue
            }
            // If a burst scored multiple hits on this tick, only the fatal one wins.
            if (world.events.lastOrNull { it is Event.Hit && it.target == foe.id } !== event) continue
            val style = impact.style(last)
            if (recent.size == 4) recent.removeAt(0)
            recent.add(FallenGuard(foe, rig, impact, style, source))
            last = style
        }
        for (i in recent.indices) recent[i].advance(world.tick)
    }

    fun mark(slot: Int, enabled: Boolean, out: FloatArray) {
        val body = recent.getOrNull(recent.lastIndex - slot)
        if (!enabled || body == null || body.age >= 900) {
            out.fill(0f)
            return
        }
        val p = body.contact
        out[0] = p.x.toFloat()
        out[1] = p.y.toFloat()
        out[2] = p.z.toFloat()
        out[3] = body.age + 1f
    }
}

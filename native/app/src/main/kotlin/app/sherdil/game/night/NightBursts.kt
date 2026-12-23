package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Action
import app.sherdil.rules.Body
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Event
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import kotlin.math.hypot

internal enum class BurstKind { FLASH, TRACER, HIT, MISS, STEP, BLAST, DUST }

/** World metres (east, up, south). The tick and ordinal identify the source event. */
internal class NightBurst(
    var kind: BurstKind,
    var tick: Long,
    var ordinal: Int,
    var from: Vec3,
    to: Vec3 = from,
    internal var source: Event.Shot? = null,
    var incoming: Vec3? = null,
    var material: CoverMaterial? = null,
    var surface: Surface? = null,
    var blood: Boolean = false,
) {
    var to = to
        internal set
    var age = 0
        internal set
    var displayOrigin: Vec3? = from
        internal set
}

/** Observe after simulation and pose sampling, including every catch-up tick. No display clock. */
internal class NightBursts(private val muzzle: (Long) -> Vec3? = { null }) {
    var bloodEnabled = true
    var contact: ((Event.Hit) -> Vec3?)? = null
    var boot: ((Event.Step) -> Vec3?)? = null
    var receiver: ((Long) -> Frame?)? = null
    val cases = SpentCases()
    private val active = BurstPool()
    val effects: List<NightBurst> get() = active

    private var previous: World? = null
    private var completed = -1L

    /** Reuse the bounded ground-debris pass, independent of shots and hit markers. */
    fun groundDebris(tick: Long, ordinal: Int, east: Double, south: Double) {
        active.emit(BurstKind.MISS, tick, ordinal, Vec3(east, .04, south), surface = Surface.GROUND)
    }

    /** An elevated environmental impact has no living target. Sample only the
     * final segment of its path so the flash and contact share one fixed tick. */
    fun fixtureShot(tick: Long, muzzle: Vec3, contact: Vec3, metal: Boolean) {
        val start = Vec3(contact.x + (muzzle.x - contact.x) * .13,
            contact.y + (muzzle.y - contact.y) * .13, contact.z + (muzzle.z - contact.z) * .13)
        active.emit(BurstKind.FLASH, tick, 200, muzzle, contact)
        active.emit(BurstKind.TRACER, tick, 201, start, contact)
        active.emit(BurstKind.MISS, tick, 202, contact, incoming = start,
            material = if (metal) CoverMaterial.STEEL else CoverMaterial.WOOD)
    }

    /** Renew the two cloud layers at the pool's six-tick boundary. The source
     * ordinal carries the start tick within the plume, plus its layer index. */
    fun explosion(tick: Long, east: Double, south: Double, start: Int) {
        val origin = Vec3(east, .16, south)
        active.emit(BurstKind.DUST, tick, start * 2, origin)
        active.emit(BurstKind.DUST, tick, start * 2 + 1, origin)
        if (start != 0) return
        active.emit(BurstKind.BLAST, tick, 210, origin)
        for (i in 0..9) {
            val radius = .20 + .175 * (i % 5)
            groundDebris(tick, 211 + i, east + radius * kotlin.math.cos(2.4 * i),
                south + radius * kotlin.math.sin(2.4 * i))
        }
    }

    fun finishFrame() {
        cases.finishFrame()
        for (i in active.indices) active[i].age++
        active.trim()
    }

    fun clear() {
        cases.clear()
        active.reset()
        previous = null
        completed = -1L
    }

    fun observe(world: World) {
        // Retry may replace the world with a checkpoint at exactly the same tick.
        if (world !== previous || world.tick < completed) clear()
        if (world.tick == completed) return
        previous = world
        completed = world.tick
        if (completed == 0L) return
        val tick = completed - 1
        receiver?.let { cases.observe(world, it) }
        for (i in active.lastIndex downTo 0) {
            val burst = active[i]
            val age = tick - burst.tick
            burst.age = minOf(6L, age).toInt()
            // Only the light on the muzzle follows the pose. The departing
            // bullet and impact retain their original world coordinates.
            if (burst.kind != BurstKind.FLASH) continue
            val shot = burst.source ?: continue
            if (age != 1L) continue
            val stillHeld = if (shot.who == world.soldier.id) {
                world.soldier.hp > 0 && world.soldier.gun?.weapon == shot.weapon
            } else {
                val foe = world.foe(shot.who)
                foe != null && foe.hp > 0 && shot.who in world.visible && foe.kind.weapon == shot.weapon
            }
            burst.displayOrigin = if (stillHeld) muzzle(shot.who) else null
        }
        active.trim()
        world.events.forEachIndexed { ordinal, event ->
            when (event) {
                is Event.Step -> {
                    val body = visibleBody(world, event.who) ?: return@forEachIndexed
                    if (body.hp <= 0 || body.stance == Stance.PRONE ||
                        body === world.soldier && world.soldier.action is Action.Roll) return@forEachIndexed
                    val p = boot?.invoke(event) ?: bootContact(body, event, tick)
                    val velocity = body.velocity
                    val behind = Vec3(p.x - velocity.x, p.y, p.z - velocity.y)
                    active.emit(BurstKind.STEP, tick, ordinal, p, incoming = behind, surface = event.surface)
                }
                is Event.Shot -> {
                    val source = visibleBody(world, event.who) ?: return@forEachIndexed
                    val target = visibleBody(world, event.target)
                    val start = muzzle(event.who) ?: estimateMuzzle(event, source, target != null)
                    val aim = target?.let { bodyPoint(event.to, it) }
                    active.emit(BurstKind.FLASH, tick, ordinal, start, aim ?: start, event)
                    if (aim != null && event.flash) {
                        active.emit(BurstKind.TRACER, tick, ordinal, start, aim, event)
                    }
                }
                is Event.Hit -> {
                    val target = visibleBody(world, event.target) ?: return@forEachIndexed
                    val end = contact?.invoke(event) ?: bodyPoint(event.at, target, event.head)
                    val tracer = round(world, ordinal, event.who, event.weapon, event.target)
                    tracer?.to = end
                    val enemy = target !== world.soldier && world.foe(event.target)?.surrendered == false
                    active.emit(BurstKind.HIT, tick, ordinal, end, incoming = tracer?.from,
                        blood = bloodEnabled && enemy)
                }
                is Event.Miss -> {
                    val target = visibleBody(world, event.target) ?: return@forEachIndexed
                    val tracer = round(world, ordinal, event.who, event.weapon, event.target)
                    // A blind round may land beside the player, or far away at an old position.
                    if (tracer == null && visibleBody(world, event.who) == null &&
                        (target !== world.soldier || distance(target.pos, event.at) > 2.0)
                    ) return@forEachIndexed
                    val impact = world.events.getOrNull(ordinal + 1) as? Event.Impact
                    val contact = impact?.takeIf { it.at == event.at }
                    val material = contact?.material
                    val surface = if (contact != null && material == null) world.terrain.surface(event.at) else null
                    val end = missPoint(event.at, tracer, material != null)
                    tracer?.to = end
                    if (material != null && tracer != null && tracer.kind == BurstKind.TRACER &&
                        (end - tracer.from).length < .50) {
                        // The flash precedes its tracer, unless that slot was already recycled.
                        for (i in active.lastIndex downTo 0) {
                            val light = active[i]
                            if (light.tick != tick || light.ordinal < tracer.ordinal) break
                            if (light.ordinal == tracer.ordinal && light.kind == BurstKind.FLASH) {
                                light.to = end
                                break
                            }
                        }
                    }
                    active.emit(BurstKind.MISS, tick, ordinal, end, incoming = tracer?.from,
                        material = material, surface = surface)
                }
                else -> Unit
            }
        }
    }

    /** Count unmatched shots for this exact pair, then walk back from the newest ray.
     * This preserves FIFO across interleaved shots, even if an extreme volley already
     * evicted the oldest ray. A suppressed flash carries the ray without drawing a line. */
    private fun round(world: World, ordinal: Int, who: Long?, weapon: Weapon?, target: Long): NightBurst? {
        if (who == null || weapon == null) return null
        var open = 0
        for (i in 0 until ordinal) {
            when (val e = world.events[i]) {
                is Event.Shot -> if (e.who == who && e.weapon == weapon && e.target == target) open++
                is Event.Miss -> if (open > 0 && e.who == who && e.weapon == weapon && e.target == target) open--
                is Event.Hit -> if (open > 0 && e.who == who && e.weapon == weapon && e.target == target) open--
                else -> Unit
            }
        }
        if (open == 0) return null
        for (i in active.lastIndex downTo 0) {
            val burst = active[i]
            if (burst.tick != completed - 1) break
            val shot = burst.source ?: continue
            if (shot.flash && burst.kind != BurstKind.TRACER) continue
            if (shot.who == who && shot.weapon == weapon && shot.target == target && --open == 0) return burst
        }
        return null
    }

    private fun visibleBody(world: World, id: Long): Body? {
        if (id == world.soldier.id) return world.soldier
        val foe = world.foe(id) ?: return null
        if (id in world.visible) return foe
        // Damage removes a killed foe from visible immediately. A kill alone proves no line of sight.
        if (foe.hp <= 0.0 && world.events.any { it is Event.Kill && it.target == id } &&
            canSee(world, world.soldier, foe)
        ) return foe
        return null
    }

    private fun bodyPoint(at: Vec2, body: Body, head: Boolean = false): Vec3 {
        val height = if (head) body.eyes else body.raised + (body.eyes - body.raised) * 0.73
        return Vec3(at.x, snowHeight(at.y) + height, at.y)
    }

    private fun estimateMuzzle(shot: Event.Shot, source: Body, targetVisible: Boolean): Vec3 {
        val socket = SOCKETS.getValue(shot.weapon)
        val reach = (socket.butt?.z ?: 0.45) - socket.muzzle.z
        val length = if (targetVisible) distance(shot.from, shot.to) else 0.0
        val direction = if (length > 0.001)
            Vec2((shot.to.x - shot.from.x) / length, (shot.to.y - shot.from.y) / length)
        else forward(source.heading)
        val ahead = if (length > 0.001) minOf(reach, length * 0.8) else reach
        return Vec3(
            shot.from.x + direction.x * ahead - direction.y * 0.12,
            snowHeight(shot.from.y) + source.eyes - 0.12,
            shot.from.y + direction.y * ahead + direction.x * 0.12,
        )
    }

    private fun missPoint(at: Vec2, tracer: NightBurst?, cover: Boolean): Vec3 {
        val floor = snowHeight(at.y)
        // Open-ground impacts skim the snow. Intercepted rounds meet the wall at flight height.
        val y = when {
            !cover -> floor + 0.035
            tracer == null -> floor + 0.8
            else -> {
                val start = tracer.from
                val aim = tracer.to
                val span = hypot(aim.x - start.x, aim.z - start.z)
                val t = (hypot(at.x - start.x, at.y - start.z) / span.coerceAtLeast(0.001)).coerceAtMost(1.0)
                maxOf(floor + 0.08, start.y + (aim.y - start.y) * t)
            }
        }
        return Vec3(at.x, y, at.y)
    }
}

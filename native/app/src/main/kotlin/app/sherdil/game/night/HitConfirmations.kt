package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.lineOfSight

internal enum class ConfirmationKind(val ticks: Long) { HIT(6), HEAD(8), KILL(12) }

/** Borrowed until the next simulation tick. Released slots retain no actor reference. */
internal class Confirmation {
    var kind = ConfirmationKind.HIT
    var point = Vec3.ZERO
    var tick = 0L
    var owner: Foe? = null
    val foe get() = checkNotNull(owner)
    fun active(now: Long) = now - tick in 0 until kind.ticks
}

internal class HitConfirmations {
    private val slots = Array(4) { Confirmation() }
    private var count = 0
    private var previous: World? = null
    private var observed = 0L

    fun clear() {
        while (count > 0) slots[--count].owner = null
    }

    private fun retire(index: Int) {
        val old = slots[index]
        old.owner = null
        count--
        for (i in index until count) slots[i] = slots[i + 1]
        slots[count] = old
    }

    fun observe(world: World, contact: (Event.Hit) -> Vec3?) {
        if (world !== previous || world.tick < observed) {
            clear()
            previous = world
            observed = 0L
        }
        if (world.tick == observed) return
        observed = world.tick
        for (i in count - 1 downTo 0) if (!slots[i].active(observed)) retire(i)
        for ((index, event) in world.events.withIndex()) {
            if (event !is Event.Hit || event.who != world.soldier.id || event.damage <= 0.0) continue
            val foe = world.foe(event.target) ?: continue
            if (!visible(world, foe)) continue
            val next = world.events.getOrNull(index + 1)
            val kill = (if (next is Event.ArmourBroken && next.who == foe.id)
                world.events.getOrNull(index + 2) else next) as? Event.Kill
            val kind = if (foe.hp <= 0.0) {
                // Damage emits Hit, optionally ArmourBroken, then the matching Kill.
                if (kill?.target != foe.id || kill.who != event.who) continue
                ConfirmationKind.KILL
            } else if (event.head) ConfirmationKind.HEAD else ConfirmationKind.HIT
            val point = contact(event) ?: continue
            if (!point.x.isFinite() || !point.y.isFinite() || !point.z.isFinite()) continue
            for (i in 0 until count) if (slots[i].foe.id == foe.id) {
                retire(i)
                break
            }
            if (count == slots.size) retire(0)
            val slot = slots[count++]
            slot.kind = kind
            slot.point = point
            slot.tick = observed
            slot.owner = foe
        }
    }

    fun hasPending(world: World, tick: Long) = world === previous && (0 until count).any { slots[it].active(tick) }

    fun forEachVisible(world: World, tick: Long, eye: Vec3, draw: (Confirmation, Float) -> Unit) {
        if (world !== previous || count == 0) return
        val from = Vec2(eye.x, eye.z)
        val eyeHeight = eye.y - snowHeight(eye.z)
        for (i in 0 until count) {
            val mark = slots[i]
            if (!mark.active(tick) || world.foe(mark.foe.id) !== mark.foe || !visible(world, mark.foe)) continue
            val point = mark.point
            val to = Vec2(point.x, point.z)
            if (!lineOfSight(world, from, eyeHeight, to, point.y - snowHeight(point.z))) continue
            val opacity = ((mark.kind.ticks - (tick - mark.tick)) / 4f).coerceIn(0f, 1f)
            draw(mark, opacity)
        }
    }

    private fun visible(world: World, foe: Foe) =
        !foe.surrendered && (foe.hp <= 0.0 || foe.id in world.visible) && canSee(world, world.soldier, foe)
}

internal fun confirmationPoint(point: ScreenPoint, scale: Float, width: Float, height: Float): ScreenPoint? {
    if (!point.depth.isFinite() || point.depth <= 0.15 || !scale.isFinite() || scale <= 0f) return null
    val x = point.x / scale
    val y = point.y / scale
    if (x !in 24f..width - 24f || y !in 94f..height - 84f) return null
    return ScreenPoint(x, y, point.depth)
}

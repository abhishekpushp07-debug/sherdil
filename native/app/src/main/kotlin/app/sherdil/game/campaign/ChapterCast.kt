package app.sherdil.game.campaign

import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot as GunSlot
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.times

/** Drives the real actor rigs in the dedicated pose world loaded with the chapter's render assets. */
internal class ChapterCast(val patrol: PatrolStart) {
    private class Slot(val body: Foe) {
        var visible = false
        var used = false
    }

    private class Marker(val kind: FoeKind, val at: Vec2) {
        var used = false
    }

    val world get() = patrol.session.world
    private val hero get() = world.soldier
    private val zero = Vec2(.0, .0)
    private val roster = ArrayList<Slot>(MAX_VISIBLE + 1)
    private val markers = ArrayList<Marker>()
    private val glints = ArrayList<Vec2>()
    private val nearestHero = compareBy<Marker> { distance(it.at, hero.pos) }
    private val observeScene = SceneSink { kind, x, y, _ ->
        if (x.isFinite() && y.isFinite()) when (kind) {
            Feature.GUARD -> markers.add(Marker(FoeKind.BANDOOKCHI, point(x, y)))
            Feature.SNIPER -> markers.add(Marker(FoeKind.NISHANCHI, point(x, y)))
            Feature.GLINT -> glints.add(point(x, y))
            else -> Unit
        }
    }
    private var started = false

    init {
        world.visible.clear()
        world.foes.clear()
        repeat(MAX_VISIBLE) { prepare(FoeKind.BANDOOKCHI) }
        prepare(FoeKind.NISHANCHI)
        hero.heading = .0
        hero.hand = GunSlot.LONG0
        hero[GunSlot.LONG0] = world.newGun(Weapon.INSAS)
    }

    fun sync(chapter: Chapter, orders: Orders) {
        if (chapter is Baaz && chapter.step >= 2 && hero.gun?.weapon != Weapon.DMR) {
            hero[GunSlot.LONG0] = world.newGun(Weapon.DMR)
        }
        val at = point(chapter.x, chapter.y)
        val travel = if (started) at - hero.pos else zero
        val steady = travel.length <= MAX_STRIDE
        hero.pos = at
        hero.velocity = if (steady) travel * (1.0 / DT) else zero
        hero.stance = if (orders.low) Stance.CROUCH else Stance.STAND
        val onGun = chapter is Rasad && chapter.mounted && orders.act
        hero.hand = if (onGun) GunSlot.LONG1 else GunSlot.LONG0
        hero.hp = chapter.hp.toDouble()
        val speed = hero.velocity.length
        hero.gait = when {
            speed < .05 -> Gait.STILL
            orders.low || speed <= Player.WALK -> Gait.WALK
            else -> Gait.RUN
        }
        if (onGun) {
            hero.heading = .51
            hero.stance = Stance.CROUCH
        } else if (speed >= .05) hero.heading = headingOf(travel)
        started = true

        markers.clear()
        glints.clear()
        chapter.scene(observeScene)
        // A nest or glint alone can be a decoy. Render a concealed sniper only
        // during the real tell at the actor's own location.
        markers.removeAll { it.kind == FoeKind.NISHANCHI && it.at !in glints }
        markers.sortWith(nearestHero)
        val count = minOf(MAX_VISIBLE, markers.size)
        for (slot in roster) slot.used = false

        // Preserve a nearby actor's gait when the distance ordering changes.
        for (i in 0 until count) {
            val marker = markers[i]
            var closest: Slot? = null
            var stride = MAX_STRIDE
            for (slot in roster) {
                if (!slot.visible || slot.used || slot.body.kind != marker.kind) continue
                val gap = distance(slot.body.pos, marker.at)
                if (gap <= stride) {
                    closest = slot
                    stride = gap
                }
            }
            if (closest != null) place(closest, marker, continuing = true)
        }
        for (i in 0 until count) {
            val marker = markers[i]
            if (marker.used) continue
            val slot = roster.firstOrNull { !it.used && it.body.kind == marker.kind } ?: continue
            place(slot, marker, continuing = false)
        }
        world.visible.clear()
        for (slot in roster) {
            slot.visible = slot.used
            if (slot.visible) world.visible += slot.body.id
        }

        Rules.EMPTY.step(world, Input())
        // Force all visible rigs to see every settled tick, even if Filament has no frame to submit.
        patrol.pose(hero.id)
    }

    private fun prepare(kind: FoeKind) {
        val id = world.addFoe(kind, point(.0, .0), Routine.Stand)
        roster += Slot(requireNotNull(world.foe(id)))
    }

    private fun place(slot: Slot, marker: Marker, continuing: Boolean) {
        val body = slot.body
        val travel = marker.at - body.pos
        val sniper = marker.kind == FoeKind.NISHANCHI
        body.pos = marker.at
        body.velocity = if (continuing) travel * (1.0 / DT) else zero
        body.stance = if (sniper) Stance.CROUCH else Stance.STAND
        body.aiming = sniper
        if (!continuing || sniper) body.heading = headingOf(hero.pos - body.pos)
        else if (travel.length > .001) body.heading = headingOf(travel)
        marker.used = true
        slot.used = true
    }

    private fun point(x: Double, y: Double) = Vec2(80.0 + x, 430.0 - y)

    private companion object {
        const val MAX_VISIBLE = 6
        const val MAX_STRIDE = .35
    }
}

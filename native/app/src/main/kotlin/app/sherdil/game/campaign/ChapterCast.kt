package app.sherdil.game.campaign

import app.sherdil.actors.rig.Vec3
import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.Cause
import app.sherdil.rules.DT
import app.sherdil.rules.Event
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

    private class Marker(val kind: FoeKind, val at: Vec2, val lift: Double = .0) {
        var used = false
    }

    val world get() = patrol.session.world
    private val hero get() = world.soldier
    private val zero = Vec2(.0, .0)
    private val roster = ArrayList<Slot>(MAX_VISIBLE + 1)
    private val markers = ArrayList<Marker>()
    private val glints = ArrayList<Vec2>()
    private val nearestHero = compareBy<Marker> { distance(it.at, hero.pos) }
    private val observeScene = object : SceneSink {
        override fun put(kind: Feature, x: Double, y: Double, scale: Double) =
            elevated(kind, x, y, scale, .0, .0)

        override fun elevated(kind: Feature, x: Double, y: Double, scale: Double, lift: Double, roll: Double) {
            if (x.isFinite() && y.isFinite()) when (kind) {
                Feature.GUARD -> markers.add(Marker(FoeKind.BANDOOKCHI, point(x, y), lift))
                Feature.SNIPER -> markers.add(Marker(FoeKind.NISHANCHI, point(x, y), lift))
                Feature.GLINT -> glints.add(point(x, y))
                else -> Unit
            }
        }
    }
    private val sniper: Foe
    private var lastReport = 0
    private var lastFixture = -1
    private var lastBlastTick = -1
    private var started = false

    init {
        world.visible.clear()
        world.foes.clear()
        repeat(MAX_VISIBLE) { prepare(FoeKind.BANDOOKCHI) }
        sniper = prepare(FoeKind.NISHANCHI)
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
        hero.raised = (chapter as? Baaz)?.footing ?: .0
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
            hero.heading = chapter.mountYaw
            hero.stance = Stance.CROUCH
        } else if (speed >= .05) hero.heading = headingOf(travel)

        markers.clear()
        glints.clear()
        chapter.scene(observeScene)
        // A nest or glint alone can be a decoy. Render a concealed sniper only
        // during the real tell at the actor's own location.
        markers.removeAll { it.kind == FoeKind.NISHANCHI && it.at !in glints }
        // A close counter-shot can land outside the scope tell. A finishing one
        // has already removed the live marker. Keep that contact for this tick.
        val reply = chapter is Baaz && started && sniper.hp > chapter.bossHp
        if (chapter is Baaz && reply && markers.none { it.kind == FoeKind.NISHANCHI }) {
            markers.add(Marker(FoeKind.NISHANCHI, point(chapter.aimEast, chapter.aimNorth)))
        }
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
        if (chapter is Baaz) observeDuel(chapter, reply, speed)
        if (chapter is Rasad && chapter.ledgeShot) {
            val gunner = roster.firstOrNull { it.visible && it.body.raised > .0 }?.body
            if (gunner != null) incoming(gunner, gunner.pos, hero.pos, chapter.ledgeDamage)
        }
        started = true
        // Force all visible rigs to see every settled tick, even if Filament has no frame to submit.
        patrol.pose(hero.id)
        if (chapter is Baaz || chapter is Rasad) patrol.session.bursts.observe(world)
        if (chapter is Baaz && (chapter.lampHit || chapter.ropeHit) && chapter.bridgeTick != lastFixture) {
            lastFixture = chapter.bridgeTick
            val target = if (chapter.lampHit) Vec3(80.0 + LAMP_EAST, LAMP_HEIGHT, 430.0 - LAMP_NORTH)
                else Vec3(80.0 + ROPE_EAST, ROPE_HEIGHT, 430.0 - ROPE_NORTH)
            val muzzle = patrol.pose(sniper.id).muzzle(world)
                ?: Vec3(80.0 + chapter.aimEast, 1.25, 430.0 - chapter.aimNorth)
            patrol.session.bursts.fixtureShot(world.tick - 1, muzzle, target, chapter.lampHit)
        }
        if (chapter is Rasad) {
            val dust = chapter.grenadeDust
            if (dust >= 0 && dust % 6 == 0 && lastBlastTick != chapter.slideTick) {
                lastBlastTick = chapter.slideTick
                patrol.session.bursts.explosion(world.tick - 1, 80 + chapter.grenadeX, 430 - chapter.grenadeY, dust)
            }
            val age = chapter.slideTick - Rockslide.IMPACT
            if (age in 0..14 && age % 2 == 0) {
                for (i in 0..4) {
                    val east = 77.8 + 1.26 * i + .14 * (age % 5)
                    val south = 392.85 + .057 * age - .12 * i
                    patrol.session.bursts.groundDebris(world.tick - 1, 100 + i, east, south)
                }
            }
        }
    }

    private fun incoming(shooter: Foe, from: Vec2, at: Vec2, damage: Int) {
        val gun = shooter.kind.weapon
        world.events += Event.Shot(shooter.id, gun, from, at, hero.id)
        if (damage > 0) {
            world.events += Event.Hit(shooter.id, hero.id, at, damage.toDouble(),
                Cause.BULLET, from, gun, null, false)
        } else {
            // A passing round bites into the ground in front of the protected player.
            val side = if (from.x < at.x) -.88 else .88
            val impact = Vec2(at.x + side, at.y - 1.75)
            world.events += Event.Miss(shooter.id, gun, hero.id, impact)
            world.events += Event.Impact(impact, null)
        }
    }

    /** Mirror resolved chapter events in the pose world. Never run a second combat simulation. */
    private fun observeDuel(game: Baaz, reply: Boolean, speed: Double) {
        val report = game.lastReport
        if (started && report != null && report.serial > lastReport) {
            val from = point(report.sourceEast, report.sourceNorth)
            val at = point(report.listenerEast, report.listenerNorth)
            incoming(sniper, from, at, report.damage)
        }
        lastReport = report?.serial ?: 0

        val aim = hero.aim
        // Only raise the rifle for a real exposed nest. False glints never steer a player.
        val brace = game.step == 3 && speed < .05 && sniper.id in world.visible &&
            distance(hero.pos, point(game.goalX, game.goalY)) <= 3.2
        if (reply || brace) {
            if (sniper.pos != hero.pos) hero.heading = headingOf(sniper.pos - hero.pos)
            aim.target = sniper.id
            aim.settledOn = sniper.id
            aim.settledGun = hero.gun?.serial
            aim.settle = 0
        } else if (aim.target != null) {
            aim.target = null
            aim.unsettle()
        }

        val damage = sniper.hp - game.bossHp
        sniper.hp = game.bossHp.toDouble()
        if (!reply) return
        val gun = checkNotNull(hero.gun)
        val from = hero.pos
        val to = sniper.pos
        world.events += Event.Shot(hero.id, gun.weapon, from, to, sniper.id)
        world.events += Event.Hit(hero.id, sniper.id, to, damage, Cause.BULLET, from, gun.weapon, gun.serial, false)
        if (game.bossHp == 0) {
            world.events += Event.Kill(hero.id, sniper.id, to, Cause.BULLET, from, gun.weapon, gun.serial, false)
        }
    }

    private fun prepare(kind: FoeKind): Foe {
        val id = world.addFoe(kind, point(.0, .0), Routine.Stand)
        val foe = requireNotNull(world.foe(id))
        roster += Slot(foe)
        return foe
    }

    private fun place(slot: Slot, marker: Marker, continuing: Boolean) {
        val body = slot.body
        val travel = marker.at - body.pos
        val sniper = marker.kind == FoeKind.NISHANCHI
        body.pos = marker.at
        body.raised = marker.lift
        body.velocity = if (continuing) travel * (1.0 / DT) else zero
        body.stance = if (sniper) Stance.CROUCH else Stance.STAND
        body.aiming = sniper || marker.lift > .0
        if (!continuing || body.aiming) body.heading = headingOf(hero.pos - body.pos)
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

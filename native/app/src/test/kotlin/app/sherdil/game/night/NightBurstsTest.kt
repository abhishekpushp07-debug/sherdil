package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.applyHit
import app.sherdil.rules.eyes
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import org.junit.Assert.*
import org.junit.Test

class NightBurstsTest {
    private val world = chowki7().start(7L)
    private val player = world.soldier
    private val foe = world.foes.first().apply { pos = Vec2(player.pos.x, player.pos.y - 4.0) }
    private val shot = Event.Shot(player.id, Weapon.INSAS, player.pos, foe.pos, foe.id)
    private val incoming = Event.Shot(foe.id, Weapon.AK, foe.pos, player.pos, player.id)
    private val bursts = NightBursts()

    private fun tick(vararg events: Event) {
        Rules.EMPTY.step(world, Input())
        world.events.addAll(events)
    }

    @Test fun oneRealRoundSurvivesExactlySixSimulationTicksRegardlessOfDisplayCallbacks() {
        world.visible += foe.id
        Rules.EMPTY.with(Stage.FIRE) { shootAt(it, player, shot.weapon, foe, 0.0) }.step(world, Input())
        val before = world.fingerprint()
        repeat(4) { bursts.observe(world) }
        assertEquals(before, world.fingerprint())
        assertEquals(listOf(BurstKind.FLASH, BurstKind.TRACER, BurstKind.MISS), bursts.effects.map { it.kind })
        val miss = world.events.filterIsInstance<Event.Miss>().single()
        val tracer = bursts.effects[1]
        assertEquals(bursts.effects[0].from, tracer.from)
        assertEquals(Vec3(miss.at.x, snowHeight(miss.at.y) + 0.035, miss.at.y), tracer.to)
        assertEquals(tracer.to, bursts.effects[2].from)
        assertTrue(bursts.effects.all { it.age == 0 })
        val original = tracer.to
        foe.pos = Vec2(20.0, 20.0)
        repeat(5) {
            tick()
            bursts.observe(world)
            assertEquals(3, bursts.effects.size)
            assertTrue(bursts.effects.all { effect -> effect.age == it + 1 })
            assertEquals(original, tracer.to)
        }
        tick()
        bursts.observe(world)
        assertTrue(bursts.effects.isEmpty())
    }

    @Test fun aFlashFollowsTheMovingSocketOnceWithoutBendingTheTracerOrTrackingAnUnseenGuard() {
        world.visible += foe.id
        val first = Vec3(80.2, 2.1, 137.1)
        var socket = first
        val sampled = mutableListOf<Long>()
        val effects = NightBursts { sampled += it; socket }
        tick(shot, incoming)
        effects.observe(world)
        val all = effects.effects
        socket = Vec3(80.1, 2.2, 137.2)
        tick()
        world.visible.remove(foe.id)
        repeat(3) { effects.observe(world) }
        val ours = all.single { it.kind == BurstKind.FLASH && it.ordinal == 0 }
        assertEquals(socket, ours.displayOrigin)
        assertEquals(first, ours.from)
        assertTrue(all.filter { it.kind == BurstKind.TRACER }.all { it.displayOrigin == first })
        assertNull(all.single { it.kind == BurstKind.FLASH && it.ordinal == 1 }.displayOrigin)
        tick()
        effects.observe(world)
        assertEquals(listOf(player.id, foe.id, player.id), sampled)
    }

    @Test fun pairedRoundsUseTheirOwnMissAndHeadHitEvenWhenAnotherShooterInterleaves() {
        val muzzle = Vec3(80.2, 2.1, 137.1)
        val history = NightBursts { if (it == player.id) muzzle else null }
        world.visible += foe.id
        val wall = Vec2(80.0, 136.0)
        val near = Vec2(79.1, player.pos.y)
        tick(
            shot.copy(flash = false), incoming, shot,
            Event.Miss(foe.id, Weapon.AK, player.id, near),
            Event.Miss(player.id, shot.weapon, foe.id, wall), Event.Impact(wall, CoverMaterial.STONE),
            Event.Hit(player.id, foe.id, foe.pos, 33.0, Cause.BULLET, player.pos, shot.weapon, null, true),
        )
        history.observe(world)
        val traces = history.effects.filter { it.kind == BurstKind.TRACER }
        assertEquals(listOf(1, 2), traces.map { it.ordinal })
        val lights = history.effects.filter { it.kind == BurstKind.FLASH }
        assertEquals(listOf(0, 1, 2), lights.map { it.ordinal })
        assertEquals(8, history.effects.size)
        assertEquals(muzzle, lights[0].from)
        assertEquals(muzzle, traces[1].from)
        assertEquals(history.effects.single { it.ordinal == 4 }.to, lights[0].to)
        assertTrue(lights[0].to.y > snowHeight(wall.y) + 0.1)
        assertEquals(history.effects.single { it.ordinal == 3 }.to, traces[0].to)
        assertEquals(Vec3(foe.pos.x, snowHeight(foe.pos.y) + foe.eyes, foe.pos.y), traces[1].to)
        assertEquals(traces[1].to, history.effects.single { it.kind == BurstKind.HIT }.to)
    }

    @Test fun hiddenAttackersCanOnlyLeaveLocalImpactsAndHiddenTargetsHaveNoMarkers() {
        val sampled = mutableListOf<Long>()
        val history = NightBursts { sampled += it; null }
        tick(
            incoming,
            Event.Hit(foe.id, player.id, player.pos, 5.0, Cause.BULLET, foe.pos, incoming.weapon, null, false),
            Event.Miss(foe.id, incoming.weapon, player.id, Vec2(player.pos.x + 1.0, player.pos.y)),
            Event.Miss(foe.id, incoming.weapon, player.id, foe.pos),
            shot,
            Event.Hit(player.id, foe.id, foe.pos, 4.0, Cause.BULLET, player.pos, shot.weapon, null, false),
        )
        history.observe(world)
        assertEquals(listOf(player.id), sampled)
        assertEquals(listOf(BurstKind.HIT, BurstKind.MISS, BurstKind.FLASH), history.effects.map { it.kind })
        assertTrue(history.effects.all { it.from == it.to && it.from.z != foe.pos.y })
    }

    @Test fun aVisibleFatalShotStillConnectsWhenRulesDropTheTargetFromVisibility() {
        world.visible += foe.id
        foe.stance = Stance.CROUCH
        tick(shot)
        applyHit(world, Hit(foe.id, 1000.0, Cause.BULLET, player.pos, player.id, shot.weapon))
        assertFalse(foe.id in world.visible)
        bursts.observe(world)
        val hit = bursts.effects.single { it.kind == BurstKind.HIT }
        assertEquals(bursts.effects.single { it.kind == BurstKind.TRACER }.to, hit.from)
        assertTrue(hit.from.y in snowHeight(foe.pos.y)..(snowHeight(foe.pos.y) + foe.eyes))
    }

    @Test fun terminalTickIsConsumedOnceAndCheckpointReplacementStartsFreshEvenAtTheSameTick() {
        world.visible += foe.id
        tick(incoming)
        applyHit(world, Hit(player.id, 1000.0, Cause.BULLET, foe.pos, foe.id, incoming.weapon))
        world.status = Status.LOST
        repeat(3) {
            Rules.EMPTY.step(world, Input())
            bursts.observe(world)
        }
        assertEquals(3, bursts.effects.size)
        val retry = chowki7().start(7L)
        Rules.EMPTY.step(retry, Input())
        retry.visible += foe.id
        retry.events += shot.copy(flash = false)
        bursts.observe(retry)
        assertEquals(BurstKind.FLASH, bursts.effects.single().kind)
        assertEquals(false, bursts.effects.single().source?.flash)
        bursts.clear()
        assertTrue(bursts.effects.isEmpty())
    }
}

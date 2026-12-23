package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class GuardFallTest {
    private val start = PatrolStart()
    private val world = start.session.world
    private val man = world.soldier
    private val guard = world.foes.first()
    private val lens = ChaseCamera().apply { resize(960, 540) }

    private fun ready() {
        guard.pos = Vec2(man.pos.x, man.pos.y - 4.0)
        guard.heading = Math.PI
        world.visible.clear()
        world.visible.add(guard.id)
        start.session.afterTick!!.invoke(world)
        start.pose(guard.id).matrices(world)
    }

    private fun strike(damage: Double = 500.0, head: Boolean = false) {
        Rules.EMPTY.step(world, Input())
        applyHit(world, Hit(guard.id, damage, Cause.BULLET, man.pos, man.id, Weapon.INSAS, head = head))
        val before = world.fingerprint()
        start.session.afterTick!!.invoke(world)
        start.session.bursts.observe(world)
        assertEquals(before, world.fingerprint())
    }

    @Test fun visibleLethalHitKeepsTheRenderedBodyButNeverALiveTarget() {
        ready()
        strike()
        assertTrue(world.events.any { it is Event.Kill && it.target == guard.id })
        assertFalse(guard.id in world.visible)
        assertNull(start.session.muzzle!!.invoke(guard.id))
        val frame = ByteArrayOutputStream()
        NightRouteRecorder(start).write(DataOutputStream(frame), lens, 1)
        assertEquals("killed actor disappeared", 2, ByteBuffer.wrap(frame.toByteArray()).getInt(32))
    }

    @Test fun landingFinishesWhenTheFinalHitAndEndOfTheMissionCoincide() {
        ready()
        strike()
        world.status = Status.LOST
        val before = world.fingerprint()
        val down = start.falls.bodies.single()
        val time = 9_000_000_000L
        val first = start.presentationTick
        start.present(time)
        assertTrue(start.settling)
        start.present(time + 33_333_333L)
        assertEquals(0, down.age)
        start.present(time + 33_333_334L)
        assertEquals(first + 1, start.presentationTick)
        start.pauseLanding()
        start.present(time + 7_000_000_000L)
        assertEquals(1, down.age)
        start.present(time + 9_000_000_000L)
        assertTrue(down.age in down.impact.duration(down.style)..down.impact.duration(down.style) + 11)
        assertTrue(down.markClock >= 28)
        assertFalse(start.settling)
        assertTrue(start.session.bursts.effects.isEmpty())
        assertEquals(before, world.fingerprint())
        val end = start.presentationTick
        start.present(time + 10_000_000_000L)
        assertEquals(end, start.presentationTick)
    }

    @Test fun aConcealedKillNeverRevealsTheBodyOrTheHit() {
        ready()
        guard.pos = Vec2(man.pos.x + 900.0, man.pos.y)
        strike()
        assertTrue(start.falls.bodies.isEmpty())
        assertFalse(start.session.bursts.effects.any { it.blood })
        assertThrows(NoSuchElementException::class.java) { start.pose(guard.id) }
    }

    @Test fun aHeadMarkWaitsForTheMovingHeadAndKeepsItsLandingPoint() {
        ready()
        guard.velocity = Vec2(.0, 2.7)
        strike(head = true)
        val body = start.falls.bodies.single()
        val mark = FloatArray(4)
        val last = body.impact.duration(body.style)
        var first = -1
        var previous = .0f
        for (age in 0..last + 14) {
            body.advance(body.impact.tick + age)
            start.falls.mark(0, true, mark)
            if (mark[3] <= 16f) {
                assertEquals("mark disappeared", -1, first)
                continue
            }
            val pose = body.sample(minOf(age, last))
            val head = pose.place.frame * pose.pose.frame(Bone.HEAD).at
            val height = head.y - snowHeight(head.z) - guard.raised
            assertTrue("ground effect at age $age, head still $height m up", height < .31)
            assertTrue("mark too far from the head at $age", kotlin.math.hypot(
                mark[0] - head.x, mark[2] - head.z) < .25)
            if (first < 0) first = age
            if (previous > .0f) assertEquals(previous + 1f, mark[3], .0f)
            previous = mark[3]
        }
        assertTrue("ground mark never grew", first in 1..last && previous >= 28f)
        body.advance(body.impact.tick + 900)
        start.falls.mark(0, true, mark)
        assertArrayEquals(FloatArray(4), mark, .0f)
    }

    @Test fun bloodSwitchHidesBothSurfacesWithoutRemovingTheFallAndRetryResetsIt() {
        ready()
        val game = start.session
        game.bursts.bloodEnabled = false
        strike(head = true)
        val body = start.falls.bodies.single()
        assertEquals(StrikeZone.HEAD, body.impact.zone)
        assertFalse(game.bursts.effects.single { it.kind == BurstKind.HIT }.blood)
        val mark = FloatArray(4)
        repeat(37) {
            Rules.EMPTY.step(world, Input())
            game.afterTick!!.invoke(world)
            game.bursts.observe(world)
        }
        assertEquals(37, body.age)
        start.falls.mark(0, false, mark)
        assertArrayEquals(FloatArray(4), mark, 0f)
        start.falls.mark(0, true, mark)
        assertEquals(body.contact.x.toFloat(), mark[0], .0001f)
        assertTrue("the head mark should be fully visible", mark[3] >= 28f)
        val rest = body.rig.matrices(world)
        val sample = FloatArray(rest.remaining()).also { rest.get(it) }
        body.advance(world.tick + 80)
        val later = body.rig.matrices(world)
        assertArrayEquals(sample, FloatArray(later.remaining()).also { later.get(it) }, 0f)
        world.status = Status.LOST
        game.retry()
        // The ground material can read the marks before the first palette on retry.
        start.falls.mark(0, true, mark)
        assertArrayEquals(FloatArray(4), mark, 0f)
        assertTrue(start.falls.bodies.isEmpty())
        assertFalse(game.bursts.bloodEnabled)
    }

    @Test fun onlyAnEnemyImpactEmitsRedAndTheNeutralEffectOnOurSideStillExists() {
        ready()
        strike(8.0)
        assertTrue(start.falls.bodies.isEmpty())
        assertTrue(start.session.bursts.effects.single { it.kind == BurstKind.HIT }.blood)
        Rules.EMPTY.step(world, Input())
        applyHit(world, Hit(man.id, 8.0, Cause.BULLET, guard.pos, guard.id, Weapon.PISTOL))
        start.session.afterTick!!.invoke(world)
        start.session.bursts.observe(world)
        val ownHit = start.session.bursts.effects.single { it.kind == BurstKind.HIT && it.age == 0 }
        assertFalse(ownHit.blood)
    }

    @Test fun hitsFromFourDirectionsMoveTheChestAwayThenRecoverWithoutRotatingTheFeet() {
        val base = GuardSample(AT_EASE, Placement(), null)
        for (d in listOf(Vec3.RIGHT, -Vec3.RIGHT, Vec3.FORWARD, -Vec3.FORWARD)) {
            val e = Event.Hit(man.id, guard.id, Vec2(.0,.0), 12.0, Cause.BULLET, Vec2(-d.x,-d.z),
                Weapon.INSAS, 99L, true)
            val impact = GuardImpact(e, 707L, base, Vec2(.0,.0))
            val hit = impact.recoil(base.pose, 2)
            val delta = hit.frame(Bone.HEAD).at - base.pose.frame(Bone.HEAD).at
            assertTrue((delta dot d) > .07)
            assertEquals(base.pose.frame(Bone.FOOT_L), hit.frame(Bone.FOOT_L))
            assertSame(base.pose, impact.recoil(base.pose, 11))
        }
    }

    @Test fun speedBearingAndContactChooseSixDistinctPathsAndNeverRepeatTheLastStyle() {
        val base = GuardSample(AT_EASE, Placement(), null)
        val paths = mutableMapOf<FallStyle,Vec3>()
        for (origin in listOf(Vec2(1.0,.0), Vec2(-1.0,.0), Vec2(.0,1.0), Vec2(.0,-1.0))) {
            for (speed in listOf(.0, 2.7)) for (t in 1L..101L) {
                val e = Event.Hit(man.id, guard.id, Vec2(.0,.0), 12.0, Cause.BULLET, origin,
                    Weapon.INSAS, 99L, false)
                val impact = GuardImpact(e, t, base, Vec2(speed,.0))
                val style = impact.style(null)
                assertNotEquals(style, impact.style(style))
                if (style !in paths) {
                    val landing = impact.placement(base.place, style, 1.0)
                    val pose = fallenGuardPose(base.pose, landing, 1.0, impact.side, impact.forward)
                    paths[style] = landing.frame * pose.frame(Bone.HEAD).at
                }
            }
        }
        assertEquals(FallStyle.entries.toSet(), paths.keys)
        assertEquals(6, paths.values.distinct().size)
    }
}

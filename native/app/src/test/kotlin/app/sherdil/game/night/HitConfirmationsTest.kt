package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class HitConfirmationsTest {
    private val world = World(7L, Size(200.0, 200.0), Soldier(1L, Vec2(20.0, 155.0), 100.0), 2L)
    private val target = world.foe(world.addFoe(FoeKind.entries.first(), Vec2(20.0, 150.0)))!!
    private val markers = HitConfirmations()
    private val contact = Vec3(20.1, 1.3, 150.1)

    private fun hit(damage: Double, head: Boolean = false, owner: Long? = world.soldier.id) =
        Rules.EMPTY.with(Stage.FIRE) {
            applyHit(it, Hit(target.id, damage, Cause.BULLET, world.soldier.pos, owner, Weapon.INSAS, 1L, head))
        }.step(world, Input())

    private fun shown(tick: Long = world.tick, eye: Vec3 = Vec3(20.0, 1.7, 156.0)): List<Confirmation> =
        buildList { markers.forEachVisible(world, tick, eye) { mark, _ -> add(mark) } }

    @Test fun committedBodyHeadAndKillUseTheExactContactOnce() {
        world.visible += target.id
        hit(.1)
        val snapshot = world.fingerprint()
        markers.observe(world) { contact }
        assertEquals(ConfirmationKind.HIT, shown().single().kind)
        assertEquals(contact, shown().single().point)
        markers.observe(world) { error("event replayed") }
        assertEquals(snapshot, world.fingerprint())
        hit(.1, head = true)
        markers.observe(world) { contact }
        assertEquals(ConfirmationKind.HEAD, shown().single().kind)
        hit(999.0, head = true)
        markers.observe(world) { contact }
        assertTrue(world.events.any { it is Event.Kill })
        assertFalse(target.id in world.visible)
        assertEquals(ConfirmationKind.KILL, shown().single().kind)
        assertEquals(1, shown(world.tick + ConfirmationKind.KILL.ticks - 1).size)
        assertTrue(shown(world.tick + ConfirmationKind.KILL.ticks).isEmpty())
    }

    @Test fun blockedHitsCannotAppearEvenWithStaleVisibilityOrAFakeContact() {
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(19.0, 152.0, 2.0, .3))
        assertFalse(canSee(world, world.soldier, target))
        world.visible += target.id
        hit(.1)
        markers.observe(world) { error("hidden damage must never read pose contacts") }
        assertTrue(shown().isEmpty())
        hit(999.0)
        assertTrue(world.events.any { it is Event.Kill })
        markers.observe(world) { error("hidden death must never read pose contacts") }
        assertTrue(shown().isEmpty())
    }

    @Test fun missingContactsAndOtherShootersNeverShow() {
        world.visible += target.id
        hit(.1)
        markers.observe(world) { null }
        assertTrue(shown().isEmpty())
        hit(.1, owner = 37L)
        markers.observe(world) { error("different source") }
        assertTrue(shown().isEmpty())
        hit(.1)
        markers.observe(world) { Vec3(Double.POSITIVE_INFINITY, 1.3, 150.1) }
        assertTrue(shown().isEmpty())
    }

    @Test fun eyeOcclusionExpiryAndPauseFilterAlreadyVisibleEffects() {
        world.visible += target.id
        hit(.1)
        markers.observe(world) { contact }
        assertEquals(1, shown().size)
        assertTrue(shown(world.tick + ConfirmationKind.HIT.ticks).isEmpty())
        val wall = world.addCover(CoverKind.BRICK_WALL, Shape.Box(19.0, 156.5, 2.0, .4))
        assertTrue(canSee(world, world.soldier, target))
        assertTrue(shown(eye = Vec3(20.0, 1.7, 157.0)).isEmpty())
        world.removeCover(wall)
        assertEquals(1, shown().size)
        markers.clear()
        markers.observe(world) { error("paused tick replayed") }
        assertTrue(shown().isEmpty())
    }

    @Test fun replacingWorldAtTheSameTickCannotCarryAMarkerIntoARetry() {
        world.visible += target.id
        hit(.1)
        markers.observe(world) { contact }
        assertEquals(1, shown().size)
        val replacement = World(7L, world.size, Soldier(1L, world.soldier.pos, 100.0), 2L)
        Rules.EMPTY.step(replacement, Input())
        assertEquals(world.tick, replacement.tick)
        assertFalse(markers.hasPending(replacement, replacement.tick))
        markers.forEachVisible(replacement, replacement.tick, Vec3(20.0, 1.7, 156.0)) { _, _ ->
            fail("old marker")
        }
    }

    @Test fun patrolWiresRealGuardContactAndExpiresItOnTheTerminalPresentationClock() {
        val patrol = PatrolStart()
        val live = patrol.session.world
        val hero = live.soldier
        val guard = live.foes.first()
        guard.pos = Vec2(hero.pos.x, hero.pos.y - 4.0)
        assertTrue(canSee(live, hero, guard))
        Rules.EMPTY.step(live, Input())
        live.visible += guard.id
        patrol.session.afterTick!!.invoke(live)
        Rules.EMPTY.step(live, Input())
        applyHit(live, Hit(guard.id, 999.0, Cause.BULLET, hero.pos, hero.id, Weapon.INSAS))
        live.status = Status.WON
        patrol.session.afterTick!!.invoke(live)

        val event = live.events.filterIsInstance<Event.Hit>().single()
        val expected = patrol.falls.point(event)
        assertNotNull(expected)
        val eye = Vec3(hero.pos.x, snowHeight(hero.pos.y) + hero.eyes, hero.pos.y)
        val seen = buildList {
            patrol.confirmations.forEachVisible(live, patrol.presentationTick, eye) { mark, _ -> add(mark) }
        }
        assertEquals(ConfirmationKind.KILL, seen.single().kind)
        assertEquals(expected, seen.single().point)
        val terminalTick = live.tick
        patrol.present(1_000_000_000L)
        patrol.present(1_400_000_000L)
        assertEquals(terminalTick, live.tick)
        assertEquals(terminalTick + ConfirmationKind.KILL.ticks, patrol.presentationTick)
        assertFalse(patrol.confirmations.hasPending(live, patrol.presentationTick))
    }

    @Test fun projectedContactsNeedFinitePositiveDepthAndStayInsideTheHud() {
        assertEquals(ScreenPoint(100f, 150f, 2.0),
            confirmationPoint(ScreenPoint(200f, 300f, 2.0), 2f, 1280f, 720f))
        for (point in listOf(ScreenPoint(Float.NaN, 150f, 2.0), ScreenPoint(100f, 150f, Double.NaN),
            ScreenPoint(100f, 150f, -2.0), ScreenPoint(100f, 150f, .05), ScreenPoint(1f, 150f, 2.0),
            ScreenPoint(100f, 680f, 2.0))) {
            assertNull(confirmationPoint(point, 1f, 1280f, 720f))
        }
        assertNull(confirmationPoint(ScreenPoint(100f, 150f, 2.0), 0f, 1280f, 720f))
    }
}

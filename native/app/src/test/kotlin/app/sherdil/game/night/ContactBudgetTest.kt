package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.*
import java.util.IdentityHashMap
import org.junit.Assert.*
import org.junit.Test

class ContactBudgetTest {
    private val man = Soldier(1L, Vec2(20.0, 155.0), 100.0)
    private val world = World(7L, Size(200.0, 200.0), man, 2L)
    private val foes = List(6) { i ->
        val id = world.addFoe(FoeKind.PEHREDAR, Vec2(17.5 + i, 150.0))
        world.visible += id
        checkNotNull(world.foe(id))
    }

    private fun strike(who: Foe, head: Boolean = false) = Event.Hit(
        man.id, who.id, who.pos, .1, Cause.BULLET, man.pos, Weapon.INSAS, 5L, head)

    @Test fun aMinuteOfOverlappingConfirmationsReusesFourSlotsInOrder() {
        val hud = HitConfirmations()
        val used = IdentityHashMap<Confirmation, Boolean>()
        val eye = Vec3(20.0, 1.65, 155.0)
        val ids = foes.takeLast(4).map { it.id }
        repeat(60 * TICKS_PER_SECOND) { tick ->
            Rules.EMPTY.step(world, Input())
            for (foe in foes) world.events += strike(foe, tick % 2 == 1)
            hud.observe(world) { Vec3(it.at.x, 1.4, it.at.y) }
            var seen = 0
            hud.forEachVisible(world, world.tick, eye) { mark, opacity ->
                assertEquals(ids[seen++], mark.foe.id)
                assertEquals(1f, opacity, .0f)
                assertEquals(if (tick % 2 == 1) ConfirmationKind.HEAD else ConfirmationKind.HIT, mark.kind)
                assertEquals(world.tick, mark.tick)
                used[mark] = true
            }
            assertEquals(4, seen)
            assertEquals(4, used.size)
        }
        hud.clear()
        assertFalse(hud.hasPending(world, world.tick))
    }

    @Test fun contactsExpireAtTheEffectBudgetWithoutLosingTheLatestStrike() {
        val contacts = GuardFalls()
        val actors = mutableMapOf<Long, PatrolPose>()
        Rules.EMPTY.step(world, Input())
        val hits = List(ShotMesh.LIMIT + 3) { strike(foes.first()) }
        world.events.addAll(hits)
        contacts.observe(world, actors)
        for (i in 0..2) assertNull(contacts.point(hits[i]))
        assertNotNull(contacts.point(hits[3]))
        assertNotNull(contacts.point(hits.last()))
        Rules.EMPTY.step(world, Input())
        contacts.observe(world, actors)
        assertNull(contacts.point(hits.last()))
    }
}

package app.sherdil.game.campaign

import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import org.junit.Assert.*
import org.junit.Test

class SniperRelocationTest {
    private class Duel {
        val cast = PatrolStart()
        val world = cast.session.world
        val oldNest = Vec2(68.0, 269.0)
        val newNest = Vec2(80.0, 263.0)
        val sniper = checkNotNull(world.foe(world.addFoe(FoeKind.NISHANCHI, oldNest)))
        val previousPose = run {
            world.soldier.pos = Vec2(77.0, 272.0)
            world.visible.clear()
            world.visible += sniper.id
            Rules.EMPTY.step(world, Input())
            cast.pose(sniper.id).also { it.lastGuard(world) }
        }

        fun conceal() {
            world.visible.clear()
            Rules.EMPTY.step(world, Input())
            cast.pose(world.soldier.id)
        }

        fun finish(at: Vec2, sceneContact: Boolean): Event.Hit {
            Rules.EMPTY.step(world, Input())
            val hero = world.soldier
            val damage = sniper.hp
            sniper.pos = at
            sniper.hp = 0.0
            world.visible.clear()
            if (sceneContact) world.visible += sniper.id
            assertTrue(canSee(world, hero, sniper))
            val hit = Event.Hit(hero.id, sniper.id, at, damage, Cause.BULLET, hero.pos, Weapon.DMR, null, false)
            world.events += hit
            world.events += Event.Kill(hero.id, sniper.id, at, Cause.BULLET, hero.pos, Weapon.DMR, null, false)
            return hit
        }
    }

    @Test fun lethalContactAtTheNewNestReseedsTheFallAndImpact() {
        val duel = Duel()
        duel.conceal()
        val hit = duel.finish(duel.newNest, sceneContact = true)
        val before = duel.world.fingerprint()

        val fallen = duel.cast.falls.bodies.single()
        assertNotSame(duel.previousPose, fallen.rig)
        val feet = fallen.sample(0).place.feet
        assertEquals(duel.newNest.x, feet.x, .1)
        assertEquals(duel.newNest.y, feet.z, .1)
        val impact = checkNotNull(duel.cast.falls.point(hit))
        assertTrue(distance(duel.newNest, Vec2(impact.x, impact.z)) < 1.0)
        assertSame(fallen, duel.cast.falls.bodies.single())
        assertEquals(before, duel.world.fingerprint())
    }

    @Test fun anOrdinaryLethalContactKeepsThePriorLivingPose() {
        val duel = Duel()
        duel.finish(duel.oldNest, sceneContact = false)
        val fallen = duel.cast.falls.bodies.single()
        assertSame(duel.previousPose, fallen.rig)
        assertEquals(duel.oldNest.x, fallen.sample(0).place.feet.x, .1)
        assertEquals(duel.oldNest.y, fallen.sample(0).place.feet.z, .1)
    }
}

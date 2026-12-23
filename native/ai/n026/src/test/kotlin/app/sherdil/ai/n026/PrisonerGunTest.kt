package app.sherdil.ai.n026

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.takeGun
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Tier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What a man who gives up leaves on the ground. */
class PrisonerGunTest {
    private val rules = Rules.BASE.withMorale()

    /** One man ten metres away fires until this many rounds are gone. Then his squad breaks, and he gives up. */
    private fun surrender(kind: FoeKind, rounds: Int): World {
        val world = field()
        val (man) = world.bringIn(kind to Vec2(50.0, 40.0))
        world.alarm(man)
        var fired = 0
        while (fired < rounds) {
            check(world.tick < 3000) { "He fired only $fired" }
            rules.step(world, Input())
            fired += world.events.count { it is Event.Shot && it.who == man }
        }
        fighterOf(world, world.foe(man)!!).busy = true
        rules.step(world, Input())
        Morale.of(world)[world.squadOf(man)]!!.morale = 10.0
        while (!world.foe(man)!!.surrendered) {
            check(world.tick < 3600) { "He never gives up" }
            rules.step(world, Input())
            fired += world.events.count { it is Event.Shot && it.who == man }
        }
        this.fired = fired
        return world
    }

    private var fired = 0

    @Test
    fun `Morale · a man who gives up drops his own gun with what is left in it`() {
        val world = surrender(FoeKind.BANDOOKCHI, rounds = 9)
        val gun = world.items.single().gun!!
        assertEquals(30 - fired, gun.rounds, "He fired $fired of 30 before he gave up")
    }

    @Test
    fun `Morale · a man who gives up has no second gun`() {
        val world = surrender(FoeKind.BANDOOKCHI, rounds = 3)
        val dropped = world.items.single().gun!!
        val second = takeGun(world, world.foes.single())
        assertNull(second, "Gun ${dropped.serial} with ${dropped.rounds} rounds lies on the ground, and he still holds gun ${second?.serial} with ${second?.rounds}")
    }

    @Test
    fun `Morale · no man who gives up leaves a khaas gun`() {
        val world = surrender(FoeKind.NISHANCHI, rounds = 1)
        assertTrue(world.items.mapNotNull { it.gun }.none { it.weapon.tier == Tier.KHAAS }, "On the ground: ${world.items.map { it.itemId }}")
    }

    @Test
    fun `Morale · a sniper leaves the gun of his kind with his rounds and fights on with it`() {
        val world = surrender(FoeKind.NISHANCHI, rounds = 1)
        val (man) = world.foes.map { it.id }
        val gun = world.items.single().gun!!
        assertEquals(Weapon.DMR to Weapon.SNIPER.magazine - fired, gun.weapon to gun.rounds, "He fired $fired")

        world.soldier.pos = Vec2(50.0, 95.0)
        val armed = (1..1300).any {
            rules.step(world, Input())
            TookUpArms(man) in world.events
        }
        assertEquals(true, armed)
        assertTrue(world.items.isEmpty())
        Morale.of(world)[world.squadOf(man)]!!.morale = 100.0
        world.soldier.pos = Vec2(50.0, 60.0)
        world.alarm(man)
        val shot = (1..900).firstNotNullOf {
            rules.step(world, Input())
            world.events.filterIsInstance<Event.Shot>().find { it.who == man }
        }
        assertEquals(Weapon.DMR, shot.weapon)
        assertEquals(gun.serial, takeGun(world, world.foe(man)!!)?.serial)
    }

    @Test
    fun `Morale · his gun lies on the floor he stands on`() {
        val world = field()
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 40.0)).single()
        world.foe(man)!!.raised = 3.0
        world.alarm(man)
        rules.step(world, Input())
        Morale.of(world)[world.squadOf(man)]!!.morale = 10.0
        rules.step(world, Input())
        assertEquals(true, world.foe(man)!!.surrendered)
        assertEquals(3.0, world.items.single().raised)
    }
}

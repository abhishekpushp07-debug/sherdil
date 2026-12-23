package app.sherdil.firstnight

import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.contains
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Room and roof of the signal hut share one place on the map, and only the way in tells them apart. */
class RoofSightTest {
    private val attempt = Attempt(chowki7(), Rules.BASE, seed = 7).apply { world.foes.clear() }
    private val world get() = attempt.world
    private val fire get() = Night.of(world).mark.at

    private fun walk(vararg places: Vec2) = places.forEach { to ->
        repeat(300) {
            val way = to - world.soldier.pos
            if (way.length >= 0.1) attempt.step(Input(mx = way.x / way.length, my = way.y / way.length, holdFire = true))
        }
        assertTrue((to - world.soldier.pos).length < 0.1, "He never reached $to")
    }

    private fun climb() {
        world.soldier.pos = STAIR_FOOT
        walk(LANDING, Vec2(85.5, 98.0), Vec2(84.0, 96.0))
    }

    private fun enterRoom() {
        world.soldier.pos = Vec2(81.8, 91.0)
        walk(Vec2(81.8, 95.0), Vec2(84.0, 96.0))
    }

    private fun man(at: Vec2): Foe = checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, at)))

    private fun World.seeEachOther(man: Foe) = listOf(canSee(this, soldier, man), canSee(this, man, soldier))

    @Test
    fun `Roof · he and a man in the yard see each other from the roof, and not from the room`() {
        climb()
        val man = man(Vec2(84.0, 110.0))
        attempt.step(Input(holdFire = true))
        assertEquals(listOf(true, true), world.seeEachOther(man))
        walk(Vec2(85.5, 98.0), LANDING, STAIR_FOOT)
        assertEquals(0.0, world.soldier.raised, "He stands on the ground again")
        enterRoom()
        assertEquals(listOf(false, false), world.seeEachOther(man))
    }

    @Test
    fun `Roof · nobody appears in plain sight of the roof`() {
        val open = Vec2(84.0, 140.0)
        climb()
        assertFalse(fairPoint(world, open))
        walk(Vec2(85.5, 98.0), LANDING, STAIR_FOOT)
        enterRoom()
        assertTrue(fairPoint(world, open), "The walls of the room hide it")
    }

    @Test
    fun `Roof · a round that hits him there breaks off the lighting of the fire`() {
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioHeld = true
        }
        climb()
        walk(fire)
        val shooter = man(Vec2(84.0, 110.0))
        val rifle = Weapon.AK
        val rules = Rules.BASE.with(Stage.FIRE) { if (it.tick % 60 == 0L) shootAt(it, shooter, rifle, it.soldier, 1.0) }.withMission()
        var most = 0
        repeat(300) {
            rules.step(world, Input(take = ChowkiId.FIRE, holdFire = true))
            most = maxOf(most, Night.of(world).heldTicks)
        }
        assertTrue(world.soldier.hp < 100.0, "The rounds reach him")
        assertTrue(most in 1..60, "He held for $most ticks")
        assertFalse(Night.of(world).lit)
    }

    /**
     * The path finder knows no floors yet. A path through the door does exist for someone who stands in line with it. This guards that no order leads in and that a man who saw him go in stays out.
     * Men who walk past the door cut its corner by a hand's width, so for now only the inside of the room counts. When the
     * path finder knows the stair (N023) this goes back to the outer walls.
     */
    @Test
    fun `Room · nobody is sent into the room or follows him there`() {
        val hut = Night.of(world).defend.hut
        for (probe in Night.of(world).defend.probes) for (goal in listOf(probe.wait, probe.hide, probe.goal)) assertFalse(goal in hut.walls)
        for (kind in listOf(FoeKind.PEHREDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)) for (y in listOf(84.0, 88.0)) {
            val attempt = Attempt(chowki7(), Rules.BASE.withFighting(), seed = 7)
            val world = attempt.world
            world.foes.clear()
            world.soldier.hp = 1e9
            world.soldier.pos = Vec2(81.8, 91.0)
            val man = world.foe(world.addFoe(kind, Vec2(81.8, y)))!!
            man.heading = Math.PI
            for (to in listOf(Vec2(81.8, 95.0), Vec2(84.0, 95.0))) repeat(600) {
                val way = to - world.soldier.pos
                attempt.step(if (way.length < 0.1) Input(holdFire = true) else Input(mx = way.x / way.length, my = way.y / way.length, holdFire = true))
                assertFalse(man.pos in hut.floor, "$kind from y $y stands at ${man.pos}")
            }
        }
    }

    @Test
    fun `Roof · he cannot reach through the floor for what lies in the room or outside`() {
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioAt = Vec2(80.2, 96.0)
        }
        climb()
        walk(Vec2(81.7, 96.0))
        assertEquals(null, attempt.view().button, "The radio lies outside, below him")
        attempt.step(Input(take = ChowkiId.RADIO, holdFire = true))
        attempt.step(Input(holdFire = true))
        assertFalse(Night.of(world).radioHeld)

        Night.of(world).radioHeld = true
        val grenade = 315L
        walk(Vec2(85.5, 94.3))
        assertEquals(ChowkiId.FIRE, attempt.view().button)
        attempt.step(Input(take = grenade, holdFire = true))
        assertTrue(world.items.any { it.id == grenade }, "It still lies in the room")
        attempt.step(Input(holdFire = true))
        repeat(90) { attempt.step(Input(take = attempt.view().button, holdFire = true)) }
        assertTrue(Night.of(world).lit)
    }
}

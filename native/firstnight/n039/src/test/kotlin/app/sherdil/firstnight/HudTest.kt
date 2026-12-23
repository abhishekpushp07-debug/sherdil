package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.addAttacker
import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.addToBag
import app.sherdil.rules.applyHit
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.fingerprint
import app.sherdil.rules.guard
import app.sherdil.rules.packCapacity
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HudTest {
    private fun planting(at: Vec2, devices: Int = 2) = Yard.world { night ->
        night.arrived = 0
        soldier.pos = at
        addToBag(soldier, DEVICE, devices)
    }

    @Test
    fun `Hud · spot shows Uthao sending use`() {
        val world = planting(Yard.SPOTS[0].at)
        assertEquals(1L, world.nightView().button)
        world.play(30, Input(take = world.nightView().button))
        assertEquals(0.5, world.nightView().progress)
        world.play(30, Input(take = world.nightView().button))
        with(world.nightView()) {
            assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), spots)
            assertEquals(1, devices)
            assertEquals(0.0, progress)
            assertNull(button, "A filled spot offers nothing")
            assertEquals(Yard.SPOTS[1].at, target)
        }
        assertNull(planting(Yard.SPOTS[0].at, devices = 0).nightView().button, "He has nothing to place")
        assertNull(planting(Yard.SPOTS[0].at + Vec2(2.1, 0.0)).nightView().button, "The spot is out of reach")
    }

    @Test
    fun `Hud · the nearer thing gets the button, and a hold keeps it`() {
        val world = planting(Yard.SPOTS[0].at + Vec2(1.0, 0.0))
        world.items += Item(90, "chai", Yard.SPOTS[0].at + Vec2(1.5, 0.0), 1)
        assertEquals(90L, world.nightView().button)
        world.items[0] = Item(90, "chai", Yard.SPOTS[0].at + Vec2(2.0, 0.0), 1)
        assertEquals(1L, world.nightView().button, "At the same distance the lower id is offered")
        world.play(1, Input(take = 1))
        world.items[0] = Item(90, "chai", world.soldier.pos, 1)
        assertEquals(1L, world.nightView().button)
        world.play()
        assertEquals(90L, world.nightView().button)
    }

    @Test
    fun `Hud · the defence shows its seconds and the health of the hut`() {
        val world = Yard.world { it.arrived = 0 }
        with(world.nightView()) {
            assertEquals(61, secondsLeft)
            assertNull(hutHealth)
        }
        world.play()
        assertEquals(60, world.nightView().secondsLeft)
        with(Night.of(world)) { spotStates.fill(SpotState.SPENT) }
        world.play()
        with(world.nightView()) {
            assertEquals("defend", step?.id)
            assertEquals(210, secondsLeft)
            assertEquals(600, flareTicks)
            assertEquals(100.0, hutHealth)
        }
        Night.of(world).hutLoss = 75
        world.play(30)
        assertEquals(209, world.nightView().secondsLeft)
        assertEquals(90.0, world.nightView().hutHealth)
    }

    @Test
    fun `Hud · an empty spot stays on screen after the clock has run out`() {
        val world = Yard.world { night ->
            night.arrived = 0
            addAttacker()
            night.pressure = -7000
            night.spotStates[0] = SpotState.SPENT
        }
        world.play()
        with(world.nightView()) {
            assertEquals(0, secondsLeft)
            assertEquals(0, flareTicks)
            assertEquals(Yard.SPOTS[1].at, target)
        }
    }

    @Test
    fun `Hud · each step points at the next place to go`() {
        val world = Yard.world { soldier.pos = Vec2(30.0, 60.0) }
        val night = Night.of(world)
        with(world.nightView()) {
            assertEquals(Yard.MARKER, target)
            assertEquals(10.0, metres)
            assertNull(secondsLeft)
        }
        night.arrived = 0
        night.pressure = 0
        night.postHeld = true
        night.radioAt = Vec2(20.0, 60.0)
        assertEquals(night.radioAt, world.nightView().target)
        assertNull(world.nightView().button)
        world.soldier.pos = Vec2(20.0, 61.0)
        assertEquals(Yard.RADIO, world.nightView().button)
        night.radioHeld = true
        assertEquals(Yard.HUT.foot, world.nightView().target)
        world.soldier.pos = Yard.FIRE_AT
        night.floor = Floor.ROOM
        assertEquals(Yard.HUT.foot, world.nightView().target)
        assertNull(world.nightView().button, "The fire is on the floor above him")
        night.floor = Floor.ROOF
        assertEquals(Yard.FIRE_AT, world.nightView().target)
        assertEquals(Yard.FIRE, world.nightView().button)
        night.lit = true
        with(world.nightView()) {
            assertNull(step)
            assertNull(target)
            assertNull(metres)
        }
    }

    @Test
    fun `Hud · during the defence the scout's radio can be looked at once`() {
        val world = Yard.world { night ->
            night.arrived = 0
            night.pressure = 0
            night.radioAt = soldier.pos
        }
        assertEquals(Yard.RADIO, world.nightView().button)
        world.play(1, Input(take = Yard.RADIO))
        assertTrue(Night.of(world).clueSeen)
        assertNull(world.nightView().button)
    }

    @Test
    fun `Hud · the light shows the men in it`() {
        val world = Yard.world { night ->
            night.pressure = 0
            foes += Foe(Yard.SCOUT, FoeKind.BANDOOKCHI, Vec2(10.0, 50.0), 100.0, Routine.Stand)
        }
        assertEquals(listOf(Yard.SCOUT), world.nightView().shown)
    }

    @Test
    fun `Hud · a fallen soldier is offered nothing, and looking changes nothing`() {
        val world = planting(Yard.SPOTS[0].at)
        val before = world.fingerprint()
        assertNotNull(world.nightView().button)
        assertEquals(before, world.fingerprint())
        world.status = Status.LOST
        assertNull(world.nightView().button)
    }

    @Test
    fun `Goals · his lowest health, the hidden crate and kills from cover are remembered`() {
        val mission = chowki7()
        val world = mission.start(1)
        val rules = Rules.BASE.withMission()
        assertEquals(Goals(lowestHealth = 100.0, cacheFound = false, coverKills = 0), world.nightView().goals)
        applyHit(world, Hit(world.soldier.id, 60.0, Cause.FALL, world.soldier.pos, by = null))
        val lowest = world.soldier.hp
        rules.step(world, Input(holdFire = true))
        world.soldier.hp = 90.0
        world.soldier.pos = Vec2(112.5, 119.4)
        rules.step(world, Input(holdFire = true))
        assertEquals(Goals(lowest, cacheFound = false, coverKills = 0), world.nightView().goals, "Walking past is no discovery")

        while (world.soldier.carriedWeight < packCapacity(world.soldier.pack)) addToBag(world.soldier, "bandage", 1)
        rules.step(world, Input(take = world.nightView().button, holdFire = true))
        assertTrue(world.events.any { it is Event.PackRefused }, "The bag is full")
        assertEquals(Goals(lowest, cacheFound = true, coverKills = 0), world.nightView().goals)
    }

    @Test
    fun `Goals · only a bullet fired from cover counts as a kill from cover`() {
        fun kills(sheltered: Boolean, cause: Cause): Int {
            val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
                val weapon = Weapon.INSAS.takeIf { cause == Cause.BULLET }
                if (world.foe(50)?.hp == 1.0) applyHit(world, Hit(50, 200.0, cause, world.soldier.pos, by = world.soldier.id, weapon = weapon))
            }.withMission()
            val world = Yard.world {
                if (sheltered) soldier.pos = Vec2(11.0, 60.9)
                foes += Foe(50, FoeKind.BANDOOKCHI, Vec2(11.0, 70.0), 0.0, Routine.Stand)
            }
            repeat(5) { rules.step(world, Input(aad = sheltered, holdFire = true)) }
            assertEquals(sheltered, world.soldier.guard != Guard.OPEN)
            world.foes[0].hp = 1.0
            rules.step(world, Input(aad = sheltered, holdFire = true))
            return world.nightView().goals.coverKills
        }
        assertEquals(1, kills(sheltered = true, Cause.BULLET))
        assertEquals(0, kills(sheltered = false, Cause.BULLET))
        assertEquals(0, kills(sheltered = true, Cause.BLAST))
    }

    @Test
    fun `Goals · a man killed from full health did not stay above 40`() {
        val attempt = Attempt(Yard.mission, Rules.BASE.with(Stage.DAMAGE) { applyHit(it, Hit(it.soldier.id, 500.0, Cause.FALL, it.soldier.pos, by = null)) }, seed = 7)
        attempt.step(Input())
        assertEquals(Status.LOST, attempt.world.status)
        assertFalse(attempt.result()!!.goals.healthKept)
    }

    @Test
    fun `Goals · a wound that heals within the same tick still counts, until a retry`() {
        var wound = false
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            if (!wound) return@with
            applyHit(it, Hit(it.soldier.id, 70.0, Cause.FALL, it.soldier.pos, by = null))
            it.soldier.hp = 100.0
        }
        val attempt = Attempt(Yard.mission, rules, seed = 7)
        attempt.step(Input())
        wound = true
        attempt.step(Input())
        assertFalse(attempt.view().goals.healthKept)
        wound = false
        attempt.world.status = Status.LOST
        attempt.retry()
        assertTrue(attempt.view().goals.healthKept)
    }
}

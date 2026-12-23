package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Cases that earlier versions of the rules could break without any other test noticing. */
class BreakTest {
    private val quiet = Input(holdFire = true)

    /** The attack begins with this tick, both spots are filled and he stands in the room, where he sees no entry. */
    private fun attacked(mission: Mission = Yard.mission, change: World.(Night) -> Unit = {}) = mission.start(seed = 7).also {
        val night = Night.of(it)
        night.arrived = 0
        night.pressure = 0
        night.spotStates.fill(SpotState.SPENT)
        night.floor = Floor.ROOM
        it.soldier.pos = Vec2(48.0, 48.0)
        it.change(night)
    }

    private fun lighting(change: World.(Night) -> Unit = {}) = attacked {
        it.postHeld = true
        it.radioAt = Vec2(20.0, 20.0)
        it.radioHeld = true
        it.floor = Floor.ROOF
        soldier.pos = Yard.FIRE_AT
        soldier.raised = ROOF_METRES
        change(it)
    }

    private val light = quiet.copy(take = Yard.FIRE)

    @Test
    fun `Break · dying on the tick the post becomes safe ends no step`() {
        val attempt = Attempt(Yard.mission, Rules.BASE.with(Stage.DAMAGE) { if (it.tick == 5L) it.soldier.hp = 0.0 }, 7)
        with(Night.of(attempt.world)) {
            arrived = 0
            pressure = 5L - 6300
            spotStates.fill(SpotState.SPENT)
        }
        repeat(6) { attempt.step(quiet) }
        assertEquals(Status.LOST, attempt.world.status)
        assertEquals("defend", Night.of(attempt.world).step?.id)
        assertFalse(attempt.world.events.any { it is NightEvent.StepDone })
        attempt.retry()
        assertEquals(Status.PLAYING, attempt.world.status, "A retry never begins with a lost world")
    }

    @Test
    fun `Break · his own hit on a man does not put the fire back`() {
        val world = lighting()
        world.play(50, light)
        val shot = Event.Hit(world.soldier.id, 10, Vec2(50.0, 80.0), 5.0, Cause.BULLET, world.soldier.pos, Weapon.INSAS, gun = null, head = false)
        Rules.BASE.with(Stage.DAMAGE) { it.events += shot }.withMission().step(world, light)
        assertEquals(51, Night.of(world).heldTicks)
    }

    @Test
    fun `Break · pushing against a wall puts the fire back although he does not move`() {
        val world = lighting { soldier.pos = Vec2(50.0, 47.65) }
        world.play(50, light)
        assertEquals(50, Night.of(world).heldTicks)
        world.play(1, light.copy(my = -1.0))
        assertEquals(Vec2(50.0, 47.65), world.soldier.pos)
        assertEquals(0, Night.of(world).heldTicks)
    }

    @Test
    fun `Break · a wound after a bandage puts the fire back`() {
        val world = lighting { soldier.hp = 50.0; it.health = 50.0 }
        world.play(10, light)
        world.soldier.hp = 70.0
        world.play(10, light)
        assertEquals(20, Night.of(world).heldTicks, "Healing does not disturb him")
        world.soldier.hp = 65.0
        world.play(1, light)
        assertEquals(0, Night.of(world).heldTicks)
    }

    @Test
    fun `Break · work at one spot does not count for the spot beside it`() {
        val near = listOf(Yard.SPOTS[0], Spot(2, Yard.SPOTS[0].at + Vec2(1.0, 0.0), Math.PI))
        val mission = Mission(Yard.SCENARIO, Yard.STEPS.map { if (it is Step.Plant) it.copy(spots = near) else it })
        val world = attacked(mission) {
            it.spotStates.fill(SpotState.EMPTY)
            soldier.pos = near[0].at
            addToBag(soldier, DEVICE, 2)
        }
        world.play(59, quiet.copy(take = 1))
        world.play(59, quiet.copy(take = 2))
        assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY), Night.of(world).spots)
        world.play(1, quiet.copy(take = 2))
        assertEquals(listOf(SpotState.EMPTY, SpotState.ARMED), Night.of(world).spots)
    }

    /** He stands on both places of the second row where the pair could come in. */
    private fun World.fillSecondRow() {
        foes += Foe(92, FoeKind.BANDOOKCHI, Vec2(50.95, 97.0), hp = 100.0, Routine.Stand)
    }

    /** Two men in the first group. */
    private val pair = (Yard.STEPS[2] as Step.Defend).let { defend ->
        val men = listOf(10L to 50.0, 13L to 52.0).map { (id, x) -> ScenarioFoe(id, FoeKind.BANDOOKCHI, Vec2(x, 99.0)) }
        val probes = listOf(defend.probes[0].copy(men = men)) + defend.probes.drop(1)
        Mission(Yard.SCENARIO, Yard.STEPS.map { if (it is Step.Defend) it.copy(probes = probes) else it })
    }

    @Test
    fun `Break · men come together once the way is free, face their goal and step over the fallen`() {
        val world = attacked(pair) {
            foes += Foe(90, FoeKind.BANDOOKCHI, Vec2(50.4, 99.0), hp = 100.0, Routine.Stand)
            fillSecondRow()
        }
        world.play(1, quiet)
        assertEquals(null, world.foe(10), "Somebody stands in his place")
        assertEquals(null, world.foe(13), "He waits for the other one")
        world.foe(90)!!.hp = 0.0
        world.play(1, quiet)
        assertEquals(Vec2(50.0, 99.0), world.foe(10)?.pos)
        val second = world.foe(13)!!
        assertEquals(headingOf(Vec2(50.0, 55.0) - second.pos), second.heading)
    }

    @Test
    fun `Break · the map shows no surrendered man in the light and none outside it`() {
        fun shown(x: Double = 20.0, change: Foe.() -> Unit = {}): List<Long> {
            val world = attacked()
            world.play(1, quiet)
            world.foes.clear()
            world.foes += Foe(Yard.SCOUT, FoeKind.BANDOOKCHI, Vec2(x, 50.0), hp = 100.0, Routine.Stand).also(change)
            // The map keeps quiet about anyone who did not wait for the flare.
            world.foes += Foe(91, FoeKind.BANDOOKCHI, Vec2(20.0, 52.0), hp = 100.0, Routine.Stand)
            return shownByFlare(world)
        }
        assertEquals(listOf(Yard.SCOUT), shown())
        assertEquals(emptyList(), shown(x = 80.0))
        assertEquals(emptyList(), shown { surrendered = true })
        assertEquals(emptyList(), shown { hp = 0.0 })
        assertEquals(emptyList(), shown { leaving = true })
    }

    @Test
    fun `Break · a device catches a man just inside the edge of its cone`() {
        val world = attacked { it.spotStates[0] = SpotState.ARMED }
        world.foes += Foe(90, FoeKind.BANDOOKCHI, Yard.SPOTS[0].at + Vec2(2.8, 5.0), hp = 100.0, Routine.Stand)
        world.play(1, quiet)
        assertEquals(SpotState.SPENT, Night.of(world).spots[0], "He stands 29 degrees off its line")
    }

    @Test
    fun `Break · a man who comes later has his id reserved and checked`() {
        fun night(id: Long) = Mission(Yard.SCENARIO, Yard.STEPS.map { step ->
            if (step !is Step.Defend) step
            else step.copy(probes = step.probes + Probe(listOf(ScenarioFoe(id, FoeKind.DHAAVA, Vec2(99.0, 1.0))), 0, Vec2(99.0, 1.0), 0, Vec2(50.0, 45.0)))
        })
        assertTrue(night(500).start(1).addItem("bandage", Vec2(1.0, 1.0)) > 500)
        assertContains(night(Yard.FENCE).problems(), "Duplicate id ${Yard.FENCE}")
    }

    @Test
    fun `Break · a replay keeps every control and its own seed`() {
        val seed = 41L
        val attempt = Attempt(chowki7(), Rules.BASE, seed)
        val log = InputLog("chowki7", seed)
        val pilot = randomPilot(3)
        repeat(900) {
            val input = pilot(attempt.world)
            log.record(attempt.world, input)
            attempt.step(input)
        }
        assertEquals(attempt.world.fingerprint(), chowki7().replay(log, Rules.BASE).fingerprint())
    }

    @Test
    fun `Break · on the hill each group comes on time, ends beside the hut and finds the saddle shut before`() {
        val defend = chowki7().steps[2] as Step.Defend
        assertEquals(listOf(0 to 0, 2100 to 2100, 0 to 4200), defend.probes.map { it.enters to it.advances })
        for (probe in defend.probes) assertTrue(metresTo(defend.hut.walls, probe.goal) <= 4.0, "A group that stops at ${probe.goal} never harms the hut")

        val hill = chowki7().scenario
        for (step in 0..140) {
            val at = Vec2(5.7, 114.5 + step * 0.05)
            assertTrue(hill.cover.any { metresTo(it.shape, at) < BODY_RADIUS }, "A man slips past the fence at $at")
        }
    }

    @Test
    fun `Break · a man stopped at the edge of the roof does not count as running`() {
        val world = lighting { soldier.pos = Vec2(50.0, 52.0) }
        world.play(60, quiet.copy(my = 1.0))
        assertEquals(Floor.ROOF, Night.of(world).floor)
        assertEquals(0.0, world.soldier.velocity.length, 1e-9)
    }

    @Test
    fun `Break · two men whose way is blocked come by another group's two places together`() {
        val defend = pair.steps[2] as Step.Defend
        val second = listOf(11L to 99.0, 14L to 96.0).map { (id, x) -> ScenarioFoe(id, FoeKind.BANDOOKCHI, Vec2(x, 99.0)) }
        val probes = listOf(defend.probes[0], defend.probes[1].copy(men = second), defend.probes[2])
        val world = attacked(Mission(Yard.SCENARIO, pair.steps.map { if (it is Step.Defend) it.copy(probes = probes) else it })) {
            for ((id, x) in listOf(90L to 50.0, 91L to 52.0)) foes += Foe(id, FoeKind.BANDOOKCHI, Vec2(x, 99.0), hp = 100.0, Routine.Stand)
            fillSecondRow()
        }
        world.play(300, quiet)
        assertEquals(null, world.foe(10) ?: world.foe(13))
        world.play(1, quiet)
        assertEquals(second.map { it.pos }, listOf(world.foe(10)?.pos, world.foe(13)?.pos))
    }

    @Test
    fun `Break · the later groups come although the hut has been hurt`() {
        val world = attacked { it.hutLoss = 100 }
        world.play(ticks(70) + 1, quiet)
        assertTrue(world.foe(11) != null)
    }
}

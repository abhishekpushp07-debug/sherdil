package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SleepTest {
    private val bed = Vec2(20.0, 20.0)
    private val real = Rules.BASE.withMinds()

    /** The soldier stands five metres in front of the bed, and holds his fire. */
    private fun hut(at: Vec2 = bed, soldier: Vec2 = Vec2(20.0, 15.0)): World {
        val world = World(7, Size(60.0, 60.0), Soldier(0, soldier, Player.HP), nextId = 1)
        world.addFoe(FoeKind.PEHREDAR, at)
        world.assign(Roster(listOf(Place("bed", bed), Place("gate", Vec2(26.0, 20.0))), mapOf(1L to Duty.Sleep("bed"))))
        return world
    }

    private fun World.live(ticks: Int, rules: Rules = real, look: (Int) -> Unit = {}): List<Event> = List(ticks) { tick ->
        rules.step(this, Input(holdFire = true))
        look(tick)
        events.toList()
    }.flatten()

    private fun World.noise(metres: Double, radius: Double = 6.0) =
        live(1, real.with(Stage.FIRE) { it.events += Event.Noise(0, Vec2(bed.x, bed.y + metres), radius) })

    private fun World.lies() = mind().pose == Pose.LIE && foes[0].stance == Stance.PRONE && sense().asleep

    @Test
    fun `States · a sleeper wakes only to near noise`() {
        val quiet = hut()
        quiet.live(1800) { tick ->
            assertEquals(0.0, quiet.sense().aware, "He sees someone in his sleep")
            assertTrue(quiet.lies(), "He does not lie at tick $tick")
        }
        for ((metres, wakes) in listOf(4.0 to false, 3.1 to false, 2.9 to true, 2.5 to true)) {
            val world = hut(soldier = Vec2(55.0, 55.0))
            world.live(60)
            world.noise(metres)
            world.live(3)
            assertEquals(wakes, world.mind().state is State.Suspicious, "A noise at $metres m")
        }
    }

    @Test
    fun `Sleep · he lies a moment, then stands, and then he walks`() {
        // A step nearby makes him suspicious, and a shot puts him on alert at once.
        for ((metres, radius) in listOf(2.9 to 6.0, 15.0 to 80.0)) {
            val world = hut(soldier = Vec2(20.0, 5.0))
            val foe = world.foes[0]
            world.live(60)
            world.noise(metres, radius)
            world.live(1)
            assertTrue(world.mind().state != State.Routine)
            assertTrue(world.lies(), "He is up in the same tick")
            world.live(45) { tick ->
                assertTrue(world.lies(), "He is up after $tick ticks")
                assertTrue(!world.sense().seesNow)
            }
            world.live(1)
            assertEquals(Stance.STAND to bed, foe.stance to foe.pos)
            assertTrue(!world.sense().asleep)
            var walked = false
            world.live(90) { walked = walked || foe.pos != bed }
            assertTrue(walked)
        }
    }

    @Test
    fun `Sleep · on his way to bed he sees like anyone else`() {
        val world = hut(at = Vec2(20.0, 40.0), soldier = Vec2(20.0, 25.0))
        world.live(60)
        assertTrue(!world.sense().asleep && world.sense().aware > 0.0)
    }

    @Test
    fun `Sleep · he turns to lie down where he should, walks back to bed after a false alarm and sleeps again`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.live(60)
        world.noise(2.9)
        world.live(900)
        assertEquals(State.Routine to bed, world.mind().state to world.foes[0].pos)
        assertTrue(world.lies())
        world.noise(2.9)
        world.live(45)
        assertTrue(world.lies(), "The second time he wakes just as slowly")
    }

    @Test
    fun `Sleep · what he is told wakes him too`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.live(60)
        val place = Vec2(30.0, 30.0)
        world.sense().heard = Heard(place, world.tick, radius = 0.0, blur = 0.0)
        raise(world, world.foes[0], Notice.ALERT, place)
        world.live(50)
        assertEquals(Stance.STAND to Pose.AIM, world.foes[0].stance to world.mind().pose)
    }

    @Test
    fun `Sleep · far away he sleeps on, and he wakes slowly to a noise he heard there`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.live(60)
        world.sense().far = true
        world.live(300) { assertTrue(world.lies()) }
        walkRoutine(world, world.foes[0], 30)
        assertTrue(world.lies())
        world.noise(2.5)
        world.live(100)
        world.sense().far = false
        world.live(46) { assertTrue(world.lies(), "Back for $it ticks") }
        world.live(2)
        assertEquals(Stance.STAND, world.foes[0].stance)
    }

    @Test
    fun `Sleep · moved off his bed while far he gets up and walks back`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        val foe = world.foes[0]
        world.live(60)
        world.sense().far = true
        world.live(10)
        foe.pos = Vec2(24.0, 24.0)
        world.sense().far = false
        world.live(300) { if (it > 60 && distance(foe.pos, bed) > 0.01) assertEquals(Stance.STAND, foe.stance, "He sleeps on open ground")
            if (it in 3..60) assertTrue(!world.sense().asleep, "He walks blind") }
        assertTrue(world.lies() && foe.pos == bed)
    }

    @Test
    fun `Sleep · a man who leaves his bed for another reason is awake`() {
        val moved = hut(soldier = Vec2(55.0, 55.0))
        moved.live(60)
        moved.mind().taken = true
        moved.live(1)
        assertTrue(!moved.sense().asleep, "Someone else moves him now")
        val runs = hut(soldier = Vec2(55.0, 55.0))
        runs.live(60)
        runs.mind().out = true
        runs.live(1)
        assertTrue(!runs.sense().asleep)

        // The relief for the night: he gets up like anyone who wakes, and goes to his post, also far away.
        val relieved = hut(soldier = Vec2(55.0, 55.0))
        relieved.live(60)
        val far = relieved.copy()
        far.sense().far = true
        far.assign(Roster(listOf(Place("gate", Vec2(26.0, 20.0))), mapOf(1L to Duty.Post("gate", 0.0))))
        walkRoutine(far, far.foes[0], 45)
        assertTrue(far.lies())
        walkRoutine(far, far.foes[0], 1)
        assertEquals(Pose.STAND to false, far.mind().pose to far.sense().asleep)
        relieved.assign(Roster(listOf(Place("gate", Vec2(26.0, 20.0))), mapOf(1L to Duty.Post("gate", 0.0))))
        relieved.live(45) { assertTrue(relieved.lies()) }
        relieved.live(300)
        assertEquals(Vec2(26.0, 20.0) to false, relieved.foes[0].pos to relieved.sense().asleep)
    }

    @Test
    fun `Sleep · his notice factor belongs to his kind and stays as it is`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.sense().noticeFactor = 1.5
        world.live(60)
        world.noise(2.5)
        world.live(120)
        assertEquals(1.5, world.sense().noticeFactor)
    }

    @Test
    fun `Sleep · a blindfold from another phase stays on, whatever he does`() {
        val here = Vec2(20.0, 25.0)
        for (state in listOf(State.Routine, State.Suspicious(here), State.Alert(here), State.Combat(here), State.Lost(here))) {
            val fates = mapOf<String, (World) -> Unit>(
                "near" to {}, "far" to { it.sense().far = true }, "taken" to { it.mind().taken = true }, "out" to { it.mind().out = true },
            )
            for ((name, fate) in fates) {
                val world = field(bed)
                world.play()
                world.mind().enter(state)
                world.sense().asleep = true
                repeat(60) {
                    fate(world)
                    world.play()
                    assertTrue(world.sense().asleep, "$state, $name: someone took it off")
                    assertTrue(world.foes[0].stance == Stance.STAND, "$state, $name: he lies down")
                }
            }
        }
    }

    @Test
    fun `Sleep · pushed a hand's breadth off his bed while far he does not walk with closed eyes`() {
        for (metres in listOf(0.05, 0.2, 0.29, 0.5)) {
            val world = hut(soldier = Vec2(55.0, 55.0))
            world.live(60)
            world.sense().far = true
            world.live(5)
            world.foes[0].pos = Vec2(bed.x + metres, bed.y)
            world.sense().far = false
            world.live(1)
            world.live(120) { assertTrue(!world.sense().asleep || world.lies(), "$metres m: he is up with closed eyes at $it") }
            assertTrue(world.lies() && world.foes[0].pos == bed)
        }
    }

    @Test
    fun `Sleep · a noise right at his bed gives him his whole look after he stands`() {
        for (draws in 0..20) {
            val world = hut(soldier = Vec2(55.0, 55.0))
            repeat(draws) { world.rng.next() }
            world.live(60)
            world.noise(0.5)
            world.live(1)
            var up = 0
            world.live(500) { if (world.mind().state is State.Suspicious && world.mind().pose != Pose.LIE) up++ }
            assertTrue(up in 239..361, "After $draws draws he looked for $up ticks")
        }
        // A blindfold is no sleep, so his time runs as always.
        val blind = field(bed)
        blind.play()
        blind.mind().enter(State.Suspicious(bed))
        blind.sense().asleep = true
        blind.play(365)
        assertEquals(State.Routine, blind.mind().state)
    }

    @Test
    fun `Sleep · a man who lies in bed cannot warn, and a blindfolded one can`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.live(60)
        assertTrue(!startTell(world, world.foes[0], Act.SHOT, 0.5), "He warns in his sleep")
        world.noise(2.0)
        world.live(20)
        assertTrue(world.lies() && !startTell(world, world.foes[0], Act.SHOT, 0.5), "He warns while he wakes")
        assertEquals(emptyList(), world.live(20).filterIsInstance<Tell>())
        world.live(10)
        assertTrue(startTell(world, world.foes[0], Act.SHOT, 0.5), "He is up and still cannot warn")

        val blind = field(bed)
        blind.play()
        blind.sense().asleep = true
        assertTrue(startTell(blind, blind.foes[0], Act.THROW, 0.5))
    }

    @Test
    fun `Sleep · nobody wakes a man who is far away`() {
        val world = hut(soldier = Vec2(55.0, 55.0))
        world.live(60)
        world.sense().far = true
        world.mind().taken = true
        world.live(20)
        assertTrue(world.sense().asleep)
    }
}

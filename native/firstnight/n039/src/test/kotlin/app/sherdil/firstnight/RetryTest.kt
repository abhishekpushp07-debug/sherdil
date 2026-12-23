package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.fingerprint
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import app.sherdil.save.forgetFingers
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RetryTest {
    /** Every device is placed at once and the attack has begun, in the way the player would reach it. */
    private fun defending(difficulty: Difficulty) = Attempt(Yard.mission, Rules.BASE, 7, Options(difficulty)).apply {
        world.soldier.pos = Yard.MARKER
        step(Input())
        addToBag(world.soldier, DEVICE, 2)
        for (spot in Yard.SPOTS) {
            world.soldier.pos = spot.at
            repeat(60) { step(Input(take = spot.id)) }
        }
        assertEquals("defend", Night.of(world).step?.id)
    }

    private fun Attempt.burn() {
        world.soldier.pos = Vec2(48.0, 48.0) // From the hut he sees no entry, so they come.
        repeat(40) { step(Input(mx = 1.0, holdFire = true)) }
        world.rng.next()
        world.foes[0].pos = Vec2(50.0, 57.0)
        repeat(1500) { step(Input(holdFire = true)) }
        assertEquals(Status.LOST, world.status)
    }

    @Test
    fun `Retry · the last step begins again exactly as it was, as often as he likes`() {
        for (difficulty in listOf(Difficulty.RANGROOT, Difficulty.JAWAN, Difficulty.COMMANDO)) {
            val attempt = defending(difficulty)
            val start = attempt.world.fingerprint()
            repeat(2) { round ->
                attempt.burn()
                assertNotEquals(start, attempt.world.fingerprint())
                attempt.retry()
                assertEquals(start, attempt.world.fingerprint(), "$difficulty, retry ${round + 1}")
                assertEquals(round + 1, attempt.run)
            }
            assertEquals(100.0, Night.of(attempt.world).hutHealth)
        }
    }

    @Test
    fun `Retry · the same controls after a retry give the same night`() {
        val attempt = defending(Difficulty.JAWAN)
        attempt.burn()
        val first = attempt.world.fingerprint()
        attempt.retry()
        attempt.burn()
        assertEquals(first, attempt.world.fingerprint())
    }

    @Test
    fun `Retry · Sherdil begins the whole operation again`() {
        val attempt = defending(Difficulty.SHERDIL)
        attempt.burn()
        attempt.retry()
        assertEquals(Yard.mission.start(7, Options(Difficulty.SHERDIL)).fingerprint(), attempt.world.fingerprint())
        assertEquals("reach", Night.of(attempt.world).step?.id)
    }

    @Test
    fun `Retry · nothing happens while he still fights`() {
        val attempt = defending(Difficulty.JAWAN)
        attempt.step(Input(mx = 1.0))
        val world = attempt.world
        attempt.retry()
        assertTrue(world === attempt.world)
        assertEquals(0, attempt.run)
    }

    @Test
    fun `Retry · a finger that was down when the post became safe does not take the radio`() {
        val attempt = Attempt(Yard.mission, Rules.BASE, 7)
        val hold = Input(take = Yard.RADIO, holdFire = true)
        with(Night.of(attempt.world)) {
            arrived = 0
            pressure = -6300
            spotStates.fill(SpotState.SPENT)
            radioAt = attempt.world.soldier.pos
        }
        attempt.step(hold)
        assertEquals("collect", Night.of(attempt.world).step?.id)
        attempt.world.soldier.hp = 0.0
        attempt.step(hold)
        attempt.retry()
        attempt.step(Input())
        assertEquals("collect", Night.of(attempt.world).step?.id)
        attempt.step(hold)
        attempt.step(Input())
        assertEquals("mark", Night.of(attempt.world).step?.id)
    }

    @Test
    fun `Retry · loading a night saved with the finger on the radio does not take it`() {
        val world = Yard.world {
            it.arrived = 0
            it.pressure = 0
            it.postHeld = true
            it.radioAt = soldier.pos
        }
        world.play(1, Input(take = Yard.RADIO))
        val loaded = world.copy()
        // Nobody touches the screen when a save opens.
        loaded.resumeAt(loaded.moment.copy(lastControls = Input()))
        loaded.controls = Input()
        loaded.play(1)
        assertEquals("collect", Night.of(loaded).step?.id)
        loaded.play(1, Input(take = Yard.RADIO))
        loaded.play(1)
        assertEquals("mark", Night.of(loaded).step?.id)
        world.play(1)
        assertEquals("mark", Night.of(world).step?.id, "Without the load the release counts")
    }

    /** Example values for fields that can be null. */
    private fun changed(now: Any?, type: Class<*>): Any = when {
        now is Boolean -> !now
        now is Int -> now + 1
        now is Double -> now + 1.0
        type.isEnum -> type.enumConstants.first { it != now }
        type == java.lang.Long::class.java -> 77L
        type == Vec2::class.java -> Vec2(3.0, 4.0)
        else -> error("Add an example ${type.simpleName} to this test")
    }

    @Test
    fun `Retry · every fact of the night is copied and fingerprinted`() {
        fun check(name: String, change: (World) -> Unit) {
            val world = Yard.world()
            val before = world.fingerprint()
            val twin = world.copy()
            change(world)
            assertNotEquals(before, world.fingerprint(), "$name is missing from the fingerprint")
            assertEquals(world.fingerprint(), world.copy().fingerprint(), "$name is missing from the copy")
            assertEquals(before, twin.fingerprint(), "$name is shared with the copy")
        }
        val fields = Night::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        val (facts, fixed) = fields.partition { !Modifier.isFinal(it.modifiers) }
        for (field in facts) check(field.name) { world -> Night.of(world).let { field.set(it, changed(field.get(it), field.type)) } }
        assertTrue(facts.size >= 12, "Only ${facts.size} facts were checked")

        val collections = mapOf<String, (Night) -> Unit>("spotStates" to { it.spotStates[1] = SpotState.SPENT }, "givenOrders" to { it.givenOrders[11] = Vec2(1.0, 1.0) })
        for ((name, change) in collections) check(name) { change(Night.of(it)) }
        val authored = setOf("mission", "seed", "cache", "reach", "plant", "defend", "collect", "mark")
        assertEquals(authored + collections.keys, fixed.map { it.name }.toSet(), "Check the new collection here too")
    }

    @Test
    fun `Retry · what happened before the checkpoint is not told twice`() {
        val attempt = Attempt(Yard.mission, Rules.BASE, seed = 7)
        attempt.world.soldier.pos = Yard.MARKER
        attempt.step(Input())
        assertTrue(NightEvent.StepDone("reach") in attempt.world.events)
        val told = attempt.world.fingerprint()
        attempt.world.status = Status.LOST
        attempt.retry()
        assertEquals(emptyList(), attempt.world.events.toList())
        assertEquals(told, attempt.world.fingerprint(), "Only the telling is gone")
    }

    @Test
    fun `Retry · a hold that ran when the minute ended begins again`() {
        val attempt = Attempt(Yard.mission, Rules.BASE, seed = 7)
        val spot = Yard.SPOTS[0]
        attempt.world.soldier.pos = spot.at
        addToBag(attempt.world.soldier, DEVICE, 2)
        Night.of(attempt.world).arrived = -1760
        val press = Input(take = spot.id, holdFire = true)
        while (attempt.view().step?.id != "defend") {
            attempt.step(press)
            assertEquals(Status.PLAYING, attempt.world.status, "The night ended before the attack")
        }
        val held = Night.of(attempt.world).heldTicks
        assertTrue(held in 1..59)
        attempt.world.status = Status.LOST
        attempt.retry()
        attempt.world.forgetFingers()
        attempt.step(press)
        assertEquals(1, Night.of(attempt.world).heldTicks)
    }

    @Test
    fun `Retry · a hidden thing found after the checkpoint is hidden again`() {
        val attempt = Attempt(chowki7(), Rules.BASE, seed = 7)
        attempt.world.soldier.pos = Vec2(112.5, 119.4)
        attempt.step(Input(holdFire = true))
        assertFalse(attempt.view().goals.cacheFound, "Standing beside it is not enough")
        attempt.step(Input(take = attempt.view().button, holdFire = true))
        assertTrue(attempt.view().goals.cacheFound)
        attempt.world.status = Status.LOST
        attempt.retry()
        assertFalse(attempt.view().goals.cacheFound)
    }
}

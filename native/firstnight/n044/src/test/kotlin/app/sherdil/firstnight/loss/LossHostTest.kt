package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.SessionInput
import app.sherdil.save.inputFrom
import app.sherdil.save.forgetFingers
import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val FIRST_DEVICE = 303L
private const val SECOND_DEVICE = 304L

/** Still at the marker in the armoury, with both in reach. */
private val BETWEEN_THE_DEVICES = Vec2(54.8, 97.0)
private val quiet = Input(holdFire = true)

/** What a phone does around a loss: it stops a retry half-way, keeps fingers down and plays for a long time. */
class LossHostTest {
    private class Memory { var full = false }

    /** Something in the world that cannot be copied while the phone is out of memory. */
    private class Frail(val memory: Memory) : Part {
        override fun copy(): Part = if (memory.full) throw OutOfMemoryError("staged") else Frail(memory)
        override fun digest(into: Digest) = into.add(0)
    }

    /** In the armoury, where his second step has just begun. He came in with this input. */
    private fun inTheArmoury(rules: Rules = Rules.BASE, arriving: Input = quiet) = Attempt(chowki7(), rules, seed = 7).apply {
        step(quiet)
        world.soldier.pos = BETWEEN_THE_DEVICES
        step(arriving)
        assertEquals("chowki7_plant", Night.of(world).step?.id)
    }

    @Test
    fun `Loss host · a retry that breaks off half-way leaves the lost night, and the next one finds the checkpoint whole`() {
        val memory = Memory()
        val attempt = inTheArmoury(Rules.BASE.with(Stage.INPUT) { it.parts.getOrPut("frail") { Frail(memory) } })
        val boundary = attempt.world.fingerprint()
        repeat(2) { round ->
            attempt.spoil()
            attempt.fall()
            val lost = attempt.world
            val told = assertNotNull(lost.loss)
            memory.full = true
            repeat(3) { assertFailsWith<OutOfMemoryError> { attempt.retry() } }
            memory.full = false
            // Still one world, the one he lost, and nothing was counted.
            assertSame(lost, attempt.world)
            assertEquals(told, attempt.world.loss)
            assertEquals(round, attempt.run)

            attempt.retry()
            val played = attempt.world
            assertNotSame(lost, played)
            assertEquals(boundary, played.fingerprint())
            // The second tap of a double tap finds him playing.
            attempt.retry()
            assertSame(played, attempt.world)
            assertEquals(round + 1, attempt.run)
        }
    }

    @Test
    fun `Loss host · after ten defeats against real foes no old night is kept alive`() {
        val attempt = Attempt(chowki7(), enemies, seed = 7)
        val player = Player()
        while (Night.of(attempt.world).step?.id != "chowki7_plant") attempt.step(player.work(attempt.world))
        val sound = BattleSound(object : Mixer {
            override fun play(events: List<Event>) = Unit
            override fun dropQueued() = Unit
            override fun fadeField() = Unit
            override fun playLoss() = Unit
        })
        val men = attempt.world.foes.size
        val reports = mutableListOf<LossReport>()

        // In a function of its own, so nothing here still points at the lost world.
        fun defeat(): WeakReference<World> {
            repeat(30) {
                attempt.step(player.hunt(attempt.world))
                sound.after(attempt.world)
            }
            if (attempt.world.status == Status.PLAYING) attempt.fall()
            sound.after(attempt.world)
            reports += assertNotNull(attempt.world.lossReport(0.0))
            return WeakReference(attempt.world).also { attempt.retry() }
        }
        val old = List(10) { defeat() }
        assertEquals(10, attempt.run)
        assertEquals(men, attempt.world.foes.size)

        var tries = 0
        while (old.count { it.get() != null } > 1 && tries++ < 50) {
            System.gc()
            Thread.sleep(10)
        }
        // The sound remembers the last lost night, so it knows it again.
        assertTrue(old.count { it.get() != null } <= 1, "Old nights are still in memory")
        assertEquals(10, reports.size)
        assertEquals(Status.PLAYING, attempt.world.status)
        sound.after(attempt.world)
    }

    /** A button, and what shows that it did its work. */
    private class Button(val name: String, val down: Input, val worked: (World) -> Boolean)

    private val buttons = listOf(
        Button("drop", quiet.copy(drop = true)) { it.soldier[Slot.LONG0] == null },
        Button("swap", quiet.copy(swap = Slot.KHUKRI)) { it.soldier.hand == Slot.KHUKRI },
        Button("roll", quiet.copy(my = -1.0, roll = true)) { it.soldier.pos != BETWEEN_THE_DEVICES },
        Button("take", quiet.copy(take = FIRST_DEVICE)) { it.lacks(FIRST_DEVICE) },
    )

    private fun World.lacks(item: Long) = items.none { it.id == item }

    /** He falls with this button down, and the finger stays where it is through the retry. */
    private fun fallHolding(button: Button) = inTheArmoury().apply {
        fall()
        step(button.down)
        retry()
    }

    private fun Attempt.hold(finger: SessionInput) = repeat(20) { step(world.inputFrom(finger, run.toLong())) }

    @Test
    fun `Loss host · a finger that stayed down through the retry does nothing, and a new press works at once`() {
        for (button in buttons) {
            val careless = fallHolding(button)
            repeat(20) { careless.step(button.down) }
            assertTrue(button.worked(careless.world), "Handed on as it is, the old ${button.name} acts by itself")

            val attempt = fallHolding(button)
            attempt.world.forgetFingers()
            attempt.hold(SessionInput(session = attempt.run - 1L, button.down))
            assertFalse(button.worked(attempt.world), "The old ${button.name} still works")
            attempt.hold(SessionInput(session = attempt.run.toLong(), button.down))
            assertTrue(button.worked(attempt.world), "The new ${button.name} does nothing after the old finger")

            val prompt = fallHolding(button)
            prompt.world.forgetFingers()
            prompt.hold(SessionInput(session = prompt.run.toLong(), button.down))
            assertTrue(button.worked(prompt.world), "The new ${button.name} does nothing on the first tick")
        }
    }

    @Test
    fun `Loss host · a button that was down when the step began does not swallow the first press after the retry`() {
        fun retried() = inTheArmoury(arriving = quiet.copy(take = SECOND_DEVICE)).apply {
            fall()
            retry()
        }
        val press = quiet.copy(take = FIRST_DEVICE)
        val careless = retried().apply { step(press) }
        assertFalse(careless.world.lacks(FIRST_DEVICE), "The checkpoint still holds the old finger, so the host must make it forget")
        val attempt = retried()
        attempt.world.forgetFingers()
        attempt.step(press)
        assertTrue(attempt.world.lacks(FIRST_DEVICE))
    }
}

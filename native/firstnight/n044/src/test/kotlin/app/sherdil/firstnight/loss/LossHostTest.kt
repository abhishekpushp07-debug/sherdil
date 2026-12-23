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

    /** A button, and what shows that it did its work. It is sent for the one tick of the press. */
    private class Button(val name: String, val touch: Input, val worked: (World) -> Boolean)

    private val drop = Button("drop", Input(drop = true)) { it.soldier[Slot.LONG0] == null }
    private val take = Button("take", Input(take = FIRST_DEVICE)) { it.lacks(FIRST_DEVICE) }
    private val buttons = listOf(
        drop,
        Button("swap", Input(swap = Slot.KHUKRI)) { it.soldier.hand == Slot.KHUKRI },
        Button("roll", Input(my = -1.0, roll = true)) { it.soldier.pos != BETWEEN_THE_DEVICES },
        take,
    )

    private fun World.lacks(item: Long) = items.none { it.id == item }

    /** The touch part of a host. Each press on a control is sent once, on the next tick, and those from before a retry never. */
    private class Glass(var attempt: Attempt) {
        private val pressed = mutableMapOf<Int, Button>()
        private var fingers = attempt.world.forgetFingers()

        fun down(finger: Int, button: Button) { pressed[finger] = button }

        /** A tap can begin and end between two ticks, so lifting the finger takes nothing back. */
        fun up(@Suppress("UNUSED_PARAMETER") finger: Int) = Unit

        /** The system took the finger away, so it never was a press. */
        fun cancel(finger: Int) { pressed -= finger }

        fun retry() {
            attempt.retry()
            begin()
        }

        fun startOver() {
            attempt = Attempt(chowki7(), Rules.BASE, seed = 7)
            begin()
        }

        private fun begin() {
            fingers = attempt.world.forgetFingers()
            pressed.clear()
        }

        fun play(ticks: Int) = repeat(ticks) {
            val touch = pressed.values.fold(Input()) { all, button ->
                val one = button.touch
                Input(
                    mx = all.mx + one.mx, my = all.my + one.my, drop = all.drop || one.drop, roll = all.roll || one.roll,
                    swap = all.swap ?: one.swap, take = all.take ?: one.take,
                )
            }
            pressed.clear()
            attempt.step(fingers.input(touch))
        }
    }

    /** He falls, finger 1 goes down on this button, and it stays where it is through the retry. */
    private fun fallHolding(button: Button) = inTheArmoury().let { attempt ->
        val glass = Glass(attempt)
        attempt.fall()
        glass.down(1, button)
        glass.retry()
        attempt to glass
    }

    @Test
    fun `Loss host · a finger that stayed down through the retry does nothing until it is lifted and pressed again`() {
        for (button in buttons) {
            val careless = inTheArmoury().apply { fall(); step(button.touch); retry() }
            repeat(20) { careless.step(button.touch.copy(holdFire = true)) }
            assertTrue(button.worked(careless.world), "Handed on as it is, the old ${button.name} acts by itself")

            val (attempt, glass) = fallHolding(button)
            glass.play(20)
            assertFalse(button.worked(attempt.world), "The old ${button.name} still works")
            glass.up(1)
            glass.play(20)
            assertFalse(button.worked(attempt.world), "The ${button.name} works when the old finger is lifted")
            glass.down(1, button)
            glass.play(20)
            assertTrue(button.worked(attempt.world), "The new ${button.name} does nothing after the old finger")

            val (prompt, other) = fallHolding(button)
            other.up(1)
            other.down(1, button)
            other.play(20)
            assertTrue(button.worked(prompt.world), "The new ${button.name} does nothing on the first tick")
        }
    }

    @Test
    fun `Loss host · one press on drop after the retry throws away one thing, however long it lasts`() {
        val (attempt, glass) = fallHolding(drop)
        val before = attempt.world.items.size
        glass.play(20)
        glass.up(1)
        glass.down(1, drop)
        glass.play(60)
        assertEquals(before + 1, attempt.world.items.size)
    }

    @Test
    fun `Loss host · a finger that stayed down while he starts over does nothing in the new night`() {
        val glass = Glass(inTheArmoury())
        glass.attempt.fall()
        glass.down(1, drop)
        glass.startOver()
        glass.play(20)
        assertFalse(drop.worked(glass.attempt.world))
        glass.up(1)
        glass.down(1, drop)
        glass.play(20)
        assertTrue(drop.worked(glass.attempt.world))
    }

    @Test
    fun `Loss host · of an old and a new finger only the new one counts`() {
        val (attempt, glass) = fallHolding(drop)
        glass.down(2, take)
        glass.play(20)
        assertTrue(take.worked(attempt.world))
        assertFalse(drop.worked(attempt.world), "The old finger threw his rifle away")
        glass.up(1)
        glass.play(20)
        assertFalse(drop.worked(attempt.world))
    }

    @Test
    fun `Loss host · a tap that begins and ends between two ticks still counts, and only once`() {
        val (attempt, glass) = fallHolding(take)
        val before = attempt.world.items.size
        glass.up(1)
        glass.down(1, drop)
        glass.up(1)
        glass.play(20)
        assertTrue(drop.worked(attempt.world))
        assertEquals(before + 1, attempt.world.items.size)
    }

    @Test
    fun `Loss host · a finger the system takes away leaves no press behind`() {
        val (attempt, glass) = fallHolding(take)
        glass.cancel(1)
        glass.play(5)
        assertFalse(take.worked(attempt.world))
        glass.down(1, take)
        glass.cancel(1)
        glass.play(5)
        assertFalse(take.worked(attempt.world), "It was taken away before the tick")
        glass.down(1, take)
        glass.play(20)
        assertTrue(take.worked(attempt.world))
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

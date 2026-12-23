package app.sherdil.firstnight

import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.addToBag
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.packCapacity
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The later steps on the real map. There are no enemies unless a case needs them. */
class LastStepsTest {
    private val attempt = Attempt(chowki7(), Rules.BASE, seed = 3).apply { world.foes.clear() }
    private val world get() = attempt.world
    private val night get() = Night.of(world)

    private fun hold(id: Long?, ticks: Int) = repeat(ticks) { attempt.step(Input(take = id, holdFire = true)) }

    private fun walk(to: Vec2) {
        for (tick in 1..300) {
            val way = to - world.soldier.pos
            if (way.length < 0.1) return
            attempt.step(Input(mx = way.x / way.length, my = way.y / way.length, holdFire = true))
        }
        error("He never reached $to")
    }

    @Test
    fun `Late · after the minute the attack begins once and both spots can still be filled`() {
        night.arrived = 0
        var flares = 0
        repeat(1900) {
            attempt.step(Input(holdFire = true))
            if (NightEvent.FlareUp in world.events) flares++
        }
        assertEquals("chowki7_defend", night.step?.id)
        assertNull(attempt.view().button, "He carries nothing to place")
        addToBag(world.soldier, DEVICE, 2)
        for (spot in night.plant.spots) {
            world.soldier.pos = spot.at
            val button = attempt.view().button
            assertEquals(spot.id, button)
            repeat(60) {
                attempt.step(Input(take = button, holdFire = true))
                if (NightEvent.FlareUp in world.events) flares++
            }
        }
        assertEquals(1, flares, "Placing late does not start a second attack")
        assertEquals("chowki7_defend", night.step?.id, "A late placement does not end the defence")
        assertTrue(night.ready)
    }

    @Test
    fun `Radio · the scout's radio is his even with a full bag`() {
        val at = Vec2(76.0, 107.0)
        with(night) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioAt = at
        }
        val soldier = world.soldier
        soldier.pos = at
        while (soldier.carriedWeight < packCapacity(soldier.pack)) addToBag(soldier, "bandage", 1)
        val bag = soldier.bag.map { it.itemId to it.count }
        world.items += Item(999, "smoke", Vec2(76.0, 108.0), 1)
        hold(999, 1)
        assertTrue(world.events.any { it is Event.PackRefused }, "The bag is full")
        hold(null, 1)
        val button = attempt.view().button
        assertEquals(ChowkiId.RADIO, button)
        hold(button, 1)
        hold(null, 1)
        assertTrue(night.radioHeld)
        assertEquals("chowki7_mark", night.step?.id)
        assertEquals(bag, soldier.bag.map { it.itemId to it.count }, "It has its own place")
        assertFalse(world.events.any { it is Event.PackRefused })
    }

    @Test
    fun `Fire · from the room below nothing happens, and from the roof the night is won`() {
        with(night) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioHeld = true
        }
        world.soldier.pos = Vec2(81.8, 91.0)
        walk(Vec2(81.8, 95.0))
        walk(night.mark.at)
        assertEquals(Floor.ROOM, night.floor)
        assertNull(attempt.view().button)
        hold(ChowkiId.FIRE, 200)
        assertFalse(night.lit)
        assertEquals(STAIR_FOOT, attempt.view().target)

        world.soldier.pos = STAIR_FOOT
        walk(LANDING)
        walk(Vec2(85.5, 98.0))
        walk(night.mark.at)
        assertEquals(Floor.ROOF, night.floor)
        val button = attempt.view().button
        assertEquals(ChowkiId.FIRE, button)
        hold(button, 89)
        assertEquals(Status.PLAYING, world.status)
        hold(button, 1)
        assertEquals(Status.WON, world.status)
    }
}

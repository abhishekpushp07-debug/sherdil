package app.sherdil.game.night

import app.sherdil.firstnight.*
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import app.sherdil.rules.script
import app.sherdil.rules.World
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

/** N040.29. Compare the N041 shelf kick run against the actual app rules.
 * Feed inputs only. There are no checkpoint restores, teleports or free items. */
class ChowkiPilotTest {
    private val mission = chowki7().withArmouryDoor()
    private val objectives = mission.steps.map { it.id }
    private val seed = 1L

    private fun rules(stair: Boolean) = NIGHT_RULES.withArmouryDoor().let {
        if (stair) it.withSignalStair() else it
    }

    private fun controls(attempt: Attempt) = iterator {
        val outside = Player(attempt)
        clearYard(outside)
        go(outside, Vec2(54.3, 91.2))
        repeat(30) {
            if (attempt.world.cover.any { it.id == ARMOURY_DOOR }) yield(Input(my = 1.0, stance = Stance.STAND))
        }
        // Rebuild the pilot's path grid now that the door has opened.
        val me = Player(attempt)
        equip(me)
        place(me)
        secondRifle(me)
        hold(me, listOf(Vec2(84.0, 114.3), Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
        finish(me)
    }

    private data class Foot(val pos: Vec2, val base: Double, val raised: Double, val surface: Surface)

    private fun contact(world: World): Foot {
        val player = world.soldier
        return Foot(player.pos, world.terrain.height(player.pos), player.raised, world.terrain.surface(player.pos))
    }

    private data class Run(val log: InputLog, val feet: List<Foot>)

    private fun win(stair: Boolean): Run {
        val attempt = Attempt(mission, rules(stair), seed)
        val world = attempt.world
        val log = InputLog(requireNotNull(world.scenarioId), seed)
        val inputs = controls(attempt)
        val steps = mutableListOf<String>()
        val feet = mutableListOf<Foot>()
        var doors = 0
        while (world.status == Status.PLAYING && world.tick < 15 * 60 * TICKS_PER_SECOND) {
            val input = if (inputs.hasNext()) inputs.next() else Input()
            log.record(world, input)
            attempt.step(input)
            feet.add(contact(world))
            for (event in world.events) when (event) {
                is DoorOpened -> if (event.door == ARMOURY_DOOR && event.kicked) doors++
                is NightEvent.StepDone -> steps.add(event.step)
            }
        }
        println("stair=$stair seed=$seed ticks=${world.tick} status=${world.status} steps=$steps")
        assertEquals(Status.WON, world.status)
        assertEquals(0, attempt.run)
        assertEquals(1, doors)
        assertEquals(5, objectives.size)
        assertEquals(objectives, steps)
        val repeat = mission.replay(log, rules(stair))
        assertEquals(Status.WON, repeat.status)
        assertEquals(world.fingerprint(), repeat.fingerprint())
        assertEquals(Floor.ROOF, Night.of(repeat).floor)
        val data = log.entries.joinToString("\n").toByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }
        println("stair=$stair digest=$digest")
        if (!stair) {
            assertEquals(8894L, log.end)
            assertEquals("8af8fef19937f8c742f12ba1d65546372144cb2616195cc4fcc6befc58bc943c", digest)
        }
        return Run(log, feet)
    }

    @Test fun retainTheWinningControlsUntilTheFirstPhysicalStairContact() {
        val old = win(false)
        val attempt = Attempt(mission, rules(true), seed)
        val world = attempt.world
        val replay = script(*old.log.entries.toTypedArray())
        val reached = mutableListOf<String>()
        for (expected in old.feet) {
            assertEquals(Status.PLAYING, world.status)
            attempt.step(replay(world))
            val man = world.soldier
            world.events.filterIsInstance<NightEvent.StepDone>().mapTo(reached) { it.step }
            if (expected != contact(world)) {
                println("First changed contact at ${world.tick} before=$expected after=${contact(world)}")
                assertEquals(8762L, world.tick)
                assertEquals(objectives.take(4), reached)
                // The legacy diagonal cut through the south rail before reaching the foot.
                assertTrue(expected.pos.x in 87.0..88.1 && expected.pos.y < STAIR_FOOT.y + .76)
                assertTrue(man.bumped && man.pos.y >= STAIR_FOOT.y + .76)
                assertEquals("The lateral component must survive", expected.pos.x, man.pos.x, 1e-7)
                assertEquals(0.0, man.raised, 0.0)
                break
            }
        }
        assertTrue("No physical stair contact", world.tick < old.log.end)
        val updated = win(true)
        val flight = updated.feet.dropWhile { it.raised == 0.0 }.takeWhile { it.raised < 3.0 }
        assertTrue("Climb must take time", flight.size >= 59)
        assertTrue(flight.all { it.pos.x in 87.0..88.2 && it.pos.y in 97.84..98.26 })
        assertTrue(flight.zipWithNext().all { (a, b) -> b.raised > a.raised && b.raised - a.raised <= .05001 })
    }
}

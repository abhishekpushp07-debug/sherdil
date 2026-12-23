package app.sherdil.firstnight.pacing

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Shelf
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.DropPack
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Options
import app.sherdil.rules.Slot
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private val quiet = Input(holdFire = true)

private fun Item.told() = "$id $itemId x$count at $pos ${gun?.serial} ${gun?.rounds}"

/** Everything he could use: what lies in the night, line by line, and what he carries. */
private fun supplies(world: World) = world.items.map { it.told() } + with(world.soldier) {
    Slot.entries.map { slot -> "$slot ${this[slot]?.weapon} ${this[slot]?.serial} ${this[slot]?.rounds}" } +
        Calibre.entries.map { "$it ${ammo[it]}" } + bag.map { "${it.itemId} x${it.count}" } + "pack $pack $vest $helmet"
}

/** He throws away what he can and falls. */
private fun Attempt.wasteAndFall() {
    for (waste in listOf(quiet.copy(drop = true), quiet.copy(dropPack = DropPack("ammo_5.56_ball", 9)), quiet.copy(dropPack = DropPack("bandage", 1)))) {
        step(waste)
        step(quiet)
    }
    world.items.removeFirstOrNull()
    applyHit(world, Hit(world.soldier.id, 1000.0, Cause.BLAST, world.soldier.pos, by = null))
    step(quiet)
    assertEquals(Status.LOST, world.status)
}

class SuppliesTest {
    @Test
    fun `Supplies · a retry gives him in every step what he had and what lay there when the step began, twice`() {
        val shelf = Shelf(FirstNight.attempt(seed = 1, Options()))
        val attempt = shelf.attempt
        val stocks = mutableListOf<List<String>>()
        while (shelf.playing) {
            if (FirstNight.stepOf(attempt.world) > stocks.size) {
                stocks += supplies(attempt.world)
                repeat(2) {
                    attempt.wasteAndFall()
                    assertNotEquals(stocks.last(), supplies(attempt.world))
                    attempt.retry()
                    assertEquals(stocks.last(), supplies(attempt.world), "Step ${stocks.size}")
                }
            }
            shelf.step()
        }
        assertEquals(Status.WON, attempt.world.status)
        assertEquals(FirstNight.mission.steps.size, stocks.size)
        assertEquals(stocks.size, stocks.distinct().size, "He used and found nothing between two steps")

        // The whole night is behind him, and a new one begins with everything in its place.
        assertEquals(stocks.first(), supplies(attempt.startOver().world))
    }

    @Test
    fun `Supplies · on every level and with any luck the same things lie at the same places under the same ids`() {
        val authored = FirstNight.mission.scenario.items.map { listOf(it.id, it.itemId, it.pos, it.count) }
        assertTrue(authored.isNotEmpty())
        for (level in Difficulty.entries) for (seed in 1L..3L) {
            val attempt = FirstNight.attempt(seed, Options(level))
            val first = supplies(attempt.world)
            fun lying(world: World) = world.items.map { listOf(it.id, it.itemId, it.pos, it.count) }
            assertEquals(authored, lying(attempt.world), "Seed $seed on $level")
            repeat(2) {
                attempt.wasteAndFall()
                assertEquals(first, supplies(attempt.startOver().world), "Seed $seed on $level")
                attempt.retry()
            }
        }
    }
}

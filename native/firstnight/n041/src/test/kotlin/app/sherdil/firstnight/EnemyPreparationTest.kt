package app.sherdil.firstnight

import app.sherdil.firstnight.loss.loss
import app.sherdil.rules.Cause
import app.sherdil.rules.Hit
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.applyHit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The preparation with the game's own enemy. The two guards are out of the way. */
class EnemyPreparationTest {
    private fun prepared(hitAt: (Long) -> Boolean = { false }, damage: Double = 5.0): Played {
        lateinit var played: Played
        played = Played(3, NIGHT_RULES.with(Stage.DAMAGE) { world ->
            val expiry = played.night.arrived?.plus(1800)
            if (expiry != null && hitAt(world.tick - expiry)) applyHit(world, Hit(world.soldier.id, damage, Cause.BULLET, Vec2(79.0, 130.0), by = 103))
        })
        played.world.foes.filter { it.id in 101L..102L }.forEach { it.hp = 0.0 }
        return played.prepared()
    }

    private val Played.expiry get() = checkNotNull(night.arrived) + 1800

    @Test
    fun `Enemy · a hold that ends just before, on or after the timeout places one device and starts one attack`() {
        for (shift in -1L..1L) {
            val played = prepared()
            played.waitUntil(played.expiry + shift - 59)
            played.hold(1, 60)
            assertEquals(listOf(played.expiry + shift), played.ticksOf(NightEvent.DevicePlaced(1)))
            played.waitUntil(played.expiry + 5)
            assertEquals(played.expiry, played.night.pressure)
            assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), played.night.spots)
        }
    }

    /** The last of the two devices goes down a tick before the minute is over, on that tick and one after it, and he plays on for the whole defence. */
    @Test
    fun `Enemy · around the end of the minute the attack begins once, and each of its men comes once`() {
        val men = (chowki7().steps[2] as Step.Defend).probes.flatMap { probe -> probe.men.map { it.id } }.sorted()
        for (last in 1799L..1801L) {
            // He is healed, and nobody lives long enough to burn the hut, so the whole attack comes.
            val came = mutableMapOf<Long, Long>()
            val played = Played(3, NIGHT_RULES.with(Stage.DAMAGE) { world ->
                world.soldier.hp = 10_000.0
                for (man in world.foes.filter { it.id in men && world.tick - came.getOrPut(it.id) { world.tick } == 300L }) man.hp = 0.0
            })
            played.world.foes.filter { it.id in 101L..102L }.forEach { it.hp = 0.0 }
            played.prepared()
            val arrived = checkNotNull(played.night.arrived)
            played.hold(ChowkiId.WEST_SPOT, 60)
            played.toEastSpot()
            played.waitUntil(arrived + last - 59)
            played.hold(ChowkiId.EAST_SPOT, 60)
            val began = arrived + minOf(last, 1800)
            assertEquals(began, played.night.pressure)
            while (played.world.tick < began + 6301) {
                played.step()
                assertEquals(Status.PLAYING, played.world.status, "Tick ${played.world.tick}, ${played.world.loss?.primary}")
            }
            assertEquals(listOf(began), played.ticksOf(NightEvent.FlareUp), "Placed at $last")
            assertEquals(listOf(began), played.ticksOf(NightEvent.StepDone("chowki7_plant")), "Placed at $last")
            assertEquals(listOf(began + 6300), played.ticksOf(NightEvent.StepDone("chowki7_defend")), "Placed at $last")
            assertEquals(men, played.log.mapNotNull { (_, event) -> (event as? NightEvent.Entered)?.foe }.sorted(), "Placed at $last")
        }
    }

    @Test
    fun `Enemy · a hit on the timeout tick starts the hold again and nothing else`() {
        val played = prepared(hitAt = { it == 0L })
        played.waitUntil(played.expiry - 30)
        played.hold(1, 90)
        assertEquals(played.expiry, played.night.pressure)
        assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY), played.night.spots)
        played.hold(1, 1)
        assertEquals(SpotState.ARMED, played.night.spots[0])
    }

    @Test
    fun `Enemy · a death on the timeout tick is a loss before the attack`() {
        val played = prepared(hitAt = { it == 0L }, damage = 1000.0)
        played.waitUntil(played.expiry + 1)
        assertEquals(Status.LOST, played.world.status)
        assertNull(played.night.pressure)
        assertEquals(listOf(Word.PLANT), played.attempt.view().lines(), "The last frame does not speak of the defence")
        played.attempt.retry()
        assertEquals("chowki7_plant", played.night.step?.id)
        assertEquals(100.0, played.man.hp)
    }

    @Test
    fun `Enemy · a retry in the overlap keeps the filled spot, the device and one attack`() {
        val played = prepared(hitAt = { it == 300L }, damage = 1000.0)
        played.hold(1, 60)
        played.waitUntil(played.expiry + 301)
        assertEquals(Status.LOST, played.world.status)
        played.attempt.retry()
        assertEquals(played.expiry, played.night.pressure)
        assertEquals(played.expiry + 1, played.world.tick)
        assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), played.night.spots)
        assertEquals(1, played.man.devices)
    }
}

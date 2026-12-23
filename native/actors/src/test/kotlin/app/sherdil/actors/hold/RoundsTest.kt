package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.corners
import app.sherdil.actors.hold.tools.lidBlocks
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.LMG
import app.sherdil.rules.Weapon.SHOTGUN
import app.sherdil.rules.Weapon.SNIPER
import app.sherdil.rules.Weapon.UBGL
import app.sherdil.rules.reloadTicks
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Shells, cartridges and belts. Ticks count completed ticks, and tick 1 carries the request. */
class RoundsTest {
    private fun film(weapon: Weapon, rounds: Int, reserve: Int, ticks: Int, input: (Int) -> Input = { Input(reload = it == 1) }) =
        Film(alone().also { it.arm(weapon) }, ticks, pouch = pouchFrom(weapon), input = input, before = {
            it.soldier.gun!!.rounds = rounds
            it.soldier.ammo.take(weapon.calibre!!, it.soldier.ammo[weapon.calibre!!] - reserve)
        })

    private fun feed(weapon: Weapon) = SOCKETS.getValue(weapon).feed!!
    private fun support(weapon: Weapon) = SOCKETS.getValue(weapon).support!!.at

    /** The ticks on which a round is seen that was not there a tick before. */
    private fun Film.appear() = ticks.filter { this[it].box != null && this[it - 1].box == null }

    @Test
    fun `Shell · each one comes from the pouch and reaches the port on the tick of its round`() {
        val film = film(SHOTGUN, rounds = 0, reserve = 2, ticks = 60)
        val seats = film.ticks.filter { film[it].box?.let { shell -> gap(shell.at, feed(SHOTGUN)) < 1e-9 } == true }
        assertEquals(listOf(17, 34), seats)
        assertEquals(2, film.appear().size, "One shell for each round")
        for (tick in film.appear()) assertTrue(gap(film[tick].left.at, pouchFrom(SHOTGUN)) < 0.03, "It appears at tick $tick away from the pouch")
        assertTrue((35..60).all { film[it].box == null })
        assertEquals(support(SHOTGUN), film[60].left.at)
    }

    @Test
    fun `Cartridge · the bolt is open for each one and closes over it on the tick of its round`() {
        val film = film(SNIPER, rounds = 0, reserve = 2, ticks = 90)
        assertEquals(2, film.appear().size, "One cartridge for each cycle")
        val closed = film.ticks.filter { film[it].bolt == 0.0 && film[it - 1].bolt > 0.0 }
        assertEquals(listOf(27, 54), closed)
        for (tick in film.ticks) for (frame in film.during(tick)) {
            val round = frame.box ?: continue
            if (gap(round.at, feed(SNIPER)) < 0.03) assertTrue(frame.bolt > 0.0, "It goes into a closed action on tick $tick")
        }
        for (tick in closed) {
            assertNull(film[tick].box, "The bolt is over it")
            assertNotNull(film[tick - 1].box, "It lies in the action until the bolt is over it")
        }
        // The hand is on the knob whenever the bolt moves.
        for (tick in film.ticks) if (film[tick].bolt != film[tick - 1].bolt) {
            val knob = SOCKETS.getValue(SNIPER).bolt!! + Vec3(0.0, 0.0, BOLT_TRAVEL * film[tick].bolt)
            assertTrue(gap(film[tick].right, knob) < 0.02, "The bolt moves by itself on tick $tick")
        }
        assertEquals(Vec3.ZERO, film[90].right)
        assertEquals(support(SNIPER), film[90].left.at)
    }

    @Test
    fun `Belt · the new one goes in once, under an open cover that closes on the tick of the rounds`() {
        for (left in listOf(0, 40)) {
            val film = film(LMG, rounds = left, reserve = 100, ticks = 200)
            fun fresh(tick: Int) = film[tick].box?.fresh == true
            val laid = film.ticks.filter { fresh(it) && gap(film[it].box!!.at, feed(LMG)) < 1e-9 && !(fresh(it - 1) && gap(film[it - 1].box!!.at, feed(LMG)) < 1e-9) }
            assertEquals(1, laid.size, "$laid with $left rounds")
            assertTrue(film[laid[0]].lid == 1.0)
            assertEquals(180, reloadTicks(LMG))
            assertTrue(film[179].lid > 0.02, "The cover is still open a tick before")
            assertEquals(0.0, film[180].lid)
            for (tick in film.ticks) film[tick].box?.let { belt ->
                if (tick < 180 && belt.at != feed(LMG)) assertTrue(film[tick].lid == 1.0, "A belt goes through the closed cover on tick $tick")
            }
            assertEquals(left > 0, film[1..90].all { it.box != null }, "What is left of the old belt stays in until the middle")
            assertEquals(support(LMG), film[200].left.at)
        }
    }

    @Test
    fun `Belt · the cover hangs on the receiver at every angle and lies shut on the belt`() {
        val gun = Frame(Vec3.ZERO)
        // The drawn receiver ends 22 cm ahead of the grip, and its top is 2 cm above the bore.
        val top = SOCKETS.getValue(LMG).muzzle.y + 0.02
        val front = -0.22
        for (open in (0..20).map { it / 20.0 }) {
            val corners = lidBlocks(gun, open).flatMap { it.corners() }
            val edge = corners.minOf { hypot(it.y - top, it.z - front) }
            assertTrue(edge < 0.001, "Open by $open, the hinge is $edge m away from the receiver")
            assertTrue(corners.none { it.y < top - 0.001 && it.z > front + 0.001 }, "Open by $open, it goes into the receiver")
        }
        // A belt is 15 mm thick.
        val under = lidBlocks(gun, 0.0).first().corners().minOf { it.y }
        assertEquals(feed(LMG).y + 0.0075, under, 0.001, "The shut cover does not lie on the belt")
    }

    private operator fun Film.get(range: IntRange) = range.map { this[it] }

    @Test
    fun `Belt · a cover that was open when he gave up does not close by itself`() {
        for (cut in listOf(40, 60, 90)) {
            val film = film(LMG, rounds = 40, reserve = 100, ticks = cut + 12) { if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1) }
            val lid = film[cut - 1].lid
            assertTrue(lid > 0.0)
            assertTrue((cut..cut + 10).all { film[it].lid == lid }, "Given up on $cut")
            assertEquals(support(LMG), film[cut + 8].left.at)
        }
    }

    @Test
    fun `Rounds · no hand jumps, whenever he stops`() {
        for (weapon in listOf(SHOTGUN, SNIPER, UBGL, LMG)) {
            val rounds = if (weapon.magazine == 1) 0 else 1
            for (cut in listOf(null) + (2..minOf(100, reloadTicks(weapon) * 2)).toList()) {
                val film = film(weapon, rounds, reserve = minOf(3, weapon.magazine), ticks = (cut ?: (reloadTicks(weapon) * 3)) + 10) {
                    if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1)
                }
                val (fastest, on) = film.fastest()
                assertTrue(fastest < PALM_LIMIT, "$weapon stopped on $cut: a palm goes $fastest m on tick $on")
            }
        }
    }

    /** One man in front of him, no reload of its own, and one press for it. */
    private fun interrupted(weapon: Weapon): List<Pair<Event.Shot?, Handling>> {
        val world = duel(Options(autoReload = false)).also { it.arm(weapon, 0) }
        world.foes[0].pos = Vec2(world.soldier.pos.x, world.soldier.pos.y - 8)
        val recent = Recent(world.soldier.id)
        return (1..120).map { tick ->
            Rules.BASE.step(world, Input(reload = tick == 1))
            recent.observe(world)
            world.events.filterIsInstance<Event.Shot>().firstOrNull { it.who == world.soldier.id } to assertNotNull(recent.hands(pouchFrom(weapon)))
        }.also { assertTrue(world.soldier.action !is Action.Reload && world.soldier.gun!!.rounds == 0) }
    }

    @Test
    fun `Interrupted · the first shell is fired at once, the hand is back in a tenth of a second and no other shell comes`() {
        for (weapon in listOf(SHOTGUN, SNIPER)) {
            val film = interrupted(weapon)
            val shot = film.indexOfFirst { it.first != null }
            assertTrue(shot >= reloadTicks(weapon) - 1, "$weapon fires before the round is in")
            assertEquals(1, film.count { it.first != null }, "$weapon")
            assertEquals(Vec3.ZERO, film[shot].second.right, "$weapon fires with his hand off the grip")
            assertEquals(0.0, film[shot].second.bolt, "$weapon fires with an open bolt")
            assertTrue((shot + 3 until film.size).all { gap(film[it].second.left.at, support(weapon)) < 1e-9 }, "$weapon is not held again after three ticks")
            // The sniper may have the next cartridge in his hand by then. It goes home with the hand, and none comes after it.
            val shown = if (weapon == SHOTGUN) 1 else 3
            assertTrue((shot + shown until film.size).all { film[it].second.box == null }, "$weapon shows another round")
            val fastest = film.zipWithNext().maxOf { (a, b) -> maxOf(gap(a.second.left.at, b.second.left.at), gap(a.second.right, b.second.right)) }
            assertTrue(fastest < PALM_LIMIT, "$weapon: a palm goes $fastest m in a tick")
        }
    }
}

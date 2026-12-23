package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.corners
import app.sherdil.actors.hold.tools.lidBlocks
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Action
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.LMG
import app.sherdil.rules.Weapon.SHOTGUN
import app.sherdil.rules.Weapon.SNIPER
import app.sherdil.rules.Weapon.UBGL
import app.sherdil.rules.Zone
import app.sherdil.rules.guard
import app.sherdil.rules.reloadTicks
import app.sherdil.rules.scenarios.range
import kotlin.math.hypot
import app.sherdil.rules.DT
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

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
            // On the first tick of the last stage the bolt has not moved yet, and he has let the cartridge go.
            val open = (tick downTo 1).first { film[it].bolt == 1.0 } - 1
            assertTrue(gap(film[open].box!!.at, feed(SNIPER)) < 0.002, "It is ${gap(film[open].box!!.at, feed(SNIPER))} m over the action when the bolt starts to close")
            assertTrue(gap(film[open].left.at, feed(SNIPER) + partGrip(SNIPER)) < 0.002, "He lets it go above the action")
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
            val old = film.ticks.filter { film[it].box?.fresh == false }.maxOfOrNull { gap(film[it].box!!.at, feed(LMG)) } ?: 0.0
            assertEquals(left > 0, old > 0.15, "The old belt with $left rounds comes $old m out")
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

    private fun givenUp(cut: Int, after: Int) =
        film(LMG, rounds = 40, reserve = 100, ticks = cut + after) { Input(reload = it == 1, roll = it == cut, mx = if (it == cut) 1.0 else 0.0) }

    @Test
    fun `Belt · when he gives up, his hand shuts the cover before the gun can be steady again`() {
        val settle = ceil(LMG.settle / DT).toInt()
        for (cut in 2..91) {
            val film = givenUp(cut, after = settle)
            assertEquals(0.0, film[cut + settle].lid, "Given up on $cut")
            assertTrue(gap(film[cut + settle].left.at, support(LMG)) < 1e-9, "Given up on $cut")
            for (tick in cut..cut + settle) {
                val (was, now) = film[tick - 1] to film[tick]
                assertTrue(abs(now.lid - was.lid) < 0.3, "Given up on $cut, the cover jumps by ${now.lid - was.lid} on tick $tick")
                if (now.lid != was.lid) assertTrue(gap(now.left.at, lidHinge(feed(LMG), now.lid) * LID_END) < 0.05, "Given up on $cut, the cover moves by itself on tick $tick")
            }
        }
    }

    @Test
    fun `Belt · he can begin again and give up again while the cover is closing`() {
        for (again in 41..60) for (cut in again + 1..again + 30 step 3) {
            // A roll cannot start on every tick, so a swap ends the second try.
            val film = film(LMG, rounds = 40, reserve = 100, ticks = cut + 20) { Input(reload = it == 1 || it >= again, roll = it == 40, mx = if (it == 40) 1.0 else 0.0, holdFire = true) }
            for (tick in film.ticks) assertTrue(abs(film[tick].lid - film[tick - 1].lid) < 0.3, "Again on $again: the cover jumps on tick $tick")
            assertTrue(film.fastest().first < PALM_LIMIT, "Again on $again: ${film.fastest()}")
        }
    }

    /** The receiver and the fore-end as the look tool draws them, up to 22 and 40 cm ahead of the grip. */
    private fun insideLmg(at: Vec3): Boolean {
        val bore = SOCKETS.getValue(LMG).muzzle.y
        val receiver = abs(at.x) < 0.02 && at.y in bore - 0.04..bore + 0.02 && at.z in -0.22..0.05
        val wood = abs(at.x) < 0.021 && at.y in 0.0275..0.0725 && at.z in -0.395..-0.22
        val barrel = abs(at.x) < 0.009 && abs(at.y - bore) < 0.009 && at.z < -0.22
        return receiver || wood || barrel
    }

    @Test
    fun `Belt · his hand goes round the gun, never through it`() {
        for (film in listOf(film(LMG, 0, 100, 200), film(LMG, 40, 100, 200)) + (2..91).map { givenUp(it, after = 18) }) {
            assertEquals(support(LMG), film[0].left.at, "He begins with his hand on the gun")
            for (tick in film.ticks) for (frame in film.during(tick)) {
                val at = frame.left.at
                // The palm rests a little inside the wood it holds.
                if (gap(at, support(LMG)) > 0.03) assertTrue(!insideLmg(at), "On tick $tick of ${film.ticks.last} the palm is in the gun at $at")
            }
        }
    }

    /** By tick 91, the last on which the rules let him give up, the hand has closed on the old belt. */
    @Test
    fun `Belt · the old one stays in the tray when he gives up`() {
        for (cut in 85..91) {
            val film = givenUp(cut, after = 18)
            for (tick in cut..cut + 18) for (frame in film.during(tick)) {
                assertTrue(gap(frame.box!!.at, feed(LMG)) < 1e-9, "Given up on $cut, the belt is ${gap(frame.box.at, feed(LMG))} m out on tick $tick")
            }
        }
    }

    @Test
    fun `Belt · an open cover is shut when he fires`() {
        val world = duel(Options(autoReload = false)).also { it.arm(LMG, 40) }
        world.soldier.ammo.add(LMG.calibre!!, 100)
        val recent = Recent(world.soldier.id)
        var open = false
        var lid = 0.0
        repeat(200) {
            val tick = it + 1
            Rules.BASE.step(world, Input(reload = tick == 1, roll = tick == 60, mx = if (tick == 60) 1.0 else 0.0, holdFire = tick <= 60))
            recent.observe(world)
            val was = lid
            lid = recent.hands(pouchFrom(LMG))!!.lid
            open = open || lid == 1.0
            if (world.events.any { event -> event is Event.Shot && event.who == world.soldier.id }) {
                assertTrue(open, "He fired before he opened the cover")
                assertTrue(was == 0.0 && lid == 0.0, "He fires on tick $tick with the cover up")
                return
            }
        }
        fail("He never fired")
    }

    /** Blind fire waits for no steady gun. He puts his spare rounds down in the middle of a reload, and fires a tick later. */
    @Test
    fun `Belt · an open cover is also shut when he fires blind at once`() {
        for (cut in 60..88 step 4) {
            val world = range().copy(soldier = Vec2(28.0, 108.2), foes = range().foes.take(1)).world(seed = 7, Options(autoReload = false))
            world.arm(LMG, 40)
            world.foes[0].hp = 1e9
            world.soldier.hp = 1e9
            val spare = world.soldier.ammo[LMG.calibre!!]
            val behind = Input(aad = true, blind = true, holdFire = true)
            world.stepUntil(behind) { soldier.guard == Guard.DUCKED }
            var shot: Int? = null
            val film = Film(world, cut + 10, pouch = pouchFrom(LMG)) {
                // These are the events of the tick before.
                if (shot == null && it > cut && world.events.any { event -> event is Event.Shot && event.who == world.soldier.id }) shot = it - 1
                behind.copy(reload = it == 1, holdFire = it < cut, dropPack = if (it == cut) DropPack("ammo_7.62_ball", spare) else null)
            }
            assertEquals(cut + 1, shot, "Rounds put down on $cut")
            assertTrue(film[cut].lid > 0.9, "Rounds put down on $cut: the cover was only ${film[cut].lid} open")
            for (tick in cut + 1..cut + 10) assertEquals(0.0, film[tick].lid, "Rounds put down on $cut, tick $tick")
        }
    }

    @Test
    fun `Interrupted · a round in his hand goes back to the pouch and never along the gun`() {
        for (weapon in listOf(SHOTGUN, SNIPER)) for (cut in 2..reloadTicks(weapon) * 2) {
            val film = film(weapon, rounds = 1, reserve = 3, ticks = cut + 12) { Input(reload = it == 1, roll = it == cut, mx = if (it == cut) 1.0 else 0.0) }
            for (tick in cut..cut + 12) {
                val now = film[tick].box
                if (now != null) assertTrue(now.at.z > feed(weapon).z - 0.05, "$weapon stopped on $cut: the round goes along the fore-end on tick $tick")
                val was = film[tick - 1].box
                if (now == null && was != null && gap(was.at, feed(weapon)) > 0.03) {
                    assertTrue(gap(film[tick].left.at, pouchFrom(weapon)) < 0.01, "$weapon stopped on $cut: the round is gone at ${was.at}")
                }
            }
            assertNull(film[cut + 12].box)
            assertEquals(support(weapon), film[cut + 12].left.at)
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
            // The sniper may have the next cartridge in his hand by then. He closes his hand round it.
            assertTrue((shot + 1 until film.size).all { film[it].second.box == null }, "$weapon shows another round")
            val fastest = film.zipWithNext().maxOf { (a, b) -> step(a.second, b.second) }
            assertTrue(fastest < PALM_LIMIT, "$weapon: a palm goes $fastest m in a tick")
        }
    }

    /** What one tick of a fight shows, and where his left palm is in the room, which the kick of the gun does not move. */
    private class Seen(val shot: Boolean, val hands: Handling, val palm: Vec3)

    /** A fight on level ground or a slope, with the pouch where his chest carries it while he aims up or down and the gun kicks. */
    private fun fight(weapon: Weapon, rounds: Int, ground: Double, away: Double, crouch: Double, ticks: Int, input: (Int) -> Input): List<Seen> {
        // The step is close to whoever stands high, so that it hides nobody.
        val at = range().soldier
        val edge = if (ground > 0) at.y - away + 1 else at.y - 1
        val hill = Zone(Shape.Box(0.0, 0.0, 60.0, edge), Surface.entries.first(), maxOf(ground, 0.0))
        val here = Zone(Shape.Box(0.0, edge, 60.0, 120.0 - edge), Surface.entries.first(), maxOf(-ground, 0.0))
        val foe = range().foes[0].copy(pos = Vec2(at.x, at.y - away))
        val world = range().copy(foes = listOf(foe), zones = listOf(hill, here), cover = emptyList()).world(seed = 7, Options(autoReload = false))
        world.arm(weapon, rounds)
        world.soldier.hp = 1e9
        world.foes[0].hp = 1e9
        val recent = Recent(world.soldier.id)
        return (1..ticks).map { tick ->
            Rules.BASE.step(world, input(tick))
            recent.observe(world)
            val held = hold(weapon, stand(crouch), crouch, recent.aim()!!.pitch, AHEAD, dip = recent.dip(), kick = recent.kick())
            val hands = assertNotNull(recent.hands(held.pouch))
            Seen(world.events.any { it is Event.Shot && it.who == world.soldier.id }, hands, held.gun * hands.left.at)
        }
    }

    @Test
    fun `Interrupted · no palm jumps in a real fight, whenever a round goes off between two shells`() {
        for (weapon in listOf(SHOTGUN, SNIPER)) for ((away, ground) in listOf(3.0 to 0.0, 8.0 to -6.0, 8.0 to 6.0)) for (crouch in listOf(0.0, 1.0)) {
            var shots = 0
            for (rounds in 0..1) for (free in 1..reloadTicks(weapon) * 2) {
                val film = fight(weapon, rounds, ground, away, crouch, ticks = free + 45) { Input(reload = it % 3 == 1, holdFire = it < free) }
                shots += film.count { it.shot }
                // The bolt that a shot has closed stays closed, with his hand on the grip.
                for ((shot, next) in film.zipWithNext()) if (shot.shot) {
                    assertTrue(next.hands.bolt == 0.0 && next.hands.right.length < 0.02, "$weapon, free to fire from $free: after the shot the bolt is ${next.hands.bolt} open and his hand at ${next.hands.right}")
                }
                val (fastest, on) = film.zipWithNext().mapIndexed { i, (a, b) -> maxOf(step(a.hands, b.hands), gap(a.palm, b.palm)) to i + 2 }.maxBy { it.first }
                val fired = film.indices.filter { film[it].shot }.map { it + 1 }
                assertTrue(fastest < PALM_LIMIT, "$weapon with $rounds rounds, a man $away m away and $ground m up, crouch $crouch, shots on $fired: a palm goes $fastest m on tick $on")
            }
            assertTrue(shots > 0, "$weapon, a man $away m away and $ground m up: he never fired")
        }
    }
}

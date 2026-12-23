package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertEquals

class OverlapTest {
    /** How many ticks of the defence showed these lines. */
    private val shown = mutableMapOf<List<Word>, Int>()

    /** What the lines must be, worked out from the world and not from the view. */
    private fun expected(world: World): List<Word> {
        val night = Night.of(world)
        val began = checkNotNull(night.pressure)
        val held = world.soldier.bag.filter { it.itemId == DEVICE }.sumOf { it.count }
        if (night.spots.all { it != SpotState.EMPTY }) return listOf(Word.DEFEND)
        // The world counts the tick that comes next.
        val over = world.tick - 1 >= began + 6300
        return listOf(Word.DEFEND, if (held == 0) Word.NO_DEVICE else if (over) Word.CLOCK_WAITS else Word.OPEN_SPOT)
    }

    /** A night with the real enemy that checks every tick. Whoever comes near falls and every wound heals, because he must live past the end of the clock. */
    private fun watched() = Played(3, NIGHT_RULES.with(Stage.INPUT) { world ->
        val night = Night.of(world)
        if (night.pressure != null && !night.postHeld) {
            val lines = world.nightView().lines()
            assertEquals(expected(world), lines, "Tick ${world.tick}")
            shown.merge(lines, 1, Int::plus)
            world.soldier.hp = 100.0
            for (foe in world.foes) if (foe.hostile && minOf(distance(foe.pos, world.soldier.pos), distance(foe.pos, HUT)) < 25.0) foe.hp = 0.0
        }
    }).also { played -> played.world.foes.forEach { it.hp = 0.0 } }

    /** A hit starts the hold again, so he holds the button until the spot is filled. */
    private fun Played.fill(spot: Int) {
        for (tick in 1..600) if (night.spots[spot] == SpotState.EMPTY) step(Input(take = night.plant.spots[spot].id))
        assertEquals(SpotState.ARMED, night.spots[spot])
        step()
    }

    @Test
    fun `Overlap · both spots open until the clock is at zero, then filled one by one`() {
        val played = watched().prepared()
        assertEquals(listOf(Word.PLANT), played.attempt.view().lines())
        played.waitUntil(checkNotNull(played.night.arrived) + 1801)
        played.waitUntil(checkNotNull(played.night.pressure) + 6400)
        assertEquals(listOf(Word.DEFEND, Word.CLOCK_WAITS), played.attempt.view().lines())
        played.fill(0)
        assertEquals(listOf(Word.DEFEND, Word.CLOCK_WAITS), played.attempt.view().lines())
        played.toEastSpot()
        played.fill(1)
        assertEquals(listOf(Word.COLLECT), played.attempt.view().lines())
        assertEquals(setOf(listOf(Word.DEFEND, Word.OPEN_SPOT), listOf(Word.DEFEND, Word.CLOCK_WAITS)), shown.keys)
    }

    @Test
    fun `Overlap · with one device left behind he is told to pick it up, then to place it, then only to defend`() {
        val played = watched()
        played.toTrenchPack()
        played.take(300)
        played.toArmouryDoor()
        played.walk(Vec2(54.3, 97.5))
        played.take(303)
        val back = arrayOf(Vec2(54.3, 91.0), Vec2(59.5, 91.0), Vec2(59.5, 101.5), Vec2(78.7, 102.0), Vec2(78.7, 117.5))
        played.walk(*back)
        played.fill(0)
        played.waitUntil(checkNotNull(played.night.arrived) + 1810)
        assertEquals(listOf(Word.DEFEND, Word.NO_DEVICE), played.attempt.view().lines())
        played.walk(*back.reversedArray().drop(1).toTypedArray(), Vec2(54.3, 96.0), Vec2(55.5, 97.5))
        played.take(304)
        assertEquals(listOf(Word.DEFEND, Word.OPEN_SPOT), played.attempt.view().lines())
        played.walk(Vec2(54.3, 96.0), *back)
        played.toEastSpot()
        played.fill(1)
        assertEquals(listOf(Word.DEFEND), played.attempt.view().lines())
        played.waitForTheEnd()
        assertEquals(setOf(listOf(Word.DEFEND, Word.NO_DEVICE), listOf(Word.DEFEND, Word.OPEN_SPOT), listOf(Word.DEFEND)), shown.keys)
    }

    @Test
    fun `Overlap · each spot keeps its place and state, and the count is what lies in the bag`() {
        val played = watched().prepared()
        val places = played.night.plant.spots
        fun check(vararg states: SpotState, devices: Int) {
            assertEquals(places zip states.toList(), played.night.marks())
            assertEquals(devices, played.attempt.view().devices)
            assertEquals(devices, played.man.bag.filter { it.itemId == DEVICE }.sumOf { it.count })
        }
        check(SpotState.EMPTY, SpotState.EMPTY, devices = 2)
        played.fill(0)
        check(SpotState.ARMED, SpotState.EMPTY, devices = 1)
        played.toEastSpot()
        played.fill(1)
        check(SpotState.ARMED, SpotState.ARMED, devices = 0)
    }

    @Test
    fun `Overlap · every new line is one sentence without a number`() {
        for (word in listOf(Word.OPEN_SPOT, Word.NO_DEVICE, Word.CLOCK_WAITS)) for (text in listOf(word.hinglish, word.hindi, word.english)) {
            assertEquals(1, text.count { it == '.' || it == '।' }, text)
            assertEquals(0, text.count { it.isDigit() }, text)
        }
    }

    /** At zero with nothing in his hands the clock keeps quiet: first he has to find one. */
    @Test
    fun `Overlap · at zero without a device he is told to pick one up`() {
        val played = watched().prepared()
        played.waitUntil(checkNotNull(played.night.arrived) + 1801)
        played.waitUntil(checkNotNull(played.night.pressure) + 6400)
        val world = played.world.copy().also { it.soldier.bag.removeAll { stack -> stack.itemId == DEVICE } }
        assertEquals(expected(world), world.nightView().lines())
        assertEquals(listOf(Word.DEFEND, Word.NO_DEVICE), world.nightView().lines())
    }

    /** It also checks that nothing covers anything else. His place is chosen so that both spots are in front of him. */
    private fun World.draw(name: String) {
        soldier.pos = Vec2(72.0, 106.0)
        val view = nightView()
        for (language in 0..2) OverlapPicture(view, Night.of(this).marks(), soldier.pos, language).save(name)
    }

    @Test
    fun `Overlap · the frame of the preparation marks both empty spots`() {
        val played = watched().prepared()
        val world = played.world.copy()
        assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY) to 2, world.nightView().let { it.spots to it.devices })
        world.draw("plant")
    }

    @Test
    fun `Overlap · the frames at zero with a man at the hut are drawn, with a device and without`() {
        var attack = false
        val played = Played(3, NIGHT_RULES.with(Stage.NOISE) { world ->
            world.soldier.hp = 100.0
            for ((index, foe) in world.foes.withIndex()) if (attack && index == world.foes.lastIndex) foe.pos = HUT_DOOR else foe.hp = 0.0
        }).prepared()
        played.fill(0)
        played.waitUntil(checkNotNull(played.night.arrived) + 1801 + 6300)
        attack = true
        played.world.foes.last().hp = 100.0
        repeat(290) { played.step() }
        val world = played.world.copy()
        assertEquals(0, world.nightView().secondsLeft)
        world.draw("clock-waits")
        world.soldier.bag.removeAll { it.itemId == DEVICE }
        assertEquals(Word.NO_DEVICE, world.nightView().lines()[1])
        world.draw("no-device")
    }

    private companion object {
        val HUT = Vec2(84.0, 96.0)
        val HUT_DOOR = Vec2(84.0, 101.5)
    }
}

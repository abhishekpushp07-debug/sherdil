package app.sherdil.firstnight

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Noticed
import app.sherdil.rules.Event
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
    private var log: List<Pair<Long, Event>> = emptyList()

    /** Once he has been in the trench, or a man has seen him on the way there, it is not named again. */
    private var settled = false

    /** What the lines must be, worked out from the world and not from the view. */
    private fun expected(world: World): List<Word> {
        val night = Night.of(world)
        val began = checkNotNull(night.pressure)
        val held = world.soldier.bag.filter { it.itemId == DEVICE }.sumOf { it.count }
        val filled = night.spots.all { it != SpotState.EMPTY }
        if (!settled && (filled || held == 0)) return listOf(Word.TRENCH)
        if (filled) return listOf(Word.DEFEND)
        // The world counts the tick that comes next.
        val over = world.tick - 1 >= began + 6300
        return listOf(Word.DEFEND, if (held == 0) Word.NO_DEVICE else if (over) Word.CLOCK_WAITS else Word.OPEN_SPOT)
    }

    /** A night with the real enemy that checks every tick. Whoever comes near falls and every wound heals, because he must live past the end of the clock. */
    private fun watched(): Played = Played(3, NIGHT_RULES.with(Stage.INPUT) { world ->
        val night = Night.of(world)
        if (night.pressure != null && !night.postHeld) {
            if (night.spots.all { it != SpotState.EMPTY } || world.soldier.devices == 0) {
                val seen = log.any { (tick, event) -> tick == world.tick - 1 && event is Noticed && event.level == Notice.SEEN }
                if (seen || distance(world.soldier.pos, TRENCH) <= 1.0) settled = true
            }
            val lines = world.nightView().lines()
            assertEquals(expected(world), lines, "Tick ${world.tick}")
            shown.merge(lines, 1, Int::plus)
            world.soldier.hp = 100.0
            for (foe in world.foes) if (foe.hostile && minOf(distance(foe.pos, world.soldier.pos), distance(foe.pos, HUT)) < 25.0) foe.hp = 0.0
        }
    }).also { played -> log = played.log; played.world.foes.forEach { it.hp = 0.0 } }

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
    fun `Overlap · with one device left behind he is told to pick it up, then to place it, but first of all to go to the trench`() {
        val played = watched()
        played.toTrenchPack()
        played.take(300)
        played.toArmouryDoor()
        played.walk(Vec2(54.3, 97.5))
        played.take(303)
        val back = arrayOf(Vec2(54.3, 91.0), Vec2(47.0, 91.0), Vec2(47.0, 106.0), Vec2(38.0, 108.0))
        played.walk(*back)
        played.fill(0)
        played.waitUntil(checkNotNull(played.night.arrived) + 1810)
        assertEquals(listOf(Word.TRENCH), played.attempt.view().lines())
        val toTrench = arrayOf(Vec2(47.0, 107.0), Vec2(77.5, 107.0), Vec2(78.7, 113.8), TRENCH)
        played.walk(*toTrench)
        assertEquals(listOf(Word.DEFEND, Word.NO_DEVICE), played.attempt.view().lines())
        played.walk(*toTrench.reversedArray().drop(1).toTypedArray(), *back.reversedArray().drop(1).toTypedArray(), Vec2(54.3, 96.0), Vec2(55.5, 97.5))
        played.take(304)
        assertEquals(listOf(Word.DEFEND, Word.OPEN_SPOT), played.attempt.view().lines())
        played.walk(Vec2(54.3, 96.0), *back)
        played.toEastSpot()
        played.fill(1)
        assertEquals(listOf(Word.DEFEND), played.attempt.view().lines())
        played.waitForTheEnd()
        assertEquals(setOf(listOf(Word.DEFEND, Word.NO_DEVICE), listOf(Word.DEFEND, Word.OPEN_SPOT), listOf(Word.DEFEND), listOf(Word.TRENCH)), shown.keys)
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
        assertEquals(listOf(Word.TRENCH), world.nightView().lines())
        world.reachTrench()
        assertEquals(listOf(Word.DEFEND, Word.NO_DEVICE), world.nightView().lines())
    }

    private fun World.reachTrench() {
        soldier.pos = TRENCH
        NIGHT_RULES.withMission().step(this, Input(holdFire = true))
    }

    /**
     * It also checks that nothing covers anything else. The spots are 84 m apart, so he stands far in the north to have both
     * in front of him. On his way he never sees both at once.
     */
    private fun World.draw(name: String) {
        soldier.pos = Vec2(80.0, 45.0)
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
        world.draw("trench")
        world.reachTrench()
        assertEquals(Word.NO_DEVICE, world.nightView().lines()[1])
        world.draw("no-device")
    }

    private companion object {
        val HUT = Vec2(84.0, 96.0)
        val TRENCH = Vec2(84.0, 114.3)
        val HUT_DOOR = Vec2(84.0, 101.5)
    }
}

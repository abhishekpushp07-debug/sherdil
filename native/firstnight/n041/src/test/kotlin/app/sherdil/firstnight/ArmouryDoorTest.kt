package app.sherdil.firstnight

import app.sherdil.ai.senses.Noticed
import app.sherdil.rules.Input
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private val MISSION = nightWithDoor().first
private val NIGHT = nightWithDoor().second
private val GAP = Vec2(54.3, 92.15)

/** Below the lip, where nobody can see him. Then along the snowbank to the west wall of the armoury, where nobody sees him either. */
private val BELOW = Vec2(78.7, 121.0)
private val TO_THE_WALL = arrayOf(Vec2(78.7, 113.8), Vec2(75.0, 104.8), Vec2(53.0, 104.8), Vec2(48.7, 101.0), Vec2(48.7, 95.0))

private const val STARTS = 120
private const val SEEDS = 30

/** Two sets of 60 nights differ by about this much through luck alone. */
private const val SPARE = 9

private val World.closed get() = cover.any { it.id == ARMOURY_DOOR }
private fun low(way: Vec2 = Vec2(0.0, 0.0)) = Input(mx = way.x, my = way.y, stance = Stance.CROUCH, holdFire = true)

class ArmouryDoorTest {
    /** One man on the real map with the real enemies. A copy goes on from the same moment. */
    private class Sneak(val world: World, var noticed: Boolean = false) {
        private val rules = NIGHT.withMission()

        fun copy() = Sneak(world.copy(), noticed)

        fun step(input: Input) {
            rules.step(world, input)
            if (world.events.any { it is Noticed }) noticed = true
        }

        fun rest(ticks: Int) = repeat(ticks) { step(low()) }

        fun go(vararg places: Vec2) = apply {
            for (place in places) for (tick in 0..1200) {
                val way = place - world.soldier.pos
                if (way.length < 0.1) break
                check(tick < 1200) { "He never reached $place from ${world.soldier.pos}" }
                step(low(Vec2(way.x / way.length, way.y / way.length)))
            }
        }

        /** Goes on from the first of these seconds from which nobody notices him, as a patient player does. */
        fun whenClear(goOn: Sneak.() -> Unit): Sneak? {
            for (second in 0..60) {
                val tried = copy().also(goOn)
                if (!tried.noticed) return this
                rest(TICKS_PER_SECOND)
            }
            return null
        }
    }

    private fun Sneak.enter(kick: Boolean) {
        go(Vec2(48.7, 91.2), Vec2(54.3, 91.4))
        // He gets up in front of it for a kick, and waits just as long for a push.
        repeat(15) { step(low().copy(stance = if (kick) Stance.STAND else Stance.CROUCH)) }
        repeat(5) { if (world.closed) step(low(Vec2(0.0, 1.0)).copy(stance = if (kick) Stance.STAND else Stance.CROUCH)) }
        check(!world.closed) { "The door stays shut in front of ${world.soldier.pos}" }
        // Away from the doorway, so that nobody sees him from outside.
        go(Vec2(54.3, 93.5), Vec2(51.0, 96.5))
    }

    private class Start(val quiet: Sneak, val loud: Sneak, val afterPush: Double, val nearest: Double)

    /** How close a guard comes to the doorway in the next 15 s. */
    private fun Sneak.visit() = (1..450).minOf { rest(1); world.foes.minOf { foe -> distance(foe.pos, GAP) } }

    /** The same way in twice from one moment. */
    private fun Sneak.bothWays(): Start {
        val quiet = copy()
        quiet.enter(kick = false)
        val afterPush = quiet.visit()
        val loud = copy()
        loud.enter(kick = true)
        return Start(quiet, loud, afterPush, loud.visit())
    }

    @Test
    fun `Armoury · whenever the quiet way slips in, a kick is heard, and often it brings a guard to the doorway`() {
        val below = Sneak(MISSION.start(seed = 1)).go(BELOW)
        val wall = assertNotNull(below.whenClear { go(*TO_THE_WALL) }, "The bank is never clear").go(*TO_THE_WALL)
        // One moment does not count, because it hangs on where the guards are. These cover several rounds of both.
        val pool = Executors.newFixedThreadPool(3)
        val starts = List(STARTS) {
            val from = wall.copy()
            wall.rest(5 * TICKS_PER_SECOND)
            pool.submit(Callable { from.bothWays() })
        }.map { it.get() }
        pool.shutdown()
        assertFalse(wall.noticed, "Somebody noticed him while he waited")

        val clear = starts.filter { !it.quiet.noticed }
        val visited = clear.count { it.nearest <= 1.5 }
        File("build/kicks.txt").writeText("From $STARTS moments ${clear.size} pushes go unnoticed. From these a kick is heard ${clear.count { it.loud.noticed }} times and brings a guard into the doorway $visited times.\n" +
            clear.map { "%.1f".format(it.nearest) })
        assertTrue(clear.size >= STARTS / 3, "Only ${clear.size} of $STARTS pushes go unnoticed")
        for (start in clear) assertEquals("chowki7_plant", Night.of(start.quiet.world).step?.id, "He is inside")
        assertTrue(clear.all { it.loud.noticed }, "A kick went unheard")
        assertTrue(clear.all { it.afterPush > 5.0 }, "A guard comes to the doorway without a kick")
        assertTrue(visited >= clear.size / 5, "Only $visited of ${clear.size} kicks bring a guard to the doorway")
    }

    @Test
    fun `Armoury · after a retry the door is as it was at the start of that step, and it always opens`() {
        val attempt = Attempt(MISSION, NIGHT, seed = 1)
        fun push(ticks: Int) = repeat(ticks) { attempt.step(low(Vec2(0.0, 1.0))) }
        fun fallAndRetry() {
            attempt.world.soldier.hp = 0.0
            attempt.step(low())
            assertEquals(Status.LOST, attempt.world.status)
            attempt.retry()
        }
        attempt.world.soldier.pos = Vec2(54.3, 91.0)
        push(20)
        assertFalse(attempt.world.closed)
        fallAndRetry()
        assertTrue(attempt.world.closed, "The night began with a closed door")

        attempt.world.soldier.pos = Vec2(54.3, 91.0)
        push(90)
        assertEquals("chowki7_plant", attempt.view().step?.id)
        fallAndRetry()
        assertFalse(attempt.world.closed, "He was inside already")
    }

    private enum class Way { OPEN, PUSH, KICK }

    /** Inside holds the tick and his health when he is first past the doorway. */
    private class Ending(val won: Boolean, val doors: List<Boolean>, val inside: Pair<Long, Double>)

    /** The careful players of n039, who open the door on their way to the armoury. The path finder knows the way in only from then on. */
    private fun play(seed: Long, tankFirst: Boolean, way: Way): Ending {
        val attempt = if (way == Way.OPEN) Attempt(chowki7(), NIGHT_RULES, seed) else Attempt(MISSION, NIGHT, seed)
        val outside = Player(attempt)
        val places = if (tankFirst) listOf(Vec2(94.5, 114.3), Vec2(112.5, 119.4), Vec2(74.0, 105.0)) else listOf(Vec2(84.0, 114.3), Vec2(74.0, 105.0), Vec2(103.0, 107.0))
        val controls = iterator {
            if (tankFirst) for (id in listOf(310L, 311L)) fetch(outside, id, chowki7().scenario.items.first { it.id == id }.pos)
            clearYard(outside)
            go(outside, Vec2(54.3, 91.2))
            repeat(30) { if (attempt.world.closed) yield(Input(my = 1.0, stance = if (way == Way.KICK) Stance.STAND else Stance.CROUCH)) }
            val me = Player(attempt)
            equip(me)
            place(me)
            secondRifle(me)
            hold(me, places)
            finish(me)
        }
        val doors = mutableListOf<Boolean>()
        var inside: Pair<Long, Double>? = null
        while (outside.playing && attempt.world.tick < ticks(15 * 60)) {
            attempt.step(if (controls.hasNext()) controls.next() else Input())
            attempt.world.events.filterIsInstance<DoorOpened>().mapTo(doors) { it.kicked }
            val man = attempt.world.soldier
            if (inside == null && man.pos.x in 53.5..55.1 && man.pos.y in 93.0..94.0) inside = attempt.world.tick to man.hp
        }
        return Ending(attempt.world.status == Status.WON, doors, checkNotNull(inside) { "He never went in" })
    }

    /**
     * How many nights they win is the balance of the night, which others tune. Here the same nights without a door judge the
     * door. Up to the doorway they are twins, so there any harm shows. What follows differs by luck, and the wins say only
     * that no door ruins the night.
     */
    @Test
    fun `Armoury · a door that is pushed or kicked costs the careful players no health and a moment, and ruins no night`() {
        val pool = Executors.newFixedThreadPool(3)
        val nights = Way.entries.associateWith { way ->
            listOf(false, true).map { tankFirst -> (1L..SEEDS).map { seed -> pool.submit(Callable { play(seed, tankFirst, way) }) } }
        }.mapValues { (_, plans) -> plans.map { runs -> runs.map { it.get() } } }
        pool.shutdown()
        val wins = nights.mapValues { (_, plans) -> plans.map { runs -> runs.count { it.won } } }
        File("build/doors.txt").writeText(wins.entries.joinToString("") { (way, won) -> "%-4s won from the shelf %2d, with the tank first %2d, of %d each\n".format(way, won[0], won[1], SEEDS) })
        for ((way, plans) in nights) for (run in plans.flatten()) {
            assertEquals(if (way == Way.OPEN) emptyList() else listOf(way == Way.KICK), run.doors, "$way")
        }
        for (way in listOf(Way.PUSH, Way.KICK)) for ((twins, plans) in nights.getValue(Way.OPEN) zip nights.getValue(way)) for ((twin, run) in twins zip plans) {
            assertEquals(twin.inside.second, run.inside.second, "His health inside after a $way")
            assertTrue(run.inside.first - twin.inside.first in 0..10, "A $way costs him ${run.inside.first - twin.inside.first} ticks")
        }
        val open = wins.getValue(Way.OPEN).sum()
        assertTrue(open > 2 * SPARE, "Too few nights are won to judge a door: $wins")
        for (way in listOf(Way.PUSH, Way.KICK)) assertTrue(wins.getValue(way).sum() >= open - SPARE, "$wins")
    }
}

package app.sherdil.firstnight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.row
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Chowki7Test {
    private val mission = chowki7()
    private val map = mission.scenario
    private val defend = mission.steps[2] as Step.Defend
    private val plant = mission.steps[1] as Step.Plant
    private val mark = mission.steps[4] as Step.Mark
    private val world = mission.start(1)
    private val hut = Vec2(84.0, 96.0)
    private val trench = Vec2(84.0, 114.5)

    private fun shape(id: Long) = map.cover.first { it.id == id }.shape

    /** The map after the flare, when the fence is gone. */
    private val walks by lazy { Walks(map.size, world.copy().also { it.removeCover(ChowkiId.WEST_FENCE) }.cover) }

    private fun walk(from: Vec2, to: Vec2) = assertNotNull(walks.find(from, to), "There is no way from $from to $to")

    @Test
    fun `Chowki7 · map 160 x 220`() {
        assertEquals(Size(160.0, 220.0), map.size)
        assertEquals(emptyList(), mission.problems())
        assertEquals(null, world.problem())
        assertEquals(30, map.cover.size)
        assertEquals(30.0, distance(ARMOURY, hut), "The armoury is 30 m west of the hut")
        assertEquals(hut.y, ARMOURY.y)
        assertTrue((shape(ChowkiId.TANK) as Shape.Circle).x > hut.x + 20, "The tank is in the east")
        assertEquals(3, defend.probes.size)
        for (probe in defend.probes) for (man in probe.men) {
            val edge = minOf(man.pos.x, map.size.w - man.pos.x, minOf(man.pos.y, map.size.h - man.pos.y))
            assertTrue(edge <= 2.0, "Man ${man.id} comes from ${man.pos}, away from the border")
        }
    }

    @Test
    fun `Chowki7 · every place and every entry can be walked to`() {
        val places = listOf(ARMOURY, trench, Vec2(110.0, 119.0), hut, STAIR_FOOT) + plant.spots.map { it.at } +
            defend.probes.flatMap { probe -> probe.men.map { it.pos } + probe.wait + probe.goal }
        for (place in places) walk(map.soldier, place)
        // The stair leads to the roof and the door to the room, so each must be wide enough by itself.
        assertTrue(walk(STAIR_FOOT, mark.at).metres() < 10.0, "The stair is too narrow")
        val stairShut = world.copy().also { it.addCover(CoverKind.HUT_WALL, defend.hut.stair) }
        assertNotNull(Walks(map.size, stairShut.cover).find(map.soldier, hut), "The door is too narrow")
        assertFalse(STAIR_FOOT in defend.hut.walls)
    }

    @Test
    fun `Chowki7 · nobody crosses more than 18 m of open ground on the way to the hut`() {
        for (probe in defend.probes) {
            var open = 0.0
            for ((from, to) in (walk(probe.men[0].pos, probe.wait) + walk(probe.wait, probe.goal)).zipWithNext()) {
                val sheltered = map.cover.any { it.id != ChowkiId.WEST_FENCE && metresTo(it.shape, to) <= 3.0 }
                open = if (sheltered) 0.0 else open + distance(from, to)
                assertTrue(open <= 18.0, "Open ground before $to on the way from ${probe.men[0].pos}")
            }
        }
    }

    private val viewpoints = mapOf(
        "start" to map.soldier, "armoury" to ARMOURY, "trench" to trench, "west trench" to Vec2(73.0, 114.5), "hut" to hut,
    )

    private fun sees(from: Vec2, to: Vec2, stance: Stance = Stance.STAND) =
        lineOfSight(world, from, Stance.STAND.row.eyes, to, stance.row.eyes)

    @Test
    fun `Chowki7 · men gather out of sight and only the west group is seen, in its saddle`() {
        for ((name, from) in viewpoints) for (man in defend.probes.flatMap { it.men }) {
            assertFalse(sees(from, man.pos), "Man ${man.id} is in plain sight of the $name")
        }
        val west = defend.probes[2]
        for (man in west.men) for ((name, from) in viewpoints) for (share in 0..100) {
            val at = between(man.pos, west.wait, share / 100.0)
            if (distance(at, west.wait) > 4.0) assertFalse(sees(from, at), "Man ${man.id} is seen from the $name at $at")
        }
        assertTrue(sees(trench, west.wait))
        assertTrue(sees(viewpoints.getValue("west trench"), west.wait))
    }

    @Test
    fun `Chowki7 · the lip of the shelf is high ground over the whole south slope`() {
        val lip = world.terrain.height(plant.spots[0].at)
        for (y in 138..219) assertTrue(lip - world.terrain.height(Vec2(80.0, y.toDouble())) >= 3.0, "At $y")
        assertEquals(lip, world.terrain.height(hut))
        assertEquals(lip, world.terrain.height(trench))
    }

    @Test
    fun `Chowki7 · the open yard is short and the snowbank way is long but hidden`() {
        val yard = walk(map.soldier, ARMOURY)
        val stops = listOf(map.soldier, Vec2(74.0, 104.8), Vec2(62.0, 104.8), Vec2(47.0, 101.0), Vec2(47.0, 90.0), ARMOURY)
        val bank = stops.zipWithNext(::walk).flatten()
        assertTrue(yard.metres() < bank.metres() - 10, "${yard.metres()} m against ${bank.metres()} m")
        for (guard in listOf(Vec2(61.0, 97.0), Vec2(70.0, 98.0))) {
            assertTrue(yard.count { sees(guard, it) } > yard.size / 5, "The yard is open to the guards")
            for (x in 62..74) assertFalse(sees(guard, Vec2(x.toDouble(), 104.7), Stance.CROUCH), "A crouching man shows at $x")
        }
    }

    @Test
    fun `Chowki7 · each device points at the way its group comes`() {
        for ((spot, probe) in plant.spots zip defend.probes) {
            val covered = walk(probe.men[0].pos, probe.goal).filter {
                distance(spot.at, it) <= 12.0 && abs(turn(spot.heading, headingOf(it - spot.at))) <= PI / 6 && lineOfSight(world, spot.at, 0.3, it, 1.6)
            }
            assertTrue(covered.metres() >= 3.0, "Spot ${spot.id} covers only ${covered.metres()} m of the way")
        }
    }
}

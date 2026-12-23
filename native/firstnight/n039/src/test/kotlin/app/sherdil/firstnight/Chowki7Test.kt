package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.fight.withFighting
import app.sherdil.rules.Action
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Tuned
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.canSee
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.itemRow
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.lit
import app.sherdil.rules.minus
import app.sherdil.rules.row
import app.sherdil.rules.slide
import app.sherdil.rules.times
import app.sherdil.rules.tuned
import app.sherdil.rules.turn
import com.google.gson.JsonParser
import java.io.File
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

    /** The guard walks his beat at 1.2 m/s, looks where he goes and rests for 4 s at each end. */
    private class OnBeat(val guard: Foe, seconds: Double) {
        private val ends = (guard.routine as Routine.Patrol).points
        private val walk = distance(ends[0], ends[1]) / 1.2
        private var clock = seconds

        fun advance() {
            clock += DT
            val lap = clock % (2 * (walk + 4.0))
            val (from, to) = if (lap < walk + 4.0) ends else ends.reversed()
            guard.pos = between(from, to, minOf(1.0, lap % (walk + 4.0) / walk))
            guard.heading = headingOf(to - from)
        }
    }

    private class Leg(val way: List<Vec2>, val stance: Stance)

    private class Trip(val seconds: Double, val seen: Double)

    /** How long the way takes and how long a guard sees him on it, on average over 26 moments to set off. */
    private fun trip(vararg legs: Leg): Trip {
        val run = mission.start(1)
        val starts = 26
        var ticks = 0
        var seen = 0
        for (start in 0 until starts) {
            val guards = run.foes.map { OnBeat(it, start.toDouble()) }
            for (leg in legs) {
                val step = leg.stance.row.speed * DT
                run.soldier.stance = leg.stance
                for (tick in 0..(leg.way.metres() / step).toInt()) {
                    guards.forEach { it.advance() }
                    run.soldier.pos = leg.way.along(tick * step)
                    if (run.foes.any { canSee(run, it, run.soldier) }) seen++
                    ticks++
                }
            }
        }
        return Trip(ticks * DT / starts, seen * DT / starts)
    }

    @Test
    fun `Chowki7 · the open yard is fast and the snowbank way is at least twice as safe`() {
        val yard = trip(Leg(walk(map.soldier, ARMOURY), Stance.STAND))
        val stops = listOf(map.soldier, Vec2(78.7, 119.0), Vec2(75.0, 104.8), Vec2(53.0, 104.8), Vec2(48.7, 101.0), Vec2(48.7, 91.0), ARMOURY)
        val ways = stops.zipWithNext(::walk)
        val low = trip(*ways.mapIndexed { index, way -> Leg(way, if (index == 0) Stance.STAND else Stance.CROUCH) }.toTypedArray())
        // Most players crouch only while the bank is beside them.
        val quick = trip(*ways.mapIndexed { index, way -> Leg(way, if (index == 2) Stance.CROUCH else Stance.STAND) }.toTypedArray())
        for (bank in listOf(low, quick)) {
            assertTrue(bank.seconds >= yard.seconds + 10, "The yard saves only ${bank.seconds - yard.seconds} s")
            assertTrue(yard.seen >= 2 * bank.seen, "Seen in the yard: ${yard.seen} s, by the bank: ${bank.seen} s")
        }
    }

    @Test
    fun `Chowki7 · both devices can be placed and the trench reached well within the minute`() {
        val stops = listOf(ARMOURY) + plant.spots.map { it.at } + trench
        val metres = stops.zipWithNext { from, to -> walk(from, to).metres() }.sum()
        val seconds = metres / Player.RUN + 2 * plant.spots.size
        assertTrue(seconds <= 45.0, "It takes $seconds s")
    }

    @Test
    fun `Chowki7 · whoever stands behind any of its sandbags is in the trench, and nobody in the yard is`() {
        val whole = assertNotNull(defend.trench)
        for (id in 200L..202L) (shape(id) as Shape.Box).let { bags ->
            for (x in listOf(bags.x, bags.x + bags.w / 2, bags.x + bags.w)) assertTrue(Vec2(x, bags.y - BODY_RADIUS) in whole, "At $x")
        }
        for (place in listOf(Vec2(84.0, 108.0), Vec2(74.0, 105.0), Vec2(84.0, 118.0)) + plant.spots.map { it.at }) assertFalse(place in whole, "$place")
    }

    @Test
    fun `Chowki7 · each device points at the way its group comes`() {
        // With the path finder of the men themselves, because another one takes another way round the rocks.
        val dark = world.copy().also { it.removeCover(ChowkiId.WEST_FENCE) }
        fun way(from: Vec2, to: Vec2) = assertNotNull(findPath(gridOf(dark), from, to)).points
            .zipWithNext { a, b -> (0..99).map { between(a, b, it / 100.0) } }.flatten()
        for ((spot, probe) in plant.spots zip listOf(defend.probes[2], defend.probes[1])) {
            val covered = (way(probe.men[0].pos, probe.wait) + way(probe.wait, probe.goal)).filter {
                distance(spot.at, it) <= 12.0 && abs(turn(spot.heading, headingOf(it - spot.at))) <= PI / 6 && lineOfSight(dark, spot.at, 0.3, it, 1.6)
            }
            assertTrue(covered.metres() >= 3.0, "Spot ${spot.id} covers only ${covered.metres()} m of the way")
        }
    }

    private val armoury = Shape.Box(49.5, 92.0, 9.0, 8.0)

    private fun item(id: String) = map.items.filter { it.itemId == id }

    @Test
    fun `Chowki7 · 26 loot items`() {
        assertEquals(26, map.items.size)
        assertEquals(26, map.items.map { it.id }.toSet().size)
        for ((id, count) in mapOf("vest1" to 1, "helmet1" to 1, "claymore" to 2, "pistol" to 1, "bandage" to 1, "ammo_5.56_ball" to 2)) {
            assertEquals(count, item(id).count { it.pos in armoury }, "In the armoury: $id")
        }
        assertEquals(2, item("claymore").size)
        assertTrue(distance(item("att_suppressor").single().pos, Vec2(110.0, 117.0)) < 4.0, "The suppressor lies under the tank")
        for (item in map.items) {
            walk(map.soldier, item.pos)
            assertTrue(map.cover.all { metresTo(it.shape, item.pos) > 0.0 }, "Item ${item.id} lies inside cover")
        }
    }

    @Test
    fun `Chowki7 · he starts with 20 and 40 rounds, two bandages, the khukri and no device`() {
        val man = world.soldier
        assertEquals(Weapon.INSAS to 20, man.gun?.weapon to man.gun?.rounds)
        assertEquals(Slot.LONG0, man.hand)
        assertEquals(listOf(null, null), listOf(man[Slot.LONG1], man[Slot.SIDE]))
        assertEquals(mapOf(Calibre.MM556 to 40), Calibre.entries.associateWith { man.ammo[it] }.filterValues { it > 0 })
        assertEquals(listOf("bandage" to 2), man.bag.map { it.itemId to it.count })
        assertEquals(listOf(null, null, 0), listOf(man.vest, man.helmet, man.pack))
    }

    @Test
    fun `Chowki7 · rounds are short in his own calibre and enough in all of them`() {
        val enemyCost = 157.0
        fun lying(calibre: Calibre) = map.items.sumOf { item ->
            if (itemRow(item.itemId)?.calibre == calibre) item.count
            else Weapon.entries.find { it.id == item.itemId && it.calibre == calibre }?.magazine ?: 0
        }
        assertEquals(0.69, (60 + lying(Calibre.MM556)) / enemyCost, 0.01)
        assertEquals(2.17, (60 + Calibre.entries.sumOf { lying(it) }) / enemyCost, 0.01)
    }

    @Test
    fun `Chowki7 · with the pack from the trench he can carry everything the armoury holds`() {
        val pack = item("pack1").first()
        val detour = walk(map.soldier, pack.pos).metres() + walk(pack.pos, ARMOURY).metres() - walk(map.soldier, ARMOURY).metres()
        assertTrue(detour < 5.0, "The pack lies $detour m off the way")

        val run = mission.start(1)
        run.foes.clear()
        for (item in listOf(pack) + map.items.filter { it.pos in armoury }) {
            run.soldier.pos = item.pos
            Rules.BASE.step(run, Input(take = item.id))
            assertFalse(run.events.any { it is Event.PackRefused }, "${item.itemId} did not fit")
            Rules.BASE.step(run, Input())
        }
        assertEquals(2, run.soldier.devices)
        assertTrue(run.soldier.carriedWeight <= 150.0)
    }

    @Test
    fun `Chowki7 · the cache under the tank costs time`() {
        val cache = item("att_suppressor").first().pos
        val spot = plant.spots[0].at
        val detour = walk(ARMOURY, cache).metres() + walk(cache, spot).metres() - walk(ARMOURY, spot).metres()
        // Searched before the minute begins it costs 12 s. This is the way of someone who already prepares.
        assertTrue(detour / Player.RUN >= 8.0, "It costs only ${detour / Player.RUN} s of the minute")
    }

    @Test
    fun `Chowki7 · 4 pehredar`() {
        val roster = mission.roster
        assertEquals((101L..115L).toList(), roster.map { it.id })
        assertEquals(mapOf(FoeKind.PEHREDAR to 4, FoeKind.BANDOOKCHI to 8, FoeKind.DHAAVA to 3), roster.groupingBy { it.kind }.eachCount())
        assertEquals(listOf(4, 5, 4), defend.probes.map { it.men.size })
        assertEquals(List(3) { FoeKind.DHAAVA }, defend.probes[2].men.map { it.kind } - FoeKind.BANDOOKCHI, "They come round the flank")
        assertEquals(FoeKind.BANDOOKCHI, roster.single { it.id == ChowkiId.SCOUT }.kind)
        assertEquals(listOf(101L, 102L), world.foes.map { it.id }, "The others come later")

        val table = JsonParser.parseString(File(System.getProperty("repo"), "design2/enemies.json").readText()).asJsonArray
        for (kind in roster.map { it.kind }.toSet()) {
            val row = table.map { it.asJsonObject }.single { it["id"].asString == kind.id }
            fun number(name: String) = row[name].asDouble
            assertEquals(listOf(number("hp"), number("vision"), number("cone")), listOf(kind.hp, kind.sight, kind.cone))
            assertEquals(Tuned(number("react"), number("skill")), tuned(kind, Difficulty.JAWAN))
        }
    }

    @Test
    fun `Chowki7 · two guards walk beats in the yard that no wall blocks`() {
        assertFalse(world.foes.isEmpty())
        for (guard in world.foes) {
            val (from, to) = (guard.routine as Routine.Patrol).points
            assertEquals(from, guard.pos)
            assertTrue(distance(from, to) >= 8.0)
            assertTrue(listOf(ARMOURY, STAIR_FOOT).any { distance(between(from, to, 0.5), it) < 12.0 }, "Guard ${guard.id} is not in the yard")
            for (step in 0..100) {
                val at = between(from, to, step / 100.0)
                assertTrue(map.cover.all { metresTo(it.shape, at) >= BODY_RADIUS }, "Guard ${guard.id} walks into cover at $at")
            }
            assertFalse(canSee(world, guard, world.soldier), "Guard ${guard.id} sees him before he has moved")
        }
    }

    /** Both devices are placed and he looks out from the west trench. The attack begins with the next tick. */
    private fun flareNight(change: World.() -> Unit = {}): World {
        val run = mission.start(1)
        run.foes.clear()
        Night.of(run).arrived = 0
        Night.of(run).spotStates.fill(SpotState.ARMED)
        run.soldier.pos = Vec2(73.0, 114.5)
        run.change()
        return run
    }

    private val rules = Rules.BASE.withMission()
    private val quiet = Input(holdFire = true)

    @Test
    fun `Chowki7 · flare at defend start`() {
        val run = flareNight()
        assertFalse(run.lit(defend.probes[2].wait))
        var flares = 0
        repeat(600) { tick ->
            rules.step(run, quiet)
            flares += run.events.count { it == NightEvent.FlareUp }
            assertEquals(listOf(112L, 113L, 114L, 115L), shownByFlare(run).filter { it >= 112 }, "At tick $tick")
            assertTrue(run.lit(defend.probes[2].wait))
            assertTrue(run.cover.any { it.id == ChowkiId.WEST_FENCE })
        }
        assertEquals(1, flares)
        val saddle = Vec2(5.7, 118.0)
        assertTrue(run.cover.any { metresTo(it.shape, saddle) == 0.0 })

        rules.step(run, quiet)
        assertEquals(emptyList(), shownByFlare(run))
        assertFalse(run.lit(defend.probes[2].wait))
        assertTrue(Event.CoverBroken(ChowkiId.WEST_FENCE) in run.events)
        assertTrue(run.cover.none { metresTo(it.shape, saddle) < BODY_RADIUS }, "The saddle is open for a man")
        rules.step(run, quiet)
        assertFalse(Event.CoverBroken(ChowkiId.WEST_FENCE) in run.events)
    }

    /** Everyone goes straight for his order at a run and does nothing else. */
    private val marching = Rules.BASE.with(Stage.AI) { world ->
        for (foe in world.foes) {
            val way = (Night.of(world).orders[foe.id] ?: continue) - foe.pos
            if (way.length > 0.1) foe.pos = slide(world, foe.pos, way * (3.0 * DT / way.length)).end
        }
    }.withMission()

    @Test
    fun `Chowki7 · the slope goes down in twenty even steps that a man can walk`() {
        val heights = (11_900..14_200).map { world.terrain.height(Vec2(40.0, it / 100.0)) }
        val edges = heights.zipWithNext().withIndex().filter { (_, pair) -> pair.first != pair.second }
        assertEquals(20, edges.size)
        for ((_, pair) in edges) assertEquals(0.2, pair.first - pair.second, 1e-9)
        for ((above, below) in edges.zipWithNext()) assertTrue(below.index - above.index in 109..112, "Two edges are ${below.index - above.index} cm apart")
        assertEquals(4.0 to 0.0, heights.first() to heights.last())
    }

    @Test
    fun `Chowki7 · he walks and runs the slope like level snow, with as many steps to hear`() {
        fun walk(fromY: Double, push: Double, sprint: Boolean): Pair<Double, Int> {
            val attempt = Attempt(chowki7(), Rules.BASE, seed = 7)
            val soldier = attempt.world.soldier
            soldier.pos = Vec2(40.0, fromY)
            var steps = 0
            repeat(ticks(5)) {
                attempt.step(Input(my = push, sprint = sprint, holdFire = true))
                assertFalse(soldier.action is Action.Climb)
                steps += attempt.world.events.count { it is Event.Step }
            }
            return soldier.pos.y - fromY to steps
        }
        for (sprint in listOf(false, true)) for (push in listOf(1.0, -1.0)) {
            val (way, steps) = walk(if (push > 0) 122.0 else 140.0, push, sprint)
            val (levelWay, levelSteps) = walk(180.0, push, sprint)
            assertTrue(abs(way) > 5.0)
            assertEquals(levelWay, way, 1e-9)
            assertEquals(levelSteps, steps)
        }
    }

    @Test
    fun `Chowki7 · one guard walks between the yard and the lamp before the hut, and the other stays at the armoury`() {
        val attempt = Attempt(chowki7(), Rules.BASE.withFighting(), seed = 5)
        attempt.world.soldier.pos = Vec2(20.0, 20.0)
        val nearest = mutableMapOf<Vec2, Double>()
        repeat(ticks(60)) {
            attempt.step(Input(holdFire = true))
            for (end in listOf(Vec2(70.0, 97.0), Vec2(84.0, 90.5))) {
                nearest.merge(end, distance(end, attempt.world.foe(102)!!.pos), ::minOf)
            }
            assertTrue(distance(ARMOURY, attempt.world.foe(101)!!.pos) < 12.0)
        }
        for ((end, metres) in nearest) assertTrue(metres < 0.5, "He comes no nearer to $end than $metres m")
    }

    @Test
    fun `Chowki7 · walls on the slope hide the second group until it is near the trench`() {
        val group = Night.of(world).defend.probes[1]
        val corners = listOf(group.men[0].pos) + assertNotNull(findPath(gridOf(world), group.men[0].pos, group.goal)).points
        val way = corners.zipWithNext().flatMap { (from, to) -> (0..<100).map { between(from, to, it / 100.0) } }
        for ((name, place, metres) in listOf(Triple("the middle", Vec2(84.0, 114.3), 40.0), Triple("the east end", Vec2(94.5, 114.3), 30.0))) {
            val seen = way.filter { distance(it, place) < 60.0 && lineOfSight(world, place, Stance.STAND.row.eyes, it, Stance.STAND.row.eyes) }
            assertTrue(seen.isNotEmpty())
            assertTrue(seen.all { distance(it, place) < metres }, "From $name he sees them ${seen.maxOf { distance(it, place) }} m away")
        }
    }

    @Test
    fun `Chowki7 · in the dark the west group hides behind the ridge until it comes`() {
        val run = flareNight { soldier.hp = 1e9 }
        val west = defend.probes[2]
        repeat(599) { marching.step(run, quiet) }
        val men = west.men.map { run.foe(it.id)!! }
        assertTrue(men.all { distance(it.pos, west.wait) < 1.5 }, "They stand in the saddle while the light burns")
        men[0].hp = 40.0
        men[1].hp = 0.0
        var entered = 0
        repeat(ticks(140) - 599) { tick ->
            marching.step(run, quiet)
            // The other groups reach the hut, which nobody defends here. It must stand until the west group comes.
            Night.of(run).hutLoss = 0
            entered += run.events.count { it is NightEvent.Entered && it.foe in ChowkiId.SCOUT..115L }
            if (tick in ticks(3)..<ticks(140) - 600) for (x in listOf(73.0, 79.0, 84.0, 94.5)) for (y in listOf(96.0, 107.0, 114.5, 118.5)) {
                for (man in men) if (man.hp > 0.0) assertFalse(sees(Vec2(x, y), man.pos), "Man ${man.id} is seen from $x, $y at $tick")
            }
        }
        assertEquals(0, entered, "Nobody comes twice")
        assertEquals(men.map { it.id }, run.foes.map { it.id }.filter { it >= ChowkiId.SCOUT })
        assertTrue(men.all { it === run.foe(it.id) }, "They are the same men, with whatever they carry")
        assertEquals(listOf(40.0, 0.0), men.take(2).map { it.hp })
        marching.step(run, quiet)
        // Two go to the hut. The fallen one is not among them, and the others stand 3 m behind.
        assertEquals(listOf(112L, 114L), men.map { it.id }.filter { distance(west.goal, Night.of(run).orders.getValue(it)) < 1.5 })
        for (man in men) assertTrue(distance(west.goal, Night.of(run).orders.getValue(man.id)) < 3.5)
    }

    @Test
    fun `Chowki7 · in the light he sees a man the night would hide, but not through a wall`() {
        val run = flareNight()
        repeat(2) { rules.step(run, quiet) }
        val scout = run.foe(ChowkiId.SCOUT)!!
        scout.pos = Vec2(12.0, 118.0)
        run.foe(113)!!.pos = Vec2(3.0, 100.0)
        // A prone man is lost in the dark at this distance.
        run.soldier.pos = Vec2(98.5, 118.3)
        scout.stance = Stance.PRONE
        rules.step(run, quiet)
        assertTrue(ChowkiId.SCOUT in run.visible)
        assertFalse(113L in run.visible, "The ridge hides him")
        repeat(600) { rules.step(run, quiet) }
        assertFalse(ChowkiId.SCOUT in run.visible, "The dark is back")
    }

    @Test
    fun `Chowki7 · a rifleman 40 m away sees him in the light, and not one tick after it`() {
        val run = flareNight()
        run.foes += Foe(200, FoeKind.BANDOOKCHI, Vec2(33.0, 114.5), 100.0, Routine.Stand).also { it.heading = headingOf(run.soldier.pos - it.pos) }
        val man = run.foe(200)!!
        var ticks = 0
        val watched = rules.with(Stage.SENSES) { if (canSee(it, man, it.soldier)) ticks++ }
        watched.step(run, quiet)
        assertEquals(0, ticks, "The flare goes up at the end of this tick")
        repeat(600) { watched.step(run, quiet) }
        assertEquals(600, ticks)
        assertTrue(Event.CoverBroken(ChowkiId.WEST_FENCE) in run.events)
        watched.step(run, quiet)
        assertEquals(600, ticks)
    }

    @Test
    fun `Chowki7 · a fence that was broken before falls without a second sound`() {
        val run = flareNight { removeCover(ChowkiId.WEST_FENCE) }
        repeat(601) { rules.step(run, quiet) }
        assertFalse(run.events.any { it is Event.CoverBroken })
        assertEquals(0, run.nightView().flareTicks)
    }
}

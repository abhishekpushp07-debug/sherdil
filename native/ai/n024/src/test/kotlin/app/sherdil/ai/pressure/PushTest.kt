package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Two men who close in on a soldier who stays behind his cover. */
class PushTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** The soldier behind sandbags, with rocks around him, and men who look at him from the north. */
    private fun crew(vararg east: Double, kind: FoeKind = FoeKind.BANDOOKCHI, rocks: List<Pair<Double, Double>> = listOf(43.0 to 46.0, 49.0 to 43.0, 55.5 to 46.0)) = field().also {
        it.soldier.hp = 1e9
        it.piece(CoverKind.SANDBAG_WALL, 45.0, 48.8, 55.0, 49.4)
        for ((x, y) in rocks) it.piece(CoverKind.ROCK, x, y, x + 1.5, y + 1.0)
        for (x in east) it.man(x, 25.0, kind).heading = PI
    }

    /** The soldier shows himself for two seconds or so, and then he ducks for so many ticks. */
    private fun World.duck(ticks: Int, each: World.() -> Unit = {}) = repeat(60 + ticks) {
        rules.step(this, Input(aad = it >= 60, holdFire = true))
        each()
    }

    private fun World.near() = foes.filter { distance(it.pos, place) <= 8.0 }.map { it.id }
    private fun World.pushers() = Pressure.of(this).pushes.keys.toList()

    @Test
    fun `Flank · empty hands push`() {
        val world = crew(40.0, 47.0, 53.0)
        val (_, second, third) = world.foes.map { it.id }
        world.duck(180)
        assertEquals(emptyList(), world.pushers(), "Not before six seconds are over")
        val fastest = mutableMapOf<Long, Double>()
        val arrived = mutableMapOf<Long, Double>()
        val before = world.foes.associate { it.id to it.pos }.toMutableMap()
        repeat(200) {
            rules.step(world, Input(aad = true, holdFire = true))
            if (it == 1) assertEquals(listOf(second, third), world.pushers(), "The two nearest")
            for (foe in world.foes) {
                fastest.merge(foe.id, distance(before.getValue(foe.id), foe.pos), ::maxOf)
                before[foe.id] = foe.pos
            }
            for (who in world.near()) arrived.getOrPut(who) { headingOf(world.foe(who)!!.pos - place) }
        }
        assertEquals(setOf(second, third), arrived.keys)
        assertTrue(abs(turn(arrived.getValue(second), arrived.getValue(third))) >= 40 * PI / 180, "They come from two sides")
        assertEquals(4.0 / 30, fastest.getValue(second), 1e-9, "At his own speed")
        assertTrue(world.pushers().isEmpty(), "Both are there")
        // They sleep now, so they do not see him again.
        for (foe in world.foes) Senses.of(world)[foe].asleep = true
        assertTrue(world.foes.maxOf { Senses.of(world)[it].lastSeenTick!! } < checkNotNull(Pressure.of(world).lastPush))
        repeat(600) {
            rules.step(world, Input(aad = true, holdFire = true))
            assertTrue(world.pushers().isEmpty(), "Once until they see him again")
        }
    }

    @Test
    fun `Flank · nobody pushes alone, on hold, or instead of a grenade`() {
        fun pushes(world: World, change: World.() -> Unit = {}): Boolean {
            var any = false
            world.duck(260) {
                change()
                any = any || pushers().isNotEmpty()
            }
            return any
        }
        assertTrue(pushes(crew(47.0, 53.0)))
        assertTrue(!pushes(crew(50.0)), "One man alone")
        assertTrue(!pushes(crew(47.0, 53.0)) { Pressure.of(this).hold = true }, "Told to hold")
        assertTrue(!pushes(crew(47.0, 53.0)) { fighterOf(this, foes[0]).holds = true }, "One of them covers the other")
        assertTrue(!pushes(crew(47.0, 53.0, kind = FoeKind.PEHREDAR)), "Only the men of the line")

        // Low walls keep the third man where he is, in range of the soldier.
        fun armed() = crew(47.0, 53.0).also { it.man(50.0, 30.0, FoeKind.GOLABAAZ).heading = PI; it.pen(Vec2(50.0, 30.0)) }
        assertTrue(!pushes(armed()), "He throws, and nobody runs into that")
        assertTrue(pushes(armed()) { Pressure.of(this).used[foes[2].id] = 3 }, "He has none left")
    }

    @Test
    fun `Flank · a push ends when he sees the soldier elsewhere, and one man goes on alone`() {
        fun start() = crew(47.0, 53.0).also { it.duck(200) }
        val left = start()
        assertEquals(2, left.pushers().size)
        left.soldier.pos = Vec2(50.0, 64.0)
        repeat(60) { rules.step(left, Input(holdFire = true)) }
        assertEquals(emptyList(), left.pushers())

        val alone = start()
        alone.foes[0].hp = 0.0
        val other = alone.foes[1].id
        val near = mutableSetOf<Long>()
        repeat(200) {
            rules.step(alone, Input(aad = true, holdFire = true))
            near += alone.near()
        }
        assertEquals(setOf(other), near)
    }

    @Test
    fun `Flank · without cover near him they push into the open`() {
        val world = crew(47.0, 53.0, rocks = emptyList())
        val arrived = mutableMapOf<Long, Vec2>()
        world.duck(600) { for (who in pushers()) if (distance(foe(who)!!.pos, place) <= 8.5) arrived[who] = foe(who)!!.pos }
        assertEquals(2, arrived.size)
        val (one, other) = arrived.values.toList()
        assertTrue(abs(turn(headingOf(one - place), headingOf(other - place))) >= 30 * PI / 180, "From two sides: $one and $other")
        for (at in listOf(one, other)) assertTrue(lineOfSight(world, at, Stance.STAND.row.eyes, place, Stance.CROUCH.row.eyes), "The wall no longer hides the soldier from $at")
    }

    @Test
    fun `Flank · a push that finds no way leaves nobody standing idle`() {
        val world = crew(47.0, 53.0, rocks = emptyList())
        // Walls that nobody climbs, all round the soldier.
        for (side in listOf(-12.0, 11.4)) {
            world.piece(CoverKind.SANDBAG_WALL, 38.0, 50.0 + side, 62.0, 50.6 + side)
            world.piece(CoverKind.SANDBAG_WALL, 50.0 + side, 38.0, 50.6 + side, 62.0)
        }
        world.duck(300)
        assertEquals(emptyList(), world.pushers())
        val before = world.foes.map { it.pos }
        repeat(200) { rules.step(world, Input(aad = true, holdFire = true)) }
        assertTrue(world.foes.zip(before).all { (foe, at) -> foe.pos != at }, "They search again")
    }

    @Test
    fun `Flank · a push waits for the last grenade to burst`() {
        val world = crew(47.0, 53.0).also { it.man(50.0, 30.0, FoeKind.GOLABAAZ).heading = PI; it.pen(Vec2(50.0, 30.0)) }
        Pressure.of(world).used[world.foes[2].id] = 2
        var burst = false
        world.duck(500) {
            burst = burst || events.any { it is Exploded }
            if (!burst) assertEquals(emptyList(), pushers())
        }
        assertTrue(burst && Pressure.of(world).lastPush != null)
    }

    @Test
    fun `Flank · whoever has pushed fights from there and not from his old cover`() {
        val world = crew(rocks = listOf(43.0 to 46.0, 55.5 to 46.0, 46.0 to 37.0, 53.0 to 37.0)).also {
            for (x in listOf(46.0, 54.0)) it.man(x, 34.0).heading = PI
        }
        val gone = mutableSetOf<Long>()
        repeat(700) {
            // Later he looks over the wall again, which keeps them in the fight.
            rules.step(world, Input(aad = it >= 60 && it !in 250..262, holdFire = true))
            gone += world.near()
            // From where they were it is more than 13 m.
            for (who in gone) assertTrue(distance(world.foe(who)!!.pos, place) <= 10.0, "He went back to ${world.foe(who)!!.pos}")
        }
        assertEquals(2, gone.size)
    }

    @Test
    fun `Flank · nobody pushes right under his nose`() {
        val world = crew(47.0, 53.0, rocks = listOf(43.0 to 46.0, 49.0 to 45.2, 55.5 to 46.0))
        world.duck(190)
        val goals = Pressure.of(world).pushes.values.map { it.at }
        assertTrue(goals.size == 2 && goals.all { distance(it, place) >= 6.0 }, "$goals")
    }

    @Test
    fun `Flank · nobody throws while two men push`() {
        val world = crew(rocks = emptyList())
        while (world.foes.count { grenadesLeft(world, it) == 1 } < 2) {
            world.foes.removeAll { grenadesLeft(world, it) == 0 }
            world.man(if (world.foes.isEmpty()) 47.0 else 53.0, 16.0).heading = PI
        }
        world.foes.removeAll { grenadesLeft(world, it) == 0 }
        var most = 0
        repeat(500) {
            // At first a building stands between them and the soldier, so they cannot throw. It is too far off to be cover for them.
            if (it == 62) world.piece(CoverKind.BRICK_WALL, 40.0, 33.0, 60.0, 33.4)
            val pushed = world.pushers().size
            rules.step(world, Input(aad = it >= 60, holdFire = true))
            most = maxOf(most, pushed)
            if (pushed > 0) assertTrue(world.events.none { event -> event is Tell && event.act == Act.THROW }, "Tick ${world.tick}: he runs with his arm back")
        }
        assertEquals(2, most)
    }

    @Test
    fun `Flank · a pusher whose place is taken stops at once`() {
        val world = crew(47.0, 53.0, rocks = emptyList())
        world.duck(170)
        world.runUntil { pushers().size == 2 }
        val (who, spot) = Pressure.of(world).pushes.entries.first()
        world.piece(CoverKind.BOULDER, spot.at.x - 1.0, spot.at.y - 1.0, spot.at.x + 1.0, spot.at.y + 1.0)
        repeat(2) { rules.step(world, Input(aad = true, holdFire = true)) }
        assertEquals(world.foes.map { it.id } - who, world.pushers())
    }

    private fun World.runUntil(done: World.() -> Boolean) {
        repeat(300) { if (!done()) rules.step(this, Input(aad = true, holdFire = true)) }
        assertTrue(done(), "It never happened")
    }

    @Test
    fun `Flank · two men who found no place try again after a pause`() {
        val world = crew(47.0, 53.0, rocks = emptyList())
        world.duck(230) {
            // Once they lost him, boulders lie on the whole ring in which they could stand.
            if (tick == 70L) for (bearing in 0 until 360 step 10) (place + forward(bearing * PI / 180) * 7.0).let { addCover(CoverKind.BOULDER, Shape.Circle(it.x, it.y, 0.9)) }
        }
        val first = checkNotNull(Pressure.of(world).lastTry)
        assertEquals(null, Pressure.of(world).lastPush)
        world.duckOn(240)
        assertEquals(first + 240, Pressure.of(world).lastTry)
    }

    @Test
    fun `Flank · each pusher goes by what he saw himself`() {
        val known = Vec2(50.0, 50.0)
        val other = Vec2(52.0, 50.0)
        fun spot(from: Vec2, bearing: Double) = (from + forward(bearing * PI / 180) * 7.9).let { Spot(cover = 1, it, it) }
        assertEquals(spot(known, 0.0) to spot(other, 90.0), pushSpots(known, listOf(spot(known, 0.0)), other, listOf(spot(other, 90.0))))
        assertEquals(null, pushSpots(known, listOf(spot(known, 0.0)), known, listOf(spot(other, 90.0))), "From the first man's place it is too far")
        val far = Vec2(54.0, 50.0)
        assertEquals(null, pushSpots(known, listOf(spot(known, 0.0)), far, listOf(spot(far, 30.0))), "30 degrees apart, each from the place he remembers")

        val world = crew(47.0, 53.0, rocks = emptyList())
        for (foe in world.foes) Pressure.of(world).used[foe.id] = 1
        repeat(300) {
            // One man falls asleep, and the soldier walks on before he ducks.
            Senses.of(world)[world.foes[0]].asleep = it in 50..200
            rules.step(world, Input(mx = if (it in 50..70) 1.0 else 0.0, aad = it >= 80, holdFire = true))
            val pushes = Pressure.of(world).pushes
            if (pushes.isNotEmpty()) {
                val seen = world.foes.map { foe -> Senses.of(world)[foe].lastSeen!! }
                assertTrue(distance(seen[0], seen[1]) > 1.0)
                for ((foe, place) in world.foes.zip(seen)) assertEquals(7.0, distance(pushes.getValue(foe.id).at, place), 1e-9)
                return
            }
        }
        error("Nobody pushed")
    }

    private fun World.duckOn(ticks: Int) = repeat(ticks) { rules.step(this, Input(aad = true, holdFire = true)) }

    /** The first of two men who push, and where he goes. */
    private fun World.firstPusher(): Pair<Long, Spot> {
        // Nobody has a grenade left, or he would throw.
        for (foe in foes) Pressure.of(this).used[foe.id] = 1
        duck(60)
        runUntil { pushers().size == 2 }
        return Pressure.of(this).pushes.entries.first().toPair()
    }

    @Test
    fun `Flank · the first man takes the cover on his own side`() {
        val world = crew(47.0, 53.0, rocks = listOf(43.0 to 46.0, 49.0 to 43.0, 55.5 to 46.0, 49.0 to 56.0, 43.0 to 54.0, 55.5 to 54.0))
        val spot = world.firstPusher().second
        assertTrue(spot.at.y < 50, "He comes from the north and goes to ${spot.at}")
    }

    @Test
    fun `Flank · a soldier who shifts a little does not stop the push`() {
        val world = crew(47.0, 53.0, rocks = emptyList())
        val (who, spot) = world.firstPusher()
        world.soldier.pos = place + (place - spot.at) * (1.8 / distance(place, spot.at))
        repeat(10) { rules.step(world, Input(holdFire = true)) }
        val known = checkNotNull(quarry(world, checkNotNull(world.foe(who)))).at
        assertTrue(distance(known, spot.at) in 8.1..9.9, "He has seen the shift: ${distance(known, spot.at)}")
        assertTrue(who in world.pushers())
    }

    @Test
    fun `Flank · whoever has pushed holds the place he ran to`() {
        val world = crew(47.0, 53.0, rocks = listOf(43.0 to 46.0, 49.0 to 43.0, 55.5 to 46.0))
        val (who, spot) = world.firstPusher()
        world.runUntil { who !in pushers() }
        assertEquals(spot, fighterOf(world, checkNotNull(world.foe(who))).spot)
    }

    @Test
    fun `Flank · whom the squad has in the line pushes, whatever his kind, and the others do not`() {
        val rushers = crew(47.0, 53.0, kind = FoeKind.DHAAVA)
        for (foe in rushers.foes) fighterOf(rushers, foe).role = SquadRole.LINE
        rushers.duck(200)
        assertEquals(2, rushers.pushers().size)

        val riflemen = crew(47.0, 53.0)
        riflemen.duck(200)
        val (one, other) = riflemen.pushers()
        fighterOf(riflemen, riflemen.foe(one)!!).role = SquadRole.FLANK
        val before = riflemen.foe(one)!!.pos
        riflemen.duckOn(1)
        assertEquals(listOf(other), riflemen.pushers(), "He leaves the push")
        assertEquals(true, Pressure.of(riflemen).flanks[one]?.runs, "to go round")
        assertTrue(distance(before, riflemen.foe(one)!!.pos) <= 4.0 / 30 + 1e-9, "One step in a tick")
    }
}

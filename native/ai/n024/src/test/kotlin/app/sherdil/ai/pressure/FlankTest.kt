package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Path
import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.abs
import app.sherdil.rules.turn
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

internal fun degrees(angle: Double) = angle * PI / 180

class FlankTest {
    @Test
    fun `Flank · front arc and roles`() {
        val at = Vec2(40.0, 30.0)
        val east = degrees(90.0)
        assertTrue(inFrontArc(at, east, Vec2(50.0, 30.0)), "East is ahead")
        assertFalse(inFrontArc(at, east, Vec2(30.0, 30.0)), "West is behind")
        assertFalse(inFrontArc(at, east, Vec2(40.0, 20.0)), "North is beside")

        // The last three arcs cross a place where headings start again.
        for (facing in listOf(east, 0.0, degrees(350.0), degrees(179.0), degrees(-179.0))) {
            fun ahead(off: Double) = inFrontArc(at, facing, at + forward(facing + degrees(off)) * 10.0)
            for (off in listOf(0.0, 20.0, 59.0, -59.0)) assertTrue(ahead(off), "$off degrees off $facing")
            for (off in listOf(61.0, -61.0, 180.0)) assertFalse(ahead(off), "$off degrees off $facing")
            assertTrue(inFrontArc(at, facing, at), "Nobody stands behind a man in his own place")
        }

        // Whom this phase sends round, and whom it sends straight in.
        fun kinds(role: SquadRole) = FoeKind.entries.filter { it.squad == role }
        assertEquals(listOf(FoeKind.DHAAVA), kinds(SquadRole.FLANK))
        assertEquals(listOf(FoeKind.BANDOOKCHI), kinds(SquadRole.LINE))
    }

    /** Runs the whole game for some ticks and keeps every event with its tick. The act happens in the thinking stage. */
    private fun World.play(ticks: Int, act: World.(Long) -> Unit = {}): List<Pair<Long, Event>> {
        val rules = Rules.BASE.with(Stage.AI) { it.act(it.tick) }.withPressure()
        return (1..ticks).flatMap {
            val now = tick
            rules.step(this, Input(holdFire = true))
            events.map { event -> now to event }
        }
    }

    private inline fun <reified T : Event> List<Pair<Long, Event>>.ticks() = filter { it.second is T }.map { it.first }

    private fun Vec2.isFree(world: World) = this in world.size && world.cover.none { this in it.shape }

    @Test
    fun `Flank · the grenade lands and warns`() {
        val target = Vec2(50.0, 30.0)
        val hand = Vec2(50.0, 10.0)
        val world = field(Vec2(50.0, 90.0))
        val events = world.play(150) { now ->
            if (now == 10L) throwGrenade(this, by = 5, hand, target)
            if (now == 17L) throwGrenade(this, by = 6, hand, Vec2(20.0, 30.0))
            if (now == 10L + 26) assertTrue(distance(Pressure.of(this).grenades[0].at(now), target) > 0.7, "Still in the air")
        }
        val first = field(Vec2(50.0, 90.0))
        first.play(20) { now -> if (now == 10L) throwGrenade(this, by = 5, hand, target) }
        val twin = first.copy()
        assertEquals(first.play(100), twin.play(100), "A copy made in mid-flight brings the same beeps and the same burst")

        val danger = events.map { it.second }.filterIsInstance<Danger>()
        assertEquals(listOf(10L, 17L), events.ticks<Danger>(), "The circle shows as soon as he throws")
        assertTrue(distance(danger[0].at, target) in 0.01..1.5)
        assertEquals(6.0, danger[0].radius)
        assertEquals((1..6).flatMap { listOf(10L + 15 * it, 17L + 15 * it) }.sorted(), events.ticks<Beep>().sorted(), "A beep every half second")
        assertEquals(listOf(115L, 122L), events.ticks<Exploded>(), "Each bursts once, three and a half seconds after its own throw")
        assertEquals(danger.map { Exploded(it.by, it.at, 6.0, it.thrownTick) }, events.map { it.second }.filterIsInstance<Exploded>())
        assertEquals(listOf(5L to 10L, 6L to 17L), danger.map { it.by to it.thrownTick })
        assertTrue(Pressure.of(world).grenades.isEmpty())

        val grenade = Grenade(by = 5, hand, target, thrownTick = 10)
        assertEquals(listOf(hand, target, target), listOf(10L, 37L, 90L).map(grenade::at), "It lands after 0.9 seconds and lies there")
        assertEquals(Vec2(50.0, 10.0 + 20.0 * 26 / 27), grenade.at(36))
        val numbers = Regex("[0-9.]*[0-9]").findAll(row("throwables", "frag")["effect"].asString).map { it.value.toDouble() }.toList()
        assertEquals(listOf(Frag.DAMAGE, 0.0, Frag.RADIUS, Frag.FUSE_SECONDS, 3.0, Frag.NOISE), numbers)
    }

    @Test
    fun `Flank · a grenade never lands in a wall or off the map`() {
        for ((name, target) in listOf("corner" to Vec2(0.2, 0.2), "sandbags" to Vec2(50.0, 30.4), "gap" to Vec2(50.0, 30.4))) {
            val metres = (1L..300L).map { seed ->
                val world = field(seed = seed)
                world.piece(CoverKind.SANDBAG_WALL, 45.0, 29.0, 55.0, 30.0)
                if (name == "gap") world.piece(CoverKind.SANDBAG_WALL, 45.0, 30.6, 55.0, 33.0)
                throwGrenade(world, by = 5, Vec2(50.0, 10.0), target)
                val landing = Pressure.of(world).grenades.single().landing
                assertTrue(landing.isFree(world), "$name, seed $seed: $landing")
                distance(landing, target)
            }
            assertTrue(metres.max() in 1.3..1.5, "$name scatters up to ${metres.max()} m")
        }
    }

    /** A grenade bursts here in the next tick. It answers with what that tick brought. */
    private fun World.burst(at: Vec2): List<Event> {
        Pressure.of(this).live += Grenade(by = 77, at, at, thrownTick = tick - 105)
        return play(1).map { it.second }
    }

    /** What a burst at a place takes from a man without armour at 50, 30. */
    private fun harm(at: Vec2, stance: Stance = Stance.STAND, cover: World.() -> Unit = {}): Double {
        val world = field(Vec2(90.0, 90.0))
        val man = world.man(50.0, 30.0, FoeKind.DHAAVA)
        man.hp = 1000.0
        man.stance = stance
        // Left to himself he would stand up first.
        mindOf(world, man).taken = true
        world.cover()
        world.burst(at)
        return 1000 - man.hp
    }

    @Test
    fun `Flank · blast falls off and cover stops it`() {
        for ((metres, damage) in listOf(0.0 to 150.0, 3.0 to 75.0, 5.0 to 25.0, 5.99 to 0.25, 6.0 to 0.0, 6.01 to 0.0)) {
            assertEquals(damage, harm(Vec2(50.0 + metres, 30.0)), 1e-9, "$metres metres away")
        }

        fun wall(kind: CoverKind): World.() -> Unit = { piece(kind, 45.0, 28.6, 55.0, 29.2) }
        val beyond = Vec2(50.0, 27.0)
        for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH, CoverKind.BERM, CoverKind.WRECK)) {
            assertEquals(0.0, harm(beyond, Stance.CROUCH, wall(kind)), "Behind a ${kind.id}")
            assertEquals(75.0, harm(Vec2(50.0, 33.0), Stance.CROUCH, wall(kind)), 1e-9, "On his own side of a ${kind.id}")
        }
        for (kind in listOf(CoverKind.TIN_SHEET, CoverKind.CRATE, CoverKind.HUT_WALL)) {
            assertEquals(37.5, harm(beyond, Stance.CROUCH, wall(kind)), 1e-9, "Half gets through a ${kind.id}")
        }
        assertEquals(0.0, harm(Vec2(50.0, 28.0), cover = wall(CoverKind.SANDBAG_WALL)), "Low sandbags stop a blast that lies against them")
        assertEquals(37.5, harm(Vec2(50.0, 25.5), cover = wall(CoverKind.SANDBAG_WALL)), 1e-9, "A standing man shows above low sandbags")
        assertEquals(0.0, harm(Vec2(50.0, 25.5), Stance.CROUCH, wall(CoverKind.SANDBAG_WALL)), "Until he ducks")
    }

    @Test
    fun `Flank · one blast hurts everyone near it and can end the run at once`() {
        val world = field(Vec2(50.0, 50.0))
        // The second difficulty halves a blast of 150, so an unhurt man would live.
        world.soldier.hp = 70.0
        val near = world.man(52.0, 50.0)
        val thrower = world.man(48.0, 50.0, FoeKind.GOLABAAZ)
        val dead = world.man(50.0, 51.0).also { it.hp = 0.0 }
        Pressure.of(world).live += Grenade(thrower.id, world.soldier.pos, world.soldier.pos, thrownTick = -104)
        assertEquals(emptyList(), world.play(1).map { it.second }.filterIsInstance<Event.Hit>(), "Not a tick early")
        val events = world.play(1).map { it.second }
        val hits = events.filterIsInstance<Event.Hit>()
        assertEquals(setOf(world.soldier.id, near.id, thrower.id), hits.map { it.target }.toSet())
        assertEquals(hits.size, hits.distinctBy { it.target }.size)
        for (hit in hits) assertEquals(listOf(thrower.id, Cause.BLAST, null, world.soldier.pos), listOf(hit.who, hit.cause, hit.weapon, hit.from))
        assertEquals(0.0, dead.hp)
        assertTrue(events.indexOfFirst { it is Exploded } in 0 until events.indexOf(hits[0]), "The burst comes before its hits")
        assertTrue(Event.Noise(thrower.id, world.soldier.pos, 150.0) in events)
        assertEquals(Status.LOST, world.status, "He dies in the tick of the burst")
        assertEquals(1, events.count { it is Exploded })
    }

    @Test
    fun `Flank · a blast spares civilians and nobody else`() {
        for (soldierThrows in listOf(true, false)) {
            val world = field(Vec2(90.0, 90.0))
            val gaveUp = world.man(53.0, 50.0, FoeKind.DHAAVA).also { it.surrendered = true }
            world.civilians += Civilian(500, Vec2(50.0, 50.0))
            val by = if (soldierThrows) world.soldier.id else world.man(10.0, 10.0).id
            Pressure.of(world).live += Grenade(by, Vec2(50.0, 50.0), Vec2(50.0, 50.0), thrownTick = -105)
            val hit = world.play(1).map { it.second }.filterIsInstance<Event.Hit>().single()
            assertEquals(listOf(gaveUp.id, by), listOf(hit.target, hit.who), "The man who gave up is hurt, and the thrower answers for it")
            assertEquals(15.0, gaveUp.hp, 1e-9)
            assertEquals(Vec2(50.0, 50.0), world.civilians.single().pos)
        }
    }

    /** Whether a flanker could stand here to surprise a man last seen at a place, facing this way. */
    private fun World.surprises(goal: Vec2, known: Vec2, facing: Double) = !inFrontArc(known, facing, goal) &&
        distance(known, goal) in 8.0..12.0 && gridOf(this).clear(goal, goal) && gridOf(this).isOpen(goal.x.toInt(), goal.y.toInt())

    @Test
    fun `Flank · the goal is outside the front arc`() {
        val known = Vec2(50.0, 50.0)
        var found = 0
        for (seed in 1L..50L) {
            val world = field(seed = seed)
            val rng = Rng(seed)
            repeat(60) {
                val at = Vec2(rng.between(30.0, 70.0), rng.between(30.0, 70.0))
                if (distance(at, known) > 3.0) world.addCover(CoverKind.BOULDER, Shape.Circle(at.x, at.y, rng.between(0.5, 1.5)))
            }
            val facing = rng.between(-PI, PI)
            val goal = flankGoal(world, Vec2(rng.between(5.0, 95.0), rng.between(5.0, 95.0)), known, facing) ?: continue
            found++
            assertTrue(world.surprises(goal, known, facing), "Seed $seed: $goal")
        }
        assertTrue(found >= 45, "Only $found of 50 layouts had a goal")
    }

    @Test
    fun `Flank · two rushers keep an elbow apart`() {
        val known = Vec2(50.0, 50.0)
        val from = Vec2(70.0, 45.0)
        val beside = assertNotNull(flankGoal(field(), from, known, 0.0)) + Vec2(0.0, 1.0)
        val goal = assertNotNull(flankGoal(field(), from, known, 0.0, listOf(beside)))
        assertTrue(distance(goal, beside) >= 1.5, "$goal")
    }

    @Test
    fun `Flank · the goal is a place from which he sees the soldier`() {
        // A high wall runs past the soldier. The nearest places at his side lie behind it.
        val world = field().also { it.piece(CoverKind.STONE_WALL_HIGH, 20.0, 51.0, 80.0, 51.6) }
        val known = Vec2(50.0, 50.0)
        val goal = assertNotNull(flankGoal(world, Vec2(60.0, 65.0), known, PI))
        assertTrue(goal.y < 51 && !inFrontArc(known, PI, goal), "$goal")
        // With walls all round there is no such place, so any other will do.
        for (y in listOf(48.0, 51.0)) world.piece(CoverKind.STONE_WALL_HIGH, 48.0, y, 52.0, y + 0.6)
        for (x in listOf(47.4, 52.0)) world.piece(CoverKind.STONE_WALL_HIGH, x, 48.0, x + 0.6, 51.6)
        assertNotNull(flankGoal(world, Vec2(60.0, 65.0), known, PI))
    }

    @Test
    fun `Flank · he takes the shorter way round, or a goal behind cover`() {
        val known = Vec2(50.0, 50.0)
        val right = Vec2(60.0, 30.0)
        fun goal(from: Vec2 = right, cover: World.() -> Unit = {}) = field().run { cover(); flankGoal(this, from, known, facing = 0.0) }
        fun place(off: Double, metres: Double = 10.0) = known + forward(degrees(off)) * metres
        fun World.boulder(at: Vec2, r: Double) = addCover(CoverKind.BOULDER, Shape.Circle(at.x, at.y, r))

        assertEquals(place(75.0), goal(), "On his own side")
        assertEquals(place(-75.0), goal(Vec2(40.0, 30.0)))
        assertEquals(place(180.0), goal(Vec2(50.0, 90.0)), "He is behind already")
        assertEquals(place(90.0), goal { boulder(place(75.0), 1.0) }, "The nearest place is taken by a boulder")

        assertEquals(place(120.0), goal { boulder(place(120.0, 8.6), 0.8) }, "Cover hides him there")
        assertEquals(place(75.0), goal { boulder(place(120.0, 11.4), 0.8) }, "Cover behind him hides nothing")
        assertEquals(place(75.0), goal { boulder(place(120.0, 5.0), 0.8) }, "Cover far from the goal is no cover for a fight")

        assertEquals(null, goal { repeat(40) { boulder(place(it * 9.0), 1.5) } }, "A ring of boulders leaves no place")
        assertEquals(null, flankGoal(field(), right, Vec2(5.0, 5.0), degrees(135.0)), "Only the edge of the map is behind him")

        val moved = field().also { it.soldier.pos = Vec2(80.0, 80.0); it.soldier.heading = PI }
        assertEquals(place(75.0), flankGoal(moved, right, known, facing = 0.0), "He cannot know that the soldier has left")
    }

    /** The soldier stands behind a long row of sandbags to his north. */
    private fun sandbags(vararg foes: Vec2) = field().also {
        for (foe in foes) it.man(foe.x, foe.y)
        it.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
    }

    /** Holds these controls for some ticks. The button ducks him while it is held. */
    private fun World.hold(ticks: Int, button: Boolean = true, east: Double = 0.0) = repeat(ticks) {
        Rules.BASE.withPressure().step(this, Input(mx = east, aad = button, holdFire = true))
    }

    @Test
    fun `Flank · ducked time counts and resets`() {
        for (foes in listOf(emptyList(), listOf(Vec2(45.0, 20.0), Vec2(55.0, 20.0)))) {
            val world = sandbags(*foes.toTypedArray())
            world.hold(195)
            assertEquals(195, duckedTicks(world), "Six and a half seconds with ${foes.size} foes")
        }

        // He is up from the sixth tick after he lets go, and down again at the fifth tick after he presses.
        val quick = sandbags().also { it.hold(100); it.hold(16, button = false); it.hold(20) }
        assertEquals(136, duckedTicks(quick), "Up for 15 ticks is a peek")
        val slow = sandbags().also { it.hold(100); it.hold(17, button = false); it.hold(20) }
        assertEquals(16, duckedTicks(slow), "Up for 16 ticks is not")
        assertEquals(0, duckedTicks(sandbags().also { it.hold(100); it.hold(60, button = false) }), "Standing")

        // Ducked he creeps 1.3 metres a second, so two metres take a little over 46 ticks.
        val creeping = sandbags().also { it.hold(100); it.hold(46, east = 1.0) }
        assertEquals(146, duckedTicks(creeping), "Two metres are the same place")
        creeping.hold(1, east = 1.0)
        assertEquals(1, duckedTicks(creeping), "Farther is another place")
        creeping.hold(30, east = 1.0)
        assertEquals(31, duckedTicks(creeping))
        assertEquals(31, duckedTicks(creeping.copy()), "A copy keeps the count")

        assertEquals(0, duckedTicks(field().also { it.hold(100) }), "There is nothing to duck behind")
        for (stance in listOf(Stance.CROUCH, Stance.PRONE)) {
            fun low(world: World) = duckedTicks(world.also { it.soldier.stance = stance; it.hold(100, button = false) })
            assertEquals(100, low(sandbags()), "$stance beside cover is as safe as ducked")
            assertEquals(0, low(field()), "$stance in the open is not")
            assertEquals(0, low(field().also { it.piece(CoverKind.SANDBAG_WALL, 45.0, 48.0, 55.0, 48.4) }), "$stance with cover 1.6 metres away")
        }
        assertEquals(0, duckedTicks(sandbags().also { it.hold(100, button = false) }), "Standing beside cover")
    }

    /**
     * The soldier stands up for two seconds, so the foes to his north see him, and then stays ducked at 50, 50.
     * It answers with every event and how many ticks after he ducked it came. He survives whatever happens to him.
     */
    private fun siege(world: World, ticks: Int, creep: IntRange = IntRange.EMPTY, shoot: World.(Long) -> Unit = {}, seen: Int = 60, ducked: World.(Long) -> Unit = {}): List<Pair<Long, Event>> {
        var tick = -seen.toLong()
        val rules = Rules.BASE.with(Stage.FIRE) { it.shoot(tick) }.withPressure()
        world.foes.forEach { it.heading = PI }
        world.soldier.hp = 1e9
        return buildList {
            while (tick < ticks) {
                if (tick >= 0) world.ducked(tick)
                rules.step(world, Input(mx = if (tick in creep) 1.0 else 0.0, aad = tick >= 0, holdFire = true))
                world.events.forEach { add(tick to it) }
                tick++
            }
        }
    }

    /** Who began to throw, and when. */
    private fun throwsAt(world: World, ticks: Int, creep: IntRange = IntRange.EMPTY, seen: Int = 60, ducked: World.(Long) -> Unit = {}): List<Pair<Long, Long>> =
        siege(world, ticks, creep, seen = seen, ducked = ducked).mapNotNull { (tick, event) -> (event as? Tell)?.takeIf { it.act == Act.THROW }?.let { it.who to tick } }

    private fun grenadiers(vararg at: Vec2) = sandbags().also { for (each in at) it.man(each.x, each.y, FoeKind.GOLABAAZ) }

    @Test
    fun `Flank · one man throws at six seconds`() {
        val far = Vec2(45.0, 25.0)
        val near = Vec2(55.0, 30.0)
        val world = grenadiers(far, near)
        val (first, second) = world.foes.map { it.id }
        assertEquals(listOf(second to 180L), throwsAt(world, 419), "The nearest, more than six seconds after the tick in which he last saw the soldier")
        val twin = world.copy()
        Rules.BASE.withPressure().step(twin, Input(aad = true, holdFire = true))
        assertTrue(twin.events.none { it is Tell }, "A copy remembers the pause")
        assertEquals(listOf(180L, 420L), throwsAt(grenadiers(far, near), 660).map { it.second }, "All of them share a pause of eight seconds")

        val twins = grenadiers(Vec2(45.0, 30.0), Vec2(55.0, 30.0)).also { it.foes.reverse() }
        assertEquals(first, throwsAt(twins, 200).single().first, "The lower id wins a tie, whatever the order of the list")
        assertEquals(1, throwsAt(grenadiers(Vec2(50.0, 20.0)), 200).size, "Thirty metres is in range")
        assertEquals(1, throwsAt(grenadiers(Vec2(50.0, 20.0)), 200, creep = 0..39).size, "He measures to the place he remembers")
        val fenced = grenadiers(Vec2(50.0, 19.9)).also { it.pen(it.foes[0].pos) }
        assertEquals(emptyList(), throwsAt(fenced, 200), "Farther is not, and he cannot come nearer")
        val close = grenadiers(Vec2(50.0, 42.5), far).also { it.pen(it.foes[0].pos) }
        assertEquals(close.foes[1].id, throwsAt(close, 200).single().first, "His own blast could reach the nearest")
        assertEquals(1, throwsAt(grenadiers(Vec2(50.0, 42.4)).also { it.pen(it.foes[0].pos) }, 200).size, "From a little farther he is safe")
        for (seen in listOf(6, 14)) {
            val glimpsed = grenadiers(near)
            assertTrue(siege(glimpsed, 400, seen = seen).none { it.second is Tell }, "He saw the soldier for a moment and is not in a fight")
            assertNotEquals(null, Senses.of(glimpsed)[glimpsed.foes[0]].lastSeen)
        }

        fun behind(kind: CoverKind) = throwsAt(grenadiers(far, near).also { world -> world.foes.forEach { world.pen(it.pos) } }, 200) { if (it == 0L) piece(kind, 52.0, 35.0, 58.0, 35.3) }.map { it.first }
        assertEquals(listOf(first), behind(CoverKind.HUT_WALL), "The nearest is in a hut, so the next one throws")
        assertEquals(listOf(second), behind(CoverKind.STONE_WALL_HIGH), "He throws over anything lower")

        fun none(why: String, world: World = grenadiers(near), creep: IntRange = IntRange.EMPTY, ducked: World.(Long) -> Unit = {}) =
            assertEquals(emptyList(), throwsAt(world, 400, creep, ducked = ducked), why)
        none("Dead", ducked = { foes[0].hp = 0.0 })
        none("Gave up", ducked = { foes[0].surrendered = true })
        none("Runs for an exit", ducked = { mindOf(this, foes[0]).out = true })
        none("Far from the action", ducked = { Senses.of(this)[foes[0]].far = true })
        none("Told to hold", ducked = { Pressure.of(this).hold = true })
        none("Never saw him", sandbags().also { it.man(50.0, 75.0, FoeKind.GOLABAAZ) })
        assertEquals(180L, throwsAt(grenadiers(near), 400, creep = 0..70).first().second, "He does not know that the soldier is three metres away by now")
        none("Lost him where nothing hides a man", field().also { it.man(near.x, near.y, FoeKind.GOLABAAZ) }, ducked = { Senses.of(this)[foes[0]].asleep = true })
        none("Carries none", sandbags().also { it.man(near.x, near.y, FoeKind.DHAAVA) })
        assertEquals(200L, throwsAt(grenadiers(near), 300) { Pressure.of(this).hold = it < 200 }.single().second, "The hold is over")
    }

    @Test
    fun `Flank · some riflemen carry a grenade`() {
        val world = field()
        repeat(2000) { world.man(50.0, 20.0) }
        fun carried(world: World) = world.foes.map { grenadesLeft(world, it) }
        val counts = carried(world)
        assertEquals(setOf(0, 1), counts.toSet())
        assertTrue(counts.sum() in 440..560, "One in four, not ${counts.sum()} of 2000")
        assertEquals(counts, carried(world.copy().also { it.rng.next() }), "A fight does not change who has one")
        assertNotEquals(counts, carried(field(seed = 8).also { other -> repeat(2000) { other.man(50.0, 20.0) } }), "Another run has others")
        assertEquals(3, grenadesLeft(world, world.man(50.0, 20.0, FoeKind.GOLABAAZ)))
        assertEquals(0, grenadesLeft(world, world.man(50.0, 20.0, FoeKind.PEHREDAR)))
        assertTrue("Carries 3 frags" in row("enemies", "golabaaz")["does"].asString)
    }

    @Test
    fun `Flank · a hit in the wind up drops it`() {
        val place = Vec2(55.0, 30.0)
        fun grenadesOf(shoot: World.(Long) -> Unit): List<Danger> {
            val world = grenadiers(place)
            val events = siege(world, 400, shoot = shoot)
            val dangers = events.map { it.second }.filterIsInstance<Danger>()
            assertEquals(dangers.map { it.thrownTick + 105 - 60 }, events.ticks<Exploded>(), "Each burns for three and a half seconds")
            assertEquals(3 - dangers.size, grenadesLeft(world, world.foes[0]))
            return dangers
        }
        fun World.graze(damage: Double = 1.0) = applyHit(this, Hit(foes[0].id, damage, Cause.BULLET, soldier.pos, by = 0, Weapon.INSAS))

        val thrown = grenadesOf {}.single()
        assertEquals(180L + 36 + 60, thrown.thrownTick, "It leaves his hand after 1.2 seconds")
        assertTrue(distance(thrown.at, Vec2(50.0, 50.0)) <= 1.5)
        assertEquals(thrown, grenadesOf { if (it == 180L + 36) graze() }.single(), "A hit as it leaves his hand comes too late")
        val aside = grenadesOf { if (it == 199L) applyHit(this, Hit(soldier.id, 1.0, Cause.BULLET, foes[0].pos, by = foes[0].id, Weapon.AK)) }
        assertEquals(thrown, aside.single(), "Only a hit on the man himself stops him")

        for (late in listOf(0L, 18L, 35L)) for (damage in listOf(1.0, 1000.0)) {
            val dropped = grenadesOf { if (it == 180 + late) repeat(2) { graze(damage) } }.single()
            assertEquals(listOf(place, 240 + late), listOf(dropped.at, dropped.thrownTick), "Hit for $damage after $late ticks")
        }
        assertEquals(1, grenadesOf { if (it == 179L) graze() }.size, "A hit before he starts changes nothing")
        assertEquals(emptyList(), grenadesOf { if (it == 200L) foes[0].surrendered = true }, "A man who gives up does not throw")
        assertEquals(emptyList(), grenadesOf {
            if (it == 200L) mindOf(this, foes[0]).out = true
            if (it == 205L) graze()
        }, "Neither does one who runs away, and he drops nothing either")
        assertEquals(emptyList(), grenadesOf { if (it == 200L) Senses.of(this)[foes[0]].far = true })
        assertEquals(1, grenadesOf { if (it == 200L) Pressure.of(this).hold = true }.size, "A throw that has begun is finished")

        val crept = grenadiers(place)
        val left = siege(crept, 217, creep = 181..300).map { it.second }.filterIsInstance<Danger>().single()
        assertEquals(place, crept.foes[0].pos, "With his arm back he stands still, wherever the soldier goes")
        assertTrue(distance(left.at, Vec2(50.0, 50.0)) <= 1.5, "He throws where he saw the soldier, not where the soldier crept to")
    }

    @Test
    fun `Flank · a man who can throw does not walk into his own blast`() {
        val place = Vec2(50.0, 33.0)
        val world = grenadiers(place, Vec2(60.0, 33.0))
        assertEquals(listOf(180L, 420L), throwsAt(world, 500).map { it.second })
        assertEquals(place, world.foes[0].pos)

        // Rocks lie within the reach of a grenade, and the shorter he saw the soldier the later he sets off for one.
        for (seen in 20..60 step 10) {
            val rocks = sandbags()
            for (x in listOf(44.0, 49.0, 54.0)) rocks.piece(CoverKind.ROCK, x, 44.0, x + 2, 45.0)
            val thrower = rocks.man(50.0, 33.0, FoeKind.GOLABAAZ)
            var nearest = 99.0
            val events = siege(rocks, 400, seen = seen) { nearest = minOf(nearest, distance(thrower.pos, soldier.pos)) }.map { it.second }
            if (seen == 20) assertTrue(events.any { it is Exploded }) else assertTrue(nearest < 7.0, "He goes to a rock: $nearest m")
            assertTrue(events.none { it is Event.Hit && it.target == thrower.id }, "Seen for $seen: a grenade of his hits him")
        }

        // Just far enough away, he throws his last one and must not go to look before it bursts.
        val last = grenadiers(Vec2(50.0, 42.3))
        val near = last.foes[0]
        Pressure.of(last).used[near.id] = 2
        val waits = near.pos
        val bursts = siege(last, 400) { if (Pressure.of(this).grenades.isNotEmpty()) assertEquals(waits, near.pos, "Tick $tick") }.ticks<Exploded>()
        assertEquals(1, bursts.size)
        assertNotEquals(waits, near.pos, "Then he goes to look")
    }

    @Test
    fun `Flank · with his arm back he neither walks nor fires`() {
        val world = grenadiers(Vec2(55.0, 30.0))
        val man = world.foes[0]
        val rules = Rules.BASE.withPressure()
        man.heading = PI
        world.soldier.hp = 1e9
        // Five ticks after each warning the soldier stands up in his sight, until the grenade has left.
        var warned: Long? = null
        var at = man.pos
        var throws = 0
        var shots = 0
        repeat(960) {
            val up = it < 60 || warned.let { since -> since != null && world.tick > since + 5 }
            // He looks elsewhere when the warning comes, and turns back to throw.
            if (warned == null && throws == 0 && it > 60) man.heading = 0.0
            rules.step(world, Input(aad = !up, holdFire = true))
            val fires = world.events.count { event -> event is Event.Shot && event.who == man.id }
            shots += fires
            if (warned != null) {
                assertEquals(at, man.pos, "Tick ${world.tick}")
                assertEquals(0, fires, "Tick ${world.tick}")
            }
            if (world.events.any { event -> event is Tell && event.act == Act.THROW }) {
                warned = world.tick
                at = man.pos
            }
            if (world.events.any { event -> event is Danger }) {
                assertTrue(abs(turn(man.heading, headingOf(Vec2(50.0, 50.0) - man.pos))) < 1e-6, "He faces the place he throws at")
                warned = null
                throws++
            }
        }
        assertEquals(3, throws)
        assertTrue(shots > 0, "He fires before and after")
    }

    @Test
    fun `Flank · three grenades are all he has`() {
        val world = grenadiers(Vec2(55.0, 30.0))
        val events = siege(world, 1500)
        assertEquals(listOf(216L, 456L, 696L), events.ticks<Danger>())
        assertEquals(0, grenadesLeft(world, world.foes[0]))
    }

    @Test
    fun `Flank · a copy made in the wind up throws alike and counts its own grenades`() {
        val world = grenadiers(Vec2(55.0, 30.0))
        siege(world, 440)
        val twin = world.copy()
        val rules = Rules.BASE.withPressure()
        fun World.play() = (1..400).flatMap {
            rules.step(this, Input(aad = true, holdFire = true))
            events.toList()
        }
        val events = world.play()
        assertEquals(2, grenadesLeft(twin, twin.foes[0]), "The copy has not thrown yet")
        assertEquals(events, twin.play())
        assertEquals(listOf(0, 0), listOf(world, twin).map { grenadesLeft(it, it.foes[0]) })
    }

    @Test
    fun `Flank · two men push from different sides`() {
        val known = Vec2(50.0, 50.0)
        fun spot(bearing: Double, metres: Double = 6.0) = (known + forward(degrees(bearing)) * metres).let { Spot(cover = 1, it, it) }
        fun push(first: List<Spot>, second: List<Spot>) = pushSpots(known, first, known, second)

        assertEquals(spot(0.0) to spot(41.0), push(listOf(spot(0.0)), listOf(spot(39.0), spot(41.0))), "At least 40 degrees apart")
        assertEquals(spot(41.0) to spot(0.0), push(listOf(spot(41.0)), listOf(spot(0.0))), "To either side")
        assertEquals(null, push(listOf(spot(359.0)), listOf(spot(1.0), spot(38.0))), "Two degrees apart across north")
        assertEquals(spot(-20.0) to spot(25.0), push(listOf(spot(0.0), spot(-20.0)), listOf(spot(25.0))), "The first gives way when his best place leaves none for the second")
        assertEquals(spot(0.0, 7.9) to spot(90.0), push(listOf(spot(180.0, 8.1), spot(0.0, 7.9)), listOf(spot(90.0))), "Within eight metres")
        assertEquals(null, push(listOf(spot(0.0)), listOf(spot(90.0, 8.1))), "The second man as well")
        assertEquals(null, push(listOf(spot(0.0)), emptyList()), "Nobody pushes alone")
    }

    /** Places every quarter of a metre along the way. */
    private fun Path.places() = points.zipWithNext { a, b -> (0..(distance(a, b) * 4).toInt()).map { between(a, b, it / (distance(a, b) * 4)) } }.flatten()

    @Test
    fun `Flank · the route avoids the front`() {
        val known = Vec2(50.0, 50.0)
        fun hunted() = field().also {
            it.piece(CoverKind.STONE_WALL_HIGH, 70.0, 20.0, 70.6, 60.0)
            it.man(52.0, 14.0, FoeKind.DHAAVA).heading = PI
        }
        val stand = Input(holdFire = true)
        val rules = Rules.BASE.withPressure()

        val world = hunted()
        assertEquals(null, remembered(world, world.foes[0]), "He has not seen anybody yet")
        repeat(90) { rules.step(world, stand) }
        val front = checkNotNull(remembered(world, world.foes[0]))
        val from = world.foes[0].pos
        val goal = checkNotNull(flankGoal(world, from, front.at, front.heading))
        assertTrue(world.surprises(goal, known, facing = 0.0))
        fun Path.ahead() = places().count { inFrontArc(known, 0.0, it) && distance(it, known) <= 20.0 }
        assertTrue(checkNotNull(findPath(gridOf(world), world.foes[0].pos, goal)).ahead() > 0, "The straight way crosses his front")
        val route = checkNotNull(findPath(world, world.foes[0].pos, goal, front))
        assertEquals(0, route.ahead())
        assertEquals(goal, route.points.last())

        // The soldier leaves and turns where nobody sees it.
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(30.0, 30.0, 35.0, 0.5))
        repeat(3) { rules.step(world, stand) }
        val before = remembered(world, world.foes[0])
        world.soldier.pos = Vec2(45.0, 55.0)
        world.soldier.heading = PI
        repeat(3) { rules.step(world, stand) }
        assertEquals(before, remembered(world, world.foes[0]), "He plans with what he remembers")
        assertEquals(front, before)
    }

    @Test
    fun `Flank · the grenade of another man does not stop a man who searches`() {
        fun path(grenade: Boolean): List<Vec2> {
            val world = field()
            world.soldier.hand = Slot.KHUKRI
            world.soldier.hp = 1e9
            val man = world.man(50.0, 27.0)
            man.heading = PI
            Pressure.of(world).used[man.id] = 1
            val rules = Rules.BASE.withPressure()
            fun step() = rules.step(world, Input(holdFire = true))
            repeat(60) { step() }
            // Away without a sound.
            world.soldier.pos = Vec2(95.0, 95.0)
            val stood = man.pos
            repeat(1800) { if (distance(man.pos, stood) < 1.0) step() }
            if (grenade) Pressure.of(world).live += Grenade(by = 99, from = Vec2(5.0, 6.0), landing = Vec2(5.0, 5.0), thrownTick = world.tick)
            return List(45) {
                step()
                man.pos
            }
        }
        val alone = path(false)
        assertTrue(distance(alone.first(), alone.last()) > 1.0, "He walks: $alone")
        assertEquals(alone, path(true))
    }
}

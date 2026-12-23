package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private class Counter(var value: Int) : Part {
    override fun copy() = Counter(value)
    override fun digest(into: Digest) = into.add(value)
}

class ReplayTest {
    /** Every control the player has, used alone. */
    private val oneControlEach = listOf(
        Input(mx = 0.5), Input(my = 0.5), Input(sprint = true), Input(stance = Stance.PRONE), Input(holdFire = true), Input(tap = 5),
        Input(mode = FireMode.BURST), Input(swap = Slot.SIDE), Input(reload = true), Input(drop = true), Input(take = 5),
        Input(aad = true), Input(blind = true), Input(roll = true), Input(climb = true), Input(dropPack = DropPack("bandage", 1)), Input(tie = true), Input(heal = true),
    )

    private val range = SCENARIOS.getValue("range")()
    private val rules = Rules.BASE

    private fun run(seed: Long = 7, turn: (Long) -> Input): World {
        val world = range.world(seed)
        repeat(90) { rules.step(world, turn(world.tick)) }
        return world
    }

    private val north: (Long) -> Input = { Input(my = -1.0) }

    @Test
    fun `Fingerprint · same inputs give the same value`() {
        assertEquals(run(turn = north).fingerprint(), run(turn = north).fingerprint())
        val once = run(turn = north)
        assertEquals(once.fingerprint(), once.fingerprint())
        val late = run { tick -> if (tick == 89L) Input(mx = 0.001) else Input(my = -1.0) }
        assertNotEquals(once.fingerprint(), late.fingerprint())
        assertNotEquals(once.fingerprint(), run(seed = 8, turn = north).fingerprint())
    }

    @Test
    fun `Fingerprint · every kind of state counts`() {
        val changes: Map<String, (World) -> Unit> = mapOf(
            "tick" to { it.tick++ },
            "status" to { it.status = Status.WON },
            "next id" to { it.addItem("bandage", Vec2(1.0, 1.0)); it.items.removeLast() },
            "random" to { it.rng.next() },
            "soldier place" to { it.soldier.pos = Vec2(30.0, 110.0.plus(1e-9)) },
            "soldier health" to { it.soldier.hp = 99.0 },
            "soldier heading" to { it.soldier.heading = 1.0 },
            "soldier stance" to { it.soldier.stance = Stance.PRONE },
            "a thing in the bag" to { it.soldier.bag += Stack("frag", 1) },
            "another thing in the bag" to { it.soldier.bag += Stack("smoke", 1) },
            "a thing to put down" to { it.lastControls = Input(dropPack = DropPack("frag", 1)) },
            "more of it" to { it.lastControls = Input(dropPack = DropPack("frag", 2)) },
            "soldier on a roof" to { it.soldier.raised = 3.0 },
            "foe on a roof" to { it.foes[1].raised = 3.0 },
            "light" to { it.addLight(Vec2(1.0, 1.0), radius = 9.0, ticks = 5) },
            "light elsewhere" to { it.addLight(Vec2(2.0, 1.0), radius = 9.0, ticks = 5) },
            "wider light" to { it.addLight(Vec2(1.0, 1.0), radius = 10.0, ticks = 5) },
            "longer light" to { it.addLight(Vec2(1.0, 1.0), radius = 9.0, ticks = 6) },
            "foe place" to { it.foes[1].pos = Vec2(1.0, 1.0) },
            "foe health" to { it.foes[1].hp = 1.0 },
            "foe heading" to { it.foes[1].heading = 1.0 },
            "foe stance" to { it.foes[1].stance = Stance.CROUCH },
            "foe posture" to { it.foes[1].posture = Posture.PEEK },
            "foe aim" to { it.foes[1].aiming = true },
            "foe surrender" to { it.foes[1].surrendered = true },
            "foe leaving" to { it.foes[1].leaving = true },
            "foe order" to { it.foes.reverse() },
            "item count" to { it.items[0].count = 9 },
            "item on a roof" to { it.items[0].raised = 3.0 },
            "item place" to { it.items[0].pos = Vec2(1.0, 1.0) },
            "cover health" to { it.cover[1].hp = 1.0 },
            "cover gone" to { it.removeCover(2) },
            "civilian" to { it.civilians += Civilian(90, Vec2(1.0, 1.0)) },
        )
        val values = changes.mapValues { (_, change) -> range.world(seed = 7).also(change).fingerprint() }
        val all = values.values + range.world(seed = 7).fingerprint()
        assertEquals(all.size, all.toSet().size, "$values")
    }

    @Test
    fun `Fingerprint · another module's state counts and travels with a copy`() {
        val world = range.world(seed = 7)
        val bare = world.fingerprint()
        world.parts["counter"] = Counter(1)
        val one = world.fingerprint()
        val copy = world.copy()
        (world.parts["counter"] as Counter).value = 2
        assertEquals(3, setOf(bare, one, world.fingerprint()).size)
        assertEquals(one, copy.fingerprint())
    }

    @Test
    fun `Fingerprint · the place and the watch count`() {
        val zone = Zone(Shape.Box(1.0, 1.0, 3.0, 3.0), Surface.SNOW, ground = 12.0)
        val floor = Deck.Floor(Shape.Box(1.0, 1.0, 6.0, 6.0), height = 3.0)
        val stair = Deck.Stair(floor.box, Up.EAST, foot = 0.0, head = 3.0, treads = 17)
        fun patrol(vararg points: Vec2) = range.copy(foes = range.foes.map { it.copy(routine = Routine.Patrol(points.toList())) })
        val places = listOf(
            range,
            range.copy(id = "other"),
            range.copy(size = Size(61.0, 120.0)),
            range.copy(zones = listOf(zone)),
            range.copy(zones = listOf(zone.copy(surface = Surface.WOOD))),
            range.copy(zones = listOf(zone.copy(ground = 13.0))),
            range.copy(decks = listOf(floor)),
            range.copy(decks = listOf(floor.copy(height = 2.0))),
            range.copy(decks = listOf(floor.copy(solid = true))),
            range.copy(decks = listOf(floor.copy(box = floor.box.copy(h = 6.1)))),
            range.copy(decks = listOf(floor.copy(box = floor.box.copy(w = 6.1)))),
            range.copy(decks = listOf(floor.copy(box = floor.box.copy(x = 1.1)))),
            range.copy(decks = listOf(floor.copy(box = floor.box.copy(y = 1.1)))),
            range.copy(decks = listOf(stair)),
            range.copy(decks = listOf(stair.copy(up = Up.WEST))),
            range.copy(decks = listOf(stair.copy(foot = 0.1))),
            range.copy(decks = listOf(stair.copy(head = 2.9))),
            range.copy(decks = listOf(stair.copy(treads = 18))),
            range.copy(weather = Weather.FOG),
            range.copy(cover = range.cover.map { it.copy(shape = Shape.Circle(5.0, 5.0, 1.0)) }),
            range.copy(cover = range.cover.map { it.copy(kindId = CoverKind.SANDBAG_WALL.id) }),
            range.copy(lamps = listOf(Vec2(1.0, 1.0))),
            // He has the health of the men on the range, so only his kind tells them apart.
            range.copy(foes = range.foes.map { it.copy(kind = FoeKind.GOLABAAZ) }),
            range.copy(items = range.items.map { it.copy(itemId = "medkit") }),
            patrol(),
            patrol(Vec2(1.0, 1.0)),
        )
        assertEquals(places.size, places.map { it.world(seed = 7).fingerprint() }.toSet().size)
    }

    @Test
    fun `World · a copy lives its own life`() {
        val rich = range.copy(
            zones = listOf(Zone(Shape.Box(1.0, 1.0, 3.0, 3.0), Surface.SNOW, ground = 12.0)), weather = Weather.FOG, lamps = listOf(Vec2(1.0, 1.0)),
            decks = listOf(Deck.Floor(Shape.Box(1.0, 1.0, 2.0, 2.0), height = 3.0)),
            items = range.items + ScenarioItem(9, "ak", Vec2(31.0, 60.0)),
        )
        val world = rich.world(seed = 7, Options(Difficulty.SHERDIL, autoSidearm = true))
        repeat(90) { rules.step(world, north(world.tick)) }
        val route = mutableListOf(Vec2(1.0, 1.0))
        world.addFoe(FoeKind.SARDAR, Vec2(9.0, 9.0), Routine.Patrol(route))
        val routed = world.fingerprint()
        route.clear()
        assertEquals(routed, world.fingerprint(), "The world keeps its own route")
        world.civilians += Civilian(90, Vec2(1.0, 1.0))
        world.rng.next()
        world.addLight(Vec2(1.0, 1.0), radius = 9.0, ticks = 5)
        world.visible += 5
        world.events += Event.Lost()
        world.status = Status.WON
        fun World.passing() = listOf(status, controls, lastControls, visible.toList(), lights.toList(), events.toList(), scenarioId, options, weather, lamps, zones, decks)
        val finished = world.copy()
        assertEquals(world.passing(), finished.passing())
        assertEquals(world.fingerprint(), finished.fingerprint())
        world.status = Status.PLAYING
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        val before = copy.fingerprint()
        repeat(30) { rules.step(world, Input(mx = 1.0)) }
        world.lights.clear()
        world.foes[0].hp = 1.0
        world.items[0].count = 5
        world.cover[1].hp = 2.0
        world.civilians[0].pos = Vec2(2.0, 2.0)
        world.rng.next()
        world.soldier.gun!!.rounds--
        world.soldier.ammo.take(Calibre.MM556, 1)
        world.soldier.aim.settle++
        world.items.first { it.gun != null }.gun!!.rounds--
        assertEquals(before, copy.fingerprint())
        repeat(30) { rules.step(copy, Input(mx = 1.0)) }
        assertEquals(world.soldier.pos, copy.soldier.pos)
    }

    private val zigzag: (Long) -> Input = { tick ->
        Input(mx = if (tick / 20 % 2 == 0L) 1.0 else -0.4, my = -0.5, holdFire = tick > 40, tap = if (tick == 50L) 5 else null)
    }

    @Test
    fun `Replay · a log replays to the same fingerprint`() {
        val world = range.world(seed = 7)
        val log = InputLog(range.id, seed = 7)
        repeat(90) {
            val input = zigzag(world.tick)
            log.record(world, input)
            rules.step(world, input)
        }
        assertEquals(90, log.end)
        assertTrue(log.entries.size in 5..12, "Only changes are kept, but there are ${log.entries.size}")
        assertEquals(world.fingerprint(), log.play(range, rules).fingerprint())
        val heard = mutableListOf<Input>()
        log.play(range, Rules.EMPTY.with(Stage.INPUT) { heard += it.controls })
        assertEquals(List(90) { zigzag(it.toLong()) }, heard)

        val altered = InputLog(range.id, 7, log.entries.dropLast(1) + (log.entries.last().first to Input(mx = -1.0)), log.end)
        assertNotEquals(world.fingerprint(), altered.play(range, rules).fingerprint())
    }

    @Test
    fun `Replay · every control is recorded and heard by itself`() {
        val options = Options(Difficulty.SHERDIL, autoSidearm = true)
        // He lets go between two controls, or the change of one would hide that the other is missing. A tap also moves straight to another man.
        val turns = oneControlEach.flatMap { listOf(Input(), it) } + Input(tap = 5) + Input(tap = 6)
        val turn = { tick: Long -> turns[(tick / 5).toInt()] }
        val ticks = turns.size * 5
        val world = range.world(seed = 7, options)
        val log = InputLog(range.id, seed = 7, options = options)
        repeat(ticks) {
            log.record(world, turn(world.tick))
            rules.step(world, turn(world.tick))
        }
        assertEquals(world.fingerprint(), log.play(range, rules).fingerprint())
        val heard = mutableListOf<Input>()
        log.play(range, Rules.EMPTY.with(Stage.INPUT) { heard += it.controls })
        assertEquals(List(ticks) { turn(it.toLong()) }, heard)
    }

    @Test
    fun `Replay · a log refuses the wrong world and a gap`() {
        val world = range.world(seed = 7)
        assertFailsWith<IllegalArgumentException> { InputLog("other", seed = 7).record(world, Input()) }
        assertFailsWith<IllegalArgumentException> { InputLog(range.id, seed = 8).record(world, Input()) }
        val log = InputLog(range.id, seed = 7)
        rules.step(world, Input())
        assertFailsWith<IllegalArgumentException> { log.record(world, Input()) }
        assertFailsWith<IllegalArgumentException> { InputLog("other", seed = 7).play(range, rules) }
    }

    @Test
    fun `Replay · a finished run adds nothing`() {
        val world = range.world(seed = 7)
        val log = InputLog(range.id, seed = 7)
        world.soldier.hp = 0.0
        log.record(world, Input())
        rules.step(world, Input())
        log.record(world, Input(mx = 1.0))
        assertEquals(1, log.end)
    }

    @Test
    fun `Replay · a log refuses foes scaled for another level`() {
        val log = InputLog(range.id, seed = 7, end = 30, options = Options(Difficulty.SHERDIL))
        assertEquals(30, log.play(range.copy(level = Difficulty.SHERDIL), rules).tick)
        assertFailsWith<IllegalArgumentException> { log.play(range.copy(level = Difficulty.RANGROOT), rules) }
    }

    @Test
    fun `Replay · a log refuses any other start than its own`() {
        val world = range.world(seed = 7)
        // A phase may make its own empty state before the first tick. That is not another start.
        world.parts["other"] = object : Part {
            override fun copy() = this
            override fun digest(into: Digest) = into.add(1)
        }
        val log = InputLog(range.id, seed = 7)
        repeat(30) {
            log.record(world, Input())
            rules.step(world, Input())
        }
        val saved = InputLog(log.scenario, log.seed, log.entries, log.end, log.options, log.start)
        assertEquals(30, saved.play(range, rules).tick)

        val foe = range.foes[0]
        for ((change, other) in mapOf(
            "one man fewer" to range.copy(foes = range.foes.drop(1)),
            "one man moved" to range.copy(foes = range.foes.drop(1) + foe.copy(pos = foe.pos + Vec2(0.5, 0.0))),
            "another wall" to range.copy(cover = range.cover.drop(1)),
        )) {
            val problem = assertFailsWith<IllegalArgumentException>(change) { saved.play(other, rules) }
            assertTrue("another start" in problem.message.orEmpty(), "$change: ${problem.message}")
        }

        // A mission prepares its world itself, and gets the same refusals.
        assertEquals(log.play(range, rules).fingerprint(), saved.play(range.world(seed = 7), rules).fingerprint())
        for (wrong in listOf(range.world(seed = 8), range.world(seed = 7, Options(Difficulty.SHERDIL)), range.world(seed = 7).also { rules.step(it, Input()) }, range.world(seed = 7).also { it.soldier.hp = 50.0 })) {
            assertFailsWith<IllegalArgumentException> { saved.play(wrong, rules) }
        }
    }

    @Test
    fun `Replay · sprint and stance replay the same`() {
        val full = Input(my = -1.0)
        // He bumps into the sandbags. Then come a double push, every stance, a change he takes back and a sprint until he is spent.
        val parts = listOf(
            Input(mx = -1.0, my = -1.0, sprint = true) to 25, full to 6, Input() to 3, full to 20,
            Input(stance = Stance.CROUCH) to 3, Input(mx = 0.4) to 12, Input(stance = Stance.PRONE) to 9, Input(stance = Stance.CROUCH) to 4,
            Input(mx = 0.3, stance = Stance.PRONE) to 40, Input(stance = Stance.STAND) to 18, Input(my = -1.0, sprint = true) to 300,
        )
        val world = range.world(seed = 7)
        val log = InputLog(range.id, seed = 7)
        val seen = mutableSetOf<Any>()
        for ((input, ticks) in parts) repeat(ticks) {
            log.record(world, input)
            rules.step(world, input)
            seen.addAll(listOf(world.soldier.gait, world.soldier.stance, world.soldier.bumped))
            seen.addAll(world.events.filter { it == Event.Tired })
        }
        assertTrue(seen.containsAll(listOf<Any>(true, Event.Tired) + Gait.entries + Stance.entries), "The log shows too little: $seen")
        assertEquals(parts.size, log.entries.size)
        assertEquals(world.fingerprint(), log.play(range, rules).fingerprint())

        // Every movement control counts as a change, so none is lost from the log.
        val moves = listOf(Input(), Input(mx = 0.5), Input(mx = 0.5, my = 0.5), Input(mx = 0.5, my = 0.5, sprint = true), Input(mx = 0.5, my = 0.5, sprint = true, stance = Stance.CROUCH))
        val fresh = range.world(seed = 7)
        val changes = InputLog(range.id, seed = 7)
        for (input in moves + Input()) {
            changes.record(fresh, input)
            rules.step(fresh, input)
        }
        assertEquals(moves.drop(1) + Input(), changes.entries.map { it.second })

        val prints = listOf<(Soldier) -> Unit>(
            {}, { it.stamina -= 1e-9 }, { it.lockTicks++ }, { it.gait = Gait.WALK }, { it.stance = Stance.CROUCH },
            { it.change = StanceChange(Stance.CROUCH, 3) }, { it.change = StanceChange(Stance.CROUCH, 4) }, { it.change = StanceChange(Stance.PRONE, 3) },
            { it.fullPushTick = 3 }, { it.sprintArmed = !it.sprintArmed }, { it.stride += 1e-9 },
        ).map { change -> world.copy().also { change(it.soldier) }.fingerprint() }
        assertEquals(prints.size, prints.toSet().size, "Two different soldiers look the same: $prints")
    }

    @Test
    fun `Replay · swaps and reloads replay the same`() {
        // The dropped rifle is the first new thing in the world, so it gets the next free id both times.
        val rifle = range.world(seed = 7).nextId
        val plan = listOf(
            0L to Input(mode = FireMode.SINGLE), 40L to Input(reload = true), 41L to Input(), 120L to Input(swap = Slot.SIDE), 121L to Input(),
            150L to Input(swap = Slot.LONG0), 151L to Input(), 180L to Input(drop = true), 181L to Input(), 200L to Input(take = rifle), 201L to Input(),
        )
        fun play(plan: List<Pair<Long, Input>>, log: InputLog? = null, change: (World) -> Unit = {}): Pair<World, List<Event>> {
            val world = range.world(seed = 7).also(change)
            val pilot = script(*plan.toTypedArray())
            val events = mutableListOf<Event>()
            repeat(240) {
                val input = pilot(world)
                log?.record(world, input)
                rules.step(world, input)
                events += world.events
            }
            return world to events
        }
        val log = InputLog(range.id, seed = 7)
        val (world, events) = play(plan, log)
        assertEquals(plan, log.entries, "Every one of the five controls is kept")
        assertEquals(FireMode.SINGLE, world.soldier[Slot.LONG0]?.mode)
        assertTrue(events.containsAll(listOf(Event.ReloadStarted(Weapon.INSAS), Event.ReloadDone(Weapon.INSAS))))
        assertTrue(events.any { it is Event.Shot && it.weapon == Weapon.PISTOL })
        assertEquals(rifle + 1, world.nextId, "He dropped the rifle and took it back")
        assertTrue(world.items.none { it.gun != null })
        assertEquals(world.fingerprint(), log.play(range, rules).fingerprint())

        assertNotEquals(world.fingerprint(), play(plan) { it.soldier.gun!!.rounds-- }.first.fingerprint(), "One round less in the gun")
        assertNotEquals(world.fingerprint(), play(plan) { it.soldier[Slot.SIDE]!!.rounds-- }.first.fingerprint(), "One round less in the pistol")
        assertNotEquals(world.fingerprint(), play(plan) { it.soldier.ammo.take(Calibre.MM9, 1) }.first.fingerprint(), "One round less in reserve")
        for (gone in plan.filter { it.second != Input() }) {
            assertNotEquals(world.fingerprint(), play(plan - gone).first.fingerprint(), "Without ${gone.second}")
        }
    }

    @Test
    fun `Fingerprint · every control, option, action and calibre counts`() {
        fun differ(what: String, count: Int, worlds: List<World>) {
            val all = worlds + range.world(seed = 7)
            assertEquals(count, worlds.size, "A new field of $what needs an example here")
            assertEquals(all.size, all.map { it.fingerprint() }.toSet().size, what)
            for (world in worlds) assertEquals(world.fingerprint(), world.copy().fingerprint(), "$what in a copy")
        }
        fun fields(type: Class<*>) = type.declaredFields.count { !Modifier.isStatic(it.modifiers) }

        differ("Input", fields(Input::class.java), oneControlEach.map { input -> range.world(seed = 7).also { it.lastControls = input } })

        val options = listOf(Options(Difficulty.RANGROOT), Options(autoReload = false), Options(autoSidearm = true))
        differ("Options", fields(Options::class.java), options.map { range.world(seed = 7, it) })

        val actions = listOf(
            Action.Swap(Slot.SIDE, 5), Action.Swap(Slot.KHUKRI, 5), Action.Swap(Slot.SIDE, 6),
            Action.Reload(8, ReloadStage.START, 5), Action.Reload(9, ReloadStage.START, 5), Action.Reload(8, ReloadStage.END, 5), Action.Reload(8, ReloadStage.START, 6),
            Action.Roll(1.0, 5), Action.Roll(2.0, 5), Action.Roll(1.0, 6), Action.Roll(1.0, 5, Stance.CROUCH), Action.Climb(5), Action.Climb(6), Action.Climb(5, Way(piece = 1, Vec2(1.0, 1.0), Vec2(1.0, 3.0), Stance.STAND)),
            Action.Recover(5), Action.Recover(6),
            Action.Heal("bandage", 75.0, 9.0, 5), Action.Heal("medkit", 75.0, 9.0, 5), Action.Heal("bandage", 100.0, 9.0, 5), Action.Heal("bandage", 75.0, 8.0, 5), Action.Heal("bandage", 75.0, 9.0, 6),
        )
        // One plain example of each kind, and one more for each of its fields.
        val kinds = listOf(
            Action.Swap::class.java, Action.Reload::class.java, Action.Roll::class.java, Action.Climb::class.java, Action.Recover::class.java, Action.Heal::class.java,
        )
        differ("Action", kinds.sumOf { 1 + fields(it) }, actions.map { action -> range.world(seed = 7).also { it.soldier.action = action } })

        differ("Reserve", 7, Calibre.entries.map { calibre -> range.world(seed = 7).also { it.soldier.ammo.add(calibre, 1) } })
    }
}

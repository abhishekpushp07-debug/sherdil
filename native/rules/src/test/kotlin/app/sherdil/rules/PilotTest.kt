package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PilotTest {
    private val range = SCENARIOS.getValue("range")()
    private val rules = Rules.BASE

    @Test
    fun `Bot · do-nothing returns a neutral input`() {
        val world = range.world(seed = 7)
        val before = world.fingerprint()
        assertEquals(Input(mx = 0.0, my = 0.0, sprint = false, stance = null, holdFire = false, tap = null), idle(world))
        assertEquals(before, world.fingerprint())
    }

    @Test
    fun `Bot · a script holds input until the next entry`() {
        val world = range.world(seed = 7)
        val east = Input(mx = 1.0, holdFire = true)
        val south = Input(my = 1.0)
        val pilot = script(30L to Input(my = -1.0), 5L to east, 30L to south)
        fun at(tick: Long) = pilot(world.also { it.tick = tick })
        assertEquals(Input(), at(0))
        assertEquals(Input(), at(4))
        assertEquals(east, at(5))
        assertEquals(east, at(29))
        assertEquals(south, at(30), "The later of two entries at one tick wins")
        assertEquals(south, at(500))
        assertEquals(east, at(29), "A script has no memory")
        assertEquals(Input(), script()(world))
        world.tick = 30
        assertEquals(south, script(30L to south, 5L to east)(world), "The order of writing does not matter")
    }

    @Test
    fun `Run · stops at the tick limit or a lost run`() {
        val limited = range.run(seed = 7, rules, idle, maxTicks = 40)
        assertEquals(Status.PLAYING to 40L, limited.status to limited.ticks)
        assertEquals(limited.world.fingerprint(), limited.fingerprint)
        val doomed = rules.with(Stage.DAMAGE) { if (it.tick == 9L) it.soldier.hp = 0.0 }
        val lost = range.run(seed = 7, doomed, idle, maxTicks = 40)
        assertEquals(Status.LOST to 10L, lost.status to lost.ticks)
        val won = range.run(seed = 7, rules.with(Stage.OBJECTIVES) { it.status = Status.WON }, idle, maxTicks = 40)
        assertEquals(Status.WON to 1L, won.status to won.ticks)
        assertEquals(0, range.run(seed = 7, rules, idle, maxTicks = 0).ticks)
        assertFailsWith<IllegalArgumentException> { range.run(seed = 7, rules, idle, maxTicks = -1) }
    }

    @Test
    fun `Bot · random bot is seeded and keeps the world valid`() {
        fun inputs(seed: Long): List<Input> {
            val world = range.world(seed = 7)
            val pilot = randomPilot(seed)
            return List(900) {
                val draws = world.rng.copy()
                val input = pilot(world)
                assertEquals(draws.next(), world.rng.copy().next(), "A pilot must not use the world's own draws")
                assertTrue(input.tap == null || world.foes.any { it.id == input.tap })
                rules.step(world, input)
                assertNull(world.problem())
                input
            }
        }
        val first = inputs(8)
        assertEquals(first, inputs(8))
        assertNotEquals(first, inputs(9))
        val fields = Input::class.java.declaredFields.filter { !it.isSynthetic }.onEach { it.isAccessible = true }
        assertTrue(fields.size >= 6)
        for (field in fields) assertTrue(first.map(field::get).toSet().size >= 2, "${field.name} never changes")
    }

    @Test
    fun `World · a broken world is named`() {
        val breaks: List<Pair<String, (World) -> Unit>> = listOf(
            "Soldier is outside the map" to { it.soldier.pos = Vec2(-0.1, 1.0) },
            "Soldier is outside the map" to { it.soldier.pos = Vec2(Double.NaN, 1.0) },
            "Soldier has impossible health" to { it.soldier.hp = -1.0 },
            "Foe 5 has impossible health" to { it.foes[0].hp = Double.NaN },
            "Foe 5 is outside the map" to { it.foes[0].pos = Vec2(61.0, 1.0) },
            "Foe 5 has no heading" to { it.foes[0].heading = Double.POSITIVE_INFINITY },
            "Soldier has no heading" to { it.soldier.heading = Double.NaN },
            "Item 3 is outside the map" to { it.items[0].pos = Vec2(1.0, 121.0) },
            "Item 3 has a negative count" to { it.items[0].count = -1 },
            "Item 11 is a bandage and holds a gun of another kind" to { it.addItem("bandage", Vec2(1.0, 1.0), gun = it.newGun(Weapon.AK)) },
            "Cover 2 has impossible health" to { it.cover[1].hp = -1.0 },
            "Civilian 90 is outside the map" to { it.civilians += Civilian(90, Vec2(-1.0, 1.0)) },
            "Id 5 is used twice" to { it.civilians += Civilian(5, Vec2(1.0, 1.0)) },
            "Id 8 is used twice" to { it.soldier[Slot.LONG1] = it.soldier.gun },
            "Id 8 is used twice" to { it.addItem("insas", Vec2(1.0, 1.0), gun = it.soldier.gun) },
        )
        assertNull(range.world(seed = 7).problem())
        for ((problem, damage) in breaks) assertEquals(problem, range.world(seed = 7).also(damage).problem())
    }

    /** Plays the fighter on the range, with these rounds and nothing done for him, until all three foes are down. */
    private fun fight(rounds: Int, reserve: Int): Pair<World, List<Event>> {
        val world = range.world(seed = 7, Options(autoReload = false))
        world.soldier.gun!!.rounds = rounds
        world.soldier.ammo.take(Calibre.MM556, Calibre.MM556.carry)
        world.soldier.ammo.add(Calibre.MM556, reserve)
        val events = mutableListOf<Event>()
        while (world.foes.any { it.hostile } && world.tick < 120 * TICKS_PER_SECOND) {
            Rules.BASE.step(world, fighter(world))
            events += world.events
        }
        assertEquals(0, world.foes.count { it.hostile }, "Foes still standing after two minutes")
        return world to events
    }

    @Test
    fun `Bot · clears the range`() {
        // The man who aims comes first, however far. Then the nearest to where that took him.
        val orders = mapOf(null to listOf(5L, 6L, 7L), 6L to listOf(6L, 5L, 7L), 7L to listOf(7L, 6L, 5L))
        for (seed in 1L..5L) for ((aiming, order) in orders) {
            val world = range.world(seed)
            aiming?.let { world.foe(it)?.aiming = true }
            val taps = mutableListOf<Long>()
            val kills = mutableListOf<Event.Kill>()
            while (kills.size < 3 && world.tick < 60 * TICKS_PER_SECOND) {
                val input = fighter(world)
                input.tap?.let { if (it != taps.lastOrNull()) taps += it }
                Rules.BASE.step(world, input)
                kills += world.events.filterIsInstance<Event.Kill>()
            }
            assertEquals(order, taps, "Taps with seed $seed")
            assertEquals(order.map { 0L to it }, kills.map { it.who to it.target }, "Kills with seed $seed")
            assertTrue(world.soldier.pos.y < 100.0, "The last man stands 90 m away, so he walks")
            assertEquals(null, world.problem())
        }
    }

    @Test
    fun `Bot · taps a man only once he can see him`() {
        val world = range.copy(foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(30.0, 95.0)))).world(seed = 7)
        val wall = world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(25.0, 100.0, 10.0, 0.5))
        repeat(5) {
            Rules.BASE.step(world, fighter(world))
            assertEquals(null, fighter(world).tap)
        }
        world.removeCover(wall)
        repeat(2) { Rules.BASE.step(world, fighter(world)) }
        assertEquals(5, world.soldier.aim.tapped, "The press came when it counts")
    }

    @Test
    fun `Bot · keeps firing past one magazine`() {
        val (world, events) = fight(rounds = 3, reserve = 90)
        assertTrue(Event.ReloadDone(Weapon.INSAS) in events)
        assertTrue(events.count { it is Event.Shot } > 3)
        assertEquals(Slot.LONG0, world.soldier.hand)
    }

    @Test
    fun `Bot · draws the sidearm when the rifle has nothing left`() {
        val (world, events) = fight(rounds = 3, reserve = 0)
        assertEquals(3, events.count { it is Event.Shot && it.weapon == Weapon.INSAS })
        assertTrue(events.any { it is Event.Kill && it.weapon == Weapon.PISTOL })
        assertEquals(Slot.SIDE, world.soldier.hand)
    }

    @Test
    fun `Bot · an empty rifle gives way to the pistol, which is loaded exactly once`() {
        // Thirteen rounds in reserve fill the pistol once and then everything is spent, so the fight has an end.
        for (inside in listOf(0, 5)) {
            val world = duel(Options(autoReload = false))
            val soldier = world.soldier
            soldier.gun!!.rounds = 0
            soldier.ammo.take(Calibre.MM556, 90)
            soldier.ammo.take(Calibre.MM9, 13)
            soldier[Slot.SIDE]!!.rounds = inside
            val hands = mutableListOf(soldier.hand)
            val events = (1..600).flatMap { _ ->
                world.play(fighter(world)).also { if (soldier.hand != hands.last()) hands += soldier.hand }
            }
            assertEquals(listOf(Slot.LONG0, Slot.SIDE), hands, "He draws once")
            val reloads = events.filter { it is Event.ReloadStarted || it is Event.ReloadDone || it is Event.ReloadCancelled }
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.PISTOL), Event.ReloadDone(Weapon.PISTOL)), reloads)
            assertEquals(inside + 13, events.count { it is Event.Shot && it.weapon == Weapon.PISTOL })
            assertEquals(0, world.allRounds(Calibre.MM9))
        }
    }

    @Test
    fun `Bot · figure of eight comes back to the start`() {
        val pilot = figureEight()
        // The same player runs twice from different places, so nothing may be left over from the first run.
        for (start in listOf(Vec2(30.0, 100.0), Vec2(25.0, 40.0))) {
            val world = range.copy(soldier = start, cover = emptyList(), foes = emptyList()).world(seed = 7)
            fun step(): Vec2 {
                rules.step(world, pilot(world))
                return world.soldier.pos - start
            }
            val path = mutableListOf(step())
            while (world.soldier.gait != Gait.STILL) {
                path += step()
                assertTrue(path.size < 900, "Still running at ${path.last()}")
            }
            assertTrue(path.last().length <= 1.0, "He ends at ${path.last()} from the start")
            // Two circles of 8 m touch side by side at the start. He cuts each bend by half a metre at most.
            for (at in path) {
                val off = distance(at, Vec2(if (at.x < 0) -8.0 else 8.0, 0.0)) - 8.0
                assertTrue(off in -0.5..0.1, "$off m off the figure at $at")
            }
            val west = path.takeWhile { it.x <= 0.1 }
            val east = path.drop(west.size)
            assertTrue(west.minOf { it.x } < -15.4 && east.maxOf { it.x } > 15.4 && east.minOf { it.x } > -0.5, "He visits each side once")
            for (side in listOf(west, east)) assertTrue(side.minOf { it.y } < -7.4 && side.maxOf { it.y } > 7.4, "He runs all the way round")
            repeat(30) { assertEquals(path.last(), step(), "Then he rests") }
        }
    }
}

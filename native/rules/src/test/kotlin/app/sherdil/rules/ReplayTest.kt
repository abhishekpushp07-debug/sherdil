package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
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
            "foe place" to { it.foes[1].pos = Vec2(1.0, 1.0) },
            "foe health" to { it.foes[1].hp = 1.0 },
            "foe heading" to { it.foes[1].heading = 1.0 },
            "foe stance" to { it.foes[1].stance = Stance.CROUCH },
            "foe posture" to { it.foes[1].posture = Posture.PEEK },
            "foe aim" to { it.foes[1].aiming = true },
            "foe surrender" to { it.foes[1].surrendered = true },
            "foe order" to { it.foes.reverse() },
            "item count" to { it.items[0].count = 9 },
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
    fun `World · a copy lives its own life`() {
        val world = run(turn = north)
        world.addFoe(FoeKind.SARDAR, Vec2(9.0, 9.0), Routine.Patrol(listOf(Vec2(1.0, 1.0))))
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        val before = copy.fingerprint()
        repeat(30) { rules.step(world, Input(mx = 1.0)) }
        world.foes[0].hp = 1.0
        world.items[0].count = 5
        world.cover[1].hp = 2.0
        world.rng.next()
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

        val altered = InputLog(range.id, 7, log.entries.dropLast(1) + (log.entries.last().first to Input(mx = -1.0)), log.end)
        assertNotEquals(world.fingerprint(), altered.play(range, rules).fingerprint())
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
}

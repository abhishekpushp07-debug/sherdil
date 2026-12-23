package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.walkRoutine
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.DueSquad
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Cases meant to break the heat, the choice of full minds and the far life. */
class AdversePaceDirectorTest {
    private val wall = Shape.Box(100.0, 260.0, 200.0, 1.0)
    private val square = listOf(Vec2(200.0, 310.0), Vec2(203.0, 310.0), Vec2(203.0, 312.0), Vec2(200.5, 312.5))
    private val near = Rules.BASE.withRoutines()
    private val sorted = near.direct(::walkRoutine)

    private fun field(vararg cover: Shape, level: Difficulty = Difficulty.JAWAN) = World(
        seed = 7, size = Size(500.0, 500.0), soldier = Soldier(0, Vec2(200.0, 200.0), Player.HP).also { it[Slot.LONG0] = Gun(900, Weapon.INSAS) },
        nextId = 1_000, options = Options(level),
        cover = cover.mapIndexed { index, shape -> Cover(1L + index, CoverKind.BRICK_WALL, shape, 1_000.0) },
    )

    private fun World.walker(id: Long, points: List<Vec2> = square) = Foe(id, FoeKind.PEHREDAR, points[0], 80.0, Routine.Patrol(points)).also { foes += it }

    private fun World.rifleman() = checkNotNull(foe(addFoe(FoeKind.BANDOOKCHI, Vec2(200.0, 190.0))))

    /** Everything that says where he is on his way. */
    private fun World.way(id: Long) = foes.single { it.id == id }.let { Triple(it.pos, it.heading, Minds.of(this)[it].pose) }

    @Test
    fun `Director · every phase of the five steps a second wakes without a lost or doubled tick`() {
        for (id in 600L..605L) for (asleep in 1..13) for (start in listOf(0, 62, 63, 64, 150, 157)) {
            val world = field(wall)
            val man = world.walker(id)
            val full = world.copy()
            fun both(input: Input) {
                sorted.step(world, input)
                near.step(full, Input())
            }
            repeat(start) { both(Input(tap = id)) }
            repeat(3) {
                repeat(asleep) {
                    both(Input())
                    assertTrue(world.isFar(man))
                }
                both(Input(tap = id))
                assertFalse(world.isFar(man))
                assertEquals(full.way(id), world.way(id), "Man $id, awake after $start and then $asleep far ticks")
            }
        }
    }

    /** The alarm comes after the foes were sorted. A near man changes his mind in that same tick and does not move in it. */
    @Test
    fun `Director · an alarm in the senses stage stops a far man where it would stop a near one`() {
        for (id in 600L..605L) for (alarm in 150..156) {
            val world = field(wall)
            world.walker(id)
            val full = world.copy()
            val alarmed = Rules.BASE.with(Stage.SENSES) {
                if (it.tick != alarm.toLong()) return@with
                val sense = Senses.of(it)[id]
                sense.heard = Heard(Vec2(200.0, 330.0), it.tick, radius = 80.0, blur = 0.0)
                sense.aware = Notice.ALERT.aware
            }
            repeat(alarm + 1) {
                alarmed.withDirector().step(world, Input())
                alarmed.withMorale().step(full, Input())
                if (world.tick == alarm.toLong()) assertTrue(full.foes[0].velocity != Vec2(0.0, 0.0), "He is on his way")
            }
            assertEquals(full.foes[0].pos, world.foes[0].pos, "Man $id, alarm at tick $alarm")
            assertFalse(world.isFar(world.foes[0]))
        }
    }

    @Test
    fun `Director · a copy taken at any phase plays on the same, and the ticks still owed are in the fingerprint`() {
        val world = field(wall)
        for (id in 600L..605L) world.walker(id)
        repeat(30) {
            sorted.step(world, Input())
            val copy = world.copy()
            assertEquals(world.fingerprint(), copy.fingerprint())
            val one = world.copy()
            repeat(4) { listOf(copy, one).forEach { sorted.step(it, Input(tap = 603L)) } }
            assertEquals(one.fingerprint(), copy.fingerprint())
            repeat(2) { sorted.step(copy, Input()) }
            assertEquals(world.tick, one.tick - 4, "The original did not move")
            // The two differ only in what one man still owes.
            val altered = world.copy()
            val lived = Director.of(altered).lived
            lived[lived.firstKey()] = lived.getValue(lived.firstKey()) - 1
            assertNotEquals(world.fingerprint(), altered.fingerprint())
            val other = world.copy()
            val owed = Director.of(other).lived
            owed[owed.lastKey() + 1] = owed.remove(owed.lastKey())!!
            assertNotEquals(world.fingerprint(), other.fingerprint(), "It matters who owes them")
        }
        // Each other field alone.
        for (change in listOf<(Director) -> Unit>({ it.intensity = 3.0 }, { it.lastFight = 9L }, { it.easedAt = 9L })) {
            val altered = world.copy()
            change(Director.of(altered))
            assertNotEquals(world.fingerprint(), altered.fingerprint())
            assertEquals(altered.fingerprint(), altered.copy().fingerprint(), "A copy keeps it")
        }
    }

    @Test
    fun `Director · nobody in the soldier's sight stutters, even over the cap`() {
        val world = field(Shape.Box(150.0, 230.0, 60.0, 1.0))
        repeat(60) {
            val at = Vec2(140.0 + it % 12 * 10.0, 205.0 + it / 12 * 24.0)
            world.walker(600L + it, listOf(at, Vec2(at.x + 3.0, at.y), Vec2(at.x + 3.0, at.y + 3.0)))
        }
        val full = world.copy()
        val pilot = randomPilot(11)
        var farInSight = 0
        repeat(600) { tick ->
            val input = pilot(world).copy(tap = null, holdFire = true)
            sorted.step(world, input)
            near.step(full, input)
            assertTrue(world.foes.count { !world.isFar(it) } <= 24)
            for ((index, man) in world.foes.withIndex()) if (man.id in world.visible) {
                if (world.isFar(man)) farInSight++
                assertEquals(full.foes[index].pos, man.pos, "Tick $tick, man ${man.id}")
            } else {
                assertTrue(distance(full.foes[index].pos, man.pos) <= 0.25, "Tick $tick, hidden man ${man.id}")
            }
        }
        assertTrue(farInSight > 1_000, "$farInSight")
    }

    @Test
    fun `Director · a beat past cover never leaves a man inside it, asleep or awake`() {
        val rng = Rng(4)
        for (id in 600L..611L) {
            val piece = Shape.Box(200.5 + rng.next(), 309.0 + rng.next(), 0.4 + rng.next(), 2.0)
            val world = field(wall, piece)
            val man = world.walker(id, listOf(Vec2(198.0, 310.0), Vec2(206.0, 310.5), Vec2(202.0, 315.0)))
            val full = world.copy()
            repeat(900) {
                sorted.step(world, Input(tap = id.takeIf { rng.next() < 0.1 }))
                near.step(full, Input())
                val nearest = Vec2(man.pos.x.coerceIn(piece.x, piece.x + piece.w), man.pos.y.coerceIn(piece.y, piece.y + piece.h))
                assertTrue(distance(man.pos, nearest) >= BODY_RADIUS - 1e-6, "Man $id at ${man.pos}")
                if (!world.isFar(man)) assertEquals(full.way(id), world.way(id))
            }
        }
    }

    /** The second point lies beyond a wall that is wider than any way round, so he must give it up. */
    @Test
    fun `Director · a far man gives up a blocked way as a near one does`() {
        val world = field(wall, Shape.Box(0.0, 311.0, 500.0, 1.0))
        val man = world.walker(600, listOf(Vec2(200.0, 309.0), Vec2(200.0, 316.0), Vec2(206.0, 309.0)))
        val full = world.copy()
        var third = false
        repeat(900) {
            sorted.step(world, Input())
            near.step(full, Input())
            assertTrue(world.isFar(man))
            assertTrue(distance(man.pos, full.foes[0].pos) <= 0.3, "Tick $it: ${man.pos}, a near man is at ${full.foes[0].pos}")
            if (man.pos.x > 205.9) third = true
        }
        assertTrue(third, "He goes on to his third point")
    }

    /** The plain way to say who thinks: rank everyone and take the first 24. */
    @Test
    fun `Director · the choice of full minds equals a plain ranking, whatever the order of the list`() {
        for (seed in 1L..300L) {
            val rng = Rng(seed)
            val world = field()
            repeat(20 + rng.below(50)) {
                val foe = checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(200.0 + rng.below(8) * 10.0, 205.0 + rng.below(6) * 10.0))))
                world.alarm(foe, rng.pick(Threat.entries - Threat.FIGHTING))
                if (rng.next() < 0.5) Senses.of(world)[foe].far = true
                if (rng.next() < 0.1) foe.hp = 0.0
                if (rng.next() < 0.1) foe.surrendered = true
            }
            world.soldier.aim.tapped = rng.pick(world.foes).id
            world.soldier.aim.target = rng.pick(world.foes).id
            val shuffled = world.copy().also { copy -> copy.foes.map { rng.next() to it }.sortedBy { it.first }.forEachIndexed { index, (_, foe) -> copy.foes[index] = foe } }
            val inFight = world.foes.filter { threatOf(world, it) != Threat.OUT }
            val expected = inFight.filter { foe ->
                val metres = distance(foe.pos, world.soldier.pos)
                // Open ground: INSAS reaches 80 m, so between 75 and 80 m he is in sight and full.
                foe.id == world.soldier.aim.target || foe.id == world.soldier.aim.tapped || threatOf(world, foe) != Threat.CALM || metres <= 80.0
            }.sortedWith(
                compareByDescending<Foe> { it.id == world.soldier.aim.target || it.id == world.soldier.aim.tapped }
                    .thenByDescending { threatOf(world, it) }
                    .thenBy { distance(it.pos, world.soldier.pos) - if (world.isFar(it)) 0.0 else 5.0 }.thenBy { it.id },
            ).take(24).map { it.id }.toSet()
            val far = inFight.map { it.id }.toSet() - expected
            for (each in listOf(world, shuffled)) {
                sortFoes(each)
                assertEquals(far, each.foes.filter { each.isFar(it) }.map { it.id }.toSet(), "Seed $seed")
            }
        }
    }

    @Test
    fun `Director · with no gun in hand nobody is kept near for its sake`() {
        val world = field()
        val man = world.walker(600, listOf(Vec2(200.0, 290.0)))
        world.soldier[Slot.LONG0] = Gun(901, Weapon.SNIPER)
        fun far(hand: Slot): Boolean {
            world.soldier.hand = hand
            sortFoes(world)
            return world.isFar(man)
        }
        assertEquals(listOf(false, true, false, true), listOf(Slot.LONG0, Slot.KHUKRI, Slot.LONG0, Slot.SIDE).map(::far))
    }

    /** The director only spares thought. The soldier's sight, aim and shots stay the same. */
    @Test
    fun `Director · the soldier aims and shoots as if there were no director`() {
        var shots = 0
        for (seed in 1L..5L) {
            val world = field(Shape.Box(180.0, 150.0, 20.0, 1.0))
            repeat(60) { world.addFoe(FoeKind.BANDOOKCHI, Vec2(140.0 + it % 12 * 10.0, 100.0 + it / 12 * 18.0)) }
            world.soldier.ammo.add(Weapon.INSAS.calibre!!, 200)
            val without = world.copy()
            val pilot = randomPilot(seed)
            repeat(900) {
                val input = pilot(world).copy(holdFire = false, drop = false, swap = null)
                Rules.BASE.direct(::walkRoutine).step(world, input)
                Rules.BASE.step(without, input)
                shots += world.events.count { it is Event.Shot }
                assertEquals(without.events.toList(), world.events.toList())
                assertEquals(without.visible.toList(), world.visible.toList())
                assertEquals(without.soldier.aim.target, world.soldier.aim.target)
                assertEquals(without.soldier.pos, world.soldier.pos)
            }
            assertEquals(without.rng.copy().next(), world.rng.copy().next(), "The director draws nothing from the run")
        }
        assertTrue(shots > 50, "$shots")
    }

    private fun hit(target: Long?, damage: Double) =
        Event.Hit(99, target ?: 0L, Vec2(200.0, 200.0), damage, Cause.BULLET, from = Vec2(200.0, 180.0), Weapon.AK, gun = null, head = false)

    @Test
    fun `Director · quiet and waiting end on the exact tick`() {
        val world = field()
        Director.of(world).intensity = 80.0
        Director.of(world).lastFight = 0
        val firstFall = (0..200).first {
            feel(world)
            val fell = Director.of(world).intensity < 80.0
            Rules.EMPTY.step(world, Input())
            fell
        }
        assertEquals(151, firstFall, "Five whole quiet seconds after the last tick of the fight")

        val squad = DueSquad(1, Vec2(0.0, 0.0), listOf(Vec2(0.0, 0.0)), 1, since = 10)
        Director.of(world).intensity = 60.0
        while (world.tick < 909) Rules.EMPTY.step(world, Input())
        assertFalse(mayArrive(world, squad))
        Rules.EMPTY.step(world, Input())
        assertTrue(mayArrive(world, squad))
        Director.of(world).intensity = 59.999
        assertTrue(mayArrive(world, squad.copy(since = world.tick)))
    }

    @Test
    fun `Director · heat rises on the way to its goal without passing it, and huge harm stops at a hundred`() {
        val world = field()
        world.engage(List(2) { world.rifleman() })
        val rises = List(60) {
            feel(world)
            Director.of(world).intensity
        }
        assertEquals(20 * DT, rises[0], 1e-9)
        assertTrue(rises.zipWithNext().all { (a, b) -> b >= a } && rises.max() == 24.0)
        world.engage(List(10) { world.rifleman() })
        repeat(300) { feel(world) }
        assertEquals(100.0, Director.of(world).intensity)
        world.events += hit(null, 1e9)
        feel(world)
        assertEquals(100.0, Director.of(world).intensity)
    }

    @Test
    fun `Director · health of 29 point 99 eases and a level change of mind is not remembered as an ease`() {
        val world = field(level = Difficulty.JAWAN)
        world.soldier.hp = 29.99
        ease(world)
        assertTrue(Pressure.of(world).hold)
        val hard = field(level = Difficulty.COMMANDO)
        hard.soldier.hp = 1.0
        ease(hard)
        assertEquals(null, Director.of(hard).easedAt)
    }

    @Test
    fun `Director · one tick of the game heats the fight once`() {
        val world = field()
        world.engage(listOf(world.rifleman()))
        var harm = 0.0
        val rules = Rules.BASE.with(Stage.DAMAGE) { if (harm > 0.0) it.events += hit(null, harm) }.withMinds().direct(::walkRoutine)
        rules.step(world, Input(holdFire = true))
        assertEquals(20 * DT, Director.of(world).intensity, 1e-9)
        repeat(60) { rules.step(world, Input(holdFire = true)) }
        assertEquals(12.0, Director.of(world).intensity, 1e-9)
        harm = 10.0
        rules.step(world, Input(holdFire = true))
        assertEquals(22.0, Director.of(world).intensity, 1e-9)
    }

    /** The cap keeps him far while he knows of the soldier. That time is not part of his beat. */
    @Test
    fun `Director · a far man who was alarmed for a while does not walk that time afterwards`() {
        for (id in 600L..605L) {
            val world = field(wall)
            // The next point is far enough away that he is on his way all the time.
            val man = world.walker(id, listOf(Vec2(200.0, 310.0), Vec2(240.0, 310.0)))
            fun play(ticks: Int) = repeat(ticks) { sorted.step(world, Input(holdFire = true)) }
            play(200)
            val fighters = List(24) { checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(180.0 + it, 190.0)))) }
            for (each in fighters) world.alarm(each, Threat.ALERT)
            world.alarm(man, Threat.ALERT)
            play(6)
            val stopped = man.pos
            play(200)
            assertTrue(world.isFar(man))
            assertEquals(stopped, man.pos, "Man $id stands while he is alarmed")
            world.alarm(man, Threat.CALM)
            for (each in fighters) world.alarm(each, Threat.OUT)
            play(12)
            sorted.step(world, Input(tap = id))
            assertTrue(distance(stopped, man.pos) in 11 * 1.4 * DT..13 * 1.4 * DT + 1e-9, "Man $id walked ${distance(stopped, man.pos)} m in 13 ticks")
        }
    }

    @Test
    fun `Director · the soldier aims at a far man where that man stands in this tick`() {
        val world = field()
        world.walker(600, listOf(Vec2(200.0, 100.0), Vec2(206.0, 100.0)))
        val full = world.copy()
        val seen = mutableListOf<Vec2>()
        val look = Stage.AIM
        repeat(200) {
            sorted.with(look) { seen += it.foes[0].pos }.step(world, Input(holdFire = true))
            near.with(look) { seen += it.foes[0].pos }.step(full, Input(holdFire = true))
            assertTrue(world.isFar(world.foes[0]) && 600L in world.visible)
            assertEquals(seen[seen.size - 1], seen[seen.size - 2], "Tick $it")
        }
    }
}

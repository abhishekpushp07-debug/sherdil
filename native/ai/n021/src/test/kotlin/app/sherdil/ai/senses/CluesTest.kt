package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Hard cases for what a foe makes of a sound, where he goes first and when he stops being a threat. */
class CluesTest {
    private val ear = Vec2(40.0, 40.0)
    private val friend = 90L

    /** One foe, number 3, looks away from a soldier who is far behind him. Foe 90 stands far off and only makes noise. */
    private fun camp(cover: List<Cover> = emptyList(), size: Size = Size(100.0, 100.0)): World {
        val listener = Foe(3, FoeKind.PEHREDAR, ear, 80.0, Routine.Stand)
        val other = Foe(friend, FoeKind.PEHREDAR, Vec2(1.0, 1.0), 80.0, Routine.Stand)
        return World(
            seed = 1, size = size, soldier = Soldier(1, Vec2(40.0, 95.0), Player.HP), nextId = 100, foes = listOf(listener, other), cover = cover,
        )
    }

    private fun wall(x: Double, y: Double, w: Double, h: Double, kind: CoverKind = CoverKind.BRICK_WALL) =
        Cover(50, kind, Shape.Box(x, y, w, h), kind.hp)

    private fun World.tickWith(vararg sounds: Event) =
        Rules.BASE.with(Stage.NOISE) { it.events += sounds }.withSenses().step(this, Input())

    private fun noise(at: Vec2, radius: Double, who: Long = 1) = Event.Noise(who, at, radius)

    private fun step(at: Vec2, radius: Double = 6.0) = Event.Step(1, at, Surface.GROUND, radius)

    /** A place this far east of the ear. */
    private fun east(metres: Double) = ear.copy(x = ear.x + metres)

    @Test
    fun `Noise · behind a wall only the place of the noise decides what he believes`() {
        val rng = Rng(5)
        val wall = wall(48.0, 0.0, 0.5, 97.0)
        val believed = mutableMapOf<Pair<Int, Int>, MutableSet<Vec2>>()
        repeat(200) {
            // The map ends in the middle of a cell, so a careless centre would lie outside.
            val spot = Vec2(rng.between(49.0, 97.0), rng.between(0.0, 97.0))
            val answers = List(4) {
                val world = camp(listOf(wall), Size(97.0, 97.0))
                world.foes[0].pos = Vec2(rng.between(2.0, 46.0), rng.between(2.0, 95.0))
                world.soldier.pos = Vec2(rng.between(60.0, 95.0), rng.between(2.0, 95.0))
                repeat(rng.below(4)) { world.tickWith() }
                val sound = noise(spot, rng.pick(listOf(140.0, 150.0)), who = rng.pick(listOf(1L, 77L)))
                world.tickWith(sound)
                val heard = assertNotNull(world.sense.heard)
                assertTrue(heard.blur > 0.0, "He knows exactly where a noise behind a wall was")
                assertTrue(heard.at in world.size, "He believes in ${heard.at}, outside the map")
                assertTrue(distance(heard.at, spot) <= heard.blur + 1e-9, "$heard is too far from $spot")
                for (event in world.events) if (event is Noticed) assertEquals(heard.at, event.at, "The event gave the exact place away")
                heard.at to heard.blur
            }
            assertEquals(1, answers.toSet().size, "The same noise at $spot led to $answers")
            believed.getOrPut((spot.x / 6).toInt() to (spot.y / 6).toInt()) { mutableSetOf() } += answers[0].first
        }
        for ((cell, places) in believed) assertEquals(1, places.size, "A noise in cell $cell led to $places")
        assertTrue(believed.values.map { it.single() }.toSet().size > 50, "Different places all sound the same")
    }

    @Test
    fun `Noise · a wall that is not between them hides nothing`() {
        val spot = Vec2(61.0, 41.0)
        val walls = mapOf(
            "behind the noise" to wall(63.0, 30.0, 0.5, 20.0), "behind the foe" to wall(37.0, 30.0, 0.5, 20.0),
            "beside the line" to wall(45.0, 43.0, 10.0, 0.5), "none" to wall(5.0, 90.0, 1.0, 1.0),
        )
        for ((where, wall) in walls) {
            val world = camp(listOf(wall))
            world.tickWith(noise(spot, 80.0))
            assertEquals(Heard(spot, 0, 80.0, 0.0), world.sense.heard, "Wall $where")
        }
        val between = camp(listOf(wall(50.0, 30.0, 0.5, 20.0)))
        between.tickWith(noise(spot, 80.0))
        assertNotEquals(spot, between.sense.heard?.at)
    }

    @Test
    fun `Noise · a low stone wall muffles what is close behind it, not what is far in front of it`() {
        val spot = Vec2(61.0, 41.0)
        for ((x, muffled) in listOf(60.0 to true, 41.0 to false)) {
            val world = camp(listOf(wall(x, 30.0, 0.3, 20.0, CoverKind.STONE_WALL_LOW)))
            world.tickWith(noise(spot, 80.0))
            assertEquals(muffled, assertNotNull(world.sense.heard).blur > 0.0, "Low wall at x $x")
        }
    }

    @Test
    fun `Noise · the loudest at the ear wins, whatever the order and the radius`() {
        val west = ear.copy(x = ear.x - 10)
        class Case(val what: String, val wins: Event, val loses: Event)
        val cases = listOf(
            Case("louder although farther", noise(east(5.0), 20.0), noise(ear.copy(x = ear.x - 2), 5.0)),
            Case("louder although its radius is smaller", noise(east(4.0), 12.0), noise(ear.copy(x = ear.x - 20), 25.0)),
            Case("a step beside him beats a rifle far away", step(east(1.0)), noise(ear.copy(x = ear.x - 40), 80.0)),
            // Nearer than one metre is no louder than one metre.
            Case("a reload at his elbow", noise(east(3.9), 20.0), noise(ear.copy(x = ear.x - 0.5), 5.0)),
        )
        fun place(event: Event) = if (event is Event.Step) event.at else (event as Event.Noise).at
        for (case in cases) for (sounds in listOf(arrayOf(case.wins, case.loses), arrayOf(case.loses, case.wins))) {
            val world = camp()
            world.tickWith(*sounds)
            assertEquals(place(case.wins), world.sense.heard?.at, case.what)
        }
        // A real tie goes to the one that happened first.
        for (order in listOf(listOf(east(10.0), west), listOf(west, east(10.0)))) {
            val world = camp()
            world.tickWith(noise(order[0], 20.0), noise(order[1], 20.0))
            assertEquals(order[0], world.sense.heard?.at)
        }
        // The far rifle is not what he follows, but it still alarms him.
        val alarmed = camp()
        alarmed.tickWith(step(east(1.0)), noise(ear.copy(x = ear.x - 40), 80.0))
        assertEquals(70.0, alarmed.sense.aware)
    }

    @Test
    fun `Noise · a shot hides quiet steps, at that ear and on that tick only`() {
        val shotAt = ear.copy(x = ear.x - 20)
        fun hears(vararg sounds: Event) = camp().also { it.tickWith(*sounds) }

        // At his ear the shot is 3 and the step is 1, so the step is exactly three times quieter.
        val quiet = step(east(6.0))
        for (sounds in listOf(arrayOf(quiet, noise(shotAt, 60.0, friend)), arrayOf(noise(shotAt, 60.0, friend), quiet))) {
            val deafened = hears(*sounds)
            assertEquals(null, deafened.sense.heard)
            assertEquals(0.0, deafened.sense.aware)
            assertTrue(deafened.events.none { it is Noticed })
            deafened.tickWith(quiet)
            assertEquals(quiet.at, deafened.sense.heard?.at, "The shot is over")
        }
        // His own shot does the same.
        assertEquals(null, hears(step(east(5.0)), noise(ear, 80.0, who = 3)).sense.heard)

        val louder = step(east(5.0))
        assertEquals(louder.at, hears(louder, noise(shotAt, 60.0, friend)).sense.heard?.at, "Less than three times quieter")
        assertEquals(quiet.at, hears(quiet, noise(ear, 39.9, friend)).sense.heard?.at, "Only a shot or a blast hides anything")
        assertEquals(quiet.at, hears(quiet, Event.Step(friend, ear, Surface.WOOD, 30.0)).sense.heard?.at, "Steps hide nothing")

        // A shot is never hidden, however loud the one beside him is.
        val rifle = noise(ear.copy(x = ear.x + 40), 80.0)
        val besideHim = hears(noise(shotAt, 150.0, friend), rifle, quiet)
        assertEquals(rifle.at, besideHim.sense.heard?.at, "The soldier's shot was lost behind a foe's")
        assertEquals(70.0, besideHim.sense.aware)

        // The same shot beside one foe does not deafen another.
        val two = camp()
        val far = Vec2(80.0, 40.0)
        val other = assertNotNull(two.foe(two.addFoe(FoeKind.PEHREDAR, far)))
        val besideBoth = arrayOf(quiet, step(far.copy(x = far.x + 6)), noise(shotAt, 60.0, friend))
        two.tickWith(*besideBoth)
        assertEquals(null, two.sense.heard)
        assertEquals(Vec2(86.0, 40.0), Senses.of(two)[other].heard?.at)
    }

    /** The foe faces the soldier 20 m away and has fully noticed him. A wall to the east hides everything beyond it. */
    private fun hunted(): World {
        val world = duel(20.0, cover = listOf(wall(60.0, 200.0, 0.5, 90.0)))
        GAME.play(world, 40)
        assertEquals(100.0, world.sense.aware)
        return world
    }

    private val hiding = Vec2(75.0, 245.0)

    @Test
    fun `Senses · a pursuer first goes where he last saw him`() {
        val world = hunted()
        val foe = world.foes[0]
        // He slips away and never stops moving out of sight.
        world.soldier.pos = hiding
        world.soldier.stance = Stance.PRONE
        val pursue = Rules.BASE.with(Stage.AI) {
            val goal = it.sense.clue ?: return@with
            val way = goal - foe.pos
            foe.pos = if (way.length <= 0.15) goal else foe.pos + way * (0.15 / way.length)
        }.withSenses()
        var ticks = 0
        while (foe.pos != SOLDIER_AT) {
            assertTrue(ticks++ < 150, "The pursuer went to ${foe.pos}")
            pursue.step(world, Input(mx = if (ticks / 20 % 2 == 0) 1.0 else -1.0))
            assertEquals(SOLDIER_AT, world.sense.clue)
        }
        assertNotEquals(SOLDIER_AT, world.soldier.pos)

        // A later noise behind the wall sends him to the place he believes in, not to the real one.
        val real = world.soldier.pos
        world.tickWith(noise(real, 30.0))
        val heard = assertNotNull(world.sense.heard)
        assertTrue(heard.blur > 0.0)
        assertEquals(heard.at, world.sense.clue)
        assertNotEquals(real, world.sense.clue)
    }

    private fun forgets(world: World, ticks: Int, rules: Rules = GAME): List<Pair<Long, Long>> = buildList {
        repeat(ticks) {
            rules.step(world, Input())
            for (event in world.events) if (event is Forgot) add(world.tick to event.foe)
        }
    }

    @Test
    fun `Senses · a threat that fades is forgotten once, on the tick it stops being one`() {
        val world = hunted()
        assertEquals(listOf(3L), Senses.of(world).threats)
        world.soldier.pos = hiding
        var ended: Long? = null
        val forgotten = mutableListOf<Pair<Long, Long>>()
        repeat(400) {
            forgotten += forgets(world, 1)
            if (world.sense.aware < 35.0 && ended == null) ended = world.tick
            assertEquals(if (world.sense.aware >= 35.0) listOf(3L) else emptyList(), Senses.of(world).threats)
        }
        assertEquals(listOf(assertNotNull(ended) to 3L), forgotten)
        assertEquals(SOLDIER_AT, world.sense.lastSeen, "He still knows where he saw him")

        // Noticed again, he can be forgotten again.
        raise(world, world.foes[0], Notice.SUSPICIOUS, hiding)
        assertEquals(1, forgets(world, 100).size)
    }

    @Test
    fun `Senses · a foe who was never a threat is never forgotten`() {
        val world = camp()
        world.sense.aware = 34.9
        assertEquals(emptyList(), forgets(world, 200))
        world.foes[0].hp = 0.0
        world.foes.removeAt(1)
        assertEquals(emptyList(), forgets(world, 10))
    }

    @Test
    fun `Senses · a noise on the last tick keeps the threat`() {
        val world = camp()
        world.sense.aware = 35.2
        assertEquals(emptyList(), forgets(world, 45))
        world.tickWith(noise(east(3.0), 12.0))
        assertTrue(world.events.none { it is Forgot }, "He was forgotten on the tick he heard something")
        assertEquals(listOf(3L), Senses.of(world).threats)
    }

    @Test
    fun `Senses · the dead, the surrendered and the gone are forgotten once`() {
        val ends = mapOf<String, (World) -> Unit>(
            "dies" to { it.foes[0].hp = 0.0 }, "gives up" to { it.foes[0].surrendered = true }, "is taken away" to { it.foes.removeAt(0) },
        )
        for ((how, end) in ends) {
            val original = hunted()
            val world = original.copy()
            // The copy knows who was a threat, and the original does not learn what happens in the copy.
            assertEquals(original.fingerprint(), world.fingerprint())
            val died = world.tick
            val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == died) end(it) }.withSenses()
            assertEquals(listOf(died + 1 to 3L), forgets(world, 200, rules), "When a foe $how")
            assertEquals(emptyList(), Senses.of(world).threats)
            assertEquals(listOf(3L), Senses.of(original).threats)
        }
    }

    @Test
    fun `Fingerprint · nothing is left of a foe who is gone`() {
        fun print(part: Part) = Digest().also(part::digest).value
        val world = hunted()
        world.foes.clear()
        GAME.play(world, 2)
        assertEquals(print(Senses()), print(Senses.of(world)))
    }

    @Test
    fun `Senses · threats are named in the order of their numbers`() {
        val world = duel(20.0)
        for (id in listOf(9L, 1L, 5L)) world.foes += Foe(id, FoeKind.BANDOOKCHI, Vec2(48.0 + id / 2.0, 232.0), 100.0, Routine.Stand).also { it.heading = Math.PI }
        GAME.play(world, 60)
        assertEquals(listOf(1L, 3L, 5L, 9L), Senses.of(world).threats)
    }
}

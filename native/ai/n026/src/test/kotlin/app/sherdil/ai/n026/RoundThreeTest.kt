package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.fight.takeGun as disarm
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.takeGun
import app.sherdil.rules.times
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.forgetFingers
import app.sherdil.save.saveAndOpen
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

/** The breaker's third round: doors, crowds, guns, the test player and saves in the middle. */
class RoundThreeTest {
    private val rules = Rules.BASE.withMorale()

    private fun World.play(ticks: Int, input: (World) -> Input = { Input() }): List<Event> = (1..ticks).flatMap {
        rules.step(this, input(this))
        events.toList()
    }

    private fun World.lose(man: Long) {
        Morale.of(this)[squadOf(man)]!!.morale = 10.0
    }

    private fun box(x: Double, y: Double, w: Double, h: Double) = Shape.Box(x, y, w, h)

    /** Some place near the goal where a man fits, to which he can walk, and from which nothing parts him from it. */
    private fun canBeThere(world: World, from: Vec2, goal: Vec2) = (0..3).any { ring ->
        (0 until 8).any { turn ->
            val at = Vec2(goal.x.coerceIn(0.35, 99.65), goal.y.coerceIn(0.35, 99.65)) + forward(turn * PI / 4) * (ring / 4.0)
            gridOf(world).clear(at, at) && isThere(world, at, goal) && findPath(gridOf(world), from, at) != null
        }
    }

    /** What this phase remembers goes through a save. The phases below keep theirs, because some cannot be saved yet. */
    private fun saved(world: World): World {
        val alone = world.copy().also {
            it.parts.keys.retainAll(setOf(Morale.NAME))
            it.soldier.hp = Player.HP
        }
        val scenario = Scenario("field", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0))
        val opened = Records(rules = 1, { Place(scenario) }, listOf(MoraleCodec)).saveAndOpen(alone)
        return world.copy().also { it.parts[Morale.NAME] = opened.parts.getValue(Morale.NAME) }
    }

    /** Two men on one spot gave up. They have 7 and 3 rounds left. */
    private fun twoGuns(): Pair<World, List<Long>> {
        val world = field()
        world.soldier.pos = Vec2(10.5, 10.0)
        val men = world.bringIn(*Array(2) { FoeKind.BANDOOKCHI to Vec2(10.0, 10.0) })
        world.play(1)
        for ((man, rounds) in men.zip(listOf(7, 3))) {
            val foe = world.foe(man)!!
            val gun = disarm(world, foe)!!.also { it.rounds = rounds }
            foe.surrendered = true
            Morale.of(world).prisoners[man] = Prisoner(world.tick, world.addItem(gun.weapon.id, foe.pos, gun = gun))
        }
        return world to men
    }

    /** The soldier sees a prisoner and sets out. An enemy keeps him busy while this happens, and then the enemy is gone. */
    private fun afterFight(meanwhile: World.(Long) -> Unit): Pair<World, Long> {
        val world = field()
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 35.0))
        world.foe(man)!!.surrendered = true
        val pilot = tyingPilot { Input() }
        world.play(20, pilot)
        val enemy = world.addFoe(FoeKind.BHAARI, Vec2(60.0, 50.0))
        world.play(30, pilot)
        assertEquals(true, enemy in world.visible)
        world.meanwhile(man)
        world.play(2, pilot)
        world.foes.removeAll { it.id == enemy }
        world.visible -= enemy
        world.play(900, pilot)
        return world to man
    }

    @Test
    fun `Morale · whoever can be at a way out or a shelter gets there`() {
        val lost = mutableListOf<String>()
        var played = 0
        for (seed in 1L..200L) {
            val rng = Rng(seed)
            // In a corner, on the edge, or somewhere among the walls.
            val goal = when (seed % 4) {
                0L -> Vec2(rng.pick(listOf(0.0, 100.0)), rng.pick(listOf(0.0, 100.0)))
                1L -> Vec2(rng.between(0.0, 100.0), 0.0)
                else -> Vec2(rng.between(30.0, 70.0), rng.between(10.0, 30.0))
            }
            val world = field(goal)
            repeat(12) {
                val (w, h) = rng.pick(listOf(6.0 to 0.4, 0.4 to 6.0, 1.0 to 1.0, 2.5 to 0.4))
                val (x, y) = goal + Vec2(rng.between(-3.0, 3.0), rng.between(-3.0, 3.0))
                val holdsGoal = goal.x in x - 0.02..x + w + 0.02 && goal.y in y - 0.02..y + h + 0.02
                if (!holdsGoal) world.addCover(CoverKind.BRICK_WALL, box(x, y, w, h))
            }
            world.soldier.pos = Vec2(50.0, 95.0)
            val from = Vec2(50.0, 50.0)
            if (!canBeThere(world, from, goal)) continue
            played++
            val man = world.bringIn(FoeKind.BANDOOKCHI to from).single()
            world.civilians += Civilian(500, from)
            free(world, 500, goal)
            world.play(1)
            world.lose(man)
            val events = world.play(1500)
            if (Escaped(man) !in events) lost += "seed $seed: runner to $goal is at ${world.foe(man)?.pos}, gave up ${world.foe(man)?.surrendered}"
            if (Sheltered(500) !in events) lost += "seed $seed: freed person to $goal is at ${world.civilians[0].pos}"
        }
        assertEquals(true, played > 60, "Only $played")
        assertEquals(emptyList(), lost, "${lost.size} of ${2 * played}")
    }

    @Test
    fun `Morale · a door in a gap too narrow for a body still lets men out`() {
        for (gap in listOf(0.3, 0.6)) {
            val world = field(Vec2(50.0, 20.2))
            world.addCover(CoverKind.BRICK_WALL, box(0.0, 20.0, 50.0 - gap / 2, 0.4))
            world.addCover(CoverKind.BRICK_WALL, box(50.0 + gap / 2, 20.0, 50.0 - gap / 2, 0.4))
            world.soldier.pos = Vec2(50.0, 90.0)
            val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 35.0)).single()
            world.play(1)
            assertEquals(true, canBeThere(world, Vec2(50.0, 35.0), Vec2(50.0, 20.2)))
            world.lose(man)
            assertEquals(true, Escaped(man) in world.play(400), "Gap $gap")
        }
    }

    @Test
    fun `Morale · after a load the tying begins again, because no finger was down`() {
        val world = field()
        world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 49.0)))!!.surrendered = true
        world.play(40) { Input(tie = true) }
        val opened = saved(world).also { it.forgetFingers() }
        val events = opened.play(59) { Input(tie = true) }
        assertEquals(emptyList(), events.filterIsInstance<Tied>())
        assertEquals(1, opened.play(2) { Input(tie = true) }.filterIsInstance<Tied>().size)
    }

    @Test
    fun `Morale · he does not know where a man went whom he lost from sight`() {
        val (world, _) = afterFight { man ->
            // Armed again he walked off, and gave up once more where nobody saw it.
            addCover(CoverKind.BRICK_WALL, box(0.0, 20.0, 90.0, 1.0))
            foe(man)!!.pos = Vec2(85.0, 10.0)
        }
        assertEquals(emptySet(), Morale.of(world).tied.keys, "He walked to ${world.soldier.pos}")
    }

    @Test
    fun `Morale · one pilot in two runs does not know in the second what he saw in the first`() {
        val pilot = tyingPilot { Input() }
        fun world(at: Vec2) = field().also { it.foe(it.addFoe(FoeKind.BANDOOKCHI, at))!!.surrendered = true }
        world(Vec2(50.0, 40.0)).play(20, pilot)
        // This man has the same number, but nobody has seen him.
        val second = world(Vec2(50.0, 20.0))
        second.addCover(CoverKind.BRICK_WALL, box(30.0, 30.0, 40.0, 1.0))
        second.play(60, pilot)
        assertEquals(Vec2(50.0, 50.0), second.soldier.pos)
    }

    @Test
    fun `Morale · a crowd gets out by one door in a corner, saved on the way or not`() {
        val world = field(Vec2(0.0, 0.0))
        world.addCover(CoverKind.BRICK_WALL, box(1.2, 0.0, 0.4, 12.0))
        world.soldier.pos = Vec2(95.0, 95.0)
        val squads = List(5) { row -> world.bringIn(*Array(6) { FoeKind.BANDOOKCHI to Vec2(20.0 + it, 20.0 + row) }) }
        world.play(1)
        squads.forEach { world.lose(it[0]) }
        world.play(60)
        val opened = saved(world)
        assertEquals(world.fingerprint(), opened.fingerprint())
        val (events, again) = listOf(world, opened).map { it.play(1200) }
        assertEquals(events, again)
        assertEquals(squads.flatten(), events.filterIsInstance<Escaped>().map { it.who }.sorted())
        assertEquals(emptySet(), Morale.of(world).fleeing.keys)
    }

    @Test
    fun `Morale · two men on one spot take back their own guns`() {
        val (world, men) = twoGuns()
        world.soldier.pos = Vec2(90.0, 90.0)
        world.play(600)
        val opened = saved(world)
        for (one in listOf(world, opened)) {
            assertEquals(men.map(::TookUpArms), one.play(700).filterIsInstance<TookUpArms>())
            assertEquals(0, one.items.size)
            assertEquals(listOf(7, 3), men.map { man -> one.copy().let { disarm(it, it.foe(man)!!)?.rounds } })
        }
        assertEquals(world.fingerprint(), opened.fingerprint())
    }

    @Test
    fun `Morale · a gun the soldier takes or swaps arms nobody`() {
        for (swaps in listOf(false, true)) {
            val (world, men) = twoGuns()
            if (swaps) for (slot in listOf(Slot.LONG0, Slot.LONG1)) world.soldier[slot] = world.newGun(Weapon.AK)
            val own = world.items.find { it.id == Morale.of(world).prisoners.getValue(men[0]).dropped }!!
            assertEquals(true, takeGun(world, own))
            assertEquals(if (swaps) 2 else 1, world.items.size)
            world.soldier.pos = Vec2(90.0, 90.0)
            assertEquals(listOf(TookUpArms(men[1])), world.play(1300).filterIsInstance<TookUpArms>(), "Swapped: $swaps")
            assertEquals(true, world.foe(men[0])!!.surrendered)
        }
    }

    @Test
    fun `Morale · after a fight elsewhere he goes back to the man he had set out for`() {
        val (world, man) = afterFight { soldier.pos = Vec2(50.0, 80.0) }
        assertEquals(setOf(man), Morale.of(world).tied.keys)
    }

    @Test
    fun `Morale · one freed person with a way is not held up by many without`() {
        val world = field()
        world.addCover(CoverKind.BRICK_WALL, box(0.0, 80.0, 100.0, 1.0))
        for (id in 500L..560L) world.civilians += Civilian(id, Vec2(20.0, 20.0))
        for (id in 500L..559L) free(world, id, Vec2(20.0, 90.0))
        free(world, 560, Vec2(20.0, 40.0))
        val at = (1..900).firstOrNull { Sheltered(560) in world.play(1) }
        assertEquals(true, at != null && at < 10 * 30, "He arrives after $at ticks")
    }

    @Test
    fun `Morale · a run saved at any moment plays on the same`() {
        val world = field(Vec2(0.0, 0.0), Vec2(100.0, 50.0))
        world.addCover(CoverKind.BRICK_WALL, box(60.0, 30.0, 1.0, 40.0))
        val men = world.bringIn(*Array(6) { FoeKind.BANDOOKCHI to Vec2(48.5 + 0.5 * it, if (it < 3) 49.0 else 25.0) })
        men.forEach(world::alarm)
        for (shelter in listOf(Vec2(70.0, 50.0), Vec2(0.0, 100.0))) {
            // A save asks for a number that the world gave out itself.
            val id = world.newGun(Weapon.PISTOL).serial
            world.civilians += Civilian(id, Vec2(20.0, 20.0))
            free(world, id, shelter)
        }
        world.play(20)
        world.lose(men[0])
        val held: (World) -> Input = { Input(tie = it.tick < 200) }
        for (stop in listOf(1, 1, 5, 23, 40, 60, 200, 700)) {
            world.play(stop, held)
            val opened = saved(world)
            assertEquals(world.fingerprint(), opened.fingerprint(), "Tick ${world.tick}")
            val copy = world.copy()
            assertEquals(copy.play(250, held), opened.play(250, held), "Tick ${world.tick}")
            assertEquals(copy.fingerprint(), opened.fingerprint(), "Tick ${world.tick}")
        }
        assertEquals(true, Morale.of(world).tied.isNotEmpty())
    }

    @Test
    fun `Morale · a man killed from beyond earshot keeps his squad from recovering for ten seconds`() {
        val world = Scenario("range", Size(100.0, 200.0), soldier = Vec2(50.0, 130.0)).world(7)
        // His friends stand far from the line of the round, so nobody feels, hears or sees anything.
        val men = world.bringIn(*Array(4) { FoeKind.BANDOOKCHI to Vec2(50.0 + 12 * it, 20.0) })
        world.soldier[Slot.LONG0] = world.newGun(Weapon.DMR)
        world.soldier[Slot.SIDE] = null
        world.foe(men[0])!!.hp = 1.0
        world.play(1)
        assertEquals(true, (1..300).any { world.play(1) { Input(tap = men[0]) }.any { it is Event.Kill } })
        val hold: (World) -> Input = { Input(holdFire = true) }
        val left = Morale.of(world)[1]!!.morale
        world.play(300, hold)
        assertEquals(true, men.drop(1).none(world::alert), "They know nothing, so only this rule holds them down")
        assertEquals(left, Morale.of(world)[1]!!.morale)
        world.play(30, hold)
        assertEquals(left + 1.0, Morale.of(world)[1]!!.morale, 1e-6)
    }

    @Test
    fun `Morale · a gun under rubble still arms the man who stands there`() {
        val (world, men) = twoGuns()
        world.soldier.pos = Vec2(90.0, 90.0)
        world.addCover(CoverKind.BOULDER, Shape.Circle(10.0, 10.0, 1.0))
        val events = world.play(1300)
        assertEquals(men.map(::TookUpArms), events.filterIsInstance<TookUpArms>())
    }

    @Test
    fun `Morale · a freed person who finds a way waits only a second again`() {
        val world = field()
        world.civilians += Civilian(500, Vec2(20.0, 20.0))
        fun wall() = world.addCover(CoverKind.BRICK_WALL, box(0.0, 30.0, 100.0, 1.0))
        val shut = wall()
        free(world, 500, Vec2(20.0, 60.0))
        fun waits() = Morale.of(world).freed.getValue(500).wait / 30
        world.play(1 + 30 + 60 + 120)
        assertEquals(8, waits(), "One, two and four seconds were not enough")
        world.removeCover(shut)
        world.play(241)
        assertEquals(1, waits())

        // The way closes again before he is through. His first look at the wall doubles a short wait, not the old long one.
        wall()
        world.play(75)
        assertEquals(true, world.civilians.single().pos.y < 30.0)
        assertEquals(2, waits())
    }

    @Test
    fun `Morale · he takes the near side of a door and does not walk round the wall`() {
        for (from in listOf(35.0, 5.0)) {
            val world = field(Vec2(50.0, 20.2))
            world.addCover(CoverKind.BRICK_WALL, box(0.0, 20.0, 49.7, 0.4))
            world.addCover(CoverKind.BRICK_WALL, box(50.3, 20.0, 39.7, 0.4))
            world.soldier.pos = Vec2(50.0, 90.0)
            val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, from)).single()
            world.play(1)
            world.lose(man)
            assertEquals(true, Escaped(man) in world.play(200), "From $from")
        }
    }

    @Test
    fun `Morale · when something lands on his place he takes another one`() {
        val world = field(Vec2(50.0, 0.0))
        world.soldier.pos = Vec2(50.0, 90.0)
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 20.0)).single()
        world.play(1)
        world.lose(man)
        world.play(30)
        val (x, y) = Morale.of(world).fleeing.getValue(man).place!!
        world.addCover(CoverKind.SANDBAG_WALL, box(x - 0.1, y - 0.1, 0.2, 0.2))
        assertEquals(true, Escaped(man) in world.play(300))
    }

    @Test
    fun `Morale · one man looks for his way in each tick`() {
        val world = field(Vec2(50.0, 0.0))
        world.soldier.pos = Vec2(50.0, 90.0)
        val men = world.bringIn(*Array(4) { FoeKind.BANDOOKCHI to Vec2(40.0 + 5 * it, 20.0) })
        world.play(1)
        world.lose(men[0])
        val found = List(5) {
            world.play(1)
            Morale.of(world).fleeing.values.count { it.place != null }
        }
        assertEquals(listOf(0, 1, 2, 3, 4), found, "They break in the first tick")
    }

    @Test
    fun `Morale · many without a way do not keep one man from finding his`() {
        val world = field(Vec2(50.0, 0.0))
        world.soldier.pos = Vec2(50.0, 95.0)
        for (wall in listOf(box(20.0, 40.0, 60.0, 0.4), box(20.0, 50.0, 60.4, 0.4), box(20.0, 40.0, 0.4, 10.0), box(80.0, 40.0, 0.4, 10.0))) {
            world.addCover(CoverKind.BRICK_WALL, wall)
        }
        val shutIn = List(4) { row -> world.bringIn(*Array(8) { FoeKind.BANDOOKCHI to Vec2(25.0 + 6 * it, 42.0 + 2 * row) }) }
        val outside = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 30.0)).single()
        world.play(1)
        for (man in shutIn.map { it[0] } + outside) world.lose(man)
        assertEquals(true, Escaped(outside) in world.play(500))
    }

    @Test
    fun `Morale · when his way out is shut in front of him he takes another`() {
        val door = Vec2(50.0, 20.2)
        val world = field(door, Vec2(50.0, 99.0))
        world.addCover(CoverKind.BRICK_WALL, box(0.0, 20.0, 49.85, 0.4))
        world.addCover(CoverKind.BRICK_WALL, box(50.15, 20.0, 49.85, 0.4))
        world.soldier.pos = Vec2(5.0, 40.0)
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 30.0)).single()
        world.play(1)
        world.lose(man)
        world.play(30)
        assertEquals(door, Morale.of(world).fleeing.getValue(man).to)
        world.addCover(CoverKind.BRICK_WALL, box(49.85, 20.3, 0.3, 0.1))
        val events = world.play(1500)
        assertEquals(true, Escaped(man) in events, "He stands at ${world.foe(man)?.pos}")
    }

    @Test
    fun `Morale · whoever already stands at a way out needs no place to go to`() {
        // The slot is too narrow for a body, and no place that he tries in front of it is free. His own is.
        val world = field(Vec2(50.0, 30.35))
        world.addCover(CoverKind.BRICK_WALL, box(0.0, 30.0, 49.85, 1.0))
        world.addCover(CoverKind.BRICK_WALL, box(50.15, 30.0, 49.85, 1.0))
        world.soldier.pos = Vec2(50.0, 90.0)
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 31.34)).single()
        world.play(1)
        world.lose(man)
        assertEquals(true, Escaped(man) in world.play(10))
    }
}

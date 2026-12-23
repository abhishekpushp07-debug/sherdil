package app.sherdil.ai.n026

import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.squads.Arrived
import app.sherdil.rules.Body
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.bestTarget
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.hostile
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class MoraleTest {
    private val below = FakeBelow()
    private var shooting = {}
    private var arriving = listOf<Vec2>()

    /** The director's rule comes after morale's own, as it will in the game. */
    private val rules = Rules.BASE.with(Stage.FIRE) { shooting() }.withMorale(below)
        .with(Stage.DAMAGE) { world -> arriving.mapTo(world.events) { Arrived(squad = 9, at = it) } }
    private val world = field()

    /** Adds a squad in a row along the north of the field. */
    private fun squad(id: Long, vararg kinds: FoeKind): List<Long> {
        val men = kinds.mapIndexed { index, kind -> world.addFoe(kind, Vec2(40.0 + index, 30.0)) }
        below.squads += Roster(id, men)
        return men
    }

    private fun squad(id: Long, size: Int) = squad(id, *Array(size) { FoeKind.BANDOOKCHI })

    private fun morale(squad: Long) = Morale.of(world)[squad]?.morale

    private fun tick(input: Input = Input(), shots: () -> Unit = {}) {
        shooting = shots
        rules.step(world, input)
        arriving = emptyList()
    }

    private fun blast(at: Vec2, by: Long = world.soldier.id) = Exploded(by, at, radius = 5.0, thrownTick = world.tick)

    /** A real round that always finds him. */
    private fun shoot(man: Long, by: Body = world.soldier) = shootAt(world, by, Weapon.INSAS, world.foe(man)!!, chance = 1.0)

    private fun kill(man: Long, by: Body = world.soldier) {
        world.foe(man)!!.hp = 1.0
        shoot(man, by)
    }

    @Test
    fun `Morale · a squad starts at a hundred`() {
        squad(1, size = 3)
        squad(2, size = 6)
        tick()
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        assertEquals(listOf<Int?>(3, 6), listOf(Morale.of(world)[1]?.size, Morale.of(world)[2]?.size))

        below.squads = below.squads.map { Roster(it.id, it.men.drop(1)) }
        tick()
        assertEquals(3, Morale.of(world)[1]?.size, "A squad remembers how many it was")
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val without = world.copy().also { it.parts[Morale.NAME] = Morale() }
        assertNotEquals(world.fingerprint(), without.fingerprint())

        val amounts = with(Nerve) { listOf(START, DEATH, CROSSFIRE, SARDAR, SARDAR_FLOOR, GRENADE, HELP, RECOVER, SHAKEN, BROKEN) }
        assertEquals(listOf(100.0, 80.0, 10.0, 40.0, 31.0, 10.0, 25.0, 1.0, 30.0, 15.0), amounts)
    }

    @Test
    fun `Morale · a death costs its share`() {
        val four = squad(1, size = 4)
        val eight = squad(2, size = 8)
        tick { kill(four[0]) }
        assertEquals(listOf<Double?>(80.0, 100.0), listOf(morale(1), morale(2)))
        tick()
        assertEquals(80.0, morale(1), "One death counts once")

        // The squad below may forget a man as soon as he falls, and another man's bullet hurts just as much.
        tick {
            kill(four[1])
            kill(eight[0], by = world.foe(eight[1])!!)
            below.squads = listOf(Roster(1, four.drop(2)), Roster(2, eight.drop(1)))
        }
        assertEquals(listOf<Double?>(60.0, 90.0), listOf(morale(1), morale(2)))

        val fresh = squad(3, size = 4)
        tick {
            kill(fresh[0])
            below.squads = listOf(Roster(1, four.drop(2)), Roster(2, eight.drop(1)), Roster(3, fresh.drop(1)))
        }
        assertEquals(4 to 80.0, Morale.of(world)[3]?.let { it.size to it.morale }, "He counts even when he falls on the first tick")

        Morale.of(world)[1]!!.morale = 5.0
        tick { kill(four[2]) }
        assertEquals(0.0, morale(1))
    }

    @Test
    fun `Morale · a man without a squad is a squad of one`() {
        val pair = squad(1, size = 2)
        val loner = world.addFoe(FoeKind.PEHREDAR, Vec2(60.0, 30.0))
        val dead = world.addFoe(FoeKind.PEHREDAR, Vec2(62.0, 30.0))
        world.foe(dead)!!.hp = 0.0
        tick()
        assertEquals(1 to 100.0, Morale.of(world)[-loner - 1]?.let { it.size to it.morale })
        assertNull(Morale.of(world)[-dead - 1])
        tick { kill(loner) }
        assertEquals(listOf<Double?>(20.0, 100.0), listOf(morale(-loner - 1), morale(1)))

        // His new squad pays for him, not the one he left.
        val last = world.addFoe(FoeKind.PEHREDAR, Vec2(64.0, 30.0))
        tick()
        below.squads = listOf(Roster(1, pair + last))
        tick { kill(last) }
        assertEquals(listOf<Double?>(100.0, 60.0), listOf(morale(-last - 1), morale(1)))

        // A man his squad no longer lists has not become a stranger to it.
        below.squads = emptyList()
        tick()
        assertNull(Morale.of(world)[-pair[0] - 1])
        tick { kill(pair[0]) }
        assertEquals(20.0, morale(1))
    }

    /**
     * Two men side by side are hit at these ticks. The number is where the soldier stands then, in degrees clockwise
     * from north around the middle of the two. Answers what is left of their morale.
     */
    private fun moraleAfter(vararg hits: Pair<Int, Double>): Double? {
        world.foes.clear()
        world.parts.clear()
        below.squads = emptyList()
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.hp = 10_000.0
        for (now in 0..hits.last().first) tick {
            for ((_, degrees) in hits.filter { it.first == now }) {
                world.soldier.pos = Vec2(40.5, 30.0) + forward(degrees * PI / 180) * 15.0
                shoot(men[now % 2])
            }
        }
        return morale(1)
    }

    @Test
    fun `Morale · crossfire costs ten`() {
        assertEquals(90.0, moraleAfter(0 to 0.0, 60 to 90.0), "North, then east two seconds later")
        assertEquals(100.0, moraleAfter(0 to 0.0, 60 to 30.0), "Nearly the same side")
        assertEquals(100.0, moraleAfter(0 to 0.0, 120 to 90.0), "Four seconds apart")

        assertEquals(90.0, moraleAfter(0 to 0.0, 1 to 60.0), "Sixty degrees is enough")
        assertEquals(100.0, moraleAfter(0 to 0.0, 1 to 59.0))
        assertEquals(90.0, moraleAfter(0 to 330.0, 1 to 30.0), "Across north")
        assertEquals(100.0, moraleAfter(0 to 350.0, 1 to 10.0), "Twenty degrees across north")
        assertEquals(90.0, moraleAfter(0 to 0.0, 90 to 90.0), "Three seconds is still in time")
        assertEquals(100.0, moraleAfter(0 to 0.0, 91 to 90.0))

        assertEquals(90.0, moraleAfter(0 to 0.0, 30 to 40.0, 60 to 80.0), "Any two hits count, not only neighbours")
        assertEquals(90.0, moraleAfter(0 to 0.0, 1 to 90.0, 2 to 0.0, 90 to 90.0), "Once in three seconds")
        assertEquals(80.0, moraleAfter(0 to 0.0, 1 to 90.0, 2 to 0.0, 91 to 90.0), "And again after them")
    }

    @Test
    fun `Morale · one gun in one place is no crossfire`() {
        // Seen from the soldier, one man is due north and the other due east.
        val spread = listOf(Vec2(50.0, 40.0), Vec2(60.0, 50.0)).map { world.addFoe(FoeKind.BHAARI, it) }
        below.squads = listOf(Roster(1, spread))
        tick { shoot(spread[0]) }
        tick { shoot(spread[1]) }
        assertEquals(100.0, morale(1))

        val other = world.addFoe(FoeKind.BHAARI, Vec2(80.0, 20.0))
        world.soldier.pos = Vec2(80.0, 40.0)
        tick { shoot(spread[0], by = world.foe(other)!!) }
        assertEquals(100.0, morale(1), "Only the soldier's own hits count")

        val last = world.addFoe(FoeKind.BANDOOKCHI, Vec2(20.0, 70.0))
        below.squads += Roster(2, listOf(last))
        world.soldier.pos = Vec2(20.0, 60.0)
        tick { shoot(last) }
        world.soldier.pos = Vec2(30.0, 70.0)
        tick { kill(last) }
        assertEquals(10.0, morale(2), "The hit that kills the last man still comes from a second side")
    }

    @Test
    fun `Morale · the sardar holds and his fall shakes`() {
        val led = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        val leaderless = squad(2, size = 5)
        tick()
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        for (losses in 1..4) tick {
            kill(led[losses])
            kill(leaderless[losses])
        }
        assertEquals(36.0, morale(1), "Four of five at 16 each")
        assertEquals(36.0, morale(2))
        Morale.of(world)[1]!!.morale = 40.0
        val late = world.addFoe(FoeKind.BANDOOKCHI, Vec2(45.0, 30.0))
        val later = world.addFoe(FoeKind.BANDOOKCHI, Vec2(46.0, 30.0))
        below.squads = listOf(Roster(1, led + late + later), Roster(2, leaderless))
        tick {
            kill(late)
            kill(leaderless[0])
        }
        assertEquals(listOf<Double?>(31.0, 20.0), listOf(morale(1), morale(2)), "Only the squad with a leader holds")
        Morale.of(world)[1]!!.morale = 20.0
        tick { kill(later) }
        assertEquals(20.0, morale(1), "He keeps it from falling, he does not lift it")

        Morale.of(world)[1]!!.morale = 90.0
        tick { kill(led[0]) }
        assertEquals(50.0, morale(1), "Forty, and no share on top")
        Morale.of(world)[1]!!.morale = 31.0
        val last = world.addFoe(FoeKind.BANDOOKCHI, Vec2(47.0, 30.0))
        below.squads = listOf(Roster(1, led + last))
        tick { kill(last) }
        assertEquals(15.0, morale(1), "Nobody holds them now")
    }

    @Test
    fun `Morale · a sardar who falls with his men holds nobody`() {
        val men = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        tick { men.drop(1).forEach { kill(it) } }
        assertEquals(40.0, morale(1))
        tick { kill(men[0]) }
        assertEquals(0.0, morale(1))

        val others = squad(2, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        tick { others.take(3).reversed().forEach { kill(it) } }
        assertEquals(20.0, morale(2), "Forty for him and twenty for each of the two")
    }

    @Test
    fun `Morale · blasts lower and arrivals raise`() {
        val near = squad(1, size = 4)
        val far = world.addFoe(FoeKind.BANDOOKCHI, Vec2(40.0, 90.0))
        below.squads += Roster(2, listOf(far))
        tick { world.events += listOf(blast(Vec2(41.0, 30.0))) }
        assertEquals(listOf<Double?>(90.0, 100.0), listOf(morale(1), morale(2)), "Once for the squad, however many men it reaches")
        tick { world.events += listOf(blast(Vec2(40.0, 25.0)), blast(Vec2(43.0, 35.0))) }
        assertEquals(70.0, morale(1), "Each blast counts, and its edge is still inside")
        tick { world.events += listOf(blast(Vec2(40.0, 24.9)), blast(Vec2(41.0, 30.0), by = far)) }
        assertEquals(70.0, morale(1), "Out of reach, or not thrown by the soldier")
        tick {
            kill(near[3])
            world.events += listOf(blast(Vec2(48.0, 30.0)))
        }
        assertEquals(40.0, morale(1), "It reached only the man it killed")
        tick { world.events += listOf(blast(Vec2(48.0, 30.0))) }
        assertEquals(40.0, morale(1), "His body feels nothing")

        Morale.of(world)[2]!!.morale = 50.0
        tick { arriving = listOf(Vec2(40.0, 70.0), Vec2(42.0, 70.0)) }
        assertEquals(listOf<Double?>(65.0, 75.0), listOf(morale(1), morale(2)), "Forty metres is near enough, and one group is one help")
        tick { arriving = listOf(Vec2(40.0, 71.0)) }
        assertEquals(listOf<Double?>(65.0, 100.0), listOf(morale(1), morale(2)))
        tick { arriving = listOf(Vec2(40.0, 71.0)) }
        assertEquals(100.0, morale(2), "Never above a hundred")
    }

    @Test
    fun `Morale · a calm squad finds its nerve again`() {
        val men = squad(1, size = 2)
        val gone = squad(2, size = 1)
        tick { kill(gone[0]) }
        Morale.of(world)[1]!!.morale = 50.0
        below.calm += men[0]
        repeat(30) { tick() }
        assertEquals(50.0, morale(1), "One of them still fights")
        below.calm += men[1]
        repeat(30) { tick() }
        assertEquals(51.0, morale(1)!!, 1e-9)
        assertEquals(20.0, morale(2), "Nobody is left to find it")

        Morale.of(world)[1]!!.morale = 70.0
        tick { kill(men[0]) }
        assertEquals(30.0 + 1.0 / 30, morale(1)!!, 1e-9)
        Morale.of(world)[1]!!.morale = 99.99
        tick()
        assertEquals(100.0, morale(1))
    }

    private fun nerve() = world.events.filterIsInstance<NerveLost>()

    @Test
    fun `Morale · each break point speaks once`() {
        val men = squad(1, size = 8)
        val shaken = NerveLost(1, NerveLevel.SHAKEN)
        val broken = NerveLost(1, NerveLevel.BROKEN)
        for (man in men.take(6)) {
            tick { kill(man) }
            assertEquals(emptyList(), nerve(), "${morale(1)} is still above thirty")
        }
        tick { kill(men[6]) }
        assertEquals(30.0 to listOf(shaken), morale(1) to nerve())
        var last = men[7]
        fun shake() = tick { world.events += listOf(blast(world.foe(last)!!.pos)) }
        tick()
        assertEquals(emptyList(), nerve())
        shake()
        assertEquals(20.0 to emptyList(), morale(1) to nerve())
        shake()
        assertEquals(10.0 to listOf(broken), morale(1) to nerve())

        // He runs now. Someone new stands in his place.
        last = world.addFoe(FoeKind.BANDOOKCHI, Vec2(60.0, 20.0))
        below.squads = listOf(Roster(1, men + last))
        shake()
        assertEquals(0.0 to emptyList(), morale(1) to nerve())

        // Calm brings him back over thirty, so he can lose his nerve once more.
        Morale.of(world)[1]!!.morale = 29.99
        below.calm += last
        tick()
        assertEquals(emptyList(), nerve())
        shake()
        assertEquals(listOf(shaken), nerve())

        tick { arriving = listOf(world.foe(last)!!.pos) }
        assertEquals(emptyList(), nerve())
        tick { Morale.of(world)[1]!!.morale = 15.0 }
        assertEquals(listOf(shaken, broken), nerve(), "Past both at once, whatever stage lowered it")
    }

    @Test
    fun `Morale · squads lose their nerve in the order of their numbers`() {
        val second = squad(2, FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        val first = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        tick {
            kill(second[1])
            kill(first[1])
        }
        assertEquals(listOf<Double?>(60.0, 60.0), listOf(morale(1), morale(2)))
        assertEquals(emptyList(), nerve())
        Morale.of(world)[1]!!.morale = 70.0 + 1e-12
        Morale.of(world)[2]!!.morale = 55.0
        tick {
            kill(second[0])
            kill(first[0])
        }
        assertEquals(listOf(NerveLost(1, NerveLevel.SHAKEN), NerveLost(2, NerveLevel.SHAKEN), NerveLost(2, NerveLevel.BROKEN)), nerve(), "Rounding never holds a squad together")
    }

    @Test
    fun `Morale · help in the same tick comes too late to hide a break`() {
        val men = squad(1, size = 2)
        val shaken = NerveLost(1, NerveLevel.SHAKEN)
        tick()
        Morale.of(world)[1]!!.morale = 60.0
        tick {
            kill(men[0])
            arriving = listOf(Vec2(41.0, 30.0))
        }
        assertEquals(45.0 to listOf(shaken), morale(1) to nerve())
        tick()
        assertEquals(emptyList(), nerve())

        // Calm is slower than help, and just as late.
        below.calm += men[1]
        Morale.of(world)[1]!!.morale = 40.0
        tick { world.events += listOf(blast(Vec2(41.0, 30.0))) }
        assertEquals(listOf(shaken), nerve())
        assertEquals(30.0 + 1.0 / 30, morale(1)!!, 1e-9)
    }

    /** The soldier's blast at the first man brings his squad to exactly this. */
    private fun shakeTo(left: Double, squad: Long, men: List<Long>) {
        Morale.of(world)[squad]!!.morale = left + 10.0
        tick { world.events += listOf(blast(world.foe(men[0])!!.pos)) }
    }

    /** One man of a fresh pair runs. Answers where he wants to go. */
    private fun wayOut(from: Vec2, vararg exits: Vec2): Vec2 {
        world.foes.clear()
        world.parts.clear()
        below.exits = exits.toList()
        below.runs.clear()
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.pos = from
        tick()
        shakeTo(30.0, 1, men)
        tick()
        return below.runs.single().second
    }

    @Test
    fun `Morale · shaken weak men flee`() {
        val men = squad(1, size = 5)
        men.zip(listOf(50.0, 80.0, 50.0, 100.0, 20.0)) { man, hp ->
            world.foe(man)!!.hp = hp
            world.foe(man)!!.aiming = true
        }
        // The soldier stands south-east of them, and so do the two nearest ways out.
        val north = Vec2(42.0, 2.0)
        below.exits = listOf(Vec2(45.0, 40.0), Vec2(50.0, 45.0), Vec2(0.0, 30.0), north)
        tick()
        shakeTo(31.0, 1, men)
        tick()
        assertEquals(emptySet(), below.stopped)

        shakeTo(30.0, 1, men)
        val weak = setOf(men[4], men[0])
        assertEquals(weak, below.stopped, "The two weakest of five, and of equals the lower number")
        assertEquals(weak, men.filter { !world.foe(it)!!.aiming }.toSet())
        val before = men.associateWith { world.foe(it)!!.pos }
        repeat(30) { tick() }
        for (man in men) {
            val foe = world.foe(man)!!
            if (man in weak) assertEquals(distance(before[man]!!, north) - 5.0, distance(foe.pos, north), 1e-6)
            else assertEquals(before[man], foe.pos, "The others fight on")
        }
        assertEquals(weak, below.runs.map { it.first }.toSet())
        assertEquals(setOf(north), below.runs.map { it.second }.toSet())

        world.foe(men[4])!!.hp = 0.0
        below.runs.clear()
        tick()
        assertEquals(listOf(men[0]), below.runs.map { it.first }, "The dead do not run")
    }

    @Test
    fun `Morale · a runner picks the best way out`() {
        // The soldier is twenty metres south of him.
        world.soldier.pos = Vec2(50.0, 60.0)
        val man = Vec2(50.0, 40.0)
        assertEquals(Vec2(70.0, 40.0), wayOut(man, Vec2(50.0, 0.0), Vec2(70.0, 40.0), Vec2(60.0, 41.0)), "A right angle is away enough")
        assertEquals(Vec2(90.0, 45.0), wayOut(man, Vec2(50.0, 70.0), Vec2(90.0, 45.0), Vec2(60.0, 60.0)), "All lie his way, so the widest")
        assertEquals(Vec2(50.0, 0.35), wayOut(man), "No way out is marked, so the edge")
        assertEquals(Vec2(99.65, 40.0), wayOut(Vec2(80.0, 40.0)))
    }

    @Test
    fun `Morale · a runner without a path tries the next way out`() {
        world.soldier.pos = Vec2(50.0, 90.0)
        val (near, far, back) = listOf(Vec2(50.0, 10.0), Vec2(90.0, 10.0), Vec2(50.0, 99.0))
        below.blocked += listOf(near, back)
        assertEquals(near, wayOut(Vec2(50.0, 40.0), back, far, near))
        repeat(29) { tick() }
        assertEquals(1, below.runs.size, "One try a second")
        tick()
        assertEquals(listOf(near, far), below.runs.map { it.second })
        tick()
        assertEquals(far, below.runs.last().second)

        below.blocked += far
        below.runs.clear()
        repeat(91) { tick() }
        assertEquals(listOf(far, back, near, far), below.runs.map { it.second }, "He never stops trying")
    }

    @Test
    fun `Morale · an escaped man leaves the world`() {
        val men = squad(1, size = 4)
        val (first, second, third, fourth) = men
        world.foe(first)!!.hp = 10.0
        world.foe(second)!!.hp = 20.0
        // Five metres a second for five and a half metres. The other has ten times as far to go.
        world.foe(first)!!.pos = Vec2(50.0, 6.5)
        world.foe(second)!!.pos = Vec2(50.0, 45.0)
        below.exits = listOf(Vec2(50.0, 0.0))
        tick()
        shakeTo(30.0, 1, men)
        with(world.soldier.aim) {
            target = first
            tapped = first
        }
        val events = mutableListOf<Event>()
        repeat(32) {
            tick()
            events += world.events
        }
        assertEquals(1.1666, distance(world.foe(first)!!.pos, Vec2(50.0, 0.0)), 1e-3, "Not there yet")
        assertEquals(emptyList(), events)
        assertEquals(true, first in world.visible)
        tick { assertEquals(false, first in world.visible || first == world.soldier.aim.target || first == world.soldier.aim.tapped) }
        events += world.events
        assertEquals(listOf<Event>(Escaped(first)), events, "He is gone before anyone can shoot, and nobody killed him")
        assertEquals(listOf(second, third, fourth), world.foes.map { it.id })
        assertEquals(20.0, morale(1), "Half a loss of twenty")
        assertNull(world.problem())

        tick()
        assertEquals(emptyList(), world.events)
        assertEquals(20.0, morale(1), "He is lost only once")
        assertEquals(second, below.runs.last().first)
    }

    @Test
    fun `Morale · the last to hold hear that a man got away`() {
        val men = squad(1, size = 4)
        world.foe(men[3])!!.hp = 10.0
        world.foe(men[3])!!.pos = Vec2(50.0, 1.05)
        world.foe(men[2])!!.hp = 20.0
        below.exits = listOf(Vec2(50.0, 0.0))
        tick()
        shakeTo(25.0, 1, men)
        tick()
        assertEquals(listOf(Escaped(men[3]), NerveLost(1, NerveLevel.BROKEN)), world.events, "His leaving is what breaks them")
    }

    private fun surrendered() = world.events.filterIsInstance<Surrendered>().map { it.who }

    @Test
    fun `Morale · cornered men surrender`() {
        // The soldier is at 50, 50. Everyone but the second is within twenty metres of him.
        val places = listOf(50.0 to 40.0, 50.0 to 20.0, 40.0 to 50.0, 60.0 to 50.0, 50.0 to 60.0, 50.0 to 30.0)
        val men = squad(1, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BHAARI, FoeKind.DHAAVA)
        men.zip(places) { man, (x, y) -> world.foe(man)!!.pos = Vec2(x, y) }
        val (open, far, covered, peeking, heavy) = men
        val edge = men[5]
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(44.0, 45.0, 1.0, 10.0))
        world.foe(peeking)!!.posture = Posture.PEEK
        for (man in men) below.guns[man] = Gun(900 + man, Weapon.AK, rounds = 7)
        world.foe(open)!!.aiming = true
        world.foe(edge)!!.hp = 100.0
        tick()
        shakeTo(16.0, 1, men)
        assertEquals(emptyList(), surrendered(), "Shaken men run or fight, but keep their weapons")

        // Whoever is already running gives up as well.
        tick { world.events += listOf(blast(world.foe(heavy)!!.pos)) }
        assertEquals(listOf(open, edge), surrendered(), "Near, in the open and in plain sight")
        assertEquals(listOf(open, edge), men.filter { world.foe(it)!!.surrendered })
        assertEquals(false, world.foe(open)!!.aiming)
        assertEquals(setOf(far, covered, peeking, heavy), below.guns.keys)
        val dropped = world.items.associate { it.pos to Triple(it.itemId, it.gun?.serial, it.gun?.rounds) }
        assertEquals(mapOf(world.foe(open)!!.pos to Triple("ak", 900 + open, 7), world.foe(edge)!!.pos to Triple("ak", 900 + edge, 7)), dropped)
        assertNull(world.problem())

        below.runs.clear()
        tick()
        assertEquals(setOf(far, covered, peeking, heavy), below.runs.map { it.first }.toSet(), "The rest run")
        tick()
        assertEquals(listOf(peeking), surrendered(), "Out of cover he is as open as anyone")
        repeat(60) { tick() }
        assertEquals(false, world.foe(heavy)!!.surrendered)
        assertEquals(false, world.foe(far)!!.surrendered)
    }

    @Test
    fun `Morale · a runner with nowhere to go gives up`() {
        val men = squad(1, size = 4)
        val (near, far) = men
        world.foe(near)!!.pos = Vec2(50.0, 40.0)
        world.foe(near)!!.hp = 10.0
        world.foe(far)!!.pos = Vec2(50.0, 10.0)
        world.foe(far)!!.hp = 20.0
        for (man in men.drop(2)) world.foe(man)!!.pos = Vec2(5.0, 90.0)
        below.exits = listOf(Vec2(50.0, 1.0))
        below.blocked += below.exits
        tick()
        shakeTo(30.0, 1, men)
        tick()
        assertEquals(listOf(near), surrendered())
        assertEquals(20.0, morale(1), "Half a loss, and nobody is broken yet")
        repeat(60) {
            tick()
            assertEquals(emptyList(), surrendered())
        }
        world.soldier.pos = Vec2(50.0, 25.0)
        val given = (1..30).flatMap {
            tick()
            surrendered()
        }
        assertEquals(listOf(far), given, "He sees the soldier at the next try")
    }

    @Test
    fun `Morale · prisoners no longer weigh on their squad`() {
        val men = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        val (sardar, second, third, fourth) = men
        world.foe(sardar)!!.hp = 10.0
        world.foe(sardar)!!.pos = Vec2(50.0, 40.0)
        world.foe(second)!!.hp = 20.0
        world.foe(second)!!.pos = Vec2(45.0, 40.0)
        world.foe(fourth)!!.pos = Vec2(46.0, 40.0)
        below.exits = listOf(Vec2(50.0, 1.0))
        below.blocked += below.exits
        tick()
        tick { Morale.of(world)[1]!!.morale = 30.0 }
        Morale.of(world)[1]!!.morale = 90.0
        tick()
        assertEquals(listOf(sardar, second), surrendered())
        assertEquals(40.0, morale(1), "Forty for him and ten for the other")

        Morale.of(world)[1]!!.morale = 31.0
        tick { kill(third) }
        assertEquals(1.0, morale(1), "A captured Sardar holds nobody: twenty for the dead, ten for the last to give up")
        assertEquals(listOf(fourth), surrendered())

        // All that is left of the squad has given up.
        Morale.of(world)[1]!!.morale = 50.0
        below.calm += men
        repeat(3) {
            tick {
                arriving = listOf(world.foe(second)!!.pos)
                world.events += listOf(blast(world.foe(second)!!.pos))
            }
        }
        assertEquals(50.0, morale(1), "No help, no calm and no fear any more")
        tick { kill(sardar) }
        world.soldier.pos = Vec2(10.0, 30.0)
        tick { shoot(second) }
        tick { kill(second) }
        assertEquals(50.0, morale(1), "It lost them when they gave up")
    }

    /** A fight with this gun until the first round leaves. In that very tick the target's nerve breaks. */
    private fun surrenderUnderFire(weapon: Weapon, seed: Long) {
        val world = World(seed, Size(100.0, 100.0), Soldier(0, Vec2(50.0, 50.0), 100.0), nextId = 1, options = Options(autoReload = true))
        world.soldier.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
        world.soldier[world.soldier.hand] = world.newGun(weapon)
        world.soldier.ammo.add(weapon.calibre!!, weapon.calibre!!.carry)
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 42.0))
        val behind = world.addFoe(FoeKind.BHAARI, Vec2(50.0, 40.0))
        for (foe in world.foes) foe.hp = 100_000.0
        val below = FakeBelow()
        below.squads = listOf(Roster(1, listOf(man)), Roster(2, listOf(behind)))
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            if (it.events.any { event -> event is Event.Shot }) it.events += Exploded(0, it.foe(man)!!.pos, radius = 1.0, thrownTick = 0)
        }.withMorale(below)
        rules.step(world, Input(tap = man))
        rules.step(world, Input(tap = man))
        Morale.of(world)[1]!!.morale = 20.0
        while (!world.foe(man)!!.surrendered) {
            rules.step(world, Input(tap = man))
            check(world.tick < 300) { "$weapon never fired" }
        }
        val case = "$weapon, seed $seed"
        assertEquals(man, (world.events.first { it is Event.Shot } as Event.Shot).target, case)
        assertEquals(true, world.soldier.aim.target != man && world.soldier.aim.tapped != man, case)
        assertNull(world.soldier.aim.settledOn, case)
        val hp = world.foe(man)!!.hp
        val shots = mutableListOf<Long>()
        repeat(300) { now ->
            rules.step(world, Input(tap = man.takeIf { now % 2 == 0 }))
            world.events.filterIsInstance<Event.Shot>().mapTo(shots) { it.target }
            assertEquals(true, world.soldier.aim.target != man && world.soldier.aim.tapped != man, case)
        }
        assertEquals(setOf(behind), shots.toSet(), case)
        assertEquals(hp, world.foe(man)!!.hp, case)
    }

    @Test
    fun `Morale · no gun fires at a man who gives up, even in the middle of a burst`() {
        val guns = Weapon.entries.filter { it.firstMode != null && it.rpm > 0.0 }
        assertEquals(9, guns.size)
        for (weapon in guns) for (seed in 1L..5L) surrenderUnderFire(weapon, seed)
    }

    /**
     * The phases below are played by one rule here: whoever has not been told to stop shoots every tick. So this proves
     * that a prisoner is told to stop and that morale itself moves nobody. Whether he then really neither sees, calls,
     * shouts, throws nor shoots is for the phases below to prove.
     */
    @Test
    fun `Morale · hands up means no hostile act`() {
        val (man) = squad(1, size = 1)
        val (other) = squad(2, size = 1)
        for (foe in listOf(man, other)) world.foe(foe)!!.pos = Vec2(45.0 + foe, 40.0)
        fun fight() = tick {
            for (foe in world.foes) if (foe.id !in below.stopped) shootAt(world, foe, Weapon.AK, world.soldier, chance = 0.0)
        }
        fun shooters() = world.events.filterIsInstance<Event.Shot>().map { it.who }
        fight()
        assertEquals(listOf(man, other), shooters())
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())

        val place = world.foe(man)!!.pos
        below.asked.clear()
        repeat(60 * 30) {
            fight()
            assertEquals(listOf(other), shooters())
            assertEquals(listOf<Event>(), world.events.filter { it is Surrendered || it is Escaped || it is NerveLost })
        }
        assertEquals(true, man in world.visible, "The soldier watches him all the time")
        assertEquals(place to true, world.foe(man)!!.let { it.pos to it.surrendered })
        assertEquals(false, world.foe(man)!!.aiming)
        assertEquals(emptyList(), below.runs)
        assertEquals(setOf(other), below.asked, "Nobody counts on him in the fight")
    }

    /** A man who gave up long ago, this far from the soldier. */
    private fun prisoner(metres: Double): Long {
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 50.0 - metres))
        world.foe(man)!!.surrendered = true
        return man
    }

    private fun hold(ticks: Int) = repeat(ticks) { tick(Input(tie = true)) }

    private fun tied() = world.events.filterIsInstance<Tied>().map { it.who }

    @Test
    fun `Morale · two seconds of tying removes him`() {
        val man = prisoner(metres = 1.4)
        world.foe(man)!!.heading = 2.0
        tick()
        hold(59)
        assertEquals(emptyList(), tied())
        assertEquals(true, man in world.visible)
        hold(1)
        assertEquals(listOf(Tied(man), Intel(man, "remaining", 0)), world.events.toList())
        assertEquals(false, man in world.visible)
        assertNull(world.foe(man))
        assertEquals(mapOf(man to TiedMan(Vec2(50.0, 48.6), heading = 2.0)), Morale.of(world).tied)
        hold(60)
        assertEquals(emptyList(), tied())
        assertEquals(world.fingerprint(), world.copy().fingerprint())

        val second = prisoner(metres = 1.5)
        hold(45)
        tick()
        hold(59)
        assertEquals(emptyList(), tied(), "Letting go starts again from nothing")
        world.soldier.pos = Vec2(50.0, 50.2)
        hold(1)
        world.soldier.pos = Vec2(50.0, 50.0)
        hold(59)
        assertEquals(emptyList(), tied(), "So does stepping away")
        // Near enough for a pistol round to keep its force.
        val enemy = world.addFoe(FoeKind.BANDOOKCHI, Vec2(60.0, 60.0))
        tick(Input(tie = true)) { shootAt(world, world.foe(enemy)!!, Weapon.PISTOL, world.soldier, chance = 1.0) }
        assertEquals(1, world.events.count { it is Event.Hit && it.target == world.soldier.id })
        hold(59)
        assertEquals(emptyList(), tied(), "And a hit on the soldier")
        tick(Input(tie = true)) { shootAt(world, world.foe(enemy)!!, Weapon.PISTOL, world.soldier, chance = 0.0) }
        assertEquals(listOf(second), tied(), "A miss does not disturb him")
    }

    @Test
    fun `Morale · only a living prisoner within reach is tied`() {
        prisoner(metres = 1.7)
        val dead = prisoner(metres = 1.0)
        world.foe(dead)!!.hp = 0.0
        val fighting = world.addFoe(FoeKind.BANDOOKCHI, Vec2(51.0, 50.0))
        val walled = world.addFoe(FoeKind.BANDOOKCHI, Vec2(48.8, 50.0))
        world.foe(walled)!!.surrendered = true
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(49.3, 48.0, 0.2, 4.0))
        hold(120)
        assertEquals(4, world.foes.size)

        // Of two equally near men the lower number comes first, and a nearer one has to wait until he is done.
        val (first, twin) = List(2) { prisoner(metres = 1.3) }
        hold(30)
        val nearer = prisoner(metres = 1.2)
        hold(29)
        assertEquals(emptyList(), tied())
        hold(1)
        assertEquals(listOf(first), tied())
        hold(60)
        assertEquals(listOf(nearer), tied())
        assertEquals(true, world.foe(twin) != null && world.foe(fighting) != null)
    }

    @Test
    fun `Morale · tying starts after the tick he gave up in`() {
        val (man) = squad(1, size = 1)
        world.foe(man)!!.pos = Vec2(50.0, 49.0)
        tick()
        Morale.of(world)[1]!!.morale = 20.0
        tick(Input(tie = true)) { world.events += listOf(blast(Vec2(50.0, 49.0))) }
        assertEquals(listOf(man), surrendered())
        hold(59)
        assertEquals(emptyList(), tied())
        hold(1)
        assertEquals(listOf(man), tied())
    }

    @Test
    fun `Morale · the soldier holds his fire while he ties`() {
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier.ammo.add(Calibre.MM556, 90)
        val enemy = world.addFoe(FoeKind.BHAARI, Vec2(50.0, 60.0))
        world.foe(enemy)!!.hp = 100_000.0
        fun shots(ticks: Int, input: Input) = (1..ticks).sumOf {
            tick(input)
            world.events.count { it is Event.Shot }
        }
        assertEquals(true, shots(60, Input(tie = true)) > 0, "Nobody is there to tie")
        val idle = world.copy().also { rules.step(it, Input(holdFire = true)) }
        val asking = world.copy().also { rules.step(it, Input(holdFire = true, tie = true)) }
        assertNotEquals(idle.fingerprint(), asking.fingerprint(), "The held button is part of the state")

        prisoner(metres = 1.0)
        assertEquals(0, shots(59, Input(tie = true)))
        assertEquals(true, shots(30, Input()) > 0)
    }

    @Test
    fun `Morale · a man with his hands up or no way out stands still`() {
        val still = Vec2(0.0, 0.0)
        val men = squad(1, size = 4)
        val (near, stuck, third) = men
        world.foe(near)!!.pos = Vec2(50.0, 40.0)
        world.foe(third)!!.hp = 90.0
        world.foe(stuck)!!.hp = 10.0
        below.exits = listOf(Vec2(50.0, 1.0))
        tick()
        shakeTo(30.0, 1, men)
        tick()
        assertEquals(true, world.foe(stuck)!!.velocity != still && world.foe(third)!!.velocity != still)

        below.blocked += below.exits
        tick()
        assertEquals(listOf(still, still), listOf(stuck, third).map { world.foe(it)!!.velocity })

        world.foe(near)!!.velocity = Vec2(0.0, 3.0)
        shakeTo(15.0, 1, men)
        assertEquals(near, surrendered().first())
        assertEquals(still, world.foe(near)!!.velocity)
    }

    @Test
    fun `Morale · a small step does not undo the tying`() {
        val (left, right) = listOf(49.5, 50.5).map { x ->
            world.addFoe(FoeKind.BANDOOKCHI, Vec2(x, 49.0)).also { world.foe(it)!!.surrendered = true }
        }
        repeat(60) { now ->
            world.soldier.pos = Vec2(if (now / 10 % 2 == 0) 49.95 else 50.05, 50.0)
            hold(1)
        }
        assertEquals(listOf(left), tied())

        // Only when the man himself is out of reach does the other one's count begin.
        val third = world.addFoe(FoeKind.BANDOOKCHI, Vec2(52.2, 49.0))
        world.foe(third)!!.surrendered = true
        world.soldier.pos = Vec2(50.5, 50.0)
        hold(59)
        world.soldier.pos = Vec2(52.2, 50.0)
        hold(59)
        assertEquals(emptyList(), tied())
        hold(1)
        assertEquals(listOf(third), tied())
        assertEquals(true, world.foe(right) != null)
    }

    @Test
    fun `Morale · the bot ties a prisoner`() {
        val base = Input(mx = 1.0, sprint = true, tie = true)
        val pilot = tyingPilot { base }
        val man = prisoner(metres = 19.0)
        var ticks = 0
        do {
            tick(pilot(world))
            ticks++
        } while (tied().isEmpty() && ticks < 300)
        assertEquals(listOf(man), tied(), "Nineteen metres and two seconds fit into ten")
        assertEquals(base.copy(tie = false), pilot(world), "Then he goes on as before")

        val next = prisoner(metres = 1.0)
        world.foe(next)!!.pos = world.soldier.pos + Vec2(0.0, 1.0)
        tick()
        assertEquals(Input(tie = true), pilot(world))
        val enemy = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 90.0))
        tick()
        assertEquals(base.copy(tie = false), pilot(world), "An enemy in sight comes first")
        world.foe(enemy)!!.hp = 0.0
        tick()
        assertEquals(Input(tie = true), pilot(world), "A fallen one does not")
    }

    @Test
    fun `Morale · the bot leaves other people alone`() {
        val base = Input(my = 1.0)
        val pilot = tyingPilot { base }
        prisoner(metres = 20.5)
        val dead = prisoner(metres = 5.0)
        world.foe(dead)!!.hp = 0.0
        val hidden = world.addFoe(FoeKind.BANDOOKCHI, Vec2(60.0, 50.0))
        world.foe(hidden)!!.surrendered = true
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(55.0, 45.0, 1.0, 10.0))
        val untouched = field().also { pilot(it) }
        assertEquals(emptyMap(), untouched.parts, "Asking changes nothing")
        tick()
        assertEquals(base, pilot(world))

        // Of two he takes the nearer one.
        val (far, near) = listOf(prisoner(metres = 12.0), prisoner(metres = 9.0))
        world.foe(far)!!.pos = Vec2(38.0, 50.0)
        tick()
        assertEquals(Input(my = -1.0, tie = true), pilot(world))
        world.foe(near)!!.hp = 0.0
        assertEquals(Input(mx = -1.0, tie = true), pilot(world))
    }

    @Test
    fun `Morale · tying yields intel once`() {
        val men = squad(1, size = 6)
        val (knows, silent, running, dead, tiedBefore) = men
        squad(2, size = 3)
        Morale.of(world).intel[knows] = "bridge"
        for (man in listOf(knows, silent, tiedBefore)) {
            world.foe(man)!!.surrendered = true
            world.foe(man)!!.pos = Vec2(50.0, 49.0)
        }
        world.foe(running)!!.hp = 10.0
        world.foe(dead)!!.hp = 0.0
        assertNotEquals(world.fingerprint(), world.copy().also { Morale.of(it).intel.clear() }.fingerprint())
        assertEquals(world.fingerprint(), world.copy().fingerprint())

        val told = (1..240).flatMap {
            tick(Input(tie = true))
            world.events.filterIsInstance<Intel>()
        }
        // Two of his squad can still fight.
        assertEquals(listOf(Intel(knows, "bridge", 2), Intel(silent, "remaining", 2), Intel(tiedBefore, "remaining", 2)), told)
    }

    @Test
    fun `Morale · a man of no known squad speaks for himself alone`() {
        prisoner(metres = 1.0)
        // This one walked in after the squads were counted, so he belongs to nobody yet.
        hold(59)
        tick(Input(tie = true)) { world.addFoe(FoeKind.BANDOOKCHI, Vec2(5.0, 5.0)) }
        assertEquals(listOf(0), world.events.filterIsInstance<Intel>().map { it.remaining })
    }

    /** A man alone gives up ten metres north of the soldier, and his AK with seven rounds lies at his feet. */
    private fun disarmed(id: Long): Long {
        val (man) = squad(id, size = 1)
        world.foe(man)!!.pos = Vec2(50.0, 40.0)
        below.guns[man] = Gun(900 + man, Weapon.AK, rounds = 7)
        world.soldier.pos = Vec2(50.0, 50.0)
        tick()
        shakeTo(15.0, id, listOf(man))
        assertEquals(listOf(man), surrendered())
        return man
    }

    private fun rearmed() = world.events.filterIsInstance<TookUpArms>().map { it.who }

    /** The first of this many ticks in which someone takes up arms, counted from one. */
    private fun rearmedAfter(ticks: Int) = (1..ticks).find {
        tick()
        rearmed().isNotEmpty()
    }

    @Test
    fun `Morale · forty seconds unwatched re-arms him`() {
        val man = disarmed(1)
        world.soldier.pos = Vec2(50.0, 55.1)
        assertEquals(1200, rearmedAfter(1300), "Farther than fifteen metres is unwatched")
        assertEquals(listOf<Event>(TookUpArms(man)), world.events.toList())
        assertEquals(true, world.foe(man)!!.hostile)
        assertEquals(emptyList(), world.items.map { it.itemId })
        assertEquals(900 + man to 7, below.guns[man]?.let { it.serial to it.rounds })
        assertEquals(emptySet(), below.stopped)

        // He fights on until his squad loses its nerve again.
        world.soldier.pos = Vec2(50.0, 50.0)
        repeat(30) { tick() }
        assertEquals(true, world.foe(man)!!.hostile)
        Morale.of(world)[1]!!.morale = 30.0
        tick()
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())

        world.addCover(CoverKind.BRICK_WALL, Shape.Box(45.0, 44.0, 10.0, 1.0))
        assertEquals(1200, rearmedAfter(1300), "So is a man behind a wall")
    }

    @Test
    fun `Morale · a glimpse starts the forty seconds again`() {
        disarmed(1)
        world.soldier.pos = Vec2(50.0, 60.0)
        assertNull(rearmedAfter(39 * 30))
        world.soldier.pos = Vec2(50.0, 55.0)
        tick()
        world.soldier.pos = Vec2(50.0, 60.0)
        assertEquals(1200, rearmedAfter(1300))
    }

    @Test
    fun `Morale · only his own gun arms him again`() {
        val man = disarmed(1)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
        world.soldier.pos = Vec2(50.0, 41.0)
        tick(Input(take = world.items.single().id))
        assertEquals(listOf("insas"), world.items.map { it.itemId }, "The soldier left his own gun in its place")
        world.soldier.pos = Vec2(50.0, 60.0)
        assertNull(rearmedAfter(1300))
        assertEquals(true, world.foe(man)!!.surrendered)

        world.foes.clear()
        val dead = disarmed(2)
        world.foe(dead)!!.hp = 0.0
        val unarmed = prisoner(metres = 8.0)
        world.soldier.pos = Vec2(50.0, 90.0)
        assertNull(rearmedAfter(1300))
        assertEquals(true, world.foe(unarmed)!!.surrendered)
    }

    /** Lets the bot play until he has tied someone or the time is up. */
    private fun play(pilot: Pilot, ticks: Int) = (1..ticks).firstNotNullOfOrNull {
        tick(pilot(world))
        tied().firstOrNull()
    }

    @Test
    fun `Morale · the bot walks around a low wall`() {
        val man = prisoner(metres = 10.0)
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 45.0, 10.0, 0.8))
        tick()
        assertEquals(true, man in world.visible, "He can see him over the sandbags")
        assertEquals(man, play(tyingPilot { Input() }, ticks = 300))
    }

    @Test
    fun `Morale · the bot gives up on a man no path reaches`() {
        val man = prisoner(metres = 10.0)
        // Four low walls around him, without a gap.
        for (side in listOf(Shape.Box(46.0, 36.0, 8.0, 0.8), Shape.Box(46.0, 43.2, 8.0, 0.8), Shape.Box(46.0, 36.0, 0.8, 8.0), Shape.Box(53.2, 36.0, 0.8, 8.0))) {
            world.addCover(CoverKind.SANDBAG_WALL, side)
        }
        tick()
        assertEquals(true, man in world.visible)
        val base = Input(mx = 0.25)
        val pilot = tyingPilot { base }
        assertEquals(base, pilot(world))

        // Someone farther away can still be reached.
        val other = world.addFoe(FoeKind.BANDOOKCHI, Vec2(65.0, 50.0))
        world.foe(other)!!.surrendered = true
        assertEquals(other, play(pilot, ticks = 300))
    }

    @Test
    fun `Morale · a man who gives up mid encounter is no target any more`() {
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier.ammo.add(Calibre.MM556, 90)
        val (man) = squad(1, size = 1)
        val (other) = squad(2, FoeKind.BHAARI)
        world.foe(man)!!.pos = Vec2(50.0, 44.0)
        for (foe in world.foes) foe.hp = 100_000.0
        world.foe(other)!!.pos = Vec2(50.0, 62.0)
        repeat(30) { tick(Input(tap = man)) }
        assertEquals(listOf<Long?>(man, man, man), with(world.soldier.aim) { listOf(target, tapped, settledOn) })
        assertEquals(man, bestTarget(world))

        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())
        assertEquals(listOf<Long?>(null, null, null), with(world.soldier.aim) { listOf(target, tapped, settledOn) }, "In the same tick")
        assertEquals(other, bestTarget(world))
        tick(Input(tap = man))
        assertEquals(other, world.soldier.aim.target)
    }

    @Test
    fun `Morale · a freed person walks to shelter and joins nobody`() {
        val man = squad(1, size = 1).single()
        val freed = Civilian(80, Vec2(20.0, 20.0))
        val other = Civilian(81, Vec2(22.0, 20.0))
        world.civilians += listOf(freed, other)
        val shelter = Vec2(20.0, 30.0)
        free(world, civilian = 80, shelter = shelter)
        free(world, civilian = 99, shelter = shelter)
        val arrived = (1..200).filter {
            tick()
            Sheltered(80) in world.events
        }
        // Nine metres at a run of five metres a second bring him within a metre of it.
        assertEquals(listOf(54), arrived)
        assertEquals(1.0, distance(freed.pos, shelter), 1e-6)
        assertEquals(Vec2(22.0, 20.0), other.pos, "Nobody freed this one")
        assertEquals(listOf(man), world.foes.map { it.id })
        assertEquals(setOf(man), below.asked, "Nothing in the fight asks about him")
        assertEquals(emptyList(), below.runs)
        assertNull(Morale.of(world)[-81])
        assertEquals(false, 80L in world.visible)

        // Without a way he waits where he is, and the walk is over once he is gone.
        free(world, civilian = 81, shelter = Vec2(90.0, 90.0))
        below.blocked += Vec2(90.0, 90.0)
        repeat(30) { tick() }
        assertEquals(Vec2(22.0, 20.0), other.pos)
        world.civilians -= other
        tick()
        assertEquals(emptyMap(), Morale.of(world).freed)
    }

    @Test
    fun `Morale · the order of the roster changes nobody's fate`() {
        class Fate(val prisoners: List<Long>, val runners: List<Long>, val tied: List<Long>, val fingerprint: String)

        fun fate(listed: (List<Long>) -> List<Long>, standing: (World) -> Unit = {}): Fate {
            val world = field()
            val below = FakeBelow()
            val rules = Rules.BASE.withMorale(below)
            // Every second man is near the soldier, the first one in arm's length.
            val men = List(6) { world.addFoe(FoeKind.BANDOOKCHI, if (it % 2 == 0) Vec2(50.0 + it, 49.0) else Vec2(50.0 + it, 20.0)) }
            standing(world)
            fun tick(input: Input = Input()) {
                // The list is turned around again and again while they run and give up.
                below.squads = listOf(Roster(1, if (world.tick % 2 == 0L) men else listed(men)))
                rules.step(world, input)
            }
            tick()
            Morale.of(world)[1]!!.morale = 10.0
            repeat(70) { tick(Input(tie = true)) }
            return Fate(
                world.foes.filter { it.surrendered }.map { it.id }.sorted(), Morale.of(world).fleeing.keys.toList(),
                Morale.of(world).tied.keys.toList(), world.fingerprint(),
            )
        }
        val plain = fate({ it })
        assertEquals(listOf(listOf(3L, 5L), listOf(2L, 4L, 6L), listOf(1L)), with(plain) { listOf(prisoners, runners, tied) })
        assertEquals(plain.fingerprint, fate({ it.reversed() }).fingerprint)
        val mixed = fate({ it.shuffled(Random(3)) }, standing = { it.foes.reverse() })
        assertEquals(listOf(plain.prisoners, plain.runners, plain.tied), with(mixed) { listOf(prisoners, runners, tied) })
    }

    @Test
    fun `Morale · the last man follows his own nerve`() {
        val (sardar, man) = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        for (id in listOf(sardar, man)) world.foe(id)!!.pos = Vec2(50.0, 49.0 - 10 * id)
        tick()
        Morale.of(world)[1]!!.morale = 40.0
        fun shake() = tick { world.events += blast(world.foe(man)!!.pos) }
        repeat(3) { shake() }
        assertEquals(31.0, morale(1), "His leader still holds him")
        assertEquals(emptyList(), nerve())

        // The leader is gone without a trace.
        world.foes -= world.foe(sardar)!!
        below.squads = listOf(Roster(1, listOf(man)))
        tick()
        assertEquals(31.0, morale(1))
        shake()
        assertEquals(21.0 to listOf(NerveLost(1, NerveLevel.SHAKEN)), morale(1) to nerve())
        shake()
        assertEquals(listOf(NerveLost(1, NerveLevel.BROKEN)), nerve())
        assertEquals(true, world.foe(man)!!.surrendered || man in Morale.of(world).fleeing)
    }

    @Test
    fun `Morale · a fallen sardar who is already gone still costs forty`() {
        val men = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        tick()
        tick {
            kill(men[0])
            world.foes.removeAll { it.hp == 0.0 }
        }
        assertEquals(60.0, morale(1))
    }

    @Test
    fun `Morale · a fallen prisoner who is already gone costs nothing more`() {
        val (man) = squad(1, size = 1)
        world.foe(man)!!.pos = Vec2(50.0, 40.0)
        tick()
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())
        Morale.of(world)[1]!!.morale = 90.0
        tick {
            applyHit(world, Hit(man, damage = 500.0, Cause.BLAST, Vec2(50.0, 41.0), by = world.soldier.id))
            assertEquals(1, world.events.count { it is Event.Kill })
            world.foes.clear()
        }
        assertEquals(90.0, morale(1))
    }

    @Test
    fun `Morale · standing in their middle is no side`() {
        val men = listOf(Vec2(45.0, 50.0), Vec2(55.0, 50.0)).map { world.addFoe(FoeKind.BHAARI, it) }
        below.squads = listOf(Roster(1, men))
        tick { shoot(men[0]) }
        world.soldier.pos = Vec2(50.0, 49.9)
        tick { shoot(men[0]) }
        assertEquals(100.0, morale(1), "He moved ten centimetres")
    }

    @Test
    fun `Morale · crossfire on one squad leaves the others alone`() {
        squad(1, size = 2)
        val hit = world.addFoe(FoeKind.BHAARI, Vec2(60.0, 30.0))
        below.squads += Roster(2, listOf(hit))
        tick { shoot(hit) }
        world.soldier.pos = Vec2(80.0, 30.0)
        tick { shoot(hit) }
        assertEquals(listOf<Double?>(100.0, 90.0), listOf(morale(1), morale(2)))
    }

    @Test
    fun `Morale · crossfire keeps its places and its limits`() {
        assertEquals(80.0, moraleAfter(0 to 0.0, 1 to 90.0, 91 to 0.0), "The hit that cost them is still one of the two sides")
        for (start in 0 until 360) {
            assertEquals(90.0, moraleAfter(0 to start.toDouble(), 1 to start + 60.0), "Sixty degrees from $start")
        }
    }

    @Test
    fun `Morale · one step before the last kill is no second side`() {
        val last = world.addFoe(FoeKind.BANDOOKCHI, Vec2(20.0, 70.0))
        world.soldier.pos = Vec2(20.0, 60.0)
        tick { shoot(last) }
        world.soldier.pos = Vec2(21.0, 60.0)
        tick { kill(last) }
        assertEquals(20.0, morale(-last - 1))
    }

    @Test
    fun `Morale · a copy plays on the same`() {
        // The same crossfire, copied before the second hit, after it, and with a nerve check still to come.
        fun twin(next: (World) -> Unit) {
            val copy = world.copy()
            for (one in listOf(world, copy)) {
                shooting = { next(one) }
                rules.step(one, Input())
            }
            assertEquals(world.fingerprint(), copy.fingerprint())
            assertEquals(world.events, copy.events)
        }
        val man = world.addFoe(FoeKind.BHAARI, Vec2(50.0, 30.0))
        fun hit(from: Vec2) = twin {
            it.soldier.pos = from
            shootAt(it, it.soldier, Weapon.INSAS, it.foe(man)!!, chance = 1.0)
        }
        hit(Vec2(50.0, 10.0))
        hit(Vec2(70.0, 30.0))
        assertEquals(90.0, morale(-man - 1))
        hit(Vec2(50.0, 10.0))
        assertEquals(90.0, morale(-man - 1))
        Morale.of(world)[-man - 1]!!.morale = 20.0
        twin {}
        assertEquals(1, nerve().size)
        twin {}
        assertEquals(emptyList(), nerve())
        assertEquals(20.0, morale(-man - 1))
    }

    @Test
    fun `Morale · every memory of a squad is written`() {
        // Each side plays in a world of its own, so only the memory named here differs.
        fun differ(what: String, one: MoraleTest.() -> Unit, other: MoraleTest.() -> Unit) {
            fun after(play: MoraleTest.() -> Unit) = Digest().also(Morale.of(MoraleTest().apply(play).world)::digest).value
            assertEquals(after(one), after(one))
            assertNotEquals(after(one), after(other), what)
        }
        differ("Where he stood", { moraleAfter(0 to 0.0) }, { moraleAfter(0 to 10.0) })
        differ("When he stood there", { moraleAfter(0 to 0.0, 2 to 0.0) }, { moraleAfter(1 to 0.0, 2 to 0.0) })

        fun MoraleTest.second(men: Vec2) {
            moraleAfter(0 to 0.0)
            for (foe in world.foes) foe.pos = men
            world.soldier.pos = Vec2(60.0, 30.0)
            tick { shoot(world.foes[0].id) }
            Morale.of(world)[1]!!.morale = 100.0
            tick()
        }
        differ("When crossfire last cost them", { second(Vec2(40.0, 30.0)) }, { second(Vec2(40.0, 90.0)) })

        fun MoraleTest.rosters(vararg each: List<Roster>) {
            repeat(2) { world.addFoe(FoeKind.BANDOOKCHI, Vec2(40.0, 30.0)).also { id -> world.foe(id)!!.hp = 0.0 } }
            for (rosters in each) {
                below.squads = rosters
                tick()
            }
        }
        val both = listOf(1L, 2L)
        differ("Morale", { rosters(listOf(Roster(1, both))) }, { rosters(listOf(Roster(1, both))); Morale.of(world)[1]!!.morale = 50.0 })
        differ("The last nerve check", { rosters(listOf(Roster(1, both))); Morale.of(world)[1]!!.morale = 50.0 }, {
            rosters(listOf(Roster(1, both)))
            Morale.of(world)[1]!!.morale = 50.0
            tick()
        })
        differ("Its size", { rosters(listOf(Roster(1, both))) }, { rosters(listOf(Roster(1, listOf(1))), listOf(Roster(1, both))) })
        differ("Its number", { rosters(listOf(Roster(1, both)), listOf(Roster(3, both))) }, { rosters(listOf(Roster(2, both)), listOf(Roster(3, both))) })
        differ("Which man", { rosters(listOf(Roster(1, listOf(1)))) }, { rosters(listOf(Roster(1, listOf(2)))) })
        differ("Whose squad", { rosters(listOf(Roster(1, listOf(1)), Roster(2, listOf(2)))) }, { rosters(listOf(Roster(1, listOf(2)), Roster(2, listOf(1)))) })
    }

    @Test
    fun `Morale · a squad that turns around one gun is not in crossfire`() {
        val man = world.addFoe(FoeKind.BHAARI, Vec2(50.0, 40.0))
        tick { shoot(man) }
        world.foe(man)!!.pos = Vec2(60.0, 50.0)
        tick { shoot(man) }
        assertEquals(100.0, morale(-man - 1))
    }

    @Test
    fun `Morale · a man lost in the tick he appeared still counts`() {
        val men = squad(1, size = 4)
        tick {
            kill(men[0])
            below.squads = listOf(Roster(1, men.drop(1)))
        }
        assertEquals(80.0, morale(1))
    }

    @Test
    fun `Morale · a blast on a prisoner alone shakes nobody`() {
        val men = squad(1, size = 2)
        world.foe(men[0])!!.surrendered = true
        world.foe(men[0])!!.pos = Vec2(80.0, 80.0)
        tick { world.events += blast(Vec2(80.0, 80.0)) }
        assertEquals(100.0, morale(1))
    }

    @Test
    fun `Morale · a man already standing in a way out takes it`() {
        for (soldier in listOf(Vec2(50.0, 20.0), Vec2(50.0, 80.0), Vec2(20.0, 50.0), Vec2(80.0, 50.0))) {
            val test = MoraleTest()
            with(test) {
                world.soldier.pos = soldier
                val men = squad(1, size = 2)
                for (man in men) world.foe(man)!!.pos = Vec2(50.0, 50.0)
                below.exits = listOf(Vec2(50.0, 50.0), Vec2(5.0, 5.0), Vec2(95.0, 95.0), Vec2(5.0, 95.0), Vec2(95.0, 5.0))
                tick()
                shakeTo(30.0, 1, men)
                tick()
                assertEquals(listOf<Event>(Escaped(men[0])), world.events.filter { it is Escaped }, "Soldier at $soldier")
            }
        }
    }

    @Test
    fun `Morale · nobody leaves by a way out he has no path to`() {
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 10.0)
        below.exits = listOf(Vec2(50.0, 9.2))
        below.blocked += below.exits
        tick()
        shakeTo(30.0, 1, men)
        repeat(60) { tick() }
        assertEquals(2, world.foes.size, "A wall stands between him and the way out")
    }

    @Test
    fun `Morale · a cornered broken runner gives up beside his way out`() {
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 40.0)
        below.exits = listOf(Vec2(50.0, 38.95))
        tick()
        shakeTo(30.0, 1, men)
        Morale.of(world)[1]!!.morale = 15.0
        tick()
        assertEquals(men, surrendered())
        assertEquals(emptyList(), world.events.filterIsInstance<Escaped>())
        tick()
        assertEquals(emptyList(), world.events.filterIsInstance<Escaped>())
    }

    @Test
    fun `Morale · a runner in a new squad follows and charges the new one`() {
        val men = squad(1, size = 2)
        val others = squad(2, size = 5)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 5.0)
        below.exits = listOf(Vec2(50.0, 0.0))
        tick()
        shakeTo(30.0, 1, men)
        below.squads = listOf(Roster(1, listOf(men[1])), Roster(2, others + men[0]))
        val events = (1..60).flatMap { tick(); world.events.toList() }
        assertEquals(1, events.count { it == Escaped(men[0]) })
        assertEquals(30.0 to 92.0, morale(1) to morale(2))
    }

    @Test
    fun `Morale · a runner dropped from every roster still counts in his squad`() {
        val men = squad(1, size = 4)
        for (man in men) world.foe(man)!!.pos = if (man in men.take(2)) Vec2(50.0, 5.0) else Vec2(5.0, 95.0)
        below.exits = listOf(Vec2(50.0, 0.0))
        tick()
        shakeTo(30.0, 1, men)
        below.squads = listOf(Roster(1, men.drop(2)))
        repeat(40) { tick() }
        assertEquals(10.0, morale(1), "Two got away at ten each")
    }

    private fun together(ticks: Int, input: Input = Input(), first: World.() -> Unit = {}) {
        val copy = world.copy()
        shooting = {}
        for (one in listOf(world, copy)) one.first()
        repeat(ticks) {
            for (one in listOf(world, copy)) rules.step(one, input)
            assertEquals(world.events.toList(), copy.events.toList())
            assertEquals(world.fingerprint(), copy.fingerprint())
        }
    }

    @Test
    fun `Morale · a copy runs and ties on the same`() {
        val men = squad(1, size = 4)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 12.0)
        below.exits = listOf(Vec2(50.0, 11.5), Vec2(50.0, 5.0), Vec2(50.0, 1.0))
        below.blocked += below.exits[0]
        tick()
        shakeTo(30.0, 1, men)
        together(1)
        together(10)
        together(60)

        val man = prisoner(1.0)
        hold(20)
        together(39, Input(tie = true))
        together(1, Input(tie = true))
        assertEquals(true, man in Morale.of(world).tied)
        together(3)
        // Two worlds that go separate ways do not touch each other.
        val copy = world.copy()
        val before = copy.fingerprint()
        prisoner(1.0)
        hold(60)
        assertEquals(before, copy.fingerprint())
    }

    @Test
    fun `Morale · a copy taken as he gives up remembers the tick`() {
        val (man) = squad(1, size = 1)
        world.foe(man)!!.pos = Vec2(50.0, 49.0)
        tick()
        shakeTo(15.0, 1, listOf(man))
        assertEquals(Morale.of(world).prisoners.toMap(), Morale.of(world.copy()).prisoners.toMap())
        assertEquals(setOf(man), Morale.of(world).prisoners.keys)
    }

    @Test
    fun `Morale · every memory of runners and prisoners is written`() {
        fun written(change: Morale.() -> Unit) = Digest().also(Morale().apply(change)::digest).value
        val (a, b) = listOf(Vec2(1.0, 2.0), Vec2(3.0, 4.0))
        val states = listOf<Pair<String, Morale.() -> Unit>>(
            "nothing" to {},
            "a runner" to { fleeing[1] = Flight(listOf(a, b)) },
            "which runner" to { fleeing[2] = Flight(listOf(a, b)) },
            "his ways" to { fleeing[1] = Flight(listOf(b, a)) },
            "his way" to { fleeing[1] = Flight(listOf(a, b), way = 1) },
            "his next try" to { fleeing[1] = Flight(listOf(a, b), nextTry = 9) },
            "a prisoner" to { prisoners[1] = Prisoner(5, null) },
            "which prisoner" to { prisoners[2] = Prisoner(5, null) },
            "since when" to { prisoners[1] = Prisoner(6, null) },
            "his gun" to { prisoners[1] = Prisoner(5, 3) },
            "how long alone" to { prisoners[1] = Prisoner(5, null, 1) },
            "a deed" to { record(Deed(1, DeedKind.TIE)) },
            "which deed" to { record(Deed(1, DeedKind.HARM)) },
            "whose deed" to { record(Deed(2, DeedKind.TIE)) },
            "what he tells" to { intel[1] = "a" },
            "who tells it" to { intel[2] = "a" },
            "what else" to { intel[1] = "b" },
            "tying" to { tying = Tying(1, 5) },
            "whom" to { tying = Tying(2, 5) },
            "how long" to { tying = Tying(1, 6) },
            "tied" to { tied[1] = TiedMan(a, 0.0) },
            "tied whom" to { tied[2] = TiedMan(a, 0.0) },
            "tied where" to { tied[1] = TiedMan(b, 0.0) },
            "tied facing" to { tied[1] = TiedMan(a, 1.0) },
        )
        for ((_, group) in states.groupBy { written(it.second) }) assertEquals(1, group.size, "Written the same: ${group.map { it.first }}")
    }

    @Test
    fun `Morale · a runner who dies at the way out does not also escape`() {
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 1.1)
        below.exits = listOf(Vec2(50.0, 0.0))
        tick()
        shakeTo(31.0, 1, men)
        tick { Morale.of(world)[1]!!.morale = 30.0; kill(men[0]) }
        val events = world.events.toList() + (1..5).flatMap { tick(); world.events.toList() }
        assertEquals(0, events.count { it == Escaped(men[0]) })
    }

    @Test
    fun `Morale · two leave at once and a shuffled world changes nothing`() {
        fun play(shuffle: Boolean): List<Event> = with(MoraleTest()) {
            val men = squad(1, size = 6)
            men.forEachIndexed { index, man -> world.foe(man)!!.pos = Vec2(48.0 + index, 4.0) }
            below.exits = listOf(Vec2(50.0, 0.0))
            val events = mutableListOf<Event>()
            repeat(120) { now ->
                if (shuffle) {
                    world.foes.reverse()
                    below.squads = below.squads.map { Roster(it.id, it.men.reversed()) }
                }
                if (now == 5) Morale.of(world)[1]!!.morale = 30.0
                if (now == 20) Morale.of(world)[1]!!.morale = 15.0
                if (now == 21) world.soldier.pos = Vec2(50.0, 15.0)
                tick()
                events += world.events
            }
            events
        }
        assertEquals(play(false), play(true))
    }

    @Test
    fun `Morale · he and the soldier must both see each other`() {
        // Whoever touches a wall looks past it, so each time only one of them sees the other.
        for ((soldier, man) in listOf(Vec2(50.0, 50.0) to Vec2(50.0, 45.0), Vec2(50.0, 45.0) to Vec2(50.0, 50.0))) with(MoraleTest()) {
            world.soldier.pos = soldier
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 45.0, 20.0, 1.0))
            val men = squad(1, size = 1)
            world.foe(men[0])!!.pos = man
            tick()
            shakeTo(15.0, 1, men)
            assertEquals(emptyList(), surrendered(), "Soldier at $soldier")
        }
    }

    @Test
    fun `Morale · a fighter who gives up lowers his weapon and nobody else is spared`() {
        val men = squad(1, size = 1)
        world.foe(men[0])!!.aiming = true
        world.foe(men[0])!!.pos = Vec2(50.0, 40.0)
        val other = world.addFoe(FoeKind.BHAARI, Vec2(50.0, 60.0))
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        repeat(20) { tick(Input(tap = other, holdFire = true)) }
        val settled = world.soldier.aim.copy()
        assertEquals(listOf<Long?>(other, other, other), listOf(settled.target, settled.tapped, settled.settledOn))
        shooting = {}
        Morale.of(world)[1]!!.morale = 15.0
        rules.step(world, Input(tap = other, holdFire = true))
        assertEquals(men, surrendered())
        assertEquals(false, world.foe(men[0])!!.aiming)
        val aim = world.soldier.aim
        assertEquals(listOf<Long?>(other, other, other), listOf(aim.target, aim.tapped, aim.settledOn), "He keeps his aim at the other")
    }

    @Test
    fun `Morale · a running copy leaves the first world alone`() {
        val men = squad(1, size = 2)
        for (man in men) world.foe(man)!!.pos = Vec2(50.0, 12.0)
        below.exits = listOf(Vec2(50.0, 5.0), Vec2(50.0, 1.0))
        below.blocked += below.exits[0]
        tick()
        shakeTo(30.0, 1, men)
        val copy = world.copy()
        val before = copy.fingerprint()
        tick()
        assertEquals(before, copy.fingerprint())
    }

    @Test
    fun `Morale · a leader who runs costs half a share and one who stays holds the floor`() {
        fun escape(kind: FoeKind, stays: FoeKind, elsewhere: FoeKind): Double? = with(MoraleTest()) {
            val men = squad(1, kind, stays)
            world.foe(men[0])!!.hp = 10.0
            world.foe(men[0])!!.pos = Vec2(50.0, 1.5)
            squad(2, elsewhere)
            below.exits = listOf(Vec2(50.0, 0.0))
            tick()
            tick { Morale.of(world)[1]!!.morale = 30.0 }
            Morale.of(world)[1]!!.morale = 60.0
            repeat(5) { tick() }
            assertNull(world.foe(men[0]))
            morale(1)
        }
        assertEquals(40.0, escape(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI))
        with(MoraleTest()) {
            for ((led, left) in listOf(FoeKind.SARDAR to 31.0, FoeKind.BANDOOKCHI to 20.0)) {
                world.foes.clear()
                world.parts.clear()
                below.squads = emptyList()
                val men = squad(1, FoeKind.BANDOOKCHI, led)
                world.foe(men[0])!!.hp = 10.0
                world.foe(men[0])!!.pos = Vec2(50.0, 1.5)
                squad(2, FoeKind.SARDAR)
                below.exits = listOf(Vec2(50.0, 0.0))
                tick()
                tick { Morale.of(world)[1]!!.morale = 30.0 }
                Morale.of(world)[1]!!.morale = 40.0
                repeat(5) { tick() }
                assertNull(world.foe(men[0]))
                assertEquals(left, morale(1), "With a $led left")
            }
        }
    }

    @Test
    fun `Morale · shaken again, half of those still fighting run`() {
        val men = squad(1, size = 4)
        tick()
        shakeTo(30.0, 1, men)
        Morale.of(world)[1]!!.morale = 50.0
        tick()
        shakeTo(30.0, 1, men)
        assertEquals(3, below.stopped.size)
    }

    @Test
    fun `Morale · tying reaches no farther and minds nobody else's wound`() {
        val far = prisoner(metres = 1.51)
        hold(61)
        assertEquals(true, world.foe(far) != null)
        world.foe(far)!!.pos = Vec2(50.0, 49.0)
        val enemy = world.addFoe(FoeKind.BHAARI, Vec2(90.0, 90.0))
        hold(30)
        tick(Input(tie = true)) { shoot(enemy) }
        hold(29)
        assertEquals(listOf(far), tied())
        assertNull(Morale.of(world).tying)
    }
}

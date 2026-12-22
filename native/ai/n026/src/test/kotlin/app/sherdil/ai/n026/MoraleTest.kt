package app.sherdil.ai.n026

import app.sherdil.rules.Body
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import kotlin.math.PI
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

    private fun tick(shots: () -> Unit = {}) {
        shooting = shots
        rules.step(world, Input())
        below.blasts = emptyList()
        arriving = emptyList()
    }

    private fun blast(at: Vec2, by: Long = world.soldier.id) = Blast(by, at, radius = 5.0, thrown = world.tick)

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
        tick { below.blasts = listOf(blast(Vec2(41.0, 30.0))) }
        assertEquals(listOf<Double?>(90.0, 100.0), listOf(morale(1), morale(2)), "Once for the squad, however many men it reaches")
        tick { below.blasts = listOf(blast(Vec2(40.0, 25.0)), blast(Vec2(43.0, 35.0))) }
        assertEquals(70.0, morale(1), "Each blast counts, and its edge is still inside")
        tick { below.blasts = listOf(blast(Vec2(40.0, 24.9)), blast(Vec2(41.0, 30.0), by = far)) }
        assertEquals(70.0, morale(1), "Out of reach, or not thrown by the soldier")
        tick {
            kill(near[3])
            below.blasts = listOf(blast(Vec2(48.0, 30.0)))
        }
        assertEquals(40.0, morale(1), "It reached only the man it killed")
        tick { below.blasts = listOf(blast(Vec2(48.0, 30.0))) }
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
        fun shake() = tick { below.blasts = listOf(blast(world.foe(men[7])!!.pos)) }
        tick()
        assertEquals(emptyList(), nerve())
        shake()
        assertEquals(20.0 to emptyList(), morale(1) to nerve())
        shake()
        assertEquals(10.0 to listOf(broken), morale(1) to nerve())
        shake()
        assertEquals(0.0 to emptyList(), morale(1) to nerve())

        // Calm brings him back over thirty, so he can lose his nerve once more.
        Morale.of(world)[1]!!.morale = 29.99
        below.calm += men[7]
        tick()
        assertEquals(emptyList(), nerve())
        shake()
        assertEquals(listOf(shaken), nerve())

        tick { arriving = listOf(world.foe(men[7])!!.pos) }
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
        tick { below.blasts = listOf(blast(Vec2(41.0, 30.0))) }
        assertEquals(listOf(shaken), nerve())
        assertEquals(30.0 + 1.0 / 30, morale(1)!!, 1e-9)
    }

    /** The soldier's blast at the first man brings his squad to exactly this. */
    private fun shakeTo(left: Double, squad: Long, men: List<Long>) {
        Morale.of(world)[squad]!!.morale = left + 10.0
        tick { below.blasts = listOf(blast(world.foe(men[0])!!.pos)) }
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
}

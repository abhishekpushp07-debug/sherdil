package app.sherdil.ai.n026

import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.takeGun
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.senses.Noticed
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Radio
import app.sherdil.ai.squads.RadioStage
import app.sherdil.ai.squads.Shout
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.Told
import app.sherdil.rules.Body
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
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
    private var shooting = {}
    private var arriving = listOf<Vec2>()

    /** The director's rule comes after morale's own, as it will in the game. */
    private val rules = Rules.BASE.with(Stage.FIRE) { shooting() }.withMorale()
        .with(Stage.DAMAGE) { world -> for (at in arriving) world.bringIn(FoeKind.BANDOOKCHI to at) }
    private var world = field()

    /** Lets these men notice the soldier, who has to be in plain sight. */
    private fun engage(men: List<Long>) {
        men.forEach(world::alarm)
        repeat(3) { tick() }
        assertEquals(men, men.filter(world::fights), "Everyone is in the fight")
    }

    /** The soldier slips away, and everyone stops looking for him where he was. */
    private fun calmDown() {
        world.soldier.pos = Vec2(99.0, 99.0)
        val waited = (1..1800).takeWhile { world.foes.any { it.hostile && world.alert(it.id) }.also { alert -> if (alert) tick() } }
        assertEquals(true, waited.size in 1100..1600, "A second out of sight, six of pressing on and up to 45 of searching, not ${waited.size} ticks")
    }

    /** A squad that fights the soldier, each man on his spot. */
    private fun squadAt(id: Long, vararg men: Pair<FoeKind, Vec2>): List<Long> = world.bringIn(*men).also {
        assertEquals(id, world.squadOf(it[0]))
        engage(it)
    }

    /** The same in a row along the north of the field. */
    private fun squad(id: Long, vararg kinds: FoeKind) =
        squadAt(id, *Array(kinds.size) { kinds[it] to Vec2(40.0 + it, 30.0) })

    private fun squad(id: Long, size: Int) = squad(id, *Array(size) { FoeKind.BANDOOKCHI })

    /** A man nobody planned a squad for. */
    private fun loner(kind: FoeKind, at: Vec2) = world.addFoe(kind, at).also { engage(listOf(it)) }

    private fun out(man: Long) = mindOf(world, world.foe(man)!!).out

    private fun wayOf(man: Long) = Morale.of(world).fleeing[man]?.to

    /** What happened through morale, without the talk of the phases below. */
    private fun news(world: World = this.world) = world.events.filter {
        it is NerveLost || it is Escaped || it is Surrendered || it is Tied || it is Intel || it is TookUpArms || it is Harmed
    }

    /** Walls round this man that he cannot leave. He looks over low ones. Answers the pieces. */
    private fun fence(man: Vec2, kind: CoverKind = CoverKind.SANDBAG_WALL) = listOf(
        Shape.Box(man.x - 1.4, man.y - 1.4, 2.8, 0.4), Shape.Box(man.x - 1.4, man.y + 1.0, 2.8, 0.4),
        Shape.Box(man.x - 1.4, man.y - 1.4, 0.4, 2.8), Shape.Box(man.x + 1.0, man.y - 1.4, 0.4, 2.8),
    ).map { world.addCover(kind, it) }

    /** Ticks until this has happened, counted from one. */
    private fun ticksUntil(most: Int, done: () -> Boolean) = (1..most).first {
        tick()
        done()
    }

    private fun morale(squad: Long) = Morale.of(world)[squad]?.morale

    private fun tick(input: Input = Input(), shots: () -> Unit = {}) {
        shooting = shots
        check(world.status == Status.PLAYING) { "Time stands still from tick ${world.tick}, so nothing more is proved" }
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
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        assertEquals(listOf<Int?>(3, 6), listOf(Morale.of(world)[1]?.size, Morale.of(world)[2]?.size))

        world.foes.removeAt(0)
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

        // His body may be gone at once, and another man's grenade hurts just as much.
        tick {
            kill(four[1])
            applyHit(world, Hit(eight[0], damage = 500.0, Cause.BLAST, from = Vec2(0.0, 0.0), by = eight[1]))
            world.foes.removeAll { it.hp <= 0.0 }
        }
        assertEquals(listOf<Double?>(60.0, 90.0), listOf(morale(1), morale(2)))

        // These have noticed nothing yet, and still a death leaves them no breath of calm.
        val fresh = world.bringIn(*Array(4) { FoeKind.BANDOOKCHI to Vec2(40.0 + it, 20.0) })
        tick { kill(fresh[0]) }
        assertEquals(4, Morale.of(world)[3]?.size)
        assertEquals(80.0, morale(3), "He counts even when he falls on the first tick")

        Morale.of(world)[1]!!.morale = 5.0
        tick { kill(four[2]) }
        assertEquals(0.0, morale(1))
    }

    @Test
    fun `Morale · a man without a squad is a squad of one`() {
        val pair = squad(1, size = 2)
        val loner = loner(FoeKind.PEHREDAR, Vec2(60.0, 30.0))
        assertEquals(1 to 100.0, Morale.of(world)[world.squadOf(loner)]?.let { it.size to it.morale })
        tick { kill(loner) }
        assertEquals(listOf<Double?>(20.0, 100.0), listOf(morale(world.squadOf(loner)), morale(1)))

        // A man whose body is gone has not become a stranger to his squad.
        tick {
            kill(pair[0])
            world.foes -= world.foe(pair[0])!!
        }
        assertEquals(60.0, morale(1))
    }

    /**
     * Two men side by side are hit at these ticks. The number is where the soldier stands then, in degrees clockwise
     * from north around the middle of the two. Answers what is left of their morale.
     */
    private fun moraleAfter(vararg hits: Pair<Int, Double>): Double? {
        world = field()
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
        val spread = squadAt(1, FoeKind.BHAARI to Vec2(50.0, 40.0), FoeKind.BHAARI to Vec2(60.0, 50.0))
        tick { shoot(spread[0]) }
        tick { shoot(spread[1]) }
        assertEquals(100.0, morale(1))

        val other = world.addFoe(FoeKind.BHAARI, Vec2(80.0, 20.0))
        world.soldier.pos = Vec2(80.0, 40.0)
        tick { shoot(spread[0], by = world.foe(other)!!) }
        assertEquals(100.0, morale(1), "Only the soldier's own hits count")

        world.soldier.pos = Vec2(20.0, 60.0)
        val last = loner(FoeKind.BANDOOKCHI, Vec2(20.0, 70.0))
        tick { shoot(last) }
        world.soldier.pos = Vec2(30.0, 70.0)
        tick { kill(last) }
        assertEquals(10.0, morale(world.squadOf(last)), "The hit that kills the last man still comes from a second side")
    }

    @Test
    fun `Morale · the sardar holds and his fall shakes`() {
        val led = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        val leaderless = squad(2, size = 5)
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        for (losses in 1..4) tick {
            kill(led[losses])
            kill(leaderless[losses])
        }
        assertEquals(36.0, morale(1), "Four of five at 16 each")
        assertEquals(36.0, morale(2))
        tick { kill(leaderless[0]) }
        assertEquals(20.0, morale(2), "Nobody holds these")

        val held = squad(3, FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        Morale.of(world)[3]!!.morale = 40.0
        tick { kill(held[1]) }
        assertEquals(31.0, morale(3), "Only the squad with a leader holds")
        Morale.of(world)[3]!!.morale = 20.0
        tick { kill(held[2]) }
        assertEquals(20.0, morale(3), "He keeps it from falling, he does not lift it")

        Morale.of(world)[3]!!.morale = 90.0
        tick { kill(held[0]) }
        assertEquals(50.0, morale(3), "Forty, and no share on top")
        Morale.of(world)[3]!!.morale = 31.0
        tick { kill(held[3]) }
        assertEquals(11.0, morale(3), "Nobody holds them now")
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
        val (far) = squadAt(2, FoeKind.BANDOOKCHI to Vec2(40.0, 90.0))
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
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(40.0, 30.0), FoeKind.BANDOOKCHI to Vec2(60.0, 30.0))
        val gone = squad(2, size = 1)
        tick { kill(gone[0]) }
        Morale.of(world)[1]!!.morale = 50.0
        repeat(30) { tick() }
        assertEquals(50.0, morale(1), "They still fight")

        // A wall round one of them makes him forget, and his friend goes on alone.
        fence(Vec2(40.0, 30.0), CoverKind.BRICK_WALL)
        ticksUntil(1800) { !world.alert(men[0]) }
        repeat(30) { tick() }
        assertEquals(true to false, world.fights(men[1]) to world.alert(men[0]))
        assertEquals(50.0, morale(1), "One of them still fights")
        calmDown()
        Morale.of(world)[1]!!.morale = 50.0
        repeat(30) { tick() }
        assertEquals(51.0, morale(1)!!, 1e-9)
        assertEquals(20.0, morale(2), "Nobody is left to find it")

        // A small noise makes them look up, no more.
        Morale.of(world)[1]!!.morale = 50.0
        tick { world.events += Event.Noise(world.soldier.id, Vec2(41.0, 32.0), radius = 30.0) }
        repeat(29) { tick() }
        assertEquals(true, men.all { Minds.of(world)[world.foe(it)!!].state is State.Suspicious })
        assertEquals(51.0, morale(1)!!, 1e-9)

        Morale.of(world)[1]!!.morale = 99.99
        tick()
        assertEquals(100.0, morale(1))

        Morale.of(world)[1]!!.morale = 70.0
        tick { kill(men[1]) }
        repeat(300) { tick() }
        assertEquals(30.0, morale(1), "No calm for ten seconds after a death")
        tick()
        assertEquals(30.0 + 1.0 / 30, morale(1)!!, 1e-9)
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

        // He runs now, and the squad has nothing more to lose.
        tick { kill(last) }
        assertEquals(0.0 to emptyList(), morale(1) to nerve())

        // Calm brings a squad back over thirty, so it can lose its nerve once more.
        world.soldier.pos = Vec2(50.0, 90.0)
        val calm = world.bringIn(FoeKind.BANDOOKCHI to Vec2(40.0, 30.0), FoeKind.BANDOOKCHI to Vec2(42.0, 30.0))
        tick()
        tick { Morale.of(world)[2]!!.morale = 29.5 }
        assertEquals(listOf(NerveLost(2, NerveLevel.SHAKEN)), nerve())
        repeat(20) {
            tick()
            assertEquals(emptyList(), nerve())
        }
        tick { world.events += blast(world.foe(calm[1])!!.pos) }
        assertEquals(listOf(NerveLost(2, NerveLevel.SHAKEN)), nerve())

        tick { arriving = listOf(world.foe(calm[1])!!.pos) }
        assertEquals(emptyList(), nerve())
        tick { Morale.of(world)[2]!!.morale = 15.0 }
        assertEquals(NerveLevel.entries.map { NerveLost(2, it) }, nerve(), "Past both at once, whatever stage lowered it")
    }

    @Test
    fun `Morale · squads lose their nerve in the order of their numbers`() {
        val first = squad(1, FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        val second = squad(2, FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        tick {
            kill(second[1])
            kill(first[1])
        }
        assertEquals(listOf<Double?>(60.0, 60.0), listOf(morale(1), morale(2)))
        assertEquals(emptyList(), nerve())
        world.foes.reverse()
        Morale.of(world)[1]!!.morale = 70.0 + 1e-12
        Morale.of(world)[2]!!.morale = 55.0
        tick {
            kill(second[0])
            kill(first[0])
        }
        assertEquals(listOf(NerveLost(1, NerveLevel.SHAKEN), NerveLost(2, NerveLevel.SHAKEN), NerveLost(2, NerveLevel.BROKEN)), nerve(), "Rounding never holds a squad together")
    }

    @Test
    fun `Morale · a squad that searches does not recover`() {
        val men = squad(1, size = 3)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 40.0, 100.0, 1.0))
        fun searches() = men.all { Minds.of(world)[world.foe(it)!!].state is State.Alert }
        ticksUntil(600) { searches() }
        Morale.of(world)[1]!!.morale = 50.0
        repeat(30) {
            tick()
            assertEquals(true, searches())
        }
        assertEquals(50.0, morale(1))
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

        // Calm does not come at all in the tick of a loss.
        calmDown()
        Morale.of(world)[1]!!.morale = 40.0
        tick { world.events += listOf(blast(world.foe(men[1])!!.pos)) }
        assertEquals(listOf(shaken), nerve())
        assertEquals(30.0, morale(1))
    }

    /** The soldier's blast at the first man brings his squad to exactly this. */
    private fun shakeTo(left: Double, squad: Long, men: List<Long>) {
        Morale.of(world)[squad]!!.morale = left + 10.0
        tick { world.events += listOf(blast(world.foe(men[0])!!.pos)) }
    }

    /** One man of a fresh pair runs. Answers where he wants to go. */
    private fun wayOut(from: Vec2, vararg exits: Vec2): Vec2 {
        val soldier = world.soldier.pos
        world = field(*exits)
        world.soldier.pos = soldier
        val men = squadAt(1, FoeKind.BANDOOKCHI to from, FoeKind.BANDOOKCHI to from)
        shakeTo(30.0, 1, men)
        return wayOf(men[0])!!
    }

    @Test
    fun `Morale · shaken weak men flee`() {
        // The soldier stands south-east of them, and so do the two nearest ways out.
        val north = Vec2(42.0, 2.0)
        world = field(Vec2(45.0, 40.0), Vec2(50.0, 45.0), Vec2(0.0, 30.0), north)
        val men = squad(1, size = 5)
        men.zip(listOf(50.0, 80.0, 50.0, 100.0, 20.0)) { man, hp ->
            world.foe(man)!!.hp = hp
            world.foe(man)!!.aiming = true
        }
        shakeTo(31.0, 1, men)
        tick()
        assertEquals(emptyList(), men.filter(::out))

        // One of them lies far from the fight. Morale does not mind the distance.
        Senses.of(world)[men[4]].far = true
        world.foe(men[4])!!.stance = Stance.PRONE
        for (man in men) world.foe(man)!!.aiming = true
        shakeTo(30.0, 1, men)
        val weak = listOf(men[0], men[4])
        assertEquals(weak, men.filter(::out), "The two weakest of five, and of equals the lower number")
        assertEquals(emptyList(), weak.filter { world.foe(it)!!.aiming })
        assertEquals(listOf<Vec2?>(north, north), weak.map(::wayOf))
        // They need a second to turn round.
        repeat(30) { tick() }
        val before = men.associateWith { world.foe(it)!!.pos }
        repeat(30) { tick() }
        for (man in men) {
            val foe = world.foe(man)!!
            if (man in weak) {
                assertEquals(distance(before[man]!!, north) - 4.0, distance(foe.pos, north), 1e-3, "Four metres a second")
                assertEquals(Triple(Pose.WALK, Stance.STAND, false), Triple(Minds.of(world)[foe].pose, foe.stance, foe.aiming))
            } else assertEquals(before[man] to true, foe.pos to world.fights(man), "The others fight on")
        }

        world.foe(men[4])!!.hp = 0.0
        val place = world.foe(men[4])!!.pos
        tick()
        assertEquals(setOf(men[0]), Morale.of(world).fleeing.keys.toSet())
        assertEquals(place, world.foe(men[4])!!.pos, "The dead do not run")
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
        world.soldier.pos = Vec2(50.0, 80.0)
        val (near, far, back) = listOf(Vec2(50.0, 10.0), Vec2(90.0, 10.0), Vec2(50.0, 99.0))
        assertEquals(near, wayOut(Vec2(50.0, 40.0), back, far, near))
        val man = Morale.of(world).fleeing.keys.single()
        val fence = fence(Vec2(50.0, 40.0))
        val ways = mutableListOf(near)
        val waits = List(4) {
            ticksUntil(300) { wayOf(man) != ways.last() }.also { ways += wayOf(man)!! }
        }
        assertEquals(listOf(near, far, back, near, far), ways, "He never stops trying")
        // The search tells him at once that there is no way, and he thinks for a second.
        for (ticks in waits.drop(1)) assertEquals(true, ticks in 30..40, "$ticks ticks for one try")
        assertEquals(Vec2(0.0, 0.0), world.foe(man)!!.velocity)
        val place = world.foe(man)!!.pos
        repeat(29) { tick() }
        assertEquals(place, world.foe(man)!!.pos, "One try a second")

        fence.forEach(world::removeCover)
        val gone = ticksUntil(900) { Escaped(man) in world.events }
        assertEquals(true, gone > 0)
    }

    @Test
    fun `Morale · a runner finds his way round a wall`() {
        world = field(Vec2(50.0, 2.0))
        val (runner) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 14.0), FoeKind.BANDOOKCHI to Vec2(52.0, 14.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(38.0, 8.0, 24.0, 0.6))
        shakeTo(30.0, 1, listOf(runner))
        assertEquals(true, out(runner))
        // Thirteen metres to the end of the wall and thirteen more to the door take 200 ticks, and he turns and searches first.
        val gone = ticksUntil(280) { Escaped(runner) in world.events }
        assertEquals(true, gone > 180, "He cannot walk through it in $gone ticks")
    }

    @Test
    fun `Morale · a squad that an escape breaks stays broken for ten seconds`() {
        world = field(Vec2(50.0, 0.0))
        // They look away and know of nobody, so nothing but the loss itself keeps them from calming down.
        val (runner) = world.bringIn(*listOf(1.5, 20.0, 21.0, 22.0).map { FoeKind.BANDOOKCHI to Vec2(50.0, it) }.toTypedArray())
        tick()
        Morale.of(world)[1]!!.morale = 30.0
        tick()
        assertEquals(true, out(runner))
        // The half share of ten takes them from here to exactly fifteen.
        (1..60).first {
            Morale.of(world)[1]!!.morale = 25.0
            tick()
            Escaped(runner) in world.events
        }
        assertEquals(listOf(NerveLevel.BROKEN), nerve().map { it.level })
        assertEquals(15.0, morale(1))
        assertEquals(true, Morale.of(world).fleeing.isNotEmpty())
        assertEquals(true, Morale.of(world).fleeing.keys.all(Morale.of(world)::isBroken), "They are still broken men")
    }

    @Test
    fun `Morale · an escaped man leaves the world`() {
        world = field(Vec2(50.0, 0.0))
        // Four metres a second for five and a half metres, after a turn. The second has nearly ten times as far to go.
        val men = squadAt(1, *listOf(Vec2(50.0, 6.5), Vec2(50.0, 45.0), Vec2(42.0, 30.0), Vec2(43.0, 30.0)).map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        val (first, second, third, fourth) = men
        world.foe(first)!!.hp = 10.0
        world.foe(second)!!.hp = 20.0
        shakeTo(30.0, 1, men)
        with(world.soldier.aim) {
            target = first
            tapped = first
        }
        val events = mutableListOf<Event>()
        // The last step before the one that takes him out.
        val exit = Vec2(50.0, 0.0)
        while (distance(world.foe(first)!!.pos, exit) > 1.1) {
            assertEquals(true, world.tick < 75, "A man at half his speed is late")
            tick()
            events += news()
        }
        assertEquals(true, distance(world.foe(first)!!.pos, exit) in 1.0..1.1, "Not there yet")
        assertEquals(emptyList(), events)
        assertEquals(true, first in world.visible)
        tick { assertEquals(false, first in world.visible || first == world.soldier.aim.target || first == world.soldier.aim.tapped) }
        events += news()
        assertEquals(listOf<Event>(Escaped(first)), events, "He is gone before anyone can shoot, and nobody killed him")
        assertEquals(listOf(second, third, fourth), world.foes.map { it.id })
        assertEquals(20.0, morale(1), "Half a loss of twenty")
        assertNull(world.problem())

        tick()
        assertEquals(emptyList(), news())
        assertEquals(20.0, morale(1), "He is lost only once")
        assertEquals(setOf(second), Morale.of(world).fleeing.keys.toSet())
    }

    @Test
    fun `Morale · the last to hold hear that a man got away`() {
        world = field(Vec2(50.0, 0.0))
        world.soldier.pos = Vec2(50.0, 43.0)
        val men = squadAt(1, *listOf(Vec2(20.0, 30.0), Vec2(21.0, 30.0), Vec2(22.0, 30.0), Vec2(50.0, 1.05)).map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        world.foe(men[3])!!.hp = 10.0
        world.foe(men[2])!!.hp = 20.0
        shakeTo(25.0, 1, men)
        ticksUntil(60) { news().isNotEmpty() }
        assertEquals(listOf(Escaped(men[3]), NerveLost(1, NerveLevel.BROKEN)), news(), "His leaving is what breaks them")
    }

    private fun surrendered() = world.events.filterIsInstance<Surrendered>().map { it.who }

    @Test
    fun `Morale · cornered men surrender`() {
        // The soldier is at 50, 50. Everyone but the second is within twenty metres of him.
        val places = listOf(50.0 to 40.0, 50.0 to 20.0, 40.0 to 50.0, 60.0 to 50.0, 50.0 to 60.0, 50.0 to 30.0)
        val kinds = listOf(FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BHAARI, FoeKind.DHAAVA)
        val men = squadAt(1, *kinds.zip(places) { kind, (x, y) -> kind to Vec2(x, y) }.toTypedArray())
        val (open, far, covered, peeking, heavy) = men
        val edge = men[5]
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(44.0, 45.0, 1.0, 10.0))
        world.foe(open)!!.aiming = true
        world.foe(edge)!!.hp = 100.0
        shakeTo(16.0, 1, men)
        assertEquals(emptyList(), surrendered(), "Shaken men run or fight, but keep their weapons")
        assertEquals(emptyList(), world.items)

        // Whoever is already running gives up as well.
        tick {
            world.foe(peeking)!!.posture = Posture.PEEK
            world.events += listOf(blast(world.foe(heavy)!!.pos))
        }
        assertEquals(listOf(open, edge), surrendered(), "Near, in the open and in plain sight")
        assertEquals(listOf(open, edge), men.filter { world.foe(it)!!.surrendered })
        assertEquals(false, world.foe(open)!!.aiming)
        assertEquals(Pose.STAND, Minds.of(world)[world.foe(open)!!].pose)
        val dropped = world.items.associate { it.pos to Triple(it.itemId, it.gun?.weapon, it.gun?.rounds) }
        assertEquals(mapOf(world.foe(open)!!.pos to Triple("ak", Weapon.AK, 30), world.foe(edge)!!.pos to Triple("smg", Weapon.SMG, 34)), dropped)
        assertNull(world.problem())

        assertEquals(setOf(far, covered, peeking, heavy), Morale.of(world).fleeing.keys.toSet(), "The rest run")
        tick()
        assertEquals(listOf(peeking), surrendered(), "Out of cover he is as open as anyone")
        repeat(60) { tick() }
        assertEquals(false, world.foe(heavy)!!.surrendered)
        assertEquals(false, world.foe(far)!!.surrendered)
    }

    @Test
    fun `Morale · a runner with nowhere to go gives up`() {
        world = field(Vec2(50.0, 1.0))
        val (north, south) = listOf(Vec2(50.0, 10.0), Vec2(50.0, 40.0))
        val men = squadAt(1, *listOf(south, north, Vec2(20.0, 30.0), Vec2(21.0, 30.0)).map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        val (near, far) = men
        world.foe(near)!!.hp = 10.0
        world.foe(far)!!.hp = 20.0
        fence(south)
        fence(north)
        shakeTo(30.0, 1, men)
        ticksUntil(240) { surrendered().isNotEmpty() }
        assertEquals(listOf(near), surrendered())
        assertEquals(20.0, morale(1), "Half a loss, and nobody is broken yet")
        repeat(240) {
            tick()
            assertEquals(emptyList(), surrendered())
        }
        world.soldier.pos = Vec2(50.0, 25.0)
        // One try takes a second and the search a few ticks. The others break with him and run.
        ticksUntil(45) { surrendered().isNotEmpty() }
        assertEquals(listOf(far), surrendered(), "He sees the soldier at the next try")
        assertEquals(10.0, morale(1))
    }

    @Test
    fun `Morale · prisoners no longer weigh on their squad`() {
        world = field(Vec2(50.0, 1.0))
        val kinds = listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        // The fences are cover too, and the last man stands out of reach of them.
        val places = listOf(Vec2(50.0, 40.0), Vec2(45.0, 40.0), Vec2(42.0, 30.0), Vec2(50.0, 62.0))
        val men = squadAt(1, *kinds.zip(places).toTypedArray())
        val (sardar, second, third, fourth) = men
        world.foe(sardar)!!.hp = 10.0
        world.foe(second)!!.hp = 20.0
        places.take(2).forEach(::fence)
        tick { Morale.of(world)[1]!!.morale = 30.0 }
        Morale.of(world)[1]!!.morale = 90.0
        val given = mutableSetOf<Long>()
        ticksUntil(240) {
            given += surrendered()
            given.size == 2
        }
        assertEquals(setOf(sardar, second), given)
        assertEquals(40.0, morale(1), "Forty for him and ten for the other")

        Morale.of(world)[1]!!.morale = 31.0
        tick { kill(third) }
        assertEquals(1.0, morale(1), "A captured Sardar holds nobody: twenty for the dead, ten for the last to give up")
        assertEquals(listOf(fourth), surrendered())

        // All that is left of the squad has given up.
        Morale.of(world)[1]!!.morale = 50.0
        repeat(3) {
            tick {
                arriving = listOf(world.foe(second)!!.pos)
                world.events += listOf(blast(world.foe(second)!!.pos))
            }
        }
        assertEquals(50.0, morale(1), "No help, no calm and no fear any more")
        // Only a blast still hurts them.
        fun hurt(man: Long, damage: Double) = tick {
            applyHit(world, Hit(man, damage, Cause.BLAST, world.foe(man)!!.pos, by = world.soldier.id))
            assertEquals(1, world.events.count { it is Event.Hit })
        }
        hurt(sardar, 500.0)
        assertEquals(0.0, world.foe(sardar)!!.hp)
        world.soldier.pos = Vec2(10.0, 30.0)
        hurt(second, 1.0)
        hurt(second, 500.0)
        assertEquals(50.0, morale(1), "It lost them when they gave up")
    }

    /** A fight with this gun until the first round leaves. In that very tick the target's nerve breaks. */
    private fun surrenderUnderFire(weapon: Weapon, seed: Long) {
        val world = Scenario("range", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0)).world(seed, Options(autoReload = true))
        world.soldier.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
        world.soldier[world.soldier.hand] = world.newGun(weapon)
        world.soldier.ammo.add(weapon.calibre!!, weapon.calibre!!.carry)
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 42.0))
        // The first is well clear of the line to the second, or he would hold the soldier's fire for him as well.
        val behind = world.addFoe(FoeKind.BHAARI, Vec2(53.0, 40.0))
        for (body in world.foes + world.soldier) body.hp = 100_000.0
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            if (it.events.any { event -> event is Event.Shot && event.who == it.soldier.id }) it.events += Exploded(0, it.foe(man)!!.pos, radius = 1.0, thrownTick = 0)
        }.withMorale()
        for (foe in world.foes) world.alarm(foe.id)
        rules.step(world, Input(tap = man))
        rules.step(world, Input(tap = man))
        Morale.of(world)[world.squadOf(man)]!!.morale = 20.0
        while (!world.foe(man)!!.surrendered) {
            rules.step(world, Input(tap = man))
            check(world.tick < 300) { "$weapon never fired" }
        }
        val case = "$weapon, seed $seed"
        assertEquals(man, world.events.filterIsInstance<Event.Shot>().first { it.who == world.soldier.id }.target, case)
        assertEquals(true, world.soldier.aim.target != man && world.soldier.aim.tapped != man, case)
        assertNull(world.soldier.aim.settledOn, case)
        val hp = world.foe(man)!!.hp
        val shots = mutableListOf<Long>()
        repeat(300) { now ->
            rules.step(world, Input(tap = man.takeIf { now % 2 == 0 }))
            world.events.filterIsInstance<Event.Shot>().filter { it.who == world.soldier.id }.mapTo(shots) { it.target }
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

    /** Both men fire their own guns until one gives up. The other goes on, so the silence of the first is his own. */
    @Test
    fun `Morale · hands up means no hostile act`() {
        val (man) = squadAt(1, FoeKind.RADIOWALA to Vec2(46.0, 40.0))
        val (other) = squadAt(2, FoeKind.BANDOOKCHI to Vec2(47.0, 40.0))
        fun shooters() = world.events.filterIsInstance<Event.Shot>().map { it.who }
        val before = (1..300).flatMap {
            tick()
            shooters()
        }
        assertEquals(setOf(man, other), before.toSet())
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())

        val (place, heading) = world.foe(man)!!.let { it.pos to it.heading }
        val seen = Senses.of(world)[man].lastSeenTick
        var shots = 0
        repeat(60 * 30) {
            tick()
            assertEquals(false, world.events.any { it is Noticed && it.foe == man })
            assertEquals(false, man in shooters())
            shots += shooters().size
            assertEquals(listOf<Event>(), news())
            assertEquals(false, world.events.any { it is Shout && it.who == man || it is Radio && it.sender == man || it is Tell && it.who == man })
        }
        assertEquals(true, shots > 60, "The other fired only $shots rounds")
        assertEquals(true, man in world.visible, "The soldier watches him all the time")
        assertEquals(Triple(place, heading, true), world.foe(man)!!.let { Triple(it.pos, it.heading, it.surrendered) })
        assertEquals(false, world.foe(man)!!.aiming)
        assertEquals(true, seen != null && seen == Senses.of(world)[man].lastSeenTick, "He no longer looks")
    }

    @Test
    fun `Morale · men shot from behind do not recover under fire`() {
        // A long hut wall lets the rounds of this rifle through, so they hear and feel the shots and cannot see who fires them.
        world.addCover(CoverKind.HUT_WALL, Shape.Box(0.0, 40.0, 100.0, 1.0))
        val men = world.bringIn(*Array(4) { FoeKind.BANDOOKCHI to Vec2(40.0 + it, 30.0) })
        tick()
        fun shootThrough(man: Long) = shootAt(world, world.soldier, Weapon.DMR, world.foe(man)!!, chance = 1.0)
        tick {
            world.foe(men[0])!!.hp = 1.0
            shootThrough(men[0])
        }
        val left = morale(1)!!
        assertEquals(80.0, left)
        // One of them has to live through three more.
        world.foe(men[1])!!.hp = 1000.0
        for (second in 1..3) {
            repeat(30) { tick() }
            // They have heard him for a second and seen nothing. Alert alone must keep them from recovering.
            val states = men.drop(1).map { Minds.of(world)[world.foe(it)!!].state }
            assertEquals(true, states.all { it is State.Alert }, "$states")
            tick { shootThrough(men[1]) }
            assertEquals(1, world.events.count { it is Event.Hit && it.target == men[1] })
        }
        assertEquals(left, morale(1))
    }

    /** His squad breaks in this very tick. He is too far away to give up, so he runs. */
    private fun breakHim(man: Long) {
        tick { Morale.of(world)[world.squadOf(man)]!!.morale = 10.0 }
        assertEquals(true, out(man) && !world.foe(man)!!.surrendered)
    }

    @Test
    fun `Morale · a radio man who runs never finishes his report`() {
        val (man) = squadAt(1, FoeKind.RADIOWALA to Vec2(50.0, 20.0))
        world.bringIn(FoeKind.SARDAR to Vec2(5.0, 95.0))
        assertEquals(true, world.events.none { it is Radio && it.stage == RadioStage.DONE })
        breakHim(man)
        repeat(300) {
            tick()
            val said = world.events.filter { it is Radio && it.sender == man || it is Shout && it.who == man || it is Told && it.sender == man }
            assertEquals(emptyList(), said, "Tick $it")
        }
    }

    @Test
    fun `Morale · a man who runs keeps the grenade he was about to throw`() {
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(47.0, 48.6, 6.0, 0.6))
        val (man) = squadAt(1, FoeKind.GOLABAAZ to Vec2(50.0, 25.0))
        ticksUntil(400) {
            world.soldier.stance = Stance.CROUCH
            world.events.any { it is Tell && it.who == man && it.act == Act.THROW }
        }
        breakHim(man)
        tick { shoot(man) }
        assertEquals(1, world.events.count { it is Event.Hit && it.target == man })
        repeat(120) {
            tick()
            assertEquals(emptyList(), Pressure.of(world).grenades)
        }
    }

    @Test
    fun `Morale · a prisoner and a runner no longer keep their squad in the fight`() {
        world = field(Vec2(50.0, 1.0))
        val men = squad(1, size = 4)
        shakeTo(30.0, 1, men)
        val (runner, second, third, fourth) = men
        assertEquals(setOf(runner, second), Morale.of(world).fleeing.keys.toSet())
        world.foe(second)!!.surrendered = true
        fence(world.foe(runner)!!.pos)
        world.soldier.pos = Vec2(99.0, 99.0)
        ticksUntil(1800) { !world.alert(third) && !world.alert(fourth) }
        assertEquals(true, world.fights(runner) && world.fights(second), "Their minds stopped in the middle of the fight")
        Morale.of(world)[1]!!.morale = 50.0
        repeat(30) { tick() }
        assertEquals(51.0, morale(1)!!, 1e-9)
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
        assertEquals(listOf(Tied(man), Intel(man, "remaining", 0)), news())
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
        val (man) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 49.0))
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
            world.events.count { it is Event.Shot && it.who == world.soldier.id }
        }
        assertEquals(true, shots(60, Input(tie = true)) > 0, "Nobody is there to tie")
        val idle = world.copy().also { rules.step(it, Input(holdFire = true)) }
        val asking = world.copy().also { rules.step(it, Input(holdFire = true, tie = true)) }
        assertNotEquals(idle.fingerprint(), asking.fingerprint(), "The held button is part of the state")

        // Within reach of the rope, and too far away to hold the soldier's fire just by kneeling there.
        prisoner(metres = 1.2)
        assertEquals(0, shots(59, Input(tie = true)))
        assertEquals(true, shots(30, Input()) > 0)
    }

    @Test
    fun `Morale · a man with his hands up or no way out stands still`() {
        val still = Vec2(0.0, 0.0)
        world = field(Vec2(50.0, 1.0))
        // The fences stand too far from the first man to give him cover.
        val men = squadAt(1, *listOf(Vec2(50.0, 40.0), Vec2(31.0, 30.0), Vec2(32.0, 30.0), Vec2(33.0, 30.0)).map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        val (near, stuck, third) = men
        world.foe(third)!!.hp = 90.0
        world.foe(stuck)!!.hp = 10.0
        shakeTo(30.0, 1, men)
        repeat(30) { tick() }
        assertEquals(true, world.foe(stuck)!!.velocity != still && world.foe(third)!!.velocity != still)

        for (man in listOf(stuck, third)) fence(world.foe(man)!!.pos)
        repeat(120) { tick() }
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
        assertEquals(field().parts.keys, untouched.parts.keys, "Asking changes nothing")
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
        val foes = List(9) { ScenarioFoe(it + 1L, FoeKind.BANDOOKCHI, Vec2(40.0 + it, 30.0), always = it == 0) }
        val squads = SquadPlan(listOf(PlannedSquad(1, (1L..6L).toList()), PlannedSquad(2, (7L..9L).toList())))
        val (knows, silent, running, dead, tiedBefore) = foes.map { it.id }
        world = Scenario("intel", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0), foes = foes, setups = listOf(squads, Knowledge(mapOf(knows to "bridge")))).world(7)
        // Behind a long wall nobody can hit the soldier, which would undo his knots.
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 40.0, 100.0, 1.0))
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

    /** A man alone gives up ten metres north of the soldier, and his AK lies at his feet. */
    private fun disarmed(id: Long): Long {
        world.soldier.pos = Vec2(50.0, 50.0)
        val (man) = squadAt(id, FoeKind.BANDOOKCHI to Vec2(50.0, 40.0))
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
        assertEquals(listOf<Event>(TookUpArms(man)), news())
        assertEquals(true, world.foe(man)!!.hostile)
        assertEquals(emptyList(), world.items.map { it.itemId })
        assertEquals(false, out(man))

        // He fights on until his squad loses its nerve again.
        world.soldier.pos = Vec2(50.0, 50.0)
        repeat(30) { tick() }
        assertEquals(true, world.foe(man)!!.hostile && world.fights(man), "He looks for the soldier again")
        Morale.of(world)[1]!!.morale = 30.0
        tick()
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())

        world.addCover(CoverKind.BRICK_WALL, Shape.Box(45.0, 44.0, 10.0, 1.0))
        assertEquals(1200, rearmedAfter(1300), "So is a man behind a wall")
    }

    @Test
    fun `Morale · he lays down his own gun and takes the same one back`() {
        val (man) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 40.0))
        var fired = 0
        fun shots() = world.events.count { it is Event.Shot && it.who == man }
        ticksUntil(600) {
            fired += shots()
            fired >= 4
        }
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())
        fired += shots()
        val gun = world.items.single().gun!!
        assertEquals(Weapon.AK to 30 - fired, gun.weapon to gun.rounds, "With exactly the rounds he left in it")
        assertNull(takeGun(world.copy(), world.foe(man)!!), "He has no other")

        world.soldier.pos = Vec2(50.0, 60.0)
        assertEquals(1200, rearmedAfter(1300))
        assertEquals(emptyList(), world.items)
        assertEquals(gun.serial to gun.rounds, takeGun(world.copy(), world.foe(man)!!)?.let { it.serial to it.rounds })
        world.soldier.pos = Vec2(50.0, 50.0)
        world.alarm(man)
        assertEquals(true, ticksUntil(600) { shots() > 0 } > 0, "And he fires it again")
    }

    @Test
    fun `Morale · a man without a gun lays none down and never re-arms`() {
        val (man) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 40.0))
        takeGun(world, world.foe(man)!!)
        shakeTo(15.0, 1, listOf(man))
        assertEquals(listOf(man), surrendered())
        assertEquals(emptyList(), world.items)
        world.soldier.pos = Vec2(50.0, 60.0)
        assertNull(rearmedAfter(1300))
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
        for (slot in listOf(Slot.LONG0, Slot.LONG1)) world.soldier[slot] = null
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
        val shelter = Vec2(20.0, 29.95)
        free(world, civilian = 80, shelter = shelter)
        free(world, civilian = 99, shelter = shelter)
        val arrived = (1..200).filter {
            tick()
            Sheltered(80) in world.events
        }
        // Nine metres at a run of five metres a second bring him within a metre of it.
        assertEquals(listOf(54), arrived)
        assertEquals(0.95, distance(freed.pos, shelter), 1e-6)
        assertEquals(Vec2(22.0, 20.0), other.pos, "Nobody freed this one")
        assertEquals(listOf(man), world.foes.map { it.id })
        assertEquals(listOf(listOf(man)), Squads.of(world).all.map { squad -> squad.members.map { it.id } })
        assertEquals(false, 80L in world.visible)

        // Without a way he waits where he is, and the walk is over once he is gone.
        free(world, civilian = 81, shelter = Vec2(90.0, 90.0))
        fence(other.pos)
        fun next() = Morale.of(world).freed[81]!!.nextTry
        tick()
        // He waits a second after the first look, then two, four and eight, and never longer.
        for (seconds in listOf(1, 2, 4, 8, 8)) {
            val before = next()
            repeat(30 * seconds - 1) {
                tick()
                assertEquals(before, next(), "He looks again before $seconds seconds are over")
            }
            tick()
            assertEquals(false, before == next(), "$seconds seconds later he looks again")
        }
        free(world, civilian = 81, shelter = Vec2(90.0, 80.0))
        tick()
        assertEquals(world.tick - 1 + 30, next(), "A new shelter is a new start")
        assertEquals(Vec2(22.0, 20.0), other.pos)
        world.civilians -= other
        tick()
        assertEquals(emptyMap(), Morale.of(world).freed)
    }

    @Test
    fun `Morale · two freed in one tick look for their ways one after the other`() {
        world.civilians += listOf(Civilian(81, Vec2(22.0, 20.0)), Civilian(80, Vec2(20.0, 20.0)))
        for (person in listOf(81L, 80L)) free(world, person, shelter = Vec2(20.0 + person - 80, 30.0))
        fun looked() = Morale.of(world).freed.filterValues { it.corners.isNotEmpty() }.keys.toList()
        tick()
        assertEquals(listOf(80L), looked(), "The lowest number first")
        tick()
        assertEquals(listOf(80L, 81L), looked())
        val arrived = (1..90).flatMap {
            tick()
            world.events.filterIsInstance<Sheltered>().map { it.who }
        }
        assertEquals(listOf(80L, 81L), arrived)
    }

    @Test
    fun `Morale · a shelter close beside a wall is reached`() {
        world.civilians += Civilian(80, Vec2(20.0, 20.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(10.0, 30.1, 20.0, 1.0))
        free(world, civilian = 80, shelter = Vec2(20.0, 30.0))
        assertEquals(true, ticksUntil(90) { Sheltered(80) in world.events } > 0)
    }

    @Test
    fun `Morale · a shelter just behind a wall is reached on its own side`() {
        // He comes from its side, and then from behind the wall, where the nearest free place is the wrong one.
        for ((from, seconds) in listOf(45.0 to 4, 20.0 to 8)) {
            world = field()
            world.civilians += Civilian(80, Vec2(20.0, from))
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(10.0, 29.86, 20.0, 0.1))
            free(world, civilian = 80, shelter = Vec2(20.0, 30.0))
            assertEquals(true, ticksUntil(30 * seconds) { Sheltered(80) in world.events } > 0)
            assertEquals(true, world.civilians[0].pos.y > 29.96)
        }
    }

    @Test
    fun `Morale · a way out in a narrow gap works from both sides`() {
        for (from in listOf(20.0, 40.0)) {
            // Nobody fits through forty centimetres.
            val gap = Vec2(20.0, 30.0)
            world = field(gap)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 29.7, 19.8, 0.6))
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(20.2, 29.7, 79.8, 0.6))
            world.soldier.pos = Vec2(90.0, 90.0)
            world.civilians += Civilian(80, Vec2(22.0, from))
            free(world, civilian = 80, shelter = gap)
            val (man) = world.bringIn(FoeKind.BANDOOKCHI to Vec2(18.0, from))
            tick()
            Morale.of(world)[1]!!.morale = 10.0
            val events = (1..150).flatMap {
                tick()
                world.events.toList()
            }
            assertEquals(true, Sheltered(80) in events && Escaped(man) in events, "From $from")
        }
    }

    @Test
    fun `Morale · a freed person takes no cover from the enemy`() {
        val (man) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(30.0, 25.0))
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(22.0, 24.0, 3.0, 0.6))
        // He takes cover himself meanwhile, so the question is always asked from where he began.
        fun places(of: World) = of.copy().let { copy ->
            coverSpots(copy, copy.foe(man)!!.also { it.pos = Vec2(30.0, 25.0) }, threat = Vec2(22.0, 60.0)).map { it.at }
        }
        val place = places(world).first()
        world.civilians += Civilian(80, place)
        free(world, civilian = 80, shelter = place + Vec2(-12.0, 0.0))
        // Twelve metres take seventy ticks at his pace.
        repeat(75) {
            assertEquals(true, place in places(world), "His place is still free for the enemy")
            tick()
        }
        assertEquals(emptyMap(), Morale.of(world).freed)
    }

    @Test
    fun `Morale · a freed person looks for a way once and again when it is shut`() {
        val freed = Civilian(80, Vec2(20.0, 20.0))
        world.civilians += freed
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 25.0, 10.0, 1.0))
        val shelter = Vec2(20.0, 40.0)
        free(world, civilian = 80, shelter)
        tick()
        fun errand() = Morale.of(world).freed[80]
        val first = errand()!!
        assertEquals(shelter, first.corners.last())
        assertEquals(true, first.corners.size > 1, "Round the end of the wall")
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        repeat(45) {
            tick()
            assertEquals(first.nextTry, errand()!!.nextTry, "Nobody searched again")
            assertEquals(true, first.corners.containsAll(errand()!!.corners))
        }

        // The way he took is shut before he comes out behind it.
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 32.0, 60.0, 1.0))
        val second = ticksUntil(300) { errand()!!.nextTry != first.nextTry }
        assertEquals(true, second > 1, "Only when he stands before it")
        ticksUntil(900) { Sheltered(80) in world.events }

        // A new shelter makes him look at once.
        free(world, civilian = 80, Vec2(20.0, 60.0))
        tick()
        free(world, civilian = 80, Vec2(40.0, 40.0))
        tick()
        assertEquals(Vec2(40.0, 40.0), errand()!!.corners.last())
    }

    @Test
    fun `Morale · the order of the roster changes nobody's fate`() {
        class Fate(val prisoners: List<Long>, val runners: List<Long>, val tied: List<Long>, val places: List<Pair<Vec2, Double>>, val memory: Long)

        fun fate(listed: (List<Long>) -> List<Long>, standing: (World) -> Unit = {}): Fate {
            // Every second man is near the soldier, the first one in arm's length.
            val men = List(6) { ScenarioFoe(it + 1L, FoeKind.BANDOOKCHI, Vec2(50.0 + it, if (it % 2 == 0) 49.0 else 20.0)) }
            val world = Scenario("rows", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0), foes = men, setups = listOf(SquadPlan(listOf(PlannedSquad(1, listed(men.map { it.id }))))))
                .world(7)
            val rules = Rules.BASE.withMorale()
            standing(world)
            world.foes.map { it.id }.sorted().forEach(world::alarm)
            // Nobody shoots, so only their nerve decides.
            fun tick(input: Input = Input()) = rules.step(world, input.copy(holdFire = true))
            tick()
            Morale.of(world)[1]!!.morale = 10.0
            repeat(70) { tick(Input(tie = true)) }
            return Fate(
                world.foes.filter { it.surrendered }.map { it.id }.sorted(), Morale.of(world).fleeing.keys.toList(),
                Morale.of(world).tied.keys.toList(),
                world.foes.sortedBy { it.id }.map { it.pos to it.heading }, Digest().also(Morale.of(world)::digest).value,
            )
        }
        val plain = fate({ it })
        assertEquals(listOf(listOf(3L, 5L), listOf(2L, 4L, 6L), listOf(1L)), with(plain) { listOf(prisoners, runners, tied) })
        val turned = fate({ it.reversed() })
        assertEquals(plain.places to plain.memory, turned.places to turned.memory)
        val mixed = fate({ it.shuffled(Random(3)) }, standing = { it.foes.reverse() })
        assertEquals(listOf(plain.prisoners, plain.runners, plain.tied), with(mixed) { listOf(prisoners, runners, tied) })
    }

    @Test
    fun `Morale · the last man follows his own nerve`() {
        val (sardar, man) = squadAt(1, FoeKind.SARDAR to Vec2(50.0, 39.0), FoeKind.BANDOOKCHI to Vec2(50.0, 29.0))
        Morale.of(world)[1]!!.morale = 40.0
        fun shake() = tick { world.events += blast(world.foe(man)!!.pos) }
        repeat(3) { shake() }
        assertEquals(31.0, morale(1), "His leader still holds him")
        assertEquals(emptyList(), nerve())

        // The leader is gone without a trace.
        world.foes -= world.foe(sardar)!!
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
        val men = squadAt(1, FoeKind.BHAARI to Vec2(45.0, 50.0), FoeKind.BHAARI to Vec2(55.0, 50.0))
        tick { shoot(men[0]) }
        world.soldier.pos = Vec2(50.0, 49.9)
        tick { shoot(men[0]) }
        assertEquals(100.0, morale(1), "He moved ten centimetres")
    }

    @Test
    fun `Morale · crossfire on one squad leaves the others alone`() {
        squad(1, size = 2)
        val hit = loner(FoeKind.BHAARI, Vec2(60.0, 30.0))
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
        world.soldier.pos = Vec2(20.0, 60.0)
        val last = loner(FoeKind.BANDOOKCHI, Vec2(20.0, 70.0))
        tick { shoot(last) }
        world.soldier.pos = Vec2(21.0, 60.0)
        tick { kill(last) }
        assertEquals(20.0, morale(world.squadOf(last)))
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
        val man = loner(FoeKind.BHAARI, Vec2(50.0, 30.0))
        fun hit(from: Vec2) = twin {
            it.soldier.pos = from
            shootAt(it, it.soldier, Weapon.INSAS, it.foe(man)!!, chance = 1.0)
        }
        hit(Vec2(50.0, 10.0))
        hit(Vec2(70.0, 30.0))
        assertEquals(90.0, morale(world.squadOf(man)))
        hit(Vec2(50.0, 10.0))
        assertEquals(90.0, morale(world.squadOf(man)))
        Morale.of(world)[world.squadOf(man)]!!.morale = 20.0
        twin {}
        assertEquals(1, nerve().size)
        twin {}
        assertEquals(emptyList(), nerve())
        assertEquals(20.0, morale(world.squadOf(man)))
    }

    @Test
    fun `Morale · a squad that turns around one gun is not in crossfire`() {
        val man = loner(FoeKind.BHAARI, Vec2(50.0, 40.0))
        tick { shoot(man) }
        world.foe(man)!!.pos = Vec2(60.0, 50.0)
        tick { shoot(man) }
        assertEquals(100.0, morale(world.squadOf(man)))
    }

    @Test
    fun `Morale · a man lost in the tick he appeared still counts`() {
        val men = world.bringIn(*Array(4) { FoeKind.BANDOOKCHI to Vec2(40.0 + it, 30.0) })
        tick {
            kill(men[0])
            world.foes -= world.foe(men[0])!!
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
            world = field(Vec2(50.0, 50.0), Vec2(5.0, 5.0), Vec2(95.0, 95.0), Vec2(5.0, 95.0), Vec2(95.0, 5.0))
            world.soldier.pos = soldier
            val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 50.0), FoeKind.BANDOOKCHI to Vec2(50.0, 50.0))
            shakeTo(30.0, 1, men)
            tick()
            assertEquals(listOf<Event>(Escaped(men[0])), world.events.filter { it is Escaped }, "Soldier at $soldier")
        }
    }

    @Test
    fun `Morale · nobody leaves by a way out he has no path to`() {
        world = field(Vec2(50.0, 9.2))
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 10.0), FoeKind.BANDOOKCHI to Vec2(50.0, 10.0))
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(0.0, 9.3, 100.0, 0.3))
        shakeTo(30.0, 1, men)
        repeat(300) { tick() }
        assertEquals(2, world.foes.size, "A wall stands between him and the way out")
    }

    @Test
    fun `Morale · a cornered broken runner gives up beside his way out`() {
        world = field(Vec2(50.0, 38.95))
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 40.0), FoeKind.BANDOOKCHI to Vec2(50.0, 40.0))
        shakeTo(30.0, 1, men)
        Morale.of(world)[1]!!.morale = 15.0
        tick()
        assertEquals(men, surrendered())
        assertEquals(emptyList(), world.events.filterIsInstance<Escaped>())
        tick()
        assertEquals(emptyList(), world.events.filterIsInstance<Escaped>())
    }

    @Test
    fun `Morale · every runner who gets away still counts in his squad`() {
        world = field(Vec2(50.0, 0.0))
        val men = squadAt(1, *listOf(Vec2(50.0, 5.0), Vec2(50.0, 5.0), Vec2(50.0, 80.0), Vec2(52.0, 80.0)).map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        shakeTo(30.0, 1, men)
        repeat(70) { tick() }
        assertEquals(men.drop(2), world.foes.map { it.id })
        assertEquals(10.0, morale(1), "Two got away at ten each")
    }

    private fun together(ticks: Int, input: Input = Input(), first: World.() -> Unit = {}) {
        val copy = world.copy()
        shooting = {}
        for (one in listOf(world, copy)) one.first()
        repeat(ticks) {
            for (one in listOf(world, copy)) rules.step(one, input)
            check(world.status == Status.PLAYING) { "Time stands still, so nothing is compared" }
            assertEquals(world.events.toList(), copy.events.toList())
            assertEquals(world.fingerprint(), copy.fingerprint())
        }
    }

    @Test
    fun `Morale · a copy runs and ties on the same`() {
        world = field(Vec2(50.0, 10.0), Vec2(56.0, 12.0), Vec2(50.0, 1.0))
        val men = squadAt(1, *Array(4) { FoeKind.BANDOOKCHI to Vec2(50.0, 12.0) })
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 11.2, 10.0, 0.3))
        shakeTo(30.0, 1, men)
        together(1)
        together(10)
        together(150)
        together(60)
        assertEquals(emptyList(), world.foes.map { it.id }.filter { it in men.take(2) }, "The first way out was shut and the second was not")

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
        val (man) = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 49.0))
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
            "his place" to { fleeing[1] = Flight(listOf(a, b), place = a) },
            "another place" to { fleeing[1] = Flight(listOf(a, b), place = b) },
            "a prisoner" to { prisoners[1] = Prisoner(5, 2) },
            "which prisoner" to { prisoners[2] = Prisoner(5, 2) },
            "since when" to { prisoners[1] = Prisoner(6, 2) },
            "his gun" to { prisoners[1] = Prisoner(5, 3) },
            "how long alone" to { prisoners[1] = Prisoner(5, 2, 1) },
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
        world = field(Vec2(50.0, 0.0))
        world.soldier.pos = Vec2(50.0, 43.0)
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 1.1), FoeKind.BANDOOKCHI to Vec2(50.0, 1.1))
        shakeTo(31.0, 1, men)
        tick { Morale.of(world)[1]!!.morale = 30.0; kill(men[0]) }
        val events = world.events.toList() + (1..60).flatMap { tick(); world.events.toList() }
        assertEquals(0, events.count { it == Escaped(men[0]) })
    }

    @Test
    fun `Morale · two leave at once and a shuffled world changes nothing`() {
        fun play(shuffle: Boolean): List<Event> = with(MoraleTest()) {
            world = field(Vec2(50.0, 0.0))
            world.soldier.pos = Vec2(50.0, 43.0)
            squadAt(1, *Array(6) { FoeKind.BANDOOKCHI to Vec2(48.0 + it, 4.0) })
            val events = mutableListOf<Event>()
            repeat(180) { now ->
                if (shuffle) world.foes.reverse()
                if (now == 5) Morale.of(world)[1]!!.morale = 30.0
                if (now == 90) {
                    // He stands before those who are left, and they see him when they break.
                    world.soldier.pos = Vec2(50.0, 15.0)
                    world.foes.map { it.id }.sorted().forEach(world::alarm)
                    Morale.of(world)[1]!!.morale = 15.0
                }
                tick()
                events += news()
            }
            events
        }
        val plain = play(false)
        assertEquals(true, plain.count { it is Escaped } >= 2 && plain.any { it is Surrendered }, "$plain")
        assertEquals(plain, play(true))
    }

    @Test
    fun `Morale · he and the soldier must both see each other`() {
        // Whoever touches a wall looks past it, so each time only one of them sees the other.
        for ((soldier, man) in listOf(Vec2(50.0, 50.0) to Vec2(50.0, 45.0), Vec2(50.0, 45.0) to Vec2(50.0, 50.0))) with(MoraleTest()) {
            world.soldier.pos = soldier
            val men = squadAt(1, FoeKind.BANDOOKCHI to man)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 45.0, 20.0, 1.0))
            shakeTo(15.0, 1, men)
            assertEquals(emptyList(), surrendered(), "Soldier at $soldier")
        }
    }

    @Test
    fun `Morale · a fighter who gives up lowers his weapon and nobody else is spared`() {
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 40.0))
        world.foe(men[0])!!.aiming = true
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
        world = field(Vec2(50.0, 5.0), Vec2(50.0, 1.0))
        val men = squadAt(1, FoeKind.BANDOOKCHI to Vec2(50.0, 12.0), FoeKind.BANDOOKCHI to Vec2(50.0, 12.0))
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(0.0, 11.2, 100.0, 0.3))
        shakeTo(30.0, 1, men)
        val copy = world.copy()
        val before = copy.fingerprint()
        ticksUntil(240) { wayOf(men[0]) == Vec2(50.0, 1.0) }
        assertEquals(before, copy.fingerprint())
    }

    @Test
    fun `Morale · a leader who runs costs half a share and one who stays holds the floor`() {
        fun escape(leaver: FoeKind, stays: FoeKind, elsewhere: FoeKind, from: Double): Double? {
            world = field(Vec2(50.0, 0.0))
            world.soldier.pos = Vec2(50.0, 43.0)
            val men = squadAt(1, leaver to Vec2(50.0, 1.5), stays to Vec2(41.0, 30.0))
            world.foe(men[0])!!.hp = 10.0
            squad(2, elsewhere)
            tick { Morale.of(world)[1]!!.morale = 30.0 }
            Morale.of(world)[1]!!.morale = from
            repeat(60) { tick() }
            assertNull(world.foe(men[0]))
            return morale(1)
        }
        assertEquals(40.0, escape(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, from = 60.0))
        assertEquals(31.0, escape(FoeKind.BANDOOKCHI, FoeKind.SARDAR, FoeKind.SARDAR, from = 40.0))
        assertEquals(20.0, escape(FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.SARDAR, from = 40.0))
    }

    @Test
    fun `Morale · shaken again, half of those still fighting run`() {
        val men = squad(1, size = 4)
        tick()
        shakeTo(30.0, 1, men)
        Morale.of(world)[1]!!.morale = 50.0
        tick()
        shakeTo(30.0, 1, men)
        assertEquals(3, men.count(::out))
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

package app.sherdil.ai.n026

import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.pressure.withPressure
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class IzzatTest {
    private val below = FakeBelow()
    private var happening = {}
    private val rules = Rules.BASE.with(Stage.DAMAGE) { happening() }.withMorale(below)
    private val world = field()
    private val deeds get() = Morale.of(world).deeds

    private fun tick(input: Input = Input(), what: () -> Unit = {}) {
        happening = what
        rules.step(world, input)
    }

    /** An explosion that really hurts whoever stands within five metres of it. Nobody named means the soldier threw it. */
    private fun explode(at: Vec2, by: Long = world.soldier.id, thrown: Long = world.tick, damage: Double = 30.0) = tick {
        world.events += Exploded(by, at, radius = 5.0, thrownTick = thrown)
        for (foe in world.foes.toList()) applyHit(world, Hit(foe.id, damage, Cause.BLAST, at, by))
    }

    private fun man(x: Double, y: Double, surrendered: Boolean = true) = world.addFoe(FoeKind.BANDOOKCHI, Vec2(x, y)).also {
        world.foe(it)!!.surrendered = surrendered
    }

    private fun harmed() = world.events.filterIsInstance<Harmed>().map { it.who }

    private fun harm(who: Long) = Deed(who, DeedKind.HARM)
    private fun tie(who: Long) = Deed(who, DeedKind.TIE)

    @Test
    fun `Izzat · harm costs and tying repays`() {
        assertEquals(listOf(100, 25, 2), with(Izzat) { listOf(START, HARM, TIE) })
        assertEquals(75, izzatAfter(100, listOf(harm(1))))
        assertEquals(77, izzatAfter(75, listOf(tie(1))))
        assertEquals(100, izzatAfter(100, listOf(tie(1))), "Never above a hundred")
        assertEquals(0, izzatAfter(10, listOf(harm(1))), "Never below nothing")
        assertEquals(40, izzatAfter(40, emptyList()))

        assertEquals(77, izzatAfter(100, listOf(harm(1), tie(2))))
        assertEquals(75, izzatAfter(100, listOf(tie(2), harm(1))), "The order counts, because nobody has more than a hundred")
        assertEquals(75, izzatAfter(100, listOf(harm(1), harm(1))), "The same deed twice is one deed")
        assertEquals(50, izzatAfter(100, listOf(harm(1), harm(2))))
        assertEquals(77, izzatAfter(100, listOf(harm(1), tie(1))), "Harming a man and tying him are two deeds")
    }

    @Test
    fun `Izzat · a blast on a prisoner is recorded`() {
        val (left, right) = listOf(man(20.0, 20.0), man(25.0, 20.0))
        val fighting = man(22.0, 22.0, surrendered = false)
        explode(Vec2(20.0, 20.0), by = fighting)
        assertEquals(emptyList(), deeds, "Someone else threw it")
        explode(Vec2(20.0, 20.0))
        assertEquals(listOf(left, right), harmed(), "The edge is still inside")
        assertEquals(listOf(harm(left), harm(right)), deeds)
        explode(Vec2(20.0, 20.0))
        assertEquals(emptyList(), harmed(), "Each man counts once")
        assertEquals(listOf(harm(left), harm(right)), deeds)
        assertEquals(50, izzatAfter(100, deeds))
        assertEquals(Grade.B, gradeAfter(Grade.A, deeds))

        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val other = world.copy().also { it.parts[Morale.NAME] = Morale() }
        assertNotEquals(world.fingerprint(), other.fingerprint())
    }

    @Test
    fun `Izzat · any harm lowers the grade by one letter`() {
        assertEquals(listOf(Grade.A, Grade.B, Grade.C, Grade.D, Grade.D), Grade.entries.map { gradeAfter(it, listOf(harm(1), harm(2))) })
        assertEquals(Grade.entries.toList(), Grade.entries.map { gradeAfter(it, listOf(tie(1))) })
    }

    @Test
    fun `Izzat · a blast that kills a prisoner counts, and his body does not`() {
        val man = man(20.0, 20.0)
        val body = man(21.0, 20.0)
        world.foe(body)!!.hp = 0.0
        explode(Vec2(20.0, 20.0), damage = 500.0)
        assertEquals(0.0, world.foe(man)!!.hp)
        assertEquals(listOf(harm(man)), deeds)
        explode(Vec2(20.0, 20.0))
        assertEquals(listOf(harm(man)), deeds)
    }

    @Test
    fun `Izzat · only a blast that reaches him counts`() {
        val sheltered = man(20.0, 20.0)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 21.0, 10.0, 0.5))
        man(26.0, 23.1)
        explode(Vec2(20.0, 23.0), damage = 0.0)
        assertEquals(emptyList(), deeds, "One is behind the wall, the other too far away")

        // Fragments go through wood, so a crate is no shelter.
        val crated = man(40.0, 20.0)
        world.addCover(CoverKind.CRATE, Shape.Box(39.0, 21.0, 2.0, 0.5))
        explode(Vec2(40.0, 23.0), damage = 0.0)
        assertEquals(listOf(harm(crated)), deeds)
        assertEquals(100.0, world.foe(sheltered)!!.hp)
    }

    @Test
    fun `Izzat · a grenade that left before he gave up is no deed`() {
        val man = man(50.0, 40.0, surrendered = false)
        below.squads = listOf(Roster(1, listOf(man)))
        tick()
        Morale.of(world)[1]!!.morale = 20.0
        explode(Vec2(50.0, 40.0))
        val gaveUp = world.tick - 1
        assertEquals(true, world.foe(man)!!.surrendered)
        assertEquals(emptyList(), deeds, "The blast that broke him found him armed")
        explode(Vec2(50.0, 40.0), thrown = gaveUp - 20)
        explode(Vec2(50.0, 40.0), thrown = gaveUp)
        assertEquals(emptyList(), deeds)
        explode(Vec2(50.0, 40.0), thrown = gaveUp + 1)
        assertEquals(listOf(harm(man)), deeds)
    }

    @Test
    fun `Izzat · a tied man is still protected`() {
        val man = man(50.0, 49.0, surrendered = false)
        below.squads = listOf(Roster(1, listOf(man)))
        tick()
        Morale.of(world)[1]!!.morale = 20.0
        explode(Vec2(50.0, 49.0))
        val gaveUp = world.tick - 1
        repeat(60) { tick(Input(tie = true)) }
        assertEquals(listOf(tie(man)), deeds)
        explode(Vec2(50.0, 47.0), thrown = gaveUp)
        assertEquals(listOf(tie(man)), deeds)
        explode(Vec2(50.0, 47.0))
        assertEquals(listOf(tie(man), harm(man)), deeds)
        assertEquals(listOf(man), harmed())
        assertEquals(75, izzatAfter(100, deeds))
    }

    @Test
    fun `Izzat · a bullet or a blade counts if one ever gets through`() {
        val men = List(4) { man(20.0 + it, 20.0) }
        val fighting = man(30.0, 20.0, surrendered = false)
        fun hit(target: Long, cause: Cause, by: Long = world.soldier.id) = tick {
            world.events += Event.Hit(by, target, world.foe(target)!!.pos, 1.0, cause, world.soldier.pos, Weapon.INSAS, 1, head = false)
        }
        hit(men[0], Cause.BULLET)
        assertEquals(listOf(men[0]), harmed())
        hit(men[1], Cause.BLADE)
        hit(men[2], Cause.BLAST)
        hit(men[3], Cause.BULLET, by = fighting)
        hit(fighting, Cause.BULLET)
        assertEquals(listOf(harm(men[0]), harm(men[1])), deeds, "A blast is judged by where it went off, not by its hits")
    }

    @Test
    fun `Izzat · the save keeps the number`() {
        val fresh = IzzatRecord()
        assertEquals(100, fresh.value)
        assertEquals(fresh, IzzatRecord.read(value = null, lastRun = null), "An old save knows nothing of it")
        val first = fresh.after("run 1", listOf(harm(1), tie(2)))
        assertEquals(IzzatRecord(77, "run 1"), first)
        assertEquals(first, IzzatRecord.read(first.value, first.lastRun))

        assertEquals(first, first.after("run 1", listOf(harm(1), tie(2))), "Finishing the same run twice counts once")
        assertEquals(IzzatRecord(52, "run 2"), first.after("run 2", listOf(harm(1))), "The next mission goes on from there")
        assertEquals(IzzatRecord(77, "run 2"), first.after("run 2", emptyList()))
        assertEquals(listOf(0, 100), listOf(-40, 900).map { IzzatRecord.read(it, null).value }, "A damaged save stays within the range")
    }

    @Test
    fun `Izzat · the tie prompt shows in reach`() {
        val near = man(50.0, 48.5)
        assertEquals(TiePrompt(Word.TIE_PROMPT, progress = 0.0), tiePrompt(world))
        assertEquals(emptyMap(), world.parts, "Looking changes nothing")
        tick()
        repeat(30) { tick(Input(tie = true)) }
        assertEquals(0.5, tiePrompt(world)?.progress)
        val nearer = man(50.0, 49.0)
        assertEquals(0.5, tiePrompt(world)?.progress, "It stays with the man he has begun with")
        repeat(30) { tick(Input(tie = true)) }
        assertEquals(listOf(tie(near)), deeds)
        assertEquals(0.0, tiePrompt(world)?.progress, "The next man starts from nothing")

        world.foe(nearer)!!.pos = Vec2(50.0, 48.3)
        assertNull(tiePrompt(world), "One metre seventy is too far")
        world.foe(nearer)!!.pos = Vec2(50.0, 49.0)
        world.foe(nearer)!!.hp = 0.0
        assertNull(tiePrompt(world))
        man(50.0, 51.0, surrendered = false)
        assertNull(tiePrompt(world), "He still fights")
        man(51.0, 50.0)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(50.4, 49.0, 0.2, 2.0))
        assertNull(tiePrompt(world), "There is a wall between them")
    }

    @Test
    fun `Izzat · every message has its words in three languages`() {
        val words = Word.entries.map { listOf(it.key, it.hinglish, it.hindi, it.english) }
        assertEquals(
            listOf(
                listOf("tie.prompt", "Haath baandho", "इसके हाथ बाँधो", "Tie his hands"),
                listOf("izzat.lost", "Izzat ghati", "इज़्ज़त घटी", "Honour fell"),
                listOf("izzat.gain", "Izzat badhi", "इज़्ज़त बढ़ी", "Honour rose"),
            ),
            words,
        )
        assertEquals(Word.IZZAT_LOST, izzatWord(before = 100, after = 75))
        assertEquals(Word.IZZAT_GAIN, izzatWord(before = 75, after = 77))
        assertNull(izzatWord(before = 100, after = 100), "Nothing rose, so nothing is said")
    }

    /** The soldier throws a real grenade at a man who gives up now or before. Answers what he did, once it has gone off. */
    private fun grenadeAt(alreadyPrisoner: Boolean): List<Deed> {
        val rules = Rules.BASE.withPressure().withMorale(below)
        val world = field()
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 35.0))
        below.squads = listOf(Roster(1, listOf(man)))
        fun breakHim() {
            Morale.of(world)[1]!!.morale = 100.0
            rules.step(world, Input())
            Morale.of(world)[1]!!.morale = 10.0
            rules.step(world, Input())
            assertEquals(true, world.foe(man)!!.surrendered)
        }
        rules.step(world, Input())
        if (alreadyPrisoner) breakHim()
        throwGrenade(world, world.soldier.id, world.soldier.pos, world.foe(man)!!.pos)
        if (!alreadyPrisoner) breakHim()
        var bursts = 0
        repeat(120) {
            rules.step(world, Input())
            bursts += world.events.count { it is Exploded }
        }
        assertEquals(1, bursts)
        assertEquals(true, world.foe(man)!!.hp < 100.0, "It really hurt him")
        return Morale.of(world).deeds
    }

    @Test
    fun `Izzat · a real grenade thrown at a prisoner costs a quarter`() {
        val deeds = grenadeAt(alreadyPrisoner = true)
        assertEquals(1, deeds.size)
        assertEquals(75, izzatAfter(100, deeds))
        assertEquals(emptyList(), grenadeAt(alreadyPrisoner = false), "He gave up while it was in the air")
    }

    @Test
    fun `Izzat · replaying one recorded deed changes the grade once`() {
        val deeds = listOf(harm(1))
        val replayed = List(5) { harm(1) }
        assertEquals(Grade.B, gradeAfter(Grade.A, replayed))
        assertEquals(izzatAfter(100, deeds), izzatAfter(100, replayed))
        assertEquals(IzzatRecord(75, "run 1"), (1..5).fold(IzzatRecord()) { record, _ -> record.after("run 1", replayed) })

        // The same in play: he is hurt, armed again, captured again and hurt again.
        val man = man(20.0, 20.0)
        explode(Vec2(20.0, 20.0))
        world.foe(man)!!.surrendered = false
        tick()
        world.foe(man)!!.surrendered = true
        explode(Vec2(20.0, 20.0))
        assertEquals(listOf(harm(man)), Morale.of(world).deeds)
    }
}

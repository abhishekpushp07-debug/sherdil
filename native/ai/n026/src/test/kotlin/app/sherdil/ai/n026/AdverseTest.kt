package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.fight.takeGun
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.pressure.Exploded
import app.sherdil.rules.Cause
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.crossing
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** No item has this number. */
private const val NOTHING = -1L

/** The breaker's cases. Prisoners are made by hand, so little here depends on the phases below. */
class AdverseTest {
    private var happening: (World) -> Unit = {}
    private val rules = Rules.BASE.with(Stage.DAMAGE) { happening(it) }.withMorale()
    private val world = field()
    private val morale get() = Morale.of(world)

    private fun tick(input: Input = Input(), on: World = world, what: (World) -> Unit = {}) {
        happening = what
        rules.step(on, input)
        happening = {}
    }

    /** A man with his hands up. With a gun he counts the ticks nobody watches him. */
    private fun prisoner(at: Vec2, since: Long? = null, gun: Boolean = false): Long {
        val man = world.addFoe(FoeKind.BANDOOKCHI, at)
        world.foe(man)!!.surrendered = true
        val item = if (gun) takeGun(world, world.foe(man)!!)!!.let { world.addItem("ak", at, gun = it) } else null
        if (since != null || gun) morale.prisoners[man] = Prisoner(since ?: -1, item ?: NOTHING)
        return man
    }

    private fun explode(at: Vec2, thrown: Long = world.tick, by: Long = world.soldier.id, damage: Double = 30.0) = tick { world ->
        world.events += Exploded(by, at, radius = 5.0, thrownTick = thrown)
        for (foe in world.foes.toList()) applyHit(world, Hit(foe.id, damage, Cause.BLAST, at, by))
    }

    private fun harm(who: Long) = Deed(who, DeedKind.HARM)
    private fun tie(who: Long) = Deed(who, DeedKind.TIE)

    @Test
    fun `Izzat · harm on one tick and the tie on the same tick come in that order`() {
        val man = prisoner(Vec2(50.0, 49.0))
        repeat(59) { tick(Input(tie = true)) }
        tick(Input(tie = true)) { it.events += Exploded(it.soldier.id, Vec2(50.0, 47.0), 5.0, it.tick) }
        assertEquals(listOf(harm(man), tie(man)), morale.deeds)
        assertEquals(77, izzatAfter(100, morale.deeds))
    }

    @Test
    fun `Izzat · a grenade is judged by his latest surrender`() {
        val man = prisoner(Vec2(20.0, 20.0), since = 0, gun = true)
        world.soldier.pos = Vec2(90.0, 90.0)
        repeat(1300) { if (world.foe(man)!!.surrendered) tick() }
        assertEquals(false, world.foe(man)!!.surrendered)
        // He fights again when it leaves the soldier's hand, and gives up before it lands.
        val thrown = world.tick
        tick()
        world.foe(man)!!.surrendered = true
        morale.prisoners[man] = Prisoner(world.tick, NOTHING)
        tick()
        explode(Vec2(20.0, 20.0), thrown)
        assertEquals(emptyList(), morale.deeds)
        explode(Vec2(20.0, 20.0))
        assertEquals(listOf(harm(man)), morale.deeds)
        morale.prisoners[man] = Prisoner(world.tick, NOTHING)
        tick()
        explode(Vec2(20.0, 20.0), damage = 500.0)
        assertEquals(listOf(harm(man)), morale.deeds)
    }

    @Test
    fun `Izzat · an enemy's grenade never counts, whoever else threw one far away`() {
        prisoner(Vec2(20.0, 20.0))
        val enemy = world.addFoe(FoeKind.BANDOOKCHI, Vec2(90.0, 10.0))
        tick {
            it.events += Exploded(enemy, Vec2(20.0, 20.0), 5.0, it.tick)
            it.events += Exploded(it.soldier.id, Vec2(20.0, 80.0), 5.0, it.tick)
            applyHit(it, Hit(it.foes[0].id, 500.0, Cause.BLAST, Vec2(20.0, 20.0), enemy))
        }
        assertEquals(emptyList(), morale.deeds)
    }

    @Test
    fun `Izzat · a tied man behind a wall is out of reach and behind a crate he is not`() {
        for ((kind, deeds) in listOf(CoverKind.BRICK_WALL to 0, CoverKind.CRATE to 1)) with(AdverseTest()) {
            morale.tied[7] = TiedMan(Vec2(20.0, 20.0), 0.0)
            world.addCover(kind, Shape.Box(15.0, 21.0, 10.0, 0.5))
            explode(Vec2(20.0, 23.0))
            assertEquals(deeds, morale.deeds.size, "$kind")
        }
    }

    @Test
    fun `Morale · a copy taken in the middle plays on side by side`() {
        world.soldier.pos = Vec2(50.0, 50.0)
        val near = prisoner(Vec2(50.0, 49.0))
        val lone = prisoner(Vec2(10.0, 10.0), since = -1, gun = true)
        world.civilians += Civilian(500, Vec2(20.0, 90.0))
        free(world, 500, Vec2(30.0, 90.0))
        repeat(25) { tick(Input(tie = true)) }
        val copy = world.copy()
        // The copy lets go, so it falls behind. The first world must not notice.
        val apart = world.copy()
        repeat(40) { tick(on = apart) }
        assertEquals(true, apart.foe(near) != null)
        for (step in 0 until 1300) {
            for (one in listOf(world, copy)) tick(Input(tie = step < 100), one)
            assertEquals(world.events.toList(), copy.events.toList())
            if (step % 50 == 0) assertEquals(world.fingerprint(), copy.fingerprint(), "$step")
        }
        assertEquals(setOf(near), morale.tied.keys)
        assertEquals(false, world.foe(lone)!!.surrendered)
        assertEquals(emptyMap(), morale.freed)
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Morale · a full count without his gun never arms him, whatever lies at his feet`() {
        val man = prisoner(Vec2(10.0, 10.0), since = -1, gun = true)
        val own = world.items.single()
        world.soldier.pos = Vec2(90.0, 90.0)
        world.items -= own
        world.addItem("ak", Vec2(10.0, 10.0), gun = world.newGun(Weapon.AK))
        repeat(1300) { tick() }
        assertEquals(true, world.foe(man)!!.surrendered)
        assertEquals(1, world.items.size)
    }

    @Test
    fun `Morale · one watched man does not keep another from counting`() {
        val seen = prisoner(Vec2(50.0, 45.0), since = -1, gun = true)
        val lone = prisoner(Vec2(10.0, 10.0), since = -1, gun = true)
        val events = mutableListOf<Event>()
        repeat(1200) {
            tick()
            events += world.events
        }
        assertEquals(listOf<Event>(TookUpArms(lone)), events)
        assertEquals(listOf(seen), world.foes.filter { it.surrendered }.map { it.id })
        assertEquals(1, world.items.size)
    }

    @Test
    fun `Morale · freed twice he goes to the new shelter and arrives once`() {
        world.civilians += Civilian(500, Vec2(20.0, 20.0))
        free(world, 500, Vec2(20.0, 40.0))
        repeat(30) { tick() }
        free(world, 500, Vec2(40.0, 25.0))
        free(world, 500, Vec2(40.0, 25.0))
        val arrived = (1..400).count {
            tick()
            Sheltered(500) in world.events
        }
        assertEquals(1, arrived)
        assertEquals(true, distance(world.civilians[0].pos, Vec2(40.0, 25.0)) <= 1.0)
    }

    @Test
    fun `Morale · a shelter behind a wall is not reached from the other side`() {
        world.civilians += Civilian(500, Vec2(20.0, 20.0))
        val shelter = Vec2(20.0, 20.95)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 20.4, 30.0, 0.1))
        for (x in listOf(5.0, 34.9)) world.addCover(CoverKind.BRICK_WALL, Shape.Box(x, 10.0, 0.1, 10.4))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 10.0, 30.0, 0.1))
        free(world, 500, shelter)
        repeat(30) {
            tick()
            assertEquals(false, Sheltered(500) in world.events)
        }
    }

    @Test
    fun `Morale · a shelter at his feet is reached at once and only once`() {
        world.civilians += Civilian(500, Vec2(20.0, 20.0))
        free(world, 500, Vec2(20.0, 20.0))
        tick()
        assertEquals(listOf<Event>(Sheltered(500)), world.events.toList())
        assertEquals(true, world.civilians[0].pos.x.isFinite())
        tick()
        assertEquals(emptyList(), world.events.toList())
    }

    @Test
    fun `Morale · shuffled foes tell the same intel, deeds and prisoners`() {
        fun play(shuffled: Boolean) = with(AdverseTest()) {
            val men = List(4) { prisoner(Vec2(49.4 + 0.4 * it, 49.0), since = -1) }
            morale.intel[men[2]] = "bridge"
            val events = mutableListOf<Event>()
            repeat(250) {
                if (shuffled) world.foes.reverse()
                tick(Input(tie = true)) { now -> if (now.tick == 70L) now.events += Exploded(0, Vec2(50.0, 47.0), 5.0, now.tick) }
                events += world.events.filter { it is Intel || it is Tied }
            }
            events to morale.deeds.toSet()
        }
        assertEquals(play(false), play(true))
    }

    @Test
    fun `Izzat · nobody is asked to tie with his last breath`() {
        prisoner(Vec2(50.0, 49.0))
        world.soldier.hp = 0.0
        assertNull(tiePrompt(world))
    }

    @Test
    fun `Morale · the bot reaches whoever it sets out for`() {
        val lost = mutableListOf<String>()
        var played = 0
        for (seed in 1L..150L) with(AdverseTest()) {
            val rng = Rng(seed)
            repeat(14) {
                val shape = Shape.Box(rng.between(38.0, 60.0), rng.between(34.0, 56.0), rng.between(0.8, 6.0), rng.between(0.8, 3.0))
                val near = Shape.Box(shape.x - 0.6, shape.y - 0.6, shape.w + 1.2, shape.h + 1.2)
                if (Vec2(50.0, 50.0) !in near && Vec2(50.0, 38.0) !in near) world.addCover(CoverKind.SANDBAG_WALL, shape)
            }
            val man = prisoner(Vec2(50.0, 38.0))
            tick()
            if (man !in world.visible || findPath(gridOf(world), world.soldier.pos, Vec2(50.0, 38.0)) == null) return@with
            played++
            val pilot = tyingPilot { Input() }
            repeat(900) { if (world.foe(man) != null) tick(pilot(world)) }
            if (world.foe(man) != null) lost += "seed $seed stuck at ${world.soldier.pos}, sees him ${man in world.visible}, path ${findPath(gridOf(world), world.soldier.pos, Vec2(50.0, 38.0))?.points?.take(3)}"
        }
        assertEquals(emptyList(), lost)
    }

    @Test
    fun `Izzat · a low wall keeps the fragments of a grenade on the ground from him`() {
        prisoner(Vec2(20.0, 20.0))
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(15.0, 21.0, 10.0, 0.5))
        explode(Vec2(20.0, 21.7), damage = 0.0)
        assertEquals(emptyList(), morale.deeds)
    }

    @Test
    fun `Izzat · the prompt never shows another man's progress`() {
        val first = prisoner(Vec2(50.0, 49.0))
        val second = prisoner(Vec2(50.0, 51.2))
        repeat(30) { tick(Input(tie = true)) }
        assertEquals(0.5, tiePrompt(world)?.progress)
        world.foe(first)!!.pos = Vec2(50.0, 40.0)
        assertEquals(0.0, tiePrompt(world)?.progress)
        assertEquals(true, world.foe(second) != null)
    }

    /** Brings in one man and takes his squad's nerve. */
    private fun givesUp(at: Vec2): Long {
        val man = world.bringIn(FoeKind.BANDOOKCHI to at).single()
        world.alarm(man)
        tick()
        morale[world.squadOf(man)]!!.morale = 10.0
        return man
    }

    @Test
    fun `Morale · forty seconds begin after the tick in which he gives up unwatched`() {
        val man = givesUp(Vec2(50.0, 33.0))
        tick()
        assertEquals(true, world.foe(man)!!.surrendered)
        val armed = (1..1300).find {
            tick()
            TookUpArms(man) in world.events
        }
        assertEquals(1200, armed, "Seventeen metres is too far to watch him from the first")
    }

    @Test
    fun `Morale · a man who gives up in the middle of a throw never throws`() {
        val man = givesUp(Vec2(50.0, 40.0))
        assertEquals(true, startTell(world, world.foe(man)!!, Act.THROW, 1.0))
        val acts = mutableListOf<Event>()
        repeat(200) {
            tick()
            acts += world.events.filter { it is Acted || it is Exploded }
        }
        assertEquals(true, world.foe(man)!!.surrendered)
        assertEquals(emptyList(), acts)
    }

    @Test
    fun `Morale · a man who fought, gave up and is armed again fights again and can be beaten again`() {
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 40.0)).single()
        world.alarm(man)
        repeat(30) { tick() }
        assertEquals(true, world.fights(man))
        morale[world.squadOf(man)]!!.morale = 10.0
        tick()
        assertEquals(true, world.foe(man)!!.surrendered)
        val seen = world.soldier.pos
        world.soldier.pos = Vec2(50.0, 95.0)
        repeat(1201) { tick() }
        assertEquals(true, world.foe(man)!!.hostile)
        repeat(60) { tick() }
        world.soldier.pos = seen
        world.alarm(man)
        repeat(30) { tick() }
        assertEquals(true, world.fights(man))
        val squad = morale[world.squadOf(man)]!!
        squad.morale = 100.0
        tick()
        world.foe(man)!!.pos = Vec2(50.0, 40.0)
        squad.morale = 10.0
        tick()
        assertEquals(true, world.foe(man)!!.surrendered)
        assertEquals(1, world.items.count { it.gun != null })
    }

    @Test
    fun `Morale · a runner gets out beside a wall and never through one`() {
        for (gap in listOf(0.05, 0.2, 0.34, 0.5)) for (wallFirst in listOf(false, true)) {
            // The wall stands behind the way out, or between him and it, and there is no way round.
            val exit = Vec2(50.0, 5.0)
            val world = field(exit)
            val wall = Shape.Box(0.0, if (wallFirst) 5.0 + gap else 5.0 - gap - 1.0, 100.0, 1.0)
            world.addCover(CoverKind.BRICK_WALL, wall)
            world.soldier.pos = Vec2(50.0, 90.0)
            val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 20.0)).single()
            tick(on = world)
            Morale.of(world)[world.squadOf(man)]!!.morale = 10.0
            var last = world.foe(man)!!.pos
            var out = false
            repeat(600) {
                world.foe(man)?.let { last = it.pos }
                tick(on = world)
                out = out || Escaped(man) in world.events
            }
            assertEquals(!wallFirst, out, "The wall is $gap m from it, before it: $wallFirst, he was at $last")
            if (out) assertNull(crossing(last, exit, wall))
        }
    }

    @Test
    fun `Morale · a freed person finds his way among walls`() {
        val lost = mutableListOf<String>()
        var walked = 0
        for (seed in 1L..150L) {
            val world = field()
            val rng = Rng(seed)
            repeat(25) {
                world.addCover(CoverKind.BRICK_WALL, Shape.Box(rng.between(38.0, 60.0), rng.between(32.0, 56.0), rng.between(0.3, 5.0), rng.between(0.3, 5.0)))
            }
            val (from, shelter) = List(2) { Vec2(rng.between(40.0, 62.0), rng.between(34.0, 58.0)) }
            fun free(at: Vec2) = world.cover.none { at in (it.shape as Shape.Box).let { box -> Shape.Box(box.x - 0.36, box.y - 0.36, box.w + 0.72, box.h + 0.72) } }
            if (!free(from) || !free(shelter) || findPath(gridOf(world), from, shelter) == null) continue
            walked++
            world.civilians += Civilian(500, from)
            free(world, 500, shelter)
            val arrived = (1..900).any {
                tick(on = world)
                Sheltered(500) in world.events
            }
            if (!arrived) lost += "seed $seed from $from to $shelter stands at ${world.civilians[0].pos}"
            else if (world.cover.any { crossing(world.civilians[0].pos, shelter, it.shape) != null }) lost += "seed $seed arrives through a wall"
        }
        assertEquals(emptyList(), lost)
    }

    @Test
    fun `Morale · the bot does not forget a man who is hidden on the way to him`() {
        // He sees him through a slit that is too narrow to walk through.
        val man = prisoner(Vec2(50.0, 40.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(42.0, 45.0, 7.8, 0.5))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(50.2, 45.0, 7.8, 0.5))
        tick()
        assertEquals(true, man in world.visible)
        val pilot = tyingPilot { Input() }
        repeat(900) { if (world.foe(man) != null) tick(pilot(world)) }
        assertNull(world.foe(man), "The soldier stands at ${world.soldier.pos}")
    }

    @Test
    fun `Morale · the bot passes over a man he cannot reach and goes almost twenty metres`() {
        val fenced = prisoner(Vec2(50.0, 40.0))
        for (side in listOf(Shape.Box(46.0, 36.0, 8.0, 0.8), Shape.Box(46.0, 43.2, 8.0, 0.8), Shape.Box(46.0, 36.0, 0.8, 8.0), Shape.Box(53.2, 36.0, 0.8, 8.0))) {
            world.addCover(CoverKind.SANDBAG_WALL, side)
        }
        val other = prisoner(Vec2(69.8, 50.0))
        tick()
        val pilot = tyingPilot { Input() }
        repeat(400) { if (world.foe(other) != null) tick(pilot(world)) }
        assertNull(world.foe(other))
        assertEquals(true, world.foe(fenced) != null)
    }

    @Test
    fun `Morale · a freed person does not creep along a wall that shuts his way`() {
        val person = Civilian(500, Vec2(20.0, 20.0))
        world.civilians += person
        free(world, 500, Vec2(28.0, 60.0))
        repeat(5) { tick() }
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 25.0, 75.0, 1.0))
        var slow = 0
        repeat(900) {
            val from = person.pos
            tick()
            if (500L in morale.freed && distance(from, person.pos) < 0.05) slow++
        }
        assertEquals(true, slow <= 60, "He hardly moves for $slow ticks")
    }

    @Test
    fun `Morale · a freed person with a new shelter on the way turns at once and arrives there only`() {
        world.civilians += Civilian(500, Vec2(20.0, 20.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 25.0, 10.0, 1.0))
        free(world, 500, Vec2(20.0, 40.0))
        repeat(30) { tick() }
        val from = world.civilians[0].pos
        free(world, 500, Vec2(20.0, 5.0))
        tick()
        assertEquals(true, world.civilians[0].pos.y < from.y)
        val arrived = (1..300).count {
            tick()
            Sheltered(500) in world.events
        }
        assertEquals(1, arrived)
        assertEquals(true, distance(world.civilians[0].pos, Vec2(20.0, 5.0)) <= 1.0)
    }

    @Test
    fun `Morale · a man who gives up during his warning fires no shot and can fire again once armed`() {
        for (delay in 0..16 step 4) with(AdverseTest()) {
            world.soldier.stance = Stance.STAND
            val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 38.0)).single()
            world.alarm(man)
            var waited = 0
            do tick() while (world.events.none { it is Tell && it.who == man } && waited++ < 600)
            repeat(delay) { tick() }
            morale[world.squadOf(man)]!!.morale = 10.0
            tick()
            val acts = mutableListOf<Event>()
            repeat(120) {
                tick()
                acts += world.events.filter { it is Acted && it.who == man || it is Event.Shot && it.who == man }
            }
            assertEquals(true, world.foe(man)!!.surrendered, "$delay")
            assertEquals(emptyList(), acts, "$delay")

            morale[world.squadOf(man)]!!.morale = 100.0
            val near = world.soldier.pos
            world.soldier.pos = Vec2(50.0, 95.0)
            repeat(1210) { tick() }
            world.soldier.pos = near
            world.alarm(man)
            assertEquals(true, (1..600).any {
                tick()
                world.events.any { it is Event.Shot && it.who == man }
            }, "$delay")
        }
    }

    @Test
    fun `Morale · men shot from beyond earshot do not recover under fire`() {
        val world = Scenario("range", Size(100.0, 200.0), soldier = Vec2(50.0, 130.0)).world(7)
        // They look north. His rifle reaches 200 metres and is heard for less.
        val men = world.bringIn(*Array(4) { FoeKind.BHAARI to Vec2(48.0 + it, 20.0) })
        world.soldier[Slot.LONG0] = world.newGun(Weapon.DMR)
        world.soldier[Slot.SIDE] = null
        tick(on = world)
        morale(world, 1).morale = 60.0
        var hits = 0
        var kills = 0
        var before = 60.0
        val gains = mutableListOf<Double>()
        repeat(300) {
            tick(Input(tap = men[0]), on = world)
            hits += world.events.count { it is Event.Hit && it.target in men }
            kills += world.events.count { it is Event.Kill }
            val now = morale(world, 1).morale
            if (hits > 0 && now > before) gains += now - before
            before = now
        }
        assertEquals(true, hits > 1, "He hits them")
        assertEquals(0.0, gains.sum(), 1e-9, "Won back during $hits hits and $kills kills")
    }

    private fun morale(world: World, squad: Long) = Morale.of(world)[squad]!!
}

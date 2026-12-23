package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import kotlin.math.PI
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A man who is badly hurt gets away from the soldier. */
class FallBackTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** The soldier has a blade in his hand, so he hurts nobody. A man faces him 20 m away, with a rock beside him and more behind him. */
    private fun fight(kind: FoeKind = FoeKind.BANDOOKCHI, rocks: List<Double> = listOf(28.0, 24.5, 20.0, 14.0)) = field().also {
        it.soldier.hand = Slot.KHUKRI
        it.soldier.hp = 1e9
        for (y in rocks) it.piece(CoverKind.ROCK, 49.0, y, 51.0, y + 1.0)
        it.man(50.0, 27.0, kind).heading = PI
    }

    private fun World.run(ticks: Int, rules: Rules = this@FallBackTest.rules, each: World.() -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each()
    }

    /** How much farther from the soldier he ends after he is hurt this much. */
    private fun World.goesBack(foe: Foe, hp: Double): Double {
        run(90)
        val before = distance(foe.pos, place)
        foe.hp = hp
        run(200)
        return distance(foe.pos, place) - before
    }

    @Test
    fun `Flank · a hurt man retreats to farther cover`() {
        fun metres(hp: Double, kind: FoeKind = FoeKind.BANDOOKCHI) = fight(kind).let { it.goesBack(it.foes[0], hp) }
        assertTrue(metres(34.0) in 6.0..9.0, "He takes the nearest rock that is far enough: ${metres(34.0)}")
        assertTrue(metres(36.0) < 1.0)
        assertTrue(metres(35.0) < 1.0, "Below, not at")
        assertTrue(metres(31.0, FoeKind.DHAAVA) >= 6.0, "Of 90, what counts is his own kind")
        assertTrue(metres(1.0, FoeKind.BHAARI) < 1.0, "He never takes cover")
    }

    @Test
    fun `Flank · a hurt man stays down, and where he is when no cover lies farther back`() {
        val world = fight()
        val man = world.foes[0]
        world.goesBack(man, 34.0)
        val there = man.pos
        assertEquals(there, fighterOf(world, man).spot?.at, "The fight knows his new cover")
        world.run(100) {
            assertEquals(there to Stance.CROUCH, man.pos to man.stance)
            assertEquals(Pose.KNEEL, mindOf(this, man).pose)
        }

        val near = fight(rocks = listOf(28.0, 24.5))
        assertTrue(near.goesBack(near.foes[0], 34.0) < 1.0)
        near.run(100) { assertEquals(Stance.CROUCH, foes[0].stance) }
    }

    @Test
    fun `Flank · a hurt man does not run round`() {
        val runner = fight(FoeKind.DHAAVA)
        runner.run(60)
        assertEquals(1, Pressure.of(runner).flanks.size)
        runner.foes[0].hp = 10.0
        runner.run(1)
        assertEquals(0, Pressure.of(runner).flanks.size)
    }

    @Test
    fun `Flank · a hurt man who runs for an exit or gives up is left alone`() {
        for (way in listOf<World.(Foe) -> Unit>({ mindOf(this, it).out = true }, { it.surrendered = true }, { Senses.of(this)[it].far = true })) {
            val world = fight()
            val man = world.foes[0]
            world.run(90)
            man.hp = 34.0
            world.run(5)
            assertEquals(1, Pressure.of(world).hurt.size)
            world.way(man)
            world.run(1)
            assertEquals(0, Pressure.of(world).hurt.size)
        }
    }

    @Test
    fun `Flank · a hurt man fights back when the soldier comes round his cover`() {
        val world = fight()
        val man = world.foes[0]
        world.goesBack(man, 34.0)
        world.soldier.pos = Vec2(65.0, 14.0)
        // He hears one shot from there.
        val noisy = rules.with(Stage.FIRE) { if (it.tick == 291L) it.events += Event.Noise(0, it.soldier.pos, 60.0) }
        var shots = 0
        repeat(400) {
            noisy.step(world, Input(holdFire = true))
            shots += world.events.count { it is Event.Shot && it.who == man.id }
        }
        assertTrue(shots > 0)
        assertEquals(34.0, man.hp, "He has no quiet to dress his wounds")
    }

    @Test
    fun `Flank · a hurt man with a grenade throws nothing, and a hurt rifleman does not push`() {
        val world = field().also {
            it.soldier.hp = 1e9
            it.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
            it.man(50.0, 30.0, FoeKind.GOLABAAZ).heading = PI
            for (x in listOf(47.0, 53.0)) it.man(x, 28.0).heading = PI
        }
        repeat(400) {
            if (it == 90) for (foe in world.foes) foe.hp = 20.0
            rules.step(world, Input(aad = it >= 60, holdFire = true))
        }
        assertEquals(null, Pressure.of(world).lastTry)
        assertEquals(null, Pressure.of(world).lastPush)
    }

    /** A hurt man is down behind his rock. The soldier cannot see him. */
    private fun down(kind: FoeKind = FoeKind.BANDOOKCHI, hp: Double = 30.0) = fight(kind).also {
        it.run(90)
        it.foes[0].hp = hp
        repeat(300) { _ -> if (Pressure.of(it).hurt[it.foes[0].id]?.goal != null || it.tick < 100) it.run(1) }
        assertEquals(0, Pressure.of(it).hurt.getValue(it.foes[0].id).quiet, "He has just arrived")
    }

    @Test
    fun `Flank · healing needs eight quiet seconds`() {
        val world = down()
        val man = world.foes[0]
        val began = mutableListOf<Long>()
        val start = world.tick - 1
        world.run(239) { assertEquals(30.0, man.hp, "Tick $tick") }
        val health = mutableListOf<Double>()
        world.run(180) {
            health += man.hp
            if (events.any { it == PatchesUp(man.id) }) began += tick - 1
        }
        assertEquals(listOf(start + 240), began, "One event, when he begins")
        assertEquals(listOf(31.0, 31.0, 32.0, 36.0), listOf(0, 5, 6, 30).map { health[it] }, "Five a second")
        assertEquals(60.0, health.last(), "Up to 60 percent")
        assertEquals(60.0, health[29 * 6])
        assertEquals(0, Pressure.of(world).hurt.size, "He is in the fight again")

        val rusher = down(FoeKind.DHAAVA, 25.5)
        rusher.run(600)
        assertEquals(54.0, rusher.foes[0].hp, "60 percent of his own 90")

        val well = fight()
        well.run(90)
        well.foes[0].hp = 40.0
        well.run(600)
        assertEquals(40.0, well.foes[0].hp, "Who did not fall back does not heal")
    }

    @Test
    fun `Flank · a hit of all the health he has kills him, also in the tick in which he heals`() {
        val began = down().also { it.runUntilHeals() }
        // His vest does not help in a fall. One point comes in every six ticks, so one of these is such a tick.
        repeat(6) {
            val twin = began.copy()
            val man = twin.foes[0]
            val health = man.hp
            twin.run(1, Rules.BASE.with(Stage.FIRE) { applyHit(it, Hit(man.id, health, Cause.FALL, man.pos, by = null)) }.withPressure())
            assertEquals(0.0, man.hp, "Tick ${twin.tick}")
            began.run(1)
        }
        assertTrue(began.foes[0].hp > 30.0, "He does heal")
    }

    private fun World.runUntilHeals() {
        repeat(600) { if (events.none { it is PatchesUp }) run(1) }
        assertTrue(events.any { it is PatchesUp })
    }

    @Test
    fun `Flank · a man falls back to heal only once`() {
        val world = down()
        val man = world.foes[0]
        world.run(430)
        assertEquals(60.0, man.hp)
        man.hp = 30.0
        world.run(600) { assertEquals(emptyMap(), Pressure.of(this).hurt, "Tick $tick") }
        assertEquals(30.0, man.hp, "He fights on")
    }

    @Test
    fun `Flank · a fight against a soldier who ducks after every hit ends`() {
        for (seed in 1L..20L) {
            val world = field(seed = seed)
            world.soldier.hp = 1e9
            world.piece(CoverKind.SANDBAG_WALL, 45.0, 48.8, 55.0, 49.4)
            for (x in listOf(40.0, 48.0, 56.0)) for (y in listOf(1.0, 9.0)) world.piece(CoverKind.ROCK, x, y, x + 2, y + 1)
            val man = world.man(50.0, 11.0).also { it.heading = PI }
            // One magazine is not always enough for a man who hides so well.
            world.soldier.ammo.add(Calibre.MM556, 60)
            var ducks = 0
            while (man.hp > 0 && world.tick < 150 * 30) {
                rules.step(world, Input(aad = ducks-- > 0))
                if (world.events.any { it is Event.Hit && it.target == man.id }) ducks = 300
            }
            assertTrue(!man.hostile, "Seed $seed: he still fights with ${man.hp}")
        }
    }

    @Test
    fun `Flank · a hit or a near round starts the eight seconds again`() {
        val hit = rules.with(Stage.FIRE) { world ->
            val man = world.foes[0]
            if (world.tick == 500L) world.events += Event.Hit(null, man.id, man.pos, 0.0, Cause.BLAST, man.pos, null, null, false)
        }
        val round = rules.with(Stage.FIRE) { world ->
            val past = world.foes[0].pos + Vec2(1.0, 0.0)
            if (world.tick == 500L) {
                world.events += Event.Shot(0, Weapon.INSAS, past + Vec2(0.0, 20.0), past - Vec2(0.0, 5.0), 0)
                world.events += Event.Impact(past - Vec2(0.0, 5.0), null)
            }
        }
        for ((name, disturbed) in listOf("hit" to hit, "round" to round)) {
            val world = down()
            while (world.tick < 500) {
                // Nothing heals him before.
                Pressure.of(world).hurt[world.foes[0].id] = Hurt(goal = null, quiet = 100)
                disturbed.step(world, Input(holdFire = true))
            }
            world.foes[0].hp = 30.0
            // Without the hit or the round he would get his first point now.
            Pressure.of(world).hurt[world.foes[0].id] = Hurt(goal = null, quiet = 239)
            repeat(240) { disturbed.step(world, Input(holdFire = true)) }
            assertEquals(30.0, world.foes[0].hp, name)
            disturbed.step(world, Input(holdFire = true))
            assertEquals(31.0, world.foes[0].hp, name)
        }
    }

    @Test
    fun `Flank · a soldier who sways does not keep a hurt man idle`() {
        // In these maps, out of 500, the edge of a rock shows the man for a moment at each turn of the soldier.
        for (seed in listOf(33L, 97L, 161L, 276L, 291L)) {
            val random = Random(seed)
            val world = field(seed = seed).also {
                it.soldier.hand = Slot.KHUKRI
                it.soldier.hp = 1e9
            }
            repeat(16) {
                val at = Vec2(random.nextDouble(35.0, 65.0), random.nextDouble(4.0, 40.0))
                if (distance(at, Vec2(50.0, 33.0)) > 2.5) world.piece(CoverKind.ROCK, at.x - 1, at.y - 0.5, at.x + 1, at.y + 0.5)
            }
            val man = world.man(50.0, 33.0, FoeKind.BANDOOKCHI).also { it.heading = PI }
            world.run(90)
            man.hp = 30.0
            var last = world.tick
            repeat(1800) {
                val before = man.hp
                // 2.4 m to one side and back.
                rules.step(world, Input(mx = if (it / 18 % 2 == 0) 1.0 else -1.0, holdFire = true))
                if (man.hp > before || world.events.any { event -> event is Event.Shot && event.who == man.id }) last = world.tick
                assertTrue(world.tick - last < 600, "Seed $seed, tick ${world.tick}: 20 seconds without a shot or a bandage")
            }
        }
    }

    @Test
    fun `Flank · while the soldier can see him he neither heals nor counts, and then goes on`() {
        val world = down()
        val man = world.foes[0]
        world.run(200)
        val quiet = Pressure.of(world).hurt.getValue(man.id).quiet
        assertEquals(200, quiet)
        // He is moved away from his rock for a moment.
        val behind = man.pos
        man.pos = Vec2(60.0, behind.y)
        world.run(5)
        assertEquals(quiet, Pressure.of(world).hurt.getValue(man.id).quiet)
        man.pos = behind
        var began = 0
        world.run(100) {
            began += events.count { it is PatchesUp }
            if (tick % 50 == 0L) man.pos = Vec2(60.0, behind.y) else man.pos = behind
        }
        assertEquals(1, began, "One event")
        assertTrue(man.hp in 38.0..41.0, "About 58 ticks of healing: ${man.hp}")
        // His count stands still at the very tick that brings a point.
        Pressure.of(world).hurt[man.id] = Hurt(goal = null, quiet = 246)
        man.pos = Vec2(60.0, behind.y)
        val before = man.hp
        world.run(5) { assertEquals(before, man.hp) }
    }

    @Test
    fun `Flank · a hurt man whose new place is taken stays where he is`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(5)
        val goal = checkNotNull(Pressure.of(world).hurt.getValue(man.id).goal)
        world.piece(CoverKind.BOULDER, goal.x - 1, goal.y - 1, goal.x + 1, goal.y + 0.4)
        world.run(2)
        assertEquals(null, Pressure.of(world).hurt.getValue(man.id).goal)
    }

    private fun World.hurt(foe: Foe) = Pressure.of(this).hurt[foe.id]

    @Test
    fun `Flank · a third of his own health counts, not of a hundred`() {
        val world = fight(FoeKind.DHAAVA)
        val man = world.foes[0]
        world.run(60)
        man.hp = 33.0
        world.run(1)
        assertNull(world.hurt(man), "31.5 of 90 is the limit")
        man.hp = 31.0
        world.run(1)
        assertNotNull(world.hurt(man))
    }

    @Test
    fun `Flank · he falls back from where he saw the soldier, not from where he is`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        world.soldier.pos = Vec2(50.0, 5.0)
        man.hp = 30.0
        world.run(1)
        assertTrue(assertNotNull(assertNotNull(world.hurt(man)).goal).y < 22.0, "North, away from the place he remembers")
    }

    @Test
    fun `Flank · on his way back he runs at his own speed, no faster, and does not fire`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        var before = man.pos
        var fastest = 0.0
        var way = 0
        world.run(200) {
            if (hurt(man)?.goal != null) { way++; assertTrue(events.none { it is Event.Shot && it.who == man.id }) }
            fastest = maxOf(fastest, distance(before, man.pos))
            before = man.pos
        }
        assertTrue(way > 20)
        assertEquals(man.kind.speed / 30, fastest, 1e-9)
    }

    @Test
    fun `Flank · when his way is closed he goes down where he is`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(3)
        val goal = assertNotNull(world.hurt(man)?.goal)
        for (side in listOf(-3.0, 2.4)) {
            world.piece(CoverKind.SANDBAG_WALL, goal.x - 3.0, goal.y + side, goal.x + 3.0, goal.y + side + 0.6)
            world.piece(CoverKind.SANDBAG_WALL, goal.x + side, goal.y - 3.0, goal.x + side + 0.6, goal.y + 3.0)
        }
        world.run(120)
        assertNull(assertNotNull(world.hurt(man)).goal)
    }

    @Test
    fun `Flank · he does not set off for cover that nobody can reach`() {
        val world = fight(rocks = listOf(28.0, 18.0))
        val man = world.foes[0]
        for (side in listOf(-3.0, 2.4)) {
            world.piece(CoverKind.SANDBAG_WALL, 46.0, 18.5 + side, 54.6, 19.1 + side)
            world.piece(CoverKind.SANDBAG_WALL, if (side < 0) 46.0 else 54.0, 15.5, if (side < 0) 46.6 else 54.6, 21.5)
        }
        world.run(90)
        man.hp = 30.0
        world.run(200) { hurt(man)?.goal?.let { assertTrue(it.y !in 15.5..21.0, "Tick $tick: he wants to go to $it") } }
        assertNotNull(world.hurt(man))
    }

    @Test
    fun `Flank · he does not heal while he runs`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(2)
        val hurt = assertNotNull(world.hurt(man))
        assertNotNull(hurt.goal)
        Pressure.of(world).hurt[man.id] = hurt.copy(quiet = 260)
        world.run(12) { if (hurt(man)?.goal != null) assertEquals(30.0, man.hp) }
    }

    @Test
    fun `Flank · somebody else's wound does not disturb him`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(300)
        Pressure.of(world).hurt[man.id] = Hurt(null, 0)
        man.hp = 30.0
        val other = rules.with(Stage.FIRE) { if (it.tick % 60 == 0L) it.events += Event.Hit(null, 99, it.soldier.pos, 1.0, Cause.BLAST, it.soldier.pos, null, null, false) }
        world.run(300, other)
        assertTrue(man.hp > 30.0)
    }

    @Test
    fun `Flank · a hit on the way does not stop him in the open`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(3)
        val goal = assertNotNull(world.hurt(man)?.goal)
        val hit = rules.with(Stage.FIRE) { it.events += Event.Hit(null, man.id, man.pos, 0.0, Cause.BLAST, man.pos, null, null, false) }
        world.run(1, hit)
        assertEquals(goal, world.hurt(man)?.goal)
        world.run(200)
        assertTrue(distance(man.pos, goal) < 0.1)
    }

    @Test
    fun `Flank · a retreat that was broken off before he healed does not count as his one time`() {
        val world = fight()
        val man = world.foes[0]
        world.run(90)
        man.hp = 30.0
        world.run(5)
        assertEquals(setOf(man.id), Pressure.of(world).hurt.keys.toSet())
        // The soldier is far away for a moment, so the man takes no part.
        val here = world.soldier.pos
        Senses.of(world)[man].far = true
        world.soldier.pos = Vec2(50.0, 99.0)
        world.run(1)
        assertEquals(0, Pressure.of(world).hurt.size)
        Senses.of(world)[man].far = false
        world.soldier.pos = here
        var again = false
        world.run(300) { again = again || man.id in Pressure.of(this).hurt }
        assertTrue(again, "He has not healed yet, so he falls back again")
    }
}

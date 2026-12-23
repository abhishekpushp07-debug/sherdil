package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.fighterOf
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The men come out of one gate, so many metres apart, towards a soldier behind sandbags. Low walls stand all over the yard. */
internal fun gate(seed: Long, gap: Double, vararg kinds: FoeKind): Scenario {
    val rng = Rng(seed)
    val walls = buildList {
        for (row in listOf(34, 46, 52, 58, 64, 70)) for (column in 0..11) {
            val x = 32.0 + column * 6.0 + rng.between(-1.0, 1.0)
            add(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(x, row + rng.between(-1.0, 1.0), 2.0, 0.6)))
        }
    }
    val men = kinds.mapIndexed { index, kind -> ScenarioFoe(index + 1L, kind, Vec2(65.0 + index % 3 * gap, 42.5 - index / 3 * gap)) }
    return Scenario(
        "gate", Size(140.0, 140.0), soldier = Vec2(68.0, 82.0), cover = walls, foes = men,
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id })))),
    )
}

/** They look south, where the soldier is. */
internal fun Scenario.facing(seed: Long) = world(seed).also { world -> world.foes.forEach { it.heading = PI } }

/** The squad of the scene in which N026 breaks a squad: eight men, and one low wall between them and the soldier. */
internal fun oneWall(): Scenario {
    val men = listOf(50 to 30, 44 to 30, 56 to 30, 38 to 30, 62 to 30, 68 to 30, 53 to 42, 50 to 20).mapIndexed { index, (x, y) ->
        ScenarioFoe(index + 1L, if (index == 0) FoeKind.SARDAR else FoeKind.BANDOOKCHI, Vec2(x.toDouble(), y.toDouble()))
    }
    return Scenario(
        "one wall", Size(100.0, 100.0), soldier = Vec2(50.0, 60.0),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(46.0, 58.6, 8.0, 0.6))), foes = men,
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id })))),
    )
}

class SpacingTest {
    private fun gaps(world: World): Map<Long, Double> {
        val men = world.foes.filter { it.hostile }
        return men.associate { man -> man.id to men.filter { it !== man }.minOf { distance(it.pos, man.pos) } }
    }

    private fun spot(world: World, foe: Long) = fighterOf(world, world.foe(foe)!!).spot
    private val six = Array(6) { FoeKind.BANDOOKCHI }

    @Test
    fun `Squad · spacing stays between four and eight`() {
        // They come out of the gate two and a half metres apart, and have five seconds of the fight to spread out.
        val samples = eachSeed(1L..20L) { seed ->
            val world = gate(seed, 2.5, *six).facing(seed)
            repeat(300) { if (Squads.of(world).all.single().state != Mood.ENGAGED) play(world, 1) }
            play(world, 150)
            buildList {
                repeat(20) {
                    play(world, 30)
                    addAll(gaps(world).values)
                }
            }
        }.flatten()
        val good = samples.count { it in 4.0..8.0 }
        println("spacing: $good of ${samples.size} samples between 4 and 8 m, least ${samples.min()}, most ${samples.max()}")
        assertEquals(2_400, samples.size)
        assertTrue(good >= 0.9 * samples.size)
        assertTrue(samples.min() >= 2.0)
    }

    @Test
    fun `Squad · nobody walks through a mate at the end of a wall`() {
        // The soldier ducks behind the only wall, so everyone who looks for him comes round one of its two ends.
        val least = eachSeed(1L..24L) { seed ->
            val world = oneWall().facing(seed)
            var least = Double.MAX_VALUE
            repeat(900) {
                play(world, 1, input = Input(holdFire = true, aad = world.tick > 40))
                least = minOf(least, gaps(world).values.min())
            }
            least
        }
        println("one wall: least distance ${least.min()} m")
        // Two bodies touch at 0.7 m. One who passes a man who waits for him comes closer than two metres.
        assertTrue(least.min() >= 1.5)
    }

    @Test
    fun `Squad · a man alone and a man without other cover keep the place they chose`() {
        // One man has nobody to keep away from.
        val alone = gate(1, 2.5, FoeKind.BANDOOKCHI).facing(1)
        val free = gate(1, 2.5, FoeKind.BANDOOKCHI).copy(setups = emptyList()).facing(1)
        for (world in listOf(alone, free)) play(world, 300)
        assertEquals(free.foe(1)!!.pos, alone.foe(1)!!.pos)
        assertEquals(null, Squads.of(alone).all.single().members.single().sent)

        // The only cover near them has room for two, less than four metres apart. Nobody is sent away from it.
        val scene = gate(1, 2.5, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)
        val world = scene.copy(cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(65.0, 48.0, 3.0, 0.6)))).facing(1)
        play(world, 400)
        val places = listOf(1L, 2L).map { spot(world, it) }
        assertTrue(places.any { it != null })
        play(world, 200)
        assertEquals(places, listOf(1L, 2L).map { spot(world, it) })
    }

    /** Who gets an order when the squads look once more at this world, after this change. */
    private fun sent(world: World, change: (World) -> Unit = {}): Map<Long, Spot> {
        val copy = world.copy().also(change)
        val before = copy.foes.associate { it.id to spot(copy, it.id) }
        Squads.of(copy).spread(copy)
        return copy.foes.mapNotNull { man -> spot(copy, man.id)?.takeIf { it != before[man.id] }?.let { man.id to it } }.toMap()
    }

    @Test
    fun `Squad · a man is not sent again to the place he left`() {
        var checked = 0
        for (seed in 1L..5L) {
            val world = gate(seed, 2.5, *six).facing(seed)
            repeat(200) {
                play(world, 1)
                val orders = sent(world)
                val (who, place) = orders.entries.singleOrNull() ?: return@repeat
                fun member(world: World) = Squads.of(world).all.single().members.single { it.id == who }
                val from = world.foe(who)!!.pos
                assertTrue(world.foes.none { it.id != who && (0..20).any { step -> distance(between(from, place.at, step / 20.0), it.pos) < 1.95 } }, "His way leads past a mate")
                // He was there and dropped it. He gets another place, or none.
                assertNotEquals(place, sent(world) { member(it).sent = place }[who])
                // A man who throws or goes round has his own way, and a flanker may be far from everybody.
                assertEquals(emptyMap(), sent(world) { fighterOf(it, it.foe(who)!!).busy = true }.filterKeys { it == who })
                checked++
            }
        }
        assertTrue(checked >= 10, "Only $checked orders")
    }

    @Test
    fun `Squad · of the places at the right distance he takes one that stops a bullet`() {
        val orders = (1L..10L).flatMap { seed ->
            val scene = gate(seed, 2.5, *six)
            // Every second piece is a pile of logs, and a rifle shoots through it. The numbers make all six look in the same tick.
            val cover = scene.cover.mapIndexed { index, piece -> if (index % 2 == 0) ScenarioCover(CoverKind.LOG_PILE, piece.shape) else piece }
            val men = scene.foes.map { it.copy(id = it.id * 15) }
            val world = scene.copy(cover = cover, foes = men, setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id }))))).facing(seed)
            buildList {
                repeat(300) {
                    play(world, 1)
                    val orders = sent(world).values
                    assertTrue(orders.size <= 1, "One man in a tick, or the search for cover takes too long")
                    orders.mapTo(this) { spot -> world.cover.first { it.id == spot.cover }.kind }
                }
            }
        }
        val solid = orders.count { it == CoverKind.SANDBAG_WALL }
        assertTrue(orders.size >= 20 && solid > 0.5 * orders.size, "$solid of ${orders.size}")
    }

    /** Makes man 1 look at his distance now, as a man with this job. Where he is sent, or null. */
    private fun sentAs(world: World, job: SquadRole, change: (World) -> Unit): Spot? = sent(world) {
        change(it)
        fighterOf(it, it.foe(1)!!).spot = null
        Squads.of(it).all.single().members[0].job = job
    }[1L]

    @Test
    fun `Squad · nobody leaves his place only because the others are far away`() {
        val world = gate(1, 2.5, *six).facing(1)
        // On this tick it is man 1's turn to look.
        play(world, 404)
        fun sentFrom(metres: Double, job: SquadRole) = sentAs(world, job) { far ->
            val others = far.foes.drop(1).map { it.pos }
            far.foe(1)!!.pos = Vec2(others.minOf { it.x } - metres, others.minOf { it.y })
        }
        assertNull(sentFrom(9.0, SquadRole.LINE))
        assertNull(sentFrom(14.0, SquadRole.LINE))
        // Too near to a mate he is sent.
        assertNotNull(sentFrom(2.0, SquadRole.LINE))
    }

    @Test
    fun `Squad · whoever has to go stays within eight metres unless he is a flanker or a leader`() {
        // Six metres from his mate there is a pile of logs, which a rifle shoots through, and twelve metres from him there are sandbags.
        val logs = ScenarioCover(CoverKind.LOG_PILE, Shape.Box(65.0, 46.0, 2.0, 0.6))
        val bags = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(71.0, 46.0, 2.0, 0.6))
        val world = gate(1, 2.5, *Array(2) { FoeKind.BANDOOKCHI }).copy(soldier = Vec2(68.0, 55.0), cover = listOf(logs, bags)).facing(1)
        play(world, 44)
        fun kind(job: SquadRole) = sentAs(world, job) {
            it.foe(1)!!.pos = Vec2(61.5, 42.0)
            it.foe(2)!!.pos = Vec2(60.0, 42.0)
            fighterOf(it, it.foe(2)!!).spot = null
        }?.let { spot -> world.cover.first { it.id == spot.cover }.kind }
        assertEquals(CoverKind.LOG_PILE, kind(SquadRole.LINE))
        assertEquals(CoverKind.SANDBAG_WALL, kind(SquadRole.FLANK))
        assertEquals(CoverKind.SANDBAG_WALL, kind(SquadRole.COMMAND))
    }

    @Test
    fun `Squad · a man under fire waits a second at most`() {
        val world = gate(1, 2.5, *six).facing(1)
        var most = 0
        repeat(600) {
            play(world, 1)
            for (member in Squads.of(world).all.single().members) {
                if (foughtPlace(world, world.foe(member.id)!!) != null) most = maxOf(most, member.waited)
            }
        }
        assertEquals(30, most)
    }

    @Test
    fun `Squad · nobody waits for a mate who fell on the way`() {
        // Man 2 walks straight behind man 1. Then man 1 falls.
        fun file(): World = Scenario(
            "file", Size(200.0, 200.0), soldier = Vec2(20.0, 20.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 50.0, 199.0, 1.0))), foes = listOf(man(1, 100.0, 77.5), man(2, 100.0, 80.0)),
            setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))),
        ).world(1)
        val shot = real.with(Stage.FIRE) { if (it.tick == 5L) it.events += Event.Noise(it.soldier.id, Vec2(100.0, 60.0), 60.0) }
        val world = file()
        var waited = 0
        repeat(90) {
            play(world, 1, shot)
            if (Squads.of(world).all.single().members[1].waited > 0) waited++
        }
        assertTrue(waited in 10..60, "He waited $waited ticks")
        assertTrue(distance(world.foe(1)!!.pos, world.foe(2)!!.pos) >= 3.9)

        world.foe(1)!!.hp = 0.0
        val before = world.foe(2)!!.pos
        play(world, 90, shot)
        assertEquals(0, Squads.of(world).all.single().members[1].waited)
        assertTrue(distance(before, world.foe(2)!!.pos) > 5.0)
    }
}

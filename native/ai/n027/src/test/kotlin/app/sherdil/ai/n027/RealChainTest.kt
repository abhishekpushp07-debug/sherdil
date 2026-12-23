package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Contact
import app.sherdil.ai.squads.Mood
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fighter
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The whole game as it is played, with no stand-ins: `Rules.BASE.withDirector()`. */
class RealChainTest {
    private val west = Vec2(40.0, 150.0)
    private val east = Vec2(260.0, 150.0)

    /** Four walls round a place, so nobody sees in or out. */
    private fun hut(at: Vec2) = listOf(
        Shape.Box(at.x - 7, at.y - 7, 14.0, 0.5), Shape.Box(at.x - 7, at.y + 6.5, 14.0, 0.5),
        Shape.Box(at.x - 7, at.y - 6.5, 0.5, 13.0), Shape.Box(at.x + 6.5, at.y - 6.5, 0.5, 13.0),
    )

    private val kinds = listOf(FoeKind.BANDOOKCHI, FoeKind.PEHREDAR, FoeKind.DHAAVA, FoeKind.SARDAR)

    /** Men on beats in the middle, so each hut has some near and some far. There are fewer than 24 of them, so nobody waits for a place. */
    private fun camp(soldier: Vec2) = Scenario(
        "camp", Size(300.0, 300.0), soldier,
        cover = (hut(west) + hut(east) + List(8) { Shape.Box(80.0 + it * 18, 120.0 + it % 3 * 25, 6.0, 1.0) }).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        foes = List(16) {
            val at = Vec2(75.0 + it % 8 * 20, 100.0 + it / 8 * 85)
            ScenarioFoe(1L + it, kinds[it % 4], at, Routine.Patrol(listOf(at, Vec2(at.x + 6, at.y), Vec2(at.x + 6, at.y + 5))))
        },
    )

    /** What happens at fixed ticks in every run. The noises come from fixed places, wherever the soldier is. */
    private fun Rules.withPlot(second: Double = BLAST) = this
        .with(Stage.INPUT) { world ->
            if (world.tick == 240L) expectSquad(world, listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.BANDOOKCHI), Vec2(150.0, 40.0), listOf(Vec2(150.0, 1.0), Vec2(150.0, 299.0)), optional = false)
        }
        .with(Stage.FIRE) { world ->
            val noise = when (world.tick) {
                90L -> Vec2(200.0, 105.0) to 30.0
                900L -> Vec2(110.0, 180.0) to second
                else -> return@with
            }
            world.events += Event.Noise(world.soldier.id, noise.first, noise.second)
        }

    private val game = Rules.BASE.withDirector().withPlot()

    /** The same game in which nobody is ever far. It undoes the choice before anyone looks. */
    private fun allNear(second: Double = BLAST) = Rules.BASE.withDirector()
        .with(Stage.NOISE) { world -> for (foe in world.foes) Senses.of(world)[foe].far = false }
        .withPlot(second)
    private val allNear = allNear()

    private data class Knowledge(
        val aware: Double, val base: Double, val sees: Boolean, val lastSeen: Vec2?, val lastSeenTick: Long?, val heard: Heard?,
        val state: State, val squad: Long?, val mood: Mood?, val told: Contact?, val squadTold: Contact?,
    )

    private fun World.knowledge(foe: Foe): Knowledge {
        val sense = Senses.of(this)[foe]
        val squad = Squads.of(this)[foe]
        return Knowledge(
            sense.aware, sense.base, sense.seesNow, sense.lastSeen, sense.lastSeenTick, sense.heard, Minds.of(this)[foe].state,
            squad?.id, squad?.state, squad?.members?.find { it.id == foe.id }?.contact, squad?.lastKnown,
        )
    }

    private fun World.isFar(foe: Foe) = Senses.of(this)[foe].far

    /** Wide on purpose: any open line inside a foe's range counts, whichever way he looks. So does any noise of the soldier that reaches him. */
    private fun World.contact(plot: Boolean): Boolean {
        val sounds = events.mapNotNull {
            when (it) {
                is Event.Step -> if (it.who == soldier.id) it.at to it.radius else null
                is Event.Noise -> if (it.who == soldier.id) it.at to it.radius else null
                else -> null
            }
        }
        if (!plot && foes.any { foe -> sounds.any { (at, radius) -> distance(at, foe.pos) <= radius + 0.5 } }) return true
        return foes.any {
            it.hostile && distance(it.pos, soldier.pos) <= it.kind.sight + 1.0 &&
                (lineOfSight(this, it.pos, 1.6, soldier.pos, 1.6) || lineOfSight(this, soldier.pos, 1.6, it.pos, 1.6))
        }
    }

    /** Fails at the first difference before any contact. Answers with the ticks compared and how often one was near here and far there. */
    private fun compare(one: World, two: World, pilotOne: Pilot, pilotTwo: Pilot, ticks: Int, untilArrival: Boolean = false): Pair<Int, Int> {
        val men = one.foes.size
        var differs = 0
        repeat(ticks) { tick ->
            val plot = one.tick == 90L || one.tick == 900L
            game.step(one, pilotOne(one))
            game.step(two, pilotTwo(two))
            if (one.contact(plot) || two.contact(plot)) return tick to differs
            // Where a squad comes in depends on where the soldier is, because the entry must be out of his sight.
            if (untilArrival && (one.foes.size > men || two.foes.size > men)) return tick to differs
            assertEquals(one.foes.map { it.id }, two.foes.map { it.id }, "Tick $tick: the same men are there")
            for ((a, b) in one.foes.zip(two.foes)) {
                assertEquals(one.knowledge(a), two.knowledge(b), "Tick $tick, foe ${a.id}: he knows more in one run")
                val far = one.isFar(a) || two.isFar(b)
                if (one.isFar(a) != two.isFar(b)) differs++
                // A far man lags by a few ticks of walking. He never goes another way.
                assertTrue(distance(a.pos, b.pos) <= 0.6, "Tick $tick, foe ${a.id}: ${a.pos} and ${b.pos}")
                if (!far && a.pos == b.pos) assertEquals(a.heading, b.heading, 0.25, "Tick $tick, foe ${a.id} turns towards something")
            }
        }
        return ticks to differs
    }

    @Test
    fun `Real chain · nobody learns which hut the silent soldier is in`() {
        val one = camp(west).world(5)
        val two = camp(east).world(5)
        val rng = Rng(3)
        // One soldier also picks men he cannot see, which brings them near. They must not learn anything from it.
        val picks: Pilot = { world -> Input(holdFire = true, tap = if (rng.next() < 0.05) world.foes[rng.below(world.foes.size)].id else null) }
        val (ticks, differs) = compare(one, two, picks, { Input(holdFire = true) }, ticks = 1_800)
        assertEquals(1_800, ticks, "Nothing gave him away")
        assertEquals(19, one.foes.size, "The squad arrived in both runs")
        assertTrue(differs > 1_000, "Near in one run and far in the other only $differs times")
        assertTrue(one.foes.any { Senses.of(one)[it].heard != null }, "They did hear the noises that both runs share")
    }

    @Test
    fun `Real chain · nobody learns anything before the first sight or sound of a moving soldier`() {
        var compared = 0
        for (seed in 1L..12L) {
            val rng = Rng(seed)
            val places = List(2) { Vec2(rng.between(10.0, 290.0), if (it == 0) rng.between(5.0, 50.0) else rng.between(240.0, 295.0)) }
            val (one, two) = places.map { camp(it).world(seed) }
            fun creep(own: Long): Pilot {
                val walk = randomPilot(own)
                return { world -> walk(world).let { Input(mx = it.mx, my = it.my, stance = Stance.CROUCH, holdFire = true) } }
            }
            compared += compare(one, two, creep(seed + 100), creep(seed + 200), ticks = 600, untilArrival = true).first
        }
        assertTrue(compared > 600, "Only $compared ticks before a contact")
    }

    /** Everything that belongs to a man and not to the moment. */
    private data class Belongings(
        val hp: Double, val kind: FoeKind, val stance: Stance, val surrendered: Boolean, val knowledge: Knowledge,
        val job: Any?, val morale: Double?, val wear: List<Any?>,
    )

    private fun World.belongings(foe: Foe) = Belongings(
        foe.hp, foe.kind, foe.stance, foe.surrendered, knowledge(foe), Squads.of(this)[foe]?.members?.find { it.id == foe.id }?.job,
        Squads.of(this)[foe]?.let { Morale.of(this)[it.id]?.morale }, listOf(foe.vest, foe.helmet),
    )

    /** A man remembers the way to a shot he places exactly and goes round by it, so he must hear it where he should be. */
    @Test
    fun `Real chain · a man who was far for a while has lost nothing, after a shot and after a blast`() {
        for (second in listOf(SHOT, BLAST)) losesNothing(second)
    }

    private fun losesNothing(second: Double) {
        val world = camp(west).world(9)
        val hurt = { it: World -> if (it.tick == 30L) for (foe in it.foes) if (foe.id % 3 == 0L) foe.hp -= 35.0 }
        val full = camp(west).world(9)
        val played = Rules.BASE.withDirector().withPlot(second).with(Stage.DAMAGE) { hurt(it) }
        val always = allNear(second).with(Stage.DAMAGE) { hurt(it) }
        val rng = Rng(8)
        val wasFar = hashSetOf<Long>()
        var returns = 0
        repeat(1_800) { tick ->
            // The tap brings a hidden man near for one tick, at every phase of his slow steps.
            val input = Input(holdFire = true, tap = if (rng.next() < 0.2) world.foes[rng.below(world.foes.size)].id else null)
            played.step(world, input)
            always.step(full, input)
            for ((man, twin) in world.foes.zip(full.foes)) {
                if (world.isFar(man)) {
                    wasFar += man.id
                    continue
                }
                if (wasFar.remove(man.id)) returns++
                // The director sorts again at the end of the tick, so he may only just have come near. He gets his job in the next AI stage.
                val job = Squads.of(world)[man]?.members?.find { it.id == man.id }?.job
                assertEquals(full.belongings(twin).copy(job = null), world.belongings(man).copy(job = null), "Noise of $second m, tick $tick, foe ${man.id}")
                if (job != null) assertEquals(full.belongings(twin).job, job, "Tick $tick, foe ${man.id}")
            }
        }
        assertTrue(returns > 50, "Only $returns men came back")
    }

    @Test
    fun `Real chain · a man who was far for a while is exactly where he would be on his way`() {
        val world = camp(west).world(9)
        val full = camp(west).world(9)
        val rng = Rng(8)
        var checked = 0
        var before: Long? = null
        repeat(900) { tick ->
            // Two ticks near, so that a body which follows one tick later has followed.
            val tap = if (tick % 7 == 0) world.foes[rng.below(world.foes.size)].id.also { before = it } else before?.takeIf { tick % 7 < 3 }
            game.step(world, Input(holdFire = true, tap = tap))
            allNear.step(full, Input(holdFire = true, tap = tap))
            if (tick % 7 != 2) return@repeat
            val man = world.foes.single { it.id == before }
            val twin = full.foes.single { it.id == before }
            assertEquals(twin.pos, man.pos, "Tick $tick, foe ${man.id}")
            assertEquals(twin.heading, man.heading, 1e-9, "Tick $tick, foe ${man.id}")
            checked++
        }
        assertTrue(checked > 100)
    }

    /** Forty men are alarmed at once, so some wait outside the 24. Waiting must not cost them what they know. */
    @Test
    fun `Real chain · men over the cap keep what they heard`() {
        fun crowd() = camp(west).let { base ->
            base.copy(foes = List(40) { ScenarioFoe(1L + it, kinds[it % 3], Vec2(80.0 + it % 10 * 12, 90.0 + it / 10 * 40), Routine.Stand) })
        }.world(4)
        val world = crowd()
        val full = crowd()
        repeat(400) { tick ->
            game.step(world, Input(holdFire = true))
            allNear.step(full, Input(holdFire = true))
            for ((man, twin) in world.foes.zip(full.foes)) {
                val (sense, other) = Senses.of(world)[man] to Senses.of(full)[twin]
                assertEquals(other.heard, sense.heard, "Tick $tick, foe ${man.id}")
                assertEquals(other.lastSeen, sense.lastSeen, "Tick $tick, foe ${man.id}")
                assertEquals(twin.hp, man.hp)
            }
            assertTrue(world.foes.count { it.hostile && !world.isFar(it) } <= 24, "Tick $tick")
        }
    }

    /** He is healed as each tick begins, or the fight would be over before the minute is. */
    private val unkillable = game.with(Stage.INPUT) { it.soldier.hp = 100.0 }

    private fun battle() = camp(Vec2(150.0, 150.0))

    /** He walks up and shoots, and every few seconds does something at random. */
    private fun soldier(seed: Long): Pilot {
        val chance = randomPilot(seed)
        return { world -> if (world.tick / 60 % 3 == 2L) chance(world) else fighter(world) }
    }

    @Test
    fun `Real chain · a minute of fighting replays from its log, and copies change nothing`() {
        for (seed in 1L..2L) {
            val world = battle().world(seed)
            val log = InputLog("camp", seed)
            val pilot = soldier(seed)
            var contact = false
            val rng = Rng(seed + 77)
            val moments = List(20) { rng.below(1_800).toLong() }.toSet()
            val copies = mutableListOf<World>()
            val prints = hashMapOf<Long, String>()
            while (world.tick < 1_800 && world.status == Status.PLAYING) {
                if (world.tick in moments) copies += world.copy()
                val input = pilot(world)
                log.record(world, input)
                unkillable.step(world, input)
                contact = contact || world.foes.any { Senses.of(world)[it].seesNow }
                if (moments.any { world.tick == it + 150 }) prints[world.tick] = world.fingerprint()
            }
            assertTrue(contact, "Seed $seed: nobody ever saw him")
            assertTrue(world.foes.any { it.hp < it.kind.hp }, "Seed $seed: nobody was hurt")

            val rebuilt = InputLog(log.scenario, log.seed, log.entries.toList(), log.end, log.options)
            assertEquals(world.fingerprint(), rebuilt.play(battle(), unkillable).fingerprint(), "Seed $seed: the replay ends elsewhere")

            val inputs = log.entries
            for (copy in copies) {
                val start = copy.tick
                var at = inputs.indexOfLast { it.first <= start }
                while (copy.tick < start + 150 && copy.tick < log.end && copy.status == Status.PLAYING) {
                    while (at + 1 < inputs.size && inputs[at + 1].first <= copy.tick) at++
                    unkillable.step(copy, if (at < 0) Input() else inputs[at].second)
                }
                val expected = prints[copy.tick] ?: world.fingerprint()
                assertEquals(expected, copy.fingerprint(), "Seed $seed: the copy of tick $start plays on differently")
            }
        }
    }

    private companion object {
        /** How far the second noise carries, in metres. */
        const val SHOT = 60.0
        const val BLAST = 150.0
    }
}

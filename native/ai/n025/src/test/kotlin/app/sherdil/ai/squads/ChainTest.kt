package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.run
import app.sherdil.rules.script
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The real rules, senses, minds and squads. The tests place men on a map. One also puts a vague sound in a man's ears. */
class ChainTest {
    /** Man 1 sees the soldier 20 m before him. The others cannot. */
    private fun ambush(first: FoeKind = FoeKind.BANDOOKCHI) = walled(
        "ambush", man(1, 50.0, 60.0, first), man(2, 74.0, 60.0), man(3, 76.0, 60.0), man(4, 150.0, 60.0, FoeKind.RADIOWALA), man(5, 72.0, 62.0),
    ).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3)), PlannedSquad(2, listOf(4)), PlannedSquad(3, listOf(5))))).world(1)

    @Test
    fun `Squad · a real sighting reaches the mate in earshot`() {
        val world = ambush()
        val shout = until<Shout>(world)
        assertEquals(1, shout.who)
        assertEquals(world.soldier.pos, shout.contact.place)

        // For 3 s more the news stays with both men, and the man at 26 m knows nothing.
        val (seer, near, away) = Squads.of(world).all.first().members
        repeat(90) {
            assertEquals(listOf(shout.contact, shout.contact, null), listOf(seer, near, away).map { it.contact }, "Tick ${world.tick}")
            assertEquals(shout.contact, Squads.of(world).all.first().lastKnown)
            real.step(world, Input(holdFire = true))
            // One tick later he thinks of the place he was told.
            assertEquals(shout.contact.place, assertIs<State.Alert>(world.state(2), "Tick ${world.tick}").lastKnown)
            assertEquals(State.Routine, world.state(3))
        }
        assertEquals(Mood.ENGAGED, Squads.of(world).all.first().state)
    }

    @Test
    fun `Squad · a report beats a sound the radio man heard himself`() {
        val world = ambush(first = FoeKind.RADIOWALA)
        val report = until<Radio>(world).contact
        // One tick after the sighting he heard something vague elsewhere.
        val listener = world.foe(4)!!
        Senses.of(world)[listener].heard = Heard(Vec2(170.0, 60.0), world.tick, radius = 20.0, blur = 15.0)
        raise(world, listener, Notice.SUSPICIOUS, Vec2(170.0, 60.0))
        real.step(world, Input(holdFire = true))
        assertIs<State.Suspicious>(world.state(4))

        until<Told>(world) { it.receiver == 4L }
        val receiver = Squads.of(world).all.elementAt(1)
        repeat(90) {
            real.step(world, Input(holdFire = true))
            assertEquals(listOf(report, report), listOf(receiver.members.single().contact, receiver.lastKnown), "Tick ${world.tick}")
            assertEquals(report.place, assertIs<State.Alert>(world.state(4)).lastKnown)
        }
    }

    @Test
    fun `Squad · a man who only heard the shot shouts once`() {
        // The shot carries 60 m, so only man 1 hears it. The wall hides the soldier from both.
        // It also muffles the shot, so he knows only the 6 m square it came from (N021.25).
        val world = walled("shot", man(1, 100.0, 62.0), man(2, 124.0, 62.0)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)
        val shot = real.with(Stage.FIRE) { if (it.tick == 9L) it.events += Event.Noise(it.soldier.id, it.soldier.pos, radius = 60.0) }
        val shouts = mutableListOf<Shout>()
        repeat(70) {
            shot.step(world, Input(holdFire = true))
            shouts += world.events.filterIsInstance<Shout>()
        }
        val heard = assertNotNull(Senses.of(world)[1].heard)
        assertEquals(Vec2(51.0, 39.0), heard.at)
        val contact = Contact(heard.at, seen = 9, message = 1, blur = heard.blur)
        assertEquals(listOf(1L to contact), shouts.map { it.who to it.contact })
        assertEquals(contact, Squads.of(world).all.single().members.last().contact)
        for (id in 1L..2L) assertEquals(contact.place, assertIs<State.Alert>(world.state(id)).lastKnown)
    }

    /** A plain scenario and its squads. The rules do the rest. */
    @Test
    fun `Real · a man who never saw the soldier comes because his mate shouted`() {
        fun walked(mate: ScenarioFoe, vararg squads: List<Long>): Double {
            val world = walled("voice", man(1, 50.0, 60.0), mate).with(SquadPlan(squads.mapIndexed { index, men -> PlannedSquad(index + 1L, men) })).world(1)
            val called = until<Shout>(world).contact.place
            val before = distance(world.foe(2)!!.pos, called)
            var nearest = before
            repeat(300) {
                real.step(world, Input(holdFire = true))
                nearest = minOf(nearest, distance(world.foe(2)!!.pos, called))
                if (nearest > before - 5.0) assertNull(Senses.of(world)[2L].lastSeenTick, "He saw the soldier before he set off")
            }
            return before - nearest
        }
        assertEquals(0.0, walked(man(2, 76.0, 60.0), listOf(1, 2)), "Out of earshot")
        assertEquals(0.0, walked(man(2, 74.0, 60.0), listOf(1), listOf(2)), "Another squad")
        assertTrue(walked(man(2, 74.0, 60.0), listOf(1, 2)) >= 5.0)
    }

    @Test
    fun `Squad · an old report does not replace a newer sound`() {
        val world = ambush(first = FoeKind.RADIOWALA)
        // Both shots fall on his side of the wall, which would muffle them.
        val second = Vec2(150.0, 90.0)
        val shots = real.with(Stage.FIRE) {
            if (it.tick == 5L) it.events += Event.Noise(it.soldier.id, Vec2(140.0, 90.0), radius = 60.0)
            if (it.tick == 60L) it.events += Event.Noise(it.soldier.id, second, radius = 60.0)
        }
        // Man 1 saw the soldier at tick 18. His report comes in after the second shot.
        val told = play(world, 100, shots).only<Told>().single { (_, told) -> told.receiver == 4L }.second
        assertEquals(18, told.contact.seen)
        val sense = Senses.of(world)[world.foe(4)!!]
        assertEquals(listOf(second, 60L, second), listOf(sense.heard?.at, sense.heard?.tick, sense.clue))
    }

    @Test
    fun `Squad · a real shot alarms men who never see the soldier`() {
        // The soldier fires at man 1, who looks the other way. Men 2 and 3 hear it behind the wall in the same moment.
        val world = walled("shot", man(1, 50.0, 60.0), man(2, 100.0, 62.0), man(3, 104.0, 62.0))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1)), PlannedSquad(2, listOf(2, 3))))).world(1)
        world.foe(1)!!.heading = PI
        val shouts = play(world, 200, input = Input()).only<Shout>().map { it.second.who }
        assertEquals(listOf(1, 1), listOf(2L, 3L).map { id -> shouts.count { it == id } })
        assertNull(Senses.of(world)[2L].lastSeenTick)
    }

    @Test
    fun `Squad · a man who was told shouts when he sees for himself`() {
        val world = ambush()
        assertEquals(listOf(1L), play(world, 60).only<Shout>().map { it.second.who })
        world.soldier.pos = Vec2(74.0, 70.0)
        world.foe(2)!!.heading = PI
        assertEquals(1, play(world, 120).only<Shout>().count { it.second.who == 2L })
        assertIs<State.Combat>(world.state(2))
    }

    @Test
    fun `Squad · a lone radio man keeps the report after its sender died`() {
        val world = ambush(first = FoeKind.RADIOWALA)
        val told = until<Told>(world) { it.receiver == 4L }
        val copy = world.copy()
        for (run in listOf(world, copy)) {
            run.foe(1)!!.hp = 0.0
            repeat(300) {
                real.step(run, Input(holdFire = true))
                assertEquals(told.contact, Squads.of(run)[run.foe(4)!!]?.members?.single()?.contact, "Tick ${run.tick}")
            }
        }
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Squad · a stranger in earshot of a shout learns nothing`() {
        val world = ambush()
        val noises = play(world, 300).only<Event.Noise>()
        assertTrue(noises.any { (_, noise) -> noise.who == 1L && distance(noise.at, world.foe(5)!!.pos) < noise.radius })
        val sense = Senses.of(world)[5L]
        assertNull(sense.heard)
        assertEquals(0.0, sense.aware)
        assertNull(Squads.of(world)[world.foe(5)!!]?.members?.single()?.contact)
        assertEquals(State.Routine, world.state(5))
    }

    @Test
    fun `Squad · a hit delays the radio report and a death stops it`() {
        fun arrival(rules: Rules) = play(ambush(first = FoeKind.RADIOWALA), 300, rules).only<Told>().filter { it.second.receiver == 4L }.map { it.first }
        // He sees the soldier at tick 18 and needs two seconds.
        assertEquals(listOf(78L), arrival(real))
        assertEquals(listOf(100L), arrival(hurt(1, damage = 5.0, tick = 40)))
        assertEquals(emptyList(), arrival(hurt(1, damage = 1_000.0, tick = 40)))
        assertEquals(emptyList(), arrival(hurt(1, damage = 1_000.0, tick = 78)))
    }

    @Test
    fun `Squad · the healthier flanker takes the line when its last man falls`() {
        val world = walled("line", man(1, 50.0, 60.0), man(2, 46.0, 62.0, FoeKind.DHAAVA), man(3, 74.0, 60.0, FoeKind.DHAAVA))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3))))).world(1)
        val squad = Squads.of(world).all.single()
        world.foe(2)!!.hp -= 10.0
        play(world, 60)
        assertEquals(Mood.ENGAGED, squad.state)
        assertEquals(listOf(SquadRole.LINE, SquadRole.FLANK, SquadRole.FLANK), squad.members.map { it.job })
        play(world, 10, hurt(1, damage = 1_000.0, tick = 62))
        assertEquals(listOf(null, SquadRole.FLANK, SquadRole.LINE), squad.members.map { it.job })
    }

    @Test
    fun `Squad · a real fight runs from the first sighting to calm`() {
        val world = walled("fight", man(1, 50.0, 60.0), man(2, 74.0, 60.0)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)
        val squad = Squads.of(world).all.single()
        val start = world.soldier.pos
        val moods = mutableListOf(squad.state)
        var engaged = 0
        var lost = 0
        val shouts = mutableListOf<Long>()
        fun step() {
            real.step(world, Input(holdFire = true))
            world.events.mapNotNullTo(shouts) { (it as? Shout)?.who }
            if (squad.state != moods.last()) moods += squad.state
            if (squad.state == Mood.ENGAGED) engaged++
            val states = listOf(world.state(1), world.state(2))
            if (states.any { it is State.Lost }) {
                lost++
                assertEquals(Mood.ENGAGED, squad.state)
            }
            // They forget in the tick when the last of them is back at his routine, and not before.
            val calm = states.all { it == State.Routine }
            if (engaged > 0) assertEquals(calm, squad.lastKnown == null, "Tick ${world.tick}")
            if (calm) assertEquals(listOf(null, null), squad.members.map { it.contact })
            // The first tick of a fight is not yet a tick that has passed.
            if (engaged > 0) assertEquals(if (calm) 0 else engaged - 1, squad.combatTicks, "Tick ${world.tick}")
        }
        repeat(60) { step() }
        // The soldier slips far away, out of everyone's sight.
        world.soldier.pos = Vec2(190.0, 20.0)
        var ticks = 0
        while (squad.state != Mood.CALM && ticks++ < 3_000) step()
        // He is alert for a moment before he knows whom he sees.
        assertEquals(listOf(Mood.CALM, Mood.SEARCHING, Mood.ENGAGED, Mood.SEARCHING, Mood.CALM), moods)
        assertEquals(6 * TICKS_PER_SECOND, lost)
        assertEquals(listOf(1L), shouts)

        // He comes back into plain view of man 1, who has walked and turned meanwhile. Man 2 came round the wall too.
        engaged = 0
        shouts.clear()
        world.soldier.pos = start
        world.foe(1)!!.heading = headingOf(start - world.foe(1)!!.pos)
        repeat(60) { step() }
        assertEquals(listOf(1L, 2L), shouts.sorted(), "Everyone who sees him himself shouts once")
        assertEquals(Mood.ENGAGED, squad.state)
    }

    @Test
    fun `Squad · a man who runs for an exit is out of the squad`() {
        // He is on the air when he runs, so his report never arrives.
        val world = ambush(first = FoeKind.RADIOWALA)
        play(world, 40)
        val squad = Squads.of(world).all.first()
        assertEquals(listOf(Mood.ENGAGED, SquadRole.COMMAND), listOf(squad.state, squad.members.first().job))
        mindOf(world, world.foe(1)!!).out = true
        val log = play(world, 200)
        assertEquals(emptyList(), log.only<Told>())
        assertNull(squad.members.first().job)
        // His mate still searches, and only he counts.
        assertIs<State.Combat>(world.state(1))
        assertEquals(Mood.SEARCHING, squad.state)
        // Nor does he hear anything more.
        world.foe(2)!!.heading = PI
        world.soldier.pos = Vec2(74.0, 70.0)
        // Man 2 sees the soldier. Man 3 was told, turns round and sees him too.
        assertEquals(listOf(2L, 3L), play(world, 60).only<Shout>().map { it.second.who })
        assertEquals(18, squad.members.first().contact?.seen)
    }

    @Test
    fun `Squad · a run and its replay keep the planned squads`() {
        val scenario = walled("replay", man(1, 50.0, 60.0), man(2, 74.0, 60.0), man(3, 76.0, 60.0), man(4, 72.0, 62.0))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3)), PlannedSquad(2, listOf(4)))))
        val pilot = script(0L to Input(holdFire = true), 60L to Input(mx = -1.0, holdFire = true))
        val ran = scenario.run(seed = 5, real, pilot, maxTicks = 150)
        assertEquals(listOf(listOf(1L, 2L, 3L), listOf(4L)), Squads.of(ran.world).all.map { squad -> squad.members.map { it.id } })
        assertIs<State.Alert>(ran.world.state(2))
        assertEquals(State.Routine, ran.world.state(4))

        val log = InputLog("replay", seed = 5)
        val live = scenario.world(5)
        repeat(150) {
            val input = pilot(live)
            log.record(live, input)
            real.step(live, input)
        }
        assertEquals(ran.fingerprint, live.fingerprint())
        assertEquals(ran.fingerprint, log.play(scenario, real).fingerprint())
        // What happened in one world did not reach the plan or the next world.
        assertNull(Squads.of(scenario.world(5)).all.first().lastKnown)
    }

    @Test
    fun `Squad · a man who gave up the search has no order`() {
        // Man 1 fights for a minute. Man 2 was only told, and cannot leave his yard. Man 3 heard nothing.
        val yard = listOf(Shape.Box(68.0, 55.0, 16.0, 0.5), Shape.Box(68.0, 65.0, 16.0, 0.5), Shape.Box(68.0, 55.0, 0.5, 10.5), Shape.Box(83.5, 55.0, 0.5, 10.5))
        val open = walled("order", man(1, 50.0, 60.0), man(2, 74.0, 60.0), man(3, 80.0, 60.0))
        val world = open.copy(cover = open.cover + yard.map { ScenarioCover(CoverKind.BRICK_WALL, it) })
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3))))).world(1)
        val squad = Squads.of(world).all.single()
        play(world, 60)
        assertEquals(listOf(Order.FIRE, Order.MOVE, null), squad.members.map { it.order })
        var ticks = 0
        while (world.state(2) != State.Routine && ticks++ < 1_800) play(world, 1)
        play(world, 1)
        assertEquals(State.Routine, world.state(2))
        assertEquals(listOf(Order.FIRE, null, null), squad.members.map { it.order })
        assertNull(squad.members[1].contact)
        // Man 1 still fights, so the squad remembers.
        assertEquals(Mood.ENGAGED, squad.state)
        assertNotNull(squad.lastKnown)
    }

    @Test
    fun `Squad · a report wakes a man who has already looked into a newer sound`() {
        val world = walled("late", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(4, 150.0, 60.0, FoeKind.RADIOWALA))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1)), PlannedSquad(2, listOf(4))))).world(1)
        val rules = real.with(Stage.FIRE) {
            if (it.tick == 30L) it.events += Event.Noise(it.soldier.id, Vec2(150.0, 59.0), radius = 14.0)
            // Every hit makes him begin his report again.
            if (it.tick in 31..450 && it.tick % 50 == 0L) applyHit(it, Hit(1, 1.0, Cause.BULLET, it.soldier.pos, by = 0, Weapon.INSAS))
        }
        play(world, 510, rules)
        assertEquals(State.Routine, world.state(4))
        assertEquals(listOf(4L), play(world, 1, rules).only<Told>().map { it.second.receiver })
        play(world, 1, rules)
        assertEquals(Vec2(50.0, 40.0), assertIs<State.Alert>(world.state(4)).lastKnown)
    }

    @Test
    fun `Squad · an old report does not hide what he saw himself since`() {
        val world = walled("glimpse", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 150.0, 60.0, FoeKind.RADIOWALA))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1)), PlannedSquad(2, listOf(2))))).world(1)
        val there = Vec2(150.0, 85.0)
        world.foe(2)!!.heading = PI
        play(world, 40)
        world.soldier.pos = there
        play(world, 12)
        world.soldier.pos = Vec2(190.0, 20.0)
        // Man 1 saw the soldier at tick 18. Man 2 has had a glimpse of him since, too short to alarm him.
        assertEquals(18, until<Told>(world) { it.receiver == 2L }.contact.seen)
        play(world, 1)
        assertTrue(Senses.of(world)[2L].lastSeenTick!! > 18)
        assertEquals(there, assertIs<State.Alert>(world.state(2)).lastKnown)
    }

    @Test
    fun `Squad · a new sound from the called place is still his own`() {
        val first = Vec2(100.5, 41.0)
        val second = Vec2(103.0, 41.0)
        val world = Scenario(
            "square", Size(300.0, 300.0), soldier = Vec2(290.0, 10.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 50.0, 299.0, 1.0))),
            foes = listOf(man(1, 45.5, 62.0, FoeKind.RADIOWALA), man(2, 159.0, 62.0, FoeKind.RADIOWALA), man(3, 100.0, 101.5, FoeKind.RADIOWALA)),
        ).with(SquadPlan((1L..3L).map { PlannedSquad(it, listOf(it)) })).world(1)
        // Men 1 and 2 report the first two shots. Man 3 hears only the third, from the same place as the first.
        val shots = mapOf(9L to (first to 60.0), 60L to (second to 60.0), 110L to (first to 66.0))
        val rules = real.with(Stage.FIRE) { shots[it.tick]?.let { (at, metres) -> it.events += Event.Noise(it.soldier.id, at, metres) } }
        val told = play(world, 111, rules).only<Told>().filter { it.second.receiver == 3L }
        val heard = assertNotNull(Senses.of(world)[3L].heard)
        assertEquals(told.single().second.contact.place to 110L, heard.at to heard.tick)
        // The report about the second shot comes in later, but it is older than what he heard.
        assertEquals(1, play(world, 30, rules).only<Told>().count { it.second.receiver == 3L })
        assertEquals(heard, Senses.of(world)[3L].heard)
    }

    @Test
    fun `Squad · an old report does not replace a sound that a far man has not thought about`() {
        val own = Vec2(150.0, 90.0)
        val world = walled("far", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 150.0, 60.0, FoeKind.RADIOWALA))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1)), PlannedSquad(2, listOf(2))))).world(1)
        val rules = real.with(Stage.NOISE) { Senses.of(it)[2L].far = it.tick < 100 }
            .with(Stage.FIRE) { if (it.tick == 60L) it.events += Event.Noise(it.soldier.id, own, radius = 60.0) }
        play(world, 62, rules)
        val heard = assertNotNull(Senses.of(world)[2L].heard)
        val told = play(world, 38, rules).only<Told>().single { it.second.receiver == 2L }.second
        assertTrue(told.contact.seen < heard.tick)
        assertEquals(heard, Senses.of(world)[2L].heard)
        play(world, 2, rules)
        assertEquals(heard.at, assertIs<State.Alert>(world.state(2)).lastKnown)
    }

    @Test
    fun `Squad · a far man goes by an older report when he has dealt with his own sound`() {
        val world = walled("far", man(2, 150.0, 60.0, FoeKind.RADIOWALA)).with(SquadPlan(listOf(PlannedSquad(2, listOf(2))))).world(1)
        world.soldier.pos = Vec2(190.0, 10.0)
        val rules = real.with(Stage.FIRE) { if (it.tick == 25L) it.events += Event.Noise(it.soldier.id, Vec2(150.0, 90.0), radius = 60.0) }
        // He hears something, looks for its cause and gives up. Only then he is far away.
        play(world, 60, rules)
        assertIs<State.Alert>(world.state(2))
        repeat(6_000) { if (world.state(2) != State.Routine) play(world, 1, rules) }
        assertEquals(State.Routine, world.state(2))
        val man = world.foe(2)!!
        val sense = Senses.of(world)[man]
        sense.far = true
        play(world, 5, rules)
        // Somebody tells him what was seen before that sound.
        val place = Vec2(120.0, 60.0)
        val squad = Squads.of(world)[man]!!
        assertTrue(brief(world, man, squad.members.single(), squad, Contact(place, seen = 18, message = 7)))
        sense.far = false
        play(world, 2, rules)
        assertEquals(place, assertIs<State.Alert>(world.state(2)).lastKnown)
    }
}

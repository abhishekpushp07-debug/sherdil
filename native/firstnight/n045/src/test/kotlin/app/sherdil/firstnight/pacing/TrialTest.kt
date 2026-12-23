package app.sherdil.firstnight.pacing

import app.sherdil.ai.n026.Knowledge
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.Shelf
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.nightWithDoor
import app.sherdil.firstnight.withMission
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.FoeKind.BANDOOKCHI
import app.sherdil.rules.FoeKind.DHAAVA
import app.sherdil.rules.FoeKind.PEHREDAR
import app.sherdil.rules.Input
import app.sherdil.rules.Kit
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Setup
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.itemRow
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrialTest {
    private val night = FirstNight.mission
    private val attack = night.steps.filterIsInstance<Step.Defend>().single()
    private val kinds = listOf(PEHREDAR, BANDOOKCHI, DHAAVA)

    private fun Mission.map(change: Scenario.() -> Scenario) = copy(scenario = scenario.change())
    private fun Mission.attack(change: Step.Defend.() -> Step.Defend) = copy(steps = steps.map { if (it is Step.Defend) it.change() else it })
    private fun Mission.item(id: Long, change: (ScenarioItem) -> ScenarioItem) =
        map { copy(items = items.map { if (it.id == id) change(it) else it }) }

    /** Changes the men of every group, and first those of the guards. */
    private fun Mission.men(change: (List<ScenarioFoe>) -> List<ScenarioFoe>) =
        map { copy(foes = change(foes)) }.attack { copy(probes = probes.map { it.copy(men = change(it.men)) }) }

    /** So many men of this kind. The scout always stays, and new men come in beside the last one of their kind. */
    private fun Mission.with(kind: FoeKind, count: Int): Mission {
        val own = roster.filter { it.kind == kind }
        val gone = own.filter { it.id != ChowkiId.SCOUT }.takeLast(maxOf(0, own.size - count)).toSet()
        val more = List(maxOf(0, count - own.size)) { own.last().copy(id = 400L + kind.ordinal * 20 + it, pos = own.last().pos + Vec2(0.0, it + 1.0)) }
        return men { men -> men - gone + if (own.last() in men) more else emptyList() }
    }

    private fun assertAllowed(trial: Mission, what: String) {
        assertEquals(emptyList(), night.trialProblems(trial), what)
        trial.start(seed = 1)
    }

    private fun assertRefused(trial: Mission, what: String, words: String = "") {
        assertEquals(emptyList(), trial.problems(), "$what: it must be playable, or the refusal proves nothing")
        val problems = night.trialProblems(trial)
        assertEquals(1, problems.size, "$what: $problems")
        assertContains(problems.single(), words, message = what)
    }

    /** Plays a night with a soldier who cannot fall, until this is true. */
    private fun playUntil(attempt: Attempt, done: () -> Boolean) {
        val shelf = Shelf(attempt)
        while (shelf.playing && !done()) {
            attempt.world.soldier.hp = 100.0
            shelf.step()
        }
    }

    private object BetterShots : Setup {
        override val name = "better shots"
        override fun make(world: World) = error("Nobody plays this")
    }

    @Test
    fun `Trial · nothing that decides how hard a weapon hits or how well an enemy shoots gets into one`() {
        assertAllowed(night, "The authored night")
        // Damage and skill are fixed numbers of a weapon, a level and a kind of man. A mission can only name others.
        val rifle = night.scenario.items.single { it.itemId == "ak" }
        assertRefused(night.item(rifle.id) { it.copy(itemId = "lmg") }, "A gun that hits harder")
        assertRefused(night.map { copy(level = Difficulty.SHERDIL) }, "The skill and damage of another level")
        assertRefused(night.map { copy(setups = setups + BetterShots) }, "A rule for every enemy")
        assertRefused(night.men { men -> men.map { if (it.id == ChowkiId.SCOUT) it.copy(kind = PEHREDAR) else it } }, "Another man in his place")
    }

    @Test
    fun `Trial · nothing else on the map or in the steps may change either`() {
        val changes = mapOf<String, Mission>(
            "his start" to night.map { copy(soldier = soldier + Vec2(1.0, 0.0)) },
            "a wall" to night.map { copy(cover = cover.drop(1)) },
            "what he wears" to night.map { copy(kit = Kit(vest = ArmourLevel.entries.last())) },
            "a lamp" to night.map { copy(lamps = lamps.drop(1)) },
            "the place of a thing" to night.item(313) { it.copy(pos = it.pos + Vec2(1.0, 0.0)) },
            "one thing less" to night.map { copy(items = items.filter { it.id != 313L }) },
            "one thing more" to night.map { copy(items = items + ScenarioItem(399, "frag", soldier)) },
            "the hidden thing" to night.copy(cache = 313),
            "what a man knows" to night.map { copy(setups = setups + Knowledge(emptyMap())) },
            "the goal of a group" to night.attack { copy(probes = probes.map { it.copy(goal = Vec2(100.0, 100.0)) }) },
            "a group less" to night.attack { copy(probes = probes.reversed()) },
            "the last step" to night.copy(steps = night.steps.dropLast(1)),
            "where the first step leads" to night.copy(steps = night.steps.map { if (it is Step.Reach) it.copy(at = Vec2(55.0, 96.0)) else it }),
            "where a man comes from" to night.men { men -> men.map { if (it.id == 104L) it.copy(pos = Vec2(70.0, 219.0)) else it } },
        )
        for ((what, trial) in changes) assertTrue(night.trialProblems(trial).isNotEmpty(), what)
        // The first man of the second group comes as the last one of the first group.
        val (first, second) = attack.probes
        val moved = second.men.first()
        assertRefused(night.attack { copy(probes = listOf(first.copy(men = first.men + moved), second.copy(men = second.men - moved)) + probes.drop(2)) }, "Another group")
    }

    @Test
    fun `Trial · three to five sentries, six to ten riflemen and two to four runners, and not one more or less`() {
        for ((kind, allowed) in mapOf(PEHREDAR to 3..5, BANDOOKCHI to 6..10, DHAAVA to 2..4)) {
            for (count in allowed) {
                val trial = night.with(kind, count)
                assertEquals(count, trial.roster.count { it.kind == kind })
                assertAllowed(trial, "$count of ${kind.id}")
            }
            for (count in listOf(allowed.first - 1, allowed.last + 1)) assertRefused(night.with(kind, count), "$count of ${kind.id}", kind.id)
        }
        // A guard who goes or comes leaves or joins the squad of the guards. The two who stay may not part.
        val (first, second) = night.scenario.foes
        assertAllowed(night.map { copy(foes = foes - second) }.plan { withMen(setOf(second.id), emptyMap()) }, "One guard")
        assertAllowed(night.map { copy(foes = foes + first.copy(id = 400)) }.plan { withMen(emptySet(), mapOf(400L to first.id)) }, "Three guards")
        assertRefused(night.plan { copy(squads = listOf(PlannedSquad(1, listOf(first.id)), PlannedSquad(2, listOf(second.id)))) }, "Two squads of guards")
        assertAllowed(kinds.zip(listOf(5, 10, 4)).fold(night) { trial, (kind, count) -> trial.with(kind, count) }, "All at their most")
        assertAllowed(kinds.zip(listOf(3, 6, 2)).fold(night) { trial, (kind, count) -> trial.with(kind, count) }, "All at their fewest")
    }

    @Test
    fun `Trial · an untouched night on Jawan brings four sentries, eight riflemen and three runners in their authored groups`() {
        val attempt = FirstNight.attempt(seed = 1, Options(Difficulty.JAWAN))
        val met = sortedMapOf<Long, Pair<FoeKind, Long>>()
        fun look() = attempt.world.foes.forEach { met.putIfAbsent(it.id, it.kind to attempt.world.tick) }
        look()
        playUntil(attempt) {
            look()
            met.size == night.roster.size
        }
        val groups = (listOf(night.scenario.foes) + attack.probes.map { it.men }).map { men -> men.map { met.getValue(it.id) } }
        assertEquals(
            listOf(mapOf(PEHREDAR to 2), mapOf(PEHREDAR to 1, BANDOOKCHI to 3), mapOf(PEHREDAR to 1, BANDOOKCHI to 4), mapOf(BANDOOKCHI to 1, DHAAVA to 3)),
            groups.map { men -> men.groupingBy { (kind) -> kind }.eachCount() },
        )
        assertEquals(listOf(4, 8, 3), kinds.map { kind -> met.values.count { it.first == kind } })
        for (men in groups) assertEquals(1, men.map { (_, tick) -> tick }.distinct().size, "A group comes together: $groups")
    }

    @Test
    fun `Trial · every time may be a fifth shorter or longer, and not a tick more`() {
        fun times(change: (Int) -> Int) = night.attack { copy(seconds = change(seconds), probes = probes.map { it.copy(enters = change(it.enters), advances = change(it.advances)) }) }
            .run { copy(steps = steps.map { if (it is Step.Plant) it.copy(seconds = change(it.seconds)) else it }) }
        for (tenths in listOf(8, 12)) {
            val trial = times { it * tenths / 10 }
            assertEquals(listOf(6 * tenths, 21 * tenths), trial.steps.mapNotNull { (it as? Step.Plant)?.seconds ?: (it as? Step.Defend)?.seconds })
            assertAllowed(trial, "$tenths tenths")
        }
        for ((tenths, more) in listOf(8 to -1, 12 to 1)) {
            fun out(time: Int) = time * tenths / 10 + more
            assertRefused(night.copy(steps = night.steps.map { if (it is Step.Plant) it.copy(seconds = out(it.seconds)) else it }), "Preparing", "chowki7_plant")
            assertRefused(night.attack { copy(seconds = out(seconds)) }, "The attack", "chowki7_defend")
            // Beyond the later end it would also advance before it is there.
            val crossed = night.attack { copy(probes = probes.map { if (it.enters > 0) it.copy(enters = out(it.enters)) else it }) }
            assertContains(night.trialProblems(crossed).last(), "Group 2 enters: ${out(2100)} instead of 2100")
            assertRefused(night.attack { copy(probes = probes.map { if (it == attack.probes.last()) it.copy(advances = out(it.advances)) else it }) }, "A group advances", "advances")
        }
        // Ten times this number is a small one again when it is counted in 32 bits.
        assertRefused(night.copy(steps = night.steps.map { if (it is Step.Plant) it.copy(seconds = 429_496_780) else it }), "Preparing for ever", "chowki7_plant")
    }

    @Test
    fun `Trial · no group may advance before it is there`() {
        val second = attack.probes[1]
        assertTrue(attack.probes.all { it.advances >= it.enters })
        fun late(enters: Int, advances: Int) = night.attack { copy(probes = probes.map { if (it == second) it.copy(enters = enters, advances = advances) else it }) }
        assertRefused(late(enters = 2520, advances = 1680), "It advances before it enters", "Group 2 advances at 1680")
        assertAllowed(late(enters = 1680, advances = 2520), "It waits a while")
        assertAllowed(late(enters = 2520, advances = 2520), "It advances at once")
    }

    @Test
    fun `Trial · the rounds that lie aside may be three tenths fewer or more, and those in the armoury stay`() {
        val rounds = night.scenario.items.filter { itemRow(it.itemId)?.calibre != null }
        val (fetched, aside) = rounds.partition { it.pos.x in 49.5..58.5 && it.pos.y in 92.0..100.0 }
        assertTrue(fetched.size == 3 && aside.size >= 5, "$fetched $aside")
        for (item in aside) {
            // 25 rounds may be 18 to 32: 17.5 and 32.5 are rounded towards 25.
            val fewest = (item.count * 7 + 9) / 10
            val most = item.count * 13 / 10
            for (count in listOf(fewest, most)) assertAllowed(night.item(item.id) { it.copy(count = count) }, "$count of $item")
            for (count in listOf(fewest - 1, most + 1, 429_496_729 + item.count)) assertRefused(night.item(item.id) { it.copy(count = count) }, "$count of $item", "Item ${item.id}")
        }
        for (item in night.scenario.items - aside.toSet()) if (itemRow(item.itemId)!!.stack > 1 || item in fetched) {
            assertRefused(night.item(item.id) { it.copy(count = it.count + 1) }, "One more of $item")
        }
        // What he carries at the start is not part of a mission, so it is the same in the leanest and the richest trial.
        val starts = listOf(night, trialRounds(7), trialRounds(13)).map { it.start(seed = 1).soldier }
        for (start in starts) assertEquals(starts[0].gun?.weapon to starts[0].gun?.rounds, start.gun?.weapon to start.gun?.rounds)
        for (start in starts) assertEquals(Calibre.entries.map { starts[0].ammo[it] }, Calibre.entries.map { start.ammo[it] })
    }

    /** All the rounds that lie aside at once, rounded towards the authored number. */
    private fun trialRounds(tenths: Int) = night.map {
        copy(items = items.map { item ->
            val side = itemRow(item.itemId)?.calibre != null && !(item.pos.x in 49.5..58.5 && item.pos.y in 92.0..100.0)
            if (side) item.copy(count = if (tenths < 10) (item.count * tenths + 9) / 10 else item.count * tenths / 10) else item
        })
    }.also { assertAllowed(it, "$tenths tenths of the rounds") }

    private fun Mission.plan(change: SquadPlan.() -> SquadPlan) = map { copy(setups = setups.map { if (it is SquadPlan) it.change() else it }) }

    /** Help from behind the west ridge, which the authored night has not. */
    private fun Mission.help(calls: Int, kind: FoeKind = BANDOOKCHI) = if (calls == 0) this else plan {
        copy(entries = listOf(EntryPoint(1, Vec2(1.0, 100.0), EntryKind.EDGE)), reinforcements = Reinforcements(List(calls) { listOf(kind, kind) }, cap = calls, optional = false))
    }

    @Test
    fun `Trial · help may be called up to three times and never a fourth, and by nobody with a radio`() {
        assertNull(night.scenario.setups.filterIsInstance<SquadPlan>().single().reinforcements, "Nobody helps in the authored night")
        for (calls in 0..3) assertAllowed(night.help(calls), "$calls calls")
        assertRefused(night.help(4), "A fourth call", "4 times")
        assertRefused(night.help(3, FoeKind.RADIOWALA), "A radio man as help", "radiowala")
    }

    /** What the men did about help in a night played to its end, with a soldier who cannot fall. */
    private fun calls(mission: Mission, level: Difficulty): Pair<Attempt, List<Event>> {
        val attempt = Attempt(mission, FirstNight.rules, seed = 1, Options(level))
        val seen = mutableListOf<Event>()
        playUntil(attempt) {
            seen += attempt.world.events.filter { it is HelpCall || it is Arrived }
            false
        }
        return attempt to seen
    }

    @Test
    fun `Trial · the scout's radio brings nobody on any level, however often help may be called`() {
        for (level in Difficulty.entries) for (calls in 0..3) {
            val (attempt, seen) = calls(night.help(calls), level)
            assertEquals(Status.WON, attempt.world.status, "$level: he has to take the radio, or the night proves nothing")
            assertEquals(emptyList(), seen, "$level with $calls calls")
            assertTrue(attempt.world.foes.all { man -> Night.of(attempt.world).mission.roster.any { it.id == man.id } }, "$level: a stranger came")
        }
        // The same help does come when a guard is a radio man, whom no trial may have, and the soldier stands before him.
        val caller = night.help(1).men { men -> men.map { if (it.id == 101L) it.copy(kind = FoeKind.RADIOWALA) else it } }
        assertTrue(night.trialProblems(caller).any { "radiowala" in it })
        val world = caller.start(seed = 1).apply { soldier.pos = Vec2(64.0, 95.0) }
        val rules = FirstNight.rules.withMission()
        val seen = (1..120 * TICKS_PER_SECOND).flatMap {
            world.soldier.hp = 100.0
            rules.step(world, Input(holdFire = true))
            world.events.toList()
        }
        assertTrue(seen.any { it is HelpCall && it.stage == CallStage.SENT } && seen.any { it is Arrived }, "${seen.filterIsInstance<HelpCall>()}")
    }

    @Test
    fun `Trial · a missing device, a goal nobody can reach and a group that comes twice are each refused`() {
        assertTrue(DEVICES.all { id -> night.scenario.items.count { it.id == id } == 1 })
        for (gone in DEVICES.map { setOf(it) } + setOf(DEVICES.toSet())) assertRefused(night.map { copy(items = items.filter { it.id !in gone }) }, "Without $gone", "its things")
        assertRefused(night.item(DEVICES[0]) { it.copy(pos = Vec2(1.0, 219.0)) }, "A device at the far end", "its things")

        // The rock in the yard. Whoever goes for its middle never gets there, and nobody gets out of it.
        val rock = night.scenario.cover.first { it.kind == CoverKind.ROCK && it.shape is Shape.Circle }.shape as Shape.Circle
        assertRefused(night.attack { copy(probes = probes.map { it.copy(goal = Vec2(rock.x, rock.y)) }) }, "A goal in a rock", "more than its times and men")
        assertRefused(night.copy(steps = night.steps.map { if (it is Step.Mark) it.copy(at = Vec2(rock.x, rock.y)) else it }), "The fire in a rock", "more than its times and men")
        // Four walls around one new man, on an authored map that has them.
        val at = Vec2(20.0, 190.0)
        val pen = listOf(Shape.Box(17.0, 187.0, 6.0, 0.5), Shape.Box(17.0, 192.5, 6.0, 0.5), Shape.Box(17.0, 187.0, 0.5, 6.0), Shape.Box(22.5, 187.0, 0.5, 6.0))
        val penned = night.map { copy(cover = cover + pen.mapIndexed { index, wall -> ScenarioCover(CoverKind.HUT_WALL, wall, 900L + index) }) }
        fun Mission.joined(pos: Vec2) = attack { copy(probes = probes.mapIndexed { index, probe -> if (index == 1) probe.copy(men = probe.men + probe.men.last().copy(id = 400, pos = pos)) else probe }) }
        assertEquals(listOf("Man 400 cannot reach the goal of his group"), penned.trialProblems(penned.joined(at)))
        assertEquals(emptyList(), penned.trialProblems(penned.joined(at + Vec2(6.0, 0.0))))

        val second = attack.probes[1]
        assertTrue(night.trialProblems(night.attack { copy(probes = probes + second) }).any { "changes more" in it }, "The same men twice")
        val copies = second.copy(men = second.men.mapIndexed { index, man -> man.copy(id = 500L + index) })
        assertTrue(night.trialProblems(night.attack { copy(probes = probes + copies) }).any { "changes more" in it }, "The same group with other men")
    }

    @Test
    fun `Trial · the manifest names every accepted difference and no other, and counts what may not be shipped`() {
        assertEquals("Accepted differences: 0\nActive overrides: 0", "${night.manifest(night)}")
        fun changed(trial: Mission): List<String> {
            val manifest = night.manifest(trial)
            assertEquals(emptyList(), manifest.overrides)
            return manifest.accepted.map { "$it" }
        }
        val side = night.scenario.items.single { it.id == 313L }
        assertEquals(listOf("Step chowki7_plant: 60 -> 50"), changed(night.copy(steps = night.steps.map { if (it is Step.Plant) it.copy(seconds = 50) else it })))
        assertEquals(listOf("Step chowki7_defend: 210 -> 200"), changed(night.attack { copy(seconds = 200) }))
        assertEquals(listOf("Group 3 advances: 4200 -> 4300"), changed(night.attack { copy(probes = probes.map { if (it == attack.probes.last()) it.copy(advances = 4300) else it }) }))
        assertEquals(listOf("Rounds in item 313: ${side.count} -> ${side.count + 1}"), changed(night.item(313) { it.copy(count = it.count + 1) }))
        val (gone) = changed(night.with(PEHREDAR, 3)).also { assertEquals(1, it.size, "$it") }
        assertTrue(gone.startsWith("Man ") && gone.endsWith("-> none"), gone)
        val (come) = changed(night.with(DHAAVA, 4)).also { assertEquals(1, it.size, "$it") }
        assertTrue(come.contains(" of group 3: none -> dhaava at "), come)
        assertEquals(listOf("Entrances", "Help"), changed(night.help(2)).map { it.substringBefore(':') })

        // An experiment may change anything, but its manifest says that it cannot be shipped.
        val cheat = night.map { copy(kit = Kit(vest = ArmourLevel.entries.last()), setups = setups + BetterShots) }
        assertEquals(2, night.manifest(cheat).overrides.size, "${night.manifest(cheat)}")
        // The night that everybody starts is still the authored one, whatever was tried above.
        assertEquals(nightWithDoor().first, FirstNight.mission)
    }
}

private val DEVICES = listOf(303L, 304L)

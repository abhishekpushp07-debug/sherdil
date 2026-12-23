package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import com.google.gson.JsonParser
import java.io.File
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class StatesTest {
    @Test
    fun `States · every foe starts in routine`() {
        val world = field(Vec2(5.0, 5.0), Vec2(9.0, 5.0), Vec2(13.0, 5.0))
        assertEquals(State.Routine, Minds.of(world)[world.foes[0]].state, "Before the first tick")
        world.play(100, Rules.BASE.withMinds())
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        assertEquals(State.Routine, Minds.of(world)[world.foes[3]].state, "Before his first tick")
        world.play(1, Rules.BASE.withMinds())
        val minds = world.foes.map { Minds.of(world)[it] }
        assertEquals(List(4) { State.Routine }, minds.map { it.state })
        assertNotSame(minds[0], minds[1], "Two men share one mind")
    }

    @Test
    fun `States · each man keeps one mind from his first tick, also when he comes late`() {
        val world = field(Vec2(5.0, 5.0), Vec2(9.0, 5.0))
        world.play()
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        world.play()
        for (foe in world.foes) assertSame(Minds.of(world)[foe], Minds.of(world)[foe], "Foe ${foe.id} has no mind of his own")
        assertEquals(setOf("n022"), world.parts.keys - "n021")
    }

    @Test
    fun `States · looking at a mind does not change the world`() {
        val world = field(Vec2(5.0, 5.0))
        fun look() {
            val before = world.fingerprint()
            world.foes.forEach { Minds.of(world)[it].state }
            assertEquals(before, world.fingerprint())
        }
        look()
        world.play()
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        look()
    }

    @Test
    fun `States · thresholds move him up`() {
        fun after(aware: Double, from: State = State.Routine): State {
            val world = field(Vec2(20.0, 20.0))
            world.play()
            world.mind().state = from
            world.sense().aware = aware
            world.sense().hear(world, Vec2(5.0, 5.0))
            world.sense().see(world, Vec2(6.0, 6.0), tick = 0, now = aware >= 100.0)
            val changes = world.play().filterIsInstance<Changed>()
            val state = world.mind().state
            assertEquals(if (state::class == from::class) emptyList() else listOf(from to state), changes.map { it.from to it.to })
            return state
        }

        val spot = Vec2(5.0, 5.0)
        val seen = Vec2(6.0, 6.0)
        assertEquals(State.Routine, after(34.999))
        assertEquals(State.Suspicious(spot), after(35.0))
        assertEquals(State.Suspicious(spot), after(69.999))
        assertEquals(State.Alert(spot), after(70.0))
        assertEquals(State.Alert(spot), after(99.999))
        assertEquals(State.Combat(seen), after(100.0), "A noise never tells him whom to fight")
        assertEquals(State.Alert(spot), after(70.0, from = State.Suspicious(seen)))
        assertEquals(State.Combat(seen), after(100.0, from = State.Suspicious(spot)))
        assertEquals(State.Combat(seen), after(100.0, from = State.Alert(spot)))
        assertEquals(State.Alert(spot), after(50.0, from = State.Alert(spot)), "He does not calm down by himself")
        assertEquals(State.Combat(seen), after(100.0, from = State.Combat(seen)), "He is in the fight already")
        assertEquals(State.Combat(seen), after(70.0, from = State.Combat(seen)))
    }

    @Test
    fun `States · what he notices in a tick moves him in the same tick`() {
        val world = field(Vec2(20.0, 20.0))
        world.play(1, Rules.BASE.withMinds().with(Stage.SENSES) {
            world.sense().aware = 70.0
            world.sense().hear(world, Vec2(5.0, 5.0))
        })
        assertEquals(State.Alert(Vec2(5.0, 5.0)), world.mind().state)
    }

    @Test
    fun `States · with real eyes he grows sure step by step and then fights`() {
        val there = Vec2(20.0, 10.0)
        val world = field(Vec2(20.0, 30.0), Vec2(22.0, 30.0), soldier = there)
        world.foes[1].heading = PI
        val changes = world.play(60, Rules.BASE.withMinds()).filterIsInstance<Changed>()
        assertEquals(
            listOf(State.Suspicious(there) to Why.SAW, State.Alert(there) to Why.SAW, State.Combat(there) to Why.CONFIRMED),
            changes.filter { it.who == world.foes[0].id }.map { it.to to it.why },
        )
        assertEquals(State.Routine, world.mind(world.foes[1]).state, "The man who looks the other way knows nothing")
    }

    @Test
    fun `States · a slow kind takes half as long again to be sure`() {
        // Counted from the first tick he sees him, because an unaware man looks only on every third tick.
        fun ticksToFight(factor: Double): Int {
            val world = field(Vec2(20.0, 40.0), soldier = Vec2(20.0, 10.0))
            world.sense().noticeFactor = factor
            var seen = 0
            while (world.mind().state !is State.Combat && seen < 300) {
                world.play(1, Rules.BASE.withMinds())
                if (world.sense().lastSeen != null) seen++
            }
            return seen
        }
        assertEquals(1.2 * 30, ticksToFight(1.0).toDouble(), 1.0)
        assertEquals(1.8 * 30, ticksToFight(1.5).toDouble(), 1.0)
    }

    @Test
    fun `States · whoever N022 does not move comes to rest until someone else moves him`() {
        val stops = listOf<(World) -> Unit>(
            { it.foes[0].hp = 0.0 }, { it.foes[0].surrendered = true }, { it.sense().far = true }, { it.mind().out = true },
        )
        for (stop in stops) {
            val world = field(Vec2(20.0, 20.0))
            world.foes[0].velocity = Vec2(1.4, 0.0)
            stop(world)
            world.play()
            assertEquals(Vec2(0.0, 0.0), world.foes[0].velocity)
            world.play(1, RULES.with(Stage.AI) { it.foes[0].velocity = Vec2(3.0, 0.0) })
            assertEquals(Vec2(3.0, 0.0), world.foes[0].velocity, "A later phase may still move him")
        }
    }

    @Test
    fun `States · a shot at the end of a tick alarms him on the next`() {
        val world = field(Vec2(20.0, 40.0))
        val spot = Vec2(20.0, 50.0)
        val rules = Rules.BASE.withMinds()
        world.play(5, rules)
        assertEquals(emptyList(), world.play(1, rules.with(Stage.FIRE) { it.events += Event.Noise(0, spot, 80.0) }).filterIsInstance<Changed>())
        assertEquals(listOf(Changed(1, State.Routine, State.Alert(spot), Why.HEARD)), world.play(1, rules).filterIsInstance<Changed>())
    }

    @Test
    fun `States · a man who is told goes on alert at the place he was told of`() {
        val world = field(Vec2(20.0, 40.0))
        val spot = Vec2(20.0, 50.0)
        val rules = Rules.BASE.withMinds()
        world.play(5, rules)
        world.play(1, rules.with(Stage.AI) {
            world.sense().heard = Heard(spot, world.tick, radius = 0.0, blur = 0.0)
            raise(world, world.foes[0], Notice.ALERT, spot)
        })
        assertEquals(State.Routine, world.mind().state)
        world.play(1, rules)
        assertEquals(State.Alert(spot), world.mind().state)
    }

    @Test
    fun `States · what he is told may be older than his last tick`() {
        val spot = Vec2(20.0, 50.0)
        val told = { world: World ->
            world.sense().heard = Heard(spot, world.tick - 90, radius = 0.0, blur = 0.0)
            raise(world, world.foes[0], Notice.ALERT, spot)
            world.play()
        }
        val calm = field(Vec2(20.0, 40.0))
        calm.play(101)
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Alert(spot), Why.HEARD)), told(calm))

        // This one heard a step of his own later than that. The older report is not news, but it makes him sure.
        val step = Vec2(20.0, 45.0)
        val wary = field(Vec2(20.0, 40.0))
        wary.play(100)
        wary.sense().aware = 35.0
        wary.sense().hear(wary, step)
        wary.play()
        assertEquals(listOf<Event>(Changed(1, State.Suspicious(step), State.Alert(spot), Why.HEARD)), told(wary))
    }

    @Test
    fun `States · a place he saw is exact although an older sound was not`() {
        val seen = Vec2(5.0, 5.0)
        val world = field(Vec2(20.0, 20.0))
        world.play(50)
        world.sense().heard = Heard(Vec2(9.0, 9.0), 10, 6.0, blur = 5.0)
        world.sense().see(world, seen)
        world.sense().aware = 35.0
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Suspicious(seen), Why.SAW)), world.play())
    }

    @Test
    fun `States · a shot from the very place he glimpsed is a thing he heard`() {
        val spot = Vec2(20.0, 20.0)
        val world = field(Vec2(20.0, 40.0), soldier = spot)
        val rules = Rules.BASE.withMinds()
        while (world.sense().aware < 20.0) world.play(1, rules)
        // He looks away, and that is where he stands guard from now on.
        world.foes[0].heading = PI
        world.mind().facing = PI
        world.play(150, rules)
        assertEquals(State.Routine, world.mind().state)
        world.play(1, rules.with(Stage.FIRE) { it.events += Event.Noise(0, spot, 80.0) })
        assertEquals(listOf(Changed(1, State.Routine, State.Alert(spot), Why.HEARD)), world.play(1, rules).filterIsInstance<Changed>())
    }

    @Test
    fun `States · a man who is made to kneel stays down until he is let go`() {
        val world = field(Vec2(20.0, 20.0))
        val foe = world.foes[0]
        val kneeling = RULES.with(Stage.AI) {
            world.mind().taken = true
            world.mind().pose = Pose.KNEEL
            foe.stance = Stance.CROUCH
        }
        world.play(1, kneeling)
        repeat(30) {
            world.play(1, RULES.with(Stage.AI) { assertEquals(Pose.KNEEL to Stance.CROUCH, world.mind().pose to foe.stance) }.with(Stage.AI) {
                world.mind().taken = true
            })
        }
        world.play(2)
        assertEquals(Pose.STAND to Stance.STAND, world.mind().pose to foe.stance)
    }

    @Test
    fun `States · the newer of ear and eye gives the spot`() {
        val eye = Vec2(6.0, 6.0)
        val ear = Vec2(5.0, 5.0)
        fun after(aware: Double, seen: Long?, heard: Long?, now: Boolean = false): Changed? {
            val world = field(Vec2(20.0, 20.0))
            world.sense().aware = aware
            if (seen != null) world.sense().see(world, eye, seen, now)
            if (heard != null) world.sense().hear(world, ear, heard)
            return world.play().filterIsInstance<Changed>().singleOrNull()
        }

        assertEquals(Changed(1, State.Routine, State.Suspicious(ear), Why.HEARD), after(35.0, seen = 40, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Suspicious(eye), Why.SAW), after(35.0, seen = 50, heard = 40))
        assertEquals(Changed(1, State.Routine, State.Alert(eye), Why.SAW), after(70.0, seen = 50, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Suspicious(eye), Why.SAW), after(35.0, seen = 50, heard = null))
        assertEquals(Changed(1, State.Routine, State.Suspicious(ear), Why.HEARD), after(35.0, seen = null, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Combat(eye), Why.CONFIRMED), after(100.0, seen = 40, heard = 50, now = true))
        assertEquals(
            Changed(1, State.Routine, State.Alert(ear), Why.HEARD), after(100.0, seen = 40, heard = 50),
            "A shout makes him sure, but he fights only a man he sees",
        )
        assertEquals(Changed(1, State.Routine, State.Alert(ear), Why.HEARD), after(100.0, seen = null, heard = 50))
        assertEquals(null, after(100.0, seen = null, heard = null), "He knows of no place at all")
    }

    @Test
    fun `States · a man who lost sight fights again only when he sees`() {
        val old = Vec2(6.0, 6.0)
        val new = Vec2(8.0, 6.0)
        val world = field(Vec2(20.0, 20.0))
        world.mind().state = State.Lost(old)
        world.sense().see(world, old)
        world.sense().aware = 100.0
        world.play(45)
        assertEquals(State.Lost(old), world.mind().state, "Awareness left over from the fight is not sight")
        world.sense().see(world, new, now = true)
        assertEquals(listOf(Changed(1, State.Lost(old), State.Combat(new), Why.SAW)), world.play().filterIsInstance<Changed>())
    }

    @Test
    fun `States · kind hooks and warned acts work`() {
        val spot = Vec2(5.0, 5.0)
        val world = field(Vec2(20.0, 20.0))
        val foe = world.foes[0]
        world.play()

        // A later phase fights for him: it moves him, poses him and sets the mark.
        var fighting = true
        val rules = RULES.with(Stage.AI) {
            if (fighting) {
                world.mind().taken = true
                world.mind().pose = Pose.POINT
                foe.velocity = Vec2(2.0, 0.0)
            }
        }
        world.play(2, rules)
        world.sense().aware = 70.0
        world.sense().see(world, spot)
        world.play(2, rules)
        assertEquals(State.Alert(spot), world.mind().state, "His mind goes on while another phase moves him")
        fighting = false
        world.play(1, rules)
        assertEquals(Vec2(2.0, 0.0) to Pose.POINT, foe.velocity to world.mind().pose, "The mark holds for one more tick")
        world.play(1, rules)
        assertEquals(Vec2(0.0, 0.0) to Pose.AIM, foe.velocity to world.mind().pose, "The mark lapses")
    }

    @Test
    fun `States · a tick that changes his mind leaves his body still`() {
        val world = field(Vec2(20.0, 20.0))
        world.foes[0].velocity = Vec2(1.4, 0.0)
        world.sense().aware = 70.0
        world.sense().see(world, Vec2(5.0, 5.0))
        world.play()
        assertEquals(Pose.STAND to Vec2(0.0, 0.0), world.mind().pose to world.foes[0].velocity)
        world.play()
        assertEquals(Pose.AIM, world.mind().pose)
    }

    /** A rule that runs after the minds and starts one warning of half a second. */
    private fun warnedBy(world: World): Rules {
        var asked = false
        return RULES.with(Stage.AI) {
            if (!asked) assertTrue(startTell(world, world.foes[0], Act.THROW, 0.5), "The warning did not start")
            asked = true
        }
    }

    @Test
    fun `States · a warning comes half a second before the act`() {
        val at = Vec2(20.0, 20.0)
        val world = field(at)
        assertEquals(listOf<Event>(Tell(1, Act.THROW, at, 0.5)), world.play(1, warnedBy(world)))
        assertEquals(emptyList(), world.play(14))
        assertEquals(listOf<Event>(Acted(1, Act.THROW)), world.play())
        assertEquals(emptyList(), world.play(60))
    }

    @Test
    fun `States · a second warning waits until the first is over`() {
        val world = field(Vec2(20.0, 20.0))
        world.play(1, warnedBy(world))
        var again: Boolean? = null
        val rules = RULES.with(Stage.AI) { again = startTell(world, world.foes[0], Act.DIVE, 0.1) }
        assertEquals(emptyList(), world.play(14, rules))
        assertEquals(false, again)
        assertEquals(listOf<Event>(Acted(1, Act.THROW), Tell(1, Act.DIVE, Vec2(20.0, 20.0), 0.1)), world.play(1, rules))
        assertEquals(true, again)
    }

    @Test
    fun `States · a warning that is taken back leads to nothing`() {
        val world = field(Vec2(20.0, 20.0))
        world.play(1, warnedBy(world))
        world.play(5)
        cancelTell(world, world.foes[0])
        assertEquals(emptyList(), world.play(60))
        // He is free to announce something else, and a man without a warning loses nothing.
        cancelTell(world, world.foes[0])
        assertEquals(true, startTell(world, world.foes[0], Act.DIVE, 0.5))
        val before = field(Vec2(20.0, 20.0))
        val print = before.fingerprint()
        cancelTell(before, before.foes[0])
        assertEquals(print, before.fingerprint())
    }

    @Test
    fun `States · the dead, the surrendered and those who run away do nothing they announced`() {
        val stops = listOf<(World) -> Unit>({ it.foes[0].hp = 0.0 }, { it.foes[0].surrendered = true }, { it.mind().out = true })
        for (stop in stops) {
            val world = field(Vec2(20.0, 20.0))
            world.play(1, warnedBy(world))
            world.play(12)
            world.play()
            stop(world)
            val body = listOf(world.foes[0].pos, world.foes[0].heading, world.mind().pose)
            world.sense().aware = 100.0
            world.sense().see(world, Vec2(5.0, 5.0), now = true)
            val draw = world.rng.copy().next()
            assertEquals(emptyList(), world.play(60))
            assertEquals(State.Routine, world.mind().state)
            assertEquals(body, listOf(world.foes[0].pos, world.foes[0].heading, world.mind().pose))
            assertEquals(draw, world.rng.copy().next(), "He used up a draw")
            var started: Boolean? = null
            val late = RULES.with(Stage.AI) { started = startTell(world, world.foes[0], Act.DIVE, 0.1) }
            assertEquals(emptyList(), world.play(1, late))
            assertEquals(false, started)
            world.foes[0].surrendered = false
            world.mind().out = false
            world.foes[0].hp = 50.0
            world.sense().aware = 0.0
            assertEquals(emptyList(), world.play(60), "The announced act is forgotten, not kept for later")
        }
    }

    @Test
    fun `States · every act of the design has a warning`() {
        val kinds = JsonParser.parseString(File(System.getProperty("repo"), "design2/enemies.json").readText()).asJsonArray
        val acts = kinds.map { it.asJsonObject["act"].asString.uppercase() }
        assertEquals(12, acts.size)
        assertEquals(acts.toSet(), Act.entries.map { it.name }.toSet())
    }

    @Test
    fun `States · a far foe waits and takes up his work again`() {
        val world = field(Vec2(20.0, 20.0))
        val foe = world.foes[0]
        world.play(1, warnedBy(world))
        world.play(10)
        world.sense().far = true
        world.mind().taken = true
        // The director walks him while he is far, and he would have plenty to react to.
        foe.pos = Vec2(35.0, 20.0)
        foe.velocity = Vec2(1.4, 0.0)
        world.sense().aware = 100.0
        world.sense().see(world, Vec2(5.0, 5.0), now = true)
        // Only the warning ends, because by the time he is near again it would come from nowhere.
        val before = world.copy().also { cancelTell(it, it.foes[0]) }
        assertEquals(emptyList(), world.play(300))
        assertEquals(before.mindsPrint(), world.mindsPrint())
        assertEquals(before.rng.next(), world.rng.copy().next(), "He used up a draw")
        assertEquals(listOf(Vec2(35.0, 20.0), Vec2(0.0, 0.0), 0.0), listOf(foe.pos, foe.velocity, foe.heading))

        world.sense().far = false
        world.sense().aware = 0.0
        foe.velocity = Vec2(1.4, 0.0)
        assertEquals(emptyList(), world.play())
        assertEquals(Vec2(0.0, 0.0), foe.velocity, "An old mark does not outlive the time far away")
        assertEquals(emptyList(), world.play(60), "He does what he announced long ago")
    }

    @Test
    fun `States · a noise heard while far is acted on once`() {
        val old = Vec2(30.0, 20.0)
        val new = Vec2(20.0, 30.0)
        fun back(vararg louds: Double): List<Event> {
            val world = field(Vec2(20.0, 20.0))
            world.sense().hear(world, Vec2(1.0, 1.0))
            world.play(5)
            world.sense().far = true
            louds.forEachIndexed { index, loud ->
                world.play(20)
                world.sense().hear(world, if (index == louds.lastIndex) new else old, loud = loud)
            }
            world.play(300)
            world.sense().far = false
            val first = world.play()
            assertEquals(emptyList(), world.play(100), "Old news is not news again")
            return first
        }

        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Suspicious(new), Why.HEARD)), back(6.0))
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Alert(new), Why.HEARD)), back(40.0))
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Suspicious(new), Why.HEARD)), back(80.0, 39.9))
        // A round that hits him or passes close by is felt, and that has no radius.
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Alert(new), Why.HEARD)), back(0.0))
        assertEquals(emptyList(), back(), "He had dealt with that noise before he was far")
    }

    @Test
    fun `States · a noise at the end of his last near tick is not lost`() {
        val world = field(Vec2(20.0, 20.0))
        val spot = Vec2(5.0, 5.0)
        world.play(5)
        world.play(1, RULES.with(Stage.END) { world.sense().hear(world, spot) })
        world.sense().far = true
        world.play(300)
        world.sense().far = false
        assertEquals(listOf<Event>(Changed(1, State.Routine, State.Suspicious(spot), Why.HEARD)), world.play())
    }

    @Test
    fun `States · what becomes of a warning when something happens to the man`() {
        // Seven ticks of the fifteen are left. Each change lasts for four ticks, and then he is as before.
        val fates = listOf<Triple<String, (World, Boolean) -> Unit, Boolean>>(
            Triple("far away", { world, on -> world.sense().far = on }, false),
            Triple("on the run", { world, on -> world.mind().out = on }, false),
            Triple("surrendered", { world, on -> world.foes[0].surrendered = on }, false),
            Triple("dead", { world, on -> world.foes[0].hp = if (on) 0.0 else 100.0 }, false),
            Triple("moved by another phase", { world, on -> world.mind().taken = on }, true),
            Triple("pinned", { world, on -> world.mind().pinned = on }, true),
        )
        for ((name, change, acts) in fates) {
            val world = field(Vec2(20.0, 20.0))
            world.play(1, warnedBy(world))
            world.play(8)
            val acted = List(60) { tick ->
                if (tick < 4) change(world, true) else if (tick == 4) change(world, false)
                world.play().filterIsInstance<Acted>().map { tick }
            }.flatten()
            assertEquals(if (acts) listOf(6) else emptyList(), acted, name)
            assertEquals(true, startTell(world, world.foes[0], Act.SHOT, 0.5), "$name: he cannot announce anything again")
        }
    }

    @Test
    fun `States · a far man announces nothing`() {
        val world = field(Vec2(20.0, 20.0))
        world.sense().far = true
        var started: Boolean? = null
        assertEquals(emptyList(), world.play(1, RULES.with(Stage.AI) { started = startTell(world, world.foes[0], Act.DIVE, 0.1) }))
        assertEquals(false, started)
    }

    @Test
    fun `States · a warning runs on while another phase moves him and while his mind changes`() {
        val world = field(Vec2(20.0, 20.0))
        val rules = RULES.with(Stage.AI) { world.mind().taken = true }
        world.play(1, warnedBy(world))
        world.play(5, rules)
        world.sense().aware = 70.0
        world.sense().see(world, Vec2(5.0, 5.0))
        assertEquals(emptyList(), world.play(9, rules).filterIsInstance<Acted>())
        assertEquals(listOf<Event>(Acted(1, Act.THROW)), world.play(1, rules))
    }

    @Test
    fun `States · a warning lasts to the nearest tick`() {
        for ((seconds, ticks) in listOf(0.35 to 11, 0.55 to 17, 2.3 to 69)) {
            val world = field(Vec2(20.0, 20.0))
            startTell(world, world.foes[0], Act.RUSH, seconds)
            assertEquals(emptyList(), world.play(ticks - 1))
            assertEquals(listOf<Event>(Acted(1, Act.RUSH)), world.play())
        }
    }

    @Test
    fun `States · a newcomer who is taken in his first tick is left alone on the next`() {
        val world = field(Vec2(20.0, 20.0))
        world.play(50)
        world.addFoe(FoeKind.DHAAVA, Vec2(30.0, 30.0))
        val foe = world.foes[1]
        world.mind(foe).taken = true
        world.mind(foe).pose = Pose.POINT
        foe.velocity = Vec2(2.0, 0.0)
        world.play()
        assertEquals(Pose.POINT to Vec2(2.0, 0.0), world.mind(foe).pose to foe.velocity)
    }

    @Test
    fun `States · the first tick back from far away changes only his mind`() {
        val world = field(Vec2(20.0, 20.0))
        world.mind().enter(State.Lost(Vec2(5.0, 5.0)))
        world.play()
        world.sense().far = true
        world.play(10)
        world.sense().far = false
        world.mind().pose = Pose.SIT
        fun body() = listOf(world.foes[0].pos, world.foes[0].heading, world.mind().pose)
        val before = body()
        world.play()
        assertEquals(before, body(), "A later phase could not take him in time")
        world.play()
        assertEquals(Pose.AIM, world.mind().pose)
    }

    @Test
    fun `States · one tick far away is enough to miss a noise, and he does not hear it twice`() {
        val world = field(Vec2(20.0, 20.0))
        fun farFor(ticks: Int) {
            world.sense().far = true
            world.play(ticks)
            world.sense().far = false
        }
        world.play(5)
        farFor(1)
        world.sense().hear(world, Vec2(5.0, 5.0), tick = world.tick - 1)
        assertEquals(1, world.play().size)
        world.mind().enter(State.Routine)
        farFor(1)
        assertEquals(emptyList(), world.play(5))
    }

    @Test
    fun `States · a noise he missed does not turn him away from a fight`() {
        for (state in listOf(State.Combat(Vec2(20.0, 10.0)), State.Lost(Vec2(20.0, 10.0)))) {
            val world = field(Vec2(20.0, 20.0))
            world.mind().enter(state)
            world.play()
            world.sense().far = true
            world.play(3)
            world.sense().hear(world, Vec2(5.0, 5.0), loud = 80.0)
            world.play(3)
            world.sense().far = false
            assertEquals(emptyList(), world.play(3))
            assertEquals(state, world.mind().state)
        }
    }

    @Test
    fun `States · a man who arrives far away gets his mind only when he comes near`() {
        val world = field(Vec2(20.0, 20.0))
        world.play(10)
        world.addFoe(FoeKind.DHAAVA, Vec2(40.0, 20.0))
        val newcomer = world.foes[1]
        world.sense(newcomer).far = true
        world.play()
        assertEquals(field(Vec2(20.0, 20.0)).also { it.play(11) }.mindsPrint(), world.mindsPrint())
        world.sense(newcomer).hear(world, Vec2(5.0, 5.0))
        world.play(10)
        world.sense(newcomer).far = false
        assertEquals(listOf<Event>(Changed(newcomer.id, State.Routine, State.Suspicious(Vec2(5.0, 5.0)), Why.HEARD)), world.play())
    }

    private fun World.mindsPrint() = Digest().also { Minds.of(this).digest(it) }.value

    @Test
    fun `States · a warning ends with one tick far away, also for a man who has not had a thought yet`() {
        for (new in listOf(false, true)) for (away in listOf(1, 100)) for (begun in listOf(0, 14)) {
            if (new && begun > 0) continue
            val world = field(Vec2(20.0, 20.0))
            world.play(5)
            if (new) {
                world.foes.clear()
                world.addFoe(FoeKind.DHAAVA, Vec2(20.0, 20.0))
            }
            assertTrue(startTell(world, world.foes[0], Act.THROW, 0.5))
            world.play(begun)
            world.sense().far = true
            world.play(away)
            world.sense().far = false
            assertEquals(emptyList(), world.play(60).filterIsInstance<Acted>(), "New $new, away $away, after $begun")
        }
    }
}

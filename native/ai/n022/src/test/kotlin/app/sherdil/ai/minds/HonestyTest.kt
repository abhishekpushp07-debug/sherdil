package app.sherdil.ai.minds

import app.sherdil.ai.senses.assertNoCheating
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Enemies know only what their own senses tell them. */
class HonestyTest {
    /** Strings stay in, so a comment mark in a string hides nothing, and what a template in a string reads is seen too. */
    private val textOrComment = Regex("\"{3}.*?\"{3}|\"(?:\\\\.|[^\"\\\\\n])*\"|'(?:\\\\.|[^'\\\\])+'|/\\*.*?\\*/|//[^\n]*", RegexOption.DOT_MATCHES_ALL)

    /** Where the soldier is, whom he sees, what his player presses, what happened where no foe may have noticed, and ways round this scan. */
    private val secrets = Regex(
        """\b(soldier|visible|controls|lastControls|canSee|Step|Noise|Shot|javaClass|java|getMethod|getDeclaredField|reflect)\b|\bevents\b(?!\s*\+=)""",
    )

    private fun code(source: String) = textOrComment.replace(source) { if (it.value.startsWith("/")) "" else it.value }

    private fun leaks(source: String) = secrets.findAll(code(source)).map { it.value }.toList()

    /** A map is plain data. It names the soldier once, to say where he starts, and touches no world that is being played. */
    private fun mapFaults(source: String) = leaks(code(source).replaceFirst(Regex("""\bsoldier = Vec2\("""), "")) +
        Regex("""\b([Ww]orld|Rules?|Stage)\b""").findAll(code(source)).map { it.value }

    @Test
    fun `Honesty · the code of the minds never reads the soldier`() {
        val main = File(System.getProperty("repo"), "native/ai/n022/src/main")
        val files = main.walk().filter { it.isFile }.toList()
        assertEquals(emptyList(), files.filter { it.extension != "kt" }, "The scan cannot read these")
        val (maps, sources) = files.partition { it.parentFile.name == "scenarios" }
        for (map in maps) assertEquals(emptyList(), mapFaults(map.readText()), "$map does more than place things")
        assertTrue(sources.any { it.name == "Minds.kt" }, "The scan found no code in $main")
        for (source in sources) assertEquals(emptyList(), leaks(source.readText()), "$source looks at the soldier")
    }

    @Test
    fun `Honesty · the scan catches a cheat and ignores a comment`() {
        assertEquals(listOf("soldier"), leaks("val at = world.soldier.pos // the soldier"))
        assertEquals(listOf("soldier"), leaks("with(world) { soldier.pos }"))
        assertEquals(listOf("events", "Shot"), leaks("world.events.filterIsInstance<Event.Shot>()"))
        assertEquals(emptyList(), leaks("/** The soldier\n * is visible. */ val soldiers = 1"))
        val q = '"'
        val hidden = listOf(
            "val a = $q/*$q\nval p = world.soldier.pos\nval b = $q*/$q",
            "val a = $q//$q; val p = world.soldier.pos",
            "val a = $q\\$q//$q; val p = world.soldier.pos",
            "val a = $q\${world.soldier.pos}$q",
            "val c = '$q'; val p = world.soldier.pos // $q",
        )
        for (cheat in hidden) assertEquals(listOf("soldier"), leaks(cheat), cheat)
        assertEquals(emptyList(), leaks("val a = 1 // world.soldier\n/* $q world.soldier $q */"))
        assertTrue(leaks("w.javaClass.getMethod($q$q)").isNotEmpty())
    }

    @Test
    fun `Honesty · a map that moves men to the soldier is caught`() {
        val camp = File(System.getProperty("repo"), "native/ai/n022/src/main/kotlin/app/sherdil/ai/minds/scenarios/Camp.kt").readText()
        assertEquals(emptyList(), mapFaults(camp))
        val cheat = "Rule { world -> for (foe in world.foes) foe.pos = world.soldier.pos }"
        assertEquals(listOf("soldier", "Rule", "world", "world", "world"), mapFaults(camp + cheat))
        assertEquals(listOf("soldier"), mapFaults(camp + "val hook = with(live) { soldier.pos }"))
        // A map can also give his start by position, without his name.
        val unnamed = camp.replace(Regex("""\bsoldier\s*=\s*"""), "")
        assertEquals(listOf("soldier"), mapFaults(unnamed + "val hook = with(live) { soldier.pos }"))
        assertEquals(listOf("soldier", "Rules", "Stage"), mapFaults(unnamed + "val spy = Rules.BASE.with(Stage.AI) { w -> for (foe in w.foes) foe.pos = w.soldier.pos }"))
    }

    @Test
    fun `Honesty · nobody in a mixed crowd acts on a soldier who hides`() {
        val rules = Rules.BASE.withMinds()
        assertNoCheating(rules)
        var planned = 0
        // The same with duties. The places are where some of them start, so there is room.
        assertNoCheating(rules) { plan ->
            val places = plan.foes.map { Place("${it.id}", it.pos) }
            val duties = mapOf(3L to Duty.Patrol(listOf("3", "5")), 4L to Duty.Post("4", 1.0), 6L to Duty.Sleep("6"), 7L to Duty.Work("7"))
            plan.copy(setups = plan.setups + Roster(places, duties)).takeIf { it.problems().isEmpty() }?.also { planned++ } ?: plan
        }
        assertTrue(planned >= 75, "Only $planned worlds had duties")
    }

    @Test
    fun `Honesty · a foe acts the same wherever an unseen silent soldier stands`() {
        val here = Vec2(5.0, 5.0)
        val states = listOf(State.Routine, State.Suspicious(here), State.Alert(here), State.Combat(here), State.Lost(here))
        // In both worlds he crouches behind a high wall, once close by and once far away.
        val (near, away) = listOf(Vec2(20.0, 30.0), Vec2(50.0, 50.0)).map { soldier ->
            val world = field(*Array(states.size) { Vec2(10.0 + 8 * it, 20.0) }, soldier = soldier)
            for (at in listOf(Vec2(20.0, 30.0), Vec2(50.0, 50.0))) {
                world.addCover(CoverKind.BRICK_WALL, Shape.Box(at.x - 8.0, at.y - 1.5, 16.0, 0.5))
            }
            world.addCover(CoverKind.CRATE, Shape.Box(8.0, 8.0, 1.0, 1.0))
            world.foes.forEachIndexed { index, foe -> world.mind(foe).state = states[index] }
            List(1800) {
                val events = world.play(1, Rules.BASE.withMinds())
                assertTrue(world.foes.none { canSee(world, it, world.soldier) || world.sense(it).seesNow }, "Someone sees him")
                val men = world.foes.map { listOf(it.pos, it.heading, it.stance, world.mind(it).state, world.mind(it).pose) }
                Triple(events, men, world.rng.copy().next())
            }
        }
        assertEquals(near, away)
        // Two men who stand still would prove nothing.
        val searcher = near.map { (_, men) -> men[2][0] as Vec2 }
        assertTrue(searcher.any { distance(it, here) < 0.01 } && searcher.count { distance(it, Vec2(8.5, 8.5)) < 1.5 } >= 45, "Nobody searched")
    }
}

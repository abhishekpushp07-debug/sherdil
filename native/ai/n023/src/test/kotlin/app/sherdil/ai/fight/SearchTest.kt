package app.sherdil.ai.fight

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import app.sherdil.rules.fingerprint
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.ai.minds.Walk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchTest {
    @Test
    fun `Nav · searches stay inside the tick budget`() {
        val world = largeMap(foes = 60)
        val fighting = searching(world)
        val askers = world.foes.take(30)
        // Each man wants to be where another man stands, so both ends are open.
        val goals = askers.zip(world.foes.drop(30)) { _, other -> other.pos }
        for ((foe, to) in askers zip goals) fighting.ask(foe, to)
        var most = 0
        var total = 0
        repeat(120) {
            val nodes = fighting.search(world)
            most = maxOf(most, nodes)
            total += nodes
        }
        assertEquals(1500, most)
        assertTrue(total > 10_000, "The searches are too easy to prove anything: $total nodes")
        assertTrue(askers.none(fighting::waits), "All must finish within 120 ticks")
        for ((foe, to) in askers zip goals) assertEquals(findPath(gridOf(world), foe.pos, to)?.points, fighting.pathOf(foe))
    }

    @Test
    fun `Nav · whoever asks first is answered first, and a sealed goal is refused at once`() {
        val world = largeMap(foes = 20)
        val fighting = searching(world)
        val hard = world.foes.filter { !gridOf(world).clear(it.pos, corner) }
        for (foe in hard) fighting.ask(foe, corner)
        val order = mutableListOf<Long>()
        while (hard.any(fighting::waits)) {
            fighting.search(world)
            order += hard.filter { it.id !in order && !fighting.waits(it) }.map { it.id }
        }
        assertEquals(hard.map { it.id }, order)

        for (side in listOf(Shape.Box(80.0, 80.0, 5.0, 0.2), Shape.Box(80.0, 85.0, 5.2, 0.2), Shape.Box(80.0, 80.0, 0.2, 5.0), Shape.Box(85.0, 80.0, 0.2, 5.0))) {
            world.addCover(CoverKind.BRICK_WALL, side)
        }
        fighting.refresh(world)
        val inside = (81..83).flatMap { x -> (81..83).map { Vec2(x + 0.5, it + 0.5) } }.first { gridOf(world).clear(it, it) }
        fighting.ask(hard[0], inside)
        assertEquals(BEGINNING, fighting.search(world))
        assertTrue(fighting[hard[0]].route.stuck)
    }

    @Test
    fun `Nav · what the last tick spent belongs in the fingerprint`() {
        val world = largeMap(foes = 1)
        val foe = world.foes[0]
        val fighting = searching(world)
        fighting.search(world)
        val rested = world.fingerprint()
        assertEquals(0, fighting.spentLastTick)
        // He asks and takes it back while the search runs, so only the nodes it spent are left of it.
        fighting.ask(foe, corner)
        assertTrue(fighting.search(world) > 0)
        fighting.keepOnly(world, emptySet())
        assertFalse(fighting.waits(foe))
        assertTrue(fighting.spentLastTick > 0)
        assertNotEquals(rested, world.fingerprint())
    }

    @Test
    fun `Nav · he keeps his old path until the new one comes`() {
        val world = largeMap(foes = 1)
        val foe = world.foes[0]
        val fighting = searching(world)
        fighting.ask(foe, Vec2(3.5, 3.5))
        while (fighting.waits(foe)) fighting.search(world)
        val old = assertNotNull(fighting.pathOf(foe))
        fighting.ask(foe, corner)
        assertTrue(fighting.waits(foe))
        while (fighting.waits(foe)) {
            assertEquals(old, fighting.pathOf(foe))
            fighting.search(world)
        }
        assertEquals(corner, fighting.pathOf(foe)?.last())
    }

    @Test
    fun `Nav · a world copied in the middle of a search plays on the same`() {
        val world = largeMap(foes = 12)
        val fighting = searching(world)
        for (foe in world.foes) fighting.ask(foe, corner)
        val copies = mutableListOf(world)
        while (world.foes.any(fighting::waits)) {
            // Every copy goes on beside the others, so shared memory would show.
            copies += world.copy()
            val before = world.fingerprint()
            assertEquals(before, copies.last().fingerprint())
            for (copy in copies) Fighting.attach(copy).search(copy)
            assertNotEquals(before, world.fingerprint(), "Progress belongs in the fingerprint")
            assertEquals(1, copies.map { it.fingerprint() }.toSet().size)
        }
        assertTrue(copies.size > 3, "${copies.size}")
    }

    @Test
    fun `Nav · the dead leave the queue and new cover starts the search again`() {
        val world = largeMap(foes = 3)
        val (dead, gone, second) = world.foes
        val fighting = searching(world)
        for (foe in world.foes) fighting.ask(foe, corner)
        fighting.search(world)
        dead.hp = 0.0
        world.foes -= gone
        // A new wall across his way: the answer must be the one for the map as it is now.
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 180.0, 50.0, 0.2))
        repeat(60) { fight.step(world, Input()) }
        assertTrue(world.foes.none(fighting::waits))
        assertNull(fighting.pathOf(dead))
        assertEquals(findPath(Grid(world.size, world.cover), second.pos, corner)?.points, fighting.pathOf(second))
    }

    @Test
    fun `Nav · a far foe keeps only his way`() {
        val world = largeMap(foes = 2)
        val (far, near) = world.foes
        val fighting = searching(world)
        for (foe in world.foes) fighting.ask(foe, corner)
        fighting[far].holds = true
        Senses.of(world)[far].far = true
        // The far man asked first.
        while (fighting.waits(near)) {
            assertTrue(fighting.waits(far), "He waits until the near man has his way")
            check(world.tick < 60) { "The near man never got a way" }
            fight.step(world, Input())
        }
        repeat(60) { fight.step(world, Input()) }
        assertNotNull(fighting.pathOf(far))
        assertFalse(fighting[far].holds)
        assertNotNull(fighting.pathOf(near))
    }

    @Test
    fun `Nav · a far foe on his round walks past a wall between two of its points`() {
        val world = map(60.0, 60.0, CoverKind.BRICK_WALL to Shape.Box(14.0, 41.0, 12.0, 0.6))
        val foe = world.bandookchi(20.0, 38.0)
        val points = listOf(Vec2(20.0, 44.0), Vec2(20.0, 38.0))
        var reached = 0
        // Someone else walks the far ones, five times a second.
        val rules = Rules.EMPTY.withFighting().with(Stage.AI) {
            Senses.of(it)[foe].far = true
            if (it.tick % 6 == 0L && followPath(it, foe, points[reached % 2], 6 * 1.8) == Walk.ARRIVED) reached++
        }
        repeat(1800) { rules.step(world, Input()) }
        assertTrue(reached >= 3, "He reached $reached points in a minute")
    }

    @Test
    fun `Nav · men who fight get their way before those who stroll`() {
        fun ticks(fights: Boolean): Int {
            val world = largeMap(foes = 40)
            val fighting = searching(world)
            for (foe in world.foes) fighting.ask(foe, corner)
            val last = world.foes.last(fighting::waits)
            if (fights) fighting[last].plan = Plan(Step.RUN, ready = 0)
            return generateSequence { fighting.search(world) }.takeWhile { fighting.waits(last) }.count() + 1
        }
        val (fighter, stroller) = ticks(fights = true) to ticks(fights = false)
        assertTrue(fighter * 5 < stroller, "$fighter ticks against $stroller")
    }

    @Test
    fun `Nav · a man who needs cover gets his way before the others in the fight`() {
        fun ticks(step: Step): Int {
            val world = largeMap(foes = 40)
            val fighting = searching(world)
            for (foe in world.foes) fighting[foe].plan = Plan(Step.LOOK, ready = 0)
            for (foe in world.foes) fighting.ask(foe, corner)
            val last = world.foes.last(fighting::waits)
            fighting[last].plan = Plan(step, Spot(1, corner, corner), ready = 0)
            return generateSequence { fighting.search(world) }.takeWhile { fighting.waits(last) }.count() + 1
        }
        val (runner, other) = ticks(Step.RUN) to ticks(Step.LOOK)
        assertTrue(runner * 5 < other, "$runner ticks against $other")
    }

    @Test
    fun `Nav · only a man who chose his cover himself takes the plain way to it`() {
        for (own in listOf(true, false)) {
            val world = largeMap(foes = 1)
            val fighting = searching(world)
            val foe = world.foes[0]
            fighting[foe].plan = Plan(Step.RUN, Spot(1, corner, corner), own = own, ready = 0)
            val threat = Vec2(80.5, 110.5)
            fighting.ask(foe, corner, threat)
            assertEquals(threat.takeUnless { own }, fighting.requests.single().wish.threat)
        }
    }

    @Test
    fun `Nav · a covered search keeps to the budget and gives the same answer after a copy`() {
        val world = largeMap(foes = 12)
        val fighting = searching(world)
        val threat = Vec2(80.5, 110.5)
        for (foe in world.foes) fighting.ask(foe, foe.pos.copy(x = 160 - foe.pos.x), threat)
        val asked = world.foes.filter(fighting::waits)
        val copies = mutableListOf(world)
        while (world.foes.any(fighting::waits)) {
            if (copies.size < 40) copies += world.copy()
            for (copy in copies) assertTrue(Fighting.attach(copy).search(copy) <= 1500)
            assertEquals(1, copies.map { it.fingerprint() }.toSet().size)
        }
        assertTrue(copies.size > 10, "${copies.size}")
        var longer = 0
        for (foe in asked) {
            val to = foe.pos.copy(x = 160 - foe.pos.x)
            val plain = findPath(gridOf(world), foe.pos, to)
            assertEquals(coveredPath(world, foe.pos, to, threat)?.points, fighting.pathOf(foe))
            if (plain != null && fighting[foe].route.path!!.metres > plain.metres * 1.001) longer++
            if (plain != null) assertTrue(fighting[foe].route.path!!.metres < plain.metres * 1.5)
        }
        assertTrue(longer >= 3, "Only $longer men went out of their way")
    }

    @Test
    fun `Nav · a man after a moving goal still gets paths`() {
        // One man follows a leader who walks 5 cm a tick. Finding the way takes far longer than one tick.
        val alone = largeMap(foes = 1)
        val follower = alone.foes[0].also { it.pos = Vec2(3.5, 3.5) }
        val fighting = searching(alone)
        val ends = mutableSetOf<Vec2>()
        for (step in 0..200) {
            fighting.ask(follower, Vec2(150.5, 205.5 + step * 0.05))
            fighting.search(alone)
            fighting.pathOf(follower)?.let { ends += it.last() }
        }
        assertTrue(ends.size >= 10, "${ends.size} paths in 200 ticks")
        while (fighting.waits(follower)) fighting.search(alone)
        assertEquals(Vec2(150.5, 215.5), fighting.pathOf(follower)?.last(), "The newest goal is answered in the end")

        // A short walk whose goal trembles, behind 59 others who keep the queue full.
        val crowded = largeMap(foes = 60)
        val busy = searching(crowded)
        val man = crowded.foes[30]
        val near = generateSequence(1.0) { it + 0.5 }.map { man.pos + Vec2(it, it / 2) }
            .first { gridOf(crowded).clear(it, it + Vec2(0.2, 0.0)) && !gridOf(crowded).clear(man.pos, it) && findPath(gridOf(crowded), man.pos, it) != null }
        var answers = 0
        repeat(600) { tick ->
            for (other in crowded.foes) if (other !== man && !busy.waits(other)) busy.ask(other, crowded.foes[(other.id.toInt() * 7 + tick) % 60].pos)
            val before = busy.pathOf(man)
            busy.ask(man, near + Vec2(0.001 * (tick % 200), 0.0))
            busy.search(crowded)
            if (busy.pathOf(man) !== before) answers++
        }
        assertTrue(answers >= 5, "$answers answers in 600 ticks")
    }

    @Test
    fun `Nav · two hundred men who ask for a sealed room are answered over several ticks`() {
        val world = largeMap(foes = 200)
        for (side in listOf(Shape.Box(80.0, 80.0, 5.0, 0.2), Shape.Box(80.0, 85.0, 5.2, 0.2), Shape.Box(80.0, 80.0, 0.2, 5.0), Shape.Box(85.0, 80.0, 0.2, 5.0))) {
            world.addCover(CoverKind.BRICK_WALL, side)
        }
        val fighting = searching(world)
        fighting.search(world)
        val inside = (81..83).flatMap { x -> (81..83).map { Vec2(x + 0.5, it + 0.5) } }.first { gridOf(world).clear(it, it) }
        for (foe in world.foes) fighting.ask(foe, inside)
        var ticks = 0
        while (world.foes.any(fighting::waits)) {
            val before = world.foes.count(fighting::waits)
            assertTrue(fighting.search(world) <= 1500)
            assertTrue(before - world.foes.count(fighting::waits) <= 75, "Too many answers in one tick")
            ticks++
        }
        assertTrue(ticks in 2..10, "$ticks")
        assertTrue(world.foes.all { fighting[it].route.stuck })
    }

    @Test
    fun `Nav · a tick with new walls searches less, and searches live through a storm of changes`() {
        val world = largeMap(foes = 12)
        val fighting = searching(world)
        for (foe in world.foes) fighting.ask(foe, corner)
        fighting.search(world)
        world.addCover(CoverKind.CRATE, Shape.Box(20.0, 20.0, 1.0, 1.0))
        fighting.refresh(world)
        assertTrue(fighting.search(world) in 1..600, "Naming the areas again must be paid from the same budget")
        repeat(30) {
            world.removeCover(world.cover.last().id)
            world.addCover(CoverKind.CRATE, Shape.Box(20.0 + it, 20.0, 1.0, 1.0))
            fight.step(world, Input())
        }
        var calm = 0
        while (world.foes.any(fighting::waits)) {
            fight.step(world, Input())
            calm++
        }
        assertTrue(calm < 60, "$calm")
        assertTrue(world.foes.count { fighting.pathOf(it)?.last() == corner } > 6)
    }

    @Test
    fun `Nav · a piece that goes every ten ticks stops no search`() {
        val world = largeMap(foes = 12)
        val goals = world.foes.associate { it.id to Vec2(160 - it.pos.x, 220 - it.pos.y) }
        val fighting = searching(world)
        val avoid = Avoid(Vec2(80.5, 110.5), 1.0)
        for (foe in world.foes) {
            fighting[foe].avoid = avoid
            fighting.ask(foe, goals.getValue(foe.id))
        }
        val copies = mutableListOf(world)
        var answers = 0
        repeat(600) { tick ->
            for (copy in copies) {
                if (tick % 10 == 9) copy.removeCover(copy.cover[tick / 10 * 2].id)
                val search = Fighting.attach(copy)
                search.refresh(copy)
                assertTrue(search.search(copy) <= 1500)
            }
            assertEquals(1, copies.map { it.fingerprint() }.toSet().size, "tick $tick")
            // Copies made in the middle of a search that has already outlived some cover.
            if (tick in 12..40 && tick % 7 == 0) copies += world.copy()
            for (foe in world.foes) if (!fighting.waits(foe)) {
                answers++
                fighting.pathOf(foe)?.let { assertWalkable(world, Path(it)) }
                for (copy in copies) copy.foe(foe.id)!!.let { Fighting.attach(copy).ask(it, if (tick % 2 == 0) goals.getValue(foe.id) else corner) }
            }
        }
        // Without any loss it is 125.
        assertTrue(answers > 90, "$answers answers in 600 ticks")
    }
}

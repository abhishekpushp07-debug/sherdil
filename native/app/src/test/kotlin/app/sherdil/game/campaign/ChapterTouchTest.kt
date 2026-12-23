package app.sherdil.game.campaign

import app.sherdil.game.night.BurstKind
import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.Event
import app.sherdil.rules.Weapon
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class ChapterTouchTest {
    private val sizes = listOf(960 to 540, 800 to 800)

    private class TouchRun(operation: Int, width: Int, height: Int) {
        private val saved = ChapterRecord("")
        var writes = 0
        private val run = ChapterRun(operation) {
            saved.record(it)
            writes++
        }
        val chapter = run.chapter
        private val layout = ChapterLayout(width.toFloat(), height.toFloat())
        private val controls = ChapterControls(layout)
        private var now = 0L
        var observe: (Orders) -> Unit = {}

        init {
            run.lens.resize(width, height)
            tick()
        }

        fun tick() {
            if (chapter.result != Result.LIVE) return
            controls.allowEscort(run.canCheckEscort)
            run.frame(now, controls::input, observe)
            now += 33_333_334L
        }

        fun checkEvacuationView() {
            assertTrue(run.canCheckEscort)
            controls.allowEscort(true)
            controls.down(5, layout.escortX, layout.escortY, chapter.action.isNotEmpty())
            fingers(crouch = true) { repeat(15) { tick() } }
            val lens = run.lens
            assertTrue(lens.overview)
            var count = 0
            chapter.companions { _, x, y, _ ->
                count++
                val px = lens.screenX(x, y)
                val py = lens.screenY(y)
                assertTrue("Family at $px, $py", px in 0f..layout.width && py in 0f..layout.height)
                assertEquals(x, lens.groundX(px, py), .0001)
                assertEquals(y, lens.groundY(py), .0001)
            }
            assertEquals(6, count)
            assertNull(controls.up(5, layout.escortX, layout.escortY))
            fingers(crouch = true) { repeat(15) { tick() } }
            assertFalse(lens.overview)
        }

        fun checkSavedBeforeDrawing() {
            assertEquals(Result.WON, chapter.result)
            assertEquals(1, writes)
            val restore = ChapterRecord(saved.encode())
            assertEquals(chapter.stars, restore.bestStars(run.operation))
            assertNotNull(restore.clue(run.operation))
            assertEquals(0, run.frame(now + 1_000_000_000L, controls::input) {})
            assertEquals(1, writes)
        }

        fun walk(east: Double, north: Double, crouch: Boolean = false) = fingers(crouch = crouch) {
            controls.down(1, layout.stickX, layout.stickY, chapter.action.isNotEmpty())
            try {
                repeat(850) {
                    val dx = east - chapter.x
                    val dy = north - chapter.y
                    val gap = hypot(dx, dy)
                    if (gap <= .25 || chapter.result == Result.WON) return@fingers
                    assertEquals(chapter.cue, Result.LIVE, chapter.result)
                    val radius = 32f * layout.unit
                    controls.move(1, layout.stickX + radius * (dx / gap).toFloat(),
                        layout.stickY - radius * (dy / gap).toFloat())
                    tick()
                }
                error("Could not reach ($east, $north) from (${chapter.x}, ${chapter.y})")
            } finally {
                controls.up(1, layout.stickX, layout.stickY)
            }
        }

        fun walkToGoal(crouch: Boolean = false) = walk(chapter.goalX, chapter.goalY, crouch)

        fun aimAtGoal() {
            val lens = run.lens
            val x = lens.screenX(chapter.goalX, chapter.goalY)
            val y = lens.screenY(chapter.goalY)
            assertTrue("Goal touch was outside playable screen: ($x, $y)", layout.ground(x, y))
            controls.down(4, x, y, chapter.action.isNotEmpty())
            val tap = requireNotNull(controls.up(4, x, y))
            controls.aim(lens.groundX(tap.x, tap.y), lens.groundY(tap.y))
        }

        fun fingers(crouch: Boolean = false, act: Boolean = false, block: () -> Unit) {
            if (crouch) controls.down(2, layout.lowX, layout.buttonsY, chapter.action.isNotEmpty())
            try {
                if (act) {
                    assertTrue("Action missing at step ${chapter.step}: ${chapter.objective}",
                        chapter.action.isNotEmpty())
                    controls.down(3, layout.actionX, layout.buttonsY, chapter.action.isNotEmpty())
                    assertTrue("Visible action rejected its touch", controls.acting)
                }
                block()
            } finally {
                if (act) controls.up(3, layout.actionX, layout.buttonsY)
                if (crouch) controls.up(2, layout.lowX, layout.buttonsY)
            }
        }

        fun waitFor(limit: Int, message: String, condition: () -> Boolean) {
            repeat(limit) {
                if (condition()) return
                assertEquals(chapter.cue, Result.LIVE, chapter.result)
                tick()
            }
            assertTrue("$message: ${chapter.cue}", condition())
        }
    }

    @Test fun rescuingFamiliesAndSwitchingGateSidesWorksOnBothLayouts() {
        for ((width, height) in sizes) with(TouchRun(2, width, height)) {
            walk(-10.0, 5.0, crouch = true)
            fingers(crouch = true, act = true) { tick() }
            walk(chapter.goalX, chapter.goalY - 1.0, crouch = true)
            assertEquals(1, chapter.step)
            repeat(3) {
                walk(chapter.goalX, chapter.goalY - 1.2, crouch = true)
                fingers(crouch = true, act = true) { repeat(100) { tick() } }
            }
            assertEquals(2, chapter.step)
            val rescued = mutableSetOf<Feature>()
            chapter.scene { kind, _, _, _ -> if (kind in Feature.FAMILY..Feature.FAMILY_F) rescued += kind }
            assertEquals(6, rescued.size)
            checkEvacuationView()
            // Follow only what the player sees, without supplying a path through a solid house.
            repeat(4) {
                if (chapter.goalY < 52.0) walkToGoal(crouch = true)
            }
            assertEquals(52.0, chapter.goalY, .01)
            walkToGoal(crouch = true)
            fingers(crouch = true) { waitFor(230, "Families did not reach the school") { chapter.step == 3 } }
            repeat(6) {
                if (chapter.step == 3) {
                    walkToGoal()
                    val side = chapter.goalX
                    fingers(crouch = true, act = true) {
                        waitFor(450, "Gate wave did not advance") { chapter.step != 3 || chapter.goalX != side }
                    }
                }
            }
            assertEquals(4, chapter.step)
            walkToGoal(crouch = true)
            fingers(crouch = true, act = true) { waitFor(360, "Families did not board") { chapter.result == Result.WON } }
            checkSavedBeforeDrawing()
            assertEquals(3, chapter.stars)
        }
    }

    @Test fun chargesAndFordDefenseRespondToSustainedTouchOnBothLayouts() {
        for ((width, height) in sizes) with(TouchRun(3, width, height)) {
            approachFord()
            repeat(7) {
                if (chapter.step == 2) {
                    waitFor(320, "No ford rush appeared") { chapter.step != 2 || chapter.cue.startsWith("Rush") }
                    if (chapter.step == 2) fingers(crouch = true, act = true) {
                        waitFor(110, "Ford rush did not end") { !chapter.cue.startsWith("Rush") }
                    }
                }
            }
            assertEquals(3, chapter.step)
            assertTrue(chapter.roundsFired in 1 until 204)
            walkToGoal()
            fingers(crouch = true, act = true) { waitFor(95, "Commander remained at the ledge") { chapter.step == 4 } }
            walkToGoal()
            waitFor(1000, "Column did not arrive at the depot") { chapter.result == Result.WON }
            checkSavedBeforeDrawing()
            assertEquals(2, chapter.stars)
        }
    }

    @Test fun holdingTheGunBeforeRushesEmptiesTheBeltAndLosesTheFord() = with(TouchRun(3, 960, 540)) {
        approachFord()
        fingers(crouch = true, act = true) { repeat(60 * 30) { tick() } }
        assertEquals(204, chapter.roundsFired)
        assertEquals(0, writes)
        assertEquals(2, chapter.step)
        assertEquals(Result.LOST, chapter.result)
    }

    private fun TouchRun.approachFord() {
        assertTrue(chapter.action.isEmpty())
        walkToGoal()
        waitFor(690, "Column did not reach the bend") { chapter.step == 1 }
        walkToGoal()
        fingers(act = true) { waitFor(25, "C4 could not be collected") { chapter.action == "PLANT" } }
        walkToGoal()
        fingers(crouch = true, act = true) { waitFor(50, "C4 could not be planted") { chapter.cue.startsWith("Fuse") } }
        assertTrue(chapter.action.isEmpty())
        walkToGoal()
        waitFor(110, "Rockslide did not clear") { chapter.step == 2 }
        walkToGoal()
    }

    @Test fun markingFromRangeAndCounterSnipingWorkOnBothLayouts() {
        val passed = "The shot passed. Move now."
        val bolt = "Baaz fired. Bolt open."
        for ((width, height) in sizes) with(TouchRun(4, width, height)) {
            fun waitForShot(line: String) = fingers(crouch = true) {
                waitFor(210, "Previous report lingered") { chapter.cue != line }
                waitFor(210, "Expected sniper report") { chapter.cue == line }
            }
            for ((x, y) in listOf(-8.0 to 10.0, 7.0 to 19.0, -7.0 to 28.0, 0.0 to 38.0)) {
                waitForShot(passed)
                walk(x, y)
            }
            walkToGoal()
            fingers(act = true) { tick() }
            assertEquals(2, chapter.step)

            val firstPost = chapter.goalX
            walk(firstPost, chapter.goalY - 3.7)
            assertTrue(hypot(chapter.x - firstPost, chapter.y - chapter.goalY) > 3.2)
            waitForShot(passed)
            fingers(act = true) { repeat(18) { tick() } }
            assertEquals("Remote scan succeeded without a ground tap", firstPost, chapter.goalX, .0)
            aimAtGoal()
            fingers(act = true) { repeat(18) { tick() } }
            assertNotEquals("A valid ground tap could not mark the first post", firstPost, chapter.goalX, .01)
            repeat(2) {
                waitForShot(passed)
                walkToGoal()
                waitForShot(passed)
                fingers(act = true) { repeat(18) { tick() } }
            }
            assertEquals(3, chapter.step)
            val cast = ChapterCast(PatrolStart())
            val hero = cast.world.soldier
            cast.patrol.session.bursts.bloodEnabled = width > height
            cast.sync(chapter, Orders())
            observe = { cast.sync(chapter, it) }
            repeat(4) { index ->
                walkToGoal()
                waitForShot(bolt)
                tick()
                aimAtGoal()
                fingers(act = true) { tick() }
                val shot = cast.world.events.filterIsInstance<Event.Shot>().single()
                assertEquals(hero.id, shot.who)
                assertEquals(Weapon.DMR, shot.weapon)
                assertEquals(headingOf(shot.to - shot.from), hero.heading, 1e-7)
                val hit = cast.world.events.filterIsInstance<Event.Hit>().single()
                assertEquals(if (index < 3) 68.0 else 56.0, hit.damage, .0)
                val burst = cast.patrol.session.bursts.effects
                val flash = burst.single { it.kind == BurstKind.FLASH && it.age == 0 }
                assertEquals(cast.patrol.pose(hero.id).muzzle(cast.world), flash.from)
                assertEquals(width > height, burst.single { it.kind == BurstKind.HIT }.blood)
                if (chapter.step == 3) fingers(crouch = true) { repeat(35) { tick() } }
            }
            assertEquals(4, chapter.step)
            assertEquals(100, chapter.hp)
            val fallen = cast.patrol.falls.bodies.single()
            assertEquals(0, fallen.age)
            val struck = fallen.rig.matrices(cast.world)
            val before = FloatArray(struck.remaining()).also { struck.duplicate().get(it) }
            walk(-9.0, 66.0)
            assertSame(fallen, cast.patrol.falls.bodies.single())
            assertTrue(fallen.age > 24)
            val settled = fallen.rig.matrices(cast.world)
            assertFalse(before.contentEquals(FloatArray(settled.remaining()).also { settled.duplicate().get(it) }))
            walkToGoal()
            fingers(act = true) { tick() }
            walkToGoal()
            assertEquals(Result.WON, chapter.result)
            checkSavedBeforeDrawing()
        }
    }
}

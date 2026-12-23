package app.sherdil.checkpoint

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.HelpCall
import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.scenarios.crowd
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.waitFor
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/** A wall hides the entry from him, because nobody may appear before his eyes. */
private val HIDDEN_ENTRY = PATROL.copy(cover = PATROL.cover + ScenarioCover(CoverKind.HUT_WALL, Shape.Box(0.0, 8.0, 14.0, 0.5), id = 3))

private enum class Scene(val scenario: Scenario, val ticks: Int) { FIGHT(crowd(), 300), HELP(HIDDEN_ENTRY, 2_700) }

/** The same game in two processes. Everything in it is built anew in each of them. */
private class Game(folder: File, private val scene: Scene) {
    // He is healed all the time, so that the fight lasts.
    val rules = Rules.BASE.withDirector().with(Stage.END) { it.soldier.hp = 10_000.0 }
    val records = Records(rules = 1, { Place(scene.scenario) }, OWNERS)
    val store = CheckpointStore(disk(folder), records)

    fun save(world: World, step: Int) = store.save(assertIs<Capture>(records.capture(world, attempt = 1, step)))

    /** Plays on with the same controls, wherever this world came from. Answers with one line for each tick. */
    fun playOn(world: World): List<String> {
        val start = world.tick
        return List(scene.ticks) {
            val since = world.tick - start
            // The button that drops rounds was down at the save and is still held. A game that had forgotten that would drop them again.
            // He walks a little, stands until he has loaded and shot, and walks on.
            rules.step(world, Input(mx = if (since < 15 || since > 200) 0.5 else 0.0, dropPack = ROUNDS.takeIf { since < 20 }))
            val shots = world.events.filterIsInstance<Event.Shot>().map { shot -> shot.who }
            "${world.tick} ${world.fingerprint()} he ${world.soldier.pos} foes ${world.foes.map { foe -> foe.pos }.hashCode()} ${world.events.filterIsInstance<Arrived>()} shots $shots"
        }
    }

    companion object {
        val ROUNDS = DropPack("ammo_5.56_ball", 5)
    }
}

/** A new start of the game that opens the newest save, plays on, writes what happened and saves again. */
object ResumedGame {
    @JvmStatic
    fun main(args: Array<String>) {
        val game = Game(File(args[0]), Scene.valueOf(args[1]))
        val found = game.store.open() as Found.Game
        println(found.world.fingerprint())
        for (line in game.playOn(found.world)) println(line)
        check(game.save(found.world, step = 3) == Saved.Done)
    }
}

class PlaysOnTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun `Onward · another process opens saves from the middle of a fight, one in a reload and one in a search, and plays 300 ticks as if nothing had happened`() {
        val game = Game(folder, Scene.FIGHT)
        for ((what, wanted) in mapOf<String, (World) -> Boolean>("reload" to { it.reloading() }, "search" to { searching(it) })) {
            // One run may never come to such a moment, and every change of the rules makes it another run.
            val world = (1L..20L).firstNotNullOfOrNull { fightUntil(game, seed = it, wanted) } ?: fail("No save fell into a fight and a $what")
            // Somebody for his first shot after the save.
            for (side in listOf(-9.0, 9.0)) world.addFoe(FoeKind.BANDOOKCHI, world.soldier.pos + Vec2(side, 0.0))
            assertEquals(Game.ROUNDS, world.lastControls.dropPack)
            val lines = assertPlaysOn(game, Scene.FIGHT, world)
            val shooters = lines.flatMap { it.substringAfter("shots [").removeSuffix("]").split(", ") }.toSet() - ""
            assertTrue("${world.soldier.id}" in shooters && shooters.size > 5, "He or the enemies hardly shot after the $what: $shooters")
        }
    }

    private fun World.reloading() = soldier.action is Action.Reload

    /** Plays until ten men fight and it is the moment wanted, with the button that drops rounds held. Null when that takes too long. */
    private fun fightUntil(game: Game, seed: Long, wanted: (World) -> Boolean): World? {
        val world = crowd().world(seed)
        val rng = Rng(seed)
        var way = Vec2(0.0, 0.0)
        repeat(1_500) {
            if (world.tick % 90 == 0L) way = forward(rng.between(0.0, 2 * PI))
            if (!world.reloading()) {
                world.soldier.gun!!.rounds = 5
                world.soldier.ammo.add(Calibre.MM556, 60)
            }
            game.rules.step(world, Input(mx = way.x, my = way.y, reload = !world.reloading(), dropPack = Game.ROUNDS))
            if (wanted(world) && world.foes.count { it.hp > 0.0 && Minds.of(world)[it].state is State.Combat } >= 10) return world
        }
        return null
    }

    /** N025 sends the help, and N027 decides when it may come in. */
    @Test
    fun `Onward · help that was called before the save comes in another process on the same tick, at the same entry, with the same men`() {
        val game = Game(folder, Scene.HELP)
        val world = HIDDEN_ENTRY.world(seed = 7)
        world.foes[0].heading = PI
        for (foe in world.foes) foe.hp = 5_000.0
        world.waitFor("A call for help", within = 3_000, { world.events.any { it is HelpCall && it.stage == CallStage.SENT && it.eta != null } }) {
            game.rules.step(world, Input(mx = if (world.tick % 180 < 90) 0.6 else -0.6, holdFire = true))
        }
        val men = world.foes.size
        val lines = assertPlaysOn(game, Scene.HELP, world)
        assertEquals(1, lines.count { "Arrived" in it }, "The help did not come once")
        assertEquals(men + 1, world.foes.size)
    }

    /** Saves the world, plays on here and in a new process, and compares every tick. Answers with the lines of all ticks. */
    private fun assertPlaysOn(game: Game, scene: Scene, world: World): List<String> {
        assertEquals(Saved.Done, game.save(world, step = 2))
        val other = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").path, "-cp", System.getProperty("java.class.path"), ResumedGame::class.java.name, folder.path, scene.name,
        ).redirectError(File(folder, "errors.txt")).start()
        val start = world.fingerprint()
        val lines = game.playOn(world)
        val said = other.inputStream.bufferedReader().readLines()
        assertTrue(other.waitFor(60, TimeUnit.SECONDS) && other.exitValue() == 0, File(folder, "errors.txt").readText())

        assertEquals(start, said.first())
        assertEquals(lines.size, said.size - 1)
        for ((here, there) in lines.zip(said.drop(1))) assertEquals(here, there)
        assertEquals(Status.PLAYING, world.status)

        // All that anybody remembers at the end, field by field and byte by byte.
        val opened = assertIs<Found.Game>(game.store.open())
        assertEquals(3, opened.header.step)
        assertSamePlay(world, opened.world)
        val bytes = game.records.write(assertIs<Capture>(game.records.capture(world, attempt = 1, step = 3)))
        assertContentEquals(bytes, File(folder, "checkpoint.save").readBytes())
        return lines
    }
}

package app.sherdil.checkpoint

import app.sherdil.ai.fight.Fighting
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Action
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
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
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val TICKS = 300

/** The same game in two processes. Everything in it is built anew in each of them. */
private class Game(folder: File) {
    // He is healed all the time, so that the fight lasts.
    val rules = Rules.BASE.withDirector().with(Stage.END) { it.soldier.hp = 10_000.0 }
    val records = Records(rules = 1, { Place(crowd()) }, OWNERS)
    val store = CheckpointStore(disk(folder), records)

    fun save(world: World, step: Int) = store.save(assertIs<Capture>(records.capture(world, attempt = 1, step)))

    /** Plays on with the same controls, wherever this world came from. Answers with one line for each tick. */
    fun playOn(world: World): List<String> {
        val start = world.tick
        return List(TICKS) {
            val since = world.tick - start
            // The button that drops rounds was down at the save and is still held. A game that had forgotten that would drop them again.
            // He walks a little, stands until he has loaded and shot, and walks on.
            rules.step(world, Input(mx = if (since < 15 || since > 200) 0.5 else 0.0, dropPack = ROUNDS.takeIf { since < 20 }))
            val shots = world.events.filterIsInstance<Event.Shot>().map { shot -> shot.who }
            "${world.tick} ${world.fingerprint()} he ${world.soldier.pos} foes ${world.foes.map { foe -> foe.pos }.hashCode()} shots $shots"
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
        val game = Game(File(args[0]))
        val found = game.store.open() as Found.Game
        println(found.world.fingerprint())
        for (line in game.playOn(found.world)) println(line)
        check(game.save(found.world, step = 3) == Saved.Done)
    }
}

class PlaysOnTest {
    @TempDir
    lateinit var folder: File

    /** Somebody's search for a way has begun, and it will go on in the next tick. */
    private fun searching(world: World): Boolean {
        val requests = Fighting::class.java.getDeclaredField("requests").apply { isAccessible = true }.get(Fighting.of(world)) as Collection<*>
        return requests.any { request -> request!!.javaClass.getDeclaredField("spent").apply { isAccessible = true }.getInt(request) > 0 }
    }

    @Test
    fun `Onward · another process opens the save in the middle of a fight, a reload and a search, and plays 300 ticks as if nothing had happened`() {
        val game = Game(folder)
        val world = crowd().world(seed = 1)
        fun fighting() = world.foes.count { it.hp > 0.0 && Minds.of(world)[it].state is State.Combat }
        fun reloading() = world.soldier.action is Action.Reload
        val rng = Rng(5)
        var way = Vec2(0.0, 0.0)
        while (!(reloading() && searching(world) && fighting() >= 10)) {
            assertTrue(world.tick < 6_000, "No save fell into a fight, a reload and a search. ${fighting()} men fight")
            if (world.tick % 90 == 0L) way = forward(rng.between(0.0, 2 * PI))
            // Searches are short, so he reloads again and again until one falls into a reload.
            if (!reloading()) world.soldier.gun!!.rounds = 5
            game.rules.step(world, Input(mx = way.x, my = way.y, reload = !reloading(), dropPack = Game.ROUNDS.takeIf { reloading() }))
        }
        // Somebody for his first shot after the save.
        for (side in listOf(-9.0, 9.0)) world.addFoe(FoeKind.BANDOOKCHI, world.soldier.pos + Vec2(side, 0.0))
        assertEquals(Game.ROUNDS, world.lastControls.dropPack)
        assertEquals(Saved.Done, game.save(world, step = 2))

        val other = ProcessBuilder(
            File(System.getProperty("java.home"), "bin/java").path, "-cp", System.getProperty("java.class.path"), ResumedGame::class.java.name, folder.path,
        ).redirectError(File(folder, "errors.txt")).start()
        val start = world.fingerprint()
        val lines = game.playOn(world)
        val said = other.inputStream.bufferedReader().readLines()
        assertTrue(other.waitFor(60, TimeUnit.SECONDS) && other.exitValue() == 0, File(folder, "errors.txt").readText())

        assertEquals(start, said.first())
        assertEquals(lines.size, said.size - 1)
        for ((here, there) in lines.zip(said.drop(1))) assertEquals(here, there)
        assertEquals(Status.PLAYING, world.status)
        val shooters = lines.flatMap { it.substringAfter("shots [").removeSuffix("]").split(", ") }.toSet() - ""
        assertTrue("${world.soldier.id}" in shooters && shooters.size > 5, "He or the enemies hardly shot: $shooters")

        // All that anybody remembers at the end, field by field and byte by byte.
        val opened = assertIs<Found.Game>(game.store.open())
        assertEquals(3, opened.header.step)
        assertSamePlay(world, opened.world)
        val bytes = game.records.write(assertIs<Capture>(game.records.capture(world, attempt = 1, step = 3)))
        assertContentEquals(bytes, File(folder, "checkpoint.save").readBytes())
    }
}

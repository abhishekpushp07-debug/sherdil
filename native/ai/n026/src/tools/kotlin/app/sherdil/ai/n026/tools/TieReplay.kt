package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.tyingPilot
import app.sherdil.ai.n026.withMorale
import app.sherdil.rules.Event
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.input
import java.io.File

private const val SEED = 1L
private const val LONGEST = 120 * 30

/** Two seconds of tying, and how near he must be for it. */
private const val TYING = 60
private const val AT_HAND = 1.5

private val FILE = File("build/arena/tie.log")

/** What a stranger can see of the test player's walk, judged at the end of every tick without asking the pilot. */
private class TieWatch {
    private var gaveUpAt: Long? = null
    private var walkedFrom = 0.0
    private var tiedAt: Long? = null
    private var held = 0
    private val shotAfterwards = mutableListOf<Long>()

    val rules = Rules.BASE.withMorale().with(Stage.END, ::watch)

    private fun watch(world: World) {
        val me = world.soldier
        if (Surrendered(LAST_MAN) in world.events) {
            gaveUpAt = world.tick
            walkedFrom = distance(world.foe(LAST_MAN)!!.pos, me.pos)
        }
        if (gaveUpAt != null && world.events.any { it is Event.Shot && it.who == me.id }) shotAfterwards += world.tick
        val safe = world.foes.none { it.hostile && it.id in world.visible }
        // He is gone in the tick in which he is tied.
        val beside = world.foe(LAST_MAN)?.let { distance(it.pos, me.pos) <= AT_HAND } ?: true
        held = if (world.controls.tie && safe && beside) held + 1 else 0
        if (Tied(LAST_MAN) in world.events) tiedAt = world.tick
    }

    fun judge(world: World): String {
        val from = checkNotNull(gaveUpAt) { "Nobody gave up" }
        val to = checkNotNull(tiedAt) { "Nobody was tied" }
        check(walkedFrom > AT_HAND) { "He stood beside him already" }
        check(held >= TYING) { "He held the button beside him for $held ticks, with no enemy in sight" }
        check(shotAfterwards.isEmpty()) { "He fired at the ticks $shotAfterwards, after the man had given up" }
        check(world.foe(LAST_MAN) == null && Morale.of(world).deeds == listOf(Deed(LAST_MAN, DeedKind.TIE))) { "The deeds are ${Morale.of(world).deeds}" }
        return "man $LAST_MAN gave up at tick $from, ${"%.1f".format(walkedFrom)} m away, and was tied at tick $to"
    }
}

/** The test player fights, walks to the man who gave up and ties him. Every input goes into a file. */
internal fun recordTie(): String {
    val watch = TieWatch()
    val scene = stagedScene()
    val world = scene.world(SEED)
    val log = InputLog(scene.id, SEED)
    val pilot = tyingPilot(stagedPlayer())
    // Time stands still once he has fallen, so the tick alone would never end this.
    while (world.status == Status.PLAYING && world.tick < LONGEST && Tied(LAST_MAN) !in world.events) {
        val input = pilot(world)
        log.record(world, input)
        watch.rules.step(world, input)
    }
    val seen = watch.judge(world)
    FILE.parentFile.mkdirs()
    FILE.writeBytes(with(SaveWriter()) {
        text(log.scenario)
        long(log.seed)
        long(log.end)
        text(log.start!!)
        list(log.entries) { (tick, input) ->
            long(tick)
            input(input)
        }
        text(world.fingerprint())
        done()
    })
    return "$seen; ${log.entries.size} inputs in ${log.end} ticks, end ${world.fingerprint()}, see ${FILE.absolutePath}"
}

/** Plays the file again, without the test player. The process that wrote it is gone. */
internal fun replayTie(): String {
    check(FILE.exists()) { "Record it first, with --args=tie" }
    val watch = TieWatch()
    val from = SaveReader(FILE.readBytes())
    val scenario = from.text()
    val seed = from.long()
    val end = from.long()
    // A damaged number could play on for minutes.
    check(end <= LONGEST) { "The file asks for $end ticks, and no recording has more than $LONGEST" }
    val start = from.text()
    val log = InputLog(scenario, seed, from.list { long() to input() }, end, start = start)
    val expected = from.text()
    from.finish("The log")
    val world = log.play(stagedScene(), watch.rules)
    check(world.tick == end) { "It stopped at tick ${world.tick} of $end" }
    check(world.fingerprint() == expected) { "The end is ${world.fingerprint()}, not $expected" }
    return "${watch.judge(world)}; $end ticks from the file, the same end $expected"
}

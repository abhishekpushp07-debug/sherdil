package app.sherdil.firstnight.tools

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import java.io.File
import kotlin.system.exitProcess

const val GOLDEN_SEED = 1999L
const val GOLDEN_TICKS = 1800L

/**
 * One minute of Chowki 7: he fetches both devices and places them, and the attack begins. It checks this module alone. The night of
 * the player also has the door of the armoury and more, and is put together in FirstNight.
 */
fun walkedNight(legs: List<Leg>): World {
    val attempt = Attempt(chowki7(), NIGHT_RULES, GOLDEN_SEED)
    val walker = Walker(legs)
    while (attempt.world.tick < GOLDEN_TICKS && attempt.world.status == Status.PLAYING) attempt.step(walker.next(attempt.world))
    return attempt.world
}

fun goldenNight(): String {
    val world = walkedNight(WALK)
    check(world.status == Status.PLAYING) { "The golden walk loses this night at tick ${world.tick}" }
    return world.fingerprint()
}

/** With one file it records the result. With a second file it checks it and marks the pass there. */
fun main(args: Array<String>) {
    val row = "chowki7 walk $GOLDEN_SEED ${goldenNight()}\n"
    val file = File(args[0])
    if (args.size == 1) {
        file.writeText(row)
        println("Recorded runs: 1")
        return
    }
    val recorded = file.readText()
    if (recorded != row) {
        System.err.print("Expected: ${recorded}Got: $row")
        exitProcess(1)
    }
    println("Matching runs: 1")
    File(args[1]).writeText("1\n")
}

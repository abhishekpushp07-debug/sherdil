package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.rules.Event
import app.sherdil.save.LogReading
import app.sherdil.save.Played
import app.sherdil.save.RunLogs

/**
 * Plays a tape on this machine and says in a few lines what came of it, so that a phone and a computer can be compared by
 * comparing two texts. The first line names the number of the rules, because other rules play another night.
 */
fun Mission.report(logs: RunLogs, bytes: ByteArray): String {
    val log = when (val reading = logs.read(bytes)) {
        is LogReading.Opened -> reading.log
        else -> return "The tape does not open: $reading\n"
    }
    val lines = mutableListOf("rules ${FirstNight.REVISION}, seed ${log.identity.seed}")
    var events = 0
    var shots = 0
    var hits = 0
    val played = play(logs, log) { world ->
        events += world.events.size
        shots += world.events.count { it is Event.Shot }
        hits += world.events.count { it is Event.Hit }
        world.stepEnd()?.let { lines += "${it.step} ends at tick ${it.tick}: ${it.fingerprint}" }
    }
    lines += when (played) {
        is Played.Done -> "${played.world.status} at tick ${played.world.tick}, wrong mark ${played.wrong?.tick}"
        is Played.Refused -> "Refused: ${played.reason} ${played.differences}"
    }
    lines += "$events events, $shots shots, $hits hits"
    return lines.joinToString("\n", postfix = "\n")
}

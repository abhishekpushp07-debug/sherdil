package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.SittingCodec
import app.sherdil.firstnight.place
import app.sherdil.firstnight.withNight
import app.sherdil.rules.Rules
import app.sherdil.rules.World
import app.sherdil.save.Played
import app.sherdil.save.Records
import app.sherdil.save.RunIdentity
import app.sherdil.save.RunLog
import app.sherdil.save.RunLogs

/** The run logs of a night. The number of the rules is a parameter only so that a test can stand for a later release. */
fun Mission.runLogs(build: String, rules: Int = FirstNight.REVISION) =
    RunLogs(Records(rules, { id -> place().takeIf { id == scenario.id } }, FirstNight.codecs, SittingCodec), build)

/**
 * Plays a night again. It is refused before a world is made when it is not the wanted one, whose build does not matter. The
 * rules come without the mission's own, as in an attempt.
 */
fun Mission.play(
    logs: RunLogs, log: RunLog, wanted: RunIdentity = log.identity, rules: Rules = FirstNight.rules, afterTick: (World) -> Unit = {},
): Played {
    val differences = wanted.copy(build = log.identity.build).differences(log.identity)
    if (differences.isNotEmpty()) return Played.Refused("This is another run", differences)
    return logs.play(log, rules.withNight(), { _, seed, options -> start(seed, options) }, afterTick)
}

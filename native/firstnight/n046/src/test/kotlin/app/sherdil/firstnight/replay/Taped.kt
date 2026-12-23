package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.Shelf
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.RunLog

internal const val BUILD = "0.1.0 (12)"
internal val logs = FirstNight.mission.runLogs(BUILD)

/** Plays these inputs and records them, as the host does, until the run ends or there are no more. */
internal fun Attempt.record(mission: Mission = FirstNight.mission, number: Long = 3, seen: (World) -> Unit = {}, touches: Iterator<Input>): RunLog {
    val recorder = mission.runLogs(BUILD).begin(world, number)
    val fingers = recorder.forgetFingers(world)
    while (world.status == Status.PLAYING && touches.hasNext()) {
        val touch = touches.next()
        fingers.holdFire = touch.holdFire
        val input = fingers.input(touch)
        recorder.record(world, input)
        step(input)
        if (world.stepEnd() != null) recorder.mark(world)
        seen(world)
    }
    recorder.mark(world)
    return recorder.log()
}

/** What he did on every tick. */
internal val RunLog.touches: List<Input> get() {
    val changes = inputs.toMap()
    var now = Input()
    return (start.tick until end).map { tick -> (changes[tick] ?: now).also { now = it } }
}

/** A log cannot be edited, so a changed one is played and recorded anew. */
internal fun RunLog.again(seed: Long = identity.seed, change: (List<Input>) -> List<Input>): RunLog =
    FirstNight.attempt(seed).record(touches = change(touches).iterator())

internal class Won(val log: RunLog, val world: World, val ends: List<StepEnd>)

/** The careful player on the first seed on which he is hit and still wins the real night, so its tape holds a fight with two sides. */
internal val won: Won by lazy {
    (1L..10L).firstNotNullOf { seed ->
        val night = Shelf(FirstNight.attempt(seed))
        val ends = mutableListOf<StepEnd>()
        val inputs = iterator { while (night.playing) yield(night.input()) }
        val log = night.attempt.record(touches = inputs, seen = { world -> world.stepEnd()?.let { ends += it } })
        Won(log, night.attempt.world, ends).takeIf { it.world.status == Status.WON && checkNotNull(night.attempt.result()).damageTaken > 0.0 }
    }
}

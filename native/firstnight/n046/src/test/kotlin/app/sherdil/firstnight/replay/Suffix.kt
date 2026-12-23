package app.sherdil.firstnight.replay

import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Plan
import app.sherdil.firstnight.Player
import app.sherdil.firstnight.Shelf
import app.sherdil.firstnight.fetch
import app.sherdil.firstnight.go
import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Slot
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.save.Capture
import app.sherdil.save.LogReading
import app.sherdil.save.Reading
import app.sherdil.save.RunLog
import kotlin.test.assertIs

/** The file that the host writes at a checkpoint. */
internal fun Attempt.save(): ByteArray = with(FirstNight) { records.write(assertIs<Capture>(records.capture(world, attempt = 3, stepOf(world), sitting))) }

/** The night after the game was closed and this file was opened. */
internal fun opened(save: ByteArray): Attempt = assertIs<Reading.Opened>(FirstNight.records.read(save)).let { FirstNight.resume(it.world, it.sitting, SaveSlot.CAMPAIGN) }

/** The log as another machine gets it. */
internal fun RunLog.sent(): RunLog = assertIs<LogReading.Opened>(logs.read(logs.write(this))).log

/** Everything he still has. */
internal fun World.supplies() = listOf(
    soldier.hp, soldier.vest, soldier.helmet, soldier.pack, soldier.bag.map { it.itemId to it.count },
    Slot.entries.map { slot -> soldier[slot]?.let { it.weapon to it.rounds } }, Calibre.entries.map { soldier.ammo[it] },
)

/** The attack has just begun, and this is how far the winner was. */
internal fun inTheDefence(options: Options = Options()): Attempt = FirstNight.attempt(won.log.identity.seed, options).also { attempt ->
    won.log.touches.take(won.ends[1].tick.toInt()).forEach(attempt::step)
}

/** A night that is played like the won one until the attack begins, and then like this. */
internal fun lost(options: Options = Options(), plan: Plan): Pair<Attempt, RunLog> {
    val attempt = FirstNight.attempt(won.log.identity.seed, options)
    val before = won.log.touches.take(won.ends[1].tick.toInt())
    val inputs = iterator {
        yieldAll(before)
        plan(Player(attempt))
        while (true) yield(Input(holdFire = true))
    }
    return attempt to attempt.record(touches = inputs)
}

/** He stands in front of the hut, where they come to burn it, and never fires. */
internal val stands: Plan = { me -> go(me, Vec2(84.0, 107.0), holdFire = true) }

/** He runs far away, and nobody defends the hut. */
internal val leaves: Plan = { me -> go(me, Vec2(150.0, 200.0), holdFire = true) }

/** The same careful player, but he looks behind the tank first. The night is the first on which he wins and has found what is hidden there. */
internal val explorer: Pair<Attempt, RunLog> by lazy {
    val hidden = FirstNight.mission.scenario.items.single { it.id == FirstNight.mission.cache }
    (1L..10L).firstNotNullOf { seed ->
        val night = Shelf(FirstNight.attempt(seed))
        val inputs = iterator {
            fetch(Player(night.attempt), hidden.id, hidden.pos)
            while (night.playing) yield(night.input())
        }
        val log = night.attempt.record(touches = inputs)
        (night.attempt to log).takeIf { (attempt, _) -> attempt.world.status == Status.WON && attempt.view().goals.cacheFound }
    }
}

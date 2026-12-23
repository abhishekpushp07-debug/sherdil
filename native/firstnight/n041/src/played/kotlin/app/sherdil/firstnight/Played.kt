package app.sherdil.firstnight

import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus

/** Plays the real map through the same door as the game: one Input a tick. By itself nobody attacks him, because most cases are about the mission. */
internal class Played(val attempt: Attempt) {
    constructor(seed: Long = 7, rules: Rules = Rules.BASE, options: Options = Options(), slot: SaveSlot = SaveSlot.CAMPAIGN) :
        this(Attempt(chowki7(), rules, seed, options, slot = slot))

    val world get() = attempt.world
    val night get() = Night.of(world)
    val man get() = world.soldier

    /** Every event so far, with the tick it came from. */
    val log = mutableListOf<Pair<Long, Event>>()

    fun step(input: Input = Input()) {
        val tick = world.tick
        attempt.step(input.copy(holdFire = true))
        world.events.mapTo(log) { tick to it }
        val devices = man.devices + night.spots.count { it != SpotState.EMPTY } + world.items.count { it.itemId == DEVICE }
        check(devices == 2) { "There are $devices devices after tick $tick" }
    }

    fun hold(id: Long?, ticks: Int) = repeat(ticks) { step(Input(take = id)) }

    fun ticksOf(event: Event) = log.filter { it.second == event }.map { it.first }

    fun walk(vararg places: Vec2) {
        for (place in places) {
            var ticks = 0
            while (distance(man.pos, place) > 0.1) {
                check(ticks++ < 600) { "He never reached $place from ${man.pos}" }
                val way = place - man.pos
                step(Input(mx = way.x / way.length, my = way.y / way.length))
            }
        }
        step()
    }

    /** One press, then he lets go. */
    fun take(id: Long) {
        hold(id, 1)
        hold(null, 1)
    }

    fun waitUntil(tick: Long, input: Input = Input()) {
        check(world.tick <= tick) { "It is already tick ${world.tick}" }
        while (world.tick < tick) step(input)
    }

    fun toTrenchPack() = walk(Vec2(78.7, 119.0), Vec2(78.7, 113.8), Vec2(75.5, 113.8))
    fun toArmouryDoor() = walk(Vec2(77.5, 105.0), Vec2(77.5, 102.0), Vec2(59.5, 101.5), Vec2(59.5, 91.0), Vec2(54.3, 91.0))

    /** He takes the pack and both devices, and stands at the west spot. */
    fun prepared() = apply {
        toTrenchPack()
        take(300)
        toArmouryDoor()
        walk(Vec2(54.3, 97.5))
        take(303)
        walk(Vec2(55.5, 97.5))
        take(304)
        walk(Vec2(54.3, 96.0), Vec2(54.3, 91.0), Vec2(47.0, 91.0), Vec2(47.0, 106.0), Vec2(38.0, 108.0))
        check(man.devices == 2)
    }

    /** He stays where he is until the post is safe. */
    fun waitForTheEnd(input: Input = Input()) {
        waitUntil(checkNotNull(night.pressure) + 6300, input)
        check(night.step?.id == "chowki7_defend")
        step(input)
        check(night.step?.id == "chowki7_collect")
    }

    fun toEastSpot() = walk(Vec2(47.0, 107.0), Vec2(105.0, 107.0), Vec2(114.0, 114.0), Vec2(119.0, 119.0), Vec2(119.0, 126.0))
}

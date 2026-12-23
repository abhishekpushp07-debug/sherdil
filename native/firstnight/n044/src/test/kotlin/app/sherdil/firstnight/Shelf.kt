package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2

/** The careful player of N039, who pushes the door open and goes in. */
internal class Shelf(val attempt: Attempt) {
    private val inputs = iterator {
        val outside = Player(attempt)
        clearYard(outside)
        go(outside, Vec2(54.3, 91.2))
        for (tick in 1..30) if (attempt.world.cover.any { it.id == ARMOURY_DOOR }) yield(Input(my = 1.0, stance = Stance.CROUCH))
        val me = Player(attempt)
        equip(me)
        place(me)
        secondRifle(me)
        hold(me, listOf(Vec2(84.0, 114.3), Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
        finish(me)
    }
    val playing get() = attempt.world.status == Status.PLAYING && attempt.world.tick < 15 * 60 * TICKS_PER_SECOND

    fun input() = if (inputs.hasNext()) inputs.next() else Input()
    fun step() = attempt.step(input())
}

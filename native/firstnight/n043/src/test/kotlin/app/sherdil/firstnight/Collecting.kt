package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2

internal val beside = Vec2(77.5, 107.0)

/** The scout has come as far as the snowbank and falls there during the defence. */
private fun scoutFalls(night: Played) {
    while (night.world.foe(ChowkiId.SCOUT) == null) night.step()
    with(night.world.foe(ChowkiId.SCOUT)!!) {
        pos = beside
        hp = 0.0
    }
    night.step()
}

/** Both devices are down, the scout has fallen beside the snowbank and the post is safe. */
internal fun collecting(rules: Rules = Rules.BASE, waiting: Input = Input(), during: (Played) -> Unit = {}) = Played(rules = rules).prepared().also { night ->
    night.hold(ChowkiId.SOUTH_SPOT, 60)
    night.toEastSpot()
    night.hold(ChowkiId.EAST_SPOT, 60)
    scoutFalls(night)
    night.walk(Vec2(89.2, 113.0), Vec2(78.7, 113.0), Vec2(77.5, 108.0))
    during(night)
    night.waitForTheEnd(waiting)
}

/** From beside the radio up to the roof. */
internal fun Played.toTheFire() = walk(Vec2(78.7, 102.0), Vec2(88.2, 102.0), STAIR_FOOT, Vec2(85.5, 98.0), night.mark.at)

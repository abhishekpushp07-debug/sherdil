package app.sherdil.firstnight

import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2

internal val beside = Vec2(77.5, 107.0)

/** What becomes of the scout when he has come: he gets as far as the snowbank and falls there. */
private val fallsBeside: (Foe) -> Unit = {
    it.pos = beside
    it.hp = 0.0
}

/** Both devices are down, the scout has fallen beside the snowbank and the post is safe. */
internal fun collecting(rules: Rules = Rules.BASE, waiting: Input = Input(), during: (Played) -> Unit = {}) =
    Played(rules = rules).collecting(waiting, during = during)

/** The same from the start of any night. */
internal fun Played.collecting(waiting: Input = Input(), scout: (Foe) -> Unit = fallsBeside, during: (Played) -> Unit = {}) = prepared().also { night ->
    night.hold(ChowkiId.SOUTH_SPOT, 60)
    night.toEastSpot()
    night.hold(ChowkiId.EAST_SPOT, 60)
    while (night.world.foe(ChowkiId.SCOUT) == null) night.step()
    scout(night.world.foe(ChowkiId.SCOUT)!!)
    night.step()
    night.walk(Vec2(119.0, 119.0), Vec2(114.0, 114.0), Vec2(105.0, 107.0), Vec2(77.5, 108.0))
    during(night)
    night.waitForTheEnd(waiting)
}

/** From beside the radio up to the roof. */
internal fun Played.toTheFire() = walk(Vec2(78.7, 102.0), Vec2(89.2, 102.0), Vec2(89.2, 91.9), STAIR_FOOT, LANDING, Vec2(85.5, 98.0), night.mark.at)

/** Another player who has done exactly the same so far. */
internal fun Played.twin(rules: Rules = Rules.BASE) = Played(Attempt(night.mission, rules, world.copy(), attempt.sitting.copy(), slot = attempt.slot))

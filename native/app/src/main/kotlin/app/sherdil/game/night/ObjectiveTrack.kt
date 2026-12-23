package app.sherdil.game.night

import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.Step
import app.sherdil.rules.Item
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.roundToInt

internal data class FieldObjective(val step: Step, val title: String, val at: Vec2?, val raised: Double) {
    val key get() = step.id
    val number get() = when (step) {
        is Step.Reach -> "01"
        is Step.Plant -> "02"
        is Step.Defend -> "03"
        is Step.Collect -> "04"
        is Step.Mark -> "05"
        is Step.Planned -> ""
    }

    fun metresFrom(origin: Vec2) = at?.let { distance(origin, it).roundToInt() }
}

private val NightView.needsDevice get() =
    devices == 0 && (step is Step.Plant || step is Step.Defend) && SpotState.EMPTY in spots

/** A placement marker is unreachable without a device, including unfinished late placements. */
internal fun NightSession.currentObjective(): FieldObjective? {
    if (world.status != Status.PLAYING || view.step == null) return null
    val man = world.soldier
    val device = if (view.needsDevice) {
        world.items.asSequence().filter { it.itemId == DEVICE }.minByOrNull { distance(man.pos, it.pos) }
    } else null
    return fieldObjective(view, Night.of(world).floor, man.raised, device)
}

/** Draw the next destination on its own surface. Only the mission floor unlocks the signal. */
internal fun fieldObjective(view: NightView, floor: Floor, rise: Double, device: Item? = null): FieldObjective {
    val step = requireNotNull(view.step)
    if (step is Step.Mark) {
        val roof = floor == Floor.ROOF
        // The mission still names the stair foot on the way up. Guide the eye to the top
        // without changing what the player can interact with on the exterior treads.
        val climbing = floor == Floor.OUTSIDE && rise > 0.0
        return FieldObjective(step, if (roof) "Light the signal" else "Reach the roof",
            if (roof || climbing) step.at else view.target, if (roof || climbing) 3.0 else 0.0)
    }
    // The nearby action can belong to optional loot. Only a required device can redirect the marker.
    val supply = device?.takeIf { it.itemId == DEVICE && view.needsDevice }
    val title = when (step) {
        is Step.Reach -> "Reach the armoury"
        is Step.Plant -> if (supply != null) "Pick up claymores" else "Plant the claymores"
        is Step.Defend -> when {
            supply != null -> "Find a claymore"
            view.target != null -> "Finish planting"
            else -> "Hold the signal hut"
        }
        is Step.Collect -> "Recover the radio"
        else -> "Chowki 7"
    }
    return FieldObjective(step, title, supply?.pos ?: view.target, supply?.raised ?: 0.0)
}

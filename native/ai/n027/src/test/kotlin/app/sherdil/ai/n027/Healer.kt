package app.sherdil.ai.n027

import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Stack
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World

/** What the healing player has with him at the start. */
fun World.withBandages() = apply { soldier.bag += Stack(BANDAGE, 2) }

/**
 * Any player, who also bandages himself behind cover. He does it below 60 health, once he was not hit for two seconds, and only at a
 * piece he is already behind: he ducks there first, and stays down until it is done or broken off. One bandage is one try.
 * He does not run to cover for it, and he does not look at grenades, so a fight with grenadiers needs more than this.
 */
class Healer(private val player: Pilot) : Pilot {
    private var unhurtFrom = 0L

    override fun invoke(world: World): Input {
        val soldier = world.soldier
        if (world.events.any { it is Event.Hit && it.target == soldier.id }) unhurtFrom = world.tick
        // The player goes on watching meanwhile, so he knows afterwards what happened.
        val wish = player(world)
        if (soldier.action is Action.Heal) return Input(aad = true)
        val shelter = soldier.shelter
        val wants = soldier.hp < BELOW && soldier.bag.any { it.itemId == BANDAGE } && world.tick - unhurtFrom >= QUIET_TICKS
        if (!wants || shelter == null) return wish
        return Input(aad = true, heal = shelter.guard == Guard.DUCKED && soldier.action == null)
    }
}

private const val BANDAGE = "bandage"
private const val BELOW = 60.0
private const val QUIET_TICKS = 2 * TICKS_PER_SECOND

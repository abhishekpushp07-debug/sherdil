package app.sherdil.firstnight

import app.sherdil.ai.senses.Sound
import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Stick
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.crossing
import app.sherdil.rules.length
import app.sherdil.rules.plus
import app.sherdil.rules.times

/** From the middle of his body along the stick, in metres. His body reaches 0.35 m, so he touches the door or is about to. */
private const val HAND_METRES = 0.5

/** A door is open for good. A kick is loud, a push is not. */
data class DoorOpened(val door: Long, val kicked: Boolean) : Event

/**
 * These pieces of cover are doors. The soldier opens one by walking into it: upright at a run he kicks it, and slower or
 * lower he pushes it. An open door is a piece that is gone, so a copy or a save of the world needs nothing more to know it.
 */
fun Rules.withDoors(vararg doors: Long): Rules = with(Stage.MOVE) { world -> openDoors(world, doors) }

private fun openDoors(world: World, doors: LongArray) {
    val soldier = world.soldier
    val stick = Vec2(world.controls.mx, world.controls.my)
    val push = stick.length
    if (soldier.hp <= 0.0 || push < Stick.WALK) return
    val hand = soldier.pos + stick * (HAND_METRES / push)
    val door = world.cover.find { it.id in doors && crossing(soldier.pos, hand, it.shape) != null } ?: return
    // The door has stopped him, so his gait says nothing. The stick does.
    val kicked = soldier.stance == Stance.STAND && soldier.change == null && push >= Stick.RUN
    world.removeCover(door.id)
    world.events += DoorOpened(door.id, kicked)
    world.events += Event.Noise(soldier.id, door.shape.middle, (if (kicked) Sound.KICKED_DOOR else Sound.QUIET_DOOR).radius)
}

private val Shape.middle get() = when (this) {
    is Shape.Box -> Vec2(x + w / 2, y + h / 2)
    is Shape.Circle -> Vec2(x, y)
}

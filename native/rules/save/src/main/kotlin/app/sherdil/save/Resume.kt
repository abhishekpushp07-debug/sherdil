package app.sherdil.save

import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Stick
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.guard
import app.sherdil.rules.length
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt

/**
 * The player goes on, after a new start of the game or from another app. The fingers that were on the screen are forgotten.
 * Two things were his decision and stay: hold fire, and hiding if he hides. Take the controls of every tick from the answer,
 * see the README of native/checkpoint-adapter. A replay does not call this, because its input continues where it stopped.
 */
fun World.forgetFingers(): Fingers {
    controls = Input(holdFire = lastControls.holdFire, aad = lastControls.aad && soldier.guard == Guard.DUCKED)
    // The same object, as after any finished tick, so the world can be saved again at once.
    resumeAt(moment.copy(lastControls = controls))
    soldier.fullPushTick = null
    soldier.sprintArmed = false
    return Fingers(this)
}

/** Turns what the fingers do now into the controls of a tick. */
class Fingers internal constructor(world: World) {
    /** The state of the button that the player sees. Whatever the touches say about hold fire is ignored. */
    var holdFire = world.lastControls.holdFire

    /** He stays hidden although no finger holds the cover button, until the player uses a control. */
    private var hiding = world.lastControls.aad

    /** Give it Input() while no finger is on a control. */
    fun input(touch: Input): Input {
        // A stick that is pushed too little to walk is at rest.
        if (Vec2(touch.mx, touch.my).length >= Stick.WALK || touch.copy(mx = 0.0, my = 0.0, holdFire = false) != Input()) hiding = false
        return touch.copy(holdFire = holdFire, aad = touch.aad || hiding)
    }
}

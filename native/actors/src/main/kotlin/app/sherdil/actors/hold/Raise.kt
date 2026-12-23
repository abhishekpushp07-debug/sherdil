package app.sherdil.actors.hold

import app.sherdil.actors.rig.mix
import app.sherdil.rules.Soldier

/** He takes this many ticks to lower a gun, and also to raise one that has no shot to be ready for. */
private const val TAKES = 10

/**
 * How far the soldier has raised his gun: 0 with the barrel down, 1 with the sights before his eye. It always goes on
 * from where the gun is, so a target that he loses and finds again makes no jump. [shoulder] eases both ends.
 */
internal class Raise {
    private var before: Double? = null
    private var now = 0.0

    fun advance(soldier: Soldier, doing: UpperPose) {
        val first = before == null
        before = now
        // While he settles, the gun is up one tick before the rules let him fire.
        val step = if (soldier.aim.settledOn != null) (1 - now) / soldier.aim.settle.coerceAtLeast(1) else 1.0 / TAKES
        now = when (doing) {
            UpperPose.IDLE, UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> now - step
            // To load it he lowers it by the dip, and a swap brings its own way.
            UpperPose.SWAPPING -> now
            UpperPose.SHOOTING -> 1.0
            UpperPose.SETTLING, UpperPose.LOADING, UpperPose.HURT -> now + step
        }.coerceIn(0.0, 1.0)
        // Nobody saw how the gun of a new man came to where it is.
        if (first) before = now
    }

    fun at(fraction: Double) = mix(before ?: now, now, fraction)
}

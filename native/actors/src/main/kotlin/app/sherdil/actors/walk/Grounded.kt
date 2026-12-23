package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.World

/** Everything that the walker does not do itself: his way to the ground and back, and his feet behind cover. The ground comes first. */
internal class Grounded : Floor() {
    private val prone = Prone()
    private val behind = Behind()

    /** Who moves him, or moved him last. */
    private var owner: Floor = prone

    override val owns get() = owner.owns
    override val contacts get() = owner.contacts
    override val handover get() = owner.handover

    /** The walker asks for [handover] before this, so when one of the two lets go the other one starts where he was left. */
    override fun observe(world: World, body: Body, from: Handover) {
        prone.observe(world, body, from)
        if (prone.owns) behind.release(body) else behind.observe(world, body, from)
        owner = if (prone.owns) prone else if (behind.owns) behind else owner
    }

    override fun sample(fraction: Double) = owner.sample(fraction)
}

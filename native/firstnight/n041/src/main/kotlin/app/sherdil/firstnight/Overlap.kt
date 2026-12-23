package app.sherdil.firstnight

/** Every spot with its state, so that a frame can mark each empty one. */
fun Night.marks(): List<Pair<Spot, SpotState>> = plant.spots zip spots

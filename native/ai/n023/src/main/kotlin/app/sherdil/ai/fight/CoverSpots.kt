package app.sherdil.ai.fight

import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A place to hide behind one piece of cover, and the place to shoot from. Behind low cover they are the same. */
data class Spot(val cover: Long, val at: Vec2, val peek: Vec2)

/** Free places near a foe where cover stands between him and the threat. */
fun coverSpots(world: World, foe: Foe, threat: Vec2): List<Spot> = TODO("N023.06")

/** How good a place is for this foe against this threat. Higher is better. It changes nothing in the world. */
fun coverScore(world: World, foe: Foe, threat: Vec2, spot: Spot): Double = TODO("N023.07")

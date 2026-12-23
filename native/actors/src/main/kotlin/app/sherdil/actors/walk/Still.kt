package app.sherdil.actors.walk

import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.Side as BodySide

/** What a man can rest on. Each of these can carry weight, and while it does it may not slide. */
enum class Prop { HEEL, TOE, KNEE, SEAT, BACK, ELBOW, PALM }

/** Something of him that carries weight. The seat and the back have no side. */
data class Load(val prop: Prop, val side: BodySide?)

/**
 * One drawable moment on the rig: how he is bent, where he is, and what carries him.
 * Each load has its place on the ground in the world. It stays there for as long as it carries, except under a back that rolls.
 */
class Still(val pose: Pose, val placement: Placement, val loads: Map<Load, Vec3>)

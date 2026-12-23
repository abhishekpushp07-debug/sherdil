package app.sherdil.ai.senses
import app.sherdil.rules.*
/** For my measurements only: the same cone as canSee. */
fun looksAt(foe: Foe, at: Vec2) = foe.pos == at ||
    kotlin.math.abs(turn(foe.heading, headingOf(Vec2(at.x - foe.pos.x, at.y - foe.pos.y)))) <= foe.kind.cone * Math.PI / 360

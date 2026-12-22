package app.sherdil.ai.fight

import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A map with nothing on it but the given cover. */
fun map(w: Double, h: Double, vararg cover: Pair<CoverKind, Shape>): World =
    Scenario("test", Size(w, h), Vec2(0.5, 0.5), cover.map { (kind, shape) -> ScenarioCover(kind, shape) }).world(seed = 1)

fun World.bandookchi(x: Double, y: Double): Foe = foe(addFoe(FoeKind.BANDOOKCHI, Vec2(x, y)))!!

fun World.piece(kind: CoverKind): Cover = cover.first { it.kind == kind }

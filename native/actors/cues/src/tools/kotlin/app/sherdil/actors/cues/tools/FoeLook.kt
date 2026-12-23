package app.sherdil.actors.cues.tools

import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Stage

/** From where the camera looks, in degrees clockwise from north, and how far down. */
private val VIEWS = mapOf("front" to (180.0 to 5.0), "side" to (90.0 to 5.0), "above" to (150.0 to 60.0))

/** From just before his first warning to just after his first shots, every second tick. */
private fun warn(kind: FoeKind, view: String) {
    val frames = film(duel(kind), 400)
    val told = frames.indexOfFirst { frame -> frame.events.any { it is Tell } }
    show("foe-warn-${kind.id}-$view", view, List(12) { frames[told - 3 + it * 2] }, frames[told].tick)
}

/** He hears a shot on his left and turns round to it with the gun in his hands, every second tick. */
private fun turn(kind: FoeKind, view: String) {
    val frames = film(duel(kind, facing = 0.6), 400, rules = REAL.with(Stage.INPUT) { if (it.tick == 20L) it.events += Event.Noise(0, it.soldier.pos, 60.0) })
    val began = frames.zipWithNext().indexOfFirst { (a, b) -> a.heading != b.heading }
    show("foe-turn-${kind.id}-$view", view, List(18) { frames[began + it * 2] }, frames[began].tick)
}

private fun show(name: String, view: String, frames: List<Frame>, zero: Long) {
    val (from, above) = VIEWS.getValue(view)
    sheet(name, 6, frames.map { frame ->
        val shot = if (frame.events.any { it is Event.Shot && it.who == 1L }) " SHOT" else ""
        val man = frame.drawn
        val items = listOf(BODY.posed(man.pose, man.placement)) + man.gun?.let { blockGun(it.weapon, it.frame) }.orEmpty()
        val label = "%+.2f s %s%s".format((frame.tick - zero) / 30.0, frame.doing?.deed, shot)
        Cell(label, draw(items, Camera.around(man.placement.feet + Vec3(0.0, 0.95, 0.0), from, 2.1, above), 300, 400))
    })
}

fun main(args: Array<String>) {
    val looks = listOf(FoeKind.BANDOOKCHI, FoeKind.PEHREDAR).flatMap { kind -> VIEWS.keys.map { "${kind.id}-$it" to { warn(kind, it) } } }.toMap() +
        VIEWS.keys.associate { "turn-$it" to { turn(FoeKind.MACHINEGUN, it) } }
    for (name in args.ifEmpty { looks.keys.toTypedArray() }) requireNotNull(looks[name]) { "No look called $name. There are ${looks.keys}" }()
}

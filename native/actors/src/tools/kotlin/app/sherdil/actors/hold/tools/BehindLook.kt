package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.with
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon

/** The sandbags as the rules have them, in metres. */
private const val WALL_HIGH = 1.0
private const val WALL_DEEP = 0.6
private val WALL = Vec2(50.0, 49.7)

/** [distance] is from the middle of him to the bags. He ducks behind sandbags, rises to fire, ducks again and loads, on the legs of the real walk. The camera looks along the wall. */
fun behind(weapon: Weapon, shown: List<Int>, distance: Double = 0.5, from: Double = 90.0): List<Cell> {
    val world = Scenario(
        "wall", Size(100.0, 100.0), Vec2(50.0, 50.0 + distance), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, WALL.y - WALL_DEEP / 2, 20.0, WALL_DEEP))),
        foes = listOf(ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(50.0, 38.0))),
    ).world(7, Options(autoReload = false))
    world.foes[0].hp = 1e9
    world.soldier.hand = Slot.entries.first { it.fits(weapon) }
    world.soldier[world.soldier.hand] = world.newGun(weapon, weapon.magazine)
    world.soldier.ammo.add(weapon.calibre!!, weapon.magazine)
    val rules = Rules.BASE.with(Stage.AI) { }
    val walker = Walker(world.soldier.id).also { it.observe(world) }
    val recent = Recent(world.soldier.id)
    val wall = block(Vec3(WALL.x, WALL_HIGH / 2, WALL.y), Vec3(3.0, WALL_HIGH, WALL_DEEP), Vec3(0.42, 0.36, 0.22)).at(Frame(Vec3.ZERO, Quat.IDENTITY))
    val cells = mutableListOf<Cell>()
    for (tick in 1..shown.last()) {
        rules.step(world, Input(aad = tick !in 30..70, reload = tick == 85))
        walker.observe(world)
        recent.observe(world)
        if (tick !in shown) continue
        val (pose, placement) = walker.sample(1.0).let { it.pose to it.placement }
        val aim = recent.aim()!!
        val bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0)
        val held = hold(weapon, pose, if (world.soldier.stance == Stance.STAND) 0.0 else 1.0, aim.pitch, bearing, recent.raised(), recent.dip(), recent.kick(), recent.front(world, placement))
        val hands = recent.hands(held.pouch)!!
        val man = held.with(weapon, hands)
        val items = SOLDIER.posed(man.pose, placement) + blockGun(weapon, placement.frame * man.gun, hands) + wall
        val said = "$tick" + (if (recent.sinceShot == 0L) " shot" else "") + " raised %.2f".format(recent.raised())
        cells += Cell(said, draw(items, Camera.around(Vec3(50.0, 0.85, 50.2), from, 2.1), 340, 340))
    }
    return cells
}

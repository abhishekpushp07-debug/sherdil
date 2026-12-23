package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Kick
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.Tracer
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.tracer
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.posed
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Zone
import app.sherdil.rules.scenarios.range
import kotlin.math.atan2

/** Everything drawn after one tick of a fight, in world axes. */
class Moment(val tick: Int, val weapon: Weapon, val shot: Event.Shot?, val kick: Kick, val tracers: List<Tracer>, val gun: Frame, private val man: Item) {
    private val blocks = blockGun(weapon, gun)
    val tip = tipOf(gun, blocks)

    /** Close views from his left side and from behind him, a little above and to the right. */
    fun crops(at: Vec3): List<Camera> {
        val heading = Math.toDegrees(atan2((gun.turn * Vec3.FORWARD).x, -(gun.turn * Vec3.FORWARD).z))
        return listOf(Camera.around(at, heading + 270, 1.0), Camera.around(at, heading + 165, 1.0, above = 12.0))
    }

    fun items(): List<Item> = listOf(man) + blocks + tracers.map { line ->
        val way = line.to - line.from
        block(Vec3(0.0, 0.0, -way.length / 2), Vec3(0.006, 0.006, way.length), Vec3(1.0, 0.75, 0.25)).at(Frame(line.from, Quat.aligning(Vec3.FORWARD, Vec3.UP, way, Vec3.UP)))
    }
}

/** A real fight with a man 8 metres off and 30 degrees aside, who may stand higher, shown tick by tick. */
fun exchange(weapon: Weapon, crouch: Double, ticks: Int = 90, higher: Double = 0.0, his: Stance = Stance.STAND, show: (Moment) -> Unit) {
    val scenario = range()
    // The step is close before him, so it hides nobody.
    val north = Zone(Shape.Box(0.0, 0.0, scenario.size.w, scenario.soldier.y - 6.0), Surface.entries.first(), higher)
    val world = scenario.copy(foes = scenario.foes.take(1), zones = if (higher == 0.0) scenario.zones else listOf(north), cover = if (higher == 0.0) scenario.cover else emptyList())
        .world(seed = 7, Options(autoReload = false))
    world.foes[0].hp = 1e6
    world.foes[0].pos = Vec2(world.soldier.pos.x + 4.0, world.soldier.pos.y - 6.9)
    world.soldier.hand = Slot.entries.first { it.fits(weapon) }
    world.soldier[world.soldier.hand] = world.newGun(weapon, weapon.magazine)
    val recent = Recent(world.soldier.id)
    for (tick in 1..ticks) {
        world.foes[0].stance = his
        Rules.BASE.step(world, Input())
        recent.observe(world)
        val aimed = recent.aim()!!
        val hold = hold(weapon, stand(crouch), crouch, aimed.pitch, AHEAD, dip = recent.dip(), kick = recent.kick())
        val soldier = world.soldier
        val place = Placement(Vec3(soldier.pos.x, world.terrain.height(soldier.pos), soldier.pos.y), Math.toRadians(aimed.heading))
        val gun = place.frame * hold.gun
        val shot = world.events.filterIsInstance<Event.Shot>().lastOrNull { it.who == soldier.id }
        show(Moment(tick, weapon, shot, recent.kick(), recent.flashes.map { world.tracer(it, gun) }, gun, BODY.posed(hold.pose, place)))
    }
}

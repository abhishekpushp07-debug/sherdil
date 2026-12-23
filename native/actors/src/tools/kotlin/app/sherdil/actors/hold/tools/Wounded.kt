package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Contact
import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.with
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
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
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.guard
import app.sherdil.rules.plus
import kotlin.math.tan

/** Where a round comes from, as a step on the map from him. He looks north. */
val FOUR_SIDES = mapOf("front" to Vec2(0.0, -10.0), "back" to Vec2(0.0, 10.0), "left" to Vec2(-10.0, 0.0), "right" to Vec2(10.0, 0.0))

/** A round that hits him, without a man who fires it. */
class Round(val from: Vec2, val damage: Double = 25.0, val head: Boolean = false, val cause: Cause = Cause.BULLET)

/** One moment of the soldier on the map. */
class Struck(val tick: Int, val weapon: Weapon, val man: Hold, val hands: Handling?, val placement: Placement, val raised: Double, val shot: Boolean, val ducked: Boolean, val contact: Contact?) {
    val body: Solved = solve(man.pose, placement)
    val gun = placement.frame * man.gun
    val barrel = gun.turn * Vec3.FORWARD
    val eyes = body[Socket.EYES].at
}

/** The soldier on open ground or behind sandbags, alone or with a man 12 metres north of him. Nobody dies. */
fun yard(weapon: Weapon = Weapon.INSAS, foe: Boolean = false, bags: Boolean = false, rounds: Int = weapon.magazine): World {
    val world = Scenario(
        "yard", Size(100.0, 100.0), Vec2(50.0, 50.5), foes = if (foe) listOf(ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(50.0, 38.0))) else emptyList(),
        cover = if (bags) listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, 49.4, 20.0, 0.6))) else emptyList(),
    ).world(7, Options(autoReload = false))
    world.foes.forEach { it.hp = 1e6 }
    world.soldier.hp = 1e6
    world.soldier.hand = Slot.entries.find { it.fits(weapon) } ?: Slot.KHUKRI
    if (weapon != Weapon.KHUKRI) {
        world.soldier[world.soldier.hand] = world.newGun(weapon, rounds)
        world.soldier.ammo.add(weapon.calibre!!, weapon.magazine)
    }
    return world
}

/** Two moments of every tick, by the real rules and on the legs of the real walk. */
fun World.wounded(ticks: Int, input: (Int) -> Input = { Input() }, rounds: (Int) -> List<Round> = { emptyList() }): List<Struck> {
    var now = 0
    val rules = Rules.BASE.with(Stage.AI) { for (round in rounds(now)) applyHit(it, Hit(it.soldier.id, round.damage, round.cause, it.soldier.pos + round.from, 99, Weapon.INSAS, head = round.head)) }
    val walker = Walker(soldier.id).also { it.observe(this) }
    val recent = Recent(soldier.id)
    return (1..ticks).flatMap { tick ->
        now = tick
        rules.step(this, input(tick))
        walker.observe(this)
        recent.observe(this)
        listOf(0.5, 1.0).map { fraction ->
            val (pose, placement) = walker.sample(fraction).let { it.pose to it.placement }
            val aim = recent.aim(fraction)!!
            val bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0)
            val weapon = soldier.gun?.weapon ?: Weapon.KHUKRI
            val held = hold(
                weapon, pose, if (soldier.stance == Stance.STAND) 0.0 else 1.0, aim.pitch, bearing, recent.raised(fraction), recent.dip(fraction), recent.kick(fraction),
                recent.front(this, placement, fraction), recent.flinch(placement, fraction),
            )
            val hands = recent.hands(held.pouch, fraction)
            val man = if (hands == null) held else held.with(weapon, hands)
            Struck(tick, weapon, man, hands, placement, recent.raised(fraction), fraction == 1.0 && recent.sinceShot == 0L, soldier.guard == Guard.DUCKED, recent.contact { Vec3.ZERO })
        }
    }
}

/** The player's camera (N029.01), carried along with him. */
fun playerCamera() = playerEye(0.0).let { Camera(it, it + turnX(-180.0 / 19) * Vec3.FORWARD * 10.0, height = 20 * tan(Math.toRadians(23.0))) }

private fun Struck.cell(label: String, camera: Camera, wide: Int = 230, high: Int = 300) = Cell(label, draw(SOLDIER.posed(man.pose, placement) + blockGun(weapon, gun, hands), camera.moved(placement.feet), wide, high))

/** One row for each side: the tick before the wound and those after it. */
fun flinches(name: String, world: () -> World, input: (Int) -> Input, from: Double, side: (Vec2) -> List<Round> = { listOf(Round(it)) }, shown: List<Int> = listOf(0, 2, 4, 6, 9, 12, 17)) {
    val cells = FOUR_SIDES.flatMap { (called, at) ->
        val film = world().wounded(60, input) { if (it == 40) side(at) else emptyList() }
        shown.map { after -> film[(39 + after) * 2 - 1].cell("$called ${if (after == 0) "before" else "+$after"}", Camera.around(Vec3(0.0, 1.05, -0.1), from, 1.75)) }
    }
    sheet(name, shown.size, cells)
}

/** The strongest moment of each side as the player sees it, three times as large as on his screen. */
fun flinchesFromBehind(name: String, inputs: Map<String, (Int) -> Input>) {
    val eye = playerCamera().eye
    sheet(name, 5, inputs.flatMap { (way, input) ->
        listOf(Cell("", yard(foe = true).wounded(45, input).let { it[89].cell("$way, unhurt", Camera(eye, Vec3(0.0, 1.0, 0.0), 2.2)).image })) +
            FOUR_SIDES.map { (called, at) -> yard(foe = true).wounded(45, input) { if (it == 40) listOf(Round(at)) else emptyList() }[89].cell("$way, $called", Camera(eye, Vec3(0.0, 1.0, 0.0), 2.2)) }
    })
}

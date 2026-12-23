package app.sherdil.actors.hold

import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.EventKey
import app.sherdil.rules.Soldier
import app.sherdil.rules.World
import app.sherdil.rules.keyedEvents

/** How long a flash stays in view, in ticks. A frame that covers two ticks still shows it. */
const val FLASH_TICKS = 2

/** One round leaving the muzzle. The id is the shot's own, so it can be drawn often and counted once. */
data class Flash(val id: EventKey, val shot: Event.Shot)

/**
 * What earlier ticks still show on one actor.
 *
 * Call observe in the clock's onTick, once for every completed tick. The same tick again changes nothing. Each
 * occupant, run and restored checkpoint needs a new Recent, and one that is shown an earlier tick fails.
 */
class Recent(private val who: Long) {
    private var tick = 0L
    private var shotTick: Long? = null
    private var hurtTick: Long? = null

    /** Ticks since this actor's last shot and last wound. 0 means during the last completed tick. */
    val sinceShot get() = shotTick?.let { tick - 1 - it }
    val sinceHurt get() = hurtTick?.let { tick - 1 - it }

    private var gunInHand: Long? = null
    private val lit = mutableListOf<Flash>()

    /** The flashes in view, oldest first. A suppressed shot has none. This is a live view, so copy it to keep it. */
    val flashes: List<Flash> get() = lit

    /** The gun he was reloading a tick ago and its rounds then. */
    private var loadingGun: Long? = null
    private var roundsBefore = 0
    private var contact: ContactName? = null
    private val work = HandWork()
    private val aim = DrawnAim()
    private val recoil = Recoil()
    private val wounds = Wounds(who)
    private val raise = Raise()
    private val duck = Duck()
    private val drawn = DrawnIn()

    /**
     * Both hands on the soldier's gun, or null without one. A fraction of 1 means the last completed tick and 0 the one
     * before it, as the clock counts them. The pouch is where the chest carries it at that moment, seen from the gun.
     */
    fun hands(pouch: Vec3, fraction: Double = 1.0): Handling? = work.at(pouch, fraction)

    /** How far the gun has come down from his eye to be loaded, from 0 to 1. */
    fun dip(fraction: Double = 1.0) = work.dip(fraction)

    /** How far he has raised the gun, from 0 to 1. It is up before his first shot, and no change of target lets it jump. */
    fun raised(fraction: Double = 1.0) = raise.at(fraction)

    /** What keeps him from holding the gun out where the walk has placed him: his cover, other walls and rising ground. */
    fun front(world: World, placement: Placement, fraction: Double = 1.0) = 
        Front(duck.at(fraction), raise.ready(fraction), { drawn.toward(it, tick + fraction) }, world.heights(placement))

    /** Where the soldier's drawn gun points. The rules turn him at once, and this follows in time for his shot. */
    fun aim(fraction: Double = 1.0): Aimed? = aim.at(fraction)

    /** How far this actor's shots have pushed the gun. It is not part of [aim], which stays on the line of every shot. */
    fun kick(fraction: Double = 1.0) = recoil.at(fraction)

    /** What his last wounds do to him, seen from the model at this placement. It turns neither the walk nor the gun. */
    fun flinch(placement: Placement, fraction: Double = 1.0) = wounds.at(tick - 1 + fraction, placement)

    /** The gun part the hands closed during the last completed tick. The caller says where that part is. */
    fun contact(at: (ContactName) -> Vec3): Contact? = contact?.let { Contact(it, tick - 1, at(it)) }

    fun observe(world: World) {
        check(world.tick >= tick) { "Tick ${world.tick} comes before tick $tick. A new run needs a new Recent" }
        if (world.tick == tick) return
        tick = world.tick
        lit.removeAll { tick - it.id.tick > FLASH_TICKS }
        if (world.soldier.id == who) {
            val held = world.soldier.gun?.serial
            if (held != gunInHand) lit.clear()
            gunInHand = held
        }
        for ((id, event) in world.keyedEvents()) {
            if (event is Event.Shot && event.who == who) {
                shotTick = id.tick
                if (event.flash) lit += Flash(id, event)
            }
            if (event is Event.Hit && event.target == who) hurtTick = id.tick
        }
        wounds.observe(world)
        val shots = world.events.filterIsInstance<Event.Shot>().filter { it.who == who }
        recoil.advance(shots.map { it.weapon }, gunInHand) { world.soldier.id == who && world.burstGoesOn() }
        if (world.soldier.id == who) {
            feel(world.soldier)
            raise.advance(world.soldier, upperPose(world.soldier, sinceShot, sinceHurt))
            duck.advance(world.soldier)
            aim.advance(world, shots.lastOrNull())
        }
    }

    /** ReloadDone comes only with the last shell, so every rise in the rounds of the gun he is reloading counts. */
    private fun feel(soldier: Soldier) {
        val gun = soldier.gun
        contact = if (gun != null && gun.serial == loadingGun && gun.rounds > roundsBefore) contactOf(gun.weapon) else null
        work.advance(soldier, wasLoading = gun != null && gun.serial == loadingGun, seated = contact != null, shot = sinceShot == 0L)
        loadingGun = gun?.serial?.takeIf { soldier.action is Action.Reload }
        roundsBefore = gun?.rounds ?: 0
    }
}

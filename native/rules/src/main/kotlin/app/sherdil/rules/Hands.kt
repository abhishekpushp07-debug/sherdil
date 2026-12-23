package app.sherdil.rules

import kotlin.math.ceil

/** How far away the soldier can pick something up, in metres. */
const val REACH = 2.0

private const val RELOAD_MID = 0.3
private const val RELOAD_END = 0.8

// Reloading

/** How long one reload action takes. A gun fed round by round needs one action for each round. */
fun reloadTicks(weapon: Weapon) = ceil(weapon.reload / DT).toInt()

/** Start until three tenths, then mid until eight tenths, then end. Both edges count from the start, so rounding never makes a reload longer. */
fun reloadStage(total: Int, ticksLeft: Int): ReloadStage {
    val done = total - ticksLeft
    return when {
        done >= ceil(total * RELOAD_END) -> ReloadStage.END
        done >= ceil(total * RELOAD_MID) -> ReloadStage.MID
        else -> ReloadStage.START
    }
}

internal fun startReload(world: World) {
    val soldier = world.soldier
    val gun = soldier.gun ?: return
    val asked = world.controls.reload || world.options.autoReload && gun.rounds == 0
    val calibre = gun.weapon.calibre ?: return
    if (!asked || soldier.hp <= 0.0 || soldier.ammo[calibre] == 0 || gun.rounds >= gun.weapon.magazine) return
    // Only a new press breaks healing off. A button held down, or an empty gun, waits for its end.
    if (world.controls.reload && !world.lastControls.reload) stopHealing(world)
    if (soldier.action != null) return
    soldier.action = Action.Reload(gun.serial, ReloadStage.START, reloadTicks(gun.weapon))
    world.events += Event.ReloadStarted(gun.weapon)
}

/** He loads a belt and is past its middle, so nothing makes him give it up. */
internal val Soldier.beltIsLate: Boolean get() {
    val reload = action as? Action.Reload ?: return false
    val weapon = gun?.takeIf { it.serial == reload.gun }?.weapon ?: return false
    return weapon.feed == Feed.BELT && reload.ticksLeft * 2 < reloadTicks(weapon)
}

/** Gives up a reload and keeps every round where it was. False when there is none, or a belt is past its middle. */
fun cancelReload(world: World): Boolean {
    val soldier = world.soldier
    val reload = soldier.action as? Action.Reload ?: return false
    if (soldier.beltIsLate) return false
    val weapon = soldier.gun?.takeIf { it.serial == reload.gun }?.weapon
    soldier.action = null
    if (weapon != null) world.events += Event.ReloadCancelled(weapon)
    return true
}

/**
 * Clears his hands for something else, and gives up a reload or healing to do it. True when they are idle now.
 * Ask it last, once everything else allows the action, because what he did is gone once it answers. A belt past its middle answers false, and so does any other action.
 */
fun freeHands(world: World) = world.soldier.action == null || stopHealing(world) || cancelReload(world)

internal fun advanceReload(world: World) {
    // Something between two ticks may have emptied his reserve.
    endEmptyReload(world)
    val soldier = world.soldier
    val reload = soldier.action as? Action.Reload ?: return
    if (soldier.hp <= 0.0) return
    val gun = soldier.gun?.takeIf { it.serial == reload.gun }
    val calibre = gun?.weapon?.calibre
    if (gun == null || calibre == null) {
        soldier.action = null
        return
    }
    val total = reloadTicks(gun.weapon)
    val left = reload.ticksLeft - 1
    if (left > 0) {
        val stage = reloadStage(total, left)
        if (stage == ReloadStage.MID && reload.stage == ReloadStage.START) world.events += Event.ReloadMid(gun.weapon)
        soldier.action = reload.copy(stage = stage, ticksLeft = left)
        return
    }
    val chambered = if (gun.weapon.feed == Feed.CLOSED_BOLT && gun.rounds > 0) 1 else 0
    val room = maxOf(0, gun.weapon.magazine + chambered - gun.rounds)
    val oneByOne = gun.weapon.feed == Feed.PER_ROUND
    gun.rounds += soldier.ammo.take(calibre, if (oneByOne) minOf(1, room) else room)
    if (oneByOne && gun.rounds < gun.weapon.magazine && soldier.ammo[calibre] > 0) {
        soldier.action = Action.Reload(gun.serial, ReloadStage.START, total)
        return
    }
    soldier.action = null
    gun.warned = false
    world.events += Event.ReloadDone(gun.weapon)
}

/** His last rounds can fall when he takes a smaller pack. Then he has nothing left to load, so even a belt past its middle ends here. */
internal fun endEmptyReload(world: World) {
    val soldier = world.soldier
    val reload = soldier.action as? Action.Reload ?: return
    val weapon = soldier.gun?.takeIf { it.serial == reload.gun }?.weapon ?: return
    if (weapon.calibre?.let { soldier.ammo[it] } != 0) return
    soldier.action = null
    world.events += Event.ReloadCancelled(weapon)
}

// Changing guns

/** How long it takes to draw this weapon. The lightest gun takes the shortest time and the heaviest the longest. */
fun swapTicks(drawn: Weapon): Int {
    val lightest = Weapon.PISTOL.weight
    val share = ((drawn.weight - lightest) / (Weapon.ROCKET.weight - lightest)).coerceIn(0.0, 1.0)
    val seconds = Player.SWAP_FASTEST_SECONDS + (Player.SWAP_SLOWEST_SECONDS - Player.SWAP_FASTEST_SECONDS) * share
    return ceil(seconds / DT).toInt()
}

/** One press asks once, so a refused swap never waits for its turn. */
internal fun startSwap(world: World) {
    if (world.controls.swap != world.lastControls.swap) startSwap(world, world.controls.swap)
}

private fun startSwap(world: World, to: Slot?) {
    val soldier = world.soldier
    if (to == null || to == soldier.hand || soldier.hp <= 0.0) return
    val drawn = if (to == Slot.KHUKRI) Weapon.KHUKRI else soldier[to]?.weapon ?: return
    if (!freeHands(world)) return
    soldier.action = Action.Swap(to, swapTicks(drawn))
}

internal fun advanceSwap(world: World) {
    val soldier = world.soldier
    val swap = soldier.action as? Action.Swap ?: return
    if (soldier.hp <= 0.0) return
    if (swap.ticksLeft > 1) {
        soldier.action = swap.copy(ticksLeft = swap.ticksLeft - 1)
        return
    }
    soldier.action = null
    soldier.hand = swap.to
    soldier.aim.unsettle()
}

/** Puts a gun in the first empty place that fits it. False when there is none or he already carries this very gun. */
fun putGun(soldier: Soldier, gun: Gun): Boolean {
    if (Slot.entries.any { soldier[it]?.serial == gun.serial }) return false
    val place = Slot.entries.find { it.fits(gun.weapon) && soldier[it] == null } ?: return false
    soldier[place] = gun
    return true
}

/**
 * With the option on, an empty long gun gives way to a loaded pistol if he could fire that, as he moves now, at the man he will aim
 * it at. While he has rounds to load he draws only in the tick of his own last shot, and an empty gun he chose to hold stays in his
 * hand. With none he draws whenever such a man is there.
 */
internal fun drawOnDry(world: World) {
    val soldier = world.soldier
    val gun = soldier.gun ?: return
    if (!world.options.autoSidearm || world.controls.holdFire || gun.rounds != 0 || soldier.action != null) return
    val canLoad = gun.weapon.calibre?.let { soldier.ammo[it] > 0 } ?: false
    // Event.Dry does not say whose gun it was.
    if (canLoad && (world.controls.reload || world.events.none { it is Event.Shot && it.who == soldier.id })) return
    val pistol = soldier[Slot.SIDE]?.takeIf { it.rounds > 0 } ?: return
    // Down behind cover he can only have fired blind, and he would fire the pistol the same way.
    if (soldier.guard == Guard.DUCKED) {
        if (blindAim(world, pistol) != null) startSwap(world, Slot.SIDE)
        return
    }
    // A draw makes him forget his target, but not one the player tapped.
    val next = (soldier.aim.tapped ?: bestTarget(world, pistol, current = null))?.let(world::foe) ?: return
    if (inReach(world, next, pistol)) startSwap(world, Slot.SIDE)
}

/** Whether he would fire this gun at him from where he is, at his present gait. */
private fun inReach(world: World, foe: Foe, gun: Gun) =
    distance(world.soldier.pos, foe.pos) <= sightLimit(world, gun.weapon, foe.pos) &&
        aimChance(world, world.soldier, foe, gun.weapon, range = gun.range) >= gun.weapon.fireAt

// The ground

/**
 * Puts the gun in his hand on the ground with its rounds. False when he has none or cannot let go of it now.
 * The next gun is in his hand at once, so call it once for each press or he drops them all.
 */
fun dropGun(world: World): Boolean {
    val soldier = world.soldier
    val gun = soldier.gun ?: return false
    if (soldier.hp <= 0.0 || !freeHands(world)) return false
    putDown(world, gun.weapon.id, gun = gun)
    soldier[soldier.hand] = null
    soldier.hand = Slot.entries.first { it == Slot.KHUKRI || soldier[it] != null }
    soldier.aim.unsettle()
    return true
}

/**
 * Takes a gun within reach from the ground, into an empty place that fits it. With none empty he gives up the gun in his
 * hand, or the first that fits if he holds something else, and it lands at his feet.
 * False when it is not a gun, is not there, is too far away or his hands are busy.
 * This changes world.items, so find the item first and never call it from a loop over them.
 */
fun takeGun(world: World, item: Item): Boolean {
    val soldier = world.soldier
    val gun = item.gun ?: return false
    if (soldier.hp <= 0.0 || item !in world.items || !soldier.near(item, REACH)) return false
    if (soldier.action != null && soldier.action !is Action.Reload && !soldier.healing) return false

    val places = Slot.entries.filter { it.fits(gun.weapon) }
    val slot = places.find { soldier[it] == null } ?: places.find { it == soldier.hand } ?: places.first()
    if (slot == soldier.hand && !freeHands(world)) return false
    stopHealing(world)

    world.items -= item
    soldier[slot]?.let { putDown(world, it.weapon.id, gun = it) }
    soldier[slot] = gun
    if (gun.takes(SUPPRESSOR) && takeOut(soldier, checkNotNull(itemRow(SUPPRESSOR)), 1) == 1) gun.attachments += SUPPRESSOR
    world.events += Event.Picked(item.itemId, 1)
    if (slot == soldier.hand) soldier.aim.unsettle()
    return true
}

/** One press drops one gun. */
internal fun dropWhenAsked(world: World) {
    if (world.controls.drop && !world.lastControls.drop) dropGun(world)
}

/** One request takes the gun the player named. */
internal fun takeWhenAsked(world: World) {
    val wanted = world.newTake ?: return
    world.items.find { it.id == wanted }?.let { takeGun(world, it) }
}

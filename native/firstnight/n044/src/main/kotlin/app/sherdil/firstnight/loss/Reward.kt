package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.SaveSlot
import app.sherdil.rules.Status
import app.sherdil.save.Best

/**
 * What the host gives to ProfileStore.win, with the numbers of the result screen. Null for a loss, a practice night and a night that
 * still goes on, and then the host does not call it. Whether a won night is paid is decided by the store.
 */
fun Attempt.best(): Best? = result()?.takeIf { it.status == Status.WON && slot != SaveSlot.PRACTICE }
    ?.let { Best(it.ticks.toLong(), it.kills.values.sum(), world.options.difficulty) }

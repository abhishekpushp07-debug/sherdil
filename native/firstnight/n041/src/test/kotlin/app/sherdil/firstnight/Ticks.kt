package app.sherdil.firstnight

import app.sherdil.rules.TICKS_PER_SECOND

/** The players of n039 count with this. There it is internal, so the tests here need their own. */
internal fun ticks(seconds: Int) = seconds * TICKS_PER_SECOND

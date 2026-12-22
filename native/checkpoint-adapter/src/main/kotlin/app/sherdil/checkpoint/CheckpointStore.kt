package app.sherdil.checkpoint

import app.sherdil.rules.World
import app.sherdil.save.Capture
import app.sherdil.save.Header
import app.sherdil.save.Language
import app.sherdil.save.Profile
import app.sherdil.save.Records

/** What a fresh start finds on the disk. Finding never changes a file. */
sealed interface Found {
    data object Nothing : Found
    data class Game(val header: Header, val world: World, val from: Generation) : Found

    /** A save belongs to a newer game. */
    data object TooNew : Found

    /** There are saves and none can be played. The player chooses what to do. */
    data object Unusable : Found

    /** The disk did not answer, which says nothing about the save. Trying again may help. */
    data class CouldNotRead(val reason: String) : Found
}

/** PREVIOUS stands in for a latest save that is damaged or missing. ANOTHER_RUN does too, but from an earlier attempt or scenario. */
enum class Generation { LATEST, PREVIOUS, ANOTHER_RUN }

/** After anything but Done, the saves that were there before are still whole. */
sealed interface Saved {
    data object Done : Saved

    /** A save from a newer game is in the way, and only the player may move it aside. */
    data object BlockedByNewer : Saved
    data class Failed(val notice: Notice, val reason: String) : Saved
}

/** Short messages for the player. */
enum class Notice {
    STORAGE_FULL, SAVE_FAILED, SAVE_TOO_NEW, SAVES_UNUSABLE;

    fun text(language: Language): String = TODO("N034.26")
}

/** The latest and the previous checkpoint in one folder. Only one thread may use it at a time. */
class CheckpointStore(private val files: Files, private val records: Records) {
    fun open(): Found = TODO("N034.22")
    fun save(capture: Capture): Saved = TODO("N034.22")

    /** The player chose to begin again. The saves that were in the way are moved aside and kept. */
    fun startFresh(): Unit = TODO("N034.25")
}

/** The player's profile, in its own file. */
class ProfileStore(private val files: Files) {
    fun open(): Profile = TODO("N034.06")
    fun save(profile: Profile): Unit = TODO("N034.06")
}

/** Writes on one thread of its own. A newer capture replaces one that still waits, and an older one never lands after it. */
class SaveWorker(private val store: CheckpointStore, private val onSaved: (Capture, Saved) -> Unit) {
    /** Returns at once. */
    fun offer(capture: Capture): Unit = TODO("N034.23")

    /** Finishes the capture that waits, then stops. */
    fun close(): Unit = TODO("N034.23")
}
